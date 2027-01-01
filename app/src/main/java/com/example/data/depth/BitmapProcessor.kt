package com.example.data.depth

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileInputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Memory-safe bitmap decoding, EXIF orientation normalization,
 * luminance sampling for automatic clock contrast, and fast API 24+ box blur.
 */
object BitmapProcessor {

    fun decodeSampledResource(
        context: Context,
        resId: Int,
        maxDimensionPx: Int,
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
            }
            val decoded = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            scaleDownIfNeeded(decoded, maxDimensionPx)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeSampledFile(
        file: File,
        maxDimensionPx: Int,
    ): Bitmap? {
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            FileInputStream(file).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = FileInputStream(file).use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            val rotated = applyExifOrientation(raw, file)
            scaleDownIfNeeded(rotated, maxDimensionPx)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun copyUriToInternalFile(context: Context, uri: Uri, destFile: File): Boolean {
        return try {
            destFile.parentFile?.mkdirs()
            val input = context.contentResolver.openInputStream(uri) ?: return false
            input.use { src ->
                destFile.outputStream().use { dst ->
                    src.copyTo(dst, bufferSize = 32 * 1024)
                }
            }
            destFile.exists() && destFile.length() > 0L
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Returns a memory-safe display-matching max dimension (long edge) for crisp rendering
     * without needlessly downscaling high-DPI phone wallpapers.
     */
    fun targetDisplayMaxDim(context: Context): Int {
        val dm = context.resources.displayMetrics
        val longEdge = max(dm.widthPixels, dm.heightPixels)
        return longEdge.coerceIn(1920, 2560)
    }

    fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        if (largest <= maxDim || maxDim <= 0) return 1
        while (largest / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    fun scaleDownIfNeeded(source: Bitmap, maxDim: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim || maxDim <= 0) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        val newW = max(1, (source.width * scale).roundToInt())
        val newH = max(1, (source.height * scale).roundToInt())
        val scaled = Bitmap.createScaledBitmap(source, newW, newH, true)
        if (scaled !== source) source.recycle()
        return scaled
    }

    fun applyExifOrientation(bitmap: Bitmap, file: File): Bitmap {
        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (transformed !== bitmap) bitmap.recycle()
            transformed
        } catch (_: Exception) {
            bitmap
        }
    }

    /**
     * Samples the average perceived luminance behind the lock screen clock band (10% to 36% height).
     * Returns true when the clock area is bright and dark ink would improve legibility.
     */
    fun shouldUseDarkClockText(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return false
        val yStart = (h * 0.10f).toInt().coerceIn(0, h - 1)
        val yEnd = (h * 0.36f).toInt().coerceIn(yStart + 1, h)
        val xStart = (w * 0.12f).toInt().coerceIn(0, w - 1)
        val xEnd = (w * 0.88f).toInt().coerceIn(xStart + 1, w)
        val stepX = max(1, (xEnd - xStart) / 20)
        val stepY = max(1, (yEnd - yStart) / 14)

        var lumSum = 0.0
        var count = 0
        var y = yStart
        while (y < yEnd) {
            var x = xStart
            while (x < xEnd) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                lumSum += (0.299 * r + 0.587 * g + 0.114 * b)
                count++
                x += stepX
            }
            y += stepY
        }
        val avgLum = if (count > 0) lumSum / count else 0.0
        return avgLum > 186.0
    }

    /**
     * Fast separable box blur on an alpha float array (0f..1f) for natural feathered cutout edges.
     */
    fun blurAlphaMask(src: FloatArray, width: Int, height: Int, radius: Int): FloatArray {
        if (radius <= 0 || width <= 2 || height <= 2) return src
        val temp = FloatArray(src.size)
        val dst = FloatArray(src.size)
        val window = radius * 2 + 1

        // Horizontal pass
        for (y in 0 until height) {
            val rowOffset = y * width
            var sum = 0f
            for (x in -radius..radius) {
                val cx = x.coerceIn(0, width - 1)
                sum += src[rowOffset + cx]
            }
            for (x in 0 until width) {
                temp[rowOffset + x] = sum / window
                val removeIdx = (x - radius).coerceIn(0, width - 1)
                val addIdx = (x + radius + 1).coerceIn(0, width - 1)
                sum += src[rowOffset + addIdx] - src[rowOffset + removeIdx]
            }
        }

        // Vertical pass
        for (x in 0 until width) {
            var sum = 0f
            for (y in -radius..radius) {
                val cy = y.coerceIn(0, height - 1)
                sum += temp[cy * width + x]
            }
            for (y in 0 until height) {
                dst[y * width + x] = sum / window
                val removeY = (y - radius).coerceIn(0, height - 1)
                val addY = (y + radius + 1).coerceIn(0, height - 1)
                sum += temp[addY * width + x] - temp[removeY * width + x]
            }
        }
        return dst
    }

    /**
     * Fast downscale-blur-upscale ARGB blur for frosted wallpaper backgrounds compatible down to API 24.
     */
    fun createFrostedBlurBitmap(source: Bitmap, blurAmount: Float): Bitmap {
        if (blurAmount <= 0.5f) return source
        val factor = (1f / (1f + blurAmount * 0.45f)).coerceIn(0.06f, 0.5f)
        val smallW = max(16, (source.width * factor).roundToInt())
        val smallH = max(16, (source.height * factor).roundToInt())
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val pixels = IntArray(smallW * smallH)
        small.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)

        val radius = max(1, min(6, (blurAmount / 3f).roundToInt()))
        repeat(2) {
            boxBlurArgb(pixels, smallW, smallH, radius)
        }
        val blurredSmall = Bitmap.createBitmap(smallW, smallH, Bitmap.Config.ARGB_8888)
        blurredSmall.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        if (small !== source) small.recycle()
        return blurredSmall
    }

