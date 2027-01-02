package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.net.URLEncoder

enum class PinterestLaunchResult {
    OPENED_IN_APP,
    OPENED_IN_BROWSER,
    FAILED,
}

/**
 * Policy-compliant native integration with the official Pinterest Android app (`com.pinterest`).
 *
 * Uses standard Android package intents and deep links (`pinterest://search/pins/?q=...`)
 * with automatic HTTPS app-link / browser fallback — zero scraping, zero API keys, and
 * full Android 11+ `<queries>` compatibility.
 */
object PinterestAppHelper {

    const val PINTEREST_PACKAGE = "com.pinterest"

    val WALLPAPER_SEARCH_TOPICS: List<Pair<String, String>> = listOf(
        "3D Depth" to "3d depth effect lock screen wallpaper",
        "Dark AMOLED" to "dark amoled portrait phone wallpaper",
        "Minimal" to "minimalist aesthetic phone wallpaper",
        "Nature" to "nature mountain portrait phone wallpaper",
        "Aesthetic" to "aesthetic sunset sky lock screen wallpaper",
        "Cars" to "supercar dark night phone wallpaper",
        "Neon" to "neon cyberpunk portrait phone wallpaper",
    )

    fun isPinterestInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    PINTEREST_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(PINTEREST_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun buildPinterestAppSearchIntent(query: String): Intent {
        val encoded = encodeSearchQuery(query)
        return Intent(Intent.ACTION_VIEW, Uri.parse("pinterest://search/pins/?q=$encoded"))
            .setPackage(PINTEREST_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildPinterestPackageHttpsIntent(query: String): Intent {
        val encoded = encodeSearchQuery(query)
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://www.pinterest.com/search/pins/?q=$encoded"))
            .setPackage(PINTEREST_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildPinterestWebIntent(query: String): Intent {
        val encoded = encodeSearchQuery(query)
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://www.pinterest.com/search/pins/?q=$encoded"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildPinterestFeedIntent(context: Context): Intent {
        val direct = context.packageManager.getLaunchIntentForPackage(PINTEREST_PACKAGE)
        if (direct != null) {
            return direct.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse("pinterest://feed"))
            .setPackage(PINTEREST_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildPlayStorePinterestIntent(): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PINTEREST_PACKAGE"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildPlayStoreWebIntent(): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PINTEREST_PACKAGE"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * Opens Pinterest wallpaper search directly in the official Pinterest app when available,
     * falling back to the HTTPS app link and finally the system browser.
     */
    fun openWallpaperSearch(context: Context, query: String): PinterestLaunchResult {
        val candidates = listOf(
            buildPinterestAppSearchIntent(query) to PinterestLaunchResult.OPENED_IN_APP,
            buildPinterestPackageHttpsIntent(query) to PinterestLaunchResult.OPENED_IN_APP,
            buildPinterestWebIntent(query) to PinterestLaunchResult.OPENED_IN_BROWSER,
        )
        for ((intent, resultKind) in candidates) {
            val started = runCatching { context.startActivity(intent) }.isSuccess
            if (started) return resultKind
        }
        return PinterestLaunchResult.FAILED
    }

    /**
     * Opens the Pinterest app home/saved pins feed directly, or falls back to the website.
     */
    fun openPinterestHome(context: Context): PinterestLaunchResult {
        if (runCatching { context.startActivity(buildPinterestFeedIntent(context)) }.isSuccess) {
            return PinterestLaunchResult.OPENED_IN_APP
        }
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.pinterest.com/"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (runCatching { context.startActivity(web) }.isSuccess) {
            PinterestLaunchResult.OPENED_IN_BROWSER
        } else {
            PinterestLaunchResult.FAILED
        }
    }

    /**
     * Opens the official Pinterest listing on Google Play Store (or browser fallback).
     */
    fun openPinterestInPlayStore(context: Context): Boolean {
        return runCatching { context.startActivity(buildPlayStorePinterestIntent()) }.isSuccess ||
            runCatching { context.startActivity(buildPlayStoreWebIntent()) }.isSuccess
    }

    /**
     * Extracts a clean friendly label when an image is shared into PD Depth Effect.
     */
    fun resolveSharedImageLabel(intent: Intent?): String {
        val sourcePkg = intent?.`package`.orEmpty()
        val referrer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            intent?.extras?.getString(Intent.EXTRA_TEXT).orEmpty()
        } else {
            ""
        }
        return when {
            sourcePkg.contains("pinterest", ignoreCase = true) ||
                referrer.contains("pinterest", ignoreCase = true) ||
                referrer.contains("pin.it", ignoreCase = true) -> "Pinterest Photo"
            else -> "Shared Wallpaper"
        }
    }

    fun isPinterestLink(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        return text.contains("pinterest.", ignoreCase = true) || text.contains("pin.it/", ignoreCase = true)
    }

    private fun encodeSearchQuery(query: String): String {
        val clean = query.trim().ifBlank { "3d depth lock screen wallpaper" }
        val normalized = if (clean.contains("wallpaper", ignoreCase = true)) clean else "$clean phone wallpaper"
        return URLEncoder.encode(normalized, "UTF-8")
    }
}
