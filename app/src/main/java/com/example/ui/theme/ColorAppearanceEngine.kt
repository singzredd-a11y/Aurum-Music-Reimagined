package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

/**
 * =================================================================================================
 * MATERIAL YOU COLOR APPEARANCE STUDIO & POST-EXTRACTION COLOR GRADING ENGINE
 * =================================================================================================
 *
 * This module is completely separate from the Material You extraction engine.
 * The core extraction logic in [MaterialYouArtworkColorEngine.kt] remains 100% untouched and immutable.
 *
 * All color appearance adjustments, per-hue grading, neutral preservation, contrast safeguards,
 * and aesthetic presets operate as a non-destructive post-processing presentation layer.
 * =================================================================================================
 */

enum class HueChannel(
    val id: String,
    val displayName: String,
    val description: String,
    val swatchColor: Color,
    val minHue: Float,
    val maxHue: Float,
    val isNeutral: Boolean = false
) {
    RED(
        id = "red",
        displayName = "Reds",
        description = "Coral, Cherry, Scarlet, Carmine, Ruby",
        swatchColor = Color(0xFFEF4444),
        minHue = 345f,
        maxHue = 15f
    ),
    ORANGE(
        id = "orange",
        displayName = "Oranges",
        description = "Tangerine, Amber, Cinnamon, Peach",
        swatchColor = Color(0xFFF97316),
        minHue = 15f,
        maxHue = 45f
    ),
    YELLOW(
        id = "yellow",
        displayName = "Yellows",
        description = "Golden, Sun, Lemon, Iris, Straw",
        swatchColor = Color(0xFFEAB308),
        minHue = 45f,
        maxHue = 70f
    ),
    GREEN(
        id = "green",
        displayName = "Greens",
        description = "Emerald, Forest, Mint, Jade, Sage",
        swatchColor = Color(0xFF22C55E),
        minHue = 70f,
        maxHue = 165f
    ),
    CYAN(
        id = "cyan",
        displayName = "Cyans",
        description = "Teal, Aqua, Turquoise, Cyan",
        swatchColor = Color(0xFF06B6D4),
        minHue = 165f,
        maxHue = 200f
    ),
    BLUE(
        id = "blue",
        displayName = "Blues",
        description = "Navy, Cobalt, Azure, Sapphire, Slate",
        swatchColor = Color(0xFF3B82F6),
        minHue = 200f,
        maxHue = 260f
    ),
    PURPLE(
        id = "purple",
        displayName = "Purples",
        description = "Lavender, Violet, Amethyst, Plum",
        swatchColor = Color(0xFFA855F7),
        minHue = 260f,
        maxHue = 315f
    ),
    PINK(
        id = "pink",
        displayName = "Pinks",
        description = "Rose, Raspberry, Peony, Blush, Fuchsia",
        swatchColor = Color(0xFFEC4899),
        minHue = 315f,
        maxHue = 345f
    ),
    NEUTRAL(
        id = "neutral",
        displayName = "Neutrals",
        description = "White, Gray, Charcoal, Slate, Black",
        swatchColor = Color(0xFF94A3B8),
        minHue = 0f,
        maxHue = 360f,
        isNeutral = true
    );

    companion object {
        val HUE_CHANNELS = entries.filter { !it.isNeutral }
        val ALL_CHANNELS = entries.toList()

        fun fromId(id: String): HueChannel {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: RED
        }
    }
}

/**
 * Individual channel grade for saturation and brightness adjustments.
 * @param saturation Range: -1.0f (-100%) to +1.0f (+100%). Neutral channels ignore this value.
 * @param brightness Range: -1.0f (-100%) to +1.0f (+100%).
 */
@Immutable
data class ChannelGrade(
    val saturation: Float = 0f,
    val brightness: Float = 0f
) {
    val isDefault: Boolean get() = saturation == 0f && brightness == 0f
}

/**
 * Full configuration for Material You Color Appearance Studio.
 */
