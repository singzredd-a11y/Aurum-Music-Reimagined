package com.example.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.liquidglass.LocalLiquidGlassScene
import com.liquidglass.liquidGlassScene
import com.liquidglass.LiquidGlassStyle as EngineGlassStyle

/**
 * Computes a deep, darker Material You accent-anchored surface color for UI surfaces when
 * Liquid Glass is disabled. Preserves the active Material You accent hue and rich tonal chroma
 * while locking HSL lightness to a dark accent range (8%..14%) rather than pastel container tones.
 */
internal fun materialYouDarkAccentSurface(
    accentColor: Color,
    baseSurfaceColor: Color? = null
): Color {
    val blendedAnchor = if (baseSurfaceColor != null) {
        lerp(accentColor, baseSurfaceColor, 0.35f)
    } else {
        accentColor
    }
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(blendedAnchor.toArgb(), hsl)
    val accentHsl = FloatArray(3)
    ColorUtils.colorToHSL(accentColor.toArgb(), accentHsl)
    val isAchromatic = accentHsl[1] < 0.12f && hsl[1] < 0.14f
    val richSat = if (isAchromatic) {
        hsl[1].coerceIn(0.05f, 0.16f)
    } else {
        maxOf(hsl[1], accentHsl[1] * 0.85f).coerceIn(0.32f, 0.72f)
    }
    val darkLum = (hsl[2] * 0.36f).coerceIn(0.08f, 0.14f)
    return Color(
        ColorUtils.HSLToColor(
            floatArrayOf(
                if (accentHsl[1] >= 0.12f) accentHsl[0] else hsl[0],
                richSat,
                darkLum
            )
        )
    )
}

/**
 * Optical configuration bridging Parky Player's dynamic Material You palettes onto the reusable
 * `com.liquidglass` AGSL optical engine.
 */
@Immutable
data class LiquidGlassStyle(
    val tintColor: Color,
    val tintOpacity: Float = EngineGlassStyle.Dock.darkTintAlpha,
    val blurRadius: Dp = EngineGlassStyle.Dock.blurDp.dp,
    val refractionStrength: Dp = 14.dp,
    val rimWidth: Dp = 15.dp,
    val dispersion: Dp = 1.6.dp,
    val lensZoom: Float = EngineGlassStyle.Dock.lensZoom,
    val adaptiveDarkening: Float = 0.22f,
    val specularIntensity: Float = 1.0f,
    val innerGlowIntensity: Float = 0.85f,
    val borderWidth: Dp = EngineGlassStyle.Dock.spec.outerStrokeDp.dp,
    val shadowElevation: Dp = EngineGlassStyle.Dock.elevationDp.dp,
    val lightDirection: Offset = Offset(-0.62f, -0.78f),
    val accentRimColor: Color = Color.White,
    val accentRimStrength: Float = 0.28f,
    val enginePreset: EngineGlassStyle = EngineGlassStyle.Dock
)

object LiquidGlassDefaults {

    fun capsuleStyle(
        tintColor: Color,
        accentColor: Color = Color.White,
        tintOpacity: Float = EngineGlassStyle.Dock.darkTintAlpha,
        blurRadius: Dp = EngineGlassStyle.Dock.blurDp.dp,
        refractionStrength: Dp = 14.dp,
        rimWidth: Dp = 15.dp,
        dispersion: Dp = 1.6.dp,
        lensZoom: Float = EngineGlassStyle.Dock.lensZoom,
        adaptiveDarkening: Float = 0.22f,
        specularIntensity: Float = 1.0f,
        innerGlowIntensity: Float = 0.88f,
        borderWidth: Dp = EngineGlassStyle.Dock.spec.outerStrokeDp.dp,
        shadowElevation: Dp = EngineGlassStyle.Dock.elevationDp.dp,
        accentRimStrength: Float = 0.26f
    ): LiquidGlassStyle = LiquidGlassStyle(
        tintColor = tintColor,
        tintOpacity = tintOpacity,
        blurRadius = blurRadius,
        refractionStrength = refractionStrength,
        rimWidth = rimWidth,
        dispersion = dispersion,
        lensZoom = lensZoom,
        adaptiveDarkening = adaptiveDarkening,
        specularIntensity = specularIntensity,
        innerGlowIntensity = innerGlowIntensity,
        borderWidth = borderWidth,
        shadowElevation = shadowElevation,
        accentRimColor = accentColor,
        accentRimStrength = accentRimStrength,
        enginePreset = EngineGlassStyle.Dock
    )

