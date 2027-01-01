package com.example.lockscreen

import android.app.KeyguardManager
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
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.PDDepthApplication
import com.example.R
import com.example.data.model.DepthProcessingState
import com.example.system.CallStateMonitor
import com.example.system.LockScreenPermissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
 * Safe power-button, wake, and incoming-call behavior:
 * - On ACTION_SCREEN_OFF: ONLY records locked state (`isDeviceScreenUnlocked = false`).
 *   NEVER starts [LockScreenActivity] while the screen is turning off, so pressing
 *   the physical Power Button always turns the display off and keeps it off.
 * - On ACTION_SCREEN_ON: launches [LockScreenActivity] (with `turnScreenOn = false`)
 *   ONLY when enabled, NO call is ringing or active, device is interactive and still
 *   locked by Keyguard, and outside the rapid-broadcast debounce window.
 * - On incoming/active call: immediately dismisses [LockScreenActivity] so the native
 *   Android incoming-call and emergency UI is ALWAYS visible and responsive.
 * - On ACTION_USER_PRESENT: marks unlocked and silently closes [LockScreenActivity].
 * - Never bypasses Android secure Keyguard.
 */
class LockScreenService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var warmCacheJob: Job? = null
    private var screenReceiverRegistered = false
    private var callStateMonitor: CallStateMonitor? = null

    @Volatile
    private var isDeviceScreenUnlocked = false

    @Volatile
    private var isCallBlocking = false

    @Volatile
    private var lastWakeLaunchElapsedMs = -WAKE_LAUNCH_DEBOUNCE_MS

    @Volatile
    private var cachedEnabled = false

    @Volatile
    private var cachedWakeOnScreenOn = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            handleScreenBroadcast(context, intent?.action)
        }
    }

    internal fun handleScreenBroadcast(
        context: Context,
        action: String?,
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
        isCallActiveOverride: Boolean? = null,
        launcher: (Context) -> Unit = { ctx -> launchCustomLockScreen(ctx) },
    ) {
        when (action) {
            Intent.ACTION_SCREEN_OFF -> {
                // Critical: never launch an Activity on SCREEN_OFF. Doing so causes Android
                // and OEM skins to bounce/keep the display awake.
                isDeviceScreenUnlocked = false
            }
            Intent.ACTION_SCREEN_ON -> {
                if (!cachedEnabled || !cachedWakeOnScreenOn || isDeviceScreenUnlocked) return
                // Critical: never launch over incoming, ringing, active, or VoIP calls.
                val callActive = isCallActiveOverride
                    ?: (isCallBlocking || CallStateMonitor.isCallActiveOrRinging(context))
                if (callActive) {
                    LockScreenActivity.finishIfActive(context)
                    return
                }
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                // Only display over a legitimately woken, still-locked screen.
                if (pm != null && !pm.isInteractive) return
                if (km != null && !km.isKeyguardLocked) {
                    isDeviceScreenUnlocked = true
                    return
                }
                if (nowElapsedMs - lastWakeLaunchElapsedMs < WAKE_LAUNCH_DEBOUNCE_MS) return
                lastWakeLaunchElapsedMs = nowElapsedMs
                launcher(context)
            }
            Intent.ACTION_USER_PRESENT -> {
                isDeviceScreenUnlocked = true
                LockScreenActivity.finishIfActive(context)
            }
        }
    }

    internal fun configureForTest(
        enabled: Boolean,
        wakeOnScreenOn: Boolean,
        unlocked: Boolean,
        callBlocking: Boolean = false,
    ) {
        cachedEnabled = enabled
        cachedWakeOnScreenOn = wakeOnScreenOn
        isDeviceScreenUnlocked = unlocked
        isCallBlocking = callBlocking
        lastWakeLaunchElapsedMs = -WAKE_LAUNCH_DEBOUNCE_MS
    }

    override fun onCreate() {
        super.onCreate()
        isDeviceScreenUnlocked = !isKeyguardLocked(this)
        isCallBlocking = CallStateMonitor.isCallActiveOrRinging(this)
        ensureNotificationChannel()
        startForegroundSafely()
        registerScreenReceiver()
        startCallStateMonitoring()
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
        // Keep state synchronized if the service is restarted while active.
        isDeviceScreenUnlocked = !isKeyguardLocked(this)
        isCallBlocking = CallStateMonitor.isCallActiveOrRinging(this)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep listener resilient only while user-enabled.
        if (cachedEnabled) {
            start(applicationContext)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        warmCacheJob?.cancel()
        warmCacheJob = null
        callStateMonitor?.stopObserving()
        callStateMonitor = null
        unregisterScreenReceiver()
        _isRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    private fun startCallStateMonitoring() {
        val monitor = CallStateMonitor(this)
        callStateMonitor = monitor
        monitor.startObserving { blocking ->
            isCallBlocking = blocking
            if (blocking) {
                LockScreenActivity.finishIfActive(this)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun warmDepthCacheIfNeeded(app: PDDepthApplication) {
        warmCacheJob?.cancel()
        warmCacheJob = scope.launch(Dispatchers.IO) {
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
                NotificationManager.IMPORTANCE_MIN,
            ).apply {
                description = getString(R.string.lock_service_channel_desc)
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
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
            "Tap to grant overlay access for screen-wake display."
        } else {
            getString(R.string.lock_service_notif_text)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.lock_service_notif_title))
            .setContentText(statusText)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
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

    private fun launchCustomLockScreen(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !LockScreenPermissions.canDrawOverlays(context)) {
            return
        }
        val intent = LockScreenActivity.createIntent(
            context = context,
            isTestMode = false,
            preStage = false,
        )
        runCatching { context.startActivity(intent) }
    }

    private fun isKeyguardLocked(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return km.isKeyguardLocked
    }

    companion object {
        private const val CHANNEL_ID = "pd_lock_screen_service_channel"
        private const val NOTIFICATION_ID = 4108
        private const val WAKE_LAUNCH_DEBOUNCE_MS = 1_500L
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
