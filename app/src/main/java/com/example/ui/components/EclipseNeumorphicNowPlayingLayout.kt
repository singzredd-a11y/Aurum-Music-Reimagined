package com.example.ui.components

import android.content.Intent
import androidx.core.graphics.ColorUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import com.example.ui.glass.LiquidGlassSheetContainer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Eclipse Neumorphic Player Style (Inspired by Yandex Music Dark Concept)
 * Features:
 * - Dark stadium archway carousel with rotating vinyl disc and peeking side discs
 * - Full touch swipe & double-tap gestures
 * - Sleek golden glowing progress seeker bar
 * - Tactile neumorphic playback controls with golden radial gradient play button
 * - Utility toolbar with repeat/shuffle, sleep timer, sound studio, lyrics, and share
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EclipseNeumorphicNowPlayingLayout(
    track: TrackEntity,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    settings: UserSettings,
    palette: ExtractedPalette,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSpeedPitch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sleepTimerRemainingSec: Int? = null,
    sleepTimerEndOfTrack: Boolean = false,
    onStartSleepTimer: ((Int) -> Unit)? = null,
    onToggleSleepTimerEndOfTrack: ((Boolean) -> Unit)? = null,
    onCancelSleepTimer: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showPlayerStylesDialog by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    val isSleepTimerActive = (sleepTimerRemainingSec != null && sleepTimerRemainingSec > 0) || sleepTimerEndOfTrack
    var modeToastText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(modeToastText) {
        if (modeToastText != null) {
            kotlinx.coroutines.delay(1600)
            modeToastText = null
        }
    }

    // Dynamic HSV extraction for rich Material You color blending
    val hsv = remember(palette) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(palette.primary.toArgb(), arr)
        arr
    }

    val isLightBg = palette.isCloseToWhite || !palette.isDark ||
        ColorUtils.calculateLuminance(palette.background.toArgb()) > 0.45 ||
        (palette.background.red > 0.80f && palette.background.green > 0.80f && palette.background.blue > 0.80f)

    // Lighter accent extracted Material You color for playback controls & icons
    val lightAccent = remember(palette, hsv, isLightBg) {
        if (isLightBg || palette.isCloseToWhite) {
            palette.button
        } else if (palette.lightAccent != Color.White && palette.lightAccent != Color.Black) {
            palette.lightAccent
        } else if (palette.primary != Color.White && palette.primary != Color.Black) {
            palette.primary
        } else {
            Color.hsv(hsv[0], (hsv[1] * 0.70f).coerceIn(0.25f, 0.65f), 0.98f)
        }
    }

    val saturatedHeartColor = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 1.35f).coerceIn(0.85f, 1.0f), hsl[2].coerceIn(0.48f, 0.60f))))
    }

    // Dynamic Material You background gradient with exact RGB & HSB levels matching artist details play button
    val animatedPrimary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "eclipsePrimaryColorAnim"
    )

    val animatedBgColor by animateColorAsState(
        targetValue = palette.background,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "eclipseBgColorAnim"
    )

    val animatedLightAccent by animateColorAsState(
        targetValue = lightAccent,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "eclipseAccentColorAnim"
    )

    val darkerEclipseBg = remember(animatedBgColor, isLightBg) {
        if (isLightBg) {
            animatedBgColor
        } else {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(animatedBgColor.toArgb(), hsl)
            hsl[2] = (hsl[2] * 0.35f).coerceIn(0.02f, 0.10f)
            Color(ColorUtils.HSLToColor(hsl))
        }
    }

    val darkerEclipsePrimary = remember(animatedPrimary, isLightBg) {
        if (isLightBg) {
            animatedPrimary
        } else {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(animatedPrimary.toArgb(), hsl)
            hsl[2] = (hsl[2] * 0.38f).coerceIn(0.04f, 0.12f)
            Color(ColorUtils.HSLToColor(hsl))
        }
    }

    val bgGradient = remember(darkerEclipsePrimary, darkerEclipseBg, isLightBg) {
        if (isLightBg) {
            Brush.verticalGradient(
                colors = listOf(
                    darkerEclipsePrimary.copy(alpha = 0.35f),
                    darkerEclipseBg.copy(alpha = 0.88f),
                    darkerEclipseBg
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    darkerEclipsePrimary.copy(alpha = 0.35f),
                    darkerEclipseBg.copy(alpha = 0.98f),
                    darkerEclipseBg
                )
            )
        }
    }

    // Disc Continuous Spin Animation
    val infiniteTransition = rememberInfiniteTransition(label = "discRotation")
    val discRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discAngle"
    )

    // Disc Smooth Upward to Downward Movement (strictly vertical Y-axis oscillation only) inside the oval plinth
    val discYFloating by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 4200,
                easing = androidx.compose.animation.core.CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "discYFloating"
    )

    // Swipe Physics for Stadium Disc
    val dragOffsetX = remember { Animatable(0f) }
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stadiumPlayScale"
    )

    val textColorPrimary = if (isLightBg) palette.textPrimary else Color.White
    val textColorSecondary = if (isLightBg) palette.textSecondary else lightAccent.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(top = 26.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. TOP HEADER: Neumorphic Concave Chevron & Queue Icon (shifted downwards in small amount)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Concave Dismiss Button
                NeumorphicIconButton(
                    onClick = onDismiss,
                    size = 46.dp,
                    accentBorder = lightAccent.copy(alpha = 0.20f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse Player",
                        tint = if (isLightBg) palette.button else lightAccent.copy(alpha = 0.90f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Center subtle audio indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) (if (isLightBg) palette.button else lightAccent) else Color.White.copy(alpha = 0.3f))
                    )
                    Text(
                        text = if (isPlaying) "STUDIO MASTER" else "PAUSED",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppFontFamily,
                        letterSpacing = 1.8.sp,
                        color = if (isLightBg) palette.textSecondary else lightAccent.copy(alpha = 0.85f)
                    )
                }

                // Right Concave Queue Button
                NeumorphicIconButton(
                    onClick = onOpenQueue,
                    size = 46.dp,
                    accentBorder = lightAccent.copy(alpha = 0.20f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Playing Queue",
                        tint = if (isLightBg) palette.button else lightAccent.copy(alpha = 0.90f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. CENTER STADIUM ARCHWAY CAROUSEL WITH ROTATING VINYL DISC
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val stadiumWidth = maxWidth * 0.86f
                val stadiumHeight = maxHeight * 0.95f
                val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val dragThreshold = widthPx * 0.22f
                val currentOffset = dragOffsetX.value
                val isDraggingLeft = currentOffset < 0f
                val currentPivot = if (isDraggingLeft) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)

                val stadiumBg = remember(hsv) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.hsv(hsv[0], (hsv[1] * 0.70f).coerceIn(0.30f, 0.75f), 0.14f),
                            Color.hsv(hsv[0], (hsv[1] * 0.60f).coerceIn(0.25f, 0.65f), 0.09f),
                            Color(0xFF090A0F)
                        )
                    )
                }

                val discSize = stadiumWidth * 0.86f
                val maxVerticalTravel = ((stadiumHeight - discSize) / 2f) * 0.60f
                val maxVerticalTravelPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxVerticalTravel.toPx() }
                val playFloatingFraction by animateFloatAsState(
                    targetValue = if (isPlaying) 1f else 0f,
                    animationSpec = tween(500, easing = FastOutSlowInEasing),
                    label = "playFloatingFraction"
                )
                val activeYShift = discYFloating * maxVerticalTravelPx * playFloatingFraction

                // Dark Stadium Capsule Frame
                Box(
                    modifier = Modifier
                        .size(width = stadiumWidth, height = stadiumHeight)
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(percent = 50),
                            ambientColor = Color.Black.copy(alpha = 0.65f),
                            spotColor = Color.Black.copy(alpha = 0.85f)
                        )
                        .clip(RoundedCornerShape(percent = 50))
                        .background(stadiumBg)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lightAccent.copy(alpha = 0.30f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Black.copy(alpha = 0.6f)
                                )
                            ),
                            shape = RoundedCornerShape(percent = 50)
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { onTogglePlayPause() },
                                onLongPress = { onOpenMenu() }
                            )
                        }
                        .pointerInput(widthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {},
                                onDragEnd = {
                                    if (dragOffsetX.value < -dragThreshold) {
                                        coroutineScope.launch {
                                            dragOffsetX.animateTo(-widthPx * 0.4f, tween(120))
                                            onNext()
                                            dragOffsetX.snapTo(0f)
                                        }
                                    } else if (dragOffsetX.value > dragThreshold) {
                                        coroutineScope.launch {
                                            dragOffsetX.animateTo(widthPx * 0.4f, tween(120))
                                            onPrevious()
                                            dragOffsetX.snapTo(0f)
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            dragOffsetX.animateTo(
                                                0f,
                                                spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch {
                                        dragOffsetX.animateTo(
                                            0f,
                                             spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    coroutineScope.launch {
                                        dragOffsetX.snapTo(dragOffsetX.value + dragAmount)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Left Peeking Vinyl Disc Rim
                    Box(
                        modifier = Modifier
                            .offset(x = (-stadiumWidth * 0.52f))
                            .size(stadiumWidth * 0.88f)
                            .clip(CircleShape)
                            .background(Color.hsv(hsv[0], 0.35f, 0.07f))
                            .border(1.dp, lightAccent.copy(alpha = 0.12f), CircleShape)
                    )

                    // Right Peeking Vinyl Disc Rim
                    Box(
                        modifier = Modifier
                            .offset(x = (stadiumWidth * 0.52f))
                            .size(stadiumWidth * 0.88f)
                            .clip(CircleShape)
                            .background(Color.hsv(hsv[0], 0.35f, 0.07f))
                            .border(1.dp, lightAccent.copy(alpha = 0.12f), CircleShape)
                    )

                    // Center Rotating Vinyl Album Disc
                    Box(
                        modifier = Modifier
                            .size(discSize)
                            .graphicsLayer {
                                translationX = currentOffset
                                translationY = activeYShift
                                transformOrigin = TransformOrigin.Center
                                scaleX = playScale
                                scaleY = playScale
                                rotationZ = if (isPlaying) discRotation else 0f
                            }
                            .shadow(
                                elevation = 16.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = 0.5f),
                                spotColor = Color.Black.copy(alpha = 0.7f)
                            )
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(2.dp, lightAccent.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = track.id,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(400, easing = FastOutSlowInEasing)) +
                                 scaleIn(initialScale = 0.94f, animationSpec = tween(400, easing = FastOutSlowInEasing)))
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                                        scaleOut(targetScale = 1.04f, animationSpec = tween(280, easing = FastOutSlowInEasing))
                                    )
                            },
                            label = "eclipseVinylArtworkAnim"
                        ) { _ ->
                            ArtworkImage(
                                artworkPath = track.artworkPath,
                                fallbackFilePath = track.filePath,
                                fallbackContentUri = track.contentUri,
                                cornerRadius = 200.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Vinyl Grooves Overlay
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = size.width / 2f

                            // Multiple concentric subtle vinyl ring lines
                            val rings = listOf(0.92f, 0.84f, 0.76f, 0.68f, 0.60f, 0.52f, 0.44f)
                            rings.forEach { factor ->
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.06f),
                                    radius = maxR * factor,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }

                            // Center Spindle Hole
                            drawCircle(
                                color = Color(0xFF14161E),
                                radius = maxR * 0.16f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = Color.Black,
                                radius = maxR * 0.08f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = lightAccent.copy(alpha = 0.45f),
                                radius = maxR * 0.16f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. TITLE & ARTIST ROW WITH SHARE & MORE BUTTONS (PLAYING NOW text removed)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        AnimatedContent(
                            targetState = Pair(track.id, track.title),
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing)) +
                                 slideInVertically(animationSpec = tween(350, easing = FastOutSlowInEasing)) { height -> height / 3 })
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { height -> -height / 3 }
                                    )
                            },
                            label = "eclipseTrackTitleAnim"
                        ) { (targetTrackId, targetTitle) ->
                            SinglePassMarqueeTitle(
                                text = targetTitle,
                                trackId = targetTrackId,
                                fontSize = 22.5.sp,
                                lineHeight = 26.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppFontFamily,
                                color = textColorPrimary,
                                isCentered = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        AnimatedContent(
                            targetState = track.artist.ifBlank { "Unknown Artist" },
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing)) +
                                 slideInVertically(animationSpec = tween(350, easing = FastOutSlowInEasing)) { height -> height / 4 })
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { height -> -height / 4 }
                                    )
                            },
                            label = "eclipseTrackArtistAnim"
                        ) { artistText ->
                            Text(
                                text = artistText,
                                fontSize = 14.sp,
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = textColorSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    val art = artistText.trim()
                                    val isUnknown = art.isBlank() || art.equals("<unknown>", ignoreCase = true) || art.equals("Unknown Artist", ignoreCase = true) || art.equals("Unknown", ignoreCase = true)
                                    val target = if (isUnknown) "Unknown Artist" else art
                                    onOpenArtist(target)
                                }
                            )
                        }
                    }

                    // Share & More options
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Paper Airplane Share Button
                        NeumorphicIconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Listening to \"${track.title}\" by ${track.artist} on Parky Player"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Track"))
                            },
                            size = 40.dp,
                            accentBorder = lightAccent.copy(alpha = 0.20f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Share",
                                tint = lightAccent.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // 3-Dots More Button
                        NeumorphicIconButton(
                            onClick = onOpenMenu,
                            size = 40.dp,
                            accentBorder = lightAccent.copy(alpha = 0.20f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More Options",
                                tint = lightAccent.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. SMOOTH AMBIENT GLOWING PROGRESS BAR & TIME LABELS
            EclipseAmbientSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                accentColor = lightAccent,
                hsv = hsv,
                onSeek = onSeek
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5. TACTILE NEUMORPHIC 5-BUTTON PLAYBACK CONTROLS WITH LIGHT ACCENT ICONS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Player Styles Switcher Button (Replaced broken heart icon)
                NeumorphicIconButton(
                    onClick = {
                        showPlayerStylesDialog = true
                    },
                    size = 52.dp,
                    accentBorder = lightAccent.copy(alpha = 0.25f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = "Player Styles",
                        tint = lightAccent.copy(alpha = 0.90f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 2. Rewind / Previous Double Arrow with hold-to-rewind
                NeumorphicIconButton(
                    onClick = onPrevious,
                    size = 56.dp,
                    accentBorder = lightAccent.copy(alpha = 0.22f),
                    isHoldSeek = true,
                    isForward = false,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = lightAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // 3. Center Glowing Play/Pause Socket with Radial Lighter Accent Gradient
                val centerRadialColors = remember(lightAccent, palette, hsv) {
                    listOf(
                        lightAccent,
                        palette.primary,
                        Color.hsv(hsv[0], (hsv[1] * 0.90f).coerceIn(0.60f, 0.95f), 0.45f)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(
                            elevation = 18.dp,
                            shape = CircleShape,
                            ambientColor = lightAccent.copy(alpha = 0.50f),
                            spotColor = lightAccent.copy(alpha = 0.75f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(colors = centerRadialColors)
                        )
                        .border(1.8.dp, lightAccent.copy(alpha = 0.65f), CircleShape)
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    MorphingPlayPauseIcon(
                        isPlaying = isPlaying,
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                // 4. Fast-Forward / Next Double Arrow with hold-to-fast-forward
                NeumorphicIconButton(
                    onClick = onNext,
                    size = 56.dp,
                    accentBorder = lightAccent.copy(alpha = 0.22f),
                    isHoldSeek = true,
                    isForward = true,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next Track",
                        tint = lightAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // 5. Favorite Heart Button with Dynamic Saturated Fill Indicator and Flying Heart Animation
                NowPlayingFavoriteHeartButton(
                    isFavorite = track.isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    size = 52.dp,
                    iconSize = 25.dp,
                    activeColor = saturatedHeartColor
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. BOTTOM 5-ICON UTILITY TOOLBAR (Speed & Pitch replaces Zoom icon next to Lyrics)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(0.8.dp, lightAccent.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Repeat / Shuffle Mode Switcher with tactile feedback
                val isRepeatActive = settings.playbackMode != "Off"
                IconButton(
                    onClick = {
                        val nextMode = when (settings.playbackMode.trim()) {
                            "Repeat All" -> "Repeat One"
                            "Repeat One" -> "Shuffle"
                            "Shuffle" -> "Shuffle & Repeat"
                            "Shuffle & Repeat" -> "Off"
                            else -> "Repeat All"
                        }
                        modeToastText = when (nextMode) {
                            "Off" -> "Repeat Off"
                            else -> nextMode
                        }
                        onUpdateSettings { it.copy(playbackMode = nextMode) }
                    },
                    modifier = Modifier.size(42.dp)
                ) {
                    AdaptiveRoundedPlaybackModeIcon(
                        mode = settings.playbackMode,
                        tint = if (isRepeatActive) lightAccent else lightAccent.copy(alpha = 0.65f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 2. Sleep Timer (48.dp touch target)
                IconButton(
                    onClick = { showSleepTimerSheet = true }
                ) {
                    Icon(
                        imageVector = if (isSleepTimerActive) Icons.Rounded.Bedtime else Icons.Rounded.Timer,
                        contentDescription = "Sleep Timer",
                        tint = if (isSleepTimerActive) lightAccent else lightAccent.copy(alpha = 0.65f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 3. Sound Studio / Equalizer
                IconButton(
                    onClick = onOpenEqualizer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Equalizer & Sound Studio",
                        tint = lightAccent.copy(alpha = 0.85f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 4. Speed & Pitch Control (Swapped with Lyrics; matches new speedometer gauge style)
                val isSpeedPitchActive = settings.speedRate != 1.0f || settings.pitchRatio != 1.0f || settings.pitchCorrection
                IconButton(
                    onClick = onOpenSpeedPitch,
                    modifier = Modifier.size(42.dp)
                ) {
                    SpeedometerGaugeIcon(
                        tint = if (isSpeedPitchActive) lightAccent else lightAccent.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Flying Mode Notification Text
        AnimatedVisibility(
            visible = modeToastText != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(350)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 80.dp)
        ) {
            modeToastText?.let { text ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, lightAccent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppFontFamily,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Real Sleep Timer Dialog
        if (showSleepTimerSheet) {
            SleepTimerDialog(
                remainingSeconds = sleepTimerRemainingSec,
                endOfTrackEnabled = sleepTimerEndOfTrack,
                accentColor = lightAccent,
                onSelectMinutes = { mins -> onStartSleepTimer?.invoke(mins) },
                onToggleEndOfTrack = { enabled -> onToggleSleepTimerEndOfTrack?.invoke(enabled) },
                onCancel = { onCancelSleepTimer?.invoke() },
                onDismiss = { showSleepTimerSheet = false }
            )
        }

        // Player Styles Switcher Dialog
        if (showPlayerStylesDialog) {
            PlayerStylesDialog(
                currentTheme = settings.playerTheme,
                onSelectTheme = { selectedStyle ->
                    onUpdateSettings { it.copy(playerTheme = selectedStyle) }
                    showPlayerStylesDialog = false
                },
                onDismiss = { showPlayerStylesDialog = false }
            )
        }
    }
}

/**
 * Neumorphic Concave / Convex Action Button for Eclipse Theme
 */
@Composable
private fun NeumorphicIconButton(
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    isActive: Boolean = false,
    activeColor: Color = Color(0xFFFFB300),
    accentBorder: Color? = null,
    isHoldSeek: Boolean = false,
    isForward: Boolean = false,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    onSeek: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val borderBrush = remember(isActive, activeColor, accentBorder) {
        if (isActive) {
            Brush.verticalGradient(
                colors = listOf(activeColor.copy(alpha = 0.75f), activeColor.copy(alpha = 0.25f))
            )
        } else if (accentBorder != null) {
            Brush.verticalGradient(
                colors = listOf(accentBorder, accentBorder.copy(alpha = 0.05f))
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.40f))
            )
        }
    }

    val clickModifier = if (isHoldSeek) {
        Modifier.bounceSeekHoldClick(
            scaleDown = 0.85f,
            isForward = isForward,
            positionMs = positionMs,
            durationMs = durationMs,
            onSeek = onSeek,
            onClick = onClick
        )
    } else {
        Modifier.bounceClick(scaleDown = 0.85f, onClick = onClick)
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.60f),
                spotColor = Color.Black.copy(alpha = 0.80f)
            )
            .clip(CircleShape)
            .background(
                if (isActive) activeColor.copy(alpha = 0.22f)
                else Color(0xFF161822)
            )
            .border(
                width = 1.2.dp,
                brush = borderBrush,
                shape = CircleShape
            )
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Sleek Ambient Material You Seek Bar with Elastic Smooth Drag/Seeking & Tactile Glow Knob
 */
@Composable
private fun EclipseAmbientSeekBar(
    positionMs: Long,
    durationMs: Long,
    accentColor: Color,
    hsv: FloatArray,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var isSeekingInProgress by remember { mutableStateOf(false) }
    var lastSoughtProgress by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val actualProgress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    // Clear optimistic seek lock once playback catches up close to target, or after brief timeout
    LaunchedEffect(positionMs) {
        if (isSeekingInProgress) {
            val diffMs = kotlin.math.abs(positionMs - (lastSoughtProgress * safeDuration).toLong())
            if (diffMs < 1200L) {
                isSeekingInProgress = false
            }
        }
    }
    LaunchedEffect(isSeekingInProgress) {
        if (isSeekingInProgress) {
            delay(550L)
            isSeekingInProgress = false
        }
    }

    // Determine target progress: prioritize live dragging, then optimistic seek position, then actual playback position
    val targetProgress = when {
        isDragging -> dragProgress
        isSeekingInProgress -> lastSoughtProgress
        else -> actualProgress
    }

    // Elastic smooth spring interpolation for thumb tracking and active progress
    val elasticDisplayProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (isDragging) {
            // High-stiffness, gentle damping elastic spring that tracks finger with silky smooth fluid elasticity
            spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
        } else {
            // Continuous glide during playback or settling after seek
            tween(durationMillis = 120, easing = LinearEasing)
        },
        label = "eclipseElasticProgress"
    )

    val currentPos = (targetProgress * safeDuration).toLong()

    val animatedThumbRadius by animateDpAsState(
        targetValue = if (isDragging) 9.5.dp else 5.5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "thumbRadius"
    )

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (isDragging) 6.0.dp else 4.5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "trackHeight"
    )

    val grooveBg = remember(hsv) {
        Color.hsv(hsv[0], 0.30f, 0.14f)
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(safeDuration) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isDragging = true
                        val totalW = size.width.toFloat().coerceAtLeast(1f)
                        var curX = down.position.x
                        dragProgress = (curX / totalW).coerceIn(0f, 1f)

                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!pointer.pressed) {
                                pointer.consume()
                                break
                            }
                            if (pointer.position.x != curX) {
                                curX = pointer.position.x
                                pointer.consume()
                                dragProgress = (curX / totalW).coerceIn(0f, 1f)
                            }
                        }

                        // Release / Tap end
                        val finalProg = (curX / totalW).coerceIn(0f, 1f)
                        dragProgress = finalProg
                        lastSoughtProgress = finalProg
                        isSeekingInProgress = true
                        isDragging = false
                        onSeek((finalProg * safeDuration).toLong())
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat()
            val thumbXPx = (totalWidthPx * elasticDisplayProgress).coerceIn(0f, totalWidthPx)

            // 1. Recessed Dark Material You Inactive Groove
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedTrackHeight)
                    .clip(CircleShape)
                    .background(grooveBg)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.6f), CircleShape)
            )

            // 2. Smooth Ambient Material You Color Glow behind active track
            if (elasticDisplayProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(elasticDisplayProgress)
                        .height(animatedTrackHeight * 2.2f)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.35f),
                                    accentColor.copy(alpha = 0.70f)
                                )
                            )
                        )
                        .blur(5.dp)
                )
            }

            // 3. Crisp Glowing Active Progress Track
            if (elasticDisplayProgress > 0.001f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(elasticDisplayProgress)
                        .height(animatedTrackHeight)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.75f),
                                    accentColor
                                )
                            )
                        )
                )
            }

            // 4. Dynamic High-Opacity Soft Glow Halo Underneath Thumb
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (thumbXPx - with(density) { (animatedThumbRadius * 3.0f).toPx() }).toInt(),
                            0
                        )
                    }
                    .size(animatedThumbRadius * 6.0f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDragging) 1.0f else 0.85f),
                                accentColor.copy(alpha = if (isDragging) 0.85f else 0.60f),
                                accentColor.copy(alpha = if (isDragging) 0.40f else 0.20f),
                                Color.Transparent
                            )
                        )
                    )
                    .blur(7.5.dp)
            )

            // 5. Glowing Ambient Thumb Knob
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (thumbXPx - with(density) { animatedThumbRadius.toPx() }).toInt(),
                            0
                        )
                    }
                    .size(animatedThumbRadius * 2)
                    .shadow(
                        elevation = if (isDragging) 16.dp else 12.dp,
                        shape = CircleShape,
                        ambientColor = accentColor.copy(alpha = 0.95f),
                        spotColor = accentColor
                    )
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.5.dp, accentColor, CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Time Labels with Material You Accent
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMsToTime(currentPos),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AppFontFamily,
                color = accentColor.copy(alpha = 0.90f)
            )
            Text(
                text = formatMsToTime(durationMs),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AppFontFamily,
                color = Color.White.copy(alpha = 0.60f)
            )
        }
    }
}
