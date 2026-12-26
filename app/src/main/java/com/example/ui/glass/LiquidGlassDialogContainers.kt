package com.example.ui.glass

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.graphics.ColorUtils
import com.liquidglass.LiquidGlassSpec
import com.liquidglass.LiquidGlassStyle as EngineGlassStyle
import com.liquidglass.LiquidGlassSurface as EngineLiquidGlassSurface
import com.liquidglass.LocalLiquidGlassScene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Presentation style for in-window Liquid Glass modal overlays with elastic rubber-band morphing.
 */
enum class LiquidGlassMorphAnchor {
    /** Centered floating modal dialog (Lyrics, File Info, Delete, Create Playlist, Styles, etc.). */
    Center,
    /** Bottom-anchored floating glass sheet/menu (Track Actions, Speed & Tempo, Playlist Menu). */
    Bottom
}

/**
 * Shared spring presets for liquid elastic (rubber-banding) popup morph animations.
 */
object LiquidGlassMotion {
    val ElasticEnterSpring = spring<Float>(
        dampingRatio = 0.58f,
        stiffness = 285f
    )
    val ElasticTravelSpring = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = 280f
    )
    val ElasticScaleXSpring = spring<Float>(
        dampingRatio = 0.52f,
        stiffness = 275f
    )
    val ElasticScaleYSpring = spring<Float>(
        dampingRatio = 0.48f,
        stiffness = 240f
    )
    val RubberBandSettleSpring = spring<Float>(
        dampingRatio = 0.56f,
        stiffness = 320f
    )
    val ElasticExitTween = tween<Float>(
        durationMillis = 200,
        easing = FastOutSlowInEasing
    )
}

/**
 * Lightweight main-thread tracker recording the latest tap coordinate in Activity root pixels
 * so any popup window can morph and grow directly out of the user's touch position.
 */
@Stable
class LiquidGlassTouchOriginState {
    var lastTouchOffset: Offset? = null
        private set
    var rootSize: IntSize = IntSize.Zero
        private set

    fun recordTouch(offsetInRoot: Offset) {
        lastTouchOffset = offsetInRoot
    }

    fun updateRootSize(size: IntSize) {
        rootSize = size
    }
}

val LocalLiquidGlassTouchOrigin = compositionLocalOf<LiquidGlassTouchOriginState?> { null }

/**
 * Applies logarithmic upward rubber-band tension when dragging past resting edge.
 */
fun rubberBandDragOffset(rawOffsetPx: Float, tension: Float = 2.1f): Float {
    return if (rawOffsetPx >= 0f) {
        rawOffsetPx
    } else {
        -sqrt(abs(rawOffsetPx)) * tension
    }
}

private val ClearLiquidGlassNeutralBase = Color(0xFF10131A)
private val ClearLiquidGlassLightBase = Color(0xFFF3F6FC)
private val ClearLiquidGlassRimAccent = Color(0xFFEAF0FA)
private val ClearLiquidGlassDarkRimAccent = Color(0xFF1B2332)

/**
 * Adaptive foreground & surface contrast tokens for Liquid Glass popup menus and dialogs.
 * Mirrors Apple iOS Liquid Glass behavior: when content behind a glass popup is white or
 * near-white, the popup automatically shifts into crisp dark-ink contrast mode over a
 * luminous frosted glass veil to maximize legibility, depth, and visibility.
 */
