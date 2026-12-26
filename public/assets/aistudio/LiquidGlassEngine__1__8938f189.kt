package com.liquidglass

import android.graphics.Color as AndroidColor
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.min

/*
 * =================================================================================================
 * STANDALONE REUSABLE LIQUID GLASS ENGINE FOR JETPACK COMPOSE (ZERO EXTERNAL THEME DEPENDENCIES)
 * =================================================================================================
 *
 * Faithfully reproduces Melo's Liquid Glass optical rendering across all Android versions:
 *  - Android 13+ (API 33+): Real GPU AGSL RuntimeShader with rounded-capsule/orb SDF refraction,
 *    convex bezel light bending, interior lens magnification, micro RGB chromatic dispersion,
 *    caustic saturation boost, dynamic luminance-adaptive hairline outline, and dual-directional
 *    Fresnel specular lighting chained over optional Gaussian frost blur.
 *  - Android 12 (API 31–32): Real GPU frosted RenderEffect blur + translucent veil + specular rims.
 *  - Android 7–11 (API 24–30): Clean translucent glass fill + razor-thin specular rims & shadow.
 *
 * Requirements:
 *  - Jetpack Compose UI 1.7+ (uses `rememberGraphicsLayer` / `GraphicsLayer` / `drawLayer`)
 *  - `minSdk` 24+, `compileSdk` 33+
 *
 * Quick Drop-In Usage:
 *
 *   @Composable
 *   fun MyScreen() {
 *       LiquidGlassHost(
 *           background = {
 *               // All scrolling lists, images, artwork, and content that should refract go here.
 *               // CRITICAL: Floating LiquidGlassSurface chrome MUST stay in `overlay`, NOT here,
 *               // to prevent recursive GraphicsLayer feedback loops.
 *               LazyColumn { ... }
 *           },
 *           overlay = {
 *               LiquidGlassSurface(
 *                   cornerRadius = 32.dp,
 *                   style = LiquidGlassStyle.Dock,
 *                   isDark = isSystemInDarkTheme(),
 *                   accentColor = Color(0xFF7C8CFF),
 *                   modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
 *               ) {
 *                   // Dock icons, mini player, pills, orbs, or menu items
 *               }
 *           },
 *       )
 *   }
 *
 * Or wire it into your existing layout manually using `LocalLiquidGlassScene` + `Modifier.liquidGlassScene(...)`.
 *
 * Note for moving/animating pop-up menus:
 *   Pass `explicitRootOffset = Offset(targetX, targetY)` so scale/morph animations don't drift
 *   the sampled backdrop coordinates while expanding from an anchor.
 * =================================================================================================
 */

/**
 * Shared GPU RenderNode snapshot of the scrolling scene underneath all floating chrome.
 *
 * CRITICAL: Any element reading [LocalLiquidGlassScene] MUST be placed outside the
 * recorded scene box to prevent recursive feedback loops.
 */
val LocalLiquidGlassScene = staticCompositionLocalOf<GraphicsLayer?> { null }

/**
 * Full optical property bag for a Liquid Glass surface.
 *
 * Can be constructed directly for custom surfaces, or derived from any [LiquidGlassStyle] preset.
 */
