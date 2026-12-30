package com.example.notifications

import android.app.Notification
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Genuine Android [NotificationListenerService] that feeds active, non-ongoing notifications
 * directly into the PD Depth Effect custom lock screen.
 *
 * Requires explicit user approval in Settings -> Notification Access.
 * Never claims to read notifications without system permission.
 */
class PdNotificationListenerService : NotificationListenerService() {

    private val iconCache = HashMap<String, Bitmap?>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationRepository.setListenerConnected(true)
        NotificationRepository.registerDismissDelegate { key ->
            runCatching { cancelNotification(key) }
        }
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationRepository.registerDismissDelegate(null)
        NotificationRepository.setListenerConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || shouldIgnore(sbn)) return
        NotificationRepository.upsert(toModel(sbn))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        NotificationRepository.removeByKey(sbn.key)
    }

    override fun onDestroy() {
        NotificationRepository.registerDismissDelegate(null)
        NotificationRepository.setListenerConnected(false)
        iconCache.clear()
        super.onDestroy()
    }

    private fun refreshActiveNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val items = active
            .filterNot(::shouldIgnore)
            .map(::toModel)
        NotificationRepository.replaceAll(items)
    }

    private fun shouldIgnore(sbn: StatusBarNotification): Boolean {
        if (sbn.packageName == packageName) return true
        val notif = sbn.notification ?: return true
        if ((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0) return true
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            if (notif.visibility == Notification.VISIBILITY_SECRET) return true
        }
        return false
    }

    private fun toModel(sbn: StatusBarNotification): LockNotificationItem {
        val notif = sbn.notification
        val extras = notif.extras
        val appName = resolveAppName(sbn.packageName)
        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = (
            extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)
            )?.toString()?.trim().orEmpty()
        val sensitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            notif.visibility == Notification.VISIBILITY_PRIVATE
        } else {
            false
        }
        return LockNotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = rawTitle.ifBlank { appName },
            text = rawText,
            postTimeMs = sbn.postTime,
            isClearable = sbn.isClearable,
            appIcon = resolveAppIcon(sbn.packageName),
            hasSensitiveContent = sensitive,
            contentIntent = notif.contentIntent,
        )
    }

    private fun resolveAppName(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    private fun resolveAppIcon(pkg: String): Bitmap? {
        if (iconCache.containsKey(pkg)) return iconCache[pkg]
        val icon = runCatching {
            val drawable = packageManager.getApplicationIcon(pkg)
            drawableToBitmap(drawable, 72)
        }.recoverCatching {
            val drawable = packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
                .loadIcon(packageManager)
            drawableToBitmap(drawable, 72)
        }.getOrNull()
        iconCache[pkg] = icon
        return icon
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