@Immutable
data class LiquidGlassPopupContrast(
    val isDarkContent: Boolean,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val subtleSurface: Color,
    val subtleBorder: Color,
    val handleBar: Color,
    val divider: Color,
    val rimAccent: Color,
    val iconButtonBg: Color,
    val closeIconTint: Color
) {
    /**
     * Resolves an accent color so it maintains strong readability on bright frosted glass.
     */
    fun readableAccent(accent: Color): Color {
        if (!isDarkContent) return accent
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent.toArgb(), hsl)
        if (hsl[2] > 0.44f) {
            hsl[2] = 0.36f
            hsl[1] = (hsl[1] * 1.15f).coerceAtMost(0.95f)
            return Color(ColorUtils.HSLToColor(hsl))
        }
        return accent
    }

    companion object {
        val LightInk = LiquidGlassPopupContrast(
            isDarkContent = false,
            primaryText = Color.White,
            secondaryText = Color.White.copy(alpha = 0.72f),
            mutedText = Color.White.copy(alpha = 0.52f),
            subtleSurface = Color.White.copy(alpha = 0.085f),
            subtleBorder = Color.White.copy(alpha = 0.14f),
            handleBar = Color.White.copy(alpha = 0.36f),
            divider = Color.White.copy(alpha = 0.10f),
            rimAccent = ClearLiquidGlassRimAccent,
            iconButtonBg = Color.White.copy(alpha = 0.11f),
            closeIconTint = Color.White.copy(alpha = 0.82f)
        )

        val DarkInk = LiquidGlassPopupContrast(
            isDarkContent = true,
            primaryText = Color(0xFF0E1218),
            secondaryText = Color(0xFF1A2230).copy(alpha = 0.74f),
            mutedText = Color(0xFF1A2230).copy(alpha = 0.56f),
            subtleSurface = Color(0xFF0E131D).copy(alpha = 0.075f),
            subtleBorder = Color(0xFF0E131D).copy(alpha = 0.16f),
            handleBar = Color(0xFF0E131D).copy(alpha = 0.28f),
            divider = Color(0xFF0E131D).copy(alpha = 0.13f),
            rimAccent = ClearLiquidGlassDarkRimAccent,
            iconButtonBg = Color(0xFF0E131D).copy(alpha = 0.09f),
            closeIconTint = Color(0xFF0E1218).copy(alpha = 0.80f)
        )
    }
}

val LocalLiquidGlassPopupContrast = compositionLocalOf { LiquidGlassPopupContrast.LightInk }

/**
 * Samples a sparse 6x6 grid of pixels from [sceneLayer] within [boundsInRoot] (or center region)
 * off the main thread. Detects bright/white backdrops reliably without per-frame overhead.
 */
suspend fun sampleSceneBackdropLuminance(
    sceneLayer: GraphicsLayer?,
    boundsInRoot: Rect?
): Float? {
    if (sceneLayer == null) return null
    val imageBitmap = runCatching { sceneLayer.toImageBitmap() }.getOrNull() ?: return null
    return withContext(Dispatchers.Default) {
        var tempSoftware: Bitmap? = null
        try {
            val rawBmp = imageBitmap.asAndroidBitmap()
            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && rawBmp.config == Bitmap.Config.HARDWARE) {
                rawBmp.copy(Bitmap.Config.ARGB_8888, false)?.also { tempSoftware = it } ?: return@withContext null
            } else {
                rawBmp
            }
            val w = bmp.width
            val h = bmp.height
            if (w <= 0 || h <= 0) return@withContext null

            val left = boundsInRoot?.left?.toInt()?.coerceIn(0, w - 1) ?: (w * 0.14f).toInt()
            val top = boundsInRoot?.top?.toInt()?.coerceIn(0, h - 1) ?: (h * 0.20f).toInt()
            val right = boundsInRoot?.right?.toInt()?.coerceIn(left + 1, w) ?: (w * 0.86f).toInt()
            val bottom = boundsInRoot?.bottom?.toInt()?.coerceIn(top + 1, h) ?: (h * 0.80f).toInt()

            val spanW = (right - left).coerceAtLeast(1)
            val spanH = (bottom - top).coerceAtLeast(1)
            val grid = 6

            var lumSum = 0f
            var brightCount = 0
            var total = 0
            for (gy in 0 until grid) {
                val py = top + ((gy + 0.5f) / grid * spanH).toInt().coerceIn(0, spanH - 1)
                for (gx in 0 until grid) {
                    val px = left + ((gx + 0.5f) / grid * spanW).toInt().coerceIn(0, spanW - 1)
                    val pixel = bmp.getPixel(px, py)
                    val a = android.graphics.Color.alpha(pixel) / 255f
                    val r = android.graphics.Color.red(pixel) / 255f
                    val g = android.graphics.Color.green(pixel) / 255f
                    val b = android.graphics.Color.blue(pixel) / 255f
                    val lum = (0.299f * r + 0.587f * g + 0.114f * b) * a
                    lumSum += lum
                    if (lum >= 0.72f) brightCount++
                    total++
                }
            }
            if (total == 0) return@withContext null
            val avgLum = lumSum / total
            val brightRatio = brightCount.toFloat() / total
            if (brightRatio >= 0.50f) maxOf(avgLum, 0.74f) else avgLum
        } catch (_: Throwable) {
            null
        } finally {
            tempSoftware?.recycle()
        }
    }
}

