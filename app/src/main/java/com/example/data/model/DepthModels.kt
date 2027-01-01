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

enum class ClockStylePreset(
    val label: String,
    val subtitle: String,
    val defaultFont: ClockFontFamily,
    val defaultWeight: Int,
    val defaultHeightScale: Float,
    val defaultWidthScale: Float,
    val defaultLetterSpacingSp: Float,
    val defaultSizeSp: Float,
    val defaultOpacity: Float = 0.90f,
    val isStacked: Boolean = false,
    val useSplitColors: Boolean = false,
    val useGradient: Boolean = false,
) {
    TALL_ELEGANT(
        label = "Tall Elegant",
        subtitle = "Ultra-tall elongated portrait numerals",
        defaultFont = ClockFontFamily.BEBAS_NEUE,
        defaultWeight = 400,
        defaultHeightScale = 1.78f,
        defaultWidthScale = 0.90f,
        defaultLetterSpacingSp = -1.6f,
        defaultSizeSp = 136f,
        defaultOpacity = 0.88f,
    ),
    ULTRA_THIN(
        label = "Ultra Thin",
        subtitle = "Airy hairline minimalist sans",
        defaultFont = ClockFontFamily.INTER,
        defaultWeight = 200,
        defaultHeightScale = 1.0f,
        defaultWidthScale = 1.0f,
        defaultLetterSpacingSp = 1.8f,
        defaultSizeSp = 104f,
        defaultOpacity = 0.92f,
    ),
    MODERN_BOLD(
        label = "Modern Bold",
        subtitle = "High-impact stacked studio clock",
        defaultFont = ClockFontFamily.OUTFIT,
        defaultWeight = 800,
        defaultHeightScale = 1.0f,
        defaultWidthScale = 1.0f,
        defaultLetterSpacingSp = -3.0f,
        defaultSizeSp = 114f,
        isStacked = true,
    ),
    CLASSIC_MINIMAL(
        label = "Classic Minimal",
        subtitle = "Balanced everyday depth sans",
        defaultFont = ClockFontFamily.INTER,
        defaultWeight = 600,
        defaultHeightScale = 1.0f,
        defaultWidthScale = 1.0f,
        defaultLetterSpacingSp = -2.0f,
        defaultSizeSp = 110f,
    ),
    ROUNDED_MODERN(
        label = "Rounded Modern",
        subtitle = "Soft sculpted friendly curves",
        defaultFont = ClockFontFamily.NUNITO,
        defaultWeight = 800,
        defaultHeightScale = 1.04f,
        defaultWidthScale = 1.0f,
        defaultLetterSpacingSp = -1.0f,
        defaultSizeSp = 108f,
    ),
    CONDENSED_DISPLAY(
        label = "Condensed Display",
        subtitle = "Compact editorial poster block",
        defaultFont = ClockFontFamily.BEBAS_NEUE,
        defaultWeight = 400,
        defaultHeightScale = 1.18f,
        defaultWidthScale = 0.92f,
        defaultLetterSpacingSp = 1.2f,
        defaultSizeSp = 124f,
    ),
    GEOMETRIC(
        label = "Geometric",
        subtitle = "Architectural precision display",
        defaultFont = ClockFontFamily.SPACE_GROTESK,
        defaultWeight = 700,
        defaultHeightScale = 1.02f,
        defaultWidthScale = 1.04f,
        defaultLetterSpacingSp = -1.5f,
        defaultSizeSp = 108f,
    ),
    DIGITAL_INSPIRED(
        label = "Digital Inspired",
        subtitle = "Monospace tabular instrument readout",
        defaultFont = ClockFontFamily.JETBRAINS_MONO,
        defaultWeight = 700,
        defaultHeightScale = 1.0f,
        defaultWidthScale = 0.94f,
        defaultLetterSpacingSp = -1.0f,
        defaultSizeSp = 88f,
    ),
    ELEGANT_SERIF(
        label = "Elegant Serif",
        subtitle = "High-contrast magazine serif",
        defaultFont = ClockFontFamily.PLAYFAIR,
        defaultWeight = 700,
        defaultHeightScale = 1.06f,
        defaultWidthScale = 1.0f,
        defaultLetterSpacingSp = -1.0f,
        defaultSizeSp = 104f,
    ),
    SPLIT_COLOR(
        label = "Split Color",
        subtitle = "Independent hour & minute accents",
        defaultFont = ClockFontFamily.POPPINS,
        defaultWeight = 800,
        defaultHeightScale = 1.04f,
        defaultWidthScale = 1.0f,
        defaultLetterSpacingSp = -2.2f,
        defaultSizeSp = 110f,
        useSplitColors = true,
    ),
    GRADIENT_ACCENT(
        label = "Gradient Accent",
        subtitle = "Luminous vertical color blend",
        defaultFont = ClockFontFamily.MANROPE,
        defaultWeight = 800,
        defaultHeightScale = 1.06f,
        defaultWidthScale = 1.0f,
        defaultLetterSpacingSp = -2.0f,
        defaultSizeSp = 112f,
        useGradient = true,
    ),
    PREMIUM_MINIMAL(
        label = "Premium Minimal",
        subtitle = "Refined slender stacked glass look",
        defaultFont = ClockFontFamily.DM_SANS,
        defaultWeight = 300,
        defaultHeightScale = 1.12f,
        defaultWidthScale = 0.98f,
        defaultLetterSpacingSp = 0.5f,
        defaultSizeSp = 112f,
        defaultOpacity = 0.84f,
        isStacked = true,
    ),
}

