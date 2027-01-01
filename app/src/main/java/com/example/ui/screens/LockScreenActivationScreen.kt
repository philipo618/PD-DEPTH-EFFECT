package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.DepthConfig
import com.example.system.LockScreenPermissions
import com.example.system.LockScreenStatusSnapshot
import com.example.ui.components.PdBubbleSwitch
import com.example.ui.components.PdGlowingCard
import com.example.ui.components.PdGlowingIconTile
import com.example.ui.theme.EmeraldStatus

private enum class PendingPermissionDisclosure {
    OVERLAY,
    NOTIFICATION_ACCESS,
    READ_PHONE_STATE,
}

@Composable
fun LockScreenActivationScreen(
    config: DepthConfig,
    status: LockScreenStatusSnapshot,
    onNavigateBack: () -> Unit,
    onToggleLockScreenEnabled: (Boolean) -> Unit,
    onUpdateConfig: ((DepthConfig) -> DepthConfig) -> Unit,
    onRefreshStatus: () -> Unit,
    onTestLockScreen: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val lifecycleOwner = LocalLifecycleOwner.current
    val manufacturer = remember { LockScreenPermissions.manufacturerLabel() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { onRefreshStatus() },
    )

    val phoneStateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            onRefreshStatus()
            if (granted) {
                onShowMessage("SIM carrier name access enabled.")
            }
        },
    )

    val openIntent: (android.content.Intent, String) -> Unit = { intent, fallback ->
        runCatching { context.startActivity(intent) }
            .onFailure { onShowMessage(fallback) }
    }

    var pendingDisclosure by remember { mutableStateOf<PendingPermissionDisclosure?>(null) }

    pendingDisclosure?.let { kind ->
        val (title, body, confirmLabel, tag) = when (kind) {
            PendingPermissionDisclosure.OVERLAY -> DisclosureCopy(
                title = "Display Over Other Apps",
                body = "PD Depth Effect requests Overlay access solely so modern Android versions allow your custom 3D Depth Lock Screen to appear when you wake the display.\n\nIt never draws deceptive pop-ups, never covers incoming calls or system security dialogs, and never replaces your real Android PIN, pattern, password, or biometric lock. You can disable this anytime in system Settings.",
                confirmLabel = "Accept & Continue",
                testTag = "disclosure_overlay_accept",
            )
            PendingPermissionDisclosure.NOTIFICATION_ACCESS -> DisclosureCopy(
                title = "Notification Access Disclosure",
                body = "PD Depth Effect reads active, non-ongoing notifications only to show tappable and dismissible notification cards on your lock screen.\n\nNotifications are kept strictly in device memory while the app runs—never saved to disk, never uploaded to any server, and never shared. Enable \"Hide Sensitive Previews\" to redact message contents while locked. You can revoke access anytime in system Settings.",
                confirmLabel = "Accept & Continue",
                testTag = "disclosure_notif_accept",
            )
            PendingPermissionDisclosure.READ_PHONE_STATE -> DisclosureCopy(
                title = "Optional Phone & SIM Access",
                body = "PD Depth Effect optionally uses Phone State permission to read active Single or Dual SIM carrier names and ensure incoming calls immediately suppress the custom lock screen.\n\nIt never reads phone numbers, call logs, IMEI, IMSI, or contacts, and never transmits data off your device.",
                confirmLabel = "Accept & Continue",
                testTag = "disclosure_phone_accept",
            )
        }
        AlertDialog(
            onDismissRequest = { pendingDisclosure = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { Text(body, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDisclosure = null
                        when (kind) {
                            PendingPermissionDisclosure.OVERLAY -> openIntent(
                                LockScreenPermissions.buildOverlaySettingsIntent(context),
                                "Unable to open Overlay settings on this device.",
                            )
                            PendingPermissionDisclosure.NOTIFICATION_ACCESS -> openIntent(
                                LockScreenPermissions.buildNotificationListenerSettingsIntent(),
                                "Unable to open Notification Access settings.",
                            )
                            PendingPermissionDisclosure.READ_PHONE_STATE -> phoneStateLauncher.launch(
                                Manifest.permission.READ_PHONE_STATE,
                            )
                        }
                    },
                    modifier = Modifier.testTag(tag),
                ) {
                    Text(confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisclosure = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    val statusColor = when {
        status.screenWakeReady -> EmeraldStatus
        status.isEnabledInApp -> Color(0xFFF59E0B)
        else -> cs.onSurfaceVariant
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("activation_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.primary)
            }
            Text(
                text = "Lock Screen Activation",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // ── Primary Enable / Activation Status Card ────────────────────────
            item {
                PdGlowingCard(
                    cornerRadius = 20.dp,
                    borderColor = if (status.screenWakeReady) EmeraldStatus.copy(alpha = 0.55f) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                            ) {
                                PdGlowingIconTile(
                                    icon = Icons.Rounded.Lock,
                                    tint = statusColor,
                                    size = 44.dp,
                                    cornerRadius = 22.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "PD Depth Effect",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = status.overallStatusLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                    )
                                }
                            }
                            PdBubbleSwitch(
                                checked = config.lockScreenEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.postNotificationsGranted) {
                                        postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onToggleLockScreenEnabled(enable)
                                },
                                modifier = Modifier.testTag("activation_master_switch"),
                            )
                        }

                        Button(
                            onClick = onTestLockScreen,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("activation_test_lock_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Lock Screen", fontWeight = FontWeight.SemiBold)
                        }

                        Text(
                            text = "${status.androidVersionLabel} · $manufacturer",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            // ── Foreground Service Notification Optimization Card ──────────────
            item {
                PdGlowingCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Persistent Listener Notification",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                        }
                        Text(
                            text = "Android requires a lightweight foreground-service notification while screen-wake detection is active. PD Depth Effect configures it at minimum silent priority so it stays out of your way.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = {
                                openIntent(
                                    LockScreenPermissions.buildServiceChannelSettingsIntent(context),
                                    "Unable to open notification channel settings.",
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("activation_minimize_notification_button"),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Minimize or Manage Notification")
                        }
                    }
                }
            }

            // ── Real Permission & System Status Section ────────────────────────
            item {
                Text(
                    text = "Permissions & System Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionStatusCard(
                        icon = Icons.Rounded.Layers,
                        title = "Display Over Other Apps (Overlay)",
                        subtitle = if (status.overlayGranted) {
                            "Granted — allows wake launch across modern Android versions"
                        } else if (status.needsOverlayForBal) {
                            "Required on Android 10+ so the lock screen appears on Power wake"
                        } else {
                            "Optional on this Android version"
                        },
                        isOk = status.overlayGranted || !status.needsOverlayForBal,
                        actionLabel = if (status.overlayGranted) "Manage" else "Grant",
                        onAction = {
                            if (!status.overlayGranted) {
                                pendingDisclosure = PendingPermissionDisclosure.OVERLAY
                            } else {
                                openIntent(
                                    LockScreenPermissions.buildOverlaySettingsIntent(context),
                                    "Unable to open Overlay settings on this device.",
                                )
                            }
                        },
                        testTag = "activation_overlay_row",
                    )

                    PermissionStatusCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Notification Access",
                        subtitle = if (status.notificationAccessGranted) {
                            "Granted — real notifications & dismissal active"
                        } else {
                            "Optional — enable to preview and dismiss real app notifications on the lock screen"
                        },
                        isOk = status.notificationAccessGranted,
                        actionLabel = if (status.notificationAccessGranted) "Manage" else "Enable",
                        onAction = {
                            if (!status.notificationAccessGranted) {
                                pendingDisclosure = PendingPermissionDisclosure.NOTIFICATION_ACCESS
                            } else {
                                openIntent(
                                    LockScreenPermissions.buildNotificationListenerSettingsIntent(),
                                    "Unable to open Notification Access settings.",
                                )
                            }
                        },
                        testTag = "activation_notif_access_row",
                    )

                    PermissionStatusCard(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Background & Battery Optimization",
                        subtitle = if (status.batteryOptimizationIgnored) {
                            "Unrestricted — better wake reliability during deep sleep"
                        } else {
                            "Optimized — Android or OEM power savers may stop the listener while idle"
                        },
                        isOk = status.batteryOptimizationIgnored,
                        actionLabel = if (status.batteryOptimizationIgnored) "Manage" else "Allow",
                        onAction = {
                            openIntent(
                                LockScreenPermissions.buildBatteryOptimizationIntent(context),
                                "Unable to open Battery Optimization settings.",
                            )
                        },
                        testTag = "activation_battery_row",
                    )

                    PermissionStatusCard(
                        icon = Icons.Rounded.SimCard,
                        title = "Phone State & SIM Carrier Names",
                        subtitle = if (status.readPhoneStateGranted) {
                            "Granted — enhances call detection & Dual SIM carrier labels"
                        } else {
                            "Optional — audio call-safety works without this; grant for Dual SIM carrier labels"
                        },
                        isOk = status.readPhoneStateGranted,
                        actionLabel = if (status.readPhoneStateGranted) "Manage" else "Allow",
                        onAction = {
                            if (!status.readPhoneStateGranted) {
                                pendingDisclosure = PendingPermissionDisclosure.READ_PHONE_STATE
                            } else {
                                openIntent(
                                    LockScreenPermissions.buildAppDetailsIntent(context),
                                    "Unable to open App Info settings.",
                                )
                            }
                        },
                        testTag = "activation_sim_carrier_row",
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionStatusCard(
                            icon = Icons.Rounded.Info,
                            title = "Service Status Notification",
                            subtitle = if (status.postNotificationsGranted) {
                                "Allowed — silent minimum-priority listener notification active"
                            } else {
                                "Optional on Android 13+ — manage notification channel preferences"
                            },
                            isOk = status.postNotificationsGranted,
                            actionLabel = if (status.postNotificationsGranted) "Manage" else "Allow",
                            onAction = {
                                if (!status.postNotificationsGranted) {
                                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openIntent(
                                        LockScreenPermissions.buildAppNotificationSettingsIntent(context),
                                        "Unable to open notification settings.",
                                    )
                                }
                            },
                            testTag = "activation_post_notif_row",
                        )
                    }

                    ReadOnlyStatusRow(
                        icon = Icons.Rounded.PowerSettingsNew,
                        title = "Boot & Background Listener",
                        subtitle = if (status.serviceRunning) {
                            "Running · restarts after reboot when enabled"
                        } else if (config.lockScreenEnabled) {
                            "Stopped · toggle master switch off/on to restart"
                        } else {
                            "Stopped · enable PD Depth Effect above to start"
                        },
                        isOk = status.serviceRunning,
                    )

                    ReadOnlyStatusRow(
                        icon = Icons.Rounded.Security,
                        title = "Screen Wake Readiness",
                        subtitle = when {
                            status.screenWakeReady -> "Ready to display when screen wakes"
                            !config.lockScreenEnabled -> "Lock screen currently disabled"
                            status.needsOverlayForBal && !status.overlayGranted -> "Waiting for Overlay permission on Android 10+"
                            else -> "Waiting for listener service"
                        },
                        isOk = status.screenWakeReady,
                    )

                    ReadOnlyStatusRow(
                        icon = Icons.Rounded.Lock,
                        title = "System Keyguard Security",
                        subtitle = if (status.isKeyguardSecure) {
                            "Secure lock active — your Android PIN, pattern, password or biometric stays intact"
                        } else {
                            "No secure device lock set — swipe dismisses straight to home"
                        },
                        isOk = true,
                    )
                }
            }

            // ── Lock Screen Behavior Toggles ───────────────────────────────────
            item {
                Text(
                    text = "Lock Screen Behavior",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                StudioSectionCard("Live Display & Privacy") {
                    ToggleRow(
                        title = "Show on Screen Wake",
                        subtitle = "Launch custom lock screen when Power button wakes display",
                        checked = config.wakeOnScreenOn,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(wakeOnScreenOn = v) } },
                    )
                    ToggleRow(
                        title = "Show SIM Carrier Names",
                        subtitle = "Display real Single/Dual SIM names & signal bars on lock bar",
                        checked = config.showCarrierOnLock,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(showCarrierOnLock = v) } },
                    )
                    ToggleRow(
                        title = "Show Battery & Charging",
                        subtitle = "Horizontal battery icon with charging pulse & rim animation",
                        checked = config.showBatteryOnLock,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(showBatteryOnLock = v) } },
                    )
                    ToggleRow(
                        title = "Show Battery Percentage",
                        subtitle = "Display numeric % beside the battery inside the pill frame",
                        checked = config.showBatteryPercentageOnLock,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(showBatteryPercentageOnLock = v) } },
                    )
                    ToggleRow(
                        title = "Show Lock Screen Notifications",
                        subtitle = "Uses Android Notification Access (never faked)",
                        checked = config.showNotificationsOnLock,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(showNotificationsOnLock = v) } },
                    )
                    ToggleRow(
                        title = "Hide Sensitive Previews",
                        subtitle = "Show app name only until unlocked (privacy mode)",
                        checked = config.hideSensitiveNotifications,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(hideSensitiveNotifications = v) } },
                    )
                    ToggleRow(
                        title = "Show Swipe Hint",
                        subtitle = "Display \"Swipe up to unlock\" indicator at bottom",
                        checked = config.showSwipeUnlockHint,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(showSwipeUnlockHint = v) } },
                    )
                    ToggleRow(
                        title = "Torch & Camera Shortcuts",
                        subtitle = "Translucent circular quick buttons on the lock screen",
                        checked = config.showLockScreenShortcuts,
                        onCheckedChange = { v -> onUpdateConfig { it.copy(showLockScreenShortcuts = v) } },
                    )
                }
            }

            // ── Universal Android Compatibility Guide ──────────────────────────
            item {
                PdGlowingCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                            Text(
                                text = "Universal Android Compatibility",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                        }
                        Text(
                            text = "1. Android keeps your secure Keyguard (PIN, pattern, password, or biometric) protected. Swiping up on PD Depth Effect safely hands off to your real device unlock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        Text(
                            text = "2. Incoming and active phone calls automatically suppress the custom lock screen so call screens remain fully visible.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        Text(
                            text = "3. On Android devices with strict background management (such as Pixel, One UI, MIUI/HyperOS, ColorOS, or OxygenOS), set Battery usage to Unrestricted / Never sleeping for reliable wake activation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = {
                                openIntent(
                                    LockScreenPermissions.buildAppDetailsIntent(context),
                                    "Unable to open App Info settings.",
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open App Info & Battery Settings")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isOk: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    val stateColor = if (isOk) EmeraldStatus else Color(0xFFF59E0B)
    PdGlowingCard(
        cornerRadius = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAction)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            PdGlowingIconTile(icon = icon, tint = stateColor, size = 38.dp, cornerRadius = 19.dp, iconSize = 19.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, lineHeight = 16.sp)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = stateColor.copy(alpha = 0.14f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = stateColor,
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = stateColor,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isOk: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val stateColor = if (isOk) EmeraldStatus else cs.onSurfaceVariant
    PdGlowingCard(
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(stateColor.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = null, tint = stateColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, lineHeight = 16.sp)
            }
            Icon(
                imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = if (isOk) "Active" else "Inactive",
                tint = stateColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private data class DisclosureCopy(
    val title: String,
    val body: String,
    val confirmLabel: String,
    val testTag: String,
)