/**
 * Computes and caches an intelligent adaptive contrast state for a Liquid Glass popup window.
 * Automatically flips to [LiquidGlassPopupContrast.DarkInk] when white or near-white content
 * sits behind the popup, using hysteresis to avoid flicker near threshold boundaries.
 */
@Composable
fun rememberAdaptiveLiquidGlassContrast(
    isGlass: Boolean,
    sceneLayer: GraphicsLayer?,
    boundsInRoot: Rect?,
    backdropLuminanceHint: Float? = null,
    sampleTrigger: Any? = Unit
): LiquidGlassPopupContrast {
    val fallbackBgLum = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.background.toArgb()).toFloat()
    val seedLum = backdropLuminanceHint ?: fallbackBgLum
    var useDarkContent by remember(isGlass, seedLum) {
        mutableStateOf(isGlass && seedLum >= 0.56f)
    }

    val boundsKey = boundsInRoot?.let {
        // Bucket bounds to 24px grid so minor spring morph frames don't trigger redundant sampling
        val l = (it.left / 24f).toInt()
        val t = (it.top / 24f).toInt()
        val r = (it.right / 24f).toInt()
        val b = (it.bottom / 24f).toInt()
        "$l,$t,$r,$b"
    }

    LaunchedEffect(isGlass, sceneLayer, boundsKey, sampleTrigger) {
        if (!isGlass) {
            useDarkContent = false
            return@LaunchedEffect
        }
        val sampled = sampleSceneBackdropLuminance(sceneLayer, boundsInRoot)
        if (sampled != null) {
            // Hysteresis: enter dark-ink mode at >= 0.58, exit at < 0.48
            useDarkContent = if (useDarkContent) sampled >= 0.48f else sampled >= 0.58f
        } else if (backdropLuminanceHint != null) {
            useDarkContent = backdropLuminanceHint >= 0.56f
        }
    }

    return if (useDarkContent) LiquidGlassPopupContrast.DarkInk else LiquidGlassPopupContrast.LightInk
}

/**
 * Builds a crystal-clear optical [LiquidGlassSpec] for floating windows & popups using the
 * `com.liquidglass` GPU AGSL refraction engine. Intentionally avoids Material You artwork
 * tinting so liquid glass remains genuinely clear while enabled.
 */
fun trueLiquidGlassWindowSpec(
    tintColor: Color? = null,
    isSheet: Boolean = false
): LiquidGlassSpec {
    val base = EngineGlassStyle.Menu.spec
    return base.copy(
        blurDp = if (isSheet) 11f else 13f,
        refractionPx = if (isSheet) 28f else 26f,
        chromaticPx = if (isSheet) 3.4f else 3.0f,
        lensZoom = if (isSheet) 0.036f else 0.030f,
        radialEdgeWarp = 0.17f,
        causticSaturationBoost = 0.46f,
        darkTintAlpha = if (isSheet) 0.18f else 0.22f,
        darkBaseColor = ClearLiquidGlassNeutralBase,
        darkFallbackColor = ClearLiquidGlassNeutralBase.copy(alpha = 0.56f),
        lightTintAlpha = if (isSheet) 0.44f else 0.50f,
        lightBaseColor = ClearLiquidGlassLightBase,
        lightFallbackColor = ClearLiquidGlassLightBase.copy(alpha = 0.80f),
        bezelFraction = 0.42f,
        maxBezelPx = 32f,
        outerStrokeDp = 0.72f,
        innerRimInsetDp = 1.15f,
        innerRimStrokeDp = 0.40f,
        elevationDp = 24f,
        api31ExtraVeilAlpha = 0.08f
    )
}

internal class LiquidGlassOverlayEntry(
    val id: Any,
    val content: @Composable () -> Unit
)

