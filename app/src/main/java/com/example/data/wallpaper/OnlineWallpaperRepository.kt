package com.example.data.wallpaper

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class OnlineWallpaperCategory(val label: String, val searchQuery: String) {
    FEATURED("Featured", "scenic vertical wallpaper landscape"),
    NATURE("Nature", "nature mountain forest vertical photo"),
    ABSTRACT("Abstract", "abstract colorful gradient art"),
    MINIMAL("Minimal", "minimalist architecture sky photo"),
    ARCHITECTURE("Architecture", "modern architecture skyscraper night"),
    SPACE("Space", "nebula galaxy stars astronomy"),
    TECHNOLOGY("Technology", "neon city lights night futuristic"),
    DARK("Dark", "dark moody night sky silhouette"),
    AESTHETIC("Aesthetic", "sunset pastel clouds aesthetic"),
    PORTRAIT("Portrait", "portrait photography blurred background"),
    LANDSCAPE("Landscape", "alpine lake sunset reflection"),
}

data class OnlineWallpaperItem(
    val id: String,
    val title: String,
    val author: String,
    val license: String,
    val thumbUrl: String,
    val downloadUrl: String,
    val sourcePageUrl: String,
    val widthPx: Int,
    val heightPx: Int,
    val mimeType: String,
) {
    val attributionLine: String
        get() = listOf(
            author.takeIf { it.isNotBlank() }?.let { "By $it" },
            license.takeIf { it.isNotBlank() },
            "Wikimedia Commons",
        ).filterNotNull().joinToString(" · ")
}

sealed interface OnlineFeedResult {
    data class Success(
        val items: List<OnlineWallpaperItem>,
        val nextOffset: Int?,
        val hasMore: Boolean,
    ) : OnlineFeedResult

    data object Offline : OnlineFeedResult
    data class Error(val message: String) : OnlineFeedResult
}

/**
 * Genuine, keyless online wallpaper discovery client backed by Wikimedia Commons'
 * open MediaWiki API (CC / Public Domain media with explicit attribution).
 *
 * Also builds official external Pinterest explore links (`ACTION_VIEW`) without
 * scraping Pinterest, bypassing API terms, or embedding secret API keys.
 */
