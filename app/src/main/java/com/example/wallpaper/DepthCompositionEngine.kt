package com.example.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AspectRatioPreset
import com.example.data.model.ClockAlign
import com.example.data.model.ClockColorMode
import com.example.data.model.ClockFontFamily
import com.example.data.model.ClockStylePreset
import com.example.data.model.DepthConfig
import com.example.data.model.TargetDeviceMetrics
import com.example.data.model.WeatherSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * SINGLE SOURCE OF TRUTH rendering & coordinate engine for PD Depth Effect.
 *
 * Used identically by:
 *   1. Real Custom Lock Screen (LockScreenActivity)
 *   2. Customization portrait smartphone preview (CreateScreen)
 *   3. Home & Effects live previews
 *   4. Interactive full-screen Lock Screen Preview (LivePreviewScreen)
 *
 * All positioning is normalized relative to the target portrait frame (frameW x frameH)
 * and typography uses a consistent 390-unit design width so layout matches pixel-for-pixel
 * across preview cards, editor, and the live lock screen of any resolution or density.
 */
object DepthCompositionEngine {

    const val DESIGN_REF_WIDTH = 390f
    const val CLOCK_BASE_TOP_FRACTION = 0.135f

    data class LayerMetrics(
        val clockBounds: RectF,
        val bgMatrix: Matrix,
        val fgMatrix: Matrix,
        val clockOverlapPercent: Int,
        val hasValidForegroundMask: Boolean,
        val captionBounds: RectF = RectF(),
    )

    fun resolveTargetMetrics(
        context: Context,
        preset: AspectRatioPreset,
        maxExportHeightPx: Int = 2560,
    ): TargetDeviceMetrics {
        val dm = context.resources.displayMetrics
        val rawW = dm.widthPixels.coerceAtLeast(1)
        val rawH = dm.heightPixels.coerceAtLeast(1)
        val deviceRatio = (rawW.toFloat() / rawH.toFloat()).coerceIn(0.42f, 0.65f)

        val (ratio, label) = when (preset) {
            AspectRatioPreset.DEVICE -> Pair(deviceRatio, "Device (${rawW}×${rawH})")
            AspectRatioPreset.TALL_9_195 -> Pair(9f / 19.5f, "9:19.5")
            AspectRatioPreset.MODERN_9_18 -> Pair(9f / 18f, "9:18")
            AspectRatioPreset.CLASSIC_9_16 -> Pair(9f / 16f, "9:16")
            AspectRatioPreset.PORTRAIT_3_4 -> Pair(3f / 4f, "3:4")
        }

        val outH = maxExportHeightPx.coerceIn(1280, 3200)
        val outW = (outH * ratio).roundToInt().coerceIn(720, 2400)
        return TargetDeviceMetrics(
            widthPx = outW,
            heightPx = outH,
            aspectRatio = ratio,
            label = label,
            statusBarTopFraction = if (ratio < 0.48f) 0.052f else 0.044f,
            bottomSafeFraction = if (ratio < 0.48f) 0.050f else 0.046f,
        )
    }

    /**
     * Computes exact aspect-fill (center-crop) + zoom + pan + rotation Matrix.
     * Never stretches the bitmap.
     */
    fun buildLayerMatrix(
        bitmapW: Int,
        bitmapH: Int,
        frameW: Float,
        frameH: Float,
        scale: Float,
        offsetXFrac: Float,
        offsetYFrac: Float,
        rotationDeg: Float,
        parallaxBufferScale: Float = 1.0f,
        extraTranslateX: Float = 0f,
        extraTranslateY: Float = 0f,
    ): Matrix {
        val bw = bitmapW.toFloat().coerceAtLeast(1f)
        val bh = bitmapH.toFloat().coerceAtLeast(1f)
        val baseScale = max(frameW / bw, frameH / bh)
        val totalScale = baseScale * scale.coerceAtLeast(0.4f) * parallaxBufferScale
        return Matrix().apply {
            // Translate bitmap center to origin
            postTranslate(-bw * 0.5f, -bh * 0.5f)
            // Uniform scale (preserves aspect ratio — never stretches)
            postScale(totalScale, totalScale)
            // Rotate around center
            if (rotationDeg != 0f) {
                postRotate(rotationDeg)
            }
            // Place at frame center + normalized offset + optional parallax shift
            postTranslate(
                frameW * 0.5f + (offsetXFrac * frameW) + extraTranslateX,
                frameH * 0.5f + (offsetYFrac * frameH) + extraTranslateY,
            )
        }
    }

