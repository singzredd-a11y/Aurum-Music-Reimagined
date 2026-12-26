package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.ColorUtils
import com.example.data.model.TrackEntity
import com.example.ui.components.MetaballCategoryRowGeometry.Companion.lerp
import com.example.ui.components.MetaballCategoryRowGeometry.Companion.smoothstep
import com.example.ui.glass.LiquidGlassBackdropState
import com.example.ui.glass.LiquidGlassDefaults
import com.example.ui.glass.LiquidGlassPathSurface
import com.example.ui.glass.LiquidGlassPopupContrast
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.glass.LocalLiquidGlassBackdrop
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.example.ui.glass.materialYouDarkAccentSurface
import com.example.ui.glass.rememberAdaptiveLiquidGlassContrast
import com.example.ui.glass.trueLiquidGlassWindowSpec
import com.example.ui.theme.AppFontFamily
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private data class LibraryCategoryItem(
    val key: String,
    val label: String,
    val icon: ImageVector
)

private val LIBRARY_CATEGORIES = listOf(
    LibraryCategoryItem("songs", "Songs", Icons.Rounded.MusicNote),
    LibraryCategoryItem("artists", "Artists", Icons.Rounded.Person),
    LibraryCategoryItem("albums", "Albums", Icons.Rounded.Album),
    LibraryCategoryItem("playlists", "Playlists", Icons.AutoMirrored.Rounded.QueueMusic),
    LibraryCategoryItem("folders", "Folders", Icons.Rounded.Folder)
)

/**
 * Apple iPhone / iOS-style More Options / Filter icon featuring three centered horizontal
 * rounded strokes of descending length (long top, medium middle, short bottom).
 */
