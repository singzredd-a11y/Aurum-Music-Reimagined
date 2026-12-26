package com.example.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.liquidglass.LocalLiquidGlassScene
import com.liquidglass.LiquidGlassPathSurface as EngineLiquidGlassPathSurface
import com.liquidglass.LiquidGlassSurface as EngineLiquidGlassSurface

/**
 * Core shape-agnostic Liquid Glass surface powered by the reusable `com.liquidglass` GPU engine.
 * When [LocalLiquidGlassEnabled] is false, renders a crisp solid Material You container surface.
 */
@Composable
fun LiquidGlassSurface(
    shape: Shape,
    style: LiquidGlassStyle,
    modifier: Modifier = Modifier,
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current,
    cornerRadiusHint: Dp? = null,
    explicitRootOffset: Offset? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    if (!isLiquidGlassEnabled) {
        val solidBgTop = remember(style.tintColor, style.accentRimColor) {
            lerp(style.tintColor, style.accentRimColor, 0.06f).copy(alpha = 1f)
        }
        val solidBgBottom = remember(style.tintColor) {
            lerp(style.tintColor, Color.Black, 0.18f).copy(alpha = 1f)
        }
        val tonalBorder = remember(style.tintColor, style.accentRimColor) {
            lerp(style.tintColor, style.accentRimColor, 0.32f).copy(alpha = 0.42f)
        }
        Box(
            modifier = modifier
                .shadow(
                    elevation = (style.shadowElevation * 0.55f).coerceAtLeast(4.dp),
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.52f)
                )
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(colors = listOf(solidBgTop, solidBgBottom)),
                    shape = shape
                )
                .border(width = 1.dp, color = tonalBorder, shape = shape),
            contentAlignment = contentAlignment
        ) {
            content()
        }
        return
    }

    val isDark = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.background.toArgb()) < 0.5
    val engineSpec = remember(style) { style.toEngineSpec() }
    val cornerRadius = remember(shape, cornerRadiusHint) {
        extractCornerRadiusDp(shape, cornerRadiusHint)
    }
    val sceneLayer = backdropState?.graphicsLayer ?: LocalLiquidGlassScene.current

    EngineLiquidGlassSurface(
        cornerRadius = cornerRadius,
        spec = engineSpec,
        modifier = modifier,
        isDark = isDark,
        accentColor = style.accentRimColor,
        explicitRootOffset = explicitRootOffset,
        sceneLayer = sceneLayer,
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Dynamic vector-[Path] variant of [LiquidGlassSurface] delegating 100% of GPU AGSL refraction,
 * frosted blur, and dual razor-thin specular outlines to `com.liquidglass.LiquidGlassPathSurface`.
 * When [LocalLiquidGlassEnabled] is false, fills the dynamic silhouette with solid Material You color.
 */
@Composable
fun LiquidGlassPathSurface(
    pathProvider: () -> Path,
    style: LiquidGlassStyle,
    modifier: Modifier = Modifier,
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current,
    sdfRectProvider: ((Size) -> Rect)? = null,
    explicitRootOffset: Offset? = null,
    innerOverlay: (DrawScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    if (!isLiquidGlassEnabled) {
        val solidBgTop = remember(style.tintColor, style.accentRimColor) {
            lerp(style.tintColor, style.accentRimColor, 0.06f).copy(alpha = 1f)
        }
        val solidBgBottom = remember(style.tintColor) {
            lerp(style.tintColor, Color.Black, 0.18f).copy(alpha = 1f)
        }
        val tonalBorder = remember(style.tintColor, style.accentRimColor) {
            lerp(style.tintColor, style.accentRimColor, 0.32f).copy(alpha = 0.40f)
        }

        Box(modifier = modifier) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val activePath = pathProvider()
                translate(top = 2.dp.toPx()) {
                    drawPath(path = activePath, color = Color.Black.copy(alpha = 0.24f))
                }
                clipPath(activePath) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(solidBgTop, solidBgBottom)
                        )
                    )
                    innerOverlay?.invoke(this)
                }
                drawPath(
                    path = activePath,
                    color = tonalBorder,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            content()
        }
        return
    }

    val isDark = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.background.toArgb()) < 0.5
    val engineSpec = remember(style) { style.toEngineSpec() }
    val sceneLayer = backdropState?.graphicsLayer ?: LocalLiquidGlassScene.current

    EngineLiquidGlassPathSurface(
        pathProvider = pathProvider,
        spec = engineSpec,
        modifier = modifier,
        isDark = isDark,
        accentColor = style.accentRimColor,
        explicitRootOffset = explicitRootOffset,
        sceneLayer = sceneLayer,
        sdfRectProvider = sdfRectProvider,
        innerOverlay = innerOverlay,
        content = content
    )
}

/**
 * Reusable capsule-shaped Liquid Glass container (pill or circle) built on [LiquidGlassSurface].
 */
@Composable
fun LiquidGlassCapsule(
    modifier: Modifier = Modifier,
    style: LiquidGlassStyle = LiquidGlassDefaults.capsuleStyle(
        tintColor = MaterialTheme.colorScheme.surface,
        accentColor = MaterialTheme.colorScheme.primary
    ),
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassSurface(
        shape = CircleShape,
        style = style,
        backdropState = backdropState,
        modifier = modifier,
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Interactive Liquid Glass button with press-responsive optical specular surge, spring compression,
 * accessibility touch target support, and ripple feedback.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    style: LiquidGlassStyle = LiquidGlassDefaults.buttonStyle(
        tintColor = MaterialTheme.colorScheme.surface,
        accentColor = MaterialTheme.colorScheme.primary
    ),
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    enforceMinTouchTarget: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1.0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "liquidGlassButtonScale"
    )
    val pressSpecularBoost by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1.28f else 1.0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "liquidGlassButtonSpec"
    )

    val reactiveStyle = remember(style, pressSpecularBoost, enabled) {
        style.copy(
            specularIntensity = style.specularIntensity * pressSpecularBoost * (if (enabled) 1f else 0.55f),
            innerGlowIntensity = style.innerGlowIntensity * (if (enabled) 1f else 0.6f)
        )
    }

    LiquidGlassSurface(
        shape = shape,
        style = reactiveStyle,
        backdropState = backdropState,
        modifier = modifier
            .then(if (enforceMinTouchTarget) Modifier.minimumInteractiveComponentSize() else Modifier)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (enabled) 1f else 0.58f
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = true,
                    color = style.accentRimColor.copy(alpha = 0.24f)
                ),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Elevated Liquid Glass popup container for floating menus, tooltips, and translucent overlays.
 */
@Composable
fun LiquidGlassPopup(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    style: LiquidGlassStyle = LiquidGlassDefaults.popupStyle(
        tintColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        accentColor = MaterialTheme.colorScheme.primary
    ),
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current,
    explicitRootOffset: Offset? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    LiquidGlassSurface(
        shape = shape,
        style = style,
        backdropState = backdropState,
        cornerRadiusHint = cornerRadius,
        explicitRootOffset = explicitRootOffset,
        modifier = modifier,
        contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}
