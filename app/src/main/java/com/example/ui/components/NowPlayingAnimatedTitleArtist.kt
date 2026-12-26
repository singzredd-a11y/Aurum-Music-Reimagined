package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.isSpecified
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Horizontal single-pass auto-scroll for track titles exceeding the available container width.
 * Does NOT auto-scroll continuously; runs once when recently opened, reveals the trailing
 * characters, pauses briefly, smoothly returns, and stops.
 */
@Composable
fun SinglePassMarqueeTitle(
    text: String,
    trackId: String,
    fontSize: TextUnit,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Bold,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily = AppFontFamily,
    color: Color = Color.White,
    textAlign: TextAlign = TextAlign.Start,
    isCentered: Boolean = (textAlign == TextAlign.Center),
    modifier: Modifier = Modifier
) {
    SinglePassMarqueeTitle(
        text = text,
        trackId = trackId,
        style = TextStyle(
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            fontFamily = fontFamily,
            textAlign = textAlign
        ),
        color = color,
        isCentered = isCentered,
        modifier = modifier
    )
}

@Composable
fun SinglePassMarqueeTitle(
    text: String,
    trackId: String,
    style: TextStyle,
    color: Color,
    isCentered: Boolean = false,
    modifier: Modifier = Modifier
) {
    key(trackId, text) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current

        BoxWithConstraints(
            modifier = modifier.clipToBounds()
        ) {
            val containerWidthPx = with(density) {
                if (maxWidth.isSpecified && maxWidth.value < Float.MAX_VALUE) maxWidth.toPx() else 1000f
            }

            val textLayoutResult = remember(text, style, density) {
                textMeasurer.measure(
                    text = AnnotatedString(text),
                    style = style,
                    density = density,
                    maxLines = 1,
                    softWrap = false
                )
            }

            val textWidthPx = textLayoutResult.size.width.toFloat()
            val overflowPx = (textWidthPx - containerWidthPx).coerceAtLeast(0f)
            val hasOverflow = overflowPx > 6f

            val scrollOffset = remember { Animatable(0f) }
            var isScrollFinished by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()

            LaunchedEffect(overflowPx) {
                scrollOffset.snapTo(0f)
                isScrollFinished = false
                if (hasOverflow) {
                    // Wait for the opening transition to settle and allow the user to read the start
                    delay(1200)
                    val extraMargin = with(density) { 32.dp.toPx() }
                    val travelDistance = overflowPx + extraMargin
                    val duration = (travelDistance * 20).toInt().coerceIn(2200, 7000)

                    // Smoothly scroll to the end of the title string
                    scrollOffset.animateTo(
                        targetValue = travelDistance,
                        animationSpec = tween(durationMillis = duration, easing = LinearEasing)
                    )

                    // Brief pause at the end of the line
                    delay(1400)

                    // Smoothly return to the start to settle as normal static title text
                    scrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                    )
                    // Stops here - let it be normal static title text
                    isScrollFinished = true
                }
            }

            val contentAlignment = if (isCentered && !hasOverflow) Alignment.Center else Alignment.CenterStart

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        if (hasOverflow && isScrollFinished) {
                            coroutineScope.launch {
                                isScrollFinished = false
                                val extraMargin = with(density) { 32.dp.toPx() }
                                val travelDistance = overflowPx + extraMargin
                                val duration = (travelDistance * 20).toInt().coerceIn(2200, 7000)
                                scrollOffset.snapTo(0f)
                                delay(300)
                                scrollOffset.animateTo(
                                    targetValue = travelDistance,
                                    animationSpec = tween(durationMillis = duration, easing = LinearEasing)
                                )
                                delay(1400)
                                scrollOffset.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                                )
                                isScrollFinished = true
                            }
                        }
                    },
                contentAlignment = contentAlignment
            ) {
                Text(
                    text = text,
                    style = style,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    overflow = if (hasOverflow && !isScrollFinished) TextOverflow.Clip else TextOverflow.Ellipsis,
                    textAlign = if (isCentered && !hasOverflow) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val childConstraints = if (hasOverflow && !isScrollFinished) {
                                constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
                            } else {
                                constraints
                            }
                            val placeable = measurable.measure(childConstraints)
                            val layoutWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width
                            layout(width = layoutWidth, height = placeable.height) {
                                val xOffset = if (hasOverflow) {
                                    -scrollOffset.value.toInt()
                                } else if (isCentered) {
                                    ((layoutWidth - placeable.width) / 2).coerceAtLeast(0)
                                } else {
                                    0
                                }
                                placeable.placeRelative(x = xOffset, y = 0)
                            }
                        }
                )
            }
        }
    }
}

/**
 * Now Playing Animated Song Title with smooth zoom-out effect (starts slightly enlarged and smoothly
 * settles to normal scale size) and single-pass horizontal marquee for overflowing titles.
 */
@Composable
fun NowPlayingAnimatedTitle(
    title: String,
    trackId: String,
    fontSize: TextUnit,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Bold,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily = AppFontFamily,
    color: Color,
    isCentered: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scale = remember(trackId) { Animatable(1.16f) }
    val alpha = remember(trackId) { Animatable(0f) }

    LaunchedEffect(trackId) {
        launch {
            alpha.animateTo(1f, tween(durationMillis = 350, easing = LinearOutSlowInEasing))
        }
        launch {
            scale.animateTo(1f, tween(durationMillis = 520, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
            transformOrigin = TransformOrigin(if (isCentered) 0.5f else 0.0f, 0.5f)
        }
    ) {
        SinglePassMarqueeTitle(
            text = title,
            trackId = trackId,
            style = TextStyle(
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                fontFamily = fontFamily
            ),
            color = color,
            isCentered = isCentered,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Now Playing Animated Artist Name with smooth zoom-in effect (starts slightly smaller and smoothly
 * scales up to normal scale size).
 */
@Composable
fun NowPlayingAnimatedArtist(
    artist: String,
    trackId: String,
    fontSize: TextUnit,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Normal,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily = AppFontFamily,
    color: Color,
    isCentered: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scale = remember(trackId) { Animatable(0.84f) }
    val alpha = remember(trackId) { Animatable(0f) }

    LaunchedEffect(trackId) {
        launch {
            alpha.animateTo(1f, tween(durationMillis = 350, easing = LinearOutSlowInEasing))
        }
        launch {
            scale.animateTo(1f, tween(durationMillis = 520, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
                transformOrigin = TransformOrigin(if (isCentered) 0.5f else 0.0f, 0.5f)
            }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = if (isCentered) Alignment.Center else Alignment.CenterStart
    ) {
        Text(
            text = artist.ifBlank { "Unknown Artist" },
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            fontFamily = fontFamily,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (isCentered) TextAlign.Center else TextAlign.Start
        )
    }
}
