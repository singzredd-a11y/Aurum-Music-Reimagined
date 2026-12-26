package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.ui.glass.LocalLiquidGlassEnabled

private val DarkColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = Color.White,
    primaryContainer = VelvetSurfaceVariant,
    onPrimaryContainer = Color.White,
    secondary = CrimsonLightRed,
    onSecondary = Color.White,
    tertiary = DeepRedAccent,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFE5D0DA)
)

private val LightColorScheme = lightColorScheme(
    primary = CrimsonRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEE2E2),
    onPrimaryContainer = Color(0xFF991B1B),
    secondary = CrimsonLightRed,
    onSecondary = Color.White,
    tertiary = DeepRedAccent,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF4B5563)
)

@Composable
fun AurumTheme(
    themeMode: String = "dark",
    dynamicColor: Boolean = true,
    fontFace: String = "manrope",
    liquidGlassEnabled: Boolean = true,
    appBackgroundStyle: String = "deep_red",
    extractedPrimary: Color? = null,
    extractedColors: ExtractedColors? = null,
    content: @Composable () -> Unit
) {
    val bgStyle = remember(appBackgroundStyle) {
        AppBackgroundStyle.fromId(appBackgroundStyle)
    }

    val colorScheme = remember(bgStyle, dynamicColor, extractedColors, extractedPrimary) {
        var computed = when {
            dynamicColor && extractedColors != null -> {
                extractedColors.toMaterial3ColorScheme(isDarkTheme = true).copy(
                    background = bgStyle.backgroundColor,
                    surface = bgStyle.surfaceColor,
                    surfaceVariant = bgStyle.surfaceVariantColor,
                    onBackground = Color(0xFFF8FAFC),
                    onSurface = Color(0xFFF8FAFC),
                    onSurfaceVariant = Color(0xFF94A3B8)
                )
            }
            else -> DarkColorScheme.copy(
                background = bgStyle.backgroundColor,
                surface = bgStyle.surfaceColor,
                surfaceVariant = bgStyle.surfaceVariantColor,
                primary = bgStyle.accentColor,
                onBackground = Color(0xFFF8FAFC),
                onSurface = Color(0xFFF8FAFC),
                onSurfaceVariant = Color(0xFF94A3B8)
            )
        }
        if (extractedPrimary != null && extractedColors == null) {
            computed = computed.copy(primary = extractedPrimary)
        }
        computed
    }

    val activeFontFamily = remember(fontFace) { getAppFontFamily(fontFace) }
    val dynamicTypography = remember(activeFontFamily) { getAppTypography(activeFontFamily) }

    CompositionLocalProvider(
        LocalAppFontFamily provides activeFontFamily,
        LocalLiquidGlassEnabled provides liquidGlassEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = dynamicTypography,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    fontFace: String = "manrope",
    liquidGlassEnabled: Boolean = true,
    appBackgroundStyle: String = "deep_red",
    content: @Composable () -> Unit
) {
    AurumTheme(
        themeMode = if (darkTheme) "dark" else "light",
        dynamicColor = dynamicColor,
        fontFace = fontFace,
        liquidGlassEnabled = liquidGlassEnabled,
        appBackgroundStyle = appBackgroundStyle,
        content = content
    )
}