@Immutable
data class LiquidGlassSpec(
    /** Gaussian frost blur radius behind the refraction shader (in dp). */
    val blurDp: Float,
    /** Edge refraction pull strength bending scrolled colors inward toward the lip (in px). */
    val refractionPx: Float,
    /** Micro RGB chromatic dispersion offset strictly along the curved bezel lip (in px). */
    val chromaticPx: Float,
    /** Subtle interior optical lens magnification factor (0.0 = flat, 0.05 = convex droplet). */
    val lensZoom: Float,
    /** Base glass tint opacity in dark mode. */
    val darkTintAlpha: Float,
    /** Base glass tint opacity in light mode. */
    val lightTintAlpha: Float,
    /** Fraction of the half-minimum dimension defining the curved bezel width. */
    val bezelFraction: Float,
    /** Maximum curved bezel width cap (in px). */
    val maxBezelPx: Float,
    /** Surface drop shadow elevation (in dp). */
    val elevationDp: Float,
    /** Outer razor-thin variable-opacity specular outline thickness (in dp). */
    val outerStrokeDp: Float = 0.65f,
    /** Inner specular corner bevel rim inset (in dp). */
    val innerRimInsetDp: Float = 1.15f,
    /** Inner specular corner bevel rim thickness (in dp). */
    val innerRimStrokeDp: Float = 0.35f,
    /** Caustic saturation boost intensity along the refracted perimeter. */
    val causticSaturationBoost: Float = 0.36f,
    /** Additional radial/convex lens edge distortion factor. */
    val radialEdgeWarp: Float = 0.14f,
    /** Fallback translucent glass color when live GPU sampling is unavailable (dark mode). */
    val darkFallbackColor: Color = Color(0xFF14161F).copy(alpha = 0.44f),
    /** Fallback translucent glass color when live GPU sampling is unavailable (light mode). */
    val lightFallbackColor: Color = Color.White.copy(alpha = 0.56f),
    /** Drop shadow color for dark mode. */
    val darkShadowColor: Color = Color.Black.copy(alpha = 0.42f),
    /** Drop shadow color for light mode. */
    val lightShadowColor: Color = Color(0xFF1E2433).copy(alpha = 0.16f),
    /** Base glass body tint in dark mode (slightly blended with accentColor). */
    val darkBaseColor: Color = Color(0xFF0D0F17),
    /** Base glass body tint in light mode (slightly blended with accentColor). */
    val lightBaseColor: Color = Color(0xFFFAFCFF),
    /** API 31–32 extra veil alpha boost added on top of dark/light tintAlpha. */
    val api31ExtraVeilAlpha: Float = 0.14f,
)

/**
 * Exact optical presets tuned in Melo for each surface size and legibility requirement.
 */
enum class LiquidGlassStyle(val spec: LiquidGlassSpec) {
    /** Navigation bar capsule: crystal-clear liquid glass with a hint of frost and vivid refracted edges. */
    Dock(
        LiquidGlassSpec(
            blurDp = 3.8f,
            refractionPx = 28f,
            chromaticPx = 3.5f,
            lensZoom = 0.048f,
            darkTintAlpha = 0.15f,
            lightTintAlpha = 0.19f,
            bezelFraction = 0.62f,
            maxBezelPx = 34f,
            elevationDp = 12f,
            darkFallbackColor = Color(0xFF14161F).copy(alpha = 0.44f),
            lightFallbackColor = Color.White.copy(alpha = 0.56f),
        ),
    ),

    /** Circular floating orbs (Home, Search, Action): vivid droplet lensing with a touch of frost. */
    Orb(
        LiquidGlassSpec(
            blurDp = 3.0f,
            refractionPx = 32f,
            chromaticPx = 4.2f,
            lensZoom = 0.068f,
            darkTintAlpha = 0.12f,
            lightTintAlpha = 0.16f,
            bezelFraction = 0.76f,
            maxBezelPx = 38f,
            elevationDp = 13f,
            darkFallbackColor = Color(0xFF14161F).copy(alpha = 0.40f),
            lightFallbackColor = Color.White.copy(alpha = 0.52f),
        ),
    ),

    /** Mini player & status pills: lightly frosted refracted glass with balanced readability. */
    MiniPlayer(
        LiquidGlassSpec(
            blurDp = 6.0f,
            refractionPx = 24f,
            chromaticPx = 3.0f,
            lensZoom = 0.038f,
            darkTintAlpha = 0.22f,
            lightTintAlpha = 0.28f,
            bezelFraction = 0.54f,
            maxBezelPx = 30f,
            elevationDp = 14f,
            darkFallbackColor = Color(0xFF14161F).copy(alpha = 0.62f),
            lightFallbackColor = Color.White.copy(alpha = 0.72f),
        ),
    ),

    /** Pop-up menus: elevated frosted glass with gentle rim refraction for crisp menu text. */
    Menu(
        LiquidGlassSpec(
            blurDp = 16.0f,
            refractionPx = 16f,
            chromaticPx = 2.3f,
            lensZoom = 0.020f,
            darkTintAlpha = 0.43f,
            lightTintAlpha = 0.49f,
            bezelFraction = 0.34f,
            maxBezelPx = 26f,
            elevationDp = 20f,
            darkFallbackColor = Color(0xCC12141B),
            lightFallbackColor = Color(0xDEFFFFFF),
        ),
    );

