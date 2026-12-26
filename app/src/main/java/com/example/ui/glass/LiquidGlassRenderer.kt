package com.example.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.liquidglass.LiquidGlassSpec
import com.liquidglass.LiquidGlassStyle as EngineGlassStyle

/**
 * Safe runtime capability probe for GPU Liquid Glass features.
 * Never throws under Robolectric or software-backed renderers.
 */
object LiquidGlassCapabilities {
    val supportsRenderEffectBlur: Boolean by lazy {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@lazy false
        runCatching {
            RenderEffect.createBlurEffect(4f, 4f, Shader.TileMode.CLAMP)
            true
        }.getOrDefault(false)
    }

    val supportsAgsl: Boolean by lazy {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@lazy false
        runCatching {
            RuntimeShader("half4 main(float2 coord) { return half4(1.0); }")
            true
        }.getOrDefault(false)
    }
}

/**
 * Maps an app-level [LiquidGlassStyle] (carrying dynamic Material You tint/accent colors) onto
 * the exact [LiquidGlassSpec] consumed by the reusable `com.liquidglass` optical engine.
 */
internal fun LiquidGlassStyle.toEngineSpec(): LiquidGlassSpec {
    val base = enginePreset.spec
    val fallbackAlphaDark = when (enginePreset) {
        EngineGlassStyle.Dock -> 0.44f
        EngineGlassStyle.Orb -> 0.40f
        EngineGlassStyle.MiniPlayer -> 0.62f
        EngineGlassStyle.Menu -> 0.80f
    }
    val fallbackAlphaLight = when (enginePreset) {
        EngineGlassStyle.Dock -> 0.56f
        EngineGlassStyle.Orb -> 0.52f
        EngineGlassStyle.MiniPlayer -> 0.72f
        EngineGlassStyle.Menu -> 0.87f
    }
    val tintedFallbackDark = tintColor.copy(alpha = fallbackAlphaDark)
    val tintedFallbackLight = base.lightFallbackColor.copy(alpha = fallbackAlphaLight)
    return base.copy(
        blurDp = blurRadius.value,
        refractionPx = base.refractionPx,
        chromaticPx = base.chromaticPx,
        lensZoom = lensZoom,
        darkTintAlpha = tintOpacity.coerceIn(0.08f, 0.58f),
        lightTintAlpha = base.lightTintAlpha,
        elevationDp = shadowElevation.value,
        darkFallbackColor = tintedFallbackDark,
        lightFallbackColor = tintedFallbackLight,
        darkBaseColor = tintColor.copy(alpha = 1f),
        lightBaseColor = base.lightBaseColor,
        outerStrokeDp = base.outerStrokeDp,
        innerRimInsetDp = base.innerRimInsetDp,
        innerRimStrokeDp = base.innerRimStrokeDp,
        causticSaturationBoost = base.causticSaturationBoost,
        radialEdgeWarp = base.radialEdgeWarp,
    )
}

/**
 * Extracts a representative corner radius (in Dp) from common Compose [Shape] types so
 * `com.liquidglass.LiquidGlassSurface` hugs capsules, circles, and rounded popups accurately.
 */
internal fun extractCornerRadiusDp(
    shape: Shape,
    cornerRadiusHint: Dp?
): Dp {
    if (cornerRadiusHint != null) return cornerRadiusHint
    return when (shape) {
        CircleShape -> Dp(999f)
        is RoundedCornerShape -> Dp(32f)
        else -> Dp(28f)
    }
}

internal fun extractCornerRadiusHintPx(
    shape: Shape,
    size: Size,
    density: Density,
    cornerRadiusHint: Dp?
): Float {
    val maxR = minOf(size.width, size.height) * 0.5f
    if (maxR <= 0f) return 1f
    if (cornerRadiusHint != null) {
        return with(density) { cornerRadiusHint.toPx() }.coerceIn(1f, maxR)
    }
    return when (shape) {
        CircleShape -> maxR
        is RoundedCornerShape -> {
            val tl = shape.topStart.toPx(size, density)
            val tr = shape.topEnd.toPx(size, density)
            val bl = shape.bottomStart.toPx(size, density)
            val br = shape.bottomEnd.toPx(size, density)
            ((tl + tr + bl + br) * 0.25f).coerceIn(1f, maxR)
        }
        else -> maxR
    }
}