@Composable
internal fun IosMoreOptionsLinesIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(24.dp)
            .semantics { contentDescription = "Library Options" }
    ) {
        val w = size.width
        val h = size.height
        val strokeW = 2.05.dp.toPx()

        // Top stroke (longest)
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.27f),
            end = Offset(w * 0.86f, h * 0.27f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        // Middle stroke (medium)
        drawLine(
            color = tint,
            start = Offset(w * 0.27f, h * 0.50f),
            end = Offset(w * 0.73f, h * 0.50f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        // Bottom stroke (shortest)
        drawLine(
            color = tint,
            start = Offset(w * 0.40f, h * 0.73f),
            end = Offset(w * 0.60f, h * 0.73f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Floating Liquid Glass top controls for the Library screen:
 * - Top-left floating circular Library icon button that organically morphs ("gives birth")
 *   into a staggered single-row set of all 5 category capsules (`Songs`, `Artists`, `Albums`,
 *   `Playlists`, `Folders`) and relaxes cleanly back into a single circular button on tap.
 * - Top-right floating circular iOS 3-stroke More Options button that morphs seamlessly into
 *   a floating Liquid Glass popup menu containing Locate Song, Selection Mode, Create New
 *   Playlist, and Sort By controls.
 */
@Composable
internal fun LibraryFloatingHeaderOverlay(
    libraryTab: String,
    isCategoriesExpanded: Boolean,
    isMenuExpanded: Boolean,
    sortKey: String,
    sortAsc: Boolean,
    selectMode: Boolean,
    currentTrack: TrackEntity?,
    navTintBase: Color,
    accentColor: Color,
    onToggleCategories: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onLocateCurrentSong: () -> Unit,
    onToggleSelectMode: () -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onSelectSortKey: (String) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current
) {
    BackHandler(enabled = isMenuExpanded || isCategoriesExpanded) {
        if (isMenuExpanded) {
            onDismissMenu()
        } else if (isCategoriesExpanded) {
            onToggleCategories()
        }
    }

    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    val m3Primary = MaterialTheme.colorScheme.primary
    val m3PrimaryContainer = MaterialTheme.colorScheme.primaryContainer

    val dynamicGlassTint = remember(navTintBase, accentColor, isLiquidGlassEnabled, m3Primary, m3PrimaryContainer) {
        if (!isLiquidGlassEnabled) {
            materialYouDarkAccentSurface(
                accentColor = androidx.compose.ui.graphics.lerp(accentColor, m3Primary, 0.30f),
                baseSurfaceColor = androidx.compose.ui.graphics.lerp(navTintBase, m3PrimaryContainer, 0.25f)
            )
        } else {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(navTintBase.toArgb(), hsl)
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

    val richAccent = remember(accentColor) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accentColor.toArgb(), hsl)
        val isAchromatic = hsl[1] < 0.12f
        Color(
            ColorUtils.HSLToColor(
                floatArrayOf(
                    hsl[0],
                    if (isAchromatic) hsl[1] else hsl[1].coerceIn(0.54f, 0.95f),
                    if (isAchromatic) 0.92f else hsl[2].coerceIn(0.68f, 0.86f)
                )
            )
        )
    }

    val categoryYieldProgress by animateFloatAsState(
        targetValue = if (isCategoriesExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 340f
        ),
        label = "libraryCategoryYield"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Top-left floating Library icon button <-> single-row 5 category capsules
        MorphingLibraryCategoryBar(
            activeTab = libraryTab,
            expanded = isCategoriesExpanded,
            glassTintColor = dynamicGlassTint,
            accentColor = richAccent,
            backdropState = backdropState,
            onToggleExpanded = onToggleCategories,
            onSelectCategory = onSelectCategory,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .zIndex(1f)
        )

        // 2. Full-screen outside-touch scrim above category bar and list, strictly below popup menu
        if (isMenuExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1.5f)
                    .testTag("library_menu_scrim")
                    .semantics {
                        onClick(label = "Close menu") {
                            onDismissMenu()
                            true
                        }
                    }
                    .pointerInput(onDismissMenu) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            waitForUpOrCancellation()
                            onDismissMenu()
                        }
                    }
            )
        }

        // 3. Top-right floating 3-stroke More Options button <-> Liquid Glass popup menu
        MorphingMoreOptionsMenu(
            expanded = isMenuExpanded,
            yieldProgress = categoryYieldProgress,
            sortKey = sortKey,
            sortAsc = sortAsc,
            selectMode = selectMode,
            currentTrack = currentTrack,
            glassTintColor = dynamicGlassTint,
            accentColor = richAccent,
            backdropState = backdropState,
            onToggleExpanded = onToggleMenu,
            onDismiss = onDismissMenu,
            onLocateCurrentSong = onLocateCurrentSong,
            onToggleSelectMode = onToggleSelectMode,
            onCreateNewPlaylist = onCreateNewPlaylist,
            onSelectSortKey = onSelectSortKey,
            onToggleSortDirection = onToggleSortDirection,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .zIndex(2.5f)
        )
    }
}

@Composable
private fun MorphingLibraryCategoryBar(
    activeTab: String,
    expanded: Boolean,
    glassTintColor: Color,
    accentColor: Color,
    backdropState: LiquidGlassBackdropState?,
    onToggleExpanded: () -> Unit,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val orbSizeDp = 64.dp
    val orbSizePx = with(density) { orbSizeDp.toPx() }

    val expandProgress = remember { Animatable(if (expanded) 1f else 0f) }
    val anchorScaleAnim = remember { Animatable(1f) }

    LaunchedEffect(expanded) {
        launch {
            anchorScaleAnim.animateTo(0.88f, tween(70, easing = FastOutSlowInEasing))
            anchorScaleAnim.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 360f))
        }
        expandProgress.animateTo(
            targetValue = if (expanded) 1f else 0f,
            animationSpec = if (expanded) {
                spring(
                    dampingRatio = 0.72f,
                    stiffness = 290f
                )
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 380f
                )
            }
        )
    }

    val pRaw = expandProgress.value
    val p = pRaw.coerceIn(0f, 1f)
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current

    val isLightBarSurface = !isLiquidGlassEnabled && ColorUtils.calculateLuminance(glassTintColor.toArgb()) > 0.48
    val barContentPrimary = if (isLightBarSurface) Color(0xFF1C1B1F) else Color.White
    val anchorIconColor by animateColorAsState(
        targetValue = if (expanded) accentColor else barContentPrimary,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "libraryAnchorIconColor"
    )

    val capsuleStyle = remember(glassTintColor, accentColor, expanded, p > 0.1f) {
        LiquidGlassDefaults.navigationStyle(
            tintColor = glassTintColor,
            accentColor = accentColor
        ).copy(
            tintOpacity = 0.22f,
            blurRadius = 3.8.dp,
            accentRimStrength = if (expanded) 0.34f else 0.24f,
            shadowElevation = 12.dp,
            enginePreset = if (p > 0.25f) com.liquidglass.LiquidGlassStyle.Dock else com.liquidglass.LiquidGlassStyle.Orb
        )
    }

    BoxWithConstraints(
        modifier = modifier.height(orbSizeDp),
        contentAlignment = Alignment.CenterStart
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(orbSizePx)
        // Allow gentle elastic overshoot up to container edge on expansion while preventing shrinking below orb
        val currentWidthPx = lerp(orbSizePx, maxWidthPx, pRaw).coerceIn(orbSizePx, maxWidthPx)
        val currentWidthDp = with(density) { currentWidthPx.toDp() }
        val responsiveLabelSize = if (maxWidth < 360.dp) 12.sp else 13.sp
        val compactIconSize = if (maxWidth < 360.dp) 22.dp else 23.dp

        LiquidGlassSurface(
            shape = CircleShape,
            style = capsuleStyle,
            backdropState = backdropState,
            cornerRadiusHint = orbSizeDp / 2,
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .width(currentWidthDp)
                .height(orbSizeDp)
                .clip(CircleShape)
                .testTag("library_categories_capsule")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (p > 0.15f) 5.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Anchored Library orb button stays cleanly at left corner (zero vertical jump)
                Box(
                    modifier = Modifier
                        .size(width = with(density) { lerp(orbSizePx, 48.dp.toPx(), p).toDp() }, height = orbSizeDp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .testTag("library_categories_toggle_button")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = accentColor.copy(alpha = 0.28f)),
                            role = Role.Button,
                            onClick = onToggleExpanded
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IosLibraryIcon(
                        tint = anchorIconColor,
                        isSelected = expanded,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                val s = anchorScaleAnim.value
                                scaleX = s
                                scaleY = s
                            }
                            .semantics {
                                contentDescription = if (expanded) {
                                    "Collapse library categories"
                                } else {
                                    "Expand library categories"
                                }
                            }
                    )
                }

                // Single-capsule inline category tabs (all icons visible; ONLY the active tab expands & pops)
                if (p > 0.08f) {
                    val contentReveal = smoothstep(0.16f, 0.72f, p)
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .graphicsLayer { alpha = contentReveal * 0.22f }
                            .background(barContentPrimary)
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 4.dp, end = 2.dp)
                            .graphicsLayer {
                                alpha = contentReveal
                                translationX = (1f - contentReveal) * -10.dp.toPx()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        LIBRARY_CATEGORIES.forEachIndexed { index, category ->
                            val isSelected = activeTab == category.key
                            val tabStart = 0.12f + index * 0.045f
                            val tabReveal = smoothstep(tabStart, (tabStart + 0.42f).coerceAtMost(1f), p)

                            // Only bounce/pop the newly active selected icon; previous tab settles smoothly with zero bounce
                            val activeIconPop = remember(category.key) { Animatable(1f) }
                            var hasMountedTab by remember(category.key) { mutableStateOf(false) }
                            LaunchedEffect(isSelected) {
                                if (!hasMountedTab) {
                                    hasMountedTab = true
                                    return@LaunchedEffect
                                }
                                if (isSelected) {
                                    activeIconPop.snapTo(0.84f)
                                    activeIconPop.animateTo(
                                        targetValue = 1.0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.46f,
                                            stiffness = 440f
                                        )
                                    )
                                } else {
                                    // Smooth, non-bouncy settle for the previously selected icon
                                    activeIconPop.snapTo(1.0f)
                                }
                            }

                            val pillBgColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    if (isLiquidGlassEnabled) {
                                        accentColor.copy(alpha = 0.26f)
                                    } else {
                                        accentColor.copy(alpha = 0.22f)
                                    }
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                label = "catPillBg_${category.key}"
                            )
                            val itemTint by animateColorAsState(
                                targetValue = if (isSelected) barContentPrimary else barContentPrimary.copy(alpha = 0.70f),
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                label = "catTint_${category.key}"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (isSelected) accentColor else barContentPrimary.copy(alpha = 0.74f),
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                label = "catIconTint_${category.key}"
                            )
                            val tabWeight by animateFloatAsState(
                                targetValue = if (isSelected) 2.20f else 1f,
                                animationSpec = if (isSelected) {
                                    spring(dampingRatio = 0.78f, stiffness = 340f)
                                } else {
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f)
                                },
                                label = "catWeight_${category.key}"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(tabWeight)
                                    .height(54.dp)
                                    .graphicsLayer {
                                        val s = lerp(0.78f, 1f, tabReveal)
                                        scaleX = s
                                        scaleY = s
                                        alpha = tabReveal
                                    }
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(pillBgColor)
                                    .testTag("library_category_${category.key}")
                                    .clickable(
                                        enabled = expanded,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true, color = accentColor.copy(alpha = 0.24f)),
                                        role = Role.Tab,
                                        onClick = {
                                            if (isSelected) {
                                                onToggleExpanded()
                                            } else {
                                                onSelectCategory(category.key)
                                            }
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .animateContentSize(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = 380f
                                            )
                                        )
                                        .padding(horizontal = if (isSelected) 8.dp else 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = category.label,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(compactIconSize)
                                            .graphicsLayer {
                                                val pop = activeIconPop.value
                                                scaleX = pop
                                                scaleY = pop
                                            }
                                    )
                                    AnimatedVisibility(
                                        visible = isSelected,
                                        enter = expandHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = 360f
                                            ),
                                            expandFrom = Alignment.Start
                                        ) + fadeIn(tween(180)),
                                        exit = shrinkHorizontally(
                                            animationSpec = tween(
                                                durationMillis = 160,
                                                easing = FastOutSlowInEasing
                                            ),
                                            shrinkTowards = Alignment.Start
                                        ) + fadeOut(tween(100))
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = category.label,
                                                fontFamily = AppFontFamily,
                                                fontSize = responsiveLabelSize,
                                                fontWeight = FontWeight.Bold,
                                                color = itemTint,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Clip
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphingMoreOptionsMenu(
    expanded: Boolean,
    yieldProgress: Float,
    sortKey: String,
    sortAsc: Boolean,
    selectMode: Boolean,
    currentTrack: TrackEntity?,
    glassTintColor: Color,
    accentColor: Color,
    backdropState: LiquidGlassBackdropState?,
    onToggleExpanded: () -> Unit,
    onDismiss: () -> Unit,
    onLocateCurrentSong: () -> Unit,
    onToggleSelectMode: () -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onSelectSortKey: (String) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val closedSizeDp = 64.dp
    val expandedWidthDp = 248.dp
    val closedPx = with(density) { closedSizeDp.roundToPx() }
    val expandedWidthPx = with(density) { expandedWidthDp.roundToPx() }

    val menuMorph = remember { Animatable(0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            menuMorph.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = 300f
                )
            )
        } else {
            menuMorph.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 380f
                )
            )
        }
    }

    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    var menuBounds by remember { mutableStateOf<Rect?>(null) }
    val glassContrast = rememberAdaptiveLiquidGlassContrast(
        isGlass = isLiquidGlassEnabled,
        sceneLayer = backdropState?.graphicsLayer ?: com.liquidglass.LocalLiquidGlassScene.current,
        boundsInRoot = menuBounds,
        sampleTrigger = expanded
    )
    val resolvedAccent = if (isLiquidGlassEnabled) glassContrast.readableAccent(accentColor) else accentColor
    val menuBaseColor = if (glassContrast.isDarkContent) Color(0xFFF3F6FC) else Color(0xFF10131A)
    val menuRimColor = if (glassContrast.isDarkContent) Color(0xFF1B2332) else Color(0xFFEAF0FA)

    val p = menuMorph.value.coerceIn(0f, 1f)
    val currentCornerDp = lerp(32f, 22f, p).dp
    val currentShape = RoundedCornerShape(currentCornerDp)

    val morphingStyle = LiquidGlassDefaults.popupStyle(
        tintColor = menuBaseColor,
        accentColor = menuRimColor
    ).copy(
        tintColor = menuBaseColor,
        tintOpacity = if (glassContrast.isDarkContent) lerp(0.32f, 0.48f, p) else lerp(0.14f, 0.19f, p),
        blurRadius = lerp(3.0f, 11.0f, p).dp,
        refractionStrength = lerp(16f, 14f, p).dp,
        rimWidth = lerp(16f, 18f, p).dp,
        lensZoom = lerp(0.068f, 0.032f, p),
        adaptiveDarkening = if (glassContrast.isDarkContent) 0.0f else lerp(0.18f, 0.22f, p),
        specularIntensity = lerp(1.02f, 1.12f, p),
        shadowElevation = lerp(13f, 20f, p).dp,
        accentRimColor = menuRimColor,
        accentRimStrength = lerp(0.16f, 0.20f, p),
        enginePreset = if (p > 0.35f) com.liquidglass.LiquidGlassStyle.Menu else com.liquidglass.LiquidGlassStyle.Orb
    )

    // Smoothly step aside when the top-left Library categories strip claims the full top row
    val buttonAlpha = (1f - yieldProgress * 1.45f).coerceIn(0f, 1f)
    val buttonScale = lerp(1f, 0.72f, yieldProgress)

    val useEngineAdaptive = isLiquidGlassEnabled && glassContrast.isDarkContent
    val morphModifier = modifier
        .onGloballyPositioned { coords ->
            if (expanded || menuBounds == null) {
                menuBounds = coords.boundsInRoot()
            }
        }
        .graphicsLayer {
            alpha = buttonAlpha
            scaleX = buttonScale
            scaleY = buttonScale
            transformOrigin = TransformOrigin(1f, 0.5f)
        }
        .then(
            if (!expanded && yieldProgress < 0.15f) {
                Modifier
                    .testTag("library_more_options_button")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = resolvedAccent.copy(alpha = 0.25f)),
                        role = Role.Button,
                        onClick = onToggleExpanded
                    )
            } else if (expanded) {
                // Consume background taps inside the popup card so they do not fall through to the dismiss scrim
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
            } else {
                Modifier
            }
        )

    val morphBody: @Composable () -> Unit = {
        val isLightMenuSurface = if (isLiquidGlassEnabled) {
            glassContrast.isDarkContent
        } else {
            ColorUtils.calculateLuminance(glassTintColor.toArgb()) > 0.48
        }
        val menuIconTint = if (isLightMenuSurface) Color(0xFF0E1218) else Color.White
        val effectiveContrast = if (isLightMenuSurface) LiquidGlassPopupContrast.DarkInk else LiquidGlassPopupContrast.LightInk
        androidx.compose.runtime.CompositionLocalProvider(
            LocalLiquidGlassPopupContrast provides effectiveContrast
        ) {
        Layout(
            content = {
                // Child 0: Resting 3-stroke iOS More Options icon
                Box(
                    modifier = Modifier.size(closedSizeDp),
                    contentAlignment = Alignment.Center
                ) {
                    IosMoreOptionsLinesIcon(tint = menuIconTint)
                }

                // Child 1: Fixed-width popup menu column (prevents mid-morph text wrapping/reflow)
                Column(
                    modifier = Modifier
                        .width(expandedWidthDp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Library Options",
                            fontFamily = AppFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = menuIconTint.copy(alpha = 0.72f)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(menuIconTint.copy(alpha = 0.10f))
                                .clickable(
                                    enabled = expanded,
                                    onClick = onDismiss
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close options",
                                tint = menuIconTint.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Action 1: Song Locate
                    MorphingMenuActionRow(
                        icon = Icons.Rounded.GpsFixed,
                        title = "Locate Current Song",
                        subtitle = currentTrack?.title ?: "Nothing playing",
                        enabled = expanded && currentTrack != null,
                        accentColor = accentColor,
                        rowIndex = 0,
                        morphProgress = p,
                        testTag = "library_menu_locate",
                        onClick = {
                            onDismiss()
                            onLocateCurrentSong()
                        }
                    )

                    // Action 2: Selection Mode
                    MorphingMenuActionRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = if (selectMode) "Exit Selection Mode" else "Selection Mode",
                        subtitle = null,
                        enabled = expanded,
                        accentColor = accentColor,
                        isHighlighted = selectMode,
                        rowIndex = 1,
                        morphProgress = p,
                        testTag = "library_menu_select_mode",
                        onClick = {
                            onDismiss()
                            onToggleSelectMode()
                        }
                    )

                    // Action 3: Create New Playlist
                    MorphingMenuActionRow(
                        icon = Icons.Rounded.PlaylistAdd,
                        title = "Create New Playlist",
                        subtitle = null,
                        enabled = expanded,
                        accentColor = accentColor,
                        rowIndex = 2,
                        morphProgress = p,
                        testTag = "library_menu_create_playlist",
                        onClick = {
                            onDismiss()
                            onCreateNewPlaylist()
                        }
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = menuIconTint.copy(alpha = 0.14f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Sort By Header + Direction Toggle Pill
                    val sortHeaderT = smoothstep(0.32f, 0.82f, p)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .graphicsLayer {
                                alpha = sortHeaderT
                                translationY = (1f - sortHeaderT) * -6.dp.toPx()
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SORT BY",
                            fontFamily = AppFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                            color = menuIconTint.copy(alpha = 0.56f)
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.16f))
                                .clickable(enabled = expanded, onClick = onToggleSortDirection)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (sortAsc) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = if (sortAsc) "Ascending" else "Descending",
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (sortAsc) "Asc" else "Desc",
                                fontFamily = AppFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Sort Options
                    val sortOptions = remember {
                        listOf(
                            Triple("added", "Date Added", Icons.Rounded.Schedule),
                            Triple("name", "Title", Icons.Rounded.SortByAlpha),
                            Triple("duration", "Duration", Icons.Rounded.Timer)
                        )
                    }
                    sortOptions.forEachIndexed { idx, (key, label, icon) ->
                        val isActive = sortKey == key
                        MorphingSortOptionRow(
                            icon = icon,
                            label = label,
                            isActive = isActive,
                            sortAsc = sortAsc,
                            enabled = expanded,
                            accentColor = accentColor,
                            rowIndex = 4 + idx,
                            morphProgress = p,
                            testTag = "library_menu_sort_$key",
                            onClick = { onSelectSortKey(key) }
                        )
                    }
                }
            }
        ) { measurables, _ ->
            val iconPlaceable = measurables[0].measure(Constraints.fixed(closedPx, closedPx))
            val menuPlaceable = measurables[1].measure(Constraints.fixedWidth(expandedWidthPx))

            val curW = lerp(closedPx.toFloat(), expandedWidthPx.toFloat(), p)
                .roundToInt()
                .coerceAtLeast(closedPx)
            val curH = lerp(closedPx.toFloat(), menuPlaceable.height.toFloat(), p)
                .roundToInt()
                .coerceAtLeast(closedPx)

            layout(curW, curH) {
                if (p < 0.45f) {
                    val iconFade = 1f - smoothstep(0.0f, 0.34f, p)
                    iconPlaceable.placeRelativeWithLayer(
                        x = curW - closedPx,
                        y = 0
                    ) {
                        alpha = iconFade
                        val s = lerp(1f, 0.72f, 1f - iconFade)
                        scaleX = s
                        scaleY = s
                    }
                }
                if (p > 0.01f) {
                    menuPlaceable.placeRelativeWithLayer(x = 0, y = 0) {
                        alpha = smoothstep(0.14f, 0.68f, p)
                        val s = lerp(0.88f, 1f, p)
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0.92f, 0.06f)
                    }
                }
            }
        }
        }
    }

    if (useEngineAdaptive) {
        com.liquidglass.LiquidGlassSurface(
            cornerRadius = currentCornerDp,
            spec = trueLiquidGlassWindowSpec(isSheet = false),
            sceneLayer = backdropState?.graphicsLayer ?: com.liquidglass.LocalLiquidGlassScene.current,
            isDark = false,
            accentColor = menuRimColor,
            contentAlignment = Alignment.TopEnd,
            modifier = morphModifier
        ) {
            morphBody()
        }
    } else {
        LiquidGlassSurface(
            shape = currentShape,
            style = morphingStyle,
            backdropState = backdropState,
            cornerRadiusHint = currentCornerDp,
            contentAlignment = Alignment.TopEnd,
            modifier = morphModifier
        ) {
            morphBody()
        }
    }
}