    /**
     * Layer 1: Background image (blurred externally if needed) + color grading + dim + vignette.
     */
    fun drawBackgroundLayer(
        canvas: Canvas,
        frameW: Float,
        frameH: Float,
        config: DepthConfig,
        backgroundBitmap: Bitmap?,
        autoClockDark: Boolean,
        parallaxBufferScale: Float = 1.0f,
        extraTranslateX: Float = 0f,
        extraTranslateY: Float = 0f,
    ): Matrix {
        canvas.drawColor(Color.rgb(5, 11, 22))
        val matrix = if (backgroundBitmap != null) {
            val m = buildLayerMatrix(
                bitmapW = backgroundBitmap.width,
                bitmapH = backgroundBitmap.height,
                frameW = frameW,
                frameH = frameH,
                scale = config.bgScale,
                offsetXFrac = config.bgOffsetX,
                offsetYFrac = config.bgOffsetY,
                rotationDeg = config.bgRotationDeg,
                parallaxBufferScale = parallaxBufferScale,
                extraTranslateX = extraTranslateX,
                extraTranslateY = extraTranslateY,
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(
                    buildAdjustmentColorMatrix(
                        brightness = config.bgBrightness,
                        contrast = config.bgContrast,
                        saturation = config.bgSaturation,
                        temperature = config.bgTemperature,
                    )
                )
            }
            canvas.drawBitmap(backgroundBitmap, m, paint)
            m
        } else {
            val grad = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, frameH,
                    Color.rgb(10, 25, 49),
                    Color.rgb(5, 11, 22),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, frameW, frameH, grad)
            Matrix()
        }

