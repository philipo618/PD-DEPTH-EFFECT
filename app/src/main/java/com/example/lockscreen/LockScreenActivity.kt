package com.example.lockscreen

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.PDDepthApplication
import com.example.data.model.DepthConfig
import com.example.data.model.DepthProcessingState
import com.example.notifications.LockNotificationItem
import com.example.notifications.NotificationRepository
import com.example.system.CallStateMonitor
import com.example.system.LockScreenPermissions
import com.example.system.rememberBatteryStatus
import com.example.system.rememberCarrierStatus
import com.example.ui.theme.PDDepthTheme

/**
 * Full-screen 3D Depth Custom Lock Screen Activity.
 *
 * Safe power-button, wake, and incoming-call behavior:
 * - NEVER requests screen wake (`setTurnScreenOn(false)`, `FLAG_TURN_SCREEN_ON` cleared).
 * - Immediately yields and finishes silently if an incoming, ringing, active, or VoIP call
 *   is present so the native Android call and emergency UI is ALWAYS visible.
 * - Uses `setShowWhenLocked(true)` / `FLAG_SHOW_WHEN_LOCKED` to render over Keyguard when
 *   the screen is legitimately woken by the user.
 * - Reads immediately from [LockScreenSessionCache] for zero loading flash.
 * - NEVER replaces, fakes, or bypasses secure Android Keyguard (PIN/pattern/password/biometrics).
 * - Tapping a notification card safely delegates to [KeyguardManager.requestDismissKeyguard] when
 *   locked and fires the real notification [PendingIntent] after authentication succeeds.
 */
class LockScreenActivity : ComponentActivity() {

    private var isTestMode = false
    private var dismissReceiverRegistered = false
    private var callStateMonitor: CallStateMonitor? = null
    private var notifGrantedState = mutableStateOf(false)
    private var keyguardSecureState = mutableStateOf(false)

