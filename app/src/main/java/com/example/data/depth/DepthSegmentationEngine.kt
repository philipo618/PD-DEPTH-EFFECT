package com.example.data.depth

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.data.model.DepthProcessingState
import com.example.data.model.SegmentationMode
import com.example.data.model.WallpaperItem
import com.example.data.wallpaper.WallpaperRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Orchestrates on-device foreground extraction, alpha refinement, feathering,
 * edge decontamination (de-halo), manual touch-up masks, and disk caching
 * across Android 7–16+ devices while preserving full display image sharpness.
 */
class DepthSegmentationEngine(
    private val context: Context,
    private val wallpaperRepository: WallpaperRepository,
) {
    private val cacheDir: File = File(context.filesDir, "depth_cache").apply { mkdirs() }
    private val manualOverrideDir: File = File(context.filesDir, "manual_masks").apply { mkdirs() }

    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        Segmentation.getClient(options)
    }

    suspend fun processWallpaper(
        item: WallpaperItem,
        depthEnabled: Boolean,
        mode: SegmentationMode,
        threshold: Float,
        featherPx: Float,
        maxSizePx: Int,
        edgeDecontamination: Boolean = true,
        forceReprocess: Boolean = false,
        onProgress: (stage: String, progress: Float) -> Unit = { _, _ -> },
    ): DepthProcessingState = withContext(Dispatchers.Default) {
        val startMs = System.currentTimeMillis()
        val displayMaxPx = maxSizePx.coerceIn(1440, 2560)
        onProgress("Loading high-res image…", 0.12f)
        val baseBitmap = loadWallpaperBitmap(item, displayMaxPx)
            ?: return@withContext DepthProcessingState.Error("Unable to load wallpaper image.")

        val autoClockDark = BitmapProcessor.shouldUseDarkClockText(baseBitmap)

        if (!depthEnabled) {
            baseBitmap.recycle()
            return@withContext DepthProcessingState.Fallback(
                reason = "Depth Effect is disabled",
                autoClockDark = autoClockDark,
            )
        }

        val manualFile = File(manualOverrideDir, "${item.id}_manual.png")
        val hasManualEdits = manualFile.exists() && manualFile.length() > 0L

        val cacheKey = buildCacheKey(item.id, mode, threshold, featherPx, edgeDecontamination, displayMaxPx)
        val cachedMaskFile = File(cacheDir, "$cacheKey.png")

        // Instant cached reuse — never re-runs expensive ML Kit on screen wake
        if (!forceReprocess && hasManualEdits) {
            baseBitmap.recycle()
            return@withContext DepthProcessingState.Ready(
                wallpaperId = item.id,
                foregroundMaskPath = manualFile.absolutePath,
                engineUsed = "Manual Refined (Cached)",
                coveragePercent = 0,
                autoClockDark = autoClockDark,
                hasManualEdits = true,
                processingTimeMs = System.currentTimeMillis() - startMs,
                fromCache = true,
            )
        }
        if (!forceReprocess && cachedMaskFile.exists() && cachedMaskFile.length() > 0L) {
            baseBitmap.recycle()
            return@withContext DepthProcessingState.Ready(
                wallpaperId = item.id,
                foregroundMaskPath = cachedMaskFile.absolutePath,
                engineUsed = mode.label + " (Cached)",
                coveragePercent = 0,
                autoClockDark = autoClockDark,
                hasManualEdits = false,
                processingTimeMs = System.currentTimeMillis() - startMs,
                fromCache = true,
            )
        }

        // Run segmentation on a fast, memory-safe working copy while keeping the
        // display & foreground cutout bitmap at full target resolution.
        val workMaxPx = 960
        val workBitmap: Bitmap = if (max(baseBitmap.width, baseBitmap.height) > workMaxPx) {
            val scale = workMaxPx.toFloat() / max(baseBitmap.width, baseBitmap.height).toFloat()
            val ww = max(1, (baseBitmap.width * scale).roundToInt())
            val wh = max(1, (baseBitmap.height * scale).roundToInt())
            Bitmap.createScaledBitmap(baseBitmap, ww, wh, true)
        } else {
            baseBitmap
        }

        try {
            var engineName = "ML Kit Portrait"
            var workMask: FloatArray? = null
            var coverage = 0

            val tryMlKit = mode == SegmentationMode.PORTRAIT_ML || mode == SegmentationMode.AUTO
            if (tryMlKit) {
                coroutineContext.ensureActive()
                onProgress("Analyzing subject (ML Kit)…", 0.36f)
                val mlResult = runMlKitSelfieSegmentation(workBitmap)
                if (mlResult != null) {
                    val mlCoverage = computeCoveragePercent(mlResult, threshold)
                    if (mlCoverage in 5..91) {
                        workMask = mlResult
                        coverage = mlCoverage
                        engineName = "ML Kit Selfie Segmentation"
                    }
                }
            }

            if (workMask == null && mode != SegmentationMode.PORTRAIT_ML) {
                coroutineContext.ensureActive()
                onProgress("Running object saliency pass…", 0.56f)
                val saliency = SaliencySegmenter.extractConfidenceMask(workBitmap)
                val salCoverage = computeCoveragePercent(saliency, threshold)
                if (salCoverage in 5..88) {
                    workMask = saliency
                    coverage = salCoverage
                    engineName = "Smart Subject Saliency"
                }
            }

            if (workMask == null) {
                if (workBitmap !== baseBitmap) workBitmap.recycle()
                baseBitmap.recycle()
                return@withContext DepthProcessingState.Fallback(
                    reason = "No isolated foreground subject detected. Use Refine Mask to paint one manually.",
                    autoClockDark = autoClockDark,
                )
            }

            // Upsample smooth confidence mask onto full high-resolution bitmap
            val fullMask = if (workBitmap.width == baseBitmap.width && workBitmap.height == baseBitmap.height) {
                workMask
            } else {
                upsampleFloatMask(workMask, workBitmap.width, workBitmap.height, baseBitmap.width, baseBitmap.height)
            }
            if (workBitmap !== baseBitmap) workBitmap.recycle()

            coroutineContext.ensureActive()
            onProgress("Refining edges…", 0.78f)
            val scaledFeather = featherPx * (max(baseBitmap.width, baseBitmap.height) / 1080f).coerceIn(1f, 2f)
            val refinedMask = refineAndFeatherMask(
                confidence = fullMask,
                width = baseBitmap.width,
                height = baseBitmap.height,
                threshold = threshold,
                featherPx = scaledFeather,
            )

            onProgress("Building crisp foreground layer…", 0.90f)
            val foregroundCutout = composeForegroundCutout(
                source = baseBitmap,
                alphaMask = refinedMask,
                decontaminateEdges = edgeDecontamination,
            )
            writePngAtomically(foregroundCutout, cachedMaskFile)
            foregroundCutout.recycle()
            baseBitmap.recycle()

            if (forceReprocess && manualFile.exists()) {
                manualFile.delete()
            }

            DepthProcessingState.Ready(
                wallpaperId = item.id,
                foregroundMaskPath = cachedMaskFile.absolutePath,
                engineUsed = engineName,
                coveragePercent = coverage,
                autoClockDark = autoClockDark,
                hasManualEdits = false,
                processingTimeMs = System.currentTimeMillis() - startMs,
                fromCache = false,
            )
        } catch (ce: CancellationException) {
            if (workBitmap !== baseBitmap) workBitmap.recycle()
            baseBitmap.recycle()
            throw ce
        } catch (_: OutOfMemoryError) {
            if (workBitmap !== baseBitmap) workBitmap.recycle()
            baseBitmap.recycle()
            DepthProcessingState.Error("Low memory while processing image. Lower resolution in Settings.")
        } catch (_: Exception) {
            if (workBitmap !== baseBitmap) workBitmap.recycle()
            baseBitmap.recycle()
            DepthProcessingState.Fallback(
                reason = "Segmentation could not complete; showing standard wallpaper. Try Refine Mask.",
                autoClockDark = autoClockDark,
            )
        }
    }

    suspend fun loadWallpaperBitmap(item: WallpaperItem, maxSizePx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            if (item.isBundled) {
                val resId = wallpaperRepository.resolveDrawableResId(item.drawableName) ?: return@withContext null
                BitmapProcessor.decodeSampledResource(context, resId, maxSizePx)
            } else {
                val path = item.localFilePath ?: return@withContext null
                BitmapProcessor.decodeSampledFile(File(path), maxSizePx)
            }
        }

    suspend fun saveManualCutout(itemId: String, editedCutout: Bitmap): String? =
        withContext(Dispatchers.IO) {
            val outFile = File(manualOverrideDir, "${itemId}_manual.png")
            if (writePngAtomically(editedCutout, outFile)) outFile.absolutePath else null
        }

    suspend fun clearManualCutout(itemId: String) = withContext(Dispatchers.IO) {
        val file = File(manualOverrideDir, "${itemId}_manual.png")
        if (file.exists()) file.delete()
    }

    suspend fun clearCacheForWallpaper(itemId: String) = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.filter { it.name.startsWith("${itemId}_") }?.forEach { it.delete() }
        val manual = File(manualOverrideDir, "${itemId}_manual.png")
        if (manual.exists()) manual.delete()
    }

    suspend fun clearCache(): Long = withContext(Dispatchers.IO) {
        val freed = getCacheSizeBytes()
        cacheDir.listFiles()?.forEach { it.delete() }
        freed
    }

    suspend fun getCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        val c1 = cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
        val c2 = manualOverrideDir.listFiles()?.sumOf { it.length() } ?: 0L
        c1 + c2
    }

    fun loadForegroundBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun runMlKitSelfieSegmentation(bitmap: Bitmap): FloatArray? {
        return try {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            suspendCancellableCoroutine { cont ->
                segmenter.process(inputImage)
                    .addOnSuccessListener { mask ->
                        try {
                            val buf = mask.buffer
                            buf.rewind()
                            val mw = mask.width
                            val mh = mask.height
                            val raw = FloatArray(mw * mh)
                            for (i in raw.indices) {
                                raw[i] = buf.float.coerceIn(0f, 1f)
                            }
                            if (mw == bitmap.width && mh == bitmap.height) {
                                if (cont.isActive) cont.resume(raw)
                            } else {
                                val resized = upsampleFloatMask(raw, mw, mh, bitmap.width, bitmap.height)
                                if (cont.isActive) cont.resume(resized)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun upsampleFloatMask(
        src: FloatArray,
        sw: Int,
        sh: Int,
        dw: Int,
        dh: Int,
    ): FloatArray {
        val dst = FloatArray(dw * dh)
        for (y in 0 until dh) {
            val fy = y.toFloat() * (sh - 1) / (dh - 1).coerceAtLeast(1)
            val y0 = fy.toInt().coerceIn(0, sh - 1)
            val y1 = (y0 + 1).coerceAtMost(sh - 1)
            val dy = fy - y0
            for (x in 0 until dw) {
                val fx = x.toFloat() * (sw - 1) / (dw - 1).coerceAtLeast(1)
                val x0 = fx.toInt().coerceIn(0, sw - 1)
                val x1 = (x0 + 1).coerceAtMost(sw - 1)
                val dx = fx - x0
                val v00 = src[y0 * sw + x0]
                val v10 = src[y0 * sw + x1]
                val v01 = src[y1 * sw + x0]
                val v11 = src[y1 * sw + x1]
                val top = v00 + (v10 - v00) * dx
                val bot = v01 + (v11 - v01) * dx
                dst[y * dw + x] = top + (bot - top) * dy
            }
        }
        return dst
    }

    internal fun refineAndFeatherMask(
        confidence: FloatArray,
        width: Int,
        height: Int,
        threshold: Float,
        featherPx: Float,
    ): FloatArray {
        val band = 0.075f
        val low = (threshold - band).coerceIn(0f, 0.95f)
        val high = (threshold + band).coerceIn(low + 0.02f, 1f)
        val range = high - low
        val alpha = FloatArray(confidence.size) { i ->
            val t = ((confidence[i] - low) / range).coerceIn(0f, 1f)
            t * t * (3f - 2f * t)
        }
        val radius = featherPx.roundToInt().coerceIn(0, 6)
        return if (radius > 0) BitmapProcessor.blurAlphaMask(alpha, width, height, radius) else alpha
    }

    internal fun computeCoveragePercent(confidence: FloatArray, threshold: Float): Int {
        if (confidence.isEmpty()) return 0
        var count = 0
        var total = 0
        val step = (confidence.size / 12_000).coerceAtLeast(1)
        var i = 0
        while (i < confidence.size) {
            if (confidence[i] >= threshold) count++
            total++
            i += step
        }
        return if (total > 0) ((count * 100f) / total).roundToInt() else 0
    }

    /**
     * Composites foreground RGBA cutout with optional edge color decontamination
     * to suppress bright sky fringes / white outlines around hair and shoulders.
     */
    internal fun composeForegroundCutout(
        source: Bitmap,
        alphaMask: FloatArray,
        decontaminateEdges: Boolean,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val outPixels = IntArray(w * h)

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val i = row + x
                val rawA = alphaMask[i].coerceIn(0f, 1f)
                // Suppress faint background bleed below 6% alpha
                val effectiveA = if (rawA < 0.06f) 0f else rawA
                val aInt = (effectiveA * 255f).roundToInt()
                if (aInt == 0) {
                    outPixels[i] = 0x00000000
                    continue
                }

                var rgb = srcPixels[i] and 0x00FFFFFF
                if (decontaminateEdges && effectiveA < 0.90f && x in 1 until (w - 1) && y in 1 until (h - 1)) {
                    // Gently pull translucent edge pixel color toward its highest-alpha solid neighbor
                    var bestA = effectiveA
                    var bestRgb = rgb
                    val neighbors = intArrayOf(i - 1, i + 1, i - w, i + w)
                    for (n in neighbors) {
                        if (alphaMask[n] > bestA + 0.14f) {
                            bestA = alphaMask[n]
                            bestRgb = srcPixels[n] and 0x00FFFFFF
                        }
                    }
                    if (bestRgb != rgb) {
                        val mix = ((0.92f - effectiveA) * 0.55f).coerceIn(0f, 0.50f)
                        val r0 = (rgb shr 16) and 0xFF
                        val g0 = (rgb shr 8) and 0xFF
                        val b0 = rgb and 0xFF
                        val r1 = (bestRgb shr 16) and 0xFF
                        val g1 = (bestRgb shr 8) and 0xFF
                        val b1 = bestRgb and 0xFF
                        val r = min(255, max(0, (r0 + (r1 - r0) * mix).roundToInt()))
                        val g = min(255, max(0, (g0 + (g1 - g0) * mix).roundToInt()))
                        val b = min(255, max(0, (b0 + (b1 - b0) * mix).roundToInt()))
                        rgb = (r shl 16) or (g shl 8) or b
                    }
                }
                outPixels[i] = (aInt shl 24) or rgb
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(outPixels, 0, w, 0, 0, w, h)
        }
    }

    private fun writePngAtomically(bitmap: Bitmap, dest: File): Boolean {
        val temp = File(dest.parentFile, "${dest.name}.tmp")
        return try {
            FileOutputStream(temp).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (dest.exists()) dest.delete()
            temp.renameTo(dest)
        } catch (_: Exception) {
            if (temp.exists()) temp.delete()
            false
        }
    }

    private fun buildCacheKey(
        wallpaperId: String,
        mode: SegmentationMode,
        threshold: Float,
        featherPx: Float,
        decontaminate: Boolean,
        maxSizePx: Int,
    ): String {
        val tInt = (threshold * 100).roundToInt()
        val fInt = (featherPx * 10).roundToInt()
        val dTag = if (decontaminate) "dh1" else "dh0"
        return "${wallpaperId}_${mode.name}_${tInt}_${fInt}_${dTag}_$maxSizePx"
    }
}
