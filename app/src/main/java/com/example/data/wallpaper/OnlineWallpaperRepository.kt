package com.example.data.wallpaper

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException

enum class OnlineWallpaperCategory(
    val label: String,
    val searchQuery: String,
    val fallbackQuery: String,
) {
    FEATURED("Featured", "mountain lake sunset", "landscape photography"),
    NATURE("Nature", "forest waterfall mountain", "nature landscape"),
    ABSTRACT("Abstract", "abstract painting colorful", "colorful texture art"),
    MINIMAL("Minimal", "minimalist architecture sky", "architecture blue sky"),
    ARCHITECTURE("Architecture", "skyscraper night city", "modern building"),
    SPACE("Space", "nebula galaxy hubble", "milky way stars"),
    TECHNOLOGY("Technology", "neon city night tokyo", "city lights night"),
    DARK("Dark", "aurora borealis night sky", "night sky stars"),
    AESTHETIC("Aesthetic", "sunset clouds pink sky", "golden hour sky"),
    PORTRAIT("Portrait", "woman portrait outdoor", "portrait photography"),
    LANDSCAPE("Landscape", "alpine valley reflection", "mountain lake"),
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
    val isPortrait: Boolean
        get() = heightPx >= widthPx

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
 * Also supplies Wikimedia-compliant User-Agent headers for Coil image loading,
 * proper `%7C` query encoding, smart fallback search queries, non-photo filtering,
 * and portrait-first sorting suited for phone lock screens.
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
        fallbackQuery: String? = null,
        offset: Int = 0,
        limit: Int = 24,
    ): OnlineFeedResult = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            return@withContext OnlineFeedResult.Offline
        }
        val cleanQuery = query.trim().ifBlank { OnlineWallpaperCategory.FEATURED.searchQuery }

        val primary = executeSearchRequest(cleanQuery, offset = offset, limit = limit)
        if (primary is OnlineFeedResult.Success && primary.items.isNotEmpty()) {
            return@withContext primary
        }
        if (primary is OnlineFeedResult.Offline) {
            return@withContext primary
        }

        // Fallback search when primary returns 0 usable photos (e.g., overly specific query).
        if (offset == 0) {
            val backupTerm = fallbackQuery?.trim()?.takeIf { it.isNotBlank() && !it.equals(cleanQuery, ignoreCase = true) }
                ?: simplifyQuery(cleanQuery)
            if (!backupTerm.isNullOrBlank()) {
                val backup = executeSearchRequest(backupTerm, offset = 0, limit = limit)
                if (backup is OnlineFeedResult.Success && backup.items.isNotEmpty()) {
                    return@withContext backup
                }
            }
        }
        primary
    }

    private fun executeSearchRequest(query: String, offset: Int, limit: Int): OnlineFeedResult {
        return try {
            val body = httpGetJsonWithRedirects(buildSearchUrl(query, offset, limit))
            parseWikimediaResponse(body, limit)
        } catch (_: UnknownHostException) {
            OnlineFeedResult.Offline
        } catch (_: ConnectException) {
            OnlineFeedResult.Offline
        } catch (_: SocketTimeoutException) {
            OnlineFeedResult.Error("Connection timed out. Please tap Retry.")
        } catch (e: HttpStatusException) {
            val friendly = when (e.code) {
                403 -> "Image server temporarily blocked the request (HTTP 403). Please tap Retry."
                429 -> "Too many requests right now (HTTP 429). Wait a moment and tap Retry."
                in 500..599 -> "Wallpaper server is busy (HTTP ${e.code}). Please try again shortly."
                else -> "Wallpaper server returned HTTP ${e.code}."
            }
            OnlineFeedResult.Error(friendly)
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
        // Try HD thumbnail first (fast & lock-screen crisp), or fall back to original file URL.
        val urlsToTry = listOf(item.thumbUrl, item.downloadUrl)
            .map { it.trim() }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()

        if (urlsToTry.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Invalid image URL."))
        }

        val cacheDir = File(context.cacheDir, "online_downloads").apply { mkdirs() }
        val safeId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
        var lastError: Exception? = null

        for (candidateUrl in urlsToTry) {
            val ext = inferExtension(candidateUrl, item.mimeType)
            val outFile = File(cacheDir, "$safeId.$ext")
            val tmpFile = File(cacheDir, "$safeId.$ext.tmp")
            try {
                downloadSingleUrl(candidateUrl, tmpFile, onProgress)
                if (tmpFile.exists() && tmpFile.length() > 0L) {
                    if (outFile.exists()) outFile.delete()
                    tmpFile.renameTo(outFile)
                    onProgress(1f)
                    return@withContext Result.success(outFile)
                }
                tmpFile.delete()
            } catch (e: Exception) {
                if (tmpFile.exists()) tmpFile.delete()
                lastError = e
            }
        }
        Result.failure(lastError ?: IllegalStateException("Download failed. Try another photo."))
    }

    private fun downloadSingleUrl(
        rawUrl: String,
        tmpFile: File,
        onProgress: (Float) -> Unit,
    ) {
        val conn = openConnectionFollowingRedirects(rawUrl, accept = "image/*,*/*;q=0.8", connectMs = 10_000, readMs = 25_000)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw HttpStatusException(code)
            }
            val contentType = conn.contentType.orEmpty()
            if (contentType.isNotBlank() && !contentType.startsWith("image/", ignoreCase = true) && !contentType.startsWith("application/octet-stream", ignoreCase = true)) {
                throw IllegalStateException("Server did not return an image.")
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
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetJsonWithRedirects(rawUrl: String): String {
        val conn = openConnectionFollowingRedirects(rawUrl, accept = "application/json", connectMs = 10_000, readMs = 15_000)
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw HttpStatusException(code)
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(
        startUrl: String,
        accept: String,
        connectMs: Int,
        readMs: Int,
        maxHops: Int = 4,
    ): HttpURLConnection {
        var currentUrl = startUrl
        repeat(maxHops) {
            val url = URL(currentUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectMs
                readTimeout = readMs
                instanceFollowRedirects = false
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", APP_USER_AGENT)
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw HttpStatusException(code)
                }
                currentUrl = URL(url, location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects from image server.")
    }

    private class HttpStatusException(val code: Int) : Exception("HTTP $code")

    companion object {
        const val APP_USER_AGENT =
            "PDDepthEffectAndroid/1.2.0 (https://github.com/philipo618/PD-DEPTH-EFFECT; philipodickson96@gmail.com)"

        private val EXCLUDED_TITLE_KEYWORDS = listOf(
            "logo", "icon", "flag of", "coat of arms", "locator map", "map of",
            "diagram", "chart", "stamp", "signature", "screenshot", "pdf",
            "vector", "emblem", "seal of", "plaque", "grave", "text",
        )

        fun buildSearchUrl(query: String, offset: Int = 0, limit: Int = 24): String {
            val clean = query.trim().ifBlank { OnlineWallpaperCategory.FEATURED.searchQuery }
            val searchWithFilter = "$clean filetype:bitmap"
            val encoded = URLEncoder.encode(searchWithFilter, "UTF-8")
            val safeLimit = limit.coerceIn(6, 36)
            val safeOffset = offset.coerceAtLeast(0)
            // Encode pipe characters (`%7C`) so strict Android HTTP stacks & proxies never return HTTP 400.
            return "https://commons.wikimedia.org/w/api.php" +
                "?action=query" +
                "&format=json" +
                "&generator=search" +
                "&gsrnamespace=6" +
                "&gsrsearch=$encoded" +
                "&gsrlimit=$safeLimit" +
                "&gsroffset=$safeOffset" +
                "&prop=imageinfo" +
                "&iiprop=url%7Csize%7Cmime%7Cextmetadata" +
                "&iiurlwidth=1080" +
                "&iiextmetadatafilter=Artist%7CLicenseShortName"
        }

        fun buildPinterestExploreUrl(query: String): String {
            val safeQ = query.trim().ifBlank { "3d depth lock screen wallpaper" }
            val encoded = URLEncoder.encode("$safeQ phone wallpaper", "UTF-8")
            return "https://www.pinterest.com/search/pins/?q=$encoded"
        }

        internal fun simplifyQuery(query: String): String? {
            val words = query
                .replace(Regex("[^a-zA-Z0-9\\s]"), " ")
                .trim()
                .split(Regex("\\s+"))
                .filter { it.length >= 3 }
            return when {
                words.size > 2 -> words.take(2).joinToString(" ")
                words.size == 2 -> words.first()
                else -> null
            }
        }

        internal fun inferExtension(url: String, mimeType: String): String {
            val lowerUrl = url.substringBefore('?').lowercase()
            return when {
                mimeType.contains("png", ignoreCase = true) || lowerUrl.endsWith(".png") -> "png"
                mimeType.contains("webp", ignoreCase = true) || lowerUrl.endsWith(".webp") -> "webp"
                else -> "jpg"
            }
        }

        /**
         * Parses Wikimedia Commons generator=search response into high-res photo items,
         * filtering out icons/maps/extreme panoramas and sorting portrait photos first.
         */
        internal fun parseWikimediaResponse(rawJson: String, limit: Int = 24): OnlineFeedResult {
            return try {
                val root = JSONObject(rawJson)
                val errorObj = root.optJSONObject("error")
                if (errorObj != null) {
                    val info = errorObj.optString("info").ifBlank { "Wikimedia API error." }
                    return OnlineFeedResult.Error(info)
                }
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
                    val ratio = w.toFloat() / h.toFloat()
                    if (ratio > 2.6f || ratio < 0.35f) continue

                    val downloadUrl = info.optString("url")
                    val thumbUrl = info.optString("thumburl").ifBlank { downloadUrl }
                    if (downloadUrl.isBlank()) continue

                    val rawTitle = page.optString("title")
                        .removePrefix("File:")
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .trim()
                        .ifBlank { "Wallpaper" }

                    val lowerTitle = rawTitle.lowercase()
                    if (EXCLUDED_TITLE_KEYWORDS.any { lowerTitle.contains(it) }) continue

                    val pageUrl = info.optString("descriptionurl")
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

                // Put portrait/vertical photos first so phone lock-screen browsing looks great immediately.
                val sorted = items.sortedByDescending { it.isPortrait }
                val nextOffset = root.optJSONObject("continue")?.optInt("gsroffset", -1)?.takeIf { it >= 0 }
                OnlineFeedResult.Success(
                    items = sorted.take(limit.coerceAtLeast(1)),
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
