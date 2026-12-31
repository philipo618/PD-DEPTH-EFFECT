package com.example.lockscreen

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DepthConfig
import com.example.data.model.SceneEffectMode
import com.example.data.model.WeatherSnapshot
import com.example.notifications.LockNotificationItem
import com.example.system.BatteryStatus
import com.example.system.CarrierStatus
import com.example.system.LockScreenHardwareActions
import com.example.system.rememberHardwareTorchState
import com.example.system.rememberParallaxOffset
import com.example.ui.components.DepthSceneCanvas
import com.example.ui.components.IphoneBatteryPill
import com.example.ui.components.LockScreenQuickShortcutsRow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared production Custom Lock Screen surface rendered identically inside:
 *   1. Real [LockScreenActivity] (shown over Keyguard on legitimate screen wake)
 *   2. Interactive in-app Lock Screen preview ([com.example.ui.screens.LivePreviewScreen])
 *
 * Matches the approved status-bar visual reference:
 *   - Left: Lock icon + real Single/Dual SIM carrier names + compact signal bars (1, 2)
 *   - Right: Translucent dark grey pill housing optional percentage + horizontal iPhone-style
 *     battery glyph with brief charging-start pulse and traveling green pill-outline rim.
 *   - Bottom: Refined tappable notification cards (open destination app respecting Keyguard),
 *     iPhone-style Torch & Camera shortcuts, and swipe-up light-beam unlock gesture.
 */
@Composable
fun LockScreenSurface(
    config: DepthConfig,
    backgroundBitmap: Bitmap?,
    foregroundBitmap: Bitmap?,
    autoClockDark: Boolean,
    weather: WeatherSnapshot?,
    batteryStatus: BatteryStatus,
    carrierStatus: CarrierStatus = CarrierStatus(),
    notifications: List<LockNotificationItem>,
    notificationAccessGranted: Boolean,
    isKeyguardSecure: Boolean,
    isTestMode: Boolean,
    onDismissNotification: (String) -> Unit,
    onOpenNotification: (LockNotificationItem) -> Unit = {},
    onUnlockRequested: () -> Unit,
    onStatusMessage: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val (isTorchOn, hasFlash) = rememberHardwareTorchState()
    val parallax by rememberParallaxOffset(
        enabled = config.sceneTiltEnabled && config.sceneEffectMode != SceneEffectMode.STATIC,
        respectReducedMotion = config.respectReducedMotion,
    )

    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var notificationsExpanded by remember { mutableStateOf(false) }
    val unlockThresholdPx = with(density) { 120.dp.toPx() }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lock_drag_y",
    )
    val swipeProgress = (abs(animatedDragY) / unlockThresholdPx).coerceIn(0f, 1f)
    val contentAlpha = (1f - swipeProgress * 0.55f).coerceIn(0.35f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050B16))
            .pointerInput(unlockThresholdPx) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetPx < -unlockThresholdPx) {
                            dragOffsetPx = 0f
                            onUnlockRequested()
                        } else {
                            dragOffsetPx = 0f
                        }
                    },
                    onDragCancel = { dragOffsetPx = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        val next = (dragOffsetPx + dragAmount).coerceAtMost(0f).coerceAtLeast(-unlockThresholdPx * 1.8f)
                        dragOffsetPx = next
                    },
                )
            }
            .testTag("custom_lock_screen_surface"),
    ) {
        // Real 3-Layer Depth Effect + Scene Effect Canvas
        DepthSceneCanvas(
            config = config,
            backgroundBitmap = backgroundBitmap,
            foregroundBitmap = foregroundBitmap,
            autoClockDark = autoClockDark,
            weather = weather,
            parallaxNormalized = parallax,
            enableAmbientMotion = true,
            showClockOverlay = true,
            showSafeAreaGuides = false,
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, (animatedDragY * 0.25f).roundToInt()) }
                .alpha(contentAlpha),
        )

        // Subtle upward light-beam unlock glow tied directly to swipe progress
        if (swipeProgress > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.55f to Color(0xFF38BDF8).copy(alpha = swipeProgress * 0.14f),
                                1.0f to Color.White.copy(alpha = swipeProgress * 0.34f),
                            )
                        )
                    )
            )
        }

        // Refined Top Status Bar matching uploaded reference:
        // Left: Lock icon + Real SIM Carrier name(s) + 1/2 Signal Bars
        // Right: Dark grey translucent Battery Pill with rotating charging ring
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .alpha(contentAlpha),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left cluster: Lock + Real Carrier Name(s) + Signal Bars
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = if (isKeyguardSecure) "Device security active" else "Lock screen",
                    tint = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size(16.dp),
                )

                if (config.showCarrierOnLock && !carrierStatus.isEmpty) {
                    Text(
                        text = carrierStatus.displayText,
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 188.dp)
                            .basicMarquee(iterations = Int.MAX_VALUE)
                            .testTag("lock_carrier_text"),
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        carrierStatus.sims.forEachIndexed { idx, sim ->
                            SignalBarsWithSlot(
                                slotNumber = if (carrierStatus.isDualSim) idx + 1 else null,
                                level = sim.signalLevel,
                            )
                        }
                    }
                }

                if (isTestMode) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
                    ) {
                        Text(
                            text = "Test",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Right cluster: Translucent grey pill with rotating charging ring + horizontal iPhone battery
            if (config.showBatteryOnLock && batteryStatus.isValid) {
                IphoneBatteryPill(
                    percent = batteryStatus.percent,
                    isCharging = batteryStatus.isCharging,
                    isFull = batteryStatus.isFull,
                    showPercentage = config.showBatteryPercentageOnLock,
                    modifier = Modifier.testTag("lock_battery_badge"),
                )
            }
        }

        // Bottom Lock Screen Chrome: Tappable Notifications + Torch/Camera + Swipe-to-Unlock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.34f),
                            Color.Black.copy(alpha = 0.62f),
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .offset { IntOffset(0, (animatedDragY * 0.45f).roundToInt()) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = config.showNotificationsOnLock,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                LockNotificationStack(
                    notifications = notifications,
                    notificationAccessGranted = notificationAccessGranted,
                    hideSensitiveContent = config.hideSensitiveNotifications,
                    expanded = notificationsExpanded,
                    onToggleExpand = { notificationsExpanded = !notificationsExpanded },
                    onDismiss = onDismissNotification,
                    onOpen = onOpenNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                if (config.showLockScreenShortcuts) {
                    LockScreenQuickShortcutsRow(
                        isTorchOn = isTorchOn,
                        onToggleTorch = {
                            if (!hasFlash) {
                                onStatusMessage?.invoke("Flashlight unavailable on this device.")
                            } else {
                                val ok = LockScreenHardwareActions.setTorchEnabled(context, !isTorchOn)
                                if (!ok) onStatusMessage?.invoke("Unable to toggle flashlight right now.")
                            }
                        },
                        onOpenCamera = {
                            val opened = LockScreenHardwareActions.launchSystemCamera(context)
                            if (!opened) onStatusMessage?.invoke("No camera app available on this device.")
                        },
                        compact = false,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                if (config.showSwipeUnlockHint) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onUnlockRequested)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("lock_swipe_unlock_hint"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Swipe up to unlock",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = if (isTestMode) "Swipe up to close test" else "Swipe up to unlock",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.65f))
            )
        }
    }
}

@Composable
private fun SignalBarsWithSlot(
    slotNumber: Int?,
    level: Int,
) {
    val activeBars = level.coerceIn(0, 4)
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        if (slotNumber != null) {
            Text(
                text = slotNumber.toString(),
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 7.sp,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }
        Canvas(modifier = Modifier.size(width = 13.dp, height = 11.dp)) {
            val barCount = 4
            val gap = 1.6.dp.toPx()
            val barW = (size.width - gap * (barCount - 1)) / barCount
            for (i in 0 until barCount) {
                val frac = (i + 1) / barCount.toFloat()
                val bh = size.height * (0.28f + 0.72f * frac)
                val x = i * (barW + gap)
                val color = if (i < activeBars) Color.White else Color.White.copy(alpha = 0.30f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, size.height - bh),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW * 0.45f, barW * 0.45f),
                )
            }
        }
    }
}