@Composable
private fun MorphingMenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    enabled: Boolean,
    accentColor: Color,
    rowIndex: Int,
    morphProgress: Float,
    testTag: String,
    onClick: () -> Unit,
    isHighlighted: Boolean = false
) {
    val c = LocalLiquidGlassPopupContrast.current
    val resolvedAccent = c.readableAccent(accentColor)
    val start = 0.14f + rowIndex * 0.055f
    val rowT = smoothstep(start, (start + 0.42f).coerceAtMost(1f), morphProgress)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = rowT * (if (enabled || rowT < 0.99f) 1f else 0.46f)
                translationY = (1f - rowT) * -8.dp.toPx()
            }
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (isHighlighted) resolvedAccent.copy(alpha = 0.18f) else Color.Transparent
            )
            .testTag(testTag)
            .clickable(
                enabled = enabled,
                indication = ripple(bounded = true, color = resolvedAccent.copy(alpha = 0.22f)),
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isHighlighted) resolvedAccent else c.primaryText.copy(alpha = 0.90f),
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = title,
                fontFamily = AppFontFamily,
                fontSize = 14.sp,
                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isHighlighted) resolvedAccent else c.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontFamily = AppFontFamily,
                fontSize = 11.5.sp,
                color = c.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 30.dp, top = 1.dp)
            )
        }
    }
}