/**
 * Host state mounted at the Activity root OUTSIDE all [LiquidGlassBackdropSource] boxes.
 * Rendering popups inside this host guarantees:
 * 1. Exact Activity-root coordinate alignment for live GPU AGSL refraction (`positionInRoot()`).
 * 2. Zero recursive `GraphicsLayer` feedback loops when opened from `NowPlayingSheet` or `LibraryScreen`.
 * 3. Smooth elastic morph transitions in the same hardware RenderNode without OS window flicker.
 */
@Stable
class LiquidGlassDialogHostState {
    internal val entries = mutableStateListOf<LiquidGlassOverlayEntry>()

    internal fun setEntry(id: Any, content: @Composable () -> Unit) {
        val idx = entries.indexOfFirst { it.id == id }
        val entry = LiquidGlassOverlayEntry(id, content)
        if (idx >= 0) {
            entries[idx] = entry
        } else {
            entries.add(entry)
        }
    }

    internal fun removeEntry(id: Any) {
        entries.removeAll { it.id == id }
    }

    fun hasActiveOverlays(): Boolean = entries.isNotEmpty()
}

val LocalLiquidGlassDialogHost = compositionLocalOf<LiquidGlassDialogHostState?> { null }

@Composable
fun rememberLiquidGlassDialogHostState(): LiquidGlassDialogHostState = remember {
    LiquidGlassDialogHostState()
}

/**
 * Renders any active in-window Liquid Glass overlays above the main content and dock.
 * MUST be placed outside every [LiquidGlassBackdropSource] and inside a
 * `CompositionLocalProvider(LocalLiquidGlassScene provides activeScene)`.
 */
@Composable
fun LiquidGlassDialogHostLayer(
    state: LiquidGlassDialogHostState,
    modifier: Modifier = Modifier
) {
    if (state.entries.isNotEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .zIndex(120f)
        ) {
            // Only the topmost entry is shown visually to guarantee no popup stacks on top of another popup
            val topEntry = state.entries.last()
            androidx.compose.runtime.key(topEntry.id) {
                topEntry.content()
            }
        }
    }
}

/**
 * Universal elastic (rubber-banding) true Liquid Glass overlay window.
 *
 * When mounted inside an Activity that provides [LocalLiquidGlassDialogHost], renders directly
 * inside the root overlay layer so `com.liquidglass.LiquidGlassSurface` samples the real live
 * scrolling scene with exact coordinates and zero recursive feedback.
 * Gracefully falls back to a Compose [Dialog] in isolated tests/previews without a host.
 */