@Composable
private fun LockNotificationStack(
    notifications: List<LockNotificationItem>,
    notificationAccessGranted: Boolean,
    hideSensitiveContent: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDismiss: (String) -> Unit,
    onOpen: (LockNotificationItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!notificationAccessGranted) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0A1220).copy(alpha = 0.54f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(
                    Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Grant Notification Access in Activation Settings to show real alerts here.",
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                )
            }
        }
        return
    }

    if (notifications.isEmpty()) return

    val visibleList = if (expanded) notifications else notifications.take(2)
    val hiddenCount = (notifications.size - visibleList.size).coerceAtLeast(0)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (expanded) 248.dp else 164.dp),
        ) {
            items(visibleList, key = { it.key }) { item ->
                NotificationGlassCard(
                    item = item,
                    hideSensitive = hideSensitiveContent,
                    onOpen = { onOpen(item) },
                    onDismiss = { onDismiss(item.key) },
                )
            }
        }
        if (hiddenCount > 0 || (expanded && notifications.size > 2)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF0B1424).copy(alpha = 0.60f),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onToggleExpand),
            ) {
                Text(
                    text = if (hiddenCount > 0) "+$hiddenCount more notifications" else "Show fewer",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun NotificationGlassCard(
    item: LockNotificationItem,
    hideSensitive: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val timeText = remember(item.postTimeMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.postTimeMs))
    }
    val redact = hideSensitive || item.hasSensitiveContent

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0B1324).copy(alpha = 0.68f),
        border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("lock_notification_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
        ) {
            if (item.appIcon != null) {
                Image(
                    bitmap = item.appIcon.asImageBitmap(),
                    contentDescription = item.appName,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Icon(
                        Icons.Rounded.Notifications,
                        contentDescription = item.appName,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.appName,
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = timeText,
                        color = Color.White.copy(alpha = 0.60f),
                        fontSize = 10.sp,
                    )
                }
                Text(
                    text = item.displayTitle(redact),
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val body = item.displayText(redact)
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.isClearable) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
    }
}