@Composable
private fun MorphingSortOptionRow(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    sortAsc: Boolean,
    enabled: Boolean,
    accentColor: Color,
    rowIndex: Int,
    morphProgress: Float,
    testTag: String,
    onClick: () -> Unit
) {
    val c = LocalLiquidGlassPopupContrast.current
    val resolvedAccent = c.readableAccent(accentColor)
    val start = 0.16f + rowIndex * 0.055f
    val rowT = smoothstep(start, (start + 0.42f).coerceAtMost(1f), morphProgress)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = rowT
                translationY = (1f - rowT) * -8.dp.toPx()
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isActive) resolvedAccent.copy(alpha = 0.18f) else Color.Transparent
            )
            .testTag(testTag)
            .clickable(
                enabled = enabled,
                indication = ripple(bounded = true, color = resolvedAccent.copy(alpha = 0.22f)),
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) resolvedAccent else c.secondaryText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(11.dp))
        Text(
            text = label,
            fontFamily = AppFontFamily,
            fontSize = 13.5.sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isActive) resolvedAccent else c.primaryText.copy(alpha = 0.88f),
            modifier = Modifier.weight(1f)
        )
        if (isActive) {
            Icon(
                imageVector = if (sortAsc) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                contentDescription = null,
                tint = resolvedAccent.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = resolvedAccent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
