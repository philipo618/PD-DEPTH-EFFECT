package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.depth.BitmapProcessor
import com.example.data.model.DepthConfig
import com.example.data.model.SceneEffectMode
import com.example.data.model.TargetDeviceMetrics
import com.example.data.model.WeatherSnapshot
import com.example.system.isSystemReducedMotionEnabled
import com.example.ui.theme.NavyVoid
import com.example.wallpaper.DepthCompositionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Date
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

enum class PreviewEditTarget(val label: String) {
    BACKGROUND("BG"),
    FOREGROUND("Subject"),
    CLOCK("Clock"),
    CAPTION("Caption"),
}

/**
 * Realistic portrait smartphone device frame wrapper used by Home, Create Studio,
 * and Effects screens so the user always edits inside true smartphone proportions.
 *
 * The bezel, punch-hole camera cutout, and optional safe-area guides are strictly
 * editor/preview chrome and are NEVER drawn into exported wallpapers.
 */
@Composable
fun PhoneDevicePreviewFrame(
    targetMetrics: TargetDeviceMetrics,
    config: DepthConfig,
    backgroundBitmap: Bitmap?,
    foregroundBitmap: Bitmap?,
    autoClockDark: Boolean,
    weather: WeatherSnapshot?,
    parallaxNormalized: Offset = Offset.Zero,
    enableAmbientMotion: Boolean = false,
    showClockOverlay: Boolean = true,
    showSafeAreaGuides: Boolean = false,
    showCameraCutout: Boolean = true,
    showLockScreenShortcuts: Boolean = config.showLockScreenShortcuts,
    isTorchOn: Boolean = false,
    onToggleTorch: (() -> Unit)? = null,
    onOpenCamera: (() -> Unit)? = null,
    editTarget: PreviewEditTarget? = null,
    onUpdateConfig: ((Boolean, (DepthConfig) -> DepthConfig) -> Unit)? = null,
    onOverlapChanged: ((Int, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val frameCorner = 30.dp
    val bezelCorner = 34.dp
    val screenCorner = 27.dp

    Box(
        modifier = modifier
            .aspectRatio(targetMetrics.aspectRatio)
            .shadow(elevation = 16.dp, shape = RoundedCornerShape(frameCorner), clip = false)
            .clip(RoundedCornerShape(frameCorner))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF283244), Color(0xFF0E131D), Color(0xFF1E2738))
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(bezelCorner))
            .padding(5.dp)
            .testTag("phone_device_preview_frame"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(screenCorner))
                .background(NavyVoid)
        ) {
            DepthSceneCanvas(
                config = config,
                backgroundBitmap = backgroundBitmap,
                foregroundBitmap = foregroundBitmap,
                autoClockDark = autoClockDark,
                weather = weather,
                parallaxNormalized = parallaxNormalized,
                enableAmbientMotion = enableAmbientMotion,
                showClockOverlay = showClockOverlay,
                showSafeAreaGuides = showSafeAreaGuides,
                statusBarTopFraction = targetMetrics.statusBarTopFraction,
                bottomSafeFraction = targetMetrics.bottomSafeFraction,
                editTarget = editTarget,
                onUpdateConfig = onUpdateConfig,
                onOverlapChanged = onOverlapChanged,
                modifier = Modifier.fillMaxSize(),
            )

            // Realistic punch-hole front camera cutout (preview chrome only)
            if (showCameraCutout) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 7.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF05070B))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                )
            }

            // iPhone-style bottom-left Torch & bottom-right Camera preview shortcuts
            if (showLockScreenShortcuts && onToggleTorch != null && onOpenCamera != null) {
                LockScreenQuickShortcutsRow(
                    isTorchOn = isTorchOn,
                    onToggleTorch = onToggleTorch,
                    onOpenCamera = onOpenCamera,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
                )
            }

            // Realistic bottom gesture navigation pill (preview chrome only)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 7.dp)
                    .fillMaxWidth(0.32f)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.55f))
            )
        }
    }
}

/**
 * Core 3-layer Depth Effect & 3D Scene renderer backed by [DepthCompositionEngine].
 *
 * Layer 1: Background image (color-graded, optional frosted blur, independent pan/zoom/rotate)
 * Layer 2: Large customizable clock, date, and optional real weather widget
 * Layer 3: Extracted foreground subject cutout rendered strictly ABOVE the clock
 *
 * All coordinates and font sizes scale directly from [frameW] and [frameH] so preview
 * and exported wallpaper compositions remain pixel-for-pixel consistent.
 */