@Composable
fun LiquidGlassModalOverlay(
    onDismissRequest: () -> Unit,
    anchor: LiquidGlassMorphAnchor = LiquidGlassMorphAnchor.Center,
    cornerRadius: Dp = 28.dp,
    tintColor: Color? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    fallbackContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    fallbackBorderColor: Color = Color.White.copy(alpha = 0.14f),
    fallbackBrush: Brush? = null,
    enableSwipeDismiss: Boolean = (anchor == LiquidGlassMorphAnchor.Bottom),
    scrimAlpha: Float = 0.44f,
    backdropLuminanceHint: Float? = null,
    cardModifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable BoxScope.(requestDismiss: () -> Unit) -> Unit
) {
    val host = LocalLiquidGlassDialogHost.current
    val isGlass = LocalLiquidGlassEnabled.current
    val overlayKey = remember { Any() }

    val touchOriginState = LocalLiquidGlassTouchOrigin.current
    val capturedTouchOrigin = remember(overlayKey) { touchOriginState?.lastTouchOffset }

    val overlayContent: @Composable () -> Unit = {
        val scope = rememberCoroutineScope()
        val enterProgress = remember { Animatable(0f) }
        val travelProgress = remember { Animatable(0f) }
        val alphaAnim = remember { Animatable(0f) }
        val scaleXAnim = remember { Animatable(0.20f) }
        val scaleYAnim = remember { Animatable(0.14f) }
        val dragOffsetY = remember { Animatable(0f) }
        val isDismissing = remember { mutableStateOf(false) }

        val activeScene = LocalLiquidGlassScene.current
        var restBounds by remember { mutableStateOf<Rect?>(null) }
        val canLaunch = restBounds != null || capturedTouchOrigin == null
        var hasLaunched by remember { mutableStateOf(false) }

        LaunchedEffect(canLaunch) {
            if (!canLaunch || hasLaunched) return@LaunchedEffect
            hasLaunched = true
            launch {
                enterProgress.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
            }
            launch {
                alphaAnim.animateTo(1f, tween(durationMillis = 125, easing = FastOutSlowInEasing))
            }
            launch {
                travelProgress.animateTo(1f, LiquidGlassMotion.ElasticTravelSpring)
            }
            launch {
                scaleXAnim.animateTo(1f, LiquidGlassMotion.ElasticScaleXSpring)
            }
            launch {
                scaleYAnim.animateTo(1f, LiquidGlassMotion.ElasticScaleYSpring)
            }
        }

        val requestDismiss: () -> Unit = {
            if (!isDismissing.value) {
                isDismissing.value = true
                scope.launch {
                    launch { enterProgress.animateTo(0f, LiquidGlassMotion.ElasticExitTween) }
                    launch { alphaAnim.animateTo(0f, tween(durationMillis = 175, easing = FastOutSlowInEasing)) }
                    launch { travelProgress.animateTo(0.12f, LiquidGlassMotion.ElasticExitTween) }
                    launch { scaleXAnim.animateTo(0.24f, LiquidGlassMotion.ElasticExitTween) }
                    scaleYAnim.animateTo(0.18f, LiquidGlassMotion.ElasticExitTween)
                    onDismissRequest()
                }
            }
        }

        BackHandler(onBack = requestDismiss)

        val glassContrast = rememberAdaptiveLiquidGlassContrast(
            isGlass = isGlass,
            sceneLayer = activeScene,
            boundsInRoot = restBounds,
            backdropLuminanceHint = backdropLuminanceHint
        )
        val effectiveScrimAlpha by animateFloatAsState(
            targetValue = if (isGlass && glassContrast.isDarkContent) {
                (scrimAlpha * 0.22f).coerceAtMost(0.12f)
            } else {
                scrimAlpha
            },
            animationSpec = tween(durationMillis = 220),
            label = "glassAdaptiveScrim"
        )
        val animatedScrimColor by animateColorAsState(
            targetValue = if (isGlass && glassContrast.isDarkContent) Color(0xFF0E131D) else Color.Black,
            animationSpec = tween(durationMillis = 220),
            label = "glassAdaptiveScrimColor"
        )
        val glassSpec = remember(anchor) {
            trueLiquidGlassWindowSpec(
                tintColor = null,
                isSheet = (anchor == LiquidGlassMorphAnchor.Bottom)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Backdrop dim scrim linked smoothly to elastic open/close progress and adaptive contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(animatedScrimColor.copy(alpha = effectiveScrimAlpha * enterProgress.value.coerceIn(0f, 1f)))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = requestDismiss
                    )
            )

            val containerAlign = if (anchor == LiquidGlassMorphAnchor.Bottom) {
                Alignment.BottomCenter
            } else {
                Alignment.Center
            }

            val outerPadding = if (anchor == LiquidGlassMorphAnchor.Bottom) {
                Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
            } else {
                Modifier.padding(horizontal = 8.dp, vertical = 14.dp)
            }

            val dragModifier = if (enableSwipeDismiss) {
                Modifier.pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffsetY.value > 160f) {
                                requestDismiss()
                            } else {
                                scope.launch {
                                    dragOffsetY.animateTo(0f, LiquidGlassMotion.RubberBandSettleSpring)
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragOffsetY.animateTo(0f, LiquidGlassMotion.RubberBandSettleSpring)
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = dragOffsetY.value + dragAmount
                                dragOffsetY.snapTo(next.coerceIn(-480f, 900f))
                            }
                        }
                    )
                }
            } else {
                Modifier
            }

            // Untransformed layout anchor captures exact resting bounds with zero transform feedback loop
            Box(
                modifier = Modifier
                    .align(containerAlign)
                    .then(outerPadding)
                    .then(cardModifier)
                    .onGloballyPositioned { coords ->
                        val rect = coords.boundsInRoot()
                        if (rect.width > 1f && rect.height > 1f) {
                            restBounds = rect
                        }
                    }
            ) {
                val animatedModifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val travel = travelProgress.value
                        val invTravel = 1f - travel
                        val rubberY = rubberBandDragOffset(dragOffsetY.value)
                        val upwardStretch = if (dragOffsetY.value < 0f) {
                            (abs(dragOffsetY.value) / 2600f).coerceIn(0f, 0.048f)
                        } else 0f

                        val origin = capturedTouchOrigin
                        val resting = restBounds
                        val deltaX: Float
                        val deltaY: Float
                        if (origin != null && resting != null) {
                            deltaX = origin.x - resting.center.x
                            deltaY = origin.y - resting.center.y
                        } else if (anchor == LiquidGlassMorphAnchor.Bottom) {
                            deltaX = 0f
                            deltaY = 260f
                        } else {
                            deltaX = 0f
                            deltaY = 72f
                        }

                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        translationX = deltaX * invTravel
                        translationY = deltaY * invTravel + rubberY
                        scaleX = (scaleXAnim.value - upwardStretch * 0.42f).coerceAtLeast(0.12f)
                        scaleY = (scaleYAnim.value + upwardStretch).coerceAtLeast(0.10f)
                        alpha = if (hasLaunched) alphaAnim.value.coerceIn(0f, 1f) else 0f
                    }
                    .then(dragModifier)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )

                if (isGlass) {
                    EngineLiquidGlassSurface(
                        cornerRadius = cornerRadius,
                        spec = glassSpec,
                        sceneLayer = activeScene,
                        isDark = !glassContrast.isDarkContent,
                        accentColor = glassContrast.rimAccent,
                        modifier = animatedModifier
                    ) {
                        CompositionLocalProvider(
                            LocalLiquidGlassPopupContrast provides glassContrast,
                            LocalContentColor provides glassContrast.primaryText
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                content(requestDismiss)
                            }
                        }
                    }
                } else {
                    val shape: Shape = RoundedCornerShape(cornerRadius)
                    Surface(
                        shape = shape,
                        color = if (fallbackBrush != null) Color.Transparent else fallbackContainerColor,
                        tonalElevation = 8.dp,
                        border = BorderStroke(1.dp, fallbackBorderColor),
                        modifier = animatedModifier
                    ) {
                        Box(
                            modifier = if (fallbackBrush != null) {
                                Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(fallbackBrush)
                            } else {
                                Modifier.fillMaxWidth()
                            }
                        ) {
                            content(requestDismiss)
                        }
                    }
                }
            }
        }
    }

    if (host != null) {
        host.setEntry(overlayKey, overlayContent)
        DisposableEffect(host, overlayKey) {
            onDispose {
                host.removeEntry(overlayKey)
            }
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            overlayContent()
        }
    }
}

