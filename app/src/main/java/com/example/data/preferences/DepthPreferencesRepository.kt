package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemePalette
import com.example.data.model.AppearanceMode
import com.example.data.model.AspectRatioPreset
import com.example.data.model.CaptionField
import com.example.data.model.CaptionTagConfig
import com.example.data.model.ClockAlign
import com.example.data.model.ClockColorMode
import com.example.data.model.ClockFontFamily
import com.example.data.model.ClockStylePreset
import com.example.data.model.DateFormatOption
import com.example.data.model.DepthConfig
import com.example.data.model.DepthProject
import com.example.data.model.SceneEffectMode
import com.example.data.model.SegmentationMode
import com.example.data.model.WeatherSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Keeps the existing DataStore file name ("pd_lock_screen_prefs") so all legacy
 * user wallpapers and visual preferences migrate automatically without data loss.
 */
private val Context.depthDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pd_lock_screen_prefs"
)

class DepthPreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        // Legacy-compatible keys preserved for migration
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val DEPTH_ENABLED = booleanPreferencesKey("depth_enabled")
        val SEG_MODE = stringPreferencesKey("seg_mode")
        val MASK_THRESHOLD = floatPreferencesKey("mask_threshold")
        val EDGE_FEATHER = floatPreferencesKey("edge_feather")
        val EDGE_DECONTAMINATION = booleanPreferencesKey("edge_decontamination")
        val BG_SCALE = floatPreferencesKey("bg_scale")
        val BG_OFFSET_X = floatPreferencesKey("bg_offset_x")
        val BG_OFFSET_Y = floatPreferencesKey("bg_offset_y")
        val BG_ROTATION_DEG = floatPreferencesKey("bg_rotation_deg")
        val SUBJECT_SCALE = floatPreferencesKey("subject_scale")
        val SUBJECT_OFFSET_X = floatPreferencesKey("subject_offset_x")
        val SUBJECT_OFFSET_Y = floatPreferencesKey("subject_offset_y")
        val SUBJECT_ROTATION_DEG = floatPreferencesKey("subject_rotation_deg")
        val TARGET_ASPECT = stringPreferencesKey("target_aspect_ratio")
        val SHOW_SAFE_GUIDES = booleanPreferencesKey("show_safe_guides")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_FONT = stringPreferencesKey("clock_font")
        val CLOCK_SIZE = floatPreferencesKey("clock_size")
        val CLOCK_WEIGHT = intPreferencesKey("clock_weight")
        val CLOCK_OFFSET_X = floatPreferencesKey("clock_offset_x")
        val CLOCK_OFFSET_Y = floatPreferencesKey("clock_offset_y")
        val CLOCK_OPACITY = floatPreferencesKey("clock_opacity")
        val CLOCK_LETTER_SPACING = floatPreferencesKey("clock_letter_spacing")
        val CLOCK_WIDTH_SCALE = floatPreferencesKey("clock_width_scale")
        val CLOCK_HEIGHT_SCALE = floatPreferencesKey("clock_height_scale")
        val CLOCK_LINE_HEIGHT = floatPreferencesKey("clock_line_height")
        val CLOCK_ALIGN = stringPreferencesKey("clock_align")
        val CLOCK_COLOR_MODE = stringPreferencesKey("clock_color_mode")
        val USE_24H = booleanPreferencesKey("use_24h")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val SHOW_CAPTION = booleanPreferencesKey("show_caption")
        val CAPTION_TEXT = stringPreferencesKey("caption_text")
        val BG_BLUR = floatPreferencesKey("bg_blur")
        val BG_DIM = floatPreferencesKey("bg_dim")
        val MAX_PROCESSING_SIZE = intPreferencesKey("max_processing_size")
        val CUSTOM_WALLPAPERS_JSON = stringPreferencesKey("custom_wallpapers_json")
        // Legacy accent key read as fallback during migration
        val LEGACY_ACCENT = stringPreferencesKey("accent_preset")

        // New PD Depth Effect keys
        val SHOW_WEATHER = booleanPreferencesKey("show_weather")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val WEATHER_CACHE_JSON = stringPreferencesKey("weather_cache_json")
        val BG_BRIGHTNESS = floatPreferencesKey("bg_brightness")
        val BG_CONTRAST = floatPreferencesKey("bg_contrast")
        val BG_SATURATION = floatPreferencesKey("bg_saturation")
        val BG_TEMPERATURE = floatPreferencesKey("bg_temperature")
        val SCENE_MODE = stringPreferencesKey("scene_mode")
        val SCENE_INTENSITY = floatPreferencesKey("scene_intensity")
        val SCENE_TILT = booleanPreferencesKey("scene_tilt")
        val RESPECT_REDUCED_MOTION = booleanPreferencesKey("respect_reduced_motion")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val PROJECTS_JSON = stringPreferencesKey("depth_projects_json")
        val LOCK_SCREEN_ENABLED = booleanPreferencesKey("custom_lock_screen_enabled")
        val WAKE_ON_SCREEN_ON = booleanPreferencesKey("wake_on_screen_on")
        val SHOW_CARRIER_ON_LOCK = booleanPreferencesKey("show_carrier_on_lock")
        val SHOW_BATTERY_ON_LOCK = booleanPreferencesKey("show_battery_on_lock")
        val SHOW_BATTERY_PCT_ON_LOCK = booleanPreferencesKey("show_battery_pct_on_lock")
        val SHOW_NOTIFICATIONS_ON_LOCK = booleanPreferencesKey("show_notifications_on_lock")
        val HIDE_SENSITIVE_NOTIFS = booleanPreferencesKey("hide_sensitive_notifications")
        val SHOW_SWIPE_UNLOCK_HINT = booleanPreferencesKey("show_swipe_unlock_hint")
        val SHOW_LOCK_SHORTCUTS = booleanPreferencesKey("show_lock_screen_shortcuts")
        val FAVORITE_WALLPAPERS = stringSetPreferencesKey("favorite_wallpaper_ids")
        val CLOCK_MINUTE_WEIGHT = intPreferencesKey("clock_minute_weight")
        val CLOCK_MINUTE_COLOR_MODE = stringPreferencesKey("clock_minute_color_mode")
        val CLOCK_USE_SPLIT_COLORS = booleanPreferencesKey("clock_use_split_colors")
        val CLOCK_GRADIENT_START = stringPreferencesKey("clock_gradient_start")
        val CLOCK_GRADIENT_END = stringPreferencesKey("clock_gradient_end")
        val DATE_COLOR_MODE = stringPreferencesKey("date_color_mode")
        val DATE_SIZE_SP = floatPreferencesKey("date_size_sp")
        val CAPTION_CONFIG_JSON = stringPreferencesKey("caption_config_json")

        // Obsolete lock-screen keys cleaned up gently during writes
        val OBSOLETE_KEYS = listOf(
            "unlock_method",
            "pin_length",
            "gesture_sensitivity",
            "companion_enabled",
            "show_status_bar",
            "show_status_carrier",
            "show_status_network",
            "show_status_bat_pct",
            "show_status_bat_icon",
            "show_status_time",
            "status_bar_style",
            "show_shortcuts",
            "unlock_light_style",
            "haptics",
            "surface_alpha",
            "anim_intensity",
        )
    }

    val configFlow: Flow<DepthConfig> = context.depthDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs -> mapToConfig(prefs) }

    val customWallpapersJsonFlow: Flow<String> = context.depthDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { it[Keys.CUSTOM_WALLPAPERS_JSON] ?: "[]" }

    val projectsFlow: Flow<List<DepthProject>> = context.depthDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val raw = prefs[Keys.PROJECTS_JSON] ?: "[]"
            runCatching { json.decodeFromString<List<DepthProject>>(raw) }.getOrDefault(emptyList())
        }

    val weatherCacheFlow: Flow<WeatherSnapshot?> = context.depthDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val raw = prefs[Keys.WEATHER_CACHE_JSON] ?: return@map null
            runCatching { json.decodeFromString<WeatherSnapshot>(raw) }.getOrNull()
        }

    suspend fun saveCustomWallpapersJson(rawJson: String) {
        context.depthDataStore.edit { it[Keys.CUSTOM_WALLPAPERS_JSON] = rawJson }
    }

    suspend fun saveProjects(projects: List<DepthProject>) {
        context.depthDataStore.edit { it[Keys.PROJECTS_JSON] = json.encodeToString(projects) }
    }

    suspend fun saveWeatherSnapshot(snapshot: WeatherSnapshot?) {
        context.depthDataStore.edit { prefs ->
            if (snapshot == null) prefs.remove(Keys.WEATHER_CACHE_JSON)
            else prefs[Keys.WEATHER_CACHE_JSON] = json.encodeToString(snapshot)
        }
    }

    suspend fun updateConfig(transform: (DepthConfig) -> DepthConfig) {
        context.depthDataStore.edit { prefs ->
            val updated = transform(mapToConfig(prefs))
            prefs[Keys.WALLPAPER_ID] = updated.selectedWallpaperId
            prefs[Keys.DEPTH_ENABLED] = updated.depthEffectEnabled
            prefs[Keys.SEG_MODE] = updated.segmentationMode.name
            prefs[Keys.MASK_THRESHOLD] = updated.maskThreshold.coerceIn(0.15f, 0.85f)
            prefs[Keys.EDGE_FEATHER] = updated.edgeFeatherPx.coerceIn(0f, 10f)
            prefs[Keys.EDGE_DECONTAMINATION] = updated.edgeDecontamination
            prefs[Keys.BG_SCALE] = updated.bgScale.coerceIn(0.8f, 3.0f)
            prefs[Keys.BG_OFFSET_X] = updated.bgOffsetX.coerceIn(-0.6f, 0.6f)
            prefs[Keys.BG_OFFSET_Y] = updated.bgOffsetY.coerceIn(-0.6f, 0.6f)
            prefs[Keys.BG_ROTATION_DEG] = updated.bgRotationDeg.coerceIn(-180f, 180f)
            prefs[Keys.SUBJECT_SCALE] = updated.subjectScale.coerceIn(0.5f, 2.5f)
            prefs[Keys.SUBJECT_OFFSET_X] = updated.subjectOffsetX.coerceIn(-0.6f, 0.6f)
            prefs[Keys.SUBJECT_OFFSET_Y] = updated.subjectOffsetY.coerceIn(-0.6f, 0.6f)
            prefs[Keys.SUBJECT_ROTATION_DEG] = updated.subjectRotationDeg.coerceIn(-180f, 180f)
            prefs[Keys.TARGET_ASPECT] = updated.targetAspectRatio.name
            prefs[Keys.SHOW_SAFE_GUIDES] = updated.showSafeAreaGuides
            prefs[Keys.CLOCK_STYLE] = updated.clockStyle.name
            prefs[Keys.CLOCK_FONT] = updated.clockFont.name
            prefs[Keys.CLOCK_SIZE] = updated.clockSizeSp.coerceIn(56f, 180f)
            prefs[Keys.CLOCK_WEIGHT] = updated.clockWeightValue.coerceIn(200, 900)
            prefs[Keys.CLOCK_MINUTE_WEIGHT] = updated.clockMinuteWeightValue.coerceIn(200, 900)
            prefs[Keys.CLOCK_OFFSET_X] = updated.clockOffsetX.coerceIn(-0.40f, 0.40f)
            prefs[Keys.CLOCK_OFFSET_Y] = updated.clockOffsetY.coerceIn(-0.12f, 0.65f)
            prefs[Keys.CLOCK_OPACITY] = updated.clockOpacity.coerceIn(0.25f, 1.0f)
            prefs[Keys.CLOCK_LETTER_SPACING] = updated.clockLetterSpacingSp.coerceIn(-8f, 16f)
            prefs[Keys.CLOCK_WIDTH_SCALE] = updated.clockWidthScale.coerceIn(0.68f, 1.35f)
            prefs[Keys.CLOCK_HEIGHT_SCALE] = updated.clockHeightScale.coerceIn(0.70f, 2.10f)
            prefs[Keys.CLOCK_LINE_HEIGHT] = updated.clockLineHeightFactor.coerceIn(0.68f, 1.25f)
            prefs[Keys.CLOCK_ALIGN] = updated.clockAlign.name
            prefs[Keys.CLOCK_COLOR_MODE] = updated.clockColorMode.name
            prefs[Keys.CLOCK_MINUTE_COLOR_MODE] = updated.clockMinuteColorMode.name
            prefs[Keys.CLOCK_USE_SPLIT_COLORS] = updated.clockUseSplitColors
            prefs[Keys.CLOCK_GRADIENT_START] = updated.clockGradientStartHex.toString(16)
            prefs[Keys.CLOCK_GRADIENT_END] = updated.clockGradientEndHex.toString(16)
            prefs[Keys.USE_24H] = updated.use24HourFormat
            prefs[Keys.SHOW_SECONDS] = updated.showSeconds
            prefs[Keys.SHOW_DATE] = updated.showDate
            prefs[Keys.DATE_FORMAT] = updated.dateFormat.name
            prefs[Keys.DATE_COLOR_MODE] = updated.dateColorMode.name
            prefs[Keys.DATE_SIZE_SP] = updated.dateSizeSp.coerceIn(12f, 28f)
            prefs[Keys.SHOW_WEATHER] = updated.showWeatherWidget
            prefs[Keys.WEATHER_CITY] = updated.weatherCityLabel.take(64)
            prefs[Keys.WEATHER_LAT] = updated.weatherLat
            prefs[Keys.WEATHER_LON] = updated.weatherLon
            prefs[Keys.SHOW_CAPTION] = updated.captionConfig.enabled
            prefs[Keys.CAPTION_TEXT] = updated.captionConfig.fields.firstOrNull { it.visible && it.value.isNotBlank() }?.value?.take(40)
                ?: updated.captionText.take(40)
            prefs[Keys.CAPTION_CONFIG_JSON] = json.encodeToString(updated.captionConfig)
            prefs[Keys.BG_BLUR] = updated.backgroundBlurRadius.coerceIn(0f, 24f)
            prefs[Keys.BG_DIM] = updated.backgroundDimAlpha.coerceIn(0f, 0.65f)
            prefs[Keys.BG_BRIGHTNESS] = updated.bgBrightness.coerceIn(-0.5f, 0.5f)
            prefs[Keys.BG_CONTRAST] = updated.bgContrast.coerceIn(0.6f, 1.6f)
            prefs[Keys.BG_SATURATION] = updated.bgSaturation.coerceIn(0.0f, 1.8f)
            prefs[Keys.BG_TEMPERATURE] = updated.bgTemperature.coerceIn(-1.0f, 1.0f)
            prefs[Keys.SCENE_MODE] = updated.sceneEffectMode.name
            prefs[Keys.SCENE_INTENSITY] = updated.sceneIntensity.coerceIn(0f, 1f)
            prefs[Keys.SCENE_TILT] = updated.sceneTiltEnabled
            prefs[Keys.RESPECT_REDUCED_MOTION] = updated.respectReducedMotion
            prefs[Keys.THEME_PALETTE] = updated.themePalette.name
            prefs[Keys.APPEARANCE_MODE] = updated.appearanceMode.name
            prefs[Keys.MAX_PROCESSING_SIZE] = updated.maxProcessingSizePx.coerceIn(1080, 2560)
            prefs[Keys.LOCK_SCREEN_ENABLED] = updated.lockScreenEnabled
            prefs[Keys.WAKE_ON_SCREEN_ON] = updated.wakeOnScreenOn
            prefs[Keys.SHOW_CARRIER_ON_LOCK] = updated.showCarrierOnLock
            prefs[Keys.SHOW_BATTERY_ON_LOCK] = updated.showBatteryOnLock
            prefs[Keys.SHOW_BATTERY_PCT_ON_LOCK] = updated.showBatteryPercentageOnLock
            prefs[Keys.SHOW_NOTIFICATIONS_ON_LOCK] = updated.showNotificationsOnLock
            prefs[Keys.HIDE_SENSITIVE_NOTIFS] = updated.hideSensitiveNotifications
            prefs[Keys.SHOW_SWIPE_UNLOCK_HINT] = updated.showSwipeUnlockHint
            prefs[Keys.SHOW_LOCK_SHORTCUTS] = updated.showLockScreenShortcuts
            prefs[Keys.FAVORITE_WALLPAPERS] = updated.favoriteWallpaperIds
            prefs.remove(stringPreferencesKey("export_quality"))

            // Gently remove deprecated lock-screen preference entries on update
            for (k in Keys.OBSOLETE_KEYS) {
                prefs.remove(stringPreferencesKey(k))
                prefs.remove(booleanPreferencesKey(k))
                prefs.remove(intPreferencesKey(k))
                prefs.remove(floatPreferencesKey(k))
            }
        }
    }

    suspend fun resetVisualSettingsKeepLibrary() {
        context.depthDataStore.edit { prefs ->
            val currentWallpaper = prefs[Keys.WALLPAPER_ID]
            val currentCustom = prefs[Keys.CUSTOM_WALLPAPERS_JSON]
            val currentProjects = prefs[Keys.PROJECTS_JSON]
            prefs.clear()
            if (currentWallpaper != null) prefs[Keys.WALLPAPER_ID] = currentWallpaper
            if (currentCustom != null) prefs[Keys.CUSTOM_WALLPAPERS_JSON] = currentCustom
            if (currentProjects != null) prefs[Keys.PROJECTS_JSON] = currentProjects
        }
    }

    private fun mapToConfig(prefs: Preferences): DepthConfig {
        val migratedPalette = prefs[Keys.THEME_PALETTE]?.let {
            safeEnum(it, AppThemePalette.BLUE)
        } ?: when (prefs[Keys.LEGACY_ACCENT]) {
            "ROYAL_INDIGO" -> AppThemePalette.PURPLE
            "SKY_CYAN" -> AppThemePalette.TEAL
            "PURE_WHITE" -> AppThemePalette.PURE_BLACK
            else -> AppThemePalette.BLUE
        }

        val migratedStyle = migrateClockStyleName(prefs[Keys.CLOCK_STYLE])
        val legacyShowCaption = prefs[Keys.SHOW_CAPTION] ?: false
        val legacyCaptionText = prefs[Keys.CAPTION_TEXT] ?: ""
        val captionConfig = prefs[Keys.CAPTION_CONFIG_JSON]?.let { raw ->
            runCatching { json.decodeFromString<CaptionTagConfig>(raw) }.getOrNull()
        } ?: if (legacyShowCaption && legacyCaptionText.isNotBlank()) {
            CaptionTagConfig(
                enabled = true,
                fields = listOf(
                    CaptionField(id = "field_primary", label = "TAG", value = legacyCaptionText),
                    CaptionField(id = "field_secondary", label = "NOTE", value = "", visible = false),
                ),
            )
        } else {
            CaptionTagConfig()
        }

        val gradStart = prefs[Keys.CLOCK_GRADIENT_START]?.toLongOrNull(16) ?: 0xFFFFFFFFL
        val gradEnd = prefs[Keys.CLOCK_GRADIENT_END]?.toLongOrNull(16) ?: 0xFF60A5FAL

        return DepthConfig(
            selectedWallpaperId = prefs[Keys.WALLPAPER_ID] ?: "builtin_woman",
            depthEffectEnabled = prefs[Keys.DEPTH_ENABLED] ?: true,
            segmentationMode = safeEnum(prefs[Keys.SEG_MODE], SegmentationMode.AUTO),
            maskThreshold = prefs[Keys.MASK_THRESHOLD] ?: 0.48f,
            edgeFeatherPx = prefs[Keys.EDGE_FEATHER] ?: 3.0f,
            edgeDecontamination = prefs[Keys.EDGE_DECONTAMINATION] ?: true,
            bgScale = prefs[Keys.BG_SCALE] ?: 1.0f,
            bgOffsetX = prefs[Keys.BG_OFFSET_X] ?: 0f,
            bgOffsetY = prefs[Keys.BG_OFFSET_Y] ?: 0f,
            bgRotationDeg = prefs[Keys.BG_ROTATION_DEG] ?: 0f,
            subjectScale = prefs[Keys.SUBJECT_SCALE] ?: 1.0f,
            subjectOffsetX = prefs[Keys.SUBJECT_OFFSET_X] ?: 0f,
            subjectOffsetY = prefs[Keys.SUBJECT_OFFSET_Y] ?: 0f,
            subjectRotationDeg = prefs[Keys.SUBJECT_ROTATION_DEG] ?: 0f,
            targetAspectRatio = safeEnum(prefs[Keys.TARGET_ASPECT], AspectRatioPreset.DEVICE),
            showSafeAreaGuides = prefs[Keys.SHOW_SAFE_GUIDES] ?: true,
            clockStyle = migratedStyle,
            clockFont = safeEnum(prefs[Keys.CLOCK_FONT], ClockFontFamily.BEBAS_NEUE),
            clockSizeSp = prefs[Keys.CLOCK_SIZE] ?: 136f,
            clockWeightValue = prefs[Keys.CLOCK_WEIGHT] ?: 400,
            clockMinuteWeightValue = prefs[Keys.CLOCK_MINUTE_WEIGHT] ?: (prefs[Keys.CLOCK_WEIGHT] ?: 400),
            clockOffsetX = prefs[Keys.CLOCK_OFFSET_X] ?: 0f,
            clockOffsetY = prefs[Keys.CLOCK_OFFSET_Y] ?: 0.0f,
            clockOpacity = prefs[Keys.CLOCK_OPACITY] ?: 0.88f,
            clockLetterSpacingSp = prefs[Keys.CLOCK_LETTER_SPACING] ?: -1.6f,
            clockWidthScale = prefs[Keys.CLOCK_WIDTH_SCALE] ?: 0.90f,
            clockHeightScale = prefs[Keys.CLOCK_HEIGHT_SCALE] ?: 1.78f,
            clockLineHeightFactor = prefs[Keys.CLOCK_LINE_HEIGHT] ?: 0.86f,
            clockAlign = safeEnum(prefs[Keys.CLOCK_ALIGN], ClockAlign.CENTER),
            clockColorMode = safeEnum(prefs[Keys.CLOCK_COLOR_MODE], ClockColorMode.WHITE),
            clockMinuteColorMode = safeEnum(prefs[Keys.CLOCK_MINUTE_COLOR_MODE], ClockColorMode.ELECTRIC_BLUE),
            clockUseSplitColors = prefs[Keys.CLOCK_USE_SPLIT_COLORS] ?: false,
            clockGradientStartHex = gradStart,
            clockGradientEndHex = gradEnd,
            use24HourFormat = prefs[Keys.USE_24H] ?: true,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: false,
            showDate = prefs[Keys.SHOW_DATE] ?: true,
            dateFormat = safeEnum(prefs[Keys.DATE_FORMAT], DateFormatOption.SHORT_DAY),
            dateColorMode = safeEnum(prefs[Keys.DATE_COLOR_MODE], ClockColorMode.WHITE),
            dateSizeSp = prefs[Keys.DATE_SIZE_SP] ?: 18.5f,
            showWeatherWidget = prefs[Keys.SHOW_WEATHER] ?: false,
            weatherCityLabel = prefs[Keys.WEATHER_CITY] ?: "",
            weatherLat = prefs[Keys.WEATHER_LAT] ?: 0.0,
            weatherLon = prefs[Keys.WEATHER_LON] ?: 0.0,
            showCaptionTag = captionConfig.enabled,
            captionText = legacyCaptionText,
            captionConfig = captionConfig,
            backgroundBlurRadius = prefs[Keys.BG_BLUR] ?: 0f,
            backgroundDimAlpha = prefs[Keys.BG_DIM] ?: 0.0f,
            bgBrightness = prefs[Keys.BG_BRIGHTNESS] ?: 0f,
            bgContrast = prefs[Keys.BG_CONTRAST] ?: 1.0f,
            bgSaturation = prefs[Keys.BG_SATURATION] ?: 1.0f,
            bgTemperature = prefs[Keys.BG_TEMPERATURE] ?: 0f,
            sceneEffectMode = safeEnum(prefs[Keys.SCENE_MODE], SceneEffectMode.SUBTLE_PARALLAX),
            sceneIntensity = prefs[Keys.SCENE_INTENSITY] ?: 0.6f,
            sceneTiltEnabled = prefs[Keys.SCENE_TILT] ?: true,
            respectReducedMotion = prefs[Keys.RESPECT_REDUCED_MOTION] ?: true,
            lockScreenEnabled = prefs[Keys.LOCK_SCREEN_ENABLED] ?: false,
            wakeOnScreenOn = prefs[Keys.WAKE_ON_SCREEN_ON] ?: true,
            showCarrierOnLock = prefs[Keys.SHOW_CARRIER_ON_LOCK] ?: true,
            showBatteryOnLock = prefs[Keys.SHOW_BATTERY_ON_LOCK] ?: true,
            showBatteryPercentageOnLock = prefs[Keys.SHOW_BATTERY_PCT_ON_LOCK] ?: true,
            showNotificationsOnLock = prefs[Keys.SHOW_NOTIFICATIONS_ON_LOCK] ?: true,
            hideSensitiveNotifications = prefs[Keys.HIDE_SENSITIVE_NOTIFS] ?: false,
            showSwipeUnlockHint = prefs[Keys.SHOW_SWIPE_UNLOCK_HINT] ?: true,
            showLockScreenShortcuts = prefs[Keys.SHOW_LOCK_SHORTCUTS] ?: true,
            favoriteWallpaperIds = prefs[Keys.FAVORITE_WALLPAPERS] ?: emptySet(),
            themePalette = migratedPalette,
            appearanceMode = safeEnum(prefs[Keys.APPEARANCE_MODE], AppearanceMode.DARK),
            maxProcessingSizePx = prefs[Keys.MAX_PROCESSING_SIZE] ?: 2160,
        )
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String?, default: T): T {
        if (name == null) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    companion object {
        /**
         * Seamlessly migrates legacy saved clock preset names to the new 12-style catalog
         * while defaulting brand-new installs to [ClockStylePreset.TALL_ELEGANT].
         */
        fun migrateClockStyleName(raw: String?): ClockStylePreset {
            if (raw.isNullOrBlank()) return ClockStylePreset.TALL_ELEGANT
            return when (raw) {
                "CLASSIC_DEPTH" -> ClockStylePreset.CLASSIC_MINIMAL
                "STACKED_BOLD" -> ClockStylePreset.MODERN_BOLD
                "EDITORIAL_SERIF" -> ClockStylePreset.ELEGANT_SERIF
                "MINIMAL_GLASS", "MINIMAL_THIN" -> ClockStylePreset.ULTRA_THIN
                "SPORT_TALL" -> ClockStylePreset.TALL_ELEGANT
                else -> runCatching { ClockStylePreset.valueOf(raw) }
                    .getOrDefault(ClockStylePreset.TALL_ELEGANT)
            }
        }
    }
}
