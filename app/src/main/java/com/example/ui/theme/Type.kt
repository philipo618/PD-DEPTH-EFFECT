package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ClockFontFamily

// All 13 Google Fonts bundled locally in res/font/ (OFL / Apache 2.0 licensed)
val InterFont = FontFamily(Font(R.font.inter, FontWeight.Normal))
val ManropeFont = FontFamily(Font(R.font.manrope, FontWeight.Normal))
val NunitoFont = FontFamily(Font(R.font.nunito, FontWeight.Normal))
val OutfitFont = FontFamily(Font(R.font.outfit, FontWeight.Normal))
val PlusJakartaSansFont = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val DmSansFont = FontFamily(Font(R.font.dm_sans, FontWeight.Normal))
val MontserratFont = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
val PoppinsFont = FontFamily(Font(R.font.poppins, FontWeight.Normal))
val SpaceGroteskFont = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val PlayfairDisplayFont = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val LoraFont = FontFamily(Font(R.font.lora, FontWeight.Normal))
val BebasNeueFont = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
val JetBrainsMonoFont = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

fun ClockFontFamily.toComposeFontFamily(): FontFamily = when (this) {
    ClockFontFamily.INTER -> InterFont
    ClockFontFamily.MANROPE -> ManropeFont
    ClockFontFamily.NUNITO -> NunitoFont
    ClockFontFamily.OUTFIT -> OutfitFont
    ClockFontFamily.PLUS_JAKARTA -> PlusJakartaSansFont
    ClockFontFamily.DM_SANS -> DmSansFont
    ClockFontFamily.MONTSERRAT -> MontserratFont
    ClockFontFamily.POPPINS -> PoppinsFont
    ClockFontFamily.SPACE_GROTESK -> SpaceGroteskFont
    ClockFontFamily.PLAYFAIR -> PlayfairDisplayFont
    ClockFontFamily.LORA -> LoraFont
    ClockFontFamily.BEBAS_NEUE -> BebasNeueFont
    ClockFontFamily.JETBRAINS_MONO -> JetBrainsMonoFont
}

val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = OutfitFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFont,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.4.sp,
    ),
)
