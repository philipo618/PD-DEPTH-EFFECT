package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.DepthConfig
import com.example.data.model.SceneEffectMode
import com.example.system.LockScreenPermissions
import com.example.system.LockScreenStatusSnapshot
import com.example.ui.components.PdBrandBadge
import com.example.ui.components.PdBubbleInsetRow
import com.example.ui.components.PdBubbleSwitch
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
    val isDark = cs.background.luminance() < 0.35f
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
        // ── Header over diagonal aurora streak: ← Settings   🔍 ──────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFF38A5FF),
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
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { searchOpen = true }, modifier = Modifier.testTag("settings_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search settings", tint = cs.onBackground)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // ── Glossy Identity Bubble Card (Real app badge, no fake profile/PRO) ─
            item {
                PdGlowingCard(
                    cornerRadius = 24.dp,
                    borderColor = Color(0xFF4B9EFF),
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
                                .size(66.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = CircleShape,
                                    ambientColor = ElectricBlue,
                                    spotColor = Color(0xFF38BDF8),
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF194B9B), Color(0xFF071630))
                                    )
                                )
                                .border(
                                    width = 2.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(Color(0xFF8CD0FF), Color(0xFF1E6DFF))
                                    ),
                                    shape = CircleShape,
                                ),
                        ) {
                            PdBrandBadge(size = 56.dp, cornerRadius = 28.dp)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PD Depth Effect",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "Philipo Dickson · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val badgeColor = when {
                                lockScreenStatus.screenWakeReady -> EmeraldStatus
                                config.lockScreenEnabled -> Color(0xFFF59E0B)
                                else -> Color(0xFF38A5FF)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeColor.copy(alpha = 0.18f),
                                border = BorderStroke(0.9.dp, badgeColor.copy(alpha = 0.58f)),
                            ) {
                                Text(
                                    text = lockScreenStatus.overallStatusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color(0xFFBBD7FF),
                        )
                    }
                }
            }

            // ── Grouped Bubble Card 1: App Preferences ────────────────────────
            item {
                PdGlowingCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        GroupHeaderRow(icon = Icons.Rounded.Settings, tint = Color(0xFF60A5FA), title = "App Preferences")

                        if (matches("Depth Effect 3D segmentation")) {
                            GroupedToggleRow(
                                icon = Icons.Rounded.Layers,
                                iconColor = Color(0xFF2B8DFF),
                                title = "Depth Effect",
                                subtitle = "Enable 3D depth and layering",
                                checked = config.depthEffectEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(depthEffectEnabled = enabled) }
                                },
                                testTag = "settings_depth_toggle",
                            )
                        }

                        if (matches("Parallax Motion tilt 3D")) {
                            val parallaxOn = config.sceneEffectMode != SceneEffectMode.STATIC
                            GroupedToggleRow(
                                icon = Icons.Rounded.ViewInAr,
                                iconColor = Color(0xFF4F8BFF),
                                title = "Parallax Motion",
                                subtitle = "Smooth motion on device move",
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
                        }

                        if (matches("Themes light dark color palette")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.Palette,
                                iconColor = Color(0xFF7B6CFF),
                                title = "Themes",
                                subtitle = "${config.appearanceMode.label} mode · ${config.themePalette.label}",
                                onClick = onOpenTheme,
                                testTag = "settings_open_theme",
                            )
                        }

                        if (matches("Wallpaper background library online")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.PhotoLibrary,
                                iconColor = Color(0xFF14D8B4),
                                title = "Wallpaper",
                                subtitle = "Select local or online wallpaper",
                                onClick = onOpenLibrary,
                                testTag = "settings_open_library",
                            )
                        }

                        if (matches("Customize editor caption")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.PlayArrow,
                                iconColor = EmeraldStatus,
                                title = "Customize Studio",
                                subtitle = "Clock, captions & live preview",
                                onClick = onOpenCustomize,
                                testTag = "settings_open_customize",
                            )
                        }
                    }
                }
            }

            // ── Grouped Bubble Card 2: Advanced Settings ──────────────────────
            item {
                PdGlowingCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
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
                        }

                        if (matches("Test Lock Screen preview")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.PlayArrow,
                                iconColor = Color(0xFF22C55E),
                                title = "Test Lock Screen",
                                subtitle = "Preview your live depth lock screen",
                                onClick = onTestLockScreen,
                                testTag = "settings_test_lock_screen",
                            )
                        }

                        if (matches("Torch Camera shortcuts")) {
                            GroupedToggleRow(
                                icon = Icons.Rounded.FlashlightOn,
                                iconColor = Color(0xFFFBBF24),
                                title = "Lock Screen Shortcuts",
                                subtitle = "Show Torch & Camera buttons",
                                checked = config.showLockScreenShortcuts,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(showLockScreenShortcuts = enabled) }
                                },
                            )
                        }

                        if (matches("Notifications lock screen")) {
                            GroupedToggleRow(
                                icon = Icons.Rounded.Notifications,
                                iconColor = Color(0xFF3B9CFF),
                                title = "Notifications",
                                subtitle = "Show notifications on lock screen",
                                checked = config.showNotificationsOnLock,
                                onCheckedChange = { enabled ->
                                    onUpdateConfig { it.copy(showNotificationsOnLock = enabled) }
                                },
                            )
                        }

                        if (matches("Service notification minimize channel hide")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.NotificationsOff,
                                iconColor = Color(0xFF94A3B8),
                                title = "Service Notification",
                                subtitle = "Minimize or hide listener banner",
                                onClick = {
                                    openIntent(
                                        LockScreenPermissions.buildServiceChannelSettingsIntent(context),
                                        "Unable to open notification channel settings.",
                                    )
                                },
                                testTag = "settings_minimize_notification",
                            )
                        }

                        if (matches("Security Privacy permissions help")) {
                            GroupedNavRow(
                                icon = Icons.Rounded.Shield,
                                iconColor = Color(0xFF38A5FF),
                                title = "Security & Privacy",
                                subtitle = "Manage permissions & call safety",
                                onClick = { showPrivacyDialog = true },
                                testTag = "settings_privacy_policy",
                            )
                            GroupedNavRow(
                                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                                iconColor = Color(0xFF60A5FA),
                                title = "Help & System Status",
                                subtitle = lockScreenStatus.androidVersionLabel,
                                onClick = { showHelpDialog = true },
                            )
                        }
                    }
                }
            }

            // ── Image Quality & Performance Bubble Card ───────────────────────
            if (matches("Performance Quality Resolution Motion")) {
                item {
                    PdGlowingCard(
                        cornerRadius = 22.dp,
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
                                    val selected = config.maxProcessingSizePx == px
                                    val chipShape = RoundedCornerShape(50)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(chipShape)
                                            .background(
                                                if (selected) {
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFF33A3FF), Color(0xFF1565F5))
                                                    )
                                                } else if (isDark) {
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFF15294F), Color(0xFF0A1730))
                                                    )
                                                } else {
                                                    Brush.verticalGradient(
                                                        listOf(cs.surfaceVariant, cs.surfaceVariant)
                                                    )
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) Color(0xFF9CD4FF) else cs.outlineVariant.copy(alpha = 0.55f),
                                                shape = chipShape,
                                            )
                                            .clickable { onUpdateConfig { it.copy(maxProcessingSizePx = px) } }
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else cs.onSurface,
                                        )
                                    }
                                }
                            }
                            ToggleRow(
                                title = "Respect Reduced Motion",
                                subtitle = "Disables parallax tilt when system animations are off",
                                checked = config.respectReducedMotion,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(respectReducedMotion = v) } },
                            )
                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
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

            // ── Compact About PD Depth Effect Bubble Card ─────────────────────
            item {
                PdGlowingCard(
                    cornerRadius = 20.dp,
                    borderColor = Color(0xFF428BFF),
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
                            size = 36.dp,
                            cornerRadius = 18.dp,
                            iconSize = 18.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A1B38))
                                .border(0.8.dp, ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            PdWordmarkLogo(fontSizeSp = 19f)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "About PD Depth Effect",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "App version ${BuildConfig.VERSION_NAME}, terms and more",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color(0xFFBBD7FF),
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
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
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
    PdBubbleInsetRow(
        cornerRadius = 16.dp,
        accentGlow = iconColor.copy(alpha = 0.72f),
        onClick = onClick,
        modifier = mod,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            PdGlowingIconTile(icon = icon, tint = iconColor, size = 40.dp, cornerRadius = 12.dp, iconSize = 20.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color(0xFFBBD7FF))
        }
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
    PdBubbleInsetRow(
        cornerRadius = 16.dp,
        accentGlow = if (checked) ElectricBlue else iconColor.copy(alpha = 0.55f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        ) {
            PdGlowingIconTile(icon = icon, tint = iconColor, size = 40.dp, cornerRadius = 12.dp, iconSize = 20.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            PdBubbleSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            )
        }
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
