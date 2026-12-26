package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import java.util.concurrent.ConcurrentHashMap

// True Manrope Font Family with all local TTF weights for crisp, high-fidelity rendering
val ManropeFontFamily = FontFamily(
    Font(resId = R.font.manrope_extralight, weight = FontWeight.Thin),
    Font(resId = R.font.manrope_extralight, weight = FontWeight.ExtraLight),
    Font(resId = R.font.manrope_light, weight = FontWeight.Light),
    Font(resId = R.font.manrope_regular, weight = FontWeight.Normal),
    Font(resId = R.font.manrope_medium, weight = FontWeight.Medium),
    Font(resId = R.font.manrope_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.manrope_bold, weight = FontWeight.Bold),
    Font(resId = R.font.manrope_extrabold, weight = FontWeight.ExtraBold),
    Font(resId = R.font.manrope_extrabold, weight = FontWeight.Black)
)

// True DM Sans Font Family with all local TTF weights and italic styles
val DMSansFontFamily = FontFamily(
    Font(resId = R.font.dmsans_thin, weight = FontWeight.Thin),
    Font(resId = R.font.dmsans_extralight, weight = FontWeight.ExtraLight),
    Font(resId = R.font.dmsans_light, weight = FontWeight.Light),
    Font(resId = R.font.dmsans_regular, weight = FontWeight.Normal),
    Font(resId = R.font.dmsans_italic, weight = FontWeight.Normal, style = FontStyle.Italic),
    Font(resId = R.font.dmsans_medium, weight = FontWeight.Medium),
    Font(resId = R.font.dmsans_mediumitalic, weight = FontWeight.Medium, style = FontStyle.Italic),
    Font(resId = R.font.dmsans_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.dmsans_semibolditalic, weight = FontWeight.SemiBold, style = FontStyle.Italic),
    Font(resId = R.font.dmsans_bold, weight = FontWeight.Bold),
    Font(resId = R.font.dmsans_bolditalic, weight = FontWeight.Bold, style = FontStyle.Italic),
    Font(resId = R.font.dmsans_extrabold, weight = FontWeight.ExtraBold),
    Font(resId = R.font.dmsans_black, weight = FontWeight.Black)
)

// SF Pro font file is not bundled in this repository; fall back to system SansSerif
val SFProFontFamily: FontFamily = FontFamily.SansSerif

// True Poppins Font Family with complete local TTF weights
val PoppinsFontFamily = FontFamily(
    Font(resId = R.font.poppins_thin, weight = FontWeight.Thin),
    Font(resId = R.font.poppins_extralight, weight = FontWeight.ExtraLight),
    Font(resId = R.font.poppins_light, weight = FontWeight.Light),
    Font(resId = R.font.poppins_regular, weight = FontWeight.Normal),
    Font(resId = R.font.poppins_medium, weight = FontWeight.Medium),
    Font(resId = R.font.poppins_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.poppins_bold, weight = FontWeight.Bold),
    Font(resId = R.font.poppins_extrabold, weight = FontWeight.ExtraBold),
    Font(resId = R.font.poppins_black, weight = FontWeight.Black)
)

// True Helvetica Font Family from local TTF resource
val HelveticaFontFamily = FontFamily(
    Font(resId = R.font.helvetica, weight = FontWeight.Normal)
)

// True Plus Jakarta Sans Font Family from local TTF resource
val PlusJakartaSansFontFamily = FontFamily(
    Font(resId = R.font.plus_jakarta_sans, weight = FontWeight.Normal)
)

// True Nunito Font Family from local TTF resource
val NunitoFontFamily = FontFamily(
    Font(resId = R.font.nunito, weight = FontWeight.Normal)
)

// True Montserrat Font Family from local TTF resource
val MontserratFontFamily = FontFamily(
    Font(resId = R.font.montserrat, weight = FontWeight.Normal)
)

val LocalAppFontFamily = compositionLocalOf { ManropeFontFamily }

val AppFontFamily: FontFamily
    @Composable
    get() = LocalAppFontFamily.current

fun getAppFontFamily(fontFace: String): FontFamily {
    return when (fontFace.lowercase().trim()) {
        "dmsans", "dm_sans", "dm sans" -> DMSansFontFamily
        "sfpro", "sf_pro", "sf pro", "sf-pro" -> SFProFontFamily
        "poppins" -> PoppinsFontFamily
        "helvetica" -> HelveticaFontFamily
        "plusjakartasans", "plus_jakarta_sans", "plus jakarta sans", "plus-jakarta-sans", "jakarta" -> PlusJakartaSansFontFamily
        "nunito" -> NunitoFontFamily
        "montserrat" -> MontserratFontFamily
        else -> ManropeFontFamily
    }
}

private val defaultPlatformStyle = PlatformTextStyle(includeFontPadding = false)
private val cachedTypographies = ConcurrentHashMap<FontFamily, Typography>()

fun getAppTypography(fontFamily: FontFamily = ManropeFontFamily): Typography {
    cachedTypographies[fontFamily]?.let { return it }
    val created = Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 58.sp,
            lineHeight = 64.sp,
            letterSpacing = (-0.5).sp,
            platformStyle = defaultPlatformStyle
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 46.sp,
            lineHeight = 52.sp,
            letterSpacing = (-0.25).sp,
            platformStyle = defaultPlatformStyle
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.6).sp,
            platformStyle = defaultPlatformStyle
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.4).sp,
            platformStyle = defaultPlatformStyle
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.25).sp,
            platformStyle = defaultPlatformStyle
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.15).sp,
            platformStyle = defaultPlatformStyle
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.1).sp,
            platformStyle = defaultPlatformStyle
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 23.sp,
            letterSpacing = 0.sp,
            platformStyle = defaultPlatformStyle
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.05.sp,
            platformStyle = defaultPlatformStyle
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.25.sp,
            platformStyle = defaultPlatformStyle
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp,
            platformStyle = defaultPlatformStyle
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.4.sp,
            platformStyle = defaultPlatformStyle
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
            platformStyle = defaultPlatformStyle
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp,
            platformStyle = defaultPlatformStyle
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.5.sp,
            platformStyle = defaultPlatformStyle
        )
    )
    cachedTypographies.putIfAbsent(fontFamily, created)
    return created
}

val Typography by lazy { getAppTypography(ManropeFontFamily) }

