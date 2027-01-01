package com.example.system

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class LockScreenStatusSnapshot(
    val isEnabledInApp: Boolean,
    val overlayGranted: Boolean,
    val notificationAccessGranted: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val postNotificationsGranted: Boolean,
    val readPhoneStateGranted: Boolean = false,
    val serviceRunning: Boolean,
    val isKeyguardSecure: Boolean,
    val isSamsungDevice: Boolean,
    val androidVersionLabel: String,
    val screenWakeReady: Boolean,
    val needsOverlayForBal: Boolean,
) {
    /**
     * Honest overall readiness label reflecting real Android 10+ restrictions.
     */
    val overallStatusLabel: String
        get() = when {
            !isEnabledInApp -> "Disabled"
            serviceRunning && (!needsOverlayForBal || overlayGranted) -> "Active & Ready"
            serviceRunning && needsOverlayForBal && !overlayGranted -> "Limited — Overlay Needed"
            !serviceRunning -> "Service Stopped"
            else -> "Pending Setup"
        }
}

/**
 * Genuine runtime permission checks and exact Android system-settings intents.
 * Never reports ungranted permissions as granted.
 */
object LockScreenPermissions {

    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun isNotificationAccessGranted(context: Context): Boolean {
        return runCatching {
            val enabled = NotificationManagerCompat.getEnabledListenerPackages(context)
            enabled.contains(context.packageName)
        }.getOrDefault(false)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isPostNotificationsGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isReadPhoneStateGranted(context: Context): Boolean {
        return CarrierInfoMonitor.hasReadPhoneStatePermission(context)
    }

    fun isKeyguardSecure(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return km.isKeyguardSecure
    }

    fun isSamsungDevice(): Boolean {
        return Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    }

    fun inspectStatus(
        context: Context,
        isEnabledInApp: Boolean,
        serviceRunning: Boolean,
    ): LockScreenStatusSnapshot {
        val overlay = canDrawOverlays(context)
        val notifAccess = isNotificationAccessGranted(context)
        val batteryIgnored = isIgnoringBatteryOptimizations(context)
        val postNotif = isPostNotificationsGranted(context)
        val phoneState = isReadPhoneStateGranted(context)
        val needsOverlay = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        return LockScreenStatusSnapshot(
            isEnabledInApp = isEnabledInApp,
            overlayGranted = overlay,
            notificationAccessGranted = notifAccess,
            batteryOptimizationIgnored = batteryIgnored,
            postNotificationsGranted = postNotif,
            readPhoneStateGranted = phoneState,
            serviceRunning = serviceRunning,
            isKeyguardSecure = isKeyguardSecure(context),
            isSamsungDevice = isSamsungDevice(),
            androidVersionLabel = "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT} (API ${Build.VERSION.SDK_INT})",
            screenWakeReady = isEnabledInApp && serviceRunning && (!needsOverlay || overlay),
            needsOverlayForBal = needsOverlay,
        )
    }

    fun buildOverlaySettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildNotificationListenerSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildBatteryOptimizationIntent(context: Context): Intent {
        // Use the general system settings list (never requires restricted REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildBatteryOptimizationListIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun manufacturerLabel(): String {
        val m = Build.MANUFACTURER?.trim().orEmpty()
        return if (m.isEmpty()) "Android" else m.replaceFirstChar { it.uppercase() }
    }

    fun buildAppNotificationSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            buildAppDetailsIntent(context)
        }
    }

    fun buildServiceChannelSettingsIntent(context: Context, channelId: String = "pd_lock_screen_service_channel"): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            buildAppNotificationSettingsIntent(context)
        }
    }

    fun buildAppDetailsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
