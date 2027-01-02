package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.system.PinterestAppHelper
import com.example.ui.components.PdSapphireBackdrop
import com.example.ui.components.WallpaperCropDialog
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.EffectsScreen
import com.example.ui.screens.FontsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LivePreviewScreen
import com.example.ui.screens.LockScreenActivationScreen
import com.example.ui.screens.SceneEffectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemeScreen
import com.example.ui.theme.PDDepthTheme
import com.example.ui.viewmodel.MainViewModel

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BACKGROUNDS(R.string.nav_gallery, Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_library"),
    CUSTOMIZE(R.string.nav_create, Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh, "nav_create"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
}

enum class AppSubScreen {
    ACTIVATION,
    EFFECTS,
    SCENE_EFFECT,
    FONTS,
    THEME,
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialActivation = intent?.getBooleanExtra(EXTRA_OPEN_ACTIVATION, false) == true
        handleIncomingShareIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val onlineState by viewModel.onlineState.collectAsStateWithLifecycle()
            val pendingCrop by viewModel.pendingCrop.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            var activeTab by remember { mutableStateOf(AppTab.HOME) }
            val subBackStack = remember {
                mutableStateListOf<AppSubScreen>().apply {
                    if (initialActivation) add(AppSubScreen.ACTIVATION)
                }
            }

            fun openSubScreen(screen: AppSubScreen) {
                if (subBackStack.lastOrNull() != screen) {
                    subBackStack.add(screen)
                }
            }

            fun popSubScreen() {
                if (subBackStack.isNotEmpty()) {
                    subBackStack.removeAt(subBackStack.lastIndex)
                }
            }

            fun selectTab(tab: AppTab) {
                subBackStack.clear()
                activeTab = tab
            }

            LaunchedEffect(Unit) {
                viewModel.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
            }

            PDDepthTheme(
                palette = uiState.config.themePalette,
                appearanceMode = uiState.config.appearanceMode,
            ) {
                val cs = MaterialTheme.colorScheme
                val isDark = cs.background.luminance() < 0.35f
                val activeSub = subBackStack.lastOrNull()

                pendingCrop?.let { cropReq ->
                    WallpaperCropDialog(
                        sourceBitmap = cropReq.bitmap,
                        initialLabel = cropReq.initialLabel,
                        accentColor = cs.primary,
                        onConfirmCrop = { cropped, label -> viewModel.confirmCropAndApply(cropped, label) },
                        onDismiss = { viewModel.cancelPendingCrop() },
                    )
                }

                PdSapphireBackdrop(modifier = Modifier.fillMaxSize()) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            bottomBar = {
                                if (!useRail) {
                                    val dockShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                                    val dockGlow = if (isDark) cs.primary else cs.outline
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isDark) {
                                                    Modifier.shadow(
                                                        elevation = 16.dp,
                                                        shape = dockShape,
                                                        ambientColor = dockGlow.copy(alpha = 0.45f),
                                                        spotColor = dockGlow.copy(alpha = 0.60f),
                                                    )
                                                } else Modifier
                                            )
                                            .clip(dockShape)
                                            .background(
                                                if (isDark) {
                                                    Brush.verticalGradient(
                                                        colorStops = arrayOf(
                                                            0.0f to Color(0xFF102447).copy(alpha = 0.96f),
                                                            0.42f to Color(0xFF07132A).copy(alpha = 0.98f),
                                                            1.0f to Color(0xFF030A18),
                                                        )
                                                    )
                                                } else {
                                                    Brush.verticalGradient(
                                                        listOf(cs.surface, cs.surface)
                                                    )
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        if (isDark) Color(0xFF7CC4FF).copy(alpha = 0.56f) else cs.outlineVariant,
                                                        Color.Transparent,
                                                    )
                                                ),
                                                shape = dockShape,
                                            )
                                            .drawWithContent {
                                                drawContent()
                                                if (isDark) {
                                                    // Glossy curved specular crest along top of bubble dock
                                                    drawLine(
                                                        brush = Brush.horizontalGradient(
                                                            listOf(
                                                                Color.Transparent,
                                                                Color.White.copy(alpha = 0.36f),
                                                                Color(0xFF93C5FD).copy(alpha = 0.48f),
                                                                Color.White.copy(alpha = 0.36f),
                                                                Color.Transparent,
                                                            )
                                                        ),
                                                        start = Offset(size.width * 0.12f, 1.dp.toPx()),
                                                        end = Offset(size.width * 0.88f, 1.dp.toPx()),
                                                        strokeWidth = 1.5.dp.toPx(),
                                                        cap = StrokeCap.Round,
                                                    )
                                                }
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .windowInsetsPadding(WindowInsets.navigationBars)
                                                .height(68.dp)
                                                .padding(horizontal = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AppTab.entries.forEach { tab ->
                                                val selected = activeSub == null && activeTab == tab
                                                val label = stringResource(tab.labelRes)
                                                val activeTint = Color(0xFF38A5FF)
                                                val tint = if (selected) {
                                                    if (isDark) activeTint else cs.primary
                                                } else {
                                                    if (isDark) Color(0xFFBFD4F5).copy(alpha = 0.72f) else cs.onSurfaceVariant
                                                }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .height(64.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable { selectTab(tab) }
                                                        .testTag(tab.testTag),
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.size(34.dp),
                                                    ) {
                                                        if (selected && isDark) {
                                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                                drawCircle(
                                                                    brush = Brush.radialGradient(
                                                                        colors = listOf(
                                                                            activeTint.copy(alpha = 0.42f),
                                                                            activeTint.copy(alpha = 0.08f),
                                                                            Color.Transparent,
                                                                        )
                                                                    ),
                                                                    radius = size.minDimension * 0.72f,
                                                                )
                                                            }
                                                        }
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = label,
                                                            tint = tint,
                                                            modifier = Modifier.size(24.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = label,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = tint,
                                                        maxLines = 1,
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .width(if (selected) 34.dp else 0.dp)
                                                            .height(3.dp)
                                                            .then(
                                                                if (selected && isDark) {
                                                                    Modifier.shadow(
                                                                        elevation = 6.dp,
                                                                        shape = RoundedCornerShape(50),
                                                                        ambientColor = activeTint,
                                                                        spotColor = activeTint,
                                                                    )
                                                                } else Modifier
                                                            )
                                                            .clip(RoundedCornerShape(50))
                                                            .background(
                                                                if (selected) {
                                                                    Brush.horizontalGradient(
                                                                        listOf(Color(0xFF1A7BFF), Color(0xFF56C2FF))
                                                                    )
                                                                } else {
                                                                    Brush.horizontalGradient(
                                                                        listOf(Color.Transparent, Color.Transparent)
                                                                    )
                                                                }
                                                            ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = if (isDark) Color(0xFF061022).copy(alpha = 0.94f) else cs.surface,
                                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val selected = activeSub == null && activeTab == tab
                                            val label = stringResource(tab.labelRes)
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = label,
                                                    )
                                                },
                                                label = { Text(label) },
                                                modifier = Modifier.testTag(tab.testTag),
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    when (activeSub) {
                                        AppSubScreen.ACTIVATION -> LockScreenActivationScreen(
                                            config = uiState.config,
                                            status = uiState.lockScreenStatus,
                                            onNavigateBack = ::popSubScreen,
                                            onToggleLockScreenEnabled = viewModel::setLockScreenEnabled,
                                            onUpdateConfig = { fn -> viewModel.updateConfig(false, fn) },
                                            onRefreshStatus = viewModel::refreshLockScreenStatus,
                                            onTestLockScreen = { viewModel.launchTestLockScreen(this@MainActivity) },
                                            onShowMessage = viewModel::emitMessage,
                                        )

                                        AppSubScreen.EFFECTS -> EffectsScreen(
                                            uiState = uiState,
                                            onNavigateBack = ::popSubScreen,
                                            onOpenSceneEffect = { openSubScreen(AppSubScreen.SCENE_EFFECT) },
                                            onUpdateConfig = { fn -> viewModel.updateConfig(true, fn) },
                                        )

                                        AppSubScreen.SCENE_EFFECT -> SceneEffectScreen(
                                            uiState = uiState,
                                            onNavigateBack = ::popSubScreen,
                                            onUpdateConfig = { fn -> viewModel.updateConfig(true, fn) },
                                        )

                                        AppSubScreen.FONTS -> FontsScreen(
                                            config = uiState.config,
                                            onSelectStyle = viewModel::applyClockStylePreset,
                                            onSelectFont = { font ->
                                                viewModel.updateConfig(true) { it.copy(clockFont = font) }
                                            },
                                            onUpdateConfig = { fn -> viewModel.updateConfig(true, fn) },
                                            onNavigateBack = ::popSubScreen,
                                        )

                                        AppSubScreen.THEME -> ThemeScreen(
                                            config = uiState.config,
                                            onNavigateBack = ::popSubScreen,
                                            onUpdateConfig = { fn -> viewModel.updateConfig(false, fn) },
                                        )

                                        null -> when (activeTab) {
                                            AppTab.HOME -> HomeScreen(
                                                uiState = uiState,
                                                onOpenActivation = { openSubScreen(AppSubScreen.ACTIVATION) },
                                                onTestLockScreen = { viewModel.launchTestLockScreen(this@MainActivity) },
                                                onOpenCreate = { selectTab(AppTab.CUSTOMIZE) },
                                                onOpenEffects = { openSubScreen(AppSubScreen.EFFECTS) },
                                                onOpenSceneEffect = { openSubScreen(AppSubScreen.SCENE_EFFECT) },
                                                onOpenLibrary = { selectTab(AppTab.BACKGROUNDS) },
                                                onOpenThemes = { openSubScreen(AppSubScreen.THEME) },
                                                onOpenFonts = { openSubScreen(AppSubScreen.FONTS) },
                                                onOpenSettings = { selectTab(AppTab.SETTINGS) },
                                                onOpenLivePreview = { viewModel.setLivePreviewVisible(true) },
                                                onSelectWallpaper = viewModel::selectWallpaper,
                                                onOpenProject = { proj ->
                                                    viewModel.openProject(proj)
                                                    selectTab(AppTab.CUSTOMIZE)
                                                },
                                            )

                                            AppTab.BACKGROUNDS -> LibraryScreen(
                                                wallpapers = uiState.wallpapers,
                                                projects = uiState.projects,
                                                selectedWallpaperId = uiState.config.selectedWallpaperId,
                                                favoriteWallpaperIds = uiState.config.favoriteWallpaperIds,
                                                onlineState = onlineState,
                                                onToggleFavorite = viewModel::toggleFavoriteWallpaper,
                                                onSelectWallpaper = { wp ->
                                                    viewModel.selectWallpaper(wp)
                                                    selectTab(AppTab.CUSTOMIZE)
                                                },
                                                onImportPhotoUri = { uri -> viewModel.startGalleryCropImport(uri) },
                                                onCreateCameraUri = viewModel::createCameraCaptureUri,
                                                onCameraCaptured = viewModel::handleCameraCaptureResult,
                                                onReCropActive = viewModel::startReCropActiveWallpaper,
                                                onDeleteCustomWallpaper = viewModel::deleteUserWallpaper,
                                                onOpenProject = { proj ->
                                                    viewModel.openProject(proj)
                                                    selectTab(AppTab.CUSTOMIZE)
                                                },
                                                onDuplicateProject = viewModel::duplicateProject,
                                                onDeleteProject = viewModel::deleteProject,
                                                onPreviewAndApplyProject = { proj ->
                                                    viewModel.openProject(proj)
                                                    viewModel.launchTestLockScreen(this@MainActivity)
                                                },
                                                onSelectOnlineCategory = viewModel::selectOnlineCategory,
                                                onSearchOnline = viewModel::searchOnlineWallpapers,
                                                onLoadOnline = viewModel::loadOnlineWallpapers,
                                                onDownloadOnline = viewModel::downloadAndOptionallyApplyOnline,
                                                onShowMessage = viewModel::emitMessage,
                                            )

                                            AppTab.CUSTOMIZE -> CreateScreen(
                                                uiState = uiState,
                                                onNavigateBack = { selectTab(AppTab.HOME) },
                                                onOpenFonts = { openSubScreen(AppSubScreen.FONTS) },
                                                onUpdateConfig = { record, fn -> viewModel.updateConfig(record, fn) },
                                                onApplyStylePreset = viewModel::applyClockStylePreset,
                                                onOverlapChanged = viewModel::updateOverlapMetrics,
                                                onUndo = viewModel::undoConfig,
                                                onRedo = viewModel::redoConfig,
                                                onImportPhotoUri = { uri -> viewModel.startGalleryCropImport(uri) },
                                                onCreateCameraUri = viewModel::createCameraCaptureUri,
                                                onCameraCaptured = viewModel::handleCameraCaptureResult,
                                                onReCropActive = viewModel::startReCropActiveWallpaper,
                                                onReprocessDepth = viewModel::reprocessCurrentWallpaper,
                                                onSaveManualMask = viewModel::saveManualMask,
                                                onResetManualMask = viewModel::resetManualMask,
                                                onSaveProject = viewModel::saveCurrentAsLockStyle,
                                                onOpenLivePreview = { viewModel.launchTestLockScreen(this@MainActivity) },
                                                onSearchCities = viewModel::searchWeatherCities,
                                                onSelectCity = viewModel::selectWeatherCity,
                                                onRefreshWeather = { viewModel.refreshWeather() },
                                                onShowMessage = viewModel::emitMessage,
                                            )

                                            AppTab.SETTINGS -> SettingsScreen(
                                                config = uiState.config,
                                                lockScreenStatus = uiState.lockScreenStatus,
                                                cacheSizeBytes = uiState.cacheSizeBytes,
                                                onNavigateBack = { selectTab(AppTab.HOME) },
                                                onOpenActivation = { openSubScreen(AppSubScreen.ACTIVATION) },
                                                onTestLockScreen = { viewModel.launchTestLockScreen(this@MainActivity) },
                                                onOpenTheme = { openSubScreen(AppSubScreen.THEME) },
                                                onOpenFonts = { openSubScreen(AppSubScreen.FONTS) },
                                                onOpenLibrary = { selectTab(AppTab.BACKGROUNDS) },
                                                onOpenCustomize = { selectTab(AppTab.CUSTOMIZE) },
                                                onUpdateConfig = { fn -> viewModel.updateConfig(false, fn) },
                                                onClearCache = viewModel::clearDepthCache,
                                                onResetSettings = viewModel::resetVisualSettings,
                                                onShowMessage = viewModel::emitMessage,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.showLivePreview,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        LivePreviewScreen(
                            uiState = uiState,
                            onClose = { viewModel.setLivePreviewVisible(false) },
                            onDismissNotification = viewModel::dismissNotification,
                            onShowMessage = viewModel::emitMessage,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(incoming: Intent?) {
        if (incoming == null || incoming.action != Intent.ACTION_SEND) return
        val mime = incoming.type.orEmpty()
        when {
            mime.startsWith("image/") -> {
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM)
                } ?: incoming.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri

                if (streamUri != null) {
                    val label = PinterestAppHelper.resolveSharedImageLabel(incoming)
                    viewModel.startGalleryCropImport(streamUri, initialLabel = label)
                    // Consume action so configuration changes do not re-open the crop dialog.
                    incoming.action = Intent.ACTION_MAIN
                } else {
                    viewModel.emitMessage("Could not read shared image. Save it in Pinterest, then tap Add Photo.")
                    incoming.action = Intent.ACTION_MAIN
                }
            }

            mime == "text/plain" -> {
                val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT)
                if (PinterestAppHelper.isPinterestLink(sharedText)) {
                    viewModel.emitMessage(
                        "Pinterest link received! In Pinterest tap ⋮ → Download image, then tap Add Photo or Share the image to PD Depth Effect."
                    )
                } else if (!sharedText.isNullOrBlank()) {
                    viewModel.emitMessage("To use a wallpaper here, share the image file directly or save it and tap Add Photo.")
                }
                incoming.action = Intent.ACTION_MAIN
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_ACTIVATION = "extra_open_activation"
    }
}