    val blurDp: Float get() = spec.blurDp
    val refractionPx: Float get() = spec.refractionPx
    val chromaticPx: Float get() = spec.chromaticPx
    val lensZoom: Float get() = spec.lensZoom
    val darkTintAlpha: Float get() = spec.darkTintAlpha
    val lightTintAlpha: Float get() = spec.lightTintAlpha
    val bezelFraction: Float get() = spec.bezelFraction
    val maxBezelPx: Float get() = spec.maxBezelPx
    val elevationDp: Float get() = spec.elevationDp
}

/**
 * Convenience container that records [background] into a GPU [GraphicsLayer] and provides it via
 * [LocalLiquidGlassScene] to floating [LiquidGlassSurface] chrome placed inside [overlay].
 */
@Composable
fun LiquidGlassHost(
    modifier: Modifier = Modifier,
    recordScene: Boolean = true,
    background: @Composable BoxScope.() -> Unit,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val sceneLayer = rememberGraphicsLayer()
    CompositionLocalProvider(LocalLiquidGlassScene provides sceneLayer) {
        Box(modifier = modifier) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidGlassScene(sceneLayer = sceneLayer, enabled = recordScene),
                content = background,
            )
            overlay()
        }
    }
}

/**
 * Records the drawing commands of a background container into [sceneLayer] so floating
 * [LiquidGlassSurface] siblings can sample, blur, and refract it live on the GPU.
 */
fun Modifier.liquidGlassScene(
    sceneLayer: GraphicsLayer,
    enabled: Boolean = true,
): Modifier = drawWithContent {
    if (enabled) {
        sceneLayer.record {
            this@drawWithContent.drawContent()
        }
        drawLayer(sceneLayer)
    } else {
        drawContent()
    }
}

