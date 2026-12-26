package com.example.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.ui.components.MetaballNavGeometry
import com.example.ui.components.MetaballNavGeometry.Companion.lerp
import com.example.ui.components.MetaballNavGeometry.Companion.smoothstep
import com.example.ui.components.NavTabIcon
import com.example.ui.components.SearchMagnifierIcon
import com.example.ui.theme.AppFontFamily
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Reusable Liquid Glass floating capsule navigation bar supporting both static expanded display
 * and live viscoelastic metaball separation into independent circular Home & Search orbs.
 *
 * Uses [LiquidGlassPathSurface] with localized real-time backdrop refraction, curved meniscus
 * distortion, directional specular reflections, luminous inner rims, and non-opaque liquid
 * selection highlights.
 */
@Composable
fun LiquidGlassNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    widthPx: Float,
    modifier: Modifier = Modifier,
    navHeightDp: Dp = 64.dp,
    orbGapDp: Dp = 10.dp,
    rawProgress: Float = 0f,
    activeIconColor: Color? = null,
    navBgColor: Color? = null,
    bounceTrigger: Any? = null,
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current
) {
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    val density = LocalDensity.current
    val densityScale = density.density
    val navHeightPx = with(density) { navHeightDp.toPx() }
    val orbGapPx = with(density) { orbGapDp.toPx() }

    val richActiveColor = activeIconColor ?: MaterialTheme.colorScheme.primary
    val secondaryToneColor = MaterialTheme.colorScheme.onSurfaceVariant
    val m3Primary = MaterialTheme.colorScheme.primary
    val m3PrimaryContainer = MaterialTheme.colorScheme.primaryContainer

    val dynamicNavBg = remember(navBgColor, richActiveColor, isLiquidGlassEnabled, m3Primary, m3PrimaryContainer) {
        if (!isLiquidGlassEnabled) {
            materialYouDarkAccentSurface(
                accentColor = richActiveColor,
                baseSurfaceColor = navBgColor ?: lerpColor(m3Primary, m3PrimaryContainer, 0.4f)
            )
        } else {
            val baseColor = navBgColor ?: richActiveColor
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(baseColor.toArgb(), hsl)
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(
                        hsl[0],
                        (hsl[1] * 0.70f).coerceIn(0.18f, 0.58f),
                        (hsl[2] * 0.42f).coerceIn(0.08f, 0.16f)
                    )
                )
            )
        }
    }

    val materialYouActiveTint = remember(richActiveColor, isLiquidGlassEnabled, dynamicNavBg) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(richActiveColor.toArgb(), hsl)
        val isAchromatic = hsl[1] < 0.12f
        if (!isLiquidGlassEnabled && ColorUtils.calculateLuminance(dynamicNavBg.toArgb()) > 0.45) {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(
                        hsl[0],
                        if (isAchromatic) hsl[1] else hsl[1].coerceIn(0.50f, 0.90f),
                        0.28f
                    )
                )
            )
        } else {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(
                        hsl[0],
                        if (isAchromatic) hsl[1] else hsl[1].coerceIn(0.52f, 0.96f),
                        if (isAchromatic) 0.92f else hsl[2].coerceIn(0.68f, 0.86f)
                    )
                )
            )
        }
    }

    val materialYouInactiveTint = remember(richActiveColor, secondaryToneColor, isLiquidGlassEnabled, dynamicNavBg) {
        if (!isLiquidGlassEnabled && ColorUtils.calculateLuminance(dynamicNavBg.toArgb()) > 0.45) {
            secondaryToneColor.copy(alpha = 0.82f)
        } else {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(richActiveColor.toArgb(), hsl)
            val isAchromatic = hsl[1] < 0.12f
            val tonedColor = Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(
                        hsl[0],
                        if (isAchromatic) 0.04f else (hsl[1] * 0.28f).coerceIn(0.10f, 0.28f),
                        0.82f
                    )
                )
            )
            tonedColor.copy(alpha = 0.76f)
        }
    }

    val capsuleTabs = remember {
        listOf(
            0 to "Home",
            1 to "Library",
            2 to "Settings"
        )
    }

    val t = rawProgress.coerceIn(0f, 1f)
    val metaballGeo = remember { MetaballNavGeometry() }
    metaballGeo.update(
        widthPx = widthPx,
        heightPx = navHeightPx,
        gapPx = orbGapPx,
        density = densityScale,
        rawProgress = rawProgress
    )

    val expandedCapsuleW = (widthPx - navHeightPx - orbGapPx).coerceAtLeast(navHeightPx * 2f)
    val slotWidthPx = expandedCapsuleW / 3f

    var lastCapsuleTab by remember { mutableIntStateOf(if (selectedTab in 0..2) selectedTab else 0) }
    var previousCapsuleTab by remember { mutableIntStateOf(lastCapsuleTab) }

    LaunchedEffect(selectedTab) {
        if (selectedTab in 0..2) {
            previousCapsuleTab = lastCapsuleTab
            lastCapsuleTab = selectedTab
        }
    }

    val isCapsuleActive = selectedTab in 0..2
    val activeSlotCenterX = (lastCapsuleTab + 0.5f) * slotWidthPx
    val pillBaseWidthPx = (slotWidthPx - with(density) { 8.dp.toPx() })
        .coerceAtLeast(with(density) { 46.dp.toPx() })
    val targetLeft = activeSlotCenterX - (pillBaseWidthPx / 2f)
    val targetRight = activeSlotCenterX + (pillBaseWidthPx / 2f)

    val movingRight = lastCapsuleTab > previousCapsuleTab
    val movingLeft = lastCapsuleTab < previousCapsuleTab
    val leadingSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 220f)
    val trailingSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 180f)

    val animatedPillLeft by animateFloatAsState(
        targetValue = targetLeft,
        animationSpec = if (movingLeft) leadingSpring else trailingSpring,
        label = "liquidNavPillLeft"
    )
    val animatedPillRight by animateFloatAsState(
        targetValue = targetRight,
        animationSpec = if (movingRight) leadingSpring else trailingSpring,
        label = "liquidNavPillRight"
    )
    val dropAlpha by animateFloatAsState(
        targetValue = if (isCapsuleActive) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "liquidNavDropAlpha"
    )
    val dropScale by animateFloatAsState(
        targetValue = if (isCapsuleActive) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 220f),
        label = "liquidNavDropScale"
    )

    val isSearchSelected = selectedTab == 3
    val searchDropAlpha by animateFloatAsState(
        targetValue = if (isSearchSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "liquidSearchDropAlpha"
    )

    val navGlassStyle = remember(dynamicNavBg, materialYouActiveTint) {
        LiquidGlassDefaults.navigationStyle(
            tintColor = dynamicNavBg,
            accentColor = materialYouActiveTint
        )
    }

    val collapseFadeActiveRing = 1f - smoothstep(0.18f, 0.72f, t)
    val searchOrbRingAlpha = searchDropAlpha * collapseFadeActiveRing
    val searchGlassStyle = remember(dynamicNavBg, materialYouActiveTint, searchOrbRingAlpha) {
        LiquidGlassDefaults.orbStyle(
            tintColor = dynamicNavBg,
            accentColor = lerpColor(Color.White, materialYouActiveTint, 0.35f + 0.55f * searchOrbRingAlpha)
        ).copy(
            accentRimStrength = 0.28f + 0.42f * searchOrbRingAlpha,
            specularIntensity = 1.12f + 0.14f * searchOrbRingAlpha
        )
    }

    // Recompute exact SDF bounds per frame so AGSL meniscus hugs both wide capsule & circular orbs
    val primaryBounds = remember(rawProgress, widthPx, navHeightPx) {
        val b = metaballGeo.primaryPath.getBounds()
        if (b.width > 1f && b.height > 1f) b else Rect(0f, 0f, expandedCapsuleW, navHeightPx)
    }
    val secondaryBounds = remember(rawProgress, widthPx, navHeightPx, metaballGeo.hasSecondaryPath) {
        if (metaballGeo.hasSecondaryPath) {
            val b = metaballGeo.secondaryPath.getBounds()
            if (b.width > 1f && b.height > 1f) b else Rect(widthPx - navHeightPx, 0f, widthPx, navHeightPx)
        } else {
            Rect.Zero
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Primary Liquid Glass Path Surface (Expanded Capsule / Stretched Dough / Circular Home Orb)
        LiquidGlassPathSurface(
            pathProvider = {
                metaballGeo.update(
                    widthPx = widthPx,
                    heightPx = navHeightPx,
                    gapPx = orbGapPx,
                    density = densityScale,
                    rawProgress = rawProgress
                )
                metaballGeo.primaryPath
            },
            style = navGlassStyle,
            backdropState = backdropState,
            sdfRectProvider = { primaryBounds },
            modifier = Modifier.fillMaxSize(),
            innerOverlay = {
                drawClearSelectionDropPill(
                    t = t,
                    lastCapsuleTab = lastCapsuleTab,
                    animatedPillLeft = animatedPillLeft,
                    animatedPillRight = animatedPillRight,
                    pillBaseWidthPx = pillBaseWidthPx,
                    homeCenterX = metaballGeo.homeCenterX,
                    dropAlpha = dropAlpha,
                    dropScale = dropScale,
                    collapseFadeActiveRing = collapseFadeActiveRing,
                    activeTint = materialYouActiveTint,
                    isLiquidGlassEnabled = isLiquidGlassEnabled
                )
            }
        )

        // 2. Detached / Separating Search Orb Liquid Glass Surface
        if (metaballGeo.hasSecondaryPath) {
            LiquidGlassPathSurface(
                pathProvider = {
                    metaballGeo.update(
                        widthPx = widthPx,
                        heightPx = navHeightPx,
                        gapPx = orbGapPx,
                        density = densityScale,
                        rawProgress = rawProgress
                    )
                    metaballGeo.secondaryPath
                },
                style = searchGlassStyle,
                backdropState = backdropState,
                sdfRectProvider = { secondaryBounds },
                modifier = Modifier.fillMaxSize(),
                innerOverlay = {
                    if (searchOrbRingAlpha > 0.008f) {
                        val centerOffset = Offset(metaballGeo.searchCenterX, size.height * 0.5f)
                        val orbRadius = (size.height * 0.5f) - 3.dp.toPx()
                        if (isLiquidGlassEnabled) {
                            drawCircle(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        materialYouActiveTint.copy(alpha = 0.22f * searchOrbRingAlpha),
                                        Color.White.copy(alpha = 0.08f * searchOrbRingAlpha)
                                    ),
                                    startY = 3.dp.toPx(),
                                    endY = size.height - 3.dp.toPx()
                                ),
                                radius = orbRadius,
                                center = centerOffset
                            )
                        } else {
                            drawCircle(
                                color = materialYouActiveTint.copy(alpha = 0.24f * searchOrbRingAlpha),
                                radius = orbRadius,
                                center = centerOffset
                            )
                        }
                    }
                }
            )
        }

        // 3. Transient surface-tension micro-droplet in center gap right at pinch-off
        if (metaballGeo.dropletRadiusPx > 0.3f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val beadCenter = Offset(
                    x = size.width * 0.5f + metaballGeo.dropletOffsetXPx,
                    y = size.height * 0.5f
                )
                if (isLiquidGlassEnabled) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f),
                                dynamicNavBg.copy(alpha = 0.72f)
                            ),
                            center = Offset(beadCenter.x - metaballGeo.dropletRadiusPx * 0.28f, beadCenter.y - metaballGeo.dropletRadiusPx * 0.28f),
                            radius = metaballGeo.dropletRadiusPx * 1.15f
                        ),
                        radius = metaballGeo.dropletRadiusPx,
                        center = beadCenter
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.34f),
                        radius = metaballGeo.dropletRadiusPx,
                        center = beadCenter,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = dynamicNavBg,
                        radius = metaballGeo.dropletRadiusPx,
                        center = beadCenter
                    )
                    drawCircle(
                        color = materialYouActiveTint.copy(alpha = 0.30f),
                        radius = metaballGeo.dropletRadiusPx,
                        center = beadCenter,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }

        // 4. Interactive Tab Icons Riding the Viscoelastic Lobes
        capsuleTabs.forEach { (index, label) ->
            val active = selectedTab == index
            val contentColor by animateColorAsState(
                targetValue = if (active) materialYouActiveTint else materialYouInactiveTint,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "liquidNavTabColor$index"
            )

            val bounceAnim = remember { Animatable(1.0f) }
            LaunchedEffect(active, bounceTrigger) {
                if (active) {
                    bounceAnim.animateTo(1.07f, tween(140, easing = FastOutSlowInEasing))
                    bounceAnim.animateTo(1.0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow))
                } else {
                    bounceAnim.animateTo(1.0f, tween(180, easing = FastOutSlowInEasing))
                }
            }

            val isHome = index == 0
            val homeGlideT = smoothstep(0.08f, 0.72f, t)
            val expandedSlotCenterX = (index + 0.5f) * slotWidthPx

            val iconCenterX = if (isHome) {
                lerp(expandedSlotCenterX, metaballGeo.homeCenterX, homeGlideT)
            } else {
                lerp(expandedSlotCenterX, widthPx * 0.5f, smoothstep(0f, 0.45f, t) * 0.30f)
            }

            val tabVisibility = if (isHome) {
                1f
            } else {
                (1f - smoothstep(0.0f, 0.40f, t)).pow(1.45f)
            }

            val labelVisibility = if (isHome) {
                (1f - smoothstep(0.18f, 0.60f, t)).pow(1.3f)
            } else {
                tabVisibility
            }

            val hitW = if (isHome) lerp(slotWidthPx, navHeightPx, homeGlideT) else slotWidthPx
            val iconScale = if (isHome) bounceAnim.value else bounceAnim.value * (0.62f + 0.38f * tabVisibility)

            if (tabVisibility > 0.01f) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset((iconCenterX - hitW * 0.5f).roundToInt(), 0) }
                        .width(with(density) { hitW.toDp() })
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .testTag("adaptive_nav_tab_$index")
                        .then(
                            if (isHome || t < 0.42f) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.22f)),
                                    role = Role.Tab,
                                    onClick = { onTabSelected(index) }
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = tabVisibility
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                            .padding(vertical = 1.dp)
                    ) {
                        NavTabIcon(
                            tabIndex = index,
                            tint = contentColor,
                            isSelected = active,
                            modifier = Modifier.size(if (index == 1) 23.dp else 21.dp)
                        )
                        if (labelVisibility > 0.02f) {
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = label,
                                color = contentColor.copy(alpha = contentColor.alpha * labelVisibility),
                                fontFamily = AppFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                letterSpacing = 0.35.sp,
                                maxLines = 1,
                                modifier = Modifier.graphicsLayer {
                                    alpha = labelVisibility
                                    scaleY = 0.7f + 0.3f * labelVisibility
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. Detached Search Orb Touch Target & Icon (Tab 3)
        val searchContentColor by animateColorAsState(
            targetValue = if (isSearchSelected) materialYouActiveTint else materialYouInactiveTint,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "liquidSearchColor"
        )
        val searchBounceAnim = remember { Animatable(1.0f) }
        LaunchedEffect(isSearchSelected, bounceTrigger) {
            if (isSearchSelected) {
                searchBounceAnim.animateTo(1.08f, tween(140, easing = FastOutSlowInEasing))
                searchBounceAnim.animateTo(1.0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow))
            } else {
                searchBounceAnim.animateTo(1.0f, tween(180, easing = FastOutSlowInEasing))
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset((metaballGeo.searchCenterX - navHeightPx * 0.5f).roundToInt(), 0) }
                .size(navHeightDp)
                .clip(CircleShape)
                .testTag("adaptive_nav_tab_3")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = materialYouActiveTint.copy(alpha = 0.24f)),
                    role = Role.Tab,
                    onClick = { onTabSelected(3) }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.scale(searchBounceAnim.value),
                contentAlignment = Alignment.Center
            ) {
                SearchMagnifierIcon(
                    tint = searchContentColor,
                    isSelected = isSearchSelected,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawClearSelectionDropPill(
    t: Float,
    lastCapsuleTab: Int,
    animatedPillLeft: Float,
    animatedPillRight: Float,
    pillBaseWidthPx: Float,
    homeCenterX: Float,
    dropAlpha: Float,
    dropScale: Float,
    collapseFadeActiveRing: Float,
    activeTint: Color,
    isLiquidGlassEnabled: Boolean
) {
    val pillDiameterPx = 54.dp.toPx()
    val pillH: Float
    val pillLeft: Float
    val pillW: Float
    val pillAlpha: Float

    if (lastCapsuleTab == 0) {
        val morphToCircle = smoothstep(0.08f, 0.72f, t)
        val expandedCenter = (animatedPillLeft + animatedPillRight) * 0.5f
        val expandedW = (animatedPillRight - animatedPillLeft).coerceAtLeast(36.dp.toPx())
        val cx = lerp(expandedCenter, homeCenterX, morphToCircle)
        pillW = lerp(expandedW, pillDiameterPx, morphToCircle)
        val stretchFactor = (expandedW / pillBaseWidthPx).coerceIn(0.85f, 1.40f)
        val verticalScale = lerp((1.0f - (stretchFactor - 1.0f) * 0.25f).coerceIn(0.88f, 1.04f), 1.0f, morphToCircle)
        pillH = pillDiameterPx * verticalScale * dropScale
        pillLeft = cx - pillW * 0.5f
        pillAlpha = dropAlpha * collapseFadeActiveRing
    } else {
        val centerTabsFade = (1f - smoothstep(0.0f, 0.38f, t)).pow(1.4f)
        pillW = (animatedPillRight - animatedPillLeft).coerceAtLeast(36.dp.toPx())
        val stretchFactor = (pillW / pillBaseWidthPx).coerceIn(0.85f, 1.40f)
        val verticalScale = (1.0f - (stretchFactor - 1.0f) * 0.25f).coerceIn(0.88f, 1.04f)
        pillH = pillDiameterPx * verticalScale * dropScale * (0.72f + 0.28f * centerTabsFade)
        pillLeft = animatedPillLeft
        pillAlpha = dropAlpha * centerTabsFade
    }

    if (pillAlpha <= 0.008f) return

    val pillTop = (size.height - pillH) * 0.5f
    val corner = CornerRadius(pillH * 0.5f, pillH * 0.5f)

    if (isLiquidGlassEnabled) {
        // Translucent clear refraction drop highlight (fill-only, no inner ring outline)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    activeTint.copy(alpha = 0.22f * pillAlpha),
                    Color.White.copy(alpha = 0.08f * pillAlpha)
                ),
                startY = pillTop,
                endY = pillTop + pillH
            ),
            topLeft = Offset(pillLeft, pillTop),
            size = Size(pillW, pillH),
            cornerRadius = corner
        )
    } else {
        // Solid Material You active indicator pill (fill-only, no inner ring outline)
        drawRoundRect(
            color = activeTint.copy(alpha = 0.24f * pillAlpha),
            topLeft = Offset(pillLeft, pillTop),
            size = Size(pillW, pillH),
            cornerRadius = corner
        )
    }
}
