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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.DepthConfig
import com.example.system.LockScreenStatusSnapshot
import com.example.ui.components.PdBrandBadge
import com.example.ui.theme.EmeraldStatus

@Composable
fun SettingsScreen(
    config: DepthConfig,
    lockScreenStatus: LockScreenStatusSnapshot,
    cacheSizeBytes: Long,
    onOpenActivation: () -> Unit,
    onTestLockScreen: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenFonts: () -> Unit,
    onOpenCustomize: () -> Unit,
    onUpdateConfig: ((DepthConfig) -> DepthConfig) -> Unit,
    onClearCache: () -> Unit,
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val cacheKb = (cacheSizeBytes / 1024L).coerceAtLeast(0L)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Lock Screen Help & Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "PD Depth Effect displays a custom Depth Effect lock screen when your device wakes, while preserving your real Android/Samsung PIN, pattern, password, or fingerprint Keyguard.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    CapabilityLine("Lock Screen Enabled", config.lockScreenEnabled)
                    CapabilityLine("Overlay Permission (Android 10+)", lockScreenStatus.overlayGranted)
                    CapabilityLine("Notification Access", lockScreenStatus.notificationAccessGranted)
                    CapabilityLine("Battery Optimization Ignored", lockScreenStatus.batteryOptimizationIgnored)
                    CapabilityLine("Wake Listener Running", lockScreenStatus.serviceRunning)
                    CapabilityLine("Secure System Keyguard", lockScreenStatus.isKeyguardSecure)
                    Text(
                        "On Samsung Galaxy S9+ (Android 10), grant Overlay permission and add PD Depth Effect to Device Care → Sleeping apps exclusions for reliable wake activation.",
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
                    Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Custom Android Lock Screen with on-device 3D Depth Effect segmentation. Photos, depth masks, preferences, and notification previews stay on your device with no developer backend or account. Optional city weather requests use HTTPS to Open-Meteo, and Google ML Kit transmits encrypted performance and diagnostic telemetry (including per-installation diagnostic IDs).",
                        style = MaterialTheme.typography.bodySmall,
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
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Photos & Depth Masks: Processed and cached locally on your device. Never uploaded to developer servers.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Notifications: Read only if you enable Notification Access, kept strictly in memory to display lock-screen cards, and never stored or transmitted.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Optional SIM Carrier Names: If you grant Phone State access, reads active carrier name and slot index only (never phone numbers, IMEI, or call logs).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Optional Weather: Only when you search a city, the city name and selected coordinates are sent over HTTPS to Open-Meteo. No GPS permission is requested.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "• Google ML Kit Telemetry: On-device Selfie Segmentation does not send images to Google, but the SDK transmits encrypted performance and diagnostic telemetry (device/app info, latency, error codes).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Public Privacy Policy URL:\nhttps://philipo618.github.io/PD-DEPTH-EFFECT/privacy-policy/ (enable GitHub Pages on docs/ to publish live)",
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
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
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { searchOpen = true }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search settings")
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // Brand Header Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAboutDialog = true },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        PdBrandBadge(size = 48.dp, cornerRadius = 14.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PD Depth Effect", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
                            Text("Custom Lock Screen · v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }
            }

            // Lock Screen Activation Section (Highest Priority)
            item {
                Text("Lock Screen", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (matches("Lock Screen Activation overlay notification wake boot")) {
                        val accent = when {
                            lockScreenStatus.screenWakeReady -> EmeraldStatus
                            config.lockScreenEnabled -> Color(0xFFF59E0B)
                            else -> Color(0xFF2185FF)
                        }
                        SettingsNavRow(
                            icon = Icons.Rounded.Lock,
                            iconColor = accent,
                            title = "Lock Screen Activation",
                            subtitle = lockScreenStatus.overallStatusLabel + " · permissions & wake setup",
                            onClick = onOpenActivation,
                            testTag = "settings_open_activation",
                        )
                    }
                    if (matches("Test Lock Screen preview")) {
                        SettingsNavRow(
                            icon = Icons.Rounded.PlayArrow,
                            iconColor = Color(0xFF16A34A),
                            title = "Test Lock Screen",
                            subtitle = "Launch the live depth lock screen immediately",
                            onClick = onTestLockScreen,
                            testTag = "settings_test_lock_screen",
                        )
                    }
                }
            }

            // Appearance Section
            item {
                Text("Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (matches("Theme light dark color")) {
                        SettingsNavRow(
                            icon = Icons.Rounded.WbSunny,
                            iconColor = Color(0xFFF59E0B),
                            title = "Theme",
                            subtitle = "${config.appearanceMode.label} mode · ${config.themePalette.label}",
                            onClick = onOpenTheme,
                            testTag = "settings_open_theme",
                        )
                    }
                    if (matches("Font Library fonts")) {
                        SettingsNavRow(
                            icon = Icons.Rounded.FontDownload,
                            iconColor = Color(0xFFEC4899),
                            title = "Font Library",
                            subtitle = "Explore 13 bundled fonts (${config.clockFont.label})",
                            onClick = onOpenFonts,
                            testTag = "settings_open_fonts",
                        )
                    }
                    if (matches("Clock Style customize")) {
                        SettingsNavRow(
                            icon = Icons.Rounded.Schedule,
                            iconColor = Color(0xFF6366F1),
                            title = "Clock Style",
                            subtitle = "Customize lock screen clock & layers",
                            onClick = onOpenCustomize,
                            testTag = "settings_open_customize",
                        )
                    }
                    if (matches("Background Blur")) {
                        val blurOn = config.backgroundBlurRadius >= 1f
                        SettingsToggleRow(
                            icon = Icons.Rounded.BlurOn,
                            iconColor = Color(0xFF64748B),
                            title = "Background Blur",
                            subtitle = "Add smooth blur behind foreground subject",
                            checked = blurOn,
                            onCheckedChange = { enabled ->
                                onUpdateConfig { it.copy(backgroundBlurRadius = if (enabled) 10f else 0f) }
                            },
                        )
                    }
                    if (matches("Torch Camera shortcuts lock screen")) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.FlashlightOn,
                            iconColor = Color(0xFF2185FF),
                            title = "Lock Screen Shortcuts",
                            subtitle = "Show iPhone-style Torch & Camera buttons",
                            checked = config.showLockScreenShortcuts,
                            onCheckedChange = { enabled ->
                                onUpdateConfig { it.copy(showLockScreenShortcuts = enabled) }
                            },
                        )
                    }
                }
            }

            // Performance Section
            if (matches("Performance Processing Resolution Motion")) {
                item {
                    Text("Performance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)
                    Spacer(modifier = Modifier.height(6.dp))
                    StudioSectionCard("Depth Processing & Motion") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            listOf(720 to "Fast (720)", 1080 to "Balanced (1080)", 1440 to "Sharp (1440)").forEach { (px, lbl) ->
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
                    }
                }
            }

            // More Options Section
            item {
                Text("More Options", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onBackground)
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        iconColor = Color(0xFF3B82F6),
                        title = "Help & Capabilities",
                        subtitle = "Activation guide & Android 10 status",
                        onClick = { showHelpDialog = true },
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.PrivacyTip,
                        iconColor = Color(0xFF6366F1),
                        title = "Privacy Policy",
                        subtitle = "Data practices & hosted URL status",
                        onClick = { showPrivacyDialog = true },
                        testTag = "settings_privacy_policy",
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.Info,
                        iconColor = Color(0xFF0D9488),
                        title = "About App",
                        subtitle = "Licenses, telemetry notice & version info",
                        onClick = { showAboutDialog = true },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Depth mask cache: $cacheKb KB", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    val mod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = mod.fillMaxWidth().clickable(onClick = onClick),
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
                    .background(iconColor.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.14f)),
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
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
