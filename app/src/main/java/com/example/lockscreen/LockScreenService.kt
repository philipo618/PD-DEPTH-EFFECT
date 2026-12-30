package com.example.lockscreen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.PDDepthApplication
import com.example.R
import com.example.data.model.DepthProcessingState
import com.example.system.LockScreenPermissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Foreground service keeping a dynamic [BroadcastReceiver] alive for
 * ACTION_SCREEN_OFF, ACTION_SCREEN_ON, and ACTION_USER_PRESENT events.
 *
 * Pre-staging strategy for Samsung Galaxy S9+ / Android 10:
 * - On ACTION_SCREEN_OFF: launches [LockScreenActivity] silently with EXTRA_PRE_STAGE=true
 *   (no screen wake!), so the 3D Depth Lock Screen is already rendered in front of Keyguard
 *   before the user presses Power.
 * - On ACTION_SCREEN_ON: acts as an instant fallback if the activity was trimmed during sleep.
 * - Never bypasses Android/Samsung secure Keyguard.
 */
class LockScreenService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var screenReceiverRegistered = false
    private var isDeviceScreenUnlocked = false

    @Volatile
    private var cachedEnabled = false

    @Volatile
    private var cachedWakeOnScreenOn = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isDeviceScreenUnlocked = false
                    if (cachedEnabled && cachedWakeOnScreenOn) {
                        // Pre-stage silently so the 3D depth interface appears FIRST on Power wake
                        // without flashing the stock Samsung lock screen.
                        launchCustomLockScreen(context, preStage = true)
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    if (cachedEnabled && cachedWakeOnScreenOn && !isDeviceScreenUnlocked) {
                        // Safety fallback in case the pre-staged activity was reclaimed while asleep
                        launchCustomLockScreen(context, preStage = false)
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    isDeviceScreenUnlocked = true
                    LockScreenActivity.finishIfActive(context)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        startForegroundSafely()
        registerScreenReceiver()
        _isRunning.value = true

        val app = application as? PDDepthApplication
        if (app != null) {
            scope.launch {
                app.container.preferencesRepository.configFlow.collect { cfg ->
                    cachedEnabled = cfg.lockScreenEnabled
                    cachedWakeOnScreenOn = cfg.wakeOnScreenOn
                    if (!cfg.lockScreenEnabled) {
                        stopSelf()
                    } else {
                        warmDepthCacheIfNeeded(app)
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val app = application as? PDDepthApplication
        if (app != null) {
            scope.launch {
                val cfg = app.container.preferencesRepository.configFlow.first()
                cachedEnabled = cfg.lockScreenEnabled
                cachedWakeOnScreenOn = cfg.wakeOnScreenOn
                if (!cfg.lockScreenEnabled) {
                    stopSelf()
                } else {
                    warmDepthCacheIfNeeded(app)
                }
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep listener resilient if the user swipes away the main studio task from Recents
        if (cachedEnabled) {
            start(applicationContext)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        unregisterScreenReceiver()
        _isRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun warmDepthCacheIfNeeded(app: PDDepthApplication) {
        scope.launch(Dispatchers.IO) {
            val container = app.container
            val cfg = runCatching { container.preferencesRepository.configFlow.first() }.getOrNull() ?: return@launch
            val wps = runCatching { container.wallpaperRepository.allWallpapersFlow.first() }.getOrNull()
                ?: container.wallpaperRepository.curatedWallpapers
            val active = wps.find { it.id == cfg.selectedWallpaperId } ?: wps.firstOrNull() ?: return@launch
            if (container.lockScreenCache.wallpaperId == active.id && container.lockScreenCache.baseBitmap != null) {
                return@launch
            }
            val base = runCatching {
                container.depthSegmentationEngine.loadWallpaperBitmap(active, cfg.maxProcessingSizePx)
            }.getOrNull() ?: return@launch
            var fg: android.graphics.Bitmap? = null
            var autoDark = false
            if (cfg.depthEffectEnabled) {
                val result = runCatching {
                    container.depthSegmentationEngine.processWallpaper(
                        item = active,
                        depthEnabled = true,
                        mode = cfg.segmentationMode,
                        threshold = cfg.maskThreshold,
                        featherPx = cfg.edgeFeatherPx,
                        maxSizePx = cfg.maxProcessingSizePx,
                        edgeDecontamination = cfg.edgeDecontamination,
                        forceReprocess = false,
                        onProgress = { _, _ -> },
                    )
                }.getOrNull()
                when (result) {
                    is DepthProcessingState.Ready -> {
                        autoDark = result.autoClockDark
                        fg = container.depthSegmentationEngine.loadForegroundBitmap(result.foregroundMaskPath)
                    }
                    is DepthProcessingState.Fallback -> autoDark = result.autoClockDark
                    else -> Unit
                }
            }
            container.lockScreenCache.update(
                wallpaperId = active.id,
                base = base,
                foreground = fg,
                autoClockDark = autoDark,
            )
        }
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            runCatching { startForeground(NOTIFICATION_ID, notification) }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.lock_service_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.lock_service_channel_desc)
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_ACTIVATION, true)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(this, 0, openAppIntent, flags)

        val statusText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !LockScreenPermissions.canDrawOverlays(this)) {
            "Overlay permission needed for Android 10+ wake launch. Tap to configure."
        } else {
            getString(R.string.lock_service_notif_text)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.lock_service_notif_title))
            .setContentText(statusText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun registerScreenReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            priority = IntentFilter.SYSTEM_HIGH_PRIORITY
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            screenReceiverRegistered = true
        }.onFailure {
            runCatching {
                registerReceiver(screenReceiver, filter)
                screenReceiverRegistered = true
            }
        }
    }

    private fun unregisterScreenReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenReceiver) }
        screenReceiverRegistered = false
    }

    private fun launchCustomLockScreen(context: Context, preStage: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !LockScreenPermissions.canDrawOverlays(context)) {
            return
        }
        val intent = LockScreenActivity.createIntent(
            context = context,
            isTestMode = false,
            preStage = preStage,
        )
        runCatching { context.startActivity(intent) }
    }

    companion object {
        private const val CHANNEL_ID = "pd_lock_screen_service_channel"
        private const val NOTIFICATION_ID = 4108
        const val ACTION_STOP = "com.example.lockscreen.ACTION_STOP"

        private val _isRunning = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, LockScreenService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, LockScreenService::class.java))
            }
        }
    }
}
