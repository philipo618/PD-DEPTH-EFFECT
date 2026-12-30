package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DepthProcessingState
import com.example.lockscreen.LockScreenActivity
import com.example.lockscreen.LockScreenSurface
import com.example.system.rememberBatteryStatus
import com.example.system.rememberCarrierStatus
import com.example.ui.viewmodel.MainUiState

/**
 * Interactive full-screen Custom Lock Screen Preview rendering the exact same
 * [LockScreenSurface] shown by [com.example.lockscreen.LockScreenActivity].
 *
 * Wallpaper export, gallery saving, sharing, and WallpaperManager setting have
 * been completely removed.
 */
@Composable
fun LivePreviewScreen(
    uiState: MainUiState,
    onClose: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val batteryStatus = rememberBatteryStatus()
    val carrierStatus = rememberCarrierStatus()
    val autoDark = (uiState.depthState as? DepthProcessingState.Ready)?.autoClockDark
        ?: (uiState.depthState as? DepthProcessingState.Fallback)?.autoClockDark
        ?: false

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        LockScreenSurface(
            config = uiState.config,
            backgroundBitmap = uiState.baseBitmap,
            foregroundBitmap = uiState.foregroundBitmap,
            autoClockDark = autoDark,
            weather = uiState.weather,
            batteryStatus = batteryStatus,
            carrierStatus = carrierStatus,
            notifications = uiState.activeNotifications,
            notificationAccessGranted = uiState.lockScreenStatus.notificationAccessGranted,
            isKeyguardSecure = uiState.lockScreenStatus.isKeyguardSecure,
            isTestMode = true,
            onDismissNotification = onDismissNotification,
            onOpenNotification = { item ->
                val sent = item.contentIntent?.let { pi ->
                    LockScreenActivity.sendNotificationPendingIntent(context, pi)
                } ?: false
                if (!sent) {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
                    if (launchIntent != null) {
                        runCatching { context.startActivity(launchIntent) }
                            .onFailure { onShowMessage("Could not open ${item.appName}.") }
                    } else {
                        onShowMessage("Preview only — ${item.appName} will open after unlocking.")
                    }
                }
            },
            onUnlockRequested = onClose,
            onStatusMessage = onShowMessage,
        )

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.45f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 46.dp, end = 16.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_live_preview_button"),
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Close lock screen preview",
                    tint = Color.White,
                )
            }
        }
    }
}
