package com.example.data.model

import kotlinx.serialization.Serializable

/**
 * 13 legally distributable Google Fonts bundled locally in res/font/.
 * No proprietary Apple SF Pro files are distributed.
 */
enum class FontCategory(val label: String) {
    ALL("All"),
    MODERN("Modern"),
    CLASSIC("Classic"),
    ELEGANT("Elegant"),
}

enum class ClockFontFamily(val label: String, val styleNote: String, val category: FontCategory) {
    INTER("Inter", "SF Pro-style clean sans", FontCategory.MODERN),
    MANROPE("Manrope", "Modern display sans", FontCategory.MODERN),
    NUNITO("Nunito", "Soft rounded sans", FontCategory.MODERN),
    OUTFIT("Outfit", "Geometric depth display", FontCategory.MODERN),
    PLUS_JAKARTA("Jakarta", "Crisp humanist sans", FontCategory.MODERN),
    DM_SANS("DM Sans", "Balanced minimal sans", FontCategory.MODERN),
    MONTSERRAT("Montserrat", "Wide editorial caps", FontCategory.CLASSIC),
    POPPINS("Poppins", "Friendly bold curves", FontCategory.MODERN),
    SPACE_GROTESK("Space", "Tech architectural", FontCategory.CLASSIC),
    PLAYFAIR("Playfair", "High-contrast serif", FontCategory.ELEGANT),
    LORA("Lora", "Warm classic serif", FontCategory.ELEGANT),
    BEBAS_NEUE("Condensed", "Tall poster numerals", FontCategory.CLASSIC),
    JETBRAINS_MONO("Mono", "Precision tabular", FontCategory.CLASSIC),
}

enum class ClockStylePreset(val label: String) {
    CLASSIC_DEPTH("Classic Depth"),
    STACKED_BOLD("Stacked Bold"),
    EDITORIAL_SERIF("Editorial"),
    MINIMAL_GLASS("Minimal Glass"),
    SPORT_TALL("Tall Impact"),
}

enum class ClockAlign(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right"),
}

enum class DateFormatOption(val label: String, val pattern: String) {
    SHORT_DAY("Mon, Dec 29", "EEE, MMM d"),
    FULL_DAY("Monday, December 29", "EEEE, MMMM d"),
    NUMERIC("29 / 12 / 2026", "dd / MM / yyyy"),
    DAY_FIRST("29 Dec", "d MMM"),
    DAY_WEEKDAY("Dec 29 · Mon", "MMM d · EEE"),
}

enum class ClockColorMode(val label: String, val previewHex: Long) {
    AUTO_CONTRAST("Auto", 0xFFEAF1FF),
    WHITE("White", 0xFFFFFFFF),
    BLUSH_ROSE("Blush Pink", 0xFFFFDCE8),
    ICE_BLUE("Ice Blue", 0xFFCCE7FF),
    SOFT_GOLD("Warm Gold", 0xFFFFE6B8),
    MINT_FROST("Mint Frost", 0xFFCCF5E8),
    ACCENT("Theme Accent", 0xFF2E7DFF),
    OBSIDIAN("Dark Ink", 0xFF0B162C),
}

enum class AppThemePalette(val label: String, val accentHex: Long) {
    BLUE("Blue", 0xFF2185FF),
    DARK_BLUE("Dark Blue", 0xFF1E3A8A),
    PURPLE("Purple", 0xFF8B5CF6),
    RED("Red", 0xFFEF3E4A),
    GREEN("Green", 0xFF16A34A),
    TEAL("Teal", 0xFF0D9488),
    BLACK("Black", 0xFF111827),
    PURE_BLACK("Pure Black", 0xFFFFFFFF),
    LIGHT("Light", 0xFFE6EDF8),
}

enum class AppearanceMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class SegmentationMode(val label: String, val description: String) {
    AUTO("Automatic", "ML Kit for people with saliency fallback for objects"),
    PORTRAIT_ML("Person", "On-device ML Kit Selfie Segmentation"),
    OBJECT_SALIENCY("Object", "Color & contrast extraction for flowers, pets, cars"),
}

enum class SceneEffectMode(val label: String, val description: String) {
    STATIC("Static Scene", "Crisp layered wallpaper with no motion"),
    SUBTLE_PARALLAX("Subtle Parallax", "Gentle foreground, clock & backdrop separation"),
    DYNAMIC_3D("Dynamic 3D Scene", "Perspective tilt and layered camera depth"),
}

enum class AspectRatioPreset(val label: String, val ratioWidth: Float, val ratioHeight: Float) {
    DEVICE("Device", 0f, 0f),
    TALL_9_195("9:19.5", 9f, 19.5f),
    MODERN_9_18("9:18", 9f, 18f),
    CLASSIC_9_16("9:16", 9f, 16f),
    PORTRAIT_3_4("3:4", 3f, 4f),
}

@Serializable
data class WallpaperItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val isBundled: Boolean,
    val drawableName: String? = null,
    val localFilePath: String? = null,
    val sourceUriString: String? = null,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val recommendedMode: String = SegmentationMode.AUTO.name,
    val defaultClockYOffset: Float = 0.0f,
    val defaultSubjectScale: Float = 1.0f,
    val defaultClockSizeSp: Float = 112f,
)

