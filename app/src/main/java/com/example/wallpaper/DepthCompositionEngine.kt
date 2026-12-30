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

        if (config.backgroundDimAlpha > 0.005f) {
            val dimPaint = Paint().apply {
                color = Color.argb((config.backgroundDimAlpha * 255f).roundToInt().coerceIn(0, 210), 0, 0, 0)
            }
            canvas.drawRect(0f, 0f, frameW, frameH, dimPaint)
        }

        val isDarkInk = resolveClockColor(config, autoClockDark) == Color.rgb(11, 22, 44)
        val vigPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, frameH * 0.28f,
                Color.argb(if (isDarkInk) 34 else 72, 0, 0, 0),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, frameW, frameH * 0.28f, vigPaint)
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
        val hourPattern = if (config.use24HourFormat) "HH" else "hh"
        val timeStr = SimpleDateFormat(timePattern, Locale.getDefault()).format(nowDate)
        val hourStr = SimpleDateFormat(hourPattern, Locale.getDefault()).format(nowDate)
        val minStr = SimpleDateFormat("mm", Locale.getDefault()).format(nowDate)
        val dateStr = SimpleDateFormat(config.dateFormat.pattern, Locale.getDefault()).format(nowDate)

        val baseColor = resolveClockColor(config, autoClockDark)
        val isDarkInk = baseColor == Color.rgb(11, 22, 44)
        val alphaInt = (config.clockOpacity * 255f).roundToInt().coerceIn(40, 255)
        val clockColor = Color.argb(alphaInt, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
        val shadowColor = if (isDarkInk) Color.argb(65, 255, 255, 255) else Color.argb(95, 0, 0, 0)

        val scale = frameW / DESIGN_REF_WIDTH
        val tf = loadBundledTypeface(context, config.clockFont, config.clockWeightValue)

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
                typeface = tf
                textSize = 18.5f * scale
                color = Color.argb((alphaInt * 0.92f).roundToInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                textAlign = paintAlign
                setShadowLayer(10f * scale * 0.35f, 0f, 2f * scale * 0.5f, shadowColor)
            }
            cursorY += datePaint.textSize
            canvas.drawText(dateStr, anchorX, cursorY, datePaint)
            cursorY += 6f * scale
        }

        if (config.showWeatherWidget && weather != null && !weather.isError && !weather.temperatureC.isNaN()) {
            val tempText = "${weather.temperatureC.roundToInt()}°C · ${weather.conditionLabel}"
            val wPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf
                textSize = 14.5f * scale
                color = Color.argb((alphaInt * 0.88f).roundToInt(), Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
                textAlign = paintAlign
                setShadowLayer(8f * scale * 0.35f, 0f, 2f * scale * 0.4f, shadowColor)
            }
            cursorY += wPaint.textSize
            canvas.drawText(tempText, anchorX, cursorY, wPaint)
            cursorY += 8f * scale
        }

        val clockTop = cursorY
        val clockSizePx = when (config.clockStyle) {
            ClockStylePreset.SPORT_TALL -> config.clockSizeSp * 1.15f * scale
            ClockStylePreset.EDITORIAL_SERIF -> config.clockSizeSp * 0.92f * scale
            ClockStylePreset.MINIMAL_GLASS -> config.clockSizeSp * 0.90f * scale
            else -> config.clockSizeSp * scale
        }

        val clockTypeface = when (config.clockStyle) {
            ClockStylePreset.EDITORIAL_SERIF -> loadBundledTypeface(context, ClockFontFamily.PLAYFAIR, 700)
            ClockStylePreset.SPORT_TALL -> loadBundledTypeface(context, ClockFontFamily.BEBAS_NEUE, 400)
            else -> tf
        }
        val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = clockTypeface
            textSize = clockSizePx
            textScaleX = config.clockWidthScale.coerceIn(0.70f, 1.30f)
            letterSpacing = (config.clockLetterSpacingSp / config.clockSizeSp.coerceAtLeast(1f)).coerceIn(-0.18f, 0.28f)
            color = clockColor
            textAlign = paintAlign
            setShadowLayer(18f * scale * 0.35f, 0f, 4f * scale * 0.35f, shadowColor)
        }

        val heightScale = config.clockHeightScale.coerceIn(0.70f, 1.45f)
        val clockHeight: Float
        val maxTextWidth: Float

        canvas.save()
        canvas.translate(anchorX, clockTop)
        canvas.scale(1f, heightScale)
        if (config.clockStyle == ClockStylePreset.STACKED_BOLD) {
            val lineStep = clockSizePx * config.clockLineHeightFactor.coerceIn(0.70f, 1.25f)
            val y1 = clockSizePx * 0.80f
            val y2 = y1 + lineStep
            canvas.drawText(hourStr, 0f, y1, clockPaint)
            canvas.drawText(minStr, 0f, y2, clockPaint)
            clockHeight = (y2 + clockSizePx * 0.08f) * heightScale
            maxTextWidth = max(clockPaint.measureText(hourStr), clockPaint.measureText(minStr))
        } else {
            val y1 = clockSizePx * 0.82f
            canvas.drawText(timeStr, 0f, y1, clockPaint)
            clockHeight = (y1 + clockSizePx * 0.08f) * heightScale
            maxTextWidth = clockPaint.measureText(timeStr)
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
        if (config.showCaptionTag && config.captionText.isNotBlank()) {
            drawCaptionChip(canvas, config, frameW, frameH)
        }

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

    fun drawCaptionChip(canvas: Canvas, config: DepthConfig, outW: Float, outH: Float) {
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

    fun resolveClockColor(config: DepthConfig, autoClockDark: Boolean): Int = when (config.clockColorMode) {
        ClockColorMode.AUTO_CONTRAST -> if (autoClockDark) Color.rgb(11, 22, 44) else Color.WHITE
        ClockColorMode.WHITE -> Color.WHITE
        ClockColorMode.BLUSH_ROSE -> Color.rgb(255, 220, 232)
        ClockColorMode.ICE_BLUE -> Color.rgb(204, 231, 255)
        ClockColorMode.SOFT_GOLD -> Color.rgb(255, 230, 184)
        ClockColorMode.MINT_FROST -> Color.rgb(204, 245, 232)
        ClockColorMode.ACCENT -> config.themePalette.accentHex.toInt()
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