        // Preserve original photo brightness, color & contrast by default — apply only
        // a whisper-subtle legibility falloff when the user has not dimmed the photo.
        if (config.backgroundDimAlpha > 0.005f) {
            val dimPaint = Paint().apply {
                color = Color.argb((config.backgroundDimAlpha * 255f).roundToInt().coerceIn(0, 210), 0, 0, 0)
            }
            canvas.drawRect(0f, 0f, frameW, frameH, dimPaint)
        } else {
            val isDarkInk = resolveClockColor(config, autoClockDark) == Color.rgb(11, 22, 44)
            if (!isDarkInk) {
                val subtleTop = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, frameH * 0.14f,
                        Color.argb(18, 0, 0, 0),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, frameW, frameH * 0.14f, subtleTop)
            }
        }
        return matrix
    }

    /**
     * Layer 2: Date, optional real weather, and large clock rendered strictly using
     * normalized 390-unit design width scaling. Returns the exact rendered clock bounding RectF.
     */
    fun drawClockLayer(
        canvas: Canvas,
        context: Context,
        frameW: Float,
        frameH: Float,
        config: DepthConfig,
        autoClockDark: Boolean,
        weather: WeatherSnapshot?,
        nowDate: Date = Date(),
        extraTranslateX: Float = 0f,
        extraTranslateY: Float = 0f,
    ): RectF {
        val timePattern = when {
            config.use24HourFormat && config.showSeconds -> "HH:mm:ss"
            config.use24HourFormat -> "HH:mm"
            config.showSeconds -> "h:mm:ss"
            else -> "h:mm"
        }
        val hourPattern = if (config.use24HourFormat) "HH" else "h"
        val timeStr = SimpleDateFormat(timePattern, Locale.getDefault()).format(nowDate)
        val hourStr = SimpleDateFormat(hourPattern, Locale.getDefault()).format(nowDate)
        val minStr = SimpleDateFormat("mm", Locale.getDefault()).format(nowDate)
        val secSuffix = if (config.showSeconds) ":${SimpleDateFormat("ss", Locale.getDefault()).format(nowDate)}" else ""
        val dateStr = SimpleDateFormat(config.dateFormat.pattern, Locale.getDefault()).format(nowDate)

        val baseColor = resolveClockColor(config, autoClockDark)
        val minuteBaseColor = resolveColorMode(config.clockMinuteColorMode, config.themePalette.accentHex.toInt(), autoClockDark)
        val dateBaseColor = resolveColorMode(config.dateColorMode, config.themePalette.accentHex.toInt(), autoClockDark)
        val isDarkInk = baseColor == Color.rgb(11, 22, 44)
        val alphaInt = (config.clockOpacity * 255f).roundToInt().coerceIn(40, 255)
        val hourColor = Color.argb(alphaInt, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
        val minuteColor = Color.argb(alphaInt, Color.red(minuteBaseColor), Color.green(minuteBaseColor), Color.blue(minuteBaseColor))
        val dateColor = Color.argb((alphaInt * 0.94f).roundToInt().coerceIn(60, 255), Color.red(dateBaseColor), Color.green(dateBaseColor), Color.blue(dateBaseColor))
        val shadowColor = if (isDarkInk) Color.argb(60, 255, 255, 255) else Color.argb(72, 0, 0, 0)

        val scale = frameW / DESIGN_REF_WIDTH
        val hourTf = loadBundledTypeface(context, config.clockFont, config.clockWeightValue)
        val minTf = loadBundledTypeface(context, config.clockFont, config.clockMinuteWeightValue)
        val dateTf = loadBundledTypeface(context, ClockFontFamily.INTER, 600)

        val paintAlign = when (config.clockAlign) {
            ClockAlign.START -> Paint.Align.LEFT
            ClockAlign.CENTER -> Paint.Align.CENTER
            ClockAlign.END -> Paint.Align.RIGHT
        }
        val anchorX = when (config.clockAlign) {
            ClockAlign.START -> frameW * 0.08f
            ClockAlign.CENTER -> frameW * 0.50f
            ClockAlign.END -> frameW * 0.92f
        } + (config.clockOffsetX * frameW) + extraTranslateX

        var cursorY = frameH * (CLOCK_BASE_TOP_FRACTION + config.clockOffsetY) + extraTranslateY
        val overallTop = cursorY

        if (config.showDate) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = dateTf
                textSize = config.dateSizeSp.coerceIn(12f, 28f) * scale
                color = dateColor
                textAlign = paintAlign
                letterSpacing = 0.01f
                setShadowLayer(8f * scale * 0.35f, 0f, 1.5f * scale, shadowColor)
            }
            cursorY += datePaint.textSize
            canvas.drawText(dateStr, anchorX, cursorY, datePaint)
            cursorY += if (config.clockStyle == ClockStylePreset.TALL_ELEGANT) 2f * scale else 6f * scale
        }

        if (config.showWeatherWidget && weather != null && !weather.isError && !weather.temperatureC.isNaN()) {
            val tempText = "${weather.temperatureC.roundToInt()}°C · ${weather.conditionLabel}"
            val wPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = dateTf
                textSize = 14.5f * scale
                color = Color.argb((alphaInt * 0.88f).roundToInt(), Color.red(dateBaseColor), Color.green(dateBaseColor), Color.blue(dateBaseColor))
                textAlign = paintAlign
                setShadowLayer(8f * scale * 0.35f, 0f, 1.5f * scale, shadowColor)
            }
            cursorY += wPaint.textSize
            canvas.drawText(tempText, anchorX, cursorY, wPaint)
            cursorY += 6f * scale
        }

        val clockTop = cursorY
        val clockSizePx = config.clockSizeSp.coerceIn(56f, 180f) * scale
        val heightScale = config.clockHeightScale.coerceIn(0.70f, 1.75f)
        val widthScale = config.clockWidthScale.coerceIn(0.68f, 1.35f)
        val letterSp = (config.clockLetterSpacingSp / config.clockSizeSp.coerceAtLeast(1f)).coerceIn(-0.18f, 0.28f)

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = hourTf
            textSize = clockSizePx
            textScaleX = widthScale
            letterSpacing = letterSp
            color = hourColor
            textAlign = paintAlign
            setShadowLayer(14f * scale * 0.32f, 0f, 3f * scale * 0.35f, shadowColor)
        }
        val minPaint = Paint(hourPaint).apply {
            typeface = minTf
            color = if (config.clockUseSplitColors || config.clockStyle == ClockStylePreset.SPLIT_COLOR) minuteColor else hourColor
        }

        if (config.clockStyle == ClockStylePreset.GRADIENT_ACCENT) {
            val gs = Color.argb(
                alphaInt,
                Color.red(config.clockGradientStartHex.toInt()),
                Color.green(config.clockGradientStartHex.toInt()),
                Color.blue(config.clockGradientStartHex.toInt()),
            )
            val ge = Color.argb(
                alphaInt,
                Color.red(config.clockGradientEndHex.toInt()),
                Color.green(config.clockGradientEndHex.toInt()),
                Color.blue(config.clockGradientEndHex.toInt()),
            )
            val gradShader = LinearGradient(
                0f, 0f, 0f, clockSizePx * (if (config.clockStyle.isStacked) 1.85f else 0.96f),
                gs, ge, Shader.TileMode.CLAMP,
            )
            hourPaint.shader = gradShader
            minPaint.shader = gradShader
        }

        val clockHeight: Float
        val maxTextWidth: Float

        canvas.save()
        canvas.translate(anchorX, clockTop)
        canvas.scale(1f, heightScale)

        when {
            config.clockStyle.isStacked -> {
                val lineStep = clockSizePx * config.clockLineHeightFactor.coerceIn(0.68f, 1.25f)
                val y1 = clockSizePx * 0.80f
                val y2 = y1 + lineStep
                canvas.drawText(hourStr, 0f, y1, hourPaint)
                canvas.drawText(minStr, 0f, y2, minPaint)
                clockHeight = (y2 + clockSizePx * 0.08f) * heightScale
                maxTextWidth = max(hourPaint.measureText(hourStr), minPaint.measureText(minStr))
            }
            config.clockUseSplitColors || config.clockStyle == ClockStylePreset.SPLIT_COLOR -> {
                val hourPart = "$hourStr:"
                val minPart = "$minStr$secSuffix"
                val leftP = Paint(hourPaint).apply { textAlign = Paint.Align.LEFT }
                val rightP = Paint(minPaint).apply { textAlign = Paint.Align.LEFT }
                val w1 = leftP.measureText(hourPart)
                val w2 = rightP.measureText(minPart)
                val totalW = w1 + w2
                val startX = when (config.clockAlign) {
                    ClockAlign.START -> 0f
                    ClockAlign.CENTER -> -totalW * 0.5f
                    ClockAlign.END -> -totalW
                }
                val y1 = clockSizePx * 0.82f
                canvas.drawText(hourPart, startX, y1, leftP)
                canvas.drawText(minPart, startX + w1, y1, rightP)
                clockHeight = (y1 + clockSizePx * 0.08f) * heightScale
                maxTextWidth = totalW
            }
            else -> {
                val y1 = clockSizePx * 0.82f
                canvas.drawText(timeStr, 0f, y1, hourPaint)
                clockHeight = (y1 + clockSizePx * 0.08f) * heightScale
                maxTextWidth = hourPaint.measureText(timeStr)
            }
        }
        canvas.restore()

        val leftBound = when (config.clockAlign) {
            ClockAlign.START -> anchorX
            ClockAlign.CENTER -> anchorX - maxTextWidth * 0.5f
            ClockAlign.END -> anchorX - maxTextWidth
        }
        return RectF(
            leftBound.coerceIn(0f, frameW),
            overallTop.coerceIn(0f, frameH),
            (leftBound + maxTextWidth).coerceIn(0f, frameW),
            (clockTop + clockHeight).coerceIn(0f, frameH),
        )
    }

    /**
     * Layer 3: Foreground subject cutout drawn strictly ABOVE Layer 2 clock.
     */
    fun drawForegroundLayer(
        canvas: Canvas,
        frameW: Float,
        frameH: Float,
        config: DepthConfig,
        foregroundBitmap: Bitmap?,
        parallaxBufferScale: Float = 1.0f,
        extraTranslateX: Float = 0f,
        extraTranslateY: Float = 0f,
    ): Matrix {
        if (!config.depthEffectEnabled || foregroundBitmap == null) return Matrix()
        val m = buildLayerMatrix(
            bitmapW = foregroundBitmap.width,
            bitmapH = foregroundBitmap.height,
            frameW = frameW,
            frameH = frameH,
            scale = config.subjectScale,
            offsetXFrac = config.subjectOffsetX,
            offsetYFrac = config.subjectOffsetY,
            rotationDeg = config.subjectRotationDeg,
            parallaxBufferScale = parallaxBufferScale,
            extraTranslateX = extraTranslateX,
            extraTranslateY = extraTranslateY,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(foregroundBitmap, m, paint)
        return m
    }

    /**
     * Renders the complete 3-layer composition identically for off-screen export or preview bitmaps.
     * Safe-area guides are NEVER rendered here.
     */
    fun renderFullComposition(
        canvas: Canvas,
        frameW: Float,
        frameH: Float,
        context: Context,
        config: DepthConfig,
        backgroundBitmap: Bitmap?,
        foregroundBitmap: Bitmap?,
        autoClockDark: Boolean,
        weather: WeatherSnapshot?,
        includeClockOverlay: Boolean = true,
        nowDate: Date = Date(),
    ): LayerMetrics {
        val bgMatrix = drawBackgroundLayer(
            canvas = canvas,
            frameW = frameW,
            frameH = frameH,
            config = config,
            backgroundBitmap = backgroundBitmap,
            autoClockDark = autoClockDark,
        )
        val clockBounds = if (includeClockOverlay) {
            drawClockLayer(
                canvas = canvas,
                context = context,
                frameW = frameW,
                frameH = frameH,
                config = config,
                autoClockDark = autoClockDark,
                weather = weather,
                nowDate = nowDate,
            )
        } else {
            RectF()
        }
        val fgMatrix = drawForegroundLayer(
            canvas = canvas,
            frameW = frameW,
            frameH = frameH,
            config = config,
            foregroundBitmap = foregroundBitmap,
        )
        val captionBounds = drawCaptionTag(canvas, context, config, frameW, frameH)

        val overlap = if (includeClockOverlay && config.depthEffectEnabled && foregroundBitmap != null) {
            computeClockOverlapPercent(clockBounds, fgMatrix, foregroundBitmap)
        } else {
            0
        }
        return LayerMetrics(
            clockBounds = clockBounds,
            bgMatrix = bgMatrix,
            fgMatrix = fgMatrix,
            clockOverlapPercent = overlap,
            hasValidForegroundMask = foregroundBitmap != null && config.depthEffectEnabled,
            captionBounds = captionBounds,
        )
    }

    /**
     * Measures the real percentage of the clock bounding rectangle occluded by
     * opaque foreground cutout pixels using the exact inverse Layer 3 transform Matrix.
     */
    fun computeClockOverlapPercent(
        clockBounds: RectF,
        fgMatrix: Matrix,
        foregroundBitmap: Bitmap?,
    ): Int {
        if (foregroundBitmap == null || clockBounds.width() < 4f || clockBounds.height() < 4f) return 0
        val inverse = Matrix()
        if (!fgMatrix.invert(inverse)) return 0

        val cols = 16
        val rows = 10
        var total = 0
        var hit = 0
        val pt = FloatArray(2)
        val fw = foregroundBitmap.width
        val fh = foregroundBitmap.height

        for (r in 0 until rows) {
            val fy = clockBounds.top + (clockBounds.height() * (r + 0.5f) / rows)
            for (c in 0 until cols) {
                val fx = clockBounds.left + (clockBounds.width() * (c + 0.5f) / cols)
                pt[0] = fx
                pt[1] = fy
                inverse.mapPoints(pt)
                val px = pt[0].toInt()
                val py = pt[1].toInt()
                total++
                if (px in 0 until fw && py in 0 until fh) {
                    val alpha = Color.alpha(foregroundBitmap.getPixel(px, py))
                    if (alpha > 140) hit++
                }
            }
        }
        return if (total > 0) ((hit * 100f) / total).roundToInt() else 0
    }

    /**
     * Renders the customizable multi-field caption tag within safe boundaries.
     * Supports independent label/value colors, visibility toggles, fonts, sizes,
     * alignment, letter spacing, opacity, and background pill visibility/color.
     */
    fun drawCaptionTag(
        canvas: Canvas,
        context: Context,
        config: DepthConfig,
        outW: Float,
        outH: Float,
        extraTranslateX: Float = 0f,
        extraTranslateY: Float = 0f,
    ): RectF {
        val tag = config.captionConfig
        if (!tag.hasVisibleContent()) return RectF()
        val visibleFields = tag.fields.filter { it.visible && (it.label.isNotBlank() || it.value.isNotBlank()) }
        if (visibleFields.isEmpty()) return RectF()

        val scale = outW / DESIGN_REF_WIDTH
        val alphaInt = (tag.opacity.coerceIn(0.2f, 1f) * 255f).roundToInt()
        val labelTf = loadBundledTypeface(context, tag.fontFamily, 700)
        val valueTf = loadBundledTypeface(context, tag.fontFamily, 500)
        val letterSp = (tag.letterSpacingSp / tag.textSizeSp.coerceAtLeast(1f)).coerceIn(-0.1f, 0.4f)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = labelTf
            textSize = tag.labelSizeSp.coerceIn(7f, 18f) * scale
            letterSpacing = letterSp + 0.06f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = valueTf
            textSize = tag.textSizeSp.coerceIn(10f, 28f) * scale
            letterSpacing = letterSp
        }

        val padH = 14f * scale
        val padV = 10f * scale
        val fieldGap = tag.fieldSpacingDp.coerceIn(4f, 24f) * scale
        val maxContentWidth = (outW * 0.84f) - padH * 2f

        val fieldWidths = visibleFields.map { f ->
            val lw = if (f.label.isNotBlank()) labelPaint.measureText(f.label.uppercase(Locale.getDefault())) else 0f
            val vw = if (f.value.isNotBlank()) valuePaint.measureText(f.value) else 0f
            max(lw, vw).coerceAtMost(maxContentWidth)
        }
        val contentW = (fieldWidths.maxOrNull() ?: 0f).coerceAtLeast(48f * scale)
        var contentH = 0f
        visibleFields.forEachIndexed { idx, f ->
            if (f.label.isNotBlank()) contentH += labelPaint.textSize + 2f * scale
            if (f.value.isNotBlank()) contentH += valuePaint.textSize + 2f * scale
            if (idx < visibleFields.lastIndex) contentH += fieldGap
        }

        val boxW = (contentW + padH * 2f).coerceAtMost(outW * 0.90f)
        val boxH = contentH + padV * 2f

        val safeMinX = outW * 0.04f
        val safeMaxX = (outW - boxW - outW * 0.04f).coerceAtLeast(safeMinX)
        val safeMinY = outH * 0.08f
        val safeMaxY = (outH - boxH - outH * 0.08f).coerceAtLeast(safeMinY)

        val left = (tag.offsetX * outW + extraTranslateX).coerceIn(safeMinX, safeMaxX)
        val top = (tag.offsetY * outH + extraTranslateY).coerceIn(safeMinY, safeMaxY)
        val rect = RectF(left, top, left + boxW, top + boxH)

        if (tag.backgroundVisible) {
            val bgRaw = tag.backgroundColorHex.toInt()
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    (alphaInt * 0.72f).roundToInt(),
                    Color.red(bgRaw),
                    Color.green(bgRaw),
                    Color.blue(bgRaw),
                )
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f * scale
                color = Color.argb((alphaInt * 0.24f).roundToInt(), 255, 255, 255)
            }
            val radius = (tag.cornerRadiusDp.coerceIn(0f, 32f) * scale).coerceAtMost(boxH * 0.5f)
            canvas.drawRoundRect(rect, radius, radius, bgPaint)
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }

        val paintAlign = when (tag.alignment) {
            ClockAlign.START -> Paint.Align.LEFT
            ClockAlign.CENTER -> Paint.Align.CENTER
            ClockAlign.END -> Paint.Align.RIGHT
        }
        val textAnchorX = when (tag.alignment) {
            ClockAlign.START -> rect.left + padH
            ClockAlign.CENTER -> rect.centerX()
            ClockAlign.END -> rect.right - padH
        }
        labelPaint.textAlign = paintAlign
        valuePaint.textAlign = paintAlign

        var y = rect.top + padV
        visibleFields.forEachIndexed { idx, f ->
            if (f.label.isNotBlank()) {
                val lc = f.labelColorHex.toInt()
                labelPaint.color = Color.argb(alphaInt, Color.red(lc), Color.green(lc), Color.blue(lc))
                if (!tag.backgroundVisible) {
                    labelPaint.setShadowLayer(6f * scale * 0.35f, 0f, 1.5f * scale, Color.argb(120, 0, 0, 0))
                }
                y += labelPaint.textSize
                canvas.drawText(f.label.uppercase(Locale.getDefault()), textAnchorX, y, labelPaint)
                y += 2f * scale
            }
            if (f.value.isNotBlank()) {
                val vc = f.textColorHex.toInt()
                valuePaint.color = Color.argb(alphaInt, Color.red(vc), Color.green(vc), Color.blue(vc))
                if (!tag.backgroundVisible) {
                    valuePaint.setShadowLayer(8f * scale * 0.35f, 0f, 1.5f * scale, Color.argb(140, 0, 0, 0))
                }
                y += valuePaint.textSize
                canvas.drawText(f.value, textAnchorX, y, valuePaint)
                y += 2f * scale
            }
            if (idx < visibleFields.lastIndex) y += fieldGap
        }
        return rect
    }

    fun drawCaptionChip(canvas: Canvas, config: DepthConfig, outW: Float, outH: Float) {
        if (!config.showCaptionTag || config.captionText.isBlank()) return
        val scale = outW / DESIGN_REF_WIDTH
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f * scale
            color = Color.argb(235, 255, 255, 255)
        }
        val tw = textPaint.measureText(config.captionText)
        val padH = 14f * scale
        val padV = 8f * scale
        val left = 24f * scale
        val bottom = outH - 54f * scale
        val rect = RectF(left, bottom - textPaint.textSize - padV * 2, left + tw + padH * 2, bottom)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 0, 0, 0) }
        canvas.drawRoundRect(rect, rect.height() * 0.5f, rect.height() * 0.5f, bgPaint)
        canvas.drawText(config.captionText, left + padH, rect.bottom - padV - 2f * scale, textPaint)
    }

    fun buildAdjustmentColorMatrix(
        brightness: Float,
        contrast: Float,
        saturation: Float,
        temperature: Float,
    ): ColorMatrix {
        val result = ColorMatrix()
        result.postConcat(ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 2f)) })
        val c = contrast.coerceIn(0.5f, 1.8f)
        val translate = (-0.5f * c + 0.5f) * 255f + (brightness.coerceIn(-0.5f, 0.5f) * 255f)
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, translate,
                    0f, c, 0f, 0f, translate,
                    0f, 0f, c, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
        val t = temperature.coerceIn(-1f, 1f) * 28f
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, t,
                    0f, 1f, 0f, 0f, t * 0.2f,
                    0f, 0f, 1f, 0f, -t,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
        return result
    }

    fun resolveClockColor(config: DepthConfig, autoClockDark: Boolean): Int =
        resolveColorMode(config.clockColorMode, config.themePalette.accentHex.toInt(), autoClockDark)

    fun resolveColorMode(mode: ClockColorMode, accentColor: Int, autoClockDark: Boolean): Int = when (mode) {
        ClockColorMode.AUTO_CONTRAST -> if (autoClockDark) Color.rgb(11, 22, 44) else Color.WHITE
        ClockColorMode.WHITE -> Color.WHITE
        ClockColorMode.BLUSH_ROSE -> Color.rgb(255, 220, 232)
        ClockColorMode.ICE_BLUE -> Color.rgb(204, 231, 255)
        ClockColorMode.ELECTRIC_BLUE -> Color.rgb(59, 130, 246)
        ClockColorMode.CORAL_RED -> Color.rgb(255, 90, 95)
        ClockColorMode.SOFT_GOLD -> Color.rgb(255, 230, 184)
        ClockColorMode.MINT_FROST -> Color.rgb(204, 245, 232)
        ClockColorMode.ACCENT -> accentColor
        ClockColorMode.OBSIDIAN -> Color.rgb(11, 22, 44)
    }

    fun loadBundledTypeface(context: Context, family: ClockFontFamily, weight: Int): Typeface {
        val resId = when (family) {
            ClockFontFamily.INTER -> R.font.inter
            ClockFontFamily.MANROPE -> R.font.manrope
            ClockFontFamily.NUNITO -> R.font.nunito
            ClockFontFamily.OUTFIT -> R.font.outfit
            ClockFontFamily.PLUS_JAKARTA -> R.font.plus_jakarta_sans
            ClockFontFamily.DM_SANS -> R.font.dm_sans
            ClockFontFamily.MONTSERRAT -> R.font.montserrat
            ClockFontFamily.POPPINS -> R.font.poppins
            ClockFontFamily.SPACE_GROTESK -> R.font.space_grotesk
            ClockFontFamily.PLAYFAIR -> R.font.playfair_display
            ClockFontFamily.LORA -> R.font.lora
            ClockFontFamily.BEBAS_NEUE -> R.font.bebas_neue
            ClockFontFamily.JETBRAINS_MONO -> R.font.jetbrains_mono
        }
        val base = runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.DEFAULT
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, weight.coerceIn(200, 900), false)
        } else {
            Typeface.create(base, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
        }
    }
}