@Serializable
data class WeatherSnapshot(
    val cityName: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val conditionLabel: String,
    val updatedAtEpochMs: Long,
    val isError: Boolean = false,
    val errorMessage: String? = null,
) {
    fun isStale(nowMs: Long = System.currentTimeMillis()): Boolean {
        return (nowMs - updatedAtEpochMs) > 90L * 60L * 1000L // > 90 mins
    }
}

@Serializable
data class CitySuggestion(
    val name: String,
    val country: String,
    val admin1: String = "",
    val latitude: Double,
    val longitude: Double,
) {
    val displayLabel: String
        get() = listOf(name, admin1, country).filter { it.isNotBlank() }.joinToString(", ")
}

@Serializable
data class DepthConfig(
    val selectedWallpaperId: String = "builtin_woman",
    val depthEffectEnabled: Boolean = true,
    val segmentationMode: SegmentationMode = SegmentationMode.AUTO,
    val maskThreshold: Float = 0.48f,
    val edgeFeatherPx: Float = 3.0f,
    val edgeDecontamination: Boolean = true,
    // Independent Background transforms (normalized to frame W/H)
    val bgScale: Float = 1.0f,
    val bgOffsetX: Float = 0f,
    val bgOffsetY: Float = 0f,
    val bgRotationDeg: Float = 0f,
    // Independent Foreground transforms (normalized to frame W/H)
    val subjectScale: Float = 1.0f,
    val subjectOffsetX: Float = 0f,
    val subjectOffsetY: Float = 0f,
    val subjectRotationDeg: Float = 0f,
    // Target phone aspect ratio & editor guides
    val targetAspectRatio: AspectRatioPreset = AspectRatioPreset.DEVICE,
    val showSafeAreaGuides: Boolean = true,
    // Clock typography (normalized to 390 design width)
    val clockStyle: ClockStylePreset = ClockStylePreset.CLASSIC_DEPTH,
    val clockFont: ClockFontFamily = ClockFontFamily.INTER,
    val clockSizeSp: Float = 112f,
    val clockWeightValue: Int = 700,
    val clockOffsetX: Float = 0f,
    val clockOffsetY: Float = 0.0f,
    val clockOpacity: Float = 0.90f,
    val clockLetterSpacingSp: Float = -2.0f,
    val clockWidthScale: Float = 1.0f,
    val clockHeightScale: Float = 1.0f,
    val clockLineHeightFactor: Float = 0.86f,
    val clockAlign: ClockAlign = ClockAlign.CENTER,
    val clockColorMode: ClockColorMode = ClockColorMode.WHITE,
    val use24HourFormat: Boolean = true,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val dateFormat: DateFormatOption = DateFormatOption.SHORT_DAY,
    // Optional weather & caption
    val showWeatherWidget: Boolean = false,
    val weatherCityLabel: String = "",
    val weatherLat: Double = 0.0,
    val weatherLon: Double = 0.0,
    val showCaptionTag: Boolean = false,
    val captionText: String = "",
    // Photo & background adjustments
    val backgroundBlurRadius: Float = 0f,
    val backgroundDimAlpha: Float = 0.06f,
    val bgBrightness: Float = 0f, // -0.5..0.5
    val bgContrast: Float = 1.0f, // 0.6..1.6
    val bgSaturation: Float = 1.0f, // 0.0..1.8
    val bgTemperature: Float = 0f, // -1.0 cool .. +1.0 warm
    // Scene Effect (3D / Parallax)
    val sceneEffectMode: SceneEffectMode = SceneEffectMode.SUBTLE_PARALLAX,
    val sceneIntensity: Float = 0.6f, // 0f..1f
    val sceneTiltEnabled: Boolean = true,
    val respectReducedMotion: Boolean = true,
    // Custom Lock Screen activation & live overlay display
    val lockScreenEnabled: Boolean = false,
    val wakeOnScreenOn: Boolean = true,
    val showCarrierOnLock: Boolean = true,
    val showBatteryOnLock: Boolean = true,
    val showBatteryPercentageOnLock: Boolean = true,
    val showNotificationsOnLock: Boolean = true,
    val hideSensitiveNotifications: Boolean = false,
    val showSwipeUnlockHint: Boolean = true,
    val showLockScreenShortcuts: Boolean = true,
    val favoriteWallpaperIds: Set<String> = emptySet(),
    // Theme & Processing
    val themePalette: AppThemePalette = AppThemePalette.BLUE,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val maxProcessingSizePx: Int = 1080,
)

data class TargetDeviceMetrics(
    val widthPx: Int,
    val heightPx: Int,
    val aspectRatio: Float, // width / height
    val label: String,
    val statusBarTopFraction: Float = 0.048f,
    val bottomSafeFraction: Float = 0.052f,
)

@Serializable
data class DepthProject(
    val id: String,
    val name: String,
    val wallpaperId: String,
    val createdAtEpochMs: Long,
    val thumbnailPath: String? = null,
    val config: DepthConfig,
)

sealed interface DepthProcessingState {
    data object Idle : DepthProcessingState
    data class Processing(val stageLabel: String, val progress: Float = 0.25f) : DepthProcessingState
    data class Ready(
        val wallpaperId: String,
        val foregroundMaskPath: String?,
        val engineUsed: String,
        val coveragePercent: Int,
        val autoClockDark: Boolean,
        val hasManualEdits: Boolean,
        val processingTimeMs: Long = 0L,
        val fromCache: Boolean = false,
    ) : DepthProcessingState
    data class Fallback(val reason: String, val autoClockDark: Boolean) : DepthProcessingState
    data class Error(val message: String) : DepthProcessingState
}