@Composable
fun DepthSceneCanvas(
    config: DepthConfig,
    backgroundBitmap: Bitmap?,
    foregroundBitmap: Bitmap?,
    autoClockDark: Boolean,
    weather: WeatherSnapshot?,
    parallaxNormalized: Offset = Offset.Zero,
    enableAmbientMotion: Boolean = false,
    showClockOverlay: Boolean = true,
    showSafeAreaGuides: Boolean = false,
    statusBarTopFraction: Float = 0.048f,
    bottomSafeFraction: Float = 0.052f,
    editTarget: PreviewEditTarget? = null,
    onUpdateConfig: ((Boolean, (DepthConfig) -> DepthConfig) -> Unit)? = null,
    onOverlapChanged: ((Int, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context, config.respectReducedMotion) {
        config.respectReducedMotion && isSystemReducedMotionEnabled(context)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(config.showSeconds) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val step = if (config.showSeconds) 1_000L else (60_000L - (nowMillis % 60_000L) + 120L)
            delay(step.coerceIn(500L, 60_000L))
        }
    }
    val nowDate = remember(nowMillis) { Date(nowMillis) }

    // Subtle organic ambient drift for Scene preview when sensors are idle
    val ambientPhase = if (enableAmbientMotion && !reducedMotion && config.sceneEffectMode != SceneEffectMode.STATIC) {
        val transition = rememberInfiniteTransition(label = "scene_ambient")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "scene_phase",
        ).value
    } else {
        0f
    }

    val effectiveParallax = remember(parallaxNormalized, ambientPhase, config.sceneEffectMode, config.sceneIntensity, reducedMotion) {
        if (reducedMotion || config.sceneEffectMode == SceneEffectMode.STATIC) {
            Offset.Zero
        } else {
            val intensity = config.sceneIntensity.coerceIn(0f, 1f)
            val baseX = parallaxNormalized.x
            val baseY = parallaxNormalized.y
            val ambientX = if (enableAmbientMotion && abs(baseX) < 0.08f) sin(ambientPhase) * 0.38f else 0f
            val ambientY = if (enableAmbientMotion && abs(baseY) < 0.08f) sin(ambientPhase * 0.7f + 1.1f) * 0.24f else 0f
            Offset(
                (baseX + ambientX).coerceIn(-1.2f, 1.2f) * intensity,
                (baseY + ambientY).coerceIn(-1.2f, 1.2f) * intensity,
            )
        }
    }

    val blurBucket = (config.backgroundBlurRadius / 1.5f).roundToInt()
    val blurredBg = remember(backgroundBitmap, blurBucket) {
        if (backgroundBitmap != null && config.backgroundBlurRadius >= 1f) {
            BitmapProcessor.createFrostedBlurBitmap(backgroundBitmap, config.backgroundBlurRadius)
        } else {
            null
        }
    }
    val bgToDraw = blurredBg ?: backgroundBitmap

    val latestConfig by rememberUpdatedState(config)
    val latestOnUpdate by rememberUpdatedState(onUpdateConfig)
    val latestEditTarget by rememberUpdatedState(editTarget)
    val latestOverlapCallback by rememberUpdatedState(onOverlapChanged)

    var lastClockBounds by remember { mutableStateOf(RectF()) }
    var lastCaptionBounds by remember { mutableStateOf(RectF()) }
    var lastFrameSize by remember { mutableStateOf(Pair(0f, 0f)) }

    // Off-main-thread overlap computation matching the exact inverse foreground Matrix
    LaunchedEffect(
        config.depthEffectEnabled,
        config.subjectScale,
        config.subjectOffsetX,
        config.subjectOffsetY,
        config.subjectRotationDeg,
        config.clockOffsetX,
        config.clockOffsetY,
        config.clockSizeSp,
        config.clockWidthScale,
        config.clockHeightScale,
        config.clockStyle,
        config.clockAlign,
        config.showDate,
        config.showWeatherWidget,
        showClockOverlay,
        foregroundBitmap,
        lastFrameSize,
        lastClockBounds,
    ) {
        val cb = latestOverlapCallback ?: return@LaunchedEffect
        val (fw, fh) = lastFrameSize
        val hasMask = config.depthEffectEnabled && foregroundBitmap != null
        if (!hasMask || !showClockOverlay || fw <= 1f || fh <= 1f) {
            cb(0, hasMask)
            return@LaunchedEffect
        }
        val boundsCopy = RectF(lastClockBounds)
        val fg = foregroundBitmap
        val overlap = withContext(Dispatchers.Default) {
            val fgMatrix = DepthCompositionEngine.buildLayerMatrix(
                bitmapW = fg.width,
                bitmapH = fg.height,
                frameW = fw,
                frameH = fh,
                scale = config.subjectScale,
                offsetXFrac = config.subjectOffsetX,
                offsetYFrac = config.subjectOffsetY,
                rotationDeg = config.subjectRotationDeg,
            )
            DepthCompositionEngine.computeClockOverlapPercent(boundsCopy, fgMatrix, fg)
        }
        cb(overlap, true)
    }

    val density = LocalDensity.current.density
    val is3D = config.sceneEffectMode == SceneEffectMode.DYNAMIC_3D && !reducedMotion
    val parallaxScaleDp = when (config.sceneEffectMode) {
        SceneEffectMode.STATIC -> 0f
        SceneEffectMode.SUBTLE_PARALLAX -> 10f
        SceneEffectMode.DYNAMIC_3D -> 18f
    }
    // Keep subtle parallax buffer strictly to live preview motion; zeroed when static
    val parallaxBufferScale = if (enableAmbientMotion && config.sceneEffectMode != SceneEffectMode.STATIC && !reducedMotion) 1.05f else 1.0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid)
            .clipToBounds()
            .then(
                if (editTarget != null && onUpdateConfig != null) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    val updater = latestOnUpdate ?: return@detectTapGestures
                                    when (latestEditTarget) {
                                        PreviewEditTarget.BACKGROUND -> updater(true) {
                                            it.copy(bgScale = 1f, bgOffsetX = 0f, bgOffsetY = 0f, bgRotationDeg = 0f)
                                        }
                                        PreviewEditTarget.FOREGROUND -> updater(true) {
                                            it.copy(subjectScale = 1f, subjectOffsetX = 0f, subjectOffsetY = 0f, subjectRotationDeg = 0f)
                                        }
                                        PreviewEditTarget.CLOCK -> updater(true) {
                                            it.copy(
                                                clockOffsetX = 0f,
                                                clockOffsetY = 0f,
                                                clockSizeSp = it.clockStyle.defaultSizeSp,
                                                clockWidthScale = it.clockStyle.defaultWidthScale,
                                                clockHeightScale = it.clockStyle.defaultHeightScale,
                                            )
                                        }
                                        PreviewEditTarget.CAPTION -> updater(true) {
                                            it.copy(captionConfig = it.captionConfig.copy(offsetX = 0.06f, offsetY = 0.72f))
                                        }
                                        null -> Unit
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                val updater = latestOnUpdate ?: return@detectTransformGestures
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val dx = pan.x / w
                                val dy = pan.y / h
                                when (latestEditTarget) {
                                    PreviewEditTarget.BACKGROUND -> updater(false) { cur ->
                                        cur.copy(
                                            bgScale = (cur.bgScale * zoom).coerceIn(0.8f, 3.0f),
                                            bgOffsetX = (cur.bgOffsetX + dx).coerceIn(-0.6f, 0.6f),
                                            bgOffsetY = (cur.bgOffsetY + dy).coerceIn(-0.6f, 0.6f),
                                            bgRotationDeg = (cur.bgRotationDeg + rotation).coerceIn(-180f, 180f),
                                        )
                                    }
                                    PreviewEditTarget.FOREGROUND -> updater(false) { cur ->
                                        cur.copy(
                                            subjectScale = (cur.subjectScale * zoom).coerceIn(0.5f, 2.5f),
                                            subjectOffsetX = (cur.subjectOffsetX + dx).coerceIn(-0.6f, 0.6f),
                                            subjectOffsetY = (cur.subjectOffsetY + dy).coerceIn(-0.6f, 0.6f),
                                            subjectRotationDeg = (cur.subjectRotationDeg + rotation).coerceIn(-180f, 180f),
                                        )
                                    }
                                    PreviewEditTarget.CLOCK -> updater(false) { cur ->
                                        cur.copy(
                                            clockSizeSp = (cur.clockSizeSp * zoom).coerceIn(56f, 180f),
                                            clockOffsetX = (cur.clockOffsetX + dx).coerceIn(-0.40f, 0.40f),
                                            clockOffsetY = (cur.clockOffsetY + dy).coerceIn(-0.12f, 0.65f),
                                        )
                                    }
                                    PreviewEditTarget.CAPTION -> updater(false) { cur ->
                                        val cc = cur.captionConfig
                                        cur.copy(
                                            captionConfig = cc.copy(
                                                offsetX = (cc.offsetX + dx).coerceIn(0.04f, 0.86f),
                                                offsetY = (cc.offsetY + dy).coerceIn(0.08f, 0.88f),
                                                textSizeSp = (cc.textSizeSp * zoom).coerceIn(10f, 28f),
                                            )
                                        )
                                    }
                                    null -> Unit
                                }
                            }
                        }
                } else {
                    Modifier
                }
            )
    ) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        LaunchedEffect(wPx, hPx) {
            if (lastFrameSize.first != wPx || lastFrameSize.second != hPx) {
                lastFrameSize = Pair(wPx, hPx)
            }
        }

        val bgOffX = effectiveParallax.x * parallaxScaleDp * density * 0.9f
        val bgOffY = effectiveParallax.y * parallaxScaleDp * density * 0.9f
        val clockOffX = effectiveParallax.x * parallaxScaleDp * density * 0.4f
        val clockOffY = effectiveParallax.y * parallaxScaleDp * density * 0.4f
        val fgOffX = effectiveParallax.x * parallaxScaleDp * density * 1.9f
        val fgOffY = effectiveParallax.y * parallaxScaleDp * density * 1.9f
        val rotY = if (is3D) effectiveParallax.x * 5.5f else 0f
        val rotX = if (is3D) -effectiveParallax.y * 4.5f else 0f

        // ── LAYER 1: BACKGROUND (Exact DepthCompositionEngine matrix + grading) ──
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = rotX * 0.45f
                    rotationY = rotY * 0.45f
                    cameraDistance = 14f * density
                }
        ) {
            drawIntoCanvas { canvas ->
                DepthCompositionEngine.drawBackgroundLayer(
                    canvas = canvas.nativeCanvas,
                    frameW = size.width,
                    frameH = size.height,
                    config = latestConfig,
                    backgroundBitmap = bgToDraw,
                    autoClockDark = autoClockDark,
                    parallaxBufferScale = parallaxBufferScale,
                    extraTranslateX = bgOffX,
                    extraTranslateY = bgOffY,
                )
            }
        }

        // ── LAYER 2: CLOCK, DATE & OPTIONAL WEATHER (Exact 390-unit scaling) ─────
        if (showClockOverlay) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationX = rotX * 0.25f
                        rotationY = rotY * 0.25f
                        cameraDistance = 14f * density
                    }
            ) {
                drawIntoCanvas { canvas ->
                    val bounds = DepthCompositionEngine.drawClockLayer(
                        canvas = canvas.nativeCanvas,
                        context = context,
                        frameW = size.width,
                        frameH = size.height,
                        config = latestConfig,
                        autoClockDark = autoClockDark,
                        weather = weather,
                        nowDate = nowDate,
                        extraTranslateX = clockOffX,
                        extraTranslateY = clockOffY,
                    )
                    if (
                        abs(bounds.left - lastClockBounds.left) > 1f ||
                        abs(bounds.top - lastClockBounds.top) > 1f ||
                        abs(bounds.right - lastClockBounds.right) > 1f ||
                        abs(bounds.bottom - lastClockBounds.bottom) > 1f
                    ) {
                        lastClockBounds = RectF(bounds)
                    }
                }
            }
        }

        // ── LAYER 3: FOREGROUND CUTOUT (Strictly ABOVE Clock Layer) ──────────────
        if (config.depthEffectEnabled && foregroundBitmap != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationX = rotX
                        rotationY = rotY
                        cameraDistance = 14f * density
                    }
            ) {
                drawIntoCanvas { canvas ->
                    DepthCompositionEngine.drawForegroundLayer(
                        canvas = canvas.nativeCanvas,
                        frameW = size.width,
                        frameH = size.height,
                        config = latestConfig,
                        foregroundBitmap = foregroundBitmap,
                        parallaxBufferScale = parallaxBufferScale,
                        extraTranslateX = fgOffX,
                        extraTranslateY = fgOffY,
                    )
                }
            }
        }

        // Optional customizable multi-field caption tag drawn identically to export
        if (config.captionConfig.hasVisibleContent()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIntoCanvas { canvas ->
                    val cBounds = DepthCompositionEngine.drawCaptionTag(
                        canvas = canvas.nativeCanvas,
                        context = context,
                        config = latestConfig,
                        outW = size.width,
                        outH = size.height,
                    )
                    if (
                        abs(cBounds.left - lastCaptionBounds.left) > 1f ||
                        abs(cBounds.top - lastCaptionBounds.top) > 1f ||
                        abs(cBounds.right - lastCaptionBounds.right) > 1f ||
                        abs(cBounds.bottom - lastCaptionBounds.bottom) > 1f
                    ) {
                        lastCaptionBounds = RectF(cBounds)
                    }
                }
            }
        }

        // ── EDITOR-ONLY SAFE AREA GUIDES (Never rendered into exported images) ──
        if (showSafeAreaGuides) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                val guideStroke = Stroke(width = 1.2f, pathEffect = dash)
                val guideColor = Color(0x997CC4FF)

                // Top status-bar safe area band
                val topSafeH = size.height * statusBarTopFraction
                drawRect(
                    color = Color(0x22000000),
                    topLeft = Offset.Zero,
                    size = Size(size.width, topSafeH),
                )
                drawLine(
                    color = guideColor,
                    start = Offset(0f, topSafeH),
                    end = Offset(size.width, topSafeH),
                    strokeWidth = 1.2f,
                    pathEffect = dash,
                )

                // Bottom gesture-bar safe area band
                val botSafeH = size.height * bottomSafeFraction
                drawRect(
                    color = Color(0x22000000),
                    topLeft = Offset(0f, size.height - botSafeH),
                    size = Size(size.width, botSafeH),
                )
                drawLine(
                    color = guideColor,
                    start = Offset(0f, size.height - botSafeH),
                    end = Offset(size.width, size.height - botSafeH),
                    strokeWidth = 1.2f,
                    pathEffect = dash,
                )

                // Subtle clock placement zone box
                if (showClockOverlay && lastClockBounds.width() > 4f && lastClockBounds.height() > 4f) {
                    val pad = 4f
                    drawRoundRect(
                        color = if (editTarget == PreviewEditTarget.CLOCK) Color(0xCC5EA3FF) else Color(0x55FFFFFF),
                        topLeft = Offset(
                            (lastClockBounds.left - pad).coerceAtLeast(2f),
                            (lastClockBounds.top - pad).coerceAtLeast(2f),
                        ),
                        size = Size(
                            (lastClockBounds.width() + pad * 2f).coerceAtMost(size.width - 4f),
                            (lastClockBounds.height() + pad * 2f).coerceAtMost(size.height - 4f),
                        ),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = guideStroke,
                    )
                }

                // Highlight caption tag zone when actively dragging it
                if (editTarget == PreviewEditTarget.CAPTION && lastCaptionBounds.width() > 4f && lastCaptionBounds.height() > 4f) {
                    val pad = 4f
                    drawRoundRect(
                        color = Color(0xCC38BDF8),
                        topLeft = Offset(
                            (lastCaptionBounds.left - pad).coerceAtLeast(2f),
                            (lastCaptionBounds.top - pad).coerceAtLeast(2f),
                        ),
                        size = Size(
                            (lastCaptionBounds.width() + pad * 2f).coerceAtMost(size.width - 4f),
                            (lastCaptionBounds.height() + pad * 2f).coerceAtMost(size.height - 4f),
                        ),
                        cornerRadius = CornerRadius(12f, 12f),
                        style = guideStroke,
                    )
                }
            }
        }
    }
}

fun weatherIconForWmo(code: Int): ImageVector = when (code) {
    0, 1 -> Icons.Rounded.WbSunny
    2, 3, 45, 48 -> Icons.Rounded.Cloud
    71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.WaterDrop
}