    fun navigationStyle(
        tintColor: Color,
        accentColor: Color
    ): LiquidGlassStyle = LiquidGlassStyle(
        tintColor = tintColor,
        tintOpacity = EngineGlassStyle.Dock.darkTintAlpha,
        blurRadius = EngineGlassStyle.Dock.blurDp.dp,
        refractionStrength = 14.dp,
        rimWidth = 15.dp,
        dispersion = 1.75.dp,
        lensZoom = EngineGlassStyle.Dock.lensZoom,
        adaptiveDarkening = 0.24f,
        specularIntensity = 1.05f,
        innerGlowIntensity = 0.90f,
        borderWidth = EngineGlassStyle.Dock.spec.outerStrokeDp.dp,
        shadowElevation = EngineGlassStyle.Dock.elevationDp.dp,
        accentRimColor = accentColor,
        accentRimStrength = 0.24f,
        enginePreset = EngineGlassStyle.Dock
    )

    fun orbStyle(
        tintColor: Color,
        accentColor: Color
    ): LiquidGlassStyle = LiquidGlassStyle(
        tintColor = tintColor,
        tintOpacity = EngineGlassStyle.Orb.darkTintAlpha,
        blurRadius = EngineGlassStyle.Orb.blurDp.dp,
        refractionStrength = 16.dp,
        rimWidth = 16.dp,
        dispersion = 2.1.dp,
        lensZoom = EngineGlassStyle.Orb.lensZoom,
        adaptiveDarkening = 0.20f,
        specularIntensity = 1.12f,
        innerGlowIntensity = 0.92f,
        borderWidth = EngineGlassStyle.Orb.spec.outerStrokeDp.dp,
        shadowElevation = EngineGlassStyle.Orb.elevationDp.dp,
        accentRimColor = accentColor,
        accentRimStrength = 0.28f,
        enginePreset = EngineGlassStyle.Orb
    )

    fun miniPlayerStyle(
        tintColor: Color,
        accentColor: Color
    ): LiquidGlassStyle = LiquidGlassStyle(
        tintColor = tintColor,
        tintOpacity = EngineGlassStyle.MiniPlayer.darkTintAlpha,
        blurRadius = EngineGlassStyle.MiniPlayer.blurDp.dp,
        refractionStrength = 12.dp,
        rimWidth = 15.dp,
        dispersion = 1.5.dp,
        lensZoom = EngineGlassStyle.MiniPlayer.lensZoom,
        adaptiveDarkening = 0.26f,
        specularIntensity = 1.10f,
        innerGlowIntensity = 0.92f,
        borderWidth = EngineGlassStyle.MiniPlayer.spec.outerStrokeDp.dp,
        shadowElevation = EngineGlassStyle.MiniPlayer.elevationDp.dp,
        accentRimColor = accentColor,
        accentRimStrength = 0.34f,
        enginePreset = EngineGlassStyle.MiniPlayer
    )