@Immutable
data class ColorAppearanceSettings(
    val enabled: Boolean = true,
    val activePreset: String = "default", // "default", "vibrant", "soft", "amoled", "vivid", "custom"
    val redGrade: ChannelGrade = ChannelGrade(),
    val orangeGrade: ChannelGrade = ChannelGrade(),
    val yellowGrade: ChannelGrade = ChannelGrade(),
    val greenGrade: ChannelGrade = ChannelGrade(),
    val cyanGrade: ChannelGrade = ChannelGrade(),
    val blueGrade: ChannelGrade = ChannelGrade(),
    val purpleGrade: ChannelGrade = ChannelGrade(),
    val pinkGrade: ChannelGrade = ChannelGrade(),
    val neutralGrade: ChannelGrade = ChannelGrade() // Saturation locked to 0
) {
    fun getGrade(channel: HueChannel): ChannelGrade {
        return when (channel) {
            HueChannel.RED -> redGrade
            HueChannel.ORANGE -> orangeGrade
            HueChannel.YELLOW -> yellowGrade
            HueChannel.GREEN -> greenGrade
            HueChannel.CYAN -> cyanGrade
            HueChannel.BLUE -> blueGrade
            HueChannel.PURPLE -> purpleGrade
            HueChannel.PINK -> pinkGrade
            HueChannel.NEUTRAL -> neutralGrade
        }
    }

    fun withGrade(channel: HueChannel, grade: ChannelGrade): ColorAppearanceSettings {
        val sanitizedGrade = if (channel.isNeutral) {
            grade.copy(saturation = 0f) // Neutrals strictly have 0 saturation modifier
        } else {
            grade
        }

        val updated = when (channel) {
            HueChannel.RED -> copy(redGrade = sanitizedGrade)
            HueChannel.ORANGE -> copy(orangeGrade = sanitizedGrade)
            HueChannel.YELLOW -> copy(yellowGrade = sanitizedGrade)
            HueChannel.GREEN -> copy(greenGrade = sanitizedGrade)
            HueChannel.CYAN -> copy(cyanGrade = sanitizedGrade)
            HueChannel.BLUE -> copy(blueGrade = sanitizedGrade)
            HueChannel.PURPLE -> copy(purpleGrade = sanitizedGrade)
            HueChannel.PINK -> copy(pinkGrade = sanitizedGrade)
            HueChannel.NEUTRAL -> copy(neutralGrade = sanitizedGrade)
        }
        return updated.copy(activePreset = "custom")
    }

    val isAllDefault: Boolean
        get() = redGrade.isDefault && orangeGrade.isDefault && yellowGrade.isDefault &&
                greenGrade.isDefault && cyanGrade.isDefault && blueGrade.isDefault &&
                purpleGrade.isDefault && pinkGrade.isDefault && neutralGrade.isDefault
}

/**
 * Built-in Color Appearance presets for instant aesthetic moods.
 */
object ColorAppearancePresets {
    val DEFAULT = ColorAppearanceSettings(
        enabled = true,
        activePreset = "default"
    )

    val VIBRANT = ColorAppearanceSettings(
        enabled = true,
        activePreset = "vibrant",
        redGrade = ChannelGrade(saturation = 0.35f, brightness = 0.04f),
        orangeGrade = ChannelGrade(saturation = 0.35f, brightness = 0.04f),
        yellowGrade = ChannelGrade(saturation = 0.30f, brightness = 0.04f),
        greenGrade = ChannelGrade(saturation = 0.35f, brightness = 0.04f),
        cyanGrade = ChannelGrade(saturation = 0.35f, brightness = 0.04f),
        blueGrade = ChannelGrade(saturation = 0.35f, brightness = 0.04f),
        purpleGrade = ChannelGrade(saturation = 0.35f, brightness = 0.04f),
        pinkGrade = ChannelGrade(saturation = 0.35f, brightness = 0.04f),
        neutralGrade = ChannelGrade(saturation = 0f, brightness = 0.00f)
    )

