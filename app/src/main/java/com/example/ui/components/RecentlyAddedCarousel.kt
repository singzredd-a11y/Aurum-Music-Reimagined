package com.example.ui.components

import androidx.compose.animation.core.spring
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.ColorUtils
import com.example.data.model.TrackEntity
import com.example.ui.theme.AppFontFamily
import kotlinx.coroutines.launch
import kotlin.math.abs

private val CarouselCardShape = RoundedCornerShape(22.dp)
private val CarouselScrimBrush = Brush.verticalGradient(
    0.00f to Color.Transparent,
    0.46f to Color.Black.copy(alpha = 0.08f),
    0.72f to Color.Black.copy(alpha = 0.58f),
    1.00f to Color.Black.copy(alpha = 0.88f)
)

@Immutable
internal data class CarouselCardTransform(
    val scaleX: Float,
    val scaleY: Float,
    val translationX: Float,
    val rotationZ: Float,
    val alpha: Float,
    val dimAlpha: Float,
    val zIndex: Float,
    val pivotX: Float
)

private fun carouselLerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private fun carouselSmoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Computes continuous stacked-row & viewport squeeze-in/squeeze-out transforms for a card at [pageOffset]:
 * - `pageOffset == 0f`: front focused card (full scale, crisp, top zIndex).
 * - `pageOffset > 0f`: card exiting/entering the leading (left) viewport edge, smoothly squeezing down & tucking out.
 * - `pageOffset < 0f`: cards cascading in a stacked horizontal deck across at least 3 visible cards to the right,
 *   progressively scaling down, tilting slightly, and squeezing smoothly as cards enter/exit the trailing edge.
 */
internal fun computeCarouselCardTransform(
    pageOffset: Float,
    cardWidthPx: Float
): CarouselCardTransform {
    if (abs(pageOffset) < 0.0005f) {
        return CarouselCardTransform(
            scaleX = 1f,
            scaleY = 1f,
            translationX = 0f,
            rotationZ = 0f,
            alpha = 1f,
            dimAlpha = 0f,
            zIndex = 100f,
            pivotX = 0.5f
        )
    }

    return if (pageOffset > 0f) {
        // Leading (left) viewport squeeze-out / squeeze-in
        val t = pageOffset.coerceIn(0f, 1.25f)
        val eased = carouselSmoothstep(0f, 1f, t.coerceIn(0f, 1f))
        CarouselCardTransform(
            scaleX = carouselLerp(1.0f, 0.68f, eased),
            scaleY = carouselLerp(1.0f, 0.78f, eased),
            translationX = t * cardWidthPx * 0.14f,
            rotationZ = -3.8f * eased,
            alpha = (1f - carouselSmoothstep(0.16f, 0.96f, t.coerceIn(0f, 1f))).coerceIn(0f, 1f),
            dimAlpha = 0.28f * eased,
            zIndex = 100f - t * 18f,
            pivotX = 0.22f
        )
    } else {
        // Trailing (right) stacked deck keeping 3+ cards crisp in viewport + smooth right squeeze-in/out
        val d = (-pageOffset).coerceAtLeast(0f)
        when {
            d <= 1f -> {
                val s = carouselSmoothstep(0f, 1f, d)
                CarouselCardTransform(
                    scaleX = carouselLerp(1.0f, 0.90f, s),
                    scaleY = carouselLerp(1.0f, 0.90f, s),
                    translationX = -d * cardWidthPx * 0.08f,
                    rotationZ = 1.5f * s,
                    alpha = 1f,
                    dimAlpha = 0.14f * s,
                    zIndex = 100f - d * 10f,
                    pivotX = carouselLerp(0.5f, 0.56f, s)
                )
            }
            d <= 2f -> {
                val s = carouselSmoothstep(0f, 1f, d - 1f)
                CarouselCardTransform(
                    scaleX = carouselLerp(0.90f, 0.80f, s),
                    scaleY = carouselLerp(0.90f, 0.80f, s),
                    translationX = -(cardWidthPx * 0.08f + (d - 1f) * cardWidthPx * 0.18f),
                    rotationZ = carouselLerp(1.5f, 2.8f, s),
                    alpha = 1f - 0.12f * carouselSmoothstep(1.30f, 2.0f, d),
                    dimAlpha = carouselLerp(0.14f, 0.26f, s),
                    zIndex = 100f - d * 10f,
                    pivotX = carouselLerp(0.56f, 0.68f, s)
                )
            }
            else -> {
                val s = carouselSmoothstep(0f, 1f, ((d - 2f) / 1.2f).coerceIn(0f, 1f))
                CarouselCardTransform(
                    scaleX = carouselLerp(0.80f, 0.64f, s),
                    scaleY = carouselLerp(0.80f, 0.68f, s),
                    translationX = -(cardWidthPx * 0.26f + (d - 2f) * cardWidthPx * 0.18f),
                    rotationZ = carouselLerp(2.8f, 4.2f, s),
                    alpha = (0.88f * (1f - s)).coerceIn(0f, 1f),
                    dimAlpha = carouselLerp(0.26f, 0.40f, s),
                    zIndex = (100f - d * 10f).coerceAtLeast(1f),
                    pivotX = 0.74f
                )
            }
        }
    }
}

