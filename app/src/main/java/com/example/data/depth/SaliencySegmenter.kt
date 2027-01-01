package com.example.data.depth

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure Kotlin on-device foreground subject saliency extractor.
 *
 * Estimates the background palette from the top/side border perimeter and runs
 * a weighted color-distance + connected border-flood pass to isolate high-contrast
 * objects such as flowers, trees, pets, or portraits against sky/bokeh backdrops.
 */
object SaliencySegmenter {

    fun extractConfidenceMask(bitmap: Bitmap): FloatArray {
        val width = bitmap.width
        val height = bitmap.height
        val size = width * height
        val pixels = IntArray(size)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Work at a compact analysis resolution for fast cross-device execution.
        val targetMax = 256
        val scale = if (max(width, height) > targetMax) {
            targetMax.toFloat() / max(width, height).toFloat()
        } else 1f
        val aw = max(16, (width * scale).toInt())
        val ah = max(16, (height * scale).toInt())
        val small = if (aw == width && ah == height) {
            pixels
        } else {
            val sb = Bitmap.createScaledBitmap(bitmap, aw, ah, true)
            val arr = IntArray(aw * ah)
            sb.getPixels(arr, 0, aw, 0, 0, aw, ah)
            if (sb !== bitmap) sb.recycle()
            arr
        }

        // Sample representative background colors along top border and upper left/right margins.
        val bgSamplesR = ArrayList<Int>()
        val bgSamplesG = ArrayList<Int>()
        val bgSamplesB = ArrayList<Int>()

        for (x in 0 until aw step 3) {
            for (y in 0 until max(2, ah / 12) step 2) {
                val p = small[y * aw + x]
                bgSamplesR.add((p shr 16) and 0xFF)
                bgSamplesG.add((p shr 8) and 0xFF)
                bgSamplesB.add(p and 0xFF)
            }
        }
        for (y in 0 until (ah * 0.55f).toInt() step 3) {
            val leftP = small[y * aw + min(2, aw - 1)]
            val rightP = small[y * aw + max(0, aw - 3)]
            bgSamplesR.add((leftP shr 16) and 0xFF)
            bgSamplesG.add((leftP shr 8) and 0xFF)
            bgSamplesB.add(leftP and 0xFF)
            bgSamplesR.add((rightP shr 16) and 0xFF)
            bgSamplesG.add((rightP shr 8) and 0xFF)
            bgSamplesB.add(rightP and 0xFF)
        }

        val sampleCount = max(1, bgSamplesR.size)
        val meanR = bgSamplesR.sum().toFloat() / sampleCount
        val meanG = bgSamplesG.sum().toFloat() / sampleCount
        val meanB = bgSamplesB.sum().toFloat() / sampleCount

        // Estimate natural background gradient variance by sampling row-wise upper sky bands
        val rowMeanR = FloatArray(ah)
        val rowMeanG = FloatArray(ah)
        val rowMeanB = FloatArray(ah)
        for (y in 0 until ah) {
            val pL = small[y * aw + 1]
            val pR = small[y * aw + (aw - 2)]
            rowMeanR[y] = (((pL shr 16) and 0xFF) + ((pR shr 16) and 0xFF)) * 0.5f
            rowMeanG[y] = (((pL shr 8) and 0xFF) + ((pR shr 8) and 0xFF)) * 0.5f
            rowMeanB[y] = ((pL and 0xFF) + (pR and 0xFF)) * 0.5f
        }

        val rawConfidence = FloatArray(aw * ah)
        var maxDist = 1f
        for (y in 0 until ah) {
            val yNorm = y.toFloat() / ah.toFloat()
            val refR = if (yNorm < 0.65f) rowMeanR[y] * 0.6f + meanR * 0.4f else meanR
            val refG = if (yNorm < 0.65f) rowMeanG[y] * 0.6f + meanG * 0.4f else meanG
            val refB = if (yNorm < 0.65f) rowMeanB[y] * 0.6f + meanB * 0.4f else meanB
            for (x in 0 until aw) {
                val p = small[y * aw + x]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF

                val dr = r - refR
                val dg = g - refG
                val db = b - refB
                val distRow = sqrt(dr * dr * 0.30f + dg * dg * 0.45f + db * db * 0.25f)

                val gdr = r - meanR
                val gdg = g - meanG
                val gdb = b - meanB
                val distGlobal = sqrt(gdr * gdr * 0.30f + gdg * gdg * 0.45f + gdb * gdb * 0.25f)

                val colorDist = min(distRow, distGlobal * 0.92f)
                if (colorDist > maxDist) maxDist = colorDist

                // Soft central/lower prior encourages isolated subjects rising toward the clock.
                val xNorm = (x.toFloat() / aw.toFloat()) - 0.5f
                val horizWeight = (1f - (abs(xNorm) * 1.15f)).coerceIn(0.45f, 1.0f)
                val topSuppress = if (yNorm < 0.14f) (yNorm / 0.14f) * 0.5f else 1.0f
                val weighted = colorDist * horizWeight * topSuppress
                rawConfidence[y * aw + x] = weighted
            }
        }

        // Normalize robustly around the 92nd percentile distance.
        val sorted = rawConfidence.copyOf().also { it.sort() }
        val p92 = max(16f, sorted[(sorted.size * 0.92f).toInt().coerceIn(0, sorted.size - 1)])
        val normalized = FloatArray(aw * ah) { idx ->
            val v = (rawConfidence[idx] - 10f) / (p92 * 0.68f)
            v.coerceIn(0f, 1f)
        }

        // Flood-fill obvious connected background from the top edge down to reduce stray clouds/noise.
        val isBg = BooleanArray(aw * ah)
        val queue = IntArray(aw * ah)
        var head = 0
        var tail = 0
        for (x in 0 until aw) {
            if (normalized[x] < 0.42f) {
                isBg[x] = true
                queue[tail++] = x
            }
        }
        val dirs = intArrayOf(-1, 1, -aw, aw)
        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % aw
            val cy = cur / aw
            for (d in dirs) {
                val next = cur + d
                if (next < 0 || next >= aw * ah) continue
                val nx = next % aw
                val ny = next / aw
                if (abs(nx - cx) + abs(ny - cy) != 1) continue
                if (!isBg[next] && normalized[next] < 0.36f && ny < (ah * 0.85f).toInt()) {
                    isBg[next] = true
                    queue[tail++] = next
                }
            }
        }