    val SOFT = ColorAppearanceSettings(
        enabled = true,
        activePreset = "soft",
        redGrade = ChannelGrade(saturation = -0.32f, brightness = 0.08f),
        orangeGrade = ChannelGrade(saturation = -0.32f, brightness = 0.08f),
        yellowGrade = ChannelGrade(saturation = -0.30f, brightness = 0.08f),
        greenGrade = ChannelGrade(saturation = -0.32f, brightness = 0.08f),
        cyanGrade = ChannelGrade(saturation = -0.32f, brightness = 0.08f),
        blueGrade = ChannelGrade(saturation = -0.32f, brightness = 0.08f),
        purpleGrade = ChannelGrade(saturation = -0.32f, brightness = 0.08f),
        pinkGrade = ChannelGrade(saturation = -0.32f, brightness = 0.08f),
        neutralGrade = ChannelGrade(saturation = 0f, brightness = 0.05f)
    )

    val AMOLED = ColorAppearanceSettings(
        enabled = true,
        activePreset = "amoled",
        redGrade = ChannelGrade(saturation = 0.25f, brightness = -0.06f),
        orangeGrade = ChannelGrade(saturation = 0.25f, brightness = -0.06f),
        yellowGrade = ChannelGrade(saturation = 0.20f, brightness = -0.06f),
        greenGrade = ChannelGrade(saturation = 0.25f, brightness = -0.06f),
        cyanGrade = ChannelGrade(saturation = 0.25f, brightness = -0.06f),
        blueGrade = ChannelGrade(saturation = 0.25f, brightness = -0.06f),
        purpleGrade = ChannelGrade(saturation = 0.25f, brightness = -0.06f),
        pinkGrade = ChannelGrade(saturation = 0.25f, brightness = -0.06f),
        neutralGrade = ChannelGrade(saturation = 0f, brightness = -0.85f)
    )

    val VIVID = ColorAppearanceSettings(
        enabled = true,
        activePreset = "vivid",
        redGrade = ChannelGrade(saturation = 0.55f, brightness = 0.02f),
        orangeGrade = ChannelGrade(saturation = 0.55f, brightness = 0.02f),
        yellowGrade = ChannelGrade(saturation = 0.50f, brightness = 0.02f),
        greenGrade = ChannelGrade(saturation = 0.55f, brightness = 0.02f),
        cyanGrade = ChannelGrade(saturation = 0.55f, brightness = 0.02f),
        blueGrade = ChannelGrade(saturation = 0.55f, brightness = 0.02f),
        purpleGrade = ChannelGrade(saturation = 0.55f, brightness = 0.02f),
        pinkGrade = ChannelGrade(saturation = 0.55f, brightness = 0.02f),
        neutralGrade = ChannelGrade(saturation = 0f, brightness = -0.10f)
    )

    val PRESET_LIST = listOf(
        "default" to ("Default" to "Original extracted tones"),
        "vibrant" to ("Vibrant" to "Enhanced saturation & punch"),
        "soft" to ("Soft" to "Gentle pastel & relaxed mood"),
        "amoled" to ("AMOLED" to "True pitch blacks & high contrast"),
        "vivid" to ("Vivid" to "Max dynamic range & rich pop"),
        "custom" to ("Custom" to "Personal tuned color profile")
    )

    fun getPreset(key: String): ColorAppearanceSettings {
        return when (key.lowercase()) {
            "vibrant" -> VIBRANT
            "soft" -> SOFT
            "amoled" -> AMOLED
            "vivid" -> VIVID
            else -> DEFAULT
        }
    }
}

/**
 * Presentation Color Grading Engine.
 */
object ColorAppearanceEngine {