enum class ClockAlign(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right"),
}

enum class DateFormatOption(val label: String, val pattern: String) {
    SHORT_DAY("Tue Apr 1", "EEE MMM d"),
    FULL_DAY("Tuesday, April 1", "EEEE, MMMM d"),
    NUMERIC("01 / 04 / 2027", "dd / MM / yyyy"),
    DAY_FIRST("1 Apr", "d MMM"),
    DAY_WEEKDAY("Apr 1 · Tue", "MMM d · EEE"),
}

enum class ClockColorMode(val label: String, val previewHex: Long) {
    AUTO_CONTRAST("Auto", 0xFFEAF1FF),
    WHITE("White", 0xFFFFFFFF),
    BLUSH_ROSE("Blush Pink", 0xFFFFDCE8),
    ICE_BLUE("Ice Blue", 0xFFCCE7FF),
    ELECTRIC_BLUE("Electric Blue", 0xFF3B82F6),
    CORAL_RED("Coral Red", 0xFFFF5A5F),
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
data class CaptionField(
    val id: String,
    val label: String,
    val value: String,
    val visible: Boolean = true,
    val labelColorHex: Long = 0xFF93C5FD,
    val textColorHex: Long = 0xFFFFFFFF,
)

@Serializable
data class CaptionTagConfig(
    val enabled: Boolean = false,
    val fields: List<CaptionField> = defaultFields(),
    val offsetX: Float = 0.06f,
    val offsetY: Float = 0.72f,
    val textSizeSp: Float = 13f,
    val labelSizeSp: Float = 9.5f,
    val fontFamily: ClockFontFamily = ClockFontFamily.INTER,
    val alignment: ClockAlign = ClockAlign.START,
    val letterSpacingSp: Float = 0.3f,
    val opacity: Float = 0.94f,
    val backgroundVisible: Boolean = true,
    val backgroundColorHex: Long = 0xFF0A1426,
    val cornerRadiusDp: Float = 16f,
    val fieldSpacingDp: Float = 10f,
) {
    fun hasVisibleContent(): Boolean =
        enabled && fields.any { it.visible && (it.label.isNotBlank() || it.value.isNotBlank()) }

    companion object {
        fun defaultFields(): List<CaptionField> = listOf(
            CaptionField(
                id = "field_primary",
                label = "TITLE",
                value = "",
                visible = true,
                labelColorHex = 0xFF93C5FD,
                textColorHex = 0xFFFFFFFF,
            ),
            CaptionField(
                id = "field_secondary",
                label = "NOTE",
                value = "",
                visible = true,
                labelColorHex = 0xFFCBD5E1,
                textColorHex = 0xFFE2E8F0,
            ),
        )
    }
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
    val defaultClockSizeSp: Float = 124f,
    val isOnlineDownloaded: Boolean = false,
    val attributionText: String = "",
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
    // Clock typography — TALL_ELEGANT is the default style for new installs
    val clockStyle: ClockStylePreset = ClockStylePreset.TALL_ELEGANT,
    val clockFont: ClockFontFamily = ClockFontFamily.BEBAS_NEUE,
    val clockSizeSp: Float = 136f,
    val clockWeightValue: Int = 400,
    val clockMinuteWeightValue: Int = 400,
    val clockOffsetX: Float = 0f,
    val clockOffsetY: Float = 0.0f,
    val clockOpacity: Float = 0.88f,
    val clockLetterSpacingSp: Float = -1.6f,
    val clockWidthScale: Float = 0.90f,
    val clockHeightScale: Float = 1.78f,
    val clockLineHeightFactor: Float = 0.86f,
    val clockAlign: ClockAlign = ClockAlign.CENTER,
    val clockColorMode: ClockColorMode = ClockColorMode.WHITE,
    val clockMinuteColorMode: ClockColorMode = ClockColorMode.ELECTRIC_BLUE,
    val clockUseSplitColors: Boolean = false,
    val clockGradientStartHex: Long = 0xFFFFFFFF,
    val clockGradientEndHex: Long = 0xFF60A5FA,
    val use24HourFormat: Boolean = true,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val dateFormat: DateFormatOption = DateFormatOption.SHORT_DAY,
    val dateColorMode: ClockColorMode = ClockColorMode.WHITE,
    val dateSizeSp: Float = 18.5f,
    // Optional weather & advanced customizable caption tag
    val showWeatherWidget: Boolean = false,
    val weatherCityLabel: String = "",
    val weatherLat: Double = 0.0,
    val weatherLon: Double = 0.0,
    val showCaptionTag: Boolean = false,
    val captionText: String = "",
    val captionConfig: CaptionTagConfig = CaptionTagConfig(),
    // Photo & background adjustments (0 dim preserves exact original photo brightness/contrast)
    val backgroundBlurRadius: Float = 0f,
    val backgroundDimAlpha: Float = 0.0f,
    val bgBrightness: Float = 0f, // -0.5..0.5
    val bgContrast: Float = 1.0f, // 0.6..1.6
    val bgSaturation: Float = 1.0f, // 0.0..1.8
    val bgTemperature: Float = 0f, // -1.0 cool .. +1.0 warm
    // Scene Effect (3D / Parallax — OFF by default to keep original 1.0x wallpaper sharpness)
    val sceneEffectMode: SceneEffectMode = SceneEffectMode.STATIC,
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
    // Theme & Processing (2160px keeps portrait wallpapers razor sharp on modern screens)
    val themePalette: AppThemePalette = AppThemePalette.BLUE,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val maxProcessingSizePx: Int = 2160,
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
