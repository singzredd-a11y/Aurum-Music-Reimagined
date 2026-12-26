package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val DarkOrange = Color(0xFFE65100) // Rich Dark Orange #E65100
val DeepOrange = Color(0xFFE65100)
val DeepOrangeDark = Color(0xFF2E1005)
val DeepOrangeLight = Color(0xFFFF8A65)

val CrimsonRed = Color(0xFFDC2626)
val CrimsonLightRed = Color(0xFFEF4444)
val TenneOrange = Color(0xFFE65100) // Dark Orange
val VelvetDarkBg = Color(0xFF0F0206) // Deep Velvet Obsidian Red-Black
val VelvetSurface = Color(0xFF17040A)
val VelvetSurfaceVariant = Color(0xFF220610)
val CrimsonGlassBorder = Color(0x33FFFFFF)

val GoldAccent = Color(0xFFFF5722)
val CyanAccent = Color(0xFF06B6D4)

// Deep Background Styles
val DeepRedDarkBg = Color(0xFF140505)
val DeepRedSurface = Color(0xFF19060B)
val DeepRedSurfaceVariant = Color(0xFF240A10)
val DeepRedAccent = Color(0xFFFF2A55)

val DeepBlueDarkBg = Color(0xFF050B18)
val DeepBlueSurface = Color(0xFF081124)
val DeepBlueSurfaceVariant = Color(0xFF0F1D3B)
val DeepBlueAccent = Color(0xFF38BDF8)

val DeepGreenDarkBg = Color(0xFF04140B)
val DeepGreenSurface = Color(0xFF061E11)
val DeepGreenSurfaceVariant = Color(0xFF0C2E1D)
val DeepGreenAccent = Color(0xFF10B981)

val DeepPinkDarkBg = Color(0xFF160510)
val DeepPinkSurface = Color(0xFF20071A)
val DeepPinkSurfaceVariant = Color(0xFF2E0C26)
val DeepPinkAccent = Color(0xFFF472B6)

val CharcoalDarkBg = Color(0xFF0E1013)
val CharcoalSurface = Color(0xFF15181D)
val CharcoalSurfaceVariant = Color(0xFF20242B)
val CharcoalAccent = Color(0xFFA8B3C2)

val DeepBrownDarkBg = Color(0xFF120B07)
val DeepBrownSurface = Color(0xFF1B100A)
val DeepBrownSurfaceVariant = Color(0xFF291810)
val DeepBrownAccent = Color(0xFFE08E45)

enum class AppBackgroundStyle(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val backgroundColor: Color,
    val surfaceColor: Color,
    val surfaceVariantColor: Color,
    val accentColor: Color,
    val glowColor: Color,
    val gradient: List<Color>
) {
    DEEP_RED(
        id = "deep_red",
        displayName = "Deep Red",
        subtitle = "Velvet Wine & Crimson",
        backgroundColor = DeepRedDarkBg,
        surfaceColor = DeepRedSurface,
        surfaceVariantColor = DeepRedSurfaceVariant,
        accentColor = DeepRedAccent,
        glowColor = Color(0xFFFF2A55),
        gradient = listOf(Color(0xFF3B0813), Color(0xFF20060D), Color(0xFF140505))
    ),
    DEEP_BLUE(
        id = "deep_blue",
        displayName = "Deep Blue",
        subtitle = "Midnight Sapphire & Sky",
        backgroundColor = DeepBlueDarkBg,
        surfaceColor = DeepBlueSurface,
        surfaceVariantColor = DeepBlueSurfaceVariant,
        accentColor = DeepBlueAccent,
        glowColor = Color(0xFF38BDF8),
        gradient = listOf(Color(0xFF0E2552), Color(0xFF08132C), Color(0xFF050B18))
    ),
    DEEP_GREEN(
        id = "deep_green",
        displayName = "Deep Green",
        subtitle = "Emerald Forest & Mint",
        backgroundColor = DeepGreenDarkBg,
        surfaceColor = DeepGreenSurface,
        surfaceVariantColor = DeepGreenSurfaceVariant,
        accentColor = DeepGreenAccent,
        glowColor = Color(0xFF10B981),
        gradient = listOf(Color(0xFF0C381E), Color(0xFF062013), Color(0xFF04140B))
    ),
    DEEP_PINK(
        id = "deep_pink",
        displayName = "Deep Pink",
        subtitle = "Royal Magenta & Rose",
        backgroundColor = DeepPinkDarkBg,
        surfaceColor = DeepPinkSurface,
        surfaceVariantColor = DeepPinkSurfaceVariant,
        accentColor = DeepPinkAccent,
        glowColor = Color(0xFFF472B6),
        gradient = listOf(Color(0xFF3D0C2C), Color(0xFF25071D), Color(0xFF160510))
    ),
    CHARCOAL(
        id = "charcoal",
        displayName = "Charcoal",
        subtitle = "Matte Graphite & Silver",
        backgroundColor = CharcoalDarkBg,
        surfaceColor = CharcoalSurface,
        surfaceVariantColor = CharcoalSurfaceVariant,
        accentColor = CharcoalAccent,
        glowColor = Color(0xFF94A3B8),
        gradient = listOf(Color(0xFF252A32), Color(0xFF171A20), Color(0xFF0E1013))
    ),
    DEEP_BROWN(
        id = "deep_brown",
        displayName = "Deep Brown",
        subtitle = "Espresso & Burnished Amber",
        backgroundColor = DeepBrownDarkBg,
        surfaceColor = DeepBrownSurface,
        surfaceVariantColor = DeepBrownSurfaceVariant,
        accentColor = DeepBrownAccent,
        glowColor = Color(0xFFD97706),
        gradient = listOf(Color(0xFF3A2012), Color(0xFF22130B), Color(0xFF120B07))
    );

    companion object {
        fun fromId(id: String): AppBackgroundStyle {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEEP_RED
        }
    }
}

val AppFixedTabBackground = Color(0xFF140505) // Deep reddish-black / deep wine color (#140505)
val AppFixedTabSurfaceVariant = Color(0xFF220A0A) // Deep reddish-black surface variant

val DarkBackground = AppFixedTabBackground
val DarkSurface = AppFixedTabBackground
val DarkSurfaceVariant = AppFixedTabSurfaceVariant
val DarkOnBackground = Color(0xFFFDE8F3)
val DarkOnSurface = Color(0xFFF3D5E7)

val LightBackground = Color(0xFFFAF2F7)
val LightSurface = Color(0xFFF3E2EC)
val LightSurfaceVariant = Color(0xFFE5CFDC)
val LightOnBackground = Color(0xFF2B0B1F)
val LightOnSurface = Color(0xFF3A112B)

