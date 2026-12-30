package com.example.notifications

import android.app.PendingIntent
import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LockNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTimeMs: Long,
    val isClearable: Boolean,
    val appIcon: Bitmap? = null,
    val hasSensitiveContent: Boolean = false,
    val contentIntent: PendingIntent? = null,
) {
    fun displayTitle(hideSensitive: Boolean): String {
        return if (hideSensitive) appName else title.ifBlank { appName }
    }

    fun displayText(hideSensitive: Boolean): String {
        return if (hideSensitive) "Content hidden · unlock to view" else text
    }
}

/**
 * In-memory holder populated strictly by [PdNotificationListenerService].
 * Contains zero mock/fake notifications.
 */
object NotificationRepository {

    private val _notifications = MutableStateFlow<List<LockNotificationItem>>(emptyList())
    val notifications: StateFlow<List<LockNotificationItem>> = _notifications.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    @Volatile
    private var dismissDelegate: ((String) -> Unit)? = null

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
        if (!connected) {
            _notifications.value = emptyList()
        }
    }

    fun registerDismissDelegate(delegate: ((String) -> Unit)?) {
        dismissDelegate = delegate
    }

    fun replaceAll(items: List<LockNotificationItem>) {
        _notifications.value = items.sortedByDescending { it.postTimeMs }.take(20)
    }

    fun upsert(item: LockNotificationItem) {
        val current = _notifications.value.filterNot { it.key == item.key }
        _notifications.value = (listOf(item) + current).sortedByDescending { it.postTimeMs }.take(20)
    }

    fun removeByKey(key: String) {
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    fun dismissNotification(key: String): Boolean {
        val target = _notifications.value.find { it.key == key } ?: return false
        if (!target.isClearable) return false
        val delegate = dismissDelegate ?: return false
        delegate(key)
        removeByKey(key)
        return true
    }

    fun clearAll() {
        _notifications.value = emptyList()
    }
}
