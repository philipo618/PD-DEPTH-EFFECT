package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PDDepthApplication
import com.example.data.model.ClockStylePreset
import com.example.data.model.CitySuggestion
import com.example.data.model.DepthConfig
import com.example.data.model.DepthProcessingState
import com.example.data.model.DepthProject
import com.example.data.model.SegmentationMode
import com.example.data.model.TargetDeviceMetrics
import com.example.data.model.WallpaperItem
import com.example.data.model.WeatherSnapshot
import com.example.data.wallpaper.OnlineFeedResult
import com.example.data.wallpaper.OnlineWallpaperCategory
import com.example.data.wallpaper.OnlineWallpaperItem
import com.example.lockscreen.LockScreenActivity
import com.example.lockscreen.LockScreenService
import com.example.notifications.LockNotificationItem
import com.example.notifications.NotificationRepository
import com.example.system.LockScreenPermissions
import com.example.system.LockScreenStatusSnapshot
import com.example.wallpaper.DepthCompositionEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PendingCropRequest(
    val sourceUri: Uri?,
    val bitmap: Bitmap,
    val initialLabel: String,
    val replaceWallpaperId: String? = null,
)

data class MainUiState(
    val config: DepthConfig = DepthConfig(),
    val wallpapers: List<WallpaperItem> = emptyList(),
    val projects: List<DepthProject> = emptyList(),
    val activeWallpaper: WallpaperItem? = null,
    val baseBitmap: Bitmap? = null,
    val foregroundBitmap: Bitmap? = null,
    val depthState: DepthProcessingState = DepthProcessingState.Idle,
    val weather: WeatherSnapshot? = null,
    val weatherLoading: Boolean = false,
    val cityResults: List<CitySuggestion> = emptyList(),
    val lockScreenStatus: LockScreenStatusSnapshot = LockScreenStatusSnapshot(
        isEnabledInApp = false,
        overlayGranted = false,
        notificationAccessGranted = false,
        batteryOptimizationIgnored = false,
        postNotificationsGranted = true,
        serviceRunning = false,
        isKeyguardSecure = false,
        isSamsungDevice = false,
        androidVersionLabel = "",
        screenWakeReady = false,
        needsOverlayForBal = true,
    ),
    val activeNotifications: List<LockNotificationItem> = emptyList(),
    val cacheSizeBytes: Long = 0L,
    val showLivePreview: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val targetMetrics: TargetDeviceMetrics = TargetDeviceMetrics(1080, 2340, 9f / 19.5f, "9:19.5"),
    val clockOverlapPercent: Int = 0,
    val hasValidForegroundMask: Boolean = false,
)

