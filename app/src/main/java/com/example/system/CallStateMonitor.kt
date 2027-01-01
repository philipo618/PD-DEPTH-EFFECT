package com.example.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

/**
 * Reliable, API 24–37+ call-state detector ensuring PD Depth Effect NEVER covers
 * or delays incoming phone calls, active cellular calls, VoIP calls, or emergency UI.
 *
 * Uses two complementary layers:
 * 1. [AudioManager.mode] — zero-permission check available on every Android version
 *    covering cellular ringing, active calls, VoIP calls, and call screening.
 * 2. [TelephonyManager] ([TelephonyCallback] on API 31+, [PhoneStateListener] on API 24–30)
 *    plus [TelecomManager.isInCall] whenever READ_PHONE_STATE is already granted.
 */
class CallStateMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val telephonyManager: TelephonyManager? =
        appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    @Volatile
    private var lastTelephonyState: Int = TelephonyManager.CALL_STATE_IDLE

    @Volatile
    private var isObserving = false

    private var callbackApi31: Any? = null

    @Suppress("DEPRECATION")
    private var legacyListener: PhoneStateListener? = null

    private var modePollerRunnable: Runnable? = null

    @Volatile
    private var lastReportedBlocking = false

    fun isCallBlockingLockScreen(): Boolean {
        return isCallActiveOrRinging(appContext, lastTelephonyState)
    }

    fun startObserving(onCallStateChanged: (isCallBlocking: Boolean) -> Unit) {
        if (isObserving) return
        isObserving = true
        lastReportedBlocking = isCallBlockingLockScreen()

        val emitIfChanged = { blocking: Boolean ->
            if (blocking != lastReportedBlocking) {
                lastReportedBlocking = blocking
                mainHandler.post { onCallStateChanged(blocking) }
            }
        }

        // Layer 1: Telephony callback/listener when READ_PHONE_STATE is granted
        val tm = telephonyManager
        if (hasReadPhoneState(appContext) && tm != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    registerApi31Callback(tm) { state ->
                        lastTelephonyState = state
                        emitIfChanged(isCallActiveOrRinging(appContext, state))
                    }
                } else {
                    registerLegacyListener(tm) { state ->
                        lastTelephonyState = state
                        emitIfChanged(isCallActiveOrRinging(appContext, state))
                    }
                }
            }
        }

        // Layer 2: Lightweight zero-permission AudioManager mode check while observing
        // (catches VoIP calls and devices where READ_PHONE_STATE was denied).
        val poller = object : Runnable {
            override fun run() {
                if (!isObserving) return
                emitIfChanged(isCallActiveOrRinging(appContext, lastTelephonyState))
                mainHandler.postDelayed(this, AUDIO_MODE_POLL_INTERVAL_MS)
            }
        }
        modePollerRunnable = poller
        mainHandler.postDelayed(poller, AUDIO_MODE_POLL_INTERVAL_MS)
    }

    fun stopObserving() {
        if (!isObserving) return
        isObserving = false

        modePollerRunnable?.let { mainHandler.removeCallbacks(it) }
        modePollerRunnable = null

        val tm = telephonyManager
        if (tm != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    unregisterApi31Callback(tm)
                } else {
                    unregisterLegacyListener(tm)
                }
            }
        }
        callbackApi31 = null
        legacyListener = null
        lastTelephonyState = TelephonyManager.CALL_STATE_IDLE
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun registerApi31Callback(tm: TelephonyManager, onState: (Int) -> Unit) {
        val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) {
                onState(state)
            }
        }
        callbackApi31 = cb
        tm.registerTelephonyCallback(appContext.mainExecutor, cb)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun unregisterApi31Callback(tm: TelephonyManager) {
        val cb = callbackApi31 as? TelephonyCallback ?: return
        tm.unregisterTelephonyCallback(cb)
    }

    @Suppress("DEPRECATION")
    private fun registerLegacyListener(tm: TelephonyManager, onState: (Int) -> Unit) {
        val listener = object : PhoneStateListener() {
            @Deprecated("Deprecated in Java")
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                onState(state)
            }
        }
        legacyListener = listener
        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
    }

    @Suppress("DEPRECATION")
    private fun unregisterLegacyListener(tm: TelephonyManager) {
        val listener = legacyListener ?: return
        tm.listen(listener, PhoneStateListener.LISTEN_NONE)
    }

    companion object {
        private const val AUDIO_MODE_POLL_INTERVAL_MS = 1_200L

        fun hasReadPhoneState(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE,
            ) == PackageManager.PERMISSION_GRANTED
        }

        fun isAudioModeInCall(mode: Int): Boolean {
            return mode == AudioManager.MODE_RINGTONE ||
                mode == AudioManager.MODE_IN_CALL ||
                mode == AudioManager.MODE_IN_COMMUNICATION ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mode == AudioManager.MODE_CALL_SCREENING)
        }

        fun isTelephonyStateBlocking(state: Int): Boolean {
            return state == TelephonyManager.CALL_STATE_RINGING ||
                state == TelephonyManager.CALL_STATE_OFFHOOK
        }

        /**
         * Pure evaluation helper useful for unit tests.
         */
        internal fun shouldSuppressLockScreen(
            audioMode: Int,
            telephonyState: Int,
            telecomInCall: Boolean = false,
        ): Boolean {
            return telecomInCall || isAudioModeInCall(audioMode) || isTelephonyStateBlocking(telephonyState)
        }

        /**
         * Synchronous check safe on API 24–37+ without throwing SecurityException.
         */
        fun isCallActiveOrRinging(
            context: Context,
            cachedTelephonyState: Int = TelephonyManager.CALL_STATE_IDLE,
        ): Boolean {
            val audioMode = runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.mode ?: AudioManager.MODE_NORMAL
            }.getOrDefault(AudioManager.MODE_NORMAL)

            val telephonyState = if (cachedTelephonyState != TelephonyManager.CALL_STATE_IDLE) {
                cachedTelephonyState
            } else if (hasReadPhoneState(context)) {
                runCatching {
                    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                    @Suppress("DEPRECATION")
                    tm?.callState ?: TelephonyManager.CALL_STATE_IDLE
                }.getOrDefault(TelephonyManager.CALL_STATE_IDLE)
            } else {
                TelephonyManager.CALL_STATE_IDLE
            }

            val telecomInCall = if (
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    val tcm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                    tcm?.isInCall ?: false
                } catch (_: SecurityException) {
                    false
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }

            return shouldSuppressLockScreen(
                audioMode = audioMode,
                telephonyState = telephonyState,
                telecomInCall = telecomInCall,
            )
        }
    }
}
