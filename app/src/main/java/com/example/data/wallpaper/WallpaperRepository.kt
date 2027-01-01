package com.example.data.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.depth.BitmapProcessor
import com.example.data.model.SegmentationMode
import com.example.data.model.WallpaperItem
import com.example.data.preferences.DepthPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class WallpaperRepository(
    private val context: Context,
    private val preferencesRepository: DepthPreferencesRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val userWallpapersDir = File(context.filesDir, "wallpapers").apply { mkdirs() }
    private val thumbsDir = File(context.filesDir, "project_thumbs").apply { mkdirs() }

    val curatedWallpapers: List<WallpaperItem> = listOf(
        WallpaperItem(
            id = "builtin_woman",
            title = "Studio Portrait",
            subtitle = "Braided portrait · Soft bokeh sky",
            isBundled = true,
            drawableName = "img_portrait_woman",
            recommendedMode = SegmentationMode.PORTRAIT_ML.name,
            defaultClockYOffset = -0.02f,
            defaultSubjectScale = 1.0f,
            defaultClockSizeSp = 116f,
        ),
        WallpaperItem(
            id = "builtin_man",
            title = "Blue Sky Editorial",
            subtitle = "Navy hoodie · Vivid sky contrast",
            isBundled = true,
            drawableName = "img_portrait_man",
            recommendedMode = SegmentationMode.PORTRAIT_ML.name,
            defaultClockYOffset = 0.04f,
            defaultSubjectScale = 1.04f,
            defaultClockSizeSp = 118f,
        ),
        WallpaperItem(
            id = "builtin_flower",
            title = "Camellia Macro",
            subtitle = "Object depth · Deep navy bokeh",
            isBundled = true,
            drawableName = "img_camellia_flower",
            recommendedMode = SegmentationMode.OBJECT_SALIENCY.name,
            defaultClockYOffset = 0.0f,
            defaultSubjectScale = 1.0f,
            defaultClockSizeSp = 114f,
        ),
        WallpaperItem(
            id = "builtin_bonsai",
            title = "Twilight Bonsai",
            subtitle = "Silhouette depth · Sunset reflection",
            isBundled = true,
            drawableName = "img_sunset_bonsai",
            recommendedMode = SegmentationMode.OBJECT_SALIENCY.name,
            defaultClockYOffset = 0.01f,
            defaultSubjectScale = 1.0f,
            defaultClockSizeSp = 114f,
        ),
    )

    val allWallpapersFlow: Flow<List<WallpaperItem>> =
        preferencesRepository.customWallpapersJsonFlow.map { raw ->
            curatedWallpapers + decodeCustomList(raw)
        }

    fun resolveDrawableResId(drawableName: String?): Int? {
        return when (drawableName) {
            "img_portrait_woman" -> R.drawable.img_portrait_woman
            "img_portrait_man" -> R.drawable.img_portrait_man
            "img_camellia_flower" -> R.drawable.img_camellia_flower
            "img_sunset_bonsai" -> R.drawable.img_sunset_bonsai
            else -> null
        }
    }

    fun createTempCameraCaptureUri(): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        // Clean stale temporary camera captures
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(3)?.forEach { it.delete() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun takePersistableReadPermission(uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
            // Internal copy guarantees persistence even when a provider does not support persistable grants.
        }
    }

    suspend fun loadPreviewBitmapFromUri(uri: Uri, maxDimPx: Int = 2400): Bitmap? =
        withContext(Dispatchers.IO) {
            val tempFile = File(context.cacheDir, "import_preview_tmp.bin")
            if (!BitmapProcessor.copyUriToInternalFile(context, uri, tempFile)) return@withContext null
            val bm = BitmapProcessor.decodeSampledFile(tempFile, maxDimPx)
            tempFile.delete()
            bm
        }

    suspend fun saveCroppedUserWallpaper(
        sourceUri: Uri?,
        croppedBitmap: Bitmap,
        label: String = "My Photo",
        replaceWallpaperId: String? = null,
    ): WallpaperItem? = withContext(Dispatchers.IO) {
        val id = if (replaceWallpaperId != null && !replaceWallpaperId.startsWith("builtin_")) {
            replaceWallpaperId
        } else {
            "user_${UUID.randomUUID().toString().take(8)}"
        }

        // Preserve unmodified original source file for non-destructive future re-crops.
        val originalFile = File(userWallpapersDir, "${id}_original.bin")
        if (sourceUri != null && !originalFile.exists()) {
            BitmapProcessor.copyUriToInternalFile(context, sourceUri, originalFile)
        }

        // Save cropped output losslessly as PNG so sharp edges, gradients, and colors never degrade.
        val destFile = File(userWallpapersDir, "$id.png")
        val legacyJpg = File(userWallpapersDir, "$id.jpg")
        val tempFile = File(userWallpapersDir, "$id.png.tmp")
        val saved = try {
            tempFile.outputStream().use { fos ->
                croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (destFile.exists()) destFile.delete()
            val ok = tempFile.renameTo(destFile)
            if (ok && legacyJpg.exists()) legacyJpg.delete()
            ok
        } catch (_: Exception) {
            if (tempFile.exists()) tempFile.delete()
            false
        }
        if (!saved) return@withContext null

        val item = WallpaperItem(
            id = id,
            title = label,
            subtitle = "${croppedBitmap.width}×${croppedBitmap.height} · Lossless local",
            isBundled = false,
            localFilePath = destFile.absolutePath,
            sourceUriString = sourceUri?.toString(),
            widthPx = croppedBitmap.width,
            heightPx = croppedBitmap.height,
            recommendedMode = SegmentationMode.AUTO.name,
            isOnlineDownloaded = false,
        )

        val existing = decodeCustomList(preferencesRepository.customWallpapersJsonFlow.first())
        val updated = if (replaceWallpaperId != null && existing.any { it.id == replaceWallpaperId }) {
            existing.map { if (it.id == replaceWallpaperId) item else it }
        } else {
            listOf(item) + existing
        }
        preferencesRepository.saveCustomWallpapersJson(json.encodeToString(updated))
        item
    }

    /**
     * Loads the highest-resolution unmodified original file for re-cropping if available.
     */
    suspend fun loadOriginalWallpaperBitmap(item: WallpaperItem, maxDimPx: Int = 2560): Bitmap? =
        withContext(Dispatchers.IO) {
            val origFile = File(userWallpapersDir, "${item.id}_original.bin")
            if (origFile.exists() && origFile.length() > 0L) {
                BitmapProcessor.decodeSampledFile(origFile, maxDimPx)?.let { return@withContext it }
            }
            item.localFilePath?.let { path ->
                val f = File(path)
                if (f.exists()) return@withContext BitmapProcessor.decodeSampledFile(f, maxDimPx)
            }
            null
        }

    suspend fun saveProjectThumbnail(projectId: String, bitmap: Bitmap): String? =
        withContext(Dispatchers.IO) {
            val file = File(thumbsDir, "${projectId}.jpg")
            val scaled = Bitmap.createScaledBitmap(bitmap, 270, 540, true)
            val ok = try {
                file.outputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                true
            } catch (_: Exception) {
                false
            } finally {
                if (scaled !== bitmap) scaled.recycle()
            }
            if (ok) file.absolutePath else null
        }

    suspend fun deleteProjectThumbnail(path: String?) = withContext(Dispatchers.IO) {
        if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
    }

    suspend fun importUserWallpaper(uri: Uri, label: String = "My Photo"): WallpaperItem? =
        withContext(Dispatchers.IO) {
            takePersistableReadPermission(uri)
            val id = "user_${UUID.randomUUID().toString().take(8)}"
            val destFile = File(userWallpapersDir, "$id.bin")
            if (!BitmapProcessor.copyUriToInternalFile(context, uri, destFile)) return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(destFile.absolutePath, bounds)

            val item = WallpaperItem(
                id = id,
                title = label,
                subtitle = if (bounds.outWidth > 0) {
                    "${bounds.outWidth}×${bounds.outHeight} · Original photo"
                } else {
                    "Imported from Gallery"
                },
                isBundled = false,
                localFilePath = destFile.absolutePath,
                sourceUriString = uri.toString(),
                widthPx = bounds.outWidth.coerceAtLeast(0),
                heightPx = bounds.outHeight.coerceAtLeast(0),
                recommendedMode = SegmentationMode.AUTO.name,
            )
            val existing = decodeCustomList(preferencesRepository.customWallpapersJsonFlow.first())
            preferencesRepository.saveCustomWallpapersJson(json.encodeToString(listOf(item) + existing))
            item
        }

    suspend fun registerDownloadedWallpaperFile(
        file: File,
        title: String,
        sourceAttribution: String,
        sourceUrl: String,
        widthPx: Int,
        heightPx: Int,
    ): WallpaperItem? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() <= 0L) return@withContext null
        val id = "online_${UUID.randomUUID().toString().take(8)}"
        val ext = file.extension.ifBlank { "jpg" }.lowercase()
        val destFile = File(userWallpapersDir, "$id.$ext")
        val copied = runCatching {
            file.copyTo(destFile, overwrite = true)
            destFile.exists() && destFile.length() > 0L
        }.getOrDefault(false)
        if (!copied) return@withContext null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(destFile.absolutePath, bounds)
        val w = if (bounds.outWidth > 0) bounds.outWidth else widthPx
        val h = if (bounds.outHeight > 0) bounds.outHeight else heightPx

        val item = WallpaperItem(
            id = id,
            title = title.take(36),
            subtitle = buildString {
                if (w > 0 && h > 0) append("${w}×${h} · ")
                append(sourceAttribution.ifBlank { "Downloaded" })
            },
            isBundled = false,
            localFilePath = destFile.absolutePath,
            sourceUriString = sourceUrl,
            widthPx = w,
            heightPx = h,
            recommendedMode = SegmentationMode.AUTO.name,
            isOnlineDownloaded = true,
            attributionText = sourceAttribution,
        )
        val existing = decodeCustomList(preferencesRepository.customWallpapersJsonFlow.first())
        preferencesRepository.saveCustomWallpapersJson(json.encodeToString(listOf(item) + existing))
        item
    }

    suspend fun deleteUserWallpaper(id: String) = withContext(Dispatchers.IO) {
        val existing = decodeCustomList(preferencesRepository.customWallpapersJsonFlow.first())
        val target = existing.find { it.id == id }
        if (target?.localFilePath != null) {
            runCatching { File(target.localFilePath).delete() }
        }
        runCatching { File(userWallpapersDir, "${id}_original.bin").delete() }
        val uriStr = target?.sourceUriString
        val remaining = existing.filterNot { it.id == id }
        if (uriStr != null && uriStr.startsWith("content://") && remaining.none { it.sourceUriString == uriStr }) {
            try {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(uriStr),
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
        }
        preferencesRepository.saveCustomWallpapersJson(json.encodeToString(remaining))
    }

    private fun decodeCustomList(raw: String): List<WallpaperItem> {
        return runCatching {
            json.decodeFromString<List<WallpaperItem>>(raw)
                .filter { item -> item.localFilePath != null && File(item.localFilePath).exists() }
        }.getOrDefault(emptyList())
    }
}