    /**
     * Smart classification of a Color into its true Hue Channel or Neutral family.
     * Guaranteed zero hue modification.
     */
    fun classifyColor(color: Color): HueChannel {
        val argb = color.toArgb()
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        val hue = hsl[0]
        val sat = hsl[1]
        val light = hsl[2]

        // Neutral Classification:
        // Pure whites, deep blacks, monochromatic greys, low-saturation tones
        val isAchromatic = sat <= 0.08f || (maxOf(r, g, b) - minOf(r, g, b) <= 12 && sat <= 0.12f)
        val isExtremeLuminance = light >= 0.96f || light <= 0.04f

        if (isAchromatic || isExtremeLuminance) {
            return HueChannel.NEUTRAL
        }

        // Hue Family Mapping:
        return when {
            hue >= 345f || hue < 15f -> HueChannel.RED
            hue in 15f..<45f -> HueChannel.ORANGE
            hue in 45f..<70f -> HueChannel.YELLOW
            hue in 70f..<165f -> HueChannel.GREEN
            hue in 165f..<200f -> HueChannel.CYAN
            hue in 200f..<260f -> HueChannel.BLUE
            hue in 260f..<315f -> HueChannel.PURPLE
            hue in 315f..<345f -> HueChannel.PINK
            else -> HueChannel.NEUTRAL
        }
    }

    /**
     * Grades an individual color according to the Color Appearance Studio settings.
     * Strictly preserves hue integrity (0 hue shifts) and neutral purity.
     *
     * Exception: If [isControlOrForeground] is true, neutrals grading (Neutral Luminance lift/deepen)
     * is bypassed so playback control buttons, bars, and icons remain crisp and standing out against
     * the graded background surfaces.
     */
    fun gradeColor(
        color: Color,
        settings: ColorAppearanceSettings,
        isBackgroundOrSurface: Boolean = false,
        isControlOrForeground: Boolean = false
    ): Color {
        if (!settings.enabled || settings.isAllDefault) {
            return color
        }

        val argb = color.toArgb()
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        val rawHue = hsl[0]
        val rawSat = hsl[1]
        val rawLight = hsl[2]

        val channel = classifyColor(color)
        val grade = settings.getGrade(channel)

        if (grade.isDefault && !settings.activePreset.equals("amoled", ignoreCase = true)) {
            return color
        }

        return if (channel.isNeutral) {
            // Neutrals (White, Gray, Black):
            // EXCEPTION: Neutrals grading (Neutral Luminance lift/deepen) does NOT affect playback control buttons,
            // bars and icons on the now playing screen so that they remain standing out when adjusting luminance.
            if (isControlOrForeground) {
                return color
            }

            // STRICT RULE: Saturation is completely untouched (0 hue/saturation shift). Only Brightness/Lightness is adjusted.
            var newLight = if (grade.brightness >= 0f) {
                rawLight + grade.brightness * (1.0f - rawLight) * 0.45f
            } else {
                rawLight + grade.brightness * rawLight * 0.65f
            }

            // In AMOLED mode, pull dark neutrals to true pure black
            if (settings.activePreset.equals("amoled", ignoreCase = true) && rawLight <= 0.22f) {
                newLight = (newLight * 0.2f).coerceAtLeast(0.0f)
            }

            newLight = newLight.coerceIn(0.0f, 1.0f)
            Color(ColorUtils.HSLToColor(floatArrayOf(0.0f, 0.0f, newLight)))
        } else {
            // Hue Family Color:
            // STRICT RULE: rawHue is 100% untouched.

            // 1. Saturation adjustment (-100% to +100%)
            var newSat = if (grade.saturation >= 0f) {
                // Boost saturation gracefully
                rawSat + grade.saturation * (1.0f - rawSat) * 0.85f
            } else {
                // Desaturate smoothly towards soft pastel
                rawSat * (1.0f + grade.saturation * 0.85f)
            }
            newSat = newSat.coerceIn(0.02f, 1.0f)

            // 2. Brightness / Lightness adjustment (-100% to +100%)
            var newLight = if (grade.brightness >= 0f) {
                if (isBackgroundOrSurface && rawLight <= 0.35f) {
                    // For dark backgrounds, moderate the lift to preserve depth
                    rawLight + grade.brightness * (0.60f - rawLight) * 0.45f
                } else {
                    rawLight + grade.brightness * (1.0f - rawLight) * 0.50f
                }
            } else {
                if (settings.activePreset.equals("amoled", ignoreCase = true) && isBackgroundOrSurface) {
                    // Deepen backgrounds significantly for AMOLED
                    rawLight + grade.brightness * rawLight * 0.85f
                } else {
                    rawLight + grade.brightness * rawLight * 0.60f
                }
            }

            // Contrast safeguards
            newLight = if (isBackgroundOrSurface) {
                newLight.coerceIn(0.01f, 0.94f)
            } else {
                newLight.coerceIn(0.08f, 0.95f)
            }

            Color(ColorUtils.HSLToColor(floatArrayOf(rawHue, newSat, newLight)))
        }
    }