/**
 * AGSL fragment shader executed on the GPU via RenderEffect.createRuntimeShaderEffect.
 *
 * Implements:
 * - Exact rounded-capsule / orb SDF distance & analytic surface normal
 * - Convex curved glass bezel refraction (pulling scrolled colors inward toward edges)
 * - Subtle interior optical lens magnification + radial edge distortion
 * - Micro RGB chromatic dispersion along the curved lip
 * - Dynamic background luminance sampling for adaptive hairline outline
 * - Dual-directional Fresnel specular lighting & caustic saturation boost
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float cornerRadius;
uniform float refractionStrength;
uniform float chromaticOffset;
uniform float lensZoom;
uniform float radialEdgeWarp;
uniform float causticBoost;
uniform float bezelFraction;
uniform float maxBezelPx;
uniform float tintAlpha;
uniform float isDark;
uniform float3 accentTint;
uniform float3 darkBaseColor;
uniform float3 lightBaseColor;

half4 main(float2 fragCoord) {
    float2 halfSize = resolution * 0.5;
    float2 p = fragCoord - halfSize;
    float minHalf = min(halfSize.x, halfSize.y);
    float r = clamp(cornerRadius, 1.0, minHalf);

    // Rounded-box SDF (< 0 inside glass)
    float2 q = abs(p) - halfSize + float2(r);
    float2 outsideQ = max(q, float2(0.0));
    float outsideLen = length(outsideQ);
    float dist = outsideLen + min(max(q.x, q.y), 0.0) - r;

    // Analytic outward unit normal
    float2 signP = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 n;
    if (outsideLen > 0.0001) {
        n = (outsideQ / outsideLen) * signP;
    } else {
        n = (q.x > q.y) ? float2(signP.x, 0.0) : float2(0.0, signP.y);
    }

    // Smooth convex glass bezel profile (0 deep interior -> 1 at outer glass lip)
    float bezelW = min(maxBezelPx, max(minHalf * bezelFraction, 8.0));
    float edgeT = clamp(1.0 + dist / bezelW, 0.0, 1.0);
    float rimCurve = pow(edgeT, 2.35);

    // Liquid edge refraction + radial/convex lens warp (bends light cleanly toward edges)
    float2 maxCoord = max(resolution - float2(1.0), float2(1.0));
    float2 normCenter = p / max(halfSize, float2(1.0));
    float radialDist = clamp(length(normCenter), 0.0, 1.414);
    float warpScale = 1.0 - lensZoom * (1.0 - edgeT * 0.45) - (rimCurve * radialEdgeWarp * radialDist);
    float2 lensPos = halfSize + p * max(warpScale, 0.68);
    float2 pull = n * (rimCurve * refractionStrength);
    float2 baseUv = clamp(lensPos - pull, float2(0.0), maxCoord);

    // Crisp micro chromatic dispersion strictly in the refractive rim
    float2 disp = n * (rimCurve * chromaticOffset);
    half rCh = content.eval(clamp(baseUv - disp, float2(0.0), maxCoord)).r;
    half gCh = content.eval(baseUv).g;
    half bCh = content.eval(clamp(baseUv + disp, float2(0.0), maxCoord)).b;
    float3 col = float3(float(rCh), float(gCh), float(bCh));

    // Dynamic background luminance sampling for adaptive outline (zero milky frost halo)
    float lum = dot(col, float3(0.299, 0.587, 0.114));

    // Rich caustic color saturation boost along the refracted edge
    float satBoost = 1.0 + rimCurve * causticBoost;
    col = clamp(mix(float3(lum), col, satBoost), 0.0, 1.0);

    // Ultra-clear glass body veil so refracted scrolled colors stay crisp & vivid
    float3 glassBase = mix(lightBaseColor, darkBaseColor, isDark);
    glassBase = mix(glassBase, accentTint, isDark > 0.5 ? 0.10 : 0.06);
    float adaptiveTint = clamp(tintAlpha + (isDark > 0.5 ? lum * 0.04 : (1.0 - lum) * 0.03), 0.0, 0.65);
    col = mix(col, glassBase, adaptiveTint);

    // Razor-clean directional specular edge lighting (NO wide milky halo wash)
    float l1 = clamp(dot(n, float2(-0.62, -0.78)), 0.0, 1.0);
    float l2 = clamp(dot(n, float2(0.58, 0.81)), 0.0, 1.0);
    float topGlint = pow(1.0 - clamp((fragCoord.y / max(resolution.y, 1.0)), 0.0, 1.0), 4.0);

    // Tight hairline glass outline adapting dynamically to background luminance
    float outlineMask = smoothstep(-1.55, -0.08, dist);
    float thinLine = smoothstep(-0.88, -0.03, dist);
    float adaptiveRimStrength = isDark > 0.5
        ? mix(0.70, 0.36, lum)
        : mix(0.84, 0.44, lum);
    // Variable-opacity specular contrast: crisp bright peaks at lit corners, clear dip along flanks
    float directionalWeight = 0.06 + 0.94 * pow(l1, 2.2) + 0.54 * pow(l2, 2.4);

    float3 rimColor = mix(float3(1.0), mix(float3(1.0), accentTint * 1.24 + float3(0.24), 0.36), l2);
    // Subtle specular glint only near the very top and razor-thin outer perimeter
    col += rimColor * (topGlint * (isDark > 0.5 ? 0.025 : 0.055));
    col = mix(col, rimColor, clamp(outlineMask * 0.08 * directionalWeight * adaptiveRimStrength, 0.0, 0.20));
    col += rimColor * (thinLine * directionalWeight * adaptiveRimStrength * (isDark > 0.5 ? 0.40 : 0.44));

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidGlassRenderEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    blurPx: Float,
    isDark: Boolean,
    accentColor: Color,
    spec: LiquidGlassSpec,
): RenderEffect? {
    if (widthPx < 2f || heightPx < 2f) return null
    return runCatching {
        val accentArgb = accentColor.toArgb()
        val darkBaseArgb = spec.darkBaseColor.toArgb()
        val lightBaseArgb = spec.lightBaseColor.toArgb()

        shader.setFloatUniform("resolution", widthPx, heightPx)
        shader.setFloatUniform("cornerRadius", cornerRadiusPx.coerceAtLeast(1f))
        shader.setFloatUniform("refractionStrength", spec.refractionPx)
        shader.setFloatUniform("chromaticOffset", spec.chromaticPx)
        shader.setFloatUniform("lensZoom", spec.lensZoom)
        shader.setFloatUniform("radialEdgeWarp", spec.radialEdgeWarp)
        shader.setFloatUniform("causticBoost", spec.causticSaturationBoost)
        shader.setFloatUniform("bezelFraction", spec.bezelFraction)
        shader.setFloatUniform("maxBezelPx", spec.maxBezelPx)
        shader.setFloatUniform(
            "tintAlpha",
            if (isDark) spec.darkTintAlpha else spec.lightTintAlpha,
        )
        shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
        shader.setFloatUniform(
            "accentTint",
            AndroidColor.red(accentArgb) / 255f,
            AndroidColor.green(accentArgb) / 255f,
            AndroidColor.blue(accentArgb) / 255f,
        )
        shader.setFloatUniform(
            "darkBaseColor",
            AndroidColor.red(darkBaseArgb) / 255f,
            AndroidColor.green(darkBaseArgb) / 255f,
            AndroidColor.blue(darkBaseArgb) / 255f,
        )
        shader.setFloatUniform(
            "lightBaseColor",
            AndroidColor.red(lightBaseArgb) / 255f,
            AndroidColor.green(lightBaseArgb) / 255f,
            AndroidColor.blue(lightBaseArgb) / 255f,
        )
        val refract = RenderEffect.createRuntimeShaderEffect(shader, "content")
        if (blurPx > 0.5f) {
            val blur = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
            RenderEffect.createChainEffect(refract, blur)
        } else {
            refract
        }
    }.getOrNull()
}

/**
 * Reusable Liquid Glass container driven by a preset [LiquidGlassStyle].
 */