class OnlineWallpaperRepository(private val context: Context) {

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun searchWallpapers(
        query: String,
        offset: Int = 0,
        limit: Int = 18,
    ): OnlineFeedResult = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext OnlineFeedResult.Offline
        }
        val cleanQuery = query.trim().ifBlank { OnlineWallpaperCategory.FEATURED.searchQuery }
        try {
            val url = URL(buildSearchUrl(cleanQuery, offset, limit))
            val body = httpGetJson(url)
            parseWikimediaResponse(body, limit)
        } catch (e: Exception) {
            OnlineFeedResult.Error(e.message ?: "Unable to load online wallpapers.")
        }
    }

    suspend fun downloadWallpaperToCache(
        item: OnlineWallpaperItem,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(IllegalStateException("No internet connection."))
        }
        val ext = when {
            item.mimeType.contains("png", ignoreCase = true) -> "png"
            item.mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        val cacheDir = File(context.cacheDir, "online_downloads").apply { mkdirs() }
        val safeId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
        val outFile = File(cacheDir, "$safeId.$ext")
        val tmpFile = File(cacheDir, "$safeId.$ext.tmp")
        var conn: HttpURLConnection? = null
        try {
            val targetUrl = URL(item.downloadUrl)
            conn = (targetUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Download failed (HTTP $code)."))
            }
            val contentType = conn.contentType.orEmpty()
            if (contentType.isNotBlank() && !contentType.startsWith("image/", ignoreCase = true)) {
                return@withContext Result.failure(IllegalStateException("Server did not return an image."))
            }
            val totalBytes = conn.contentLengthLong
            var readTotal = 0L
            val buf = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        readTotal += n
                        if (totalBytes > 0L) {
                            onProgress((readTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            if (!tmpFile.exists() || tmpFile.length() == 0L) {
                tmpFile.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded file was empty."))
            }
            if (outFile.exists()) outFile.delete()
            tmpFile.renameTo(outFile)
            onProgress(1f)
            Result.success(outFile)
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun httpGetJson(url: URL): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Wallpaper server returned HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val USER_AGENT = "PDDepthEffectAndroid/1.2.0 (philipodickson96@gmail.com)"

        fun buildSearchUrl(query: String, offset: Int = 0, limit: Int = 18): String {
            val searchWithFilter = "$query filetype:bitmap"
            val encoded = URLEncoder.encode(searchWithFilter, "UTF-8")
            val safeLimit = limit.coerceIn(6, 30)
            val safeOffset = offset.coerceAtLeast(0)
            return "https://commons.wikimedia.org/w/api.php" +
                "?action=query" +
                "&format=json" +
                "&generator=search" +
                "&gsrnamespace=6" +
                "&gsrsearch=$encoded" +
                "&gsrlimit=$safeLimit" +
                "&gsroffset=$safeOffset" +
                "&prop=imageinfo" +
                "&iiprop=url|size|mime|extmetadata" +
                "&iiurlwidth=720" +
                "&iiextmetadatafilter=Artist|LicenseShortName|ImageDescription"
        }

        fun buildPinterestExploreUrl(query: String): String {
            val safeQ = query.trim().ifBlank { "3d depth lock screen wallpaper" }
            val encoded = URLEncoder.encode("$safeQ phone wallpaper", "UTF-8")
            return "https://www.pinterest.com/search/pins/?q=$encoded"
        }

        /**
         * Parses Wikimedia Commons generator=search response into high-res image items.
         * Internal visibility enables clean JVM unit testing.
         */
        internal fun parseWikimediaResponse(rawJson: String, limit: Int = 18): OnlineFeedResult {
            return try {
                val root = JSONObject(rawJson)
                val queryObj = root.optJSONObject("query")
                    ?: return OnlineFeedResult.Success(emptyList(), null, false)
                val pages = queryObj.optJSONObject("pages")
                    ?: return OnlineFeedResult.Success(emptyList(), null, false)

                val items = mutableListOf<OnlineWallpaperItem>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val page = pages.optJSONObject(key) ?: continue
                    val infoArr = page.optJSONArray("imageinfo") ?: continue
                    if (infoArr.length() == 0) continue
                    val info = infoArr.optJSONObject(0) ?: continue
                    val mime = info.optString("mime")
                    if (!mime.startsWith("image/jpeg") && !mime.startsWith("image/png") && !mime.startsWith("image/webp")) {
                        continue
                    }
                    val w = info.optInt("width", 0)
                    val h = info.optInt("height", 0)
                    if (w < 600 || h < 600) continue

                    val downloadUrl = info.optString("url")
                    val thumbUrl = info.optString("thumburl").ifBlank { downloadUrl }
                    if (downloadUrl.isBlank()) continue

                    val pageUrl = info.optString("descriptionurl")
                    val rawTitle = page.optString("title")
                        .removePrefix("File:")
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .trim()
                        .ifBlank { "Wallpaper" }

                    val meta = info.optJSONObject("extmetadata")
                    val author = stripHtml(meta?.optJSONObject("Artist")?.optString("value").orEmpty()).take(48)
                    val license = stripHtml(meta?.optJSONObject("LicenseShortName")?.optString("value").orEmpty()).take(32)

                    items.add(
                        OnlineWallpaperItem(
                            id = "wm_${page.optLong("pageid", key.hashCode().toLong())}",
                            title = rawTitle,
                            author = author,
                            license = license,
                            thumbUrl = thumbUrl,
                            downloadUrl = downloadUrl,
                            sourcePageUrl = pageUrl,
                            widthPx = w,
                            heightPx = h,
                            mimeType = mime,
                        )
                    )
                }

                val nextOffset = root.optJSONObject("continue")?.optInt("gsroffset", -1)?.takeIf { it >= 0 }
                OnlineFeedResult.Success(
                    items = items.take(limit.coerceAtLeast(1)),
                    nextOffset = nextOffset,
                    hasMore = nextOffset != null,
                )
            } catch (e: Exception) {
                OnlineFeedResult.Error(e.message ?: "Failed to parse wallpaper feed.")
            }
        }

        private fun stripHtml(input: String): String {
            return input.replace(Regex("<[^>]*>"), " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}