/**
 * Shared container for floating modal dialogs.
 * Renders the live `com.liquidglass` optical glass surface when Liquid Glass is enabled,
 * and falls back cleanly to the provided Material You Surface styling when disabled.
 */
@Composable
fun LiquidGlassDialogCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    tintColor: Color? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    fallbackContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    fallbackBorderColor: Color = Color.White.copy(alpha = 0.12f),
    fallbackBrush: Brush? = null,
    tonalElevation: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isGlass = LocalLiquidGlassEnabled.current
    val shape: Shape = RoundedCornerShape(cornerRadius)

    if (isGlass) {
        val activeScene = LocalLiquidGlassScene.current
        var cardBounds by remember { mutableStateOf<Rect?>(null) }
        val glassContrast = rememberAdaptiveLiquidGlassContrast(
            isGlass = true,
            sceneLayer = activeScene,
            boundsInRoot = cardBounds
        )
        val menuSpec = remember {
            trueLiquidGlassWindowSpec(tintColor = null, isSheet = false)
        }
        EngineLiquidGlassSurface(
            cornerRadius = cornerRadius,
            spec = menuSpec,
            sceneLayer = activeScene,
            isDark = !glassContrast.isDarkContent,
            accentColor = glassContrast.rimAccent,
            modifier = modifier.onGloballyPositioned { coords ->
                cardBounds = coords.boundsInRoot()
            }
        ) {
            CompositionLocalProvider(
                LocalLiquidGlassPopupContrast provides glassContrast,
                LocalContentColor provides glassContrast.primaryText
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    content()
                }
            }
        }
    } else {
        Surface(
            shape = shape,
            color = if (fallbackBrush != null) Color.Transparent else fallbackContainerColor,
            tonalElevation = tonalElevation,
            border = BorderStroke(1.dp, fallbackBorderColor),
            modifier = modifier
        ) {
            Box(
                modifier = if (fallbackBrush != null) {
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(fallbackBrush)
                } else {
                    Modifier.fillMaxWidth()
                }
            ) {
                content()
            }
        }
    }
}