@Composable
fun LiquidGlassSurface(
    cornerRadius: Dp,
    style: LiquidGlassStyle,
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    accentColor: Color = Color(0xFF7C8CFF),
    explicitRootOffset: Offset? = null,
    sceneLayer: GraphicsLayer? = LocalLiquidGlassScene.current,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(
        cornerRadius = cornerRadius,
        spec = style.spec,
        modifier = modifier,
        isDark = isDark,
        accentColor = accentColor,
        explicitRootOffset = explicitRootOffset,
        sceneLayer = sceneLayer,
        content = content,
    )
}

/**
 * Reusable Liquid Glass container driven by a custom [LiquidGlassSpec].
 *
 * Uses zero pixel readback, quantized dimension buckets, draw-phase root offset sampling,
 * and memoized native RenderEffects for crisp, lightweight 60/120fps scrolling.
 */
@Composable
fun LiquidGlassSurface(
    cornerRadius: Dp,
    spec: LiquidGlassSpec,
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    accentColor: Color = Color(0xFF7C8CFF),
    explicitRootOffset: Offset? = null,
    sceneLayer: GraphicsLayer? = LocalLiquidGlassScene.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val measuredOffsetState = remember { mutableStateOf(Offset.Zero) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }

    val widthPx = measuredSize.width.toFloat()
    val heightPx = measuredSize.height.toFloat()
    // Quantize dynamic resize dimensions to 4px buckets to avoid rebuilding native
    // RenderEffect chains on every single frame during spring morphs.
    val effectW = ((widthPx + 2f) / 4f).toInt() * 4f
    val effectH = ((heightPx + 2f) / 4f).toInt() * 4f
    val cornerPx = with(density) { cornerRadius.toPx() }
    val effectCornerPx = (((cornerPx + 1f) / 2f).toInt() * 2f).coerceAtLeast(1f)
    val blurPx = with(density) { spec.blurDp.dp.toPx() }.coerceAtMost(48f)
    val accentArgb = accentColor.toArgb()

    // Allocate RuntimeShader once per surface node (zero GC churn on scroll frames)
    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val cachedRenderEffect = remember(
        effectW,
        effectH,
        effectCornerPx,
        blurPx,
        isDark,
        accentArgb,
        spec,
        runtimeShader,
    ) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null -> {
                createLiquidGlassRenderEffect(
                    shader = runtimeShader,
                    widthPx = if (effectW >= 2f) effectW else widthPx,
                    heightPx = if (effectH >= 2f) effectH else heightPx,
                    cornerRadiusPx = effectCornerPx,
                    blurPx = blurPx,
                    isDark = isDark,
                    accentColor = accentColor,
                    spec = spec,
                )?.asComposeRenderEffect()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f -> {
                runCatching {
                    RenderEffect.createBlurEffect(
                        blurPx,
                        blurPx,
                        Shader.TileMode.CLAMP,
                    ).asComposeRenderEffect()
                }.getOrNull()
            }
            else -> null
        }
    }

    val canSampleLive = sceneLayer != null && cachedRenderEffect != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasAgsl = canSampleLive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        runtimeShader != null

    val fallbackBgTint = if (isDark) spec.darkFallbackColor else spec.lightFallbackColor
    val shadowColor = if (isDark) spec.darkShadowColor else spec.lightShadowColor

    val api31VeilTint = remember(isDark, spec) {
        val alpha = (if (isDark) spec.darkTintAlpha else spec.lightTintAlpha) + spec.api31ExtraVeilAlpha
        if (isDark) Color(0xFF11131A).copy(alpha = alpha.coerceIn(0f, 1f))
        else Color(0xFFFCFDFF).copy(alpha = alpha.coerceIn(0f, 1f))
    }

    val strokePeakTop = remember(isDark) { if (isDark) Color.White.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.98f) }
    val strokeSoftTop = remember(isDark) { if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.38f) }
    val strokeClearMid = remember(isDark) { if (isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.10f) }
    val strokeSoftBot = remember(isDark, accentArgb) { if (isDark) accentColor.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.28f) }
    val strokePeakBot = remember(isDark, accentArgb) { if (isDark) accentColor.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.84f) }

    val outerHairlineBrush = remember(strokePeakTop, strokeSoftTop, strokeClearMid, strokeSoftBot, strokePeakBot) {
        Brush.linearGradient(
            0.0f to strokePeakTop,
            0.18f to strokeSoftTop,
            0.46f to strokeClearMid,
            0.62f to strokeClearMid,
            0.84f to strokeSoftBot,
            1.0f to strokePeakBot,
        )
    }
    val innerSpecularRimBrush = remember(isDark, accentArgb) {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = if (isDark) 0.22f else 0.44f),
            0.22f to Color.Transparent,
            0.76f to Color.Transparent,
            1.0f to if (isDark) accentColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.26f),
        )
    }
    val innerSpecularTop = remember(isDark) { if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.14f) }
    val innerSpecularBot = remember(isDark, accentArgb) { if (isDark) accentColor.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.04f) }
    val innerSheenBrush = remember(innerSpecularTop, innerSpecularBot) {
        Brush.verticalGradient(
            0.0f to innerSpecularTop,
            0.18f to Color.Transparent,
            0.88f to Color.Transparent,
            1.0f to innerSpecularBot,
        )
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                if (explicitRootOffset == null) {
                    val pos = coords.positionInRoot()
                    val prev = measuredOffsetState.value
                    val dx = pos.x - prev.x
                    val dy = pos.y - prev.y
                    if (dx * dx + dy * dy > 0.25f) {
                        measuredOffsetState.value = pos
                    }
                }
                val newSize = coords.size
                if (abs(newSize.width - measuredSize.width) >= 2 ||
                    abs(newSize.height - measuredSize.height) >= 2 ||
                    measuredSize == IntSize.Zero
                ) {
                    measuredSize = newSize
                }
            }
            .shadow(
                elevation = spec.elevationDp.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape),
    ) {
        // 1. Live GPU-refracted / blurred backdrop layer (strictly clipped inside capsule/orb)
        if (canSampleLive && sceneLayer != null) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = cachedRenderEffect
                    },
            ) {
                // Read offset purely in draw phase so moving pills/orbs never trigger recomposition
                val rootOffset = explicitRootOffset ?: measuredOffsetState.value
                translate(left = -rootOffset.x, top = -rootOffset.y) {
                    drawLayer(sceneLayer)
                }
            }
            // Only apply an extra Compose veil on API 31–32 (AGSL already handles tint + refraction)
            if (!hasAgsl) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(api31VeilTint),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(fallbackBgTint),
            )
        }

        // 2. Ultra-thin crisp variable-opacity specular glass outlines (zero milky frost halo)
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val r = min(cornerRadius.toPx(), min(w, h) / 2f)

            // Whisper-thin top glint only (no milky band across edges)
            drawRect(brush = innerSheenBrush)

            // Razor-thin outer variable-opacity specular outline (default 0.65.dp)
            val thinW = spec.outerStrokeDp.dp.toPx()
            drawRoundRect(
                brush = outerHairlineBrush,
                topLeft = Offset(thinW / 2f, thinW / 2f),
                size = Size((w - thinW).coerceAtLeast(1f), (h - thinW).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = thinW),
            )

            // Delicate inner specular corner bevel rim (default 0.35.dp) fading cleanly to zero along sides
            val inset = spec.innerRimInsetDp.dp.toPx()
            val innerW = spec.innerRimStrokeDp.dp.toPx()
            drawRoundRect(
                brush = innerSpecularRimBrush,
                topLeft = Offset(inset, inset),
                size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius((r - inset).coerceAtLeast(1f), (r - inset).coerceAtLeast(1f)),
                style = Stroke(width = innerW),
            )
        }

        // 3. Foreground content
        content()
    }
}