data class OnlineDiscoveryState(
    val selectedCategory: OnlineWallpaperCategory = OnlineWallpaperCategory.FEATURED,
    val query: String = "",
    val items: List<OnlineWallpaperItem> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val nextOffset: Int? = null,
    val hasMore: Boolean = false,
    val downloadingIds: Map<String, Float> = emptyMap(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as PDDepthApplication).container
    val preferencesRepository = container.preferencesRepository
    val wallpaperRepository = container.wallpaperRepository
    val onlineWallpaperRepository = container.onlineWallpaperRepository
    val depthEngine = container.depthSegmentationEngine
    val weatherRepository = container.weatherRepository

    private val _baseBitmap = MutableStateFlow<Bitmap?>(null)
    private val _foregroundBitmap = MutableStateFlow<Bitmap?>(null)
    private val _depthState = MutableStateFlow<DepthProcessingState>(DepthProcessingState.Idle)
    private val _cacheSizeBytes = MutableStateFlow(0L)
    private val _showLivePreview = MutableStateFlow(false)
    private val _weatherLoading = MutableStateFlow(false)
    private val _cityResults = MutableStateFlow<List<CitySuggestion>>(emptyList())
    private val _overlapState = MutableStateFlow(Pair(0, false))
    private val _statusRefreshTick = MutableStateFlow(0)
    private val _pendingCrop = MutableStateFlow<PendingCropRequest?>(null)
    val pendingCrop: StateFlow<PendingCropRequest?> = _pendingCrop.asStateFlow()

    private val _onlineState = MutableStateFlow(OnlineDiscoveryState())
    val onlineState: StateFlow<OnlineDiscoveryState> = _onlineState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    // Lightweight config undo/redo history
    private val undoStack = ArrayDeque<DepthConfig>()
    private val redoStack = ArrayDeque<DepthConfig>()
    private val _historyFlags = MutableStateFlow(Pair(false, false))

    private var processingJob: Job? = null
    private var onlineSearchJob: Job? = null
    private var lastProcessedSignature: String? = null
    private var pendingCameraUri: Uri? = null

    val configFlow: StateFlow<DepthConfig> = preferencesRepository.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DepthConfig())

    val wallpapersFlow: StateFlow<List<WallpaperItem>> = wallpaperRepository.allWallpapersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), wallpaperRepository.curatedWallpapers)

    val projectsFlow: StateFlow<List<DepthProject>> = preferencesRepository.projectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weatherCacheFlow: StateFlow<WeatherSnapshot?> = preferencesRepository.weatherCacheFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val uiState: StateFlow<MainUiState> = combine(
        combine(configFlow, wallpapersFlow, projectsFlow, weatherCacheFlow) { cfg, wps, projs, weather ->
            ConfigBundle(cfg, wps, projs, weather)
        },
        combine(_baseBitmap, _foregroundBitmap, _depthState, _cacheSizeBytes, _showLivePreview) { bg, fg, ds, cache, prev ->
            MediaBundle(bg, fg, ds, cache, prev)
        },
        combine(
            _weatherLoading,
            _cityResults,
            _historyFlags,
            _overlapState,
            _statusRefreshTick,
        ) { wl, cities, hist, overlap, tick ->
            ActionBundle(wl, cities, hist.first, hist.second, overlap.first, overlap.second, tick)
        },
        combine(LockScreenService.isRunningFlow, NotificationRepository.notifications) { running, notifs ->
            Pair(running, notifs)
        },
    ) { cfgB, mediaB, actB, systemPair ->
        val (serviceRunning, notifs) = systemPair
        val activeWp = cfgB.wallpapers.find { it.id == cfgB.config.selectedWallpaperId }
            ?: cfgB.wallpapers.firstOrNull()
        val metrics = DepthCompositionEngine.resolveTargetMetrics(
            context = getApplication(),
            preset = cfgB.config.targetAspectRatio,
            maxExportHeightPx = cfgB.config.maxProcessingSizePx.coerceAtLeast(1280),
        )
        val lockStatus = LockScreenPermissions.inspectStatus(
            context = getApplication(),
            isEnabledInApp = cfgB.config.lockScreenEnabled,
            serviceRunning = serviceRunning,
        )
        MainUiState(
            config = cfgB.config,
            wallpapers = cfgB.wallpapers,
            projects = cfgB.projects,
            activeWallpaper = activeWp,
            baseBitmap = mediaB.base,
            foregroundBitmap = mediaB.fg,
            depthState = mediaB.depth,
            weather = cfgB.weather,
            weatherLoading = actB.weatherLoading,
            cityResults = actB.cityResults,
            lockScreenStatus = lockStatus,
            activeNotifications = notifs,
            cacheSizeBytes = mediaB.cacheBytes,
            showLivePreview = mediaB.showPreview,
            canUndo = actB.canUndo,
            canRedo = actB.canRedo,
            targetMetrics = metrics,
            clockOverlapPercent = actB.overlapPercent,
            hasValidForegroundMask = actB.hasValidMask,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MainUiState(
            wallpapers = wallpaperRepository.curatedWallpapers,
            activeWallpaper = wallpaperRepository.curatedWallpapers.firstOrNull(),
            lockScreenStatus = LockScreenPermissions.inspectStatus(
                context = application,
                isEnabledInApp = false,
                serviceRunning = LockScreenService.isRunningFlow.value,
            ),
            targetMetrics = DepthCompositionEngine.resolveTargetMetrics(
                context = application,
                preset = DepthConfig().targetAspectRatio,
                maxExportHeightPx = 1440,
            ),
        ),
    )

    init {
        refreshCacheSize()
        viewModelScope.launch {
            combine(configFlow, wallpapersFlow) { cfg, wps ->
                val active = wps.find { it.id == cfg.selectedWallpaperId } ?: wps.firstOrNull()
                Pair(cfg, active)
            }.collect { (cfg, active) ->
                if (active != null) {
                    val sig = "${active.id}|${cfg.depthEffectEnabled}|${cfg.segmentationMode.name}|" +
                        "${(cfg.maskThreshold * 100).toInt()}|${(cfg.edgeFeatherPx * 10).toInt()}|" +
                        "${cfg.edgeDecontamination}|${cfg.maxProcessingSizePx}"
                    if (sig != lastProcessedSignature) {
                        lastProcessedSignature = sig
                        processActiveWallpaper(active, cfg, force = false)
                    }
                }
            }
        }
    }

    fun setLockScreenEnabled(enabled: Boolean) {
        val context: Context = getApplication()
        updateConfig(recordUndo = false) { it.copy(lockScreenEnabled = enabled) }
        if (enabled) {
            LockScreenService.start(context)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
                !LockScreenPermissions.canDrawOverlays(context)
            ) {
                emitMessage("Enabled — grant Display over other apps so screen wake works.")
            } else {
                emitMessage("PD Depth Effect lock screen enabled")
            }
        } else {
            LockScreenService.stop(context)
            emitMessage("PD Depth Effect lock screen disabled")
        }
        refreshLockScreenStatus()
    }

    fun refreshLockScreenStatus() {
        _statusRefreshTick.value += 1
    }

    fun launchTestLockScreen(context: Context) {
        val intent = LockScreenActivity.createIntent(context, isTestMode = true)
        runCatching { context.startActivity(intent) }
            .onFailure { emitMessage("Could not open Test Lock Screen.") }
    }

    fun dismissNotification(key: String) {
        NotificationRepository.dismissNotification(key)
    }

    fun updateConfig(recordUndo: Boolean = true, transform: (DepthConfig) -> DepthConfig) {
        viewModelScope.launch {
            if (recordUndo) {
                val cur = configFlow.value
                val next = transform(cur)
                if (next != cur) {
                    undoStack.addLast(cur)
                    while (undoStack.size > 20) undoStack.removeFirst()
                    redoStack.clear()
                    _historyFlags.value = Pair(undoStack.isNotEmpty(), redoStack.isNotEmpty())
                }
            }
            preferencesRepository.updateConfig(transform)
        }
    }

    fun undoConfig() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(configFlow.value)
        _historyFlags.value = Pair(undoStack.isNotEmpty(), redoStack.isNotEmpty())
        viewModelScope.launch {
            preferencesRepository.updateConfig { prev }
        }
    }

    fun redoConfig() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(configFlow.value)
        _historyFlags.value = Pair(undoStack.isNotEmpty(), redoStack.isNotEmpty())
        viewModelScope.launch {
            preferencesRepository.updateConfig { next }
        }
    }

    fun selectWallpaper(item: WallpaperItem) {
        val recommended = runCatching { SegmentationMode.valueOf(item.recommendedMode) }
            .getOrDefault(SegmentationMode.AUTO)
        updateConfig { cfg ->
            cfg.copy(
                selectedWallpaperId = item.id,
                segmentationMode = recommended,
                bgScale = 1.0f,
                bgOffsetX = 0f,
                bgOffsetY = 0f,
                bgRotationDeg = 0f,
                clockOffsetY = item.defaultClockYOffset,
                clockOffsetX = 0f,
                subjectScale = item.defaultSubjectScale,
                subjectOffsetX = 0f,
                subjectOffsetY = 0f,
                subjectRotationDeg = 0f,
                clockSizeSp = item.defaultClockSizeSp,
            )
        }
        emitMessage("Applied ${item.title} to lock screen")
    }

    fun updateOverlapMetrics(overlapPercent: Int, hasValidMask: Boolean) {
        val next = Pair(overlapPercent.coerceIn(0, 100), hasValidMask)
        if (_overlapState.value != next) {
            _overlapState.value = next
        }
    }

    fun toggleFavoriteWallpaper(wallpaperId: String) {
        updateConfig(recordUndo = false) { cfg ->
            val next = if (wallpaperId in cfg.favoriteWallpaperIds) {
                cfg.favoriteWallpaperIds - wallpaperId
            } else {
                cfg.favoriteWallpaperIds + wallpaperId
            }
            cfg.copy(favoriteWallpaperIds = next)
        }
    }

    fun createCameraCaptureUri(): Uri {
        return wallpaperRepository.createTempCameraCaptureUri().also { pendingCameraUri = it }
    }

    fun handleCameraCaptureResult(success: Boolean) {
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            startGalleryCropImport(uri, initialLabel = "Camera Photo")
        }
    }

    fun applyClockStylePreset(preset: ClockStylePreset) {
        updateConfig { cfg ->
            cfg.copy(
                clockStyle = preset,
                clockFont = preset.defaultFont,
                clockWeightValue = preset.defaultWeight,
                clockMinuteWeightValue = if (preset.useSplitColors) (preset.defaultWeight - 200).coerceAtLeast(300) else preset.defaultWeight,
                clockHeightScale = preset.defaultHeightScale,
                clockWidthScale = preset.defaultWidthScale,
                clockLetterSpacingSp = preset.defaultLetterSpacingSp,
                clockSizeSp = preset.defaultSizeSp,
                clockOpacity = preset.defaultOpacity,
                clockUseSplitColors = preset.useSplitColors,
            )
        }
    }

    fun selectOnlineCategory(category: OnlineWallpaperCategory) {
        _onlineState.update { it.copy(selectedCategory = category, query = "") }
        loadOnlineWallpapers(reset = true)
    }

    fun searchOnlineWallpapers(query: String) {
        _onlineState.update { it.copy(query = query) }
        loadOnlineWallpapers(reset = true)
    }

    fun loadOnlineWallpapers(reset: Boolean = true) {
        val current = _onlineState.value
        if (!reset && (current.isLoadingMore || !current.hasMore)) return
        val effectiveQuery = current.query.trim().ifBlank { current.selectedCategory.searchQuery }
        val fallbackQuery = if (current.query.isBlank()) current.selectedCategory.fallbackQuery else null
        val offset = if (reset) 0 else (current.nextOffset ?: return)

        if (reset) {
            onlineSearchJob?.cancel()
        }
        onlineSearchJob = viewModelScope.launch {
            _onlineState.update {
                it.copy(
                    items = if (reset) emptyList() else it.items,
                    isLoading = reset,
                    isLoadingMore = !reset,
                    isOffline = false,
                    errorMessage = null,
                )
            }
            when (
                val res = onlineWallpaperRepository.searchWallpapers(
                    query = effectiveQuery,
                    fallbackQuery = fallbackQuery,
                    offset = offset,
                )
            ) {
                is OnlineFeedResult.Offline -> {
                    _onlineState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            isOffline = true,
                            errorMessage = null,
                        )
                    }
                }
                is OnlineFeedResult.Error -> {
                    _onlineState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            isOffline = false,
                            errorMessage = res.message,
                        )
                    }
                }
                is OnlineFeedResult.Success -> {
                    _onlineState.update { prev ->
                        val merged = if (reset) res.items else (prev.items + res.items).distinctBy { it.id }
                        prev.copy(
                            items = merged,
                            isLoading = false,
                            isLoadingMore = false,
                            isOffline = false,
                            errorMessage = null,
                            nextOffset = res.nextOffset,
                            hasMore = res.hasMore,
                        )
                    }
                }
            }
        }
    }

    fun downloadAndOptionallyApplyOnline(item: OnlineWallpaperItem, applyAfter: Boolean) {
        if (_onlineState.value.downloadingIds.containsKey(item.id)) return
        viewModelScope.launch {
            _onlineState.value = _onlineState.value.copy(
                downloadingIds = _onlineState.value.downloadingIds + (item.id to 0.05f)
            )
            val result = onlineWallpaperRepository.downloadWallpaperToCache(item) { progress ->
                val cur = _onlineState.value.downloadingIds
                if (cur.containsKey(item.id)) {
                    _onlineState.value = _onlineState.value.copy(
                        downloadingIds = cur + (item.id to progress)
                    )
                }
            }
            _onlineState.value = _onlineState.value.copy(
                downloadingIds = _onlineState.value.downloadingIds - item.id
            )
            result.onSuccess { cachedFile ->
                val saved = wallpaperRepository.registerDownloadedWallpaperFile(
                    file = cachedFile,
                    title = item.title,
                    sourceAttribution = item.attributionLine,
                    sourceUrl = item.sourcePageUrl.ifBlank { item.downloadUrl },
                    widthPx = item.widthPx,
                    heightPx = item.heightPx,
                )
                cachedFile.delete()
                if (saved != null) {
                    if (applyAfter) {
                        selectWallpaper(saved)
                        emitMessage("Downloaded & applied ${saved.title}")
                    } else {
                        emitMessage("Saved ${saved.title} to local library")
                    }
                } else {
                    emitMessage("Could not save downloaded image locally.")
                }
            }.onFailure { err ->
                emitMessage(err.message ?: "Download failed.")
            }
        }
    }

    fun startGalleryCropImport(uri: Uri, initialLabel: String = "My Photo") {
        viewModelScope.launch {
            wallpaperRepository.takePersistableReadPermission(uri)
            val preview = wallpaperRepository.loadPreviewBitmapFromUri(uri, maxDimPx = 2400)
            if (preview == null) {
                emitMessage("Could not open selected image. Try another photo format.")
                return@launch
            }
            _pendingCrop.value = PendingCropRequest(
                sourceUri = uri,
                bitmap = preview,
                initialLabel = initialLabel,
                replaceWallpaperId = null,
            )
        }
    }

    fun startReCropActiveWallpaper() {
        val active = uiState.value.activeWallpaper ?: return
        viewModelScope.launch {
            val bm = if (!active.isBundled) {
                wallpaperRepository.loadOriginalWallpaperBitmap(active, maxDimPx = 2560)
                    ?: depthEngine.loadWallpaperBitmap(active, maxSizePx = 2560)
            } else {
                depthEngine.loadWallpaperBitmap(active, maxSizePx = 2560)
            }
            if (bm == null) {
                emitMessage("Unable to load background for framing.")
                return@launch
            }
            _pendingCrop.value = PendingCropRequest(
                sourceUri = active.sourceUriString?.takeIf { it.startsWith("content://") }?.let { Uri.parse(it) },
                bitmap = bm,
                initialLabel = if (active.isBundled) "${active.title} Crop" else active.title,
                replaceWallpaperId = if (active.isBundled) null else active.id,
            )
        }
    }

    fun cancelPendingCrop() {
        _pendingCrop.value = null
    }

    fun confirmCropAndApply(croppedBitmap: Bitmap, label: String) {
        val req = _pendingCrop.value ?: return
        _pendingCrop.value = null
        viewModelScope.launch {
            val saved = wallpaperRepository.saveCroppedUserWallpaper(
                sourceUri = req.sourceUri,
                croppedBitmap = croppedBitmap,
                label = label,
                replaceWallpaperId = req.replaceWallpaperId,
            )
            if (saved != null) {
                depthEngine.clearCacheForWallpaper(saved.id)
                lastProcessedSignature = null
                updateConfig { cfg ->
                    cfg.copy(
                        selectedWallpaperId = saved.id,
                        segmentationMode = SegmentationMode.AUTO,
                        depthEffectEnabled = true,
                        bgScale = 1.0f,
                        bgOffsetX = 0f,
                        bgOffsetY = 0f,
                        bgRotationDeg = 0f,
                        subjectOffsetX = 0f,
                        subjectOffsetY = 0f,
                        subjectScale = 1.0f,
                        subjectRotationDeg = 0f,
                    )
                }
                emitMessage("Photo added — extracting subject depth for lock screen")
            } else {
                emitMessage("Could not save cropped photo.")
            }
        }
    }

    fun deleteUserWallpaper(item: WallpaperItem) {
        if (item.isBundled) return
        viewModelScope.launch {
            wallpaperRepository.deleteUserWallpaper(item.id)
            depthEngine.clearCacheForWallpaper(item.id)
            if (configFlow.value.selectedWallpaperId == item.id) {
                selectWallpaper(wallpaperRepository.curatedWallpapers.first())
            }
            refreshCacheSize()
            emitMessage("Removed ${item.title}")
        }
    }

    /**
     * Saves the current clock/depth/background combination as an internal Lock Style preset
     * (never exported to Gallery or set via WallpaperManager).
     */
    fun saveCurrentAsLockStyle(name: String) {
        val state = uiState.value
        val bg = state.baseBitmap ?: run {
            emitMessage("Load a lock screen background first.")
            return
        }
        viewModelScope.launch {
            val id = "style_${UUID.randomUUID().toString().take(8)}"
            val thumbW = 360
            val thumbH = 720
            val thumb = Bitmap.createBitmap(thumbW, thumbH, Bitmap.Config.ARGB_8888)
            DepthCompositionEngine.renderFullComposition(
                canvas = Canvas(thumb),
                frameW = thumbW.toFloat(),
                frameH = thumbH.toFloat(),
                context = getApplication(),
                config = state.config,
                backgroundBitmap = bg,
                foregroundBitmap = state.foregroundBitmap,
                autoClockDark = currentAutoDark(),
                weather = state.weather,
                includeClockOverlay = true,
            )
            val thumbPath = wallpaperRepository.saveProjectThumbnail(id, thumb)
            thumb.recycle()

            val preset = DepthProject(
                id = id,
                name = name.trim().ifBlank { state.activeWallpaper?.title ?: "Lock Style" },
                wallpaperId = state.config.selectedWallpaperId,
                createdAtEpochMs = System.currentTimeMillis(),
                thumbnailPath = thumbPath,
                config = state.config,
            )
            preferencesRepository.saveProjects(listOf(preset) + projectsFlow.value)
            emitMessage("Saved lock style \"${preset.name}\"")
        }
    }

    fun openProject(project: DepthProject) {
        updateConfig { project.config }
        emitMessage("Applied lock style ${project.name}")
    }

    fun duplicateProject(project: DepthProject) {
        viewModelScope.launch {
            val copyId = "style_${UUID.randomUUID().toString().take(8)}"
            val dup = project.copy(
                id = copyId,
                name = "${project.name} Copy",
                createdAtEpochMs = System.currentTimeMillis(),
            )
            preferencesRepository.saveProjects(listOf(dup) + projectsFlow.value)
            emitMessage("Duplicated ${project.name}")
        }
    }

    fun deleteProject(project: DepthProject) {
        viewModelScope.launch {
            wallpaperRepository.deleteProjectThumbnail(project.thumbnailPath)
            preferencesRepository.saveProjects(projectsFlow.value.filterNot { it.id == project.id })
            emitMessage("Deleted ${project.name}")
        }
    }

    fun reprocessCurrentWallpaper() {
        val state = uiState.value
        val active = state.activeWallpaper ?: return
        lastProcessedSignature = null
        processActiveWallpaper(active, state.config, force = true)
        emitMessage("Reprocessing subject depth…")
    }

    fun saveManualMask(editedCutout: Bitmap) {
        val active = uiState.value.activeWallpaper ?: return
        viewModelScope.launch {
            val path = depthEngine.saveManualCutout(active.id, editedCutout)
            if (path != null) {
                val fgCopy = editedCutout.copy(Bitmap.Config.ARGB_8888, false)
                _foregroundBitmap.value = fgCopy
                val autoDark = currentAutoDark()
                container.lockScreenCache.update(
                    wallpaperId = active.id,
                    base = _baseBitmap.value,
                    foreground = fgCopy,
                    autoClockDark = autoDark,
                )
                _depthState.value = DepthProcessingState.Ready(
                    wallpaperId = active.id,
                    foregroundMaskPath = path,
                    engineUsed = "Manual Refined",
                    coveragePercent = 0,
                    autoClockDark = autoDark,
                    hasManualEdits = true,
                    fromCache = false,
                )
                refreshCacheSize()
                emitMessage("Saved refined subject mask")
            } else {
                emitMessage("Failed to save manual mask.")
            }
        }
    }

    fun resetManualMask() {
        val active = uiState.value.activeWallpaper ?: return
        viewModelScope.launch {
            depthEngine.clearManualCutout(active.id)
            reprocessCurrentWallpaper()
        }
    }

    fun searchWeatherCities(query: String) {
        viewModelScope.launch {
            _weatherLoading.value = true
            val res = weatherRepository.searchCities(query)
            _weatherLoading.value = false
            res.onSuccess { list ->
                _cityResults.value = list
                if (list.isEmpty() && query.trim().length >= 2) {
                    emitMessage("No matching cities found.")
                }
            }.onFailure { err ->
                _cityResults.value = emptyList()
                emitMessage(err.message ?: "Unable to search cities.")
            }
        }
    }

    fun selectWeatherCity(city: CitySuggestion) {
        _cityResults.value = emptyList()
        updateConfig(recordUndo = false) { cfg ->
            cfg.copy(
                showWeatherWidget = true,
                weatherCityLabel = city.name,
                weatherLat = city.latitude,
                weatherLon = city.longitude,
            )
        }
        refreshWeather(city.name, city.latitude, city.longitude)
    }

    fun refreshWeather(
        cityName: String = configFlow.value.weatherCityLabel,
        lat: Double = configFlow.value.weatherLat,
        lon: Double = configFlow.value.weatherLon,
    ) {
        if (cityName.isBlank()) {
            emitMessage("Select a city first to load real weather.")
            return
        }
        viewModelScope.launch {
            _weatherLoading.value = true
            val snap = weatherRepository.fetchCurrentWeather(cityName, lat, lon)
            _weatherLoading.value = false
            if (!snap.isError) {
                preferencesRepository.saveWeatherSnapshot(snap)
                emitMessage("Weather updated for $cityName")
            } else {
                emitMessage(snap.errorMessage ?: "Weather unavailable right now.")
            }
        }
    }

    fun setLivePreviewVisible(visible: Boolean) {
        _showLivePreview.value = visible
    }

    fun clearDepthCache() {
        viewModelScope.launch {
            val freed = depthEngine.clearCache()
            refreshCacheSize()
            lastProcessedSignature = null
            emitMessage("Cleared depth cache (${(freed / 1024L).coerceAtLeast(0L)} KB freed)")
            uiState.value.activeWallpaper?.let { wp ->
                processActiveWallpaper(wp, uiState.value.config, force = false)
            }
        }
    }

    fun resetVisualSettings() {
        viewModelScope.launch {
            val wasEnabled = configFlow.value.lockScreenEnabled
            preferencesRepository.resetVisualSettingsKeepLibrary()
            if (wasEnabled) {
                preferencesRepository.updateConfig { it.copy(lockScreenEnabled = true) }
            }
            undoStack.clear()
            redoStack.clear()
            _historyFlags.value = Pair(false, false)
            lastProcessedSignature = null
            emitMessage("Reset lock screen style (kept your backgrounds)")
        }
    }

    fun emitMessage(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun currentAutoDark(): Boolean {
        return when (val s = _depthState.value) {
            is DepthProcessingState.Ready -> s.autoClockDark
            is DepthProcessingState.Fallback -> s.autoClockDark
            else -> false
        }
    }

    private fun processActiveWallpaper(item: WallpaperItem, cfg: DepthConfig, force: Boolean) {
        processingJob?.cancel()
        processingJob = viewModelScope.launch {
            _depthState.value = DepthProcessingState.Processing(
                stageLabel = if (cfg.depthEffectEnabled) "Extracting subject…" else "Preparing background…",
                progress = 0.1f,
            )
            val base = depthEngine.loadWallpaperBitmap(item, cfg.maxProcessingSizePx)
            _baseBitmap.value = base

            val result = depthEngine.processWallpaper(
                item = item,
                depthEnabled = cfg.depthEffectEnabled,
                mode = cfg.segmentationMode,
                threshold = cfg.maskThreshold,
                featherPx = cfg.edgeFeatherPx,
                maxSizePx = cfg.maxProcessingSizePx,
                edgeDecontamination = cfg.edgeDecontamination,
                forceReprocess = force,
                onProgress = { stage, progress ->
                    _depthState.value = DepthProcessingState.Processing(stage, progress)
                },
            )
            _depthState.value = result
            val fgBitmap = if (result is DepthProcessingState.Ready) {
                depthEngine.loadForegroundBitmap(result.foregroundMaskPath)
            } else {
                null
            }
            _foregroundBitmap.value = fgBitmap
            val autoDark = when (result) {
                is DepthProcessingState.Ready -> result.autoClockDark
                is DepthProcessingState.Fallback -> result.autoClockDark
                else -> false
            }
            if (fgBitmap != null) {
                container.lockScreenCache.update(
                    wallpaperId = item.id,
                    base = base,
                    foreground = fgBitmap,
                    autoClockDark = autoDark,
                )
            } else {
                container.lockScreenCache.update(
                    wallpaperId = item.id,
                    base = base,
                    foreground = null,
                    autoClockDark = autoDark,
                )
                container.lockScreenCache.clearForegroundOnly()
            }
            refreshCacheSize()
        }
    }

    private fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeBytes.value = depthEngine.getCacheSizeBytes()
        }
    }

    private data class ConfigBundle(
        val config: DepthConfig,
        val wallpapers: List<WallpaperItem>,
        val projects: List<DepthProject>,
        val weather: WeatherSnapshot?,
    )

    private data class MediaBundle(
        val base: Bitmap?,
        val fg: Bitmap?,
        val depth: DepthProcessingState,
        val cacheBytes: Long,
        val showPreview: Boolean,
    )

    private data class ActionBundle(
        val weatherLoading: Boolean,
        val cityResults: List<CitySuggestion>,
        val canUndo: Boolean,
        val canRedo: Boolean,
        val overlapPercent: Int,
        val hasValidMask: Boolean,
        val statusRefreshTick: Int,
    )
}