        for (i in normalized.indices) {
            if (isBg[i]) normalized[i] = 0f
        }

        val smoothedSmall = BitmapProcessor.blurAlphaMask(normalized, aw, ah, radius = 2)

        // Bilinearly upsample compact confidence mask back to bitmap resolution.
        if (aw == width && ah == height) return smoothedSmall
        val full = FloatArray(width * height)
        for (y in 0 until height) {
            val fy = y.toFloat() * (ah - 1) / max(1, height - 1)
            val y0 = fy.toInt().coerceIn(0, ah - 1)
            val y1 = min(ah - 1, y0 + 1)
            val dy = fy - y0
            for (x in 0 until width) {
                val fx = x.toFloat() * (aw - 1) / max(1, width - 1)
                val x0 = fx.toInt().coerceIn(0, aw - 1)
                val x1 = min(aw - 1, x0 + 1)
                val dx = fx - x0
                val v00 = smoothedSmall[y0 * aw + x0]
                val v10 = smoothedSmall[y0 * aw + x1]
                val v01 = smoothedSmall[y1 * aw + x0]
                val v11 = smoothedSmall[y1 * aw + x1]
                val top = v00 + (v10 - v00) * dx
                val bot = v01 + (v11 - v01) * dx
                full[y * width + x] = top + (bot - top) * dy
            }
        }
        return full
    }
}