    fun buttonStyle(
        tintColor: Color,
        accentColor: Color = Color.White,
        isEmphasized: Boolean = false
    ): LiquidGlassStyle = LiquidGlassStyle(
        tintColor = tintColor,
        tintOpacity = if (isEmphasized) 0.22f else EngineGlassStyle.Orb.darkTintAlpha,
        blurRadius = EngineGlassStyle.Orb.blurDp.dp,
        refractionStrength = 16.dp,
        rimWidth = 16.dp,
        dispersion = 2.1.dp,
        lensZoom = EngineGlassStyle.Orb.lensZoom,
        adaptiveDarkening = 0.20f,
        specularIntensity = if (isEmphasized) 1.18f else 1.0f,
        innerGlowIntensity = if (isEmphasized) 1.0f else 0.84f,
        borderWidth = EngineGlassStyle.Orb.spec.outerStrokeDp.dp,
        shadowElevation = EngineGlassStyle.Orb.elevationDp.dp,
        accentRimColor = accentColor,
        accentRimStrength = if (isEmphasized) 0.42f else 0.24f,
        enginePreset = EngineGlassStyle.Orb
    )

    fun popupStyle(
        tintColor: Color,
        accentColor: Color = Color.White
    ): LiquidGlassStyle = LiquidGlassStyle(
        tintColor = Color(0xFF10131A),
        tintOpacity = 0.19f,
        blurRadius = 11.dp,
        refractionStrength = 14.dp,
        rimWidth = 18.dp,
        dispersion = 1.25.dp,
        lensZoom = 0.032f,
        adaptiveDarkening = 0.22f,
        specularIntensity = 1.10f,
        innerGlowIntensity = 0.94f,
        borderWidth = EngineGlassStyle.Menu.spec.outerStrokeDp.dp,
        shadowElevation = EngineGlassStyle.Menu.elevationDp.dp,
        accentRimColor = Color(0xFFEAF0FA),
        accentRimStrength = 0.20f,
        enginePreset = EngineGlassStyle.Menu
    )
}

/**
 * Shared localized GPU backdrop reference wrapping the `com.liquidglass` engine's [GraphicsLayer].
 * Zero continuous polling/postOnAnimation churn; redraws propagate naturally through Compose's
 * GPU RenderNode recording pipeline.
 */
@Stable
class LiquidGlassBackdropState internal constructor(
    val graphicsLayer: GraphicsLayer
) {
    @Volatile
    var sourceOriginInRoot: Offset = Offset.Zero
        internal set

    @Volatile
    var sourceSize: Size = Size.Zero
        internal set

    @Volatile
    var hasRecordedFrame: Boolean = false
        internal set

    var hasRecordedFrameState by mutableStateOf(false)
        private set

    var frameTick by mutableIntStateOf(0)
        private set

    fun invalidate() {
        frameTick++
    }

    internal fun markFrameRecorded(recordedSize: Size) {
        sourceSize = recordedSize
        hasRecordedFrame = true
        if (!hasRecordedFrameState) {
            hasRecordedFrameState = true
        }
    }
}

val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }
val LocalLiquidGlassEnabled = compositionLocalOf { true }

@Composable
fun rememberLiquidGlassBackdropState(): LiquidGlassBackdropState {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer) { LiquidGlassBackdropState(graphicsLayer) }
}

/**
 * Captures the underlying backdrop content into [state] using `com.liquidglass.liquidGlassScene`
 * while drawing it normally on screen. Sibling Liquid Glass overlays placed above this source
 * sample [state.graphicsLayer] at their exact root coordinates for live GPU refraction.
 */
@Composable
fun LiquidGlassBackdropSource(
    state: LiquidGlassBackdropState,
    modifier: Modifier = Modifier,
    provideLocal: Boolean = false,
    content: @Composable () -> Unit
) {
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    val sourceBox: @Composable () -> Unit = {
        Box(
            modifier = modifier
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        state.sourceOriginInRoot = coords.positionInRoot()
                    }
                }
                .liquidGlassScene(
                    sceneLayer = state.graphicsLayer,
                    enabled = isLiquidGlassEnabled,
                    onFrameRecorded = { recordedSize ->
                        state.markFrameRecorded(recordedSize)
                    }
                )
        ) {
            content()
        }
    }

    if (provideLocal) {
        CompositionLocalProvider(
            LocalLiquidGlassBackdrop provides state,
            LocalLiquidGlassScene provides state.graphicsLayer
        ) {
            sourceBox()
        }
    } else {
        sourceBox()
    }
}
