package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.BuildConfig
import com.example.data.model.DepthConfig
import com.example.data.model.SceneEffectMode
import com.example.system.LockScreenPermissions
import com.example.system.LockScreenStatusSnapshot
import com.example.ui.components.PdBrandBadge
import com.example.ui.components.PdGlowingCard
import com.example.ui.components.PdGlowingIconTile
import com.example.ui.components.PdWordmarkLogo
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldStatus

@Composable
fun SettingsScreen(
    config: DepthConfig,
    lockScreenStatus: LockScreenStatusSnapshot,
    cacheSizeBytes: Long,
    onNavigateBack: () -> Unit,
    onOpenActivation: () -> Unit,
    onTestLockScreen: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenFonts: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenCustomize: () -> Unit,
    onUpdateConfig: ((DepthConfig) -> DepthConfig) -> Unit,
    onClearCache: () -> Unit,
    onResetSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val cacheKb = (cacheSizeBytes / 1024L).coerceAtLeast(0L)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val openIntent: (android.content.Intent, String) -> Unit = { intent, fallback ->
        runCatching { context.startActivity(intent) }
            .onFailure { onShowMessage(fallback) }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Lock Screen Help & Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "PD Depth Effect displays a custom Depth Effect lock screen when your device wakes, while preserving your real Android PIN, pattern, password, or biometric Keyguard.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    CapabilityLine("Lock Screen Enabled", config.lockScreenEnabled)
                    CapabilityLine("Overlay Permission", lockScreenStatus.overlayGranted)
                    CapabilityLine("Notification Access", lockScreenStatus.notificationAccessGranted)
                    CapabilityLine("Battery Optimization Ignored", lockScreenStatus.batteryOptimizationIgnored)
                    CapabilityLine("Wake Listener Running", lockScreenStatus.serviceRunning)
                    CapabilityLine("Secure System Keyguard", lockScreenStatus.isKeyguardSecure)
                    Text(
                        "Detected: ${lockScreenStatus.androidVersionLabel} (${LockScreenPermissions.manufacturerLabel()}). On devices with aggressive background limits, exclude PD Depth Effect from battery optimization for consistent wake activation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("Done") }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About PD Depth Effect") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Developer: Philipo Dickson\nCustom Android Lock Screen with on-device 3D Depth Effect segmentation. Photos, depth masks, preferences, and notification previews remain on your device with no developer backend or account required.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Optional online features: manual city weather lookup uses HTTPS to Open-Meteo, and online wallpaper discovery queries the open Wikimedia Commons API (no scraping or hardcoded keys). Google ML Kit Selfie Segmentation runs on-device and may transmit standard encrypted SDK telemetry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    Text(
                        "Open-Source Fonts (OFL / Apache 2.0): Inter, Manrope, Nunito, Outfit, Plus Jakarta Sans, DM Sans, Montserrat, Poppins, Space Grotesk, Playfair Display, Lora, Bebas Neue, JetBrains Mono.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Security & Privacy", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Photos & Depth Masks: Processed and stored locally on your device. Original imported photos are preserved without uploading.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Notifications: Read only if you enable Notification Access, kept strictly in memory to show lock-screen cards, and never persisted or transmitted.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Incoming Calls: Active or ringing calls automatically suppress the custom lock screen so you can always see and answer calls immediately.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Optional SIM Carrier Names: If you grant Phone State access, reads active carrier name and slot index only (never phone numbers, IMEI, or call logs).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Optional Weather & Online Library: Only when used, HTTPS requests go directly to Open-Meteo or Wikimedia Commons. No GPS permission is requested.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Public Privacy Policy URL:\nhttps://philipo618.github.io/PD-DEPTH-EFFECT/privacy-policy/",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            },
        )
    }

    val matches: (String) -> Boolean = { label ->
        searchQuery.isBlank() || label.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // ── Header matching Reference Image 2: ← Settings   🔍 ──────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = cs.primary,
                )
            }
            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search settings…") },
                    trailingIcon = {
                        IconButton(onClick = {
                            searchQuery = ""
                            searchOpen = false
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
            } else {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { searchOpen = true }, modifier = Modifier.testTag("settings_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search settings", tint = cs.onBackground)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // ── Real App Identity Header Card (No fake profile or PRO badge) ─
            item {
                PdGlowingCard(
                    cornerRadius = 22.dp,
                    borderColor = ElectricBlue.copy(alpha = 0.42f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAboutDialog = true },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0A1D3D)),
                        ) {
                            PdBrandBadge(size = 54.dp, cornerRadius = 27.dp)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PD Depth Effect",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "by Philipo Dickson · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val badgeColor = when {
                                lockScreenStatus.screenWakeReady -> EmeraldStatus
                                config.lockScreenEnabled -> Color(0xFFF59E0B)
                                else -> ElectricBlue
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(0.75.dp, badgeColor.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = lockScreenStatus.overallStatusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            // ── Grouped Card 1: App Preferences ──────────────────────────────
            item {
                PdGlowingCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        GroupHeaderRow(icon = Icons.Rounded.Settings, tint = Color(0xFF60A5FA), title = "App Preferences")

                        if (matches("Depth Effect 3D segmentation")) {
                            GroupedToggleRow(
                                icon = Icons.Rounded.Layers,
                                iconColor = Color(0xFF3B82F6),
                                title = "Depth Effect",
                                subtitle = "Enable 3D subject layering behind clock",
                                checked = config.depthEffectEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(depthEffectEnabled = enabled) }
                                },
                                testTag = "settings_depth_toggle",
                            )
                            GroupDivider()
                        }

                        if (matches("Parallax Motion tilt 3D")) {
                            val parallaxOn = config.sceneEffectMode != SceneEffectMode.STATIC
                            GroupedToggleRow(
                                icon = Icons.Rounded.ViewInAr,
                                iconColor = Color(0xFFA855F7),
                                title = "Parallax Motion",
                                subtitle = "Smooth motion on device tilt",
                                checked = parallaxOn,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig {
                                        it.copy(
                                            sceneEffectMode = if (enabled) SceneEffectMode.SUBTLE_PARALLAX else SceneEffectMode.STATIC
                                        )
                                    }
                                },
                                testTag = "settings_parallax_toggle",
                            )
                            GroupDivider()
                        }

                        if (matches("Clock Style Styles Fonts")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.Schedule,
                                iconColor = Color(0xFF38BDF8),
                                title = "Clock Style",
                                subtitle = "${config.clockStyle.label} · ${config.clockFont.label}",
                                onClick = onOpenFonts,
                                testTag = "settings_open_fonts",
                            )
                            GroupDivider()
                        }

                        if (matches("Themes light dark color palette")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.Palette,
                                iconColor = Color(0xFF6366F1),
                                title = "Themes",
                                subtitle = "${config.appearanceMode.label} mode · ${config.themePalette.label}",
                                onClick = onOpenTheme,
                                testTag = "settings_open_theme",
                            )
                            GroupDivider()
                        }

                        if (matches("Wallpaper background library online")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.PhotoLibrary,
                                iconColor = Color(0xFF14B8A6),
                                title = "Wallpaper",
                                subtitle = "Browse local & online backgrounds",
                                onClick = onOpenLibrary,
                                testTag = "settings_open_library",
                            )
                            GroupDivider()
                        }

                        if (matches("Customize editor caption")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.PlayArrow,
                                iconColor = EmeraldStatus,
                                title = "Customize Studio & Live Test",
                                subtitle = "Clock, caption tag & instant preview",
                                onClick = onOpenCustomize,
                                testTag = "settings_open_customize",
                            )
                        }
                    }
                }
            }

            // ── Grouped Card 2: Advanced Settings ────────────────────────────
            item {
                PdGlowingCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        GroupHeaderRow(icon = Icons.Rounded.Build, tint = Color(0xFF38BDF8), title = "Advanced Settings")

                        if (matches("Lock Screen Activation overlay wake boot")) {
                            val accent = when {
                                lockScreenStatus.screenWakeReady -> EmeraldStatus
                                config.lockScreenEnabled -> Color(0xFFF59E0B)
                                else -> ElectricBlue
                            }
                            GroupedNavRow(
                                icon = Icons.Rounded.Lock,
                                iconColor = accent,
                                title = "Lock Screen Activation",
                                subtitle = "${lockScreenStatus.overallStatusLabel} · permissions & setup",
                                onClick = onOpenActivation,
                                testTag = "settings_open_activation",
                            )
                            GroupDivider()
                        }

                        if (matches("Test Lock Screen preview")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.PlayArrow,
                                iconColor = Color(0xFF16A34A),
                                title = "Test Lock Screen",
                                subtitle = "Preview your live depth lock screen now",
                                onClick = onTestLockScreen,
                                testTag = "settings_test_lock_screen",
                            )
                            GroupDivider()
                        }

                        if (matches("Torch Camera shortcuts")) {
                            GroupedToggleRow(
                                icon = Icons.Rounded.FlashlightOn,
                                iconColor = Color(0xFFF59E0B),
                                title = "Lock Screen Shortcuts",
                                subtitle = "Show circular Torch & Camera buttons",
                                checked = config.showLockScreenShortcuts,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(showLockScreenShortcuts = enabled) }
                                },
                            )
                            GroupDivider()
                        }

                        if (matches("Notifications lock screen")) {
                            GroupedToggleRow(
                                icon = Icons.Rounded.Notifications,
                                iconColor = Color(0xFF3B82F6),
                                title = "Notifications",
                                subtitle = "Show notifications on lock screen",
                                checked = config.showNotificationsOnLock,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(showNotificationsOnLock = enabled) }
                                },
                            )
                            GroupDivider()
                        }

                        if (matches("Service notification minimize channel hide")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.NotificationsOff,
                                iconColor = Color(0xFF94A3B8),
                                title = "Minimize Service Notification",
                                subtitle = "Lower priority or hide listener banner in Android settings",
                                onClick = {
                                    openIntent(
                                        LockScreenPermissions.buildServiceChannelSettingsIntent(context),
                                        "Unable to open notification channel settings.",
                                    )
                                },
                                testTag = "settings_minimize_notification",
                            )
                            GroupDivider()
                        }

                        if (matches("Security Privacy permissions help")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.Shield,
                                iconColor = Color(0xFF60A5FA),
                                title = "Security & Privacy",
                                subtitle = "Data practices & call-safety behavior",
                                onClick = { showPrivacyDialog = true },
                                testTag = "settings_privacy_policy",
                            )
                            GroupDivider()
                            GroupedNavRow(
                                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                                iconColor = Color(0xFF38BDF8),
                                title = "Help & System Status",
                                subtitle = lockScreenStatus.androidVersionLabel,
                                onClick = { showHelpDialog = true },
                            )
                        }
                    }
                }
            }

            // ── Performance & Quality Controls ───────────────────────────────
            if (matches("Performance Quality Resolution Motion")) {
                item {
                    PdGlowingCard(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Image Quality & Performance",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                listOf(
                                    1440 to "Balanced (1440)",
                                    2160 to "Sharp (2160)",
                                    2560 to "Ultra (2560)",
                                ).forEach { (px, lbl) ->
                                    FilterChip(
                                        selected = config.maxProcessingSizePx == px,
                                        onClick = { onUpdateConfig { it.copy(maxProcessingSizePx = px) } },
                                        label = { Text(lbl) },
                                    )
                                }
                            }
                            ToggleRow(
                                title = "Respect Reduced Motion",
                                subtitle = "Disables parallax tilt when system animations are off",
                                checked = config.respectReducedMotion,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(respectReducedMotion = v) } },
                            )
                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = "Depth mask cache: $cacheKb KB",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = onClearCache,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("settings_clear_cache"),
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Clear Cache")
                                }
                                OutlinedButton(
                                    onClick = onResetSettings,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("settings_reset_all"),
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reset Style")
                                }
                            }
                        }
                    }
                }
            }

            // ── Compact About Footer Card matching Reference Image 2 ─────────
            item {
                PdGlowingCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAboutDialog = true }
                        .testTag("settings_about_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        PdGlowingIconTile(
                            icon = Icons.Rounded.Info,
                            tint = Color(0xFF38BDF8),
                            size = 34.dp,
                            cornerRadius = 17.dp,
                            iconSize = 18.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        PdWordmarkLogo(fontSizeSp = 22f)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "About PD Depth Effect",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}, licenses & privacy",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeaderRow(
    icon: ImageVector,
    tint: Color,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        thickness = 0.75.dp,
        modifier = Modifier.padding(horizontal = 14.dp),
    )
}

@Composable
private fun GroupedNavRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    val mod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = mod
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        PdGlowingIconTile(icon = icon, tint = iconColor, size = 38.dp, cornerRadius = 11.dp, iconSize = 20.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
    }
}

@Composable
private fun GroupedToggleRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        PdGlowingIconTile(icon = icon, tint = iconColor, size = 38.dp, cornerRadius = 11.dp, iconSize = 20.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

@Composable
private fun CapabilityLine(label: String, ok: Boolean) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
        Text(
            text = if (ok) "Yes" else "Not set",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (ok) Color(0xFF16A34A) else Color(0xFFF59E0B),
        )
    }
}