    private val finishReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_FINISH_LOCK_SCREEN) {
                finishSilently()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isTestMode = intent?.getBooleanExtra(EXTRA_TEST_MODE, false) ?: false

        // Critical: never render on top of an incoming, ringing, or active call.
        if (CallStateMonitor.isCallActiveOrRinging(this)) {
            finishSilently()
            return
        }

        applyLockScreenWindowFlags()
        enableEdgeToEdge()
        hideSystemNavigationChrome()
        registerFinishReceiver()
        startCallStateObserver()
        refreshSystemFlags()

        val app = application as PDDepthApplication
        val container = app.container
        val cache = container.lockScreenCache

        setContent {
            val config by container.preferencesRepository.configFlow
                .collectAsStateWithLifecycle(initialValue = DepthConfig())
            val wallpapers by container.wallpaperRepository.allWallpapersFlow
                .collectAsStateWithLifecycle(initialValue = container.wallpaperRepository.curatedWallpapers)
            val weather by container.preferencesRepository.weatherCacheFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val notifications by NotificationRepository.notifications.collectAsStateWithLifecycle()
            val batteryStatus = rememberBatteryStatus()
            val carrierStatus = rememberCarrierStatus()

            // Seed immediately from in-memory session cache so Frame 1 shows the real 3D Depth scene!
            var baseBitmap by remember { mutableStateOf<Bitmap?>(cache.baseBitmap) }
            var fgBitmap by remember { mutableStateOf<Bitmap?>(cache.foregroundBitmap) }
            var autoClockDark by remember { mutableStateOf(cache.autoClockDark) }

            val activeWp = remember(wallpapers, config.selectedWallpaperId) {
                wallpapers.find { it.id == config.selectedWallpaperId } ?: wallpapers.firstOrNull()
            }

            LaunchedEffect(
                activeWp?.id,
                config.depthEffectEnabled,
                config.segmentationMode,
                config.maskThreshold,
                config.edgeFeatherPx,
                config.edgeDecontamination,
                config.maxProcessingSizePx,
            ) {
                val wp = activeWp ?: return@LaunchedEffect
                if (cache.wallpaperId == wp.id && cache.baseBitmap != null) {
                    baseBitmap = cache.baseBitmap
                    autoClockDark = cache.autoClockDark
                    fgBitmap = if (config.depthEffectEnabled) cache.foregroundBitmap else null
                    if (config.depthEffectEnabled && cache.foregroundBitmap != null) {
                        return@LaunchedEffect
                    }
                }
                val loadedBase = container.depthSegmentationEngine.loadWallpaperBitmap(
                    wp,
                    config.maxProcessingSizePx,
                )
                baseBitmap = loadedBase
                if (config.depthEffectEnabled) {
                    val result = container.depthSegmentationEngine.processWallpaper(
                        item = wp,
                        depthEnabled = true,
                        mode = config.segmentationMode,
                        threshold = config.maskThreshold,
                        featherPx = config.edgeFeatherPx,
                        maxSizePx = config.maxProcessingSizePx,
                        edgeDecontamination = config.edgeDecontamination,
                        forceReprocess = false,
                        onProgress = { _, _ -> },
                    )
                    when (result) {
                        is DepthProcessingState.Ready -> {
                            autoClockDark = result.autoClockDark
                            val loadedFg = container.depthSegmentationEngine.loadForegroundBitmap(result.foregroundMaskPath)
                            fgBitmap = loadedFg
                            cache.update(wp.id, loadedBase, loadedFg, result.autoClockDark)
                        }
                        is DepthProcessingState.Fallback -> {
                            autoClockDark = result.autoClockDark
                            fgBitmap = null
                            cache.update(wp.id, loadedBase, null, result.autoClockDark)
                        }
                        else -> {
                            fgBitmap = null
                            cache.update(wp.id, loadedBase, null, false)
                        }
                    }
                } else {
                    fgBitmap = null
                    cache.update(wp.id, loadedBase, null, autoClockDark)
                }
            }

            val notifGranted by notifGrantedState
            val keyguardSecure by keyguardSecureState

            BackHandler {
                if (isTestMode) finishSilently()
            }

            PDDepthTheme(
                palette = config.themePalette,
                appearanceMode = config.appearanceMode,
            ) {
                LockScreenSurface(
                    config = config,
                    backgroundBitmap = baseBitmap,
                    foregroundBitmap = fgBitmap,
                    autoClockDark = autoClockDark,
                    weather = weather,
                    batteryStatus = batteryStatus,
                    carrierStatus = carrierStatus,
                    notifications = notifications,
                    notificationAccessGranted = notifGranted,
                    isKeyguardSecure = keyguardSecure,
                    isTestMode = isTestMode,
                    onDismissNotification = { key -> NotificationRepository.dismissNotification(key) },
                    onOpenNotification = { item -> handleOpenNotification(item) },
                    onUnlockRequested = { handleUnlockRequest(afterUnlock = null) },
                    onStatusMessage = { msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (CallStateMonitor.isCallActiveOrRinging(this)) {
            finishSilently()
            return
        }
        isTestMode = intent.getBooleanExtra(EXTRA_TEST_MODE, isTestMode)
        applyLockScreenWindowFlags()
        refreshSystemFlags()
    }

    override fun onResume() {
        super.onResume()
        if (CallStateMonitor.isCallActiveOrRinging(this)) {
            finishSilently()
            return
        }
        hideSystemNavigationChrome()
        refreshSystemFlags()
    }

    override fun onDestroy() {
        callStateMonitor?.stopObserving()
        callStateMonitor = null
        if (dismissReceiverRegistered) {
            runCatching { unregisterReceiver(finishReceiver) }
            dismissReceiverRegistered = false
        }
        super.onDestroy()
    }

    private fun startCallStateObserver() {
        val monitor = CallStateMonitor(this)
        callStateMonitor = monitor
        monitor.startObserving { blocking ->
            if (blocking) {
                finishSilently()
            }
        }
    }

    private fun refreshSystemFlags() {
        notifGrantedState.value = LockScreenPermissions.isNotificationAccessGranted(this)
        keyguardSecureState.value = LockScreenPermissions.isKeyguardSecure(this)
    }

    internal fun applyLockScreenWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
            @Suppress("DEPRECATION")
            window.clearFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }

    private fun hideSystemNavigationChrome() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
    }

    private fun registerFinishReceiver() {
        if (dismissReceiverRegistered) return
        val filter = IntentFilter(ACTION_FINISH_LOCK_SCREEN)
        runCatching {
            ContextCompat.registerReceiver(
                this,
                finishReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            dismissReceiverRegistered = true
        }
    }

    private fun handleOpenNotification(item: LockNotificationItem) {
        val openAction = {
            val sent = item.contentIntent?.let { pi ->
                sendNotificationPendingIntent(this, pi)
            } ?: false
            if (!sent) {
                val launch = packageManager.getLaunchIntentForPackage(item.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { startActivity(launch) }
                }
            }
        }
        if (isTestMode) {
            openAction()
            finishSilently()
            return
        }
        handleUnlockRequest(afterUnlock = openAction)
    }

    private fun handleUnlockRequest(afterUnlock: (() -> Unit)?) {
        if (isTestMode) {
            Toast.makeText(this, "Test Lock Screen closed", Toast.LENGTH_SHORT).show()
            finishSilently()
            return
        }

        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km != null && km.isKeyguardLocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        afterUnlock?.invoke()
                        finishSilently()
                    }

                    override fun onDismissCancelled() {
                        // User cancelled PIN/pattern/password/fingerprint — remain on custom lock screen.
                    }

                    override fun onDismissError() {
                        finishSilently()
                    }
                },
            )
        } else if (km != null && km.isKeyguardLocked) {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
            afterUnlock?.invoke()
            finishSilently()
        } else {
            afterUnlock?.invoke()
            finishSilently()
        }
    }

    private fun finishSilently() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, android.R.anim.fade_out)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, android.R.anim.fade_out)
        }
    }

    companion object {
        const val EXTRA_TEST_MODE = "extra_test_mode"
        const val EXTRA_PRE_STAGE = "extra_pre_stage"
        const val ACTION_FINISH_LOCK_SCREEN = "com.example.lockscreen.ACTION_FINISH"

        fun createIntent(
            context: Context,
            isTestMode: Boolean,
            preStage: Boolean = false,
        ): Intent {
            return Intent(context, LockScreenActivity::class.java).apply {
                putExtra(EXTRA_TEST_MODE, isTestMode)
                putExtra(EXTRA_PRE_STAGE, preStage)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            }
        }

        fun finishIfActive(context: Context) {
            val intent = Intent(ACTION_FINISH_LOCK_SCREEN).setPackage(context.packageName)
            context.sendBroadcast(intent)
        }

        /**
         * Safely sends a notification [PendingIntent] with explicit sender-side background
         * activity launch opt-in on Android 14+ (preferring ALLOW_IF_VISIBLE on API 36+).
         */
        fun sendNotificationPendingIntent(context: Context, pendingIntent: PendingIntent): Boolean {
            return runCatching {
                when {
                    Build.VERSION.SDK_INT >= 36 -> {
                        val options = ActivityOptions.makeBasic().apply {
                            pendingIntentBackgroundActivityStartMode =
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
                        }
                        pendingIntent.send(context, 0, null, null, null, null, options.toBundle())
                    }
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                        @Suppress("DEPRECATION")
                        val options = ActivityOptions.makeBasic().apply {
                            pendingIntentBackgroundActivityStartMode =
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        }
                        pendingIntent.send(context, 0, null, null, null, null, options.toBundle())
                    }
                    else -> {
                        pendingIntent.send()
                    }
                }
                true
            }.getOrDefault(false)
        }
    }
}