    private fun boxBlurArgb(pixels: IntArray, width: Int, height: Int, radius: Int) {
        val temp = IntArray(pixels.size)
        val window = radius * 2 + 1
        // Horizontal
        for (y in 0 until height) {
            val row = y * width
            var sr = 0
            var sg = 0
            var sb = 0
            for (x in -radius..radius) {
                val p = pixels[row + x.coerceIn(0, width - 1)]
                sr += (p shr 16) and 0xFF
                sg += (p shr 8) and 0xFF
                sb += p and 0xFF
            }
            for (x in 0 until width) {
                temp[row + x] = (0xFF shl 24) or ((sr / window) shl 16) or ((sg / window) shl 8) or (sb / window)
                val outP = pixels[row + (x - radius).coerceIn(0, width - 1)]
                val inP = pixels[row + (x + radius + 1).coerceIn(0, width - 1)]
                sr += ((inP shr 16) and 0xFF) - ((outP shr 16) and 0xFF)
                sg += ((inP shr 8) and 0xFF) - ((outP shr 8) and 0xFF)
                sb += (inP and 0xFF) - (outP and 0xFF)
            }
        }
        // Vertical
        for (x in 0 until width) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (y in -radius..radius) {
                val p = temp[y.coerceIn(0, height - 1) * width + x]
                sr += (p shr 16) and 0xFF
                sg += (p shr 8) and 0xFF
                sb += p and 0xFF
            }
            for (y in 0 until height) {
                pixels[y * width + x] = (0xFF shl 24) or ((sr / window) shl 16) or ((sg / window) shl 8) or (sb / window)
                val outP = temp[(y - radius).coerceIn(0, height - 1) * width + x]
                val inP = temp[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                sr += ((inP shr 16) and 0xFF) - ((outP shr 16) and 0xFF)
                sg += ((inP shr 8) and 0xFF) - ((outP shr 8) and 0xFF)
                sb += (inP and 0xFF) - (outP and 0xFF)
            }
        }
    }
}