/**
 * Shared container for bottom-anchored sheets.
 * Uses EngineLiquidGlassSurface with true optical AGSL refraction when Liquid Glass is enabled.
 */
@Composable
fun LiquidGlassSheetContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 30.dp,
    tintColor: Color? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    fallbackBrush: Brush? = null,
    fallbackContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable BoxScope.() -> Unit
) {
    val isGlass = LocalLiquidGlassEnabled.current
    val topShape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)

    if (isGlass) {
        val activeScene = LocalLiquidGlassScene.current
        var sheetBounds by remember { mutableStateOf<Rect?>(null) }
        val glassContrast = rememberAdaptiveLiquidGlassContrast(
            isGlass = true,
            sceneLayer = activeScene,
            boundsInRoot = sheetBounds
        )
        val sheetSpec = remember {
            trueLiquidGlassWindowSpec(tintColor = null, isSheet = true)
        }
        EngineLiquidGlassSurface(
            cornerRadius = cornerRadius,
            spec = sheetSpec,
            sceneLayer = activeScene,
            isDark = !glassContrast.isDarkContent,
            accentColor = glassContrast.rimAccent,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .onGloballyPositioned { coords ->
                    sheetBounds = coords.boundsInRoot()
                }
        ) {
            CompositionLocalProvider(
                LocalLiquidGlassPopupContrast provides glassContrast,
                LocalContentColor provides glassContrast.primaryText
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    content()
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(topShape)
                .then(
                    if (fallbackBrush != null) Modifier.background(fallbackBrush)
                    else Modifier.background(fallbackContainerColor)
                )
        ) {
            content()
        }
    }
}

/**
 * Drop-in AlertDialog replacement powered by [LiquidGlassModalOverlay] when Liquid Glass is enabled.
 * Provides live AGSL refraction over the real Activity scene, zero stacked window mismatch,
 * and juicy elastic rubber-banding open/close morph animations.
 */
@Composable
fun LiquidGlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(28.dp),
    tintColor: Color? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    fallbackContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    titleContentColor: Color = Color.White,
    textContentColor: Color = Color.White.copy(alpha = 0.86f),
    properties: DialogProperties = DialogProperties()
) {
    val isGlass = LocalLiquidGlassEnabled.current

    if (isGlass) {
        LiquidGlassModalOverlay(
            onDismissRequest = onDismissRequest,
            anchor = LiquidGlassMorphAnchor.Center,
            cornerRadius = 28.dp,
            tintColor = tintColor,
            accentColor = accentColor,
            fallbackContainerColor = fallbackContainerColor,
            cardModifier = modifier.fillMaxWidth()
        ) {
            val glassContrast = LocalLiquidGlassPopupContrast.current
            val resolvedTitleColor = if (glassContrast.isDarkContent) glassContrast.primaryText else titleContentColor
            val resolvedTextColor = if (glassContrast.isDarkContent) glassContrast.secondaryText else textContentColor
            val resolvedAccent = glassContrast.readableAccent(accentColor)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalContentColor provides resolvedAccent) {
                            icon()
                        }
                    }
                }

                if (title != null) {
                    CompositionLocalProvider(LocalContentColor provides resolvedTitleColor) {
                        ProvideTextStyle(
                            value = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            title()
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (text != null) {
                    CompositionLocalProvider(LocalContentColor provides resolvedTextColor) {
                        ProvideTextStyle(value = MaterialTheme.typography.bodyMedium) {
                            text()
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompositionLocalProvider(LocalContentColor provides glassContrast.primaryText) {
                        if (dismissButton != null) {
                            dismissButton()
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        confirmButton()
                    }
                }
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier,
            dismissButton = dismissButton,
            icon = icon,
            title = title,
            text = text,
            shape = shape,
            containerColor = fallbackContainerColor,
            titleContentColor = titleContentColor,
            textContentColor = textContentColor,
            properties = properties
        )
    }
}