/**
 * Advanced stacked-card horizontal carousel for the "Recently added" shelf on HomeScreen,
 * featuring depth layering across 3+ visible cards and fast, fluid viewport squeeze-in / squeeze-out animations.
 */
@Composable
fun RecentlyAddedCarousel(
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    isPlaying: Boolean,
    accentColor: Color,
    onTrackClick: (List<TrackEntity>, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tracks.isEmpty()) return

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tracks.size })
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val activeBadgeContentTint = remember(accentColor) {
        if (ColorUtils.calculateLuminance(accentColor.toArgb()) > 0.42) {
            Color.Black
        } else {
            Color.White
        }
    }
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(4),
        decayAnimationSpec = rememberSplineBasedDecay(),
        snapAnimationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = 620f
        ),
        snapPositionalThreshold = 0.24f
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recently added",
                fontFamily = AppFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // Subtle compact position indicator pill matching the stacked deck
            if (tracks.size > 1) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${tracks.size}",
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val leadPadding = 16.dp
            val cardWidth = (maxWidth * 0.43f).coerceIn(146.dp, 186.dp)
            val cardHeight = cardWidth * 1.16f
            val trailPadding = (maxWidth - leadPadding - cardWidth).coerceAtLeast(16.dp)
            val cardWidthPx = with(density) { cardWidth.toPx() }

            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(cardWidth),
                contentPadding = PaddingValues(start = leadPadding, end = trailPadding),
                pageSpacing = (-22).dp,
                beyondViewportPageCount = 4,
                flingBehavior = flingBehavior,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight + 12.dp)
                    .testTag("recently_added_carousel")
            ) { page ->
                val track = tracks[page]
                val isCurrentTrack = currentTrackId == track.id
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                val transform = computeCarouselCardTransform(
                    pageOffset = pageOffset,
                    cardWidthPx = cardWidthPx
                )
                val focusFraction = (1f - abs(pageOffset).coerceIn(0f, 1f))

                Box(
                    modifier = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .zIndex(transform.zIndex)
                        .graphicsLayer {
                            scaleX = transform.scaleX
                            scaleY = transform.scaleY
                            translationX = transform.translationX
                            rotationZ = transform.rotationZ
                            alpha = transform.alpha
                            transformOrigin = TransformOrigin(transform.pivotX, 0.5f)
                            shape = CarouselCardShape
                            clip = true
                            shadowElevation = ((6f + 14f * focusFraction) * transform.alpha) * density.density
                        }
                        .clip(CarouselCardShape)
                        .background(Color(0xFF151822))
                        .clickable {
                            if (page != pagerState.currentPage) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = page,
                                        animationSpec = spring(
                                            dampingRatio = 0.88f,
                                            stiffness = 560f
                                        )
                                    )
                                }
                            }
                            onTrackClick(tracks, page)
                        }
                        .testTag("recently_added_card_$page")
                ) {
                    // Full-bleed artwork inside the stacked card
                    ArtworkImage(
                        artworkPath = track.artworkPath,
                        fallbackFilePath = track.filePath,
                        fallbackContentUri = track.contentUri,
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Smooth bottom readability gradient scrim
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CarouselScrimBrush)
                    )

                    // Progressive depth darkening on tucked stacked cards behind front card
                    if (transform.dimAlpha > 0.004f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = transform.dimAlpha))
                        )
                    }

                    // Active playing animated waveform or subtle play badge on top-right
                    val isActivePlaying = isCurrentTrack && isPlaying
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrentTrack) accentColor.copy(alpha = 0.92f)
                                else Color.Black.copy(alpha = 0.44f)
                            )
                            .border(
                                width = 0.7.dp,
                                color = Color.White.copy(alpha = if (isCurrentTrack) 0.55f else 0.25f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isActivePlaying) {
                            MiniWaveformVisualizer(
                                isPlaying = true,
                                color = activeBadgeContentTint,
                                barWidth = 2.4.dp,
                                height = 14.dp,
                                barCount = 3,
                                modifier = Modifier
                                    .semantics { contentDescription = "Playing" }
                                    .testTag("recently_added_waveform_$page")
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play ${track.title}",
                                tint = if (isCurrentTrack) activeBadgeContentTint else Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Bottom title & artist anchored cleanly inside card
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        Text(
                            text = track.title,
                            fontFamily = AppFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.15.sp,
                            color = if (isCurrentTrack) accentColor else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track.artist.ifBlank { "Unknown Artist" },
                            fontFamily = AppFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Crisp luminous glass rim border (uses direct color interpolation without per-frame gradient allocations)
                    val rimAlpha = carouselLerp(0.12f, 0.28f, focusFraction)
                    val rimColor = if (isCurrentTrack) {
                        androidx.compose.ui.graphics.lerp(Color.White, accentColor, 0.35f).copy(alpha = rimAlpha)
                    } else {
                        Color.White.copy(alpha = rimAlpha)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 0.85.dp,
                                color = rimColor,
                                shape = CarouselCardShape
                            )
                    )
                }
            }
        }
    }
}
