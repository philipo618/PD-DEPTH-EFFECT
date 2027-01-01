package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CitySuggestion
import com.example.data.model.ClockStylePreset
import com.example.data.model.DepthConfig
import com.example.data.model.DepthProcessingState
import com.example.system.LockScreenHardwareActions
import com.example.system.rememberHardwareTorchState
import com.example.ui.components.MaskTouchUpDialog
import com.example.ui.components.PhoneDevicePreviewFrame
import com.example.ui.components.PreviewEditTarget
import com.example.ui.theme.EmeraldStatus
import com.example.ui.viewmodel.MainUiState

private val STUDIO_TABS = listOf("Clock", "Image", "Depth", "Scene")

@Composable
fun CreateScreen(
    uiState: MainUiState,
    onNavigateBack: () -> Unit,
    onOpenFonts: () -> Unit,
    onUpdateConfig: (Boolean, (DepthConfig) -> DepthConfig) -> Unit,
    onApplyStylePreset: (ClockStylePreset) -> Unit,
    onOverlapChanged: (Int, Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onImportPhotoUri: (Uri) -> Unit,
    onCreateCameraUri: () -> Uri,
    onCameraCaptured: (Boolean) -> Unit,
    onReCropActive: () -> Unit,
    onReprocessDepth: () -> Unit,
    onSaveManualMask: (android.graphics.Bitmap) -> Unit,
    onResetManualMask: () -> Unit,
    onSaveProject: (String) -> Unit,
    onOpenLivePreview: () -> Unit,
    onSearchCities: (String) -> Unit,
    onSelectCity: (CitySuggestion) -> Unit,
    onRefreshWeather: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val cfg = uiState.config
    var selectedTab by remember { mutableIntStateOf(0) }
    var gestureTarget by remember { mutableStateOf(PreviewEditTarget.CLOCK) }
    var showMaskEditor by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var projectNameInput by remember { mutableStateOf("") }
    var cityQuery by remember { mutableStateOf("") }

    val (isTorchOn, hasFlash) = rememberHardwareTorchState()

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) onImportPhotoUri(uri) },
    )
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { ok -> onCameraCaptured(ok) },
    )

    val autoDark = (uiState.depthState as? DepthProcessingState.Ready)?.autoClockDark
        ?: (uiState.depthState as? DepthProcessingState.Fallback)?.autoClockDark
        ?: false

    if (showMaskEditor && uiState.baseBitmap != null) {
        MaskTouchUpDialog(
            baseBitmap = uiState.baseBitmap,
            initialForegroundBitmap = uiState.foregroundBitmap,
            onSave = { edited ->
                showMaskEditor = false
                onSaveManualMask(edited)
            },
            onResetToAuto = {
                showMaskEditor = false
                onResetManualMask()
            },
            onDismiss = { showMaskEditor = false },
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Lock Style") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = projectNameInput,
                        onValueChange = { projectNameInput = it.take(28) },
                        singleLine = true,
                        label = { Text("Lock style name") },
                        placeholder = { Text(uiState.activeWallpaper?.title ?: "My Lock Screen") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            showSaveDialog = false
                            onOpenLivePreview()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Lock Screen Now")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showSaveDialog = false
                    onSaveProject(projectNameInput)
                    projectNameInput = ""
                }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Style")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // ── Clean Header matching Reference Panel 3: ← Customize | Undo/Redo | Save ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("create_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Customize",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onUndo, enabled = uiState.canUndo, modifier = Modifier.testTag("create_undo_button")) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = onRedo, enabled = uiState.canRedo, modifier = Modifier.testTag("create_redo_button")) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = { showSaveDialog = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(44.dp)
                    .testTag("create_save_project_button"),
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        }

        // ── Centered Realistic Portrait Phone Frame + iPhone Torch/Camera ──────
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(292.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Spacer(modifier = Modifier.width(52.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    PhoneDevicePreviewFrame(
                        targetMetrics = uiState.targetMetrics,
                        config = cfg,
                        backgroundBitmap = uiState.baseBitmap,
                        foregroundBitmap = uiState.foregroundBitmap,
                        autoClockDark = autoDark,
                        weather = uiState.weather,
                        enableAmbientMotion = false,
                        showClockOverlay = true,
                        showSafeAreaGuides = cfg.showSafeAreaGuides,
                        showCameraCutout = true,
                        showLockScreenShortcuts = cfg.showLockScreenShortcuts,
                        isTorchOn = isTorchOn,
                        onToggleTorch = {
                            if (!hasFlash) {
                                onShowMessage("Flashlight unavailable on this device.")
                            } else {
                                val ok = LockScreenHardwareActions.setTorchEnabled(context, !isTorchOn)
                                if (!ok) onShowMessage("Unable to toggle flashlight right now.")
                            }
                        },
                        onOpenCamera = {
                            val opened = LockScreenHardwareActions.launchSystemCamera(context)
                            if (!opened) {
                                cameraLauncher.launch(onCreateCameraUri())
                            }
                        },
                        editTarget = gestureTarget,
                        onUpdateConfig = onUpdateConfig,
                        onOverlapChanged = onOverlapChanged,
                        modifier = Modifier.fillMaxHeight(),
                    )
                }

                // Minimalist right tool rail
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(52.dp),
                ) {
                    StudioRailButton(
                        icon = Icons.Rounded.AddPhotoAlternate,
                        label = "Gallery",
                        active = false,
                        onClick = { openDocLauncher.launch(arrayOf("image/*")) },
                    )
                    StudioRailButton(
                        icon = Icons.Rounded.CameraAlt,
                        label = "Camera",
                        active = false,
                        onClick = { cameraLauncher.launch(onCreateCameraUri()) },
                    )
                    StudioRailButton(
                        icon = Icons.Rounded.Crop,
                        label = "Crop",
                        active = false,
                        onClick = onReCropActive,
                    )
                    StudioRailButton(
                        icon = Icons.Rounded.Brush,
                        label = "Mask",
                        active = false,
                        onClick = { if (uiState.baseBitmap != null) showMaskEditor = true },
                    )
                    StudioRailButton(
                        icon = Icons.Rounded.GridOn,
                        label = "Guides",
                        active = cfg.showSafeAreaGuides,
                        onClick = { onUpdateConfig(false) { it.copy(showSafeAreaGuides = !it.showSafeAreaGuides) } },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subtle dot indicator + honest depth status line
            val (badgeText, badgeDotColor) = when {
                !cfg.depthEffectEnabled -> "Depth off · flat clock" to cs.onSurfaceVariant
                uiState.depthState is DepthProcessingState.Processing -> "Analyzing subject mask…" to cs.primary
                !uiState.hasValidForegroundMask -> "No mask · standard clock" to Color(0xFFF59E0B)
                uiState.clockOverlapPercent > 0 -> "Overlap ${uiState.clockOverlapPercent}% · ${uiState.targetMetrics.label}" to EmeraldStatus
                else -> "Mask ready · ${uiState.targetMetrics.label}" to EmeraldStatus
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(badgeDotColor))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Gesture target pills: BG / Subject / Clock + Full Preview
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                PreviewEditTarget.entries.forEach { target ->
                    FilterChip(
                        selected = gestureTarget == target,
                        onClick = { gestureTarget = target },
                        shape = RoundedCornerShape(50),
                        label = { Text(target.label, fontSize = 11.sp) },
                        modifier = Modifier.testTag("gesture_target_${target.name.lowercase()}"),
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = onOpenLivePreview,
                    shape = RoundedCornerShape(50),
                    leadingIcon = { Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Test Lock", fontSize = 11.sp) },
                    modifier = Modifier.testTag("create_preview_button"),
                )
            }
        }

        // ── Clean 4-Tab Underline Row matching Reference Panel 3 ───────────────
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
        ) {
            STUDIO_TABS.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            title,
                            fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    },
                    modifier = Modifier.testTag("create_tab_${title.lowercase()}"),
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            item(key = selectedTab) {
                when (selectedTab) {
                    0 -> ClockTabContent(
                        uiState = uiState,
                        cityQuery = cityQuery,
                        onCityQueryChange = { cityQuery = it },
                        onUpdateConfig = onUpdateConfig,
                        onApplyStylePreset = onApplyStylePreset,
                        onOpenAllFonts = onOpenFonts,
                        onSearchCities = onSearchCities,
                        onSelectCity = onSelectCity,
                        onRefreshWeather = onRefreshWeather,
                    )
                    1 -> ImageTabContent(
                        cfg = cfg,
                        onUpdateConfig = onUpdateConfig,
                        onPickGallery = { openDocLauncher.launch(arrayOf("image/*")) },
                        onOpenCamera = { cameraLauncher.launch(onCreateCameraUri()) },
                        onReCropActive = onReCropActive,
                    )
                    2 -> DepthTabContent(
                        uiState = uiState,
                        onUpdateConfig = onUpdateConfig,
                        onReprocessDepth = onReprocessDepth,
                        onOpenMaskEditor = { if (uiState.baseBitmap != null) showMaskEditor = true },
                    )
                    else -> SceneTabContent(
                        cfg = cfg,
                        onUpdateConfig = onUpdateConfig,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioRailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) cs.primary.copy(alpha = 0.16f) else cs.surface,
        border = BorderStroke(1.dp, if (active) cs.primary else cs.outlineVariant),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clickable(onClick = onClick)
            .testTag("studio_tool_${label.lowercase()}"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) cs.primary else cs.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