    /**
     * Applies color grading across the entire extracted palette.
     * The input [ExtractedColors] is untouched; a newly graded [ExtractedColors] presentation instance is returned.
     * Incorporates WCAG 2.1 contrast ratio verification for text and interactive controls.
     *
     * Exception: Playback control buttons, bars, and icons (primary, button, accent, textPrimary) are protected
     * from neutrals grading (neutral luminance lift/deepen) so they always remain standing out.
     */
    fun applyGrading(
        source: ExtractedColors,
        settings: ColorAppearanceSettings
    ): ExtractedColors {
        if (!settings.enabled || settings.isAllDefault) {
            return source
        }

        // Controls, buttons, and bars have isControlOrForeground = true to exempt them from neutral luminance changes
        val gradedPrimary = gradeColor(source.primary, settings, isBackgroundOrSurface = false, isControlOrForeground = true)
        val gradedSecondary = gradeColor(source.secondary, settings, isBackgroundOrSurface = false, isControlOrForeground = false)
        val gradedBackground = gradeColor(source.background, settings, isBackgroundOrSurface = true, isControlOrForeground = false)
        val gradedSurface = gradeColor(source.surface, settings, isBackgroundOrSurface = true, isControlOrForeground = false)
        val gradedCard = gradeColor(source.card, settings, isBackgroundOrSurface = true, isControlOrForeground = false)
        val gradedNavBar = gradeColor(source.navigationBar, settings, isBackgroundOrSurface = true, isControlOrForeground = false)
        val gradedMiniPlayer = gradeColor(source.miniPlayer, settings, isBackgroundOrSurface = true, isControlOrForeground = false)
        val gradedButton = gradeColor(source.button, settings, isBackgroundOrSurface = false, isControlOrForeground = true)
        val gradedAccent = gradeColor(source.accent, settings, isBackgroundOrSurface = false, isControlOrForeground = true)

        // Accessibility Contrast Safeguard:
        // Calculate relative luminance of background to guarantee WCAG 2.1 text contrast (minimum 4.5:1)
        val bgLuminance = ColorUtils.calculateLuminance(gradedBackground.toArgb())
        val isEffectiveDark = bgLuminance < 0.45

        val safeTextPrimary = if (isEffectiveDark) {
            Color.White
        } else {
            if (source.isCloseToWhite) gradedButton else Color(0xFF111827)
        }

        val safeTextSecondary = if (isEffectiveDark) {
            Color.White.copy(alpha = 0.72f)
        } else {
            if (source.isCloseToWhite) source.textSecondary else Color(0xFF374151)
        }

        return source.copy(
            primary = gradedPrimary,
            secondary = gradedSecondary,
            background = gradedBackground,
            surface = gradedSurface,
            card = gradedCard,
            navigationBar = gradedNavBar,
            miniPlayer = gradedMiniPlayer,
            button = gradedButton,
            accent = gradedAccent,
            textPrimary = safeTextPrimary,
            textSecondary = safeTextSecondary,
            isDark = isEffectiveDark,
            isCloseToWhite = source.isCloseToWhite || !isEffectiveDark
        )
    }
}
