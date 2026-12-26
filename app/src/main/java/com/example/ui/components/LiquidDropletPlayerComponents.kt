package com.example.ui.components

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedPalette
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Architectural hydro-optics vessel shape: a sculpted suspended water-lens superellipse
 * with a softly tapered crown apex, generous convex meniscus shoulders, and natural
 * surface-tension weight at the base.
 */
fun createLiquidDropletPath(
    size: Size,
    morphPhase: Float,
    morphIntensity: Float,
    scaleFactor: Float = 0.87f,
): Path {
    val path = Path()
    val width = size.width
    val height = size.height
    if (width <= 1f || height <= 1f) return path

    val cx = width * 0.5f
    val cy = height * 0.5f + height * 0.015f
    val baseR = min(width, height) * 0.5f * scaleFactor

    val numPoints = 48
    val points = ArrayList<Offset>(numPoints)

    for (i in 0 until numPoints) {
        val theta = (i.toFloat() / numPoints) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
        val c = cos(theta)
        val s = sin(theta)

        // Superellipse base (p ~ 2.45) for modern sculptural framing without harsh square corners
        val superDenom = (kotlin.math.abs(c).pow(2.45f) + kotlin.math.abs(s).pow(2.45f)).pow(1f / 2.45f)
        val superR = if (superDenom > 0.0001f) 1f / superDenom else 1f

        // Suspended droplet taper: gently pinched apex at top (-PI/2), fuller curved basin at bottom (+PI/2)
        val topTaper = 1f - 0.095f * ((-s).coerceAtLeast(0f).pow(2.2f))
        val bottomWeight = 1f + 0.048f * (s.coerceAtLeast(0f).pow(1.6f))
        val waistPinch = 1f - 0.032f * (c * c) * ((-s).coerceAtLeast(0f))

        // Subtle fluid meniscus harmonics reacting calmly when playing
        val wave = morphIntensity * (
            0.014f * sin(3f * theta + morphPhase) +
                0.009f * cos(2f * theta - morphPhase * 0.85f) +
                0.005f * sin(5f * theta + morphPhase * 1.15f)
            )

        val r = baseR * superR * topTaper * bottomWeight * waistPinch * (1f + wave)
        points.add(Offset(cx + r * c, cy + r * s))
    }

    path.moveTo(points[0].x, points[0].y)
    for (i in 0 until numPoints) {
        val p0 = points[(i - 1 + numPoints) % numPoints]
        val p1 = points[i]
        val p2 = points[(i + 1) % numPoints]
        val p3 = points[(i + 2) % numPoints]
        val c1x = p1.x + (p2.x - p0.x) / 6f
        val c1y = p1.y + (p2.y - p0.y) / 6f
        val c2x = p2.x - (p3.x - p1.x) / 6f
        val c2y = p2.y - (p3.y - p1.y) / 6f
        path.cubicTo(c1x, c1y, c2x, c2y, p2.x, p2.y)
    }
    path.close()
    return path
}

class LiquidDropletShape(
    private val morphPhase: Float,
    private val morphIntensity: Float,
    private val scaleFactor: Float = 0.87f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return Outline.Generic(createLiquidDropletPath(size, morphPhase, morphIntensity, scaleFactor))
    }
}

private data class SatelliteDew(
    val angleRad: Float,
    val radialOffsetDp: Float,
    val radiusDp: Float,
    val bobSpeed: Float,
    val bobPhase: Float,
    val hollow: Boolean,
)

private val SATELLITE_DEWS = listOf(
    SatelliteDew(angleRad = -2.35f, radialOffsetDp = 16f, radiusDp = 3.2f, bobSpeed = 0.9f, bobPhase = 0.0f, hollow = true),
    SatelliteDew(angleRad = -0.68f, radialOffsetDp = 19f, radiusDp = 2.6f, bobSpeed = 1.15f, bobPhase = 1.4f, hollow = false),
    SatelliteDew(angleRad = 0.28f, radialOffsetDp = 17f, radiusDp = 3.8f, bobSpeed = 0.78f, bobPhase = 2.6f, hollow = true),
    SatelliteDew(angleRad = 1.05f, radialOffsetDp = 18f, radiusDp = 2.3f, bobSpeed = 1.25f, bobPhase = 3.8f, hollow = false),
    SatelliteDew(angleRad = 2.22f, radialOffsetDp = 15f, radiusDp = 3.4f, bobSpeed = 0.85f, bobPhase = 5.0f, hollow = true),
    SatelliteDew(angleRad = 2.94f, radialOffsetDp = 18f, radiusDp = 2.2f, bobSpeed = 1.08f, bobPhase = 0.8f, hollow = false),
)

/**
 * Full-screen redesigned Liquid Droplet ("immersive") Now Playing layout.
 * Embraces architectural hydro-optics: abyssal twilight caustics, suspended superellipse
 * water-lens artwork with orbital progress halo, custom capillary wave seekbar, sculpted
 * glass pebble controls with bespoke geometric icons, and a frosted floating utility dock.
 */
@Composable
fun LiquidDropletNowPlayingLayout(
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
    onPlaybackModeChanged: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accent = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.lightAccent.toArgb(), hsl)
        if (hsl[1] < 0.14f) Color(0xFFE2E8F0)
        else Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1].coerceIn(0.55f, 0.96f), hsl[2].coerceIn(0.68f, 0.84f))))
    }
    val deepPrimary = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primaryColor.toArgb(), hsl)
        if (hsl[1] < 0.14f) Color(0xFF334155)
        else Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1].coerceIn(0.50f, 0.92f), hsl[2].coerceIn(0.40f, 0.56f))))
    }
    val progressFraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    // Tap ripple feedback on artwork stage
    val scope = rememberCoroutineScope()
    var tapOrigin by remember { mutableStateOf(Offset.Zero) }
    val tapRippleAnim = remember { Animatable(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF04070F))
            .testTag("liquid_droplet_player_layout")
    ) {
        // 1. Abyssal twilight caustic backdrop with subtle expanding hydro-ripples
        LiquidDropletBackground(
            track = track,
            palette = palette,
            isPlaying = isPlaying,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 2. Minimal Asymmetric Hydro-Glass Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DropletGlassIconOrb(
                    onClick = onDismiss,
                    accentColor = accent,
                    contentDescription = "Minimize player",
                    modifier = Modifier.testTag("droplet_dismiss_button")
                ) {
                    DropletChevronDownIcon(
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pulseTransition = rememberInfiniteTransition(label = "dropletNowPlayingDot")
                        val dotScale by pulseTransition.animateFloat(
                            initialValue = 0.85f,
                            targetValue = if (isPlaying) 1.25f else 0.9f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "dotScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .scale(dotScale)
                                .clip(CircleShape)
                                .background(if (isPlaying) accent else Color.White.copy(alpha = 0.42f))
                        )
                        Text(
                            text = if (isPlaying) "NOW PLAYING" else "PAUSED",
                            fontFamily = AppFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.1.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                    if (track.album.isNotBlank() && !track.album.equals("<unknown>", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track.album,
                            fontFamily = AppFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.2.sp,
                            color = Color.White.copy(alpha = 0.48f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                DropletGlassIconOrb(
                    onClick = onOpenQueue,
                    accentColor = accent,
                    contentDescription = "Up next queue",
                    modifier = Modifier.testTag("droplet_queue_button")
                ) {
                    DropletQueueIcon(
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // 3. Suspended Dew-Lens Artwork Stage with Orbital Progress Halo
            var swipeAccum by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .pointerInput(track.id) {
                        detectTapGestures(
                            onDoubleTap = { pos ->
                                tapOrigin = pos
                                scope.launch {
                                    tapRippleAnim.snapTo(0f)
                                    tapRippleAnim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                                }
                                onTogglePlayPause()
                            },
                            onLongPress = { onOpenMenu() }
                        )
                    }
                    .pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { swipeAccum = 0f },
                            onDragEnd = {
                                if (swipeAccum < -72f) onNext()
                                else if (swipeAccum > 72f) onPrevious()
                                swipeAccum = 0f
                            },
                            onDragCancel = { swipeAccum = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                swipeAccum += dragAmount
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .widthIn(max = 338.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidDropletThemeContent(
                        track = track,
                        isPlaying = isPlaying,
                        palette = palette,
                        progressFraction = progressFraction,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Interactive tap water-ripple burst overlay
                if (tapRippleAnim.value in 0.01f..0.99f) {
                    val rp = tapRippleAnim.value
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val radius = rp * min(size.width, size.height) * 0.42f
                        drawCircle(
                            color = accent.copy(alpha = (1f - rp) * 0.48f),
                            radius = radius,
                            center = tapOrigin,
                            style = Stroke(width = ((1f - rp) * 3.5f + 0.8f).dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Editorial Asymmetric Metadata Dock + Micro-Droplet Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    AnimatedContent(
                        targetState = Pair(track.id, track.title),
                        transitionSpec = {
                            (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 3 })
                                .togetherWith(
                                    fadeOut(tween(180)) +
                                        slideOutVertically(tween(180)) { -it / 3 }
                                )
                        },
                        label = "dropletTitleAnim"
                    ) { (tid, title) ->
                        SinglePassMarqueeTitle(
                            text = title,
                            trackId = tid,
                            fontSize = 24.5.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                            color = Color.White,
                            isCentered = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    val artistLabel = track.artist.ifBlank { "Unknown Artist" }
                    Text(
                        text = artistLabel,
                        fontFamily = AppFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.1.sp,
                        color = accent.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable {
                            onOpenArtist(if (artistLabel.equals("<unknown>", ignoreCase = true)) "Unknown Artist" else artistLabel)
                        }
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropletGlassIconOrb(
                        onClick = onToggleFavorite,
                        accentColor = accent,
                        isEmphasized = track.isFavorite,
                        emphasizedColor = accent,
                        contentDescription = if (track.isFavorite) "Remove from favorites" else "Add to favorites",
                        modifier = Modifier.testTag("droplet_favorite_button")
                    ) {
                        DropletHeartDropIcon(
                            isFilled = track.isFavorite,
                            tint = if (track.isFavorite) accent else Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropletGlassIconOrb(
                        onClick = onOpenMenu,
                        accentColor = accent,
                        contentDescription = "More track options",
                        modifier = Modifier.testTag("droplet_more_button")
                    ) {
                        DropletThreeBeadsIcon(
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Capillary Wave Seekbar with vertical tear-bead handle & floating scrub preview
            LiquidDropletSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                accentColor = accent,
                onSeek = onSeek
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Sculpted Droplet Control Trio with bespoke geometric iconography
            LiquidDropletPlaybackControls(
                isPlaying = isPlaying,
                palette = palette,
                accentColor = accent,
                deepPrimaryColor = deepPrimary,
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = onSeek,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext
            )

            // 7. Optional Hydro-Capillary Volume Slider synced with system hardware volume
            if (settings.showVolumeSlider) {
                Spacer(modifier = Modifier.height(16.dp))
                LiquidDropletVolumeBar(
                    accentColor = accent,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 8. Frosted Glass Utility Capsule Dock (Lyrics | Playback Mode | Speed | EQ)
            val isModeActive = settings.playbackMode != "Off"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.085f),
                                Color.White.copy(alpha = 0.045f)
                            )
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.06f),
                                accent.copy(alpha = 0.16f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .padding(horizontal = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Speed & Pitch Gauge (swapped with Lyrics, moved to popup menu)
                    val isSpeedActive = kotlin.math.abs(settings.speedRate - 1f) > 0.02f ||
                        kotlin.math.abs(settings.pitchRatio - 1f) > 0.02f ||
                        settings.pitchCorrection
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = accent.copy(alpha = 0.28f)),
                                role = Role.Button,
                                onClick = onOpenSpeedPitch
                            )
                            .testTag("droplet_speed_gauge_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        SpeedometerGaugeIcon(
                            tint = if (isSpeedActive) accent else Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Center Playback Mode Pill
                    val modeText = when (settings.playbackMode) {
                        "Shuffle" -> "Shuffle"
                        "Shuffle & Repeat" -> "Mix & Loop"
                        "Repeat All" -> "Loop All"
                        "Repeat One" -> "Loop 1"
                        else -> "Linear"
                    }
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (isModeActive) accent.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = accent.copy(alpha = 0.28f)),
                                role = Role.Button,
                                onClick = {
                                    val nextMode = when (settings.playbackMode) {
                                        "Shuffle" -> "Shuffle & Repeat"
                                        "Shuffle & Repeat" -> "Repeat All"
                                        "Repeat All" -> "Repeat One"
                                        "Repeat One" -> "Off"
                                        else -> "Shuffle"
                                    }
                                    onUpdateSettings { it.copy(playbackMode = nextMode) }
                                    onPlaybackModeChanged?.invoke(
                                        when (nextMode) {
                                            "Shuffle" -> "Shuffle"
                                            "Shuffle & Repeat" -> "Shuffle & Repeat"
                                            "Repeat All" -> "Repeat All"
                                            "Repeat One" -> "Repeat One"
                                            else -> "Repeat Off"
                                        }
                                    )
                                }
                            )
                            .padding(horizontal = 14.dp)
                            .testTag("droplet_mode_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (isModeActive) accent else Color.White.copy(alpha = 0.35f))
                            )
                            Text(
                                text = modeText,
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.25.sp,
                                color = if (isModeActive) accent else Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }

                    // Speed / Pitch Studio shortcut
                    val speedText = remember(settings.speedRate) {
                        val s = settings.speedRate
                        if (kotlin.math.abs(s - s.roundToInt()) < 0.04f) "${s.roundToInt()}.0x"
                        else String.format(java.util.Locale.US, "%.2gx", s)
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = accent.copy(alpha = 0.28f)),
                                role = Role.Button,
                                onClick = onOpenSpeedPitch
                            )
                            .padding(horizontal = 6.dp)
                            .testTag("droplet_speed_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = speedText,
                            fontFamily = AppFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                            color = if (kotlin.math.abs(settings.speedRate - 1f) > 0.02f) accent else Color.White.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }

                    // Equalizer (Sound Studio)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = accent.copy(alpha = 0.28f)),
                                role = Role.Button,
                                onClick = onOpenEqualizer
                            )
                            .testTag("droplet_eq_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerThreeCapsulesIcon(
                            tint = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

/**
 * Sculpted suspended water-lens artwork stage with orbital progress halo, satellite
 * condensation beads, meniscus arc highlight, and prismatic outer rim.
 */
@Composable
fun LiquidDropletThemeContent(
    track: TrackEntity,
    isPlaying: Boolean,
    palette: ExtractedPalette,
    modifier: Modifier = Modifier,
    progressFraction: Float = 0f,
) {
    var morphPhase by remember { mutableFloatStateOf(0f) }
    val animatedIntensity by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.14f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "dropletMorphIntensity"
    )

    LaunchedEffect(isPlaying) {
        var lastTime = 0L
        while (true) {
            withFrameNanos { timeNanos ->
                if (lastTime != 0L) {
                    val dt = ((timeNanos - lastTime) / 1_000_000_000f).coerceAtMost(0.05f)
                    val speed = if (isPlaying) 0.58f else 0.12f
                    morphPhase = (morphPhase + dt * speed) % (2f * PI.toFloat() * 100f)
                }
                lastTime = timeNanos
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "liquidDropletVessel")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying) 1.022f else 1.004f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 2800 else 4400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vesselBreath"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.45f,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "vesselHaloAlpha"
    )

    val dropletShape = remember(morphPhase, animatedIntensity) {
        LiquidDropletShape(morphPhase, animatedIntensity, scaleFactor = 0.85f)
    }
    val accent = palette.lightAccent
    val primary = palette.primaryColor
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // 1. Deep ambient refraction aura beneath the vessel
        Box(
            modifier = Modifier
                .fillMaxSize(0.88f)
                .scale(breathScale)
                .blur(40.dp)
                .alpha(haloAlpha)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.42f),
                            primary.copy(alpha = 0.26f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // 2. Orbital progress meniscus halo + gliding luminous dewdrop bead + satellite micro-drops
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(breathScale)
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f + h * 0.015f
            val vesselPath = createLiquidDropletPath(size, morphPhase, animatedIntensity, scaleFactor = 0.91f)

            // Faint full orbital capillary track
            drawPath(
                path = vesselPath,
                color = Color.White.copy(alpha = 0.10f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Live track progress arc tracing the droplet perimeter
            val safeProgress = progressFraction.coerceIn(0f, 1f)
            if (safeProgress > 0.005f) {
                pathMeasure.setPath(vesselPath, false)
                val len = pathMeasure.length
                if (len > 1f) {
                    val segPath = Path()
                    val endDist = len * safeProgress
                    pathMeasure.getSegment(0f, endDist, segPath, startWithMoveTo = true)
                    drawPath(
                        path = segPath,
                        brush = Brush.sweepGradient(
                            0.0f to primary.copy(alpha = 0.72f),
                            0.35f to accent.copy(alpha = 0.95f),
                            0.75f to Color.White.copy(alpha = 0.92f),
                            1.0f to accent.copy(alpha = 0.85f),
                            center = Offset(cx, cy)
                        ),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Luminous gliding dewdrop bead right at the tip of playback progress
                    val beadPos = pathMeasure.getPosition(endDist)
                    drawCircle(
                        color = accent.copy(alpha = 0.36f),
                        radius = 8.5.dp.toPx(),
                        center = beadPos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.6.dp.toPx(),
                        center = beadPos
                    )
                }
            }

            // 6 calm satellite condensation micro-drops suspended around the shoulders
            val baseOrbitR = min(w, h) * 0.45f
            for (dew in SATELLITE_DEWS) {
                val bob = sin(morphPhase * dew.bobSpeed + dew.bobPhase) * 4.dp.toPx() * animatedIntensity
                val rDist = baseOrbitR + dew.radialOffsetDp.dp.toPx() + bob
                val px = cx + rDist * cos(dew.angleRad)
                val py = cy + rDist * sin(dew.angleRad)
                val r = dew.radiusDp.dp.toPx()
                val dewAlpha = (0.34f + 0.36f * haloAlpha) * (0.75f + 0.25f * sin(morphPhase + dew.bobPhase))

                if (dew.hollow) {
                    drawCircle(
                        color = accent.copy(alpha = dewAlpha * 0.75f),
                        radius = r,
                        center = Offset(px, py),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = dewAlpha),
                        radius = r * 0.30f,
                        center = Offset(px - r * 0.32f, py - r * 0.32f)
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = dewAlpha), accent.copy(alpha = dewAlpha * 0.7f)),
                            center = Offset(px - r * 0.25f, py - r * 0.25f),
                            radius = r * 1.3f
                        ),
                        radius = r,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // 3. Artwork suspended cleanly inside the sculpted water-lens vessel
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(breathScale),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(dropletShape)
            ) {
                ArtworkImage(
                    artworkPath = track.artworkPath,
                    fallbackFilePath = track.filePath,
                    fallbackContentUri = track.contentUri,
                    size = 360.dp,
                    cornerRadius = 0.dp,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle deep-water inner vignette framing the artwork
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.34f)
                                )
                            )
                        )
                )

                // Architectural curved crown meniscus highlight & bottom internal caustic glow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Sleek curved specular crown arc (NOT a bulky white sticker oval)
                    val crownArcPath = Path().apply {
                        moveTo(w * 0.26f, h * 0.22f)
                        quadraticTo(w * 0.50f, h * 0.08f, w * 0.74f, h * 0.22f)
                    }
                    drawPath(
                        path = crownArcPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.52f),
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        ),
                        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Subtle diagonal glass refraction sheen
                    drawRect(
                        brush = Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.14f),
                            0.32f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1.0f to accent.copy(alpha = 0.16f),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        )
                    )
                }
            }

            // Whisper-thin prismatic dispersion rim hugging the vessel contour
            Canvas(modifier = Modifier.fillMaxSize()) {
                val innerPath = createLiquidDropletPath(size, morphPhase, animatedIntensity, scaleFactor = 0.85f)
                drawPath(
                    path = innerPath,
                    brush = Brush.sweepGradient(
                        0.0f to Color.White.copy(alpha = 0.62f),
                        0.22f to accent.copy(alpha = 0.34f),
                        0.48f to Color.White.copy(alpha = 0.12f),
                        0.76f to primary.copy(alpha = 0.42f),
                        1.0f to Color.White.copy(alpha = 0.62f)
                    ),
                    style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * Abyssal twilight caustic backdrop with expanding hydro-ripple arcs reacting to playback state.
 */
@Composable
fun LiquidDropletBackground(
    track: TrackEntity,
    palette: ExtractedPalette,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquidBgAbyss")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgDrift"
    )
    val ripplePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bgRipple"
    )
    val rippleAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.25f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "bgRippleAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF04070F))
    ) {
        ArtworkImage(
            artworkPath = track.artworkPath,
            fallbackFilePath = track.filePath,
            fallbackContentUri = track.contentUri,
            size = 900.dp,
            cornerRadius = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .blur(72.dp)
                .alpha(0.32f)
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val focalCenter = Offset(w * 0.5f, h * 0.36f)

            // Two slow-drifting curved caustic blooms anchored by track palette
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryColor.copy(alpha = 0.44f),
                        palette.primaryColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.26f + 0.34f * drift), h * (0.24f + 0.12f * drift)),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * (0.26f + 0.34f * drift), h * (0.24f + 0.12f * drift))
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.lightAccent.copy(alpha = 0.30f),
                        palette.secondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.76f - 0.30f * drift), h * (0.58f + 0.10f * drift)),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * (0.76f - 0.30f * drift), h * (0.58f + 0.10f * drift))
            )

            // 3 delicate expanding hydro-ripple arcs centered behind the droplet vessel
            val maxR = min(w, h) * 0.92f
            for (i in 0 until 3) {
                val p = (ripplePhase + i / 3f) % 1f
                val radius = min(w, h) * 0.28f + p * maxR
                val a = (sin(p * PI.toFloat()).coerceAtLeast(0f)).pow(1.4f) * 0.13f * rippleAlpha
                drawCircle(
                    color = palette.lightAccent.copy(alpha = a),
                    radius = radius,
                    center = focalCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Abyssal glass vignette guaranteeing crisp typography contrast from top to bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF03060E).copy(alpha = 0.56f),
                        0.28f to Color(0xFF03060E).copy(alpha = 0.14f),
                        0.62f to Color(0xFF03060E).copy(alpha = 0.54f),
                        1.0f to Color(0xFF02040A).copy(alpha = 0.94f)
                    )
                )
        )
    }
}

/**
 * Capillary wave seekbar featuring a flowing surface-tension progress ribbon,
 * sculpted vertical tear-bead handle, and floating translucent scrub time bubble.
 */
@Composable
fun LiquidDropletSeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val actualFraction = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    val displayFraction = if (isDragging) dragFraction else actualFraction
    val currentPos = if (isDragging) (dragFraction * safeDuration).toLong() else positionMs
    val remainingMs = (durationMs - currentPos).coerceAtLeast(0L)

    val waveAmp by animateFloatAsState(
        targetValue = if (isPlaying || isDragging) 1f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "capillaryWaveAmp"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "capillaryWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "capillaryPhase"
    )

    val handleW by animateDpAsState(
        targetValue = if (isDragging) 11.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "tearBeadW"
    )
    val handleH by animateDpAsState(
        targetValue = if (isDragging) 24.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "tearBeadH"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat()
                        if (w > 0f) {
                            onSeek(((offset.x / w).coerceIn(0f, 1f) * safeDuration).toLong())
                        }
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            isDragging = false
                            onSeek((dragFraction * safeDuration).toLong())
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val progressW = totalWidthPx * displayFraction
            val density = LocalDensity.current

            if (isDragging) {
                val bubbleOffsetX = (progressW - with(density) { 26.dp.toPx() })
                    .coerceIn(0f, (totalWidthPx - with(density) { 52.dp.toPx() }).coerceAtLeast(0f))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(bubbleOffsetX.roundToInt(), -with(density) { 28.dp.toPx() }.roundToInt()) }
                        .clip(CircleShape)
                        .background(Color(0xD90E1422))
                        .border(0.75.dp, accentColor.copy(alpha = 0.50f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = formatMsToTime(currentPos),
                        fontFamily = AppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val midY = size.height * 0.5f
                val tubeH = 4.dp.toPx()
                val tubeR = tubeH * 0.5f

                // Unplayed capillary glass groove
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(0f, midY - tubeR),
                    size = Size(size.width, tubeH),
                    cornerRadius = CornerRadius(tubeR, tubeR)
                )
                // Upper hairline glass glint along canal
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(tubeR, midY - tubeR + 0.6.dp.toPx()),
                    end = Offset(size.width - tubeR, midY - tubeR + 0.6.dp.toPx()),
                    strokeWidth = 0.7.dp.toPx()
                )

                // Active flowing liquid ribbon with subtle capillary wave
                if (progressW > 2f) {
                    val activePath = Path()
                    val step = 6f
                    val amp = 1.9.dp.toPx() * waveAmp
                    var x = 0f
                    activePath.moveTo(0f, midY)
                    while (x < progressW) {
                        val edgeFade = ((progressW - x) / 28f).coerceIn(0f, 1f) * (x / 18f).coerceIn(0f, 1f)
                        val y = midY + sin(x * 0.055f - wavePhase) * amp * edgeFade
                        activePath.lineTo(x, y)
                        x += step
                    }
                    activePath.lineTo(progressW, midY)

                    drawPath(
                        path = activePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.48f),
                                accentColor,
                                Color.White.copy(alpha = 0.96f)
                            ),
                            startX = 0f,
                            endX = progressW
                        ),
                        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Vertical tear-bead scrubber handle
                val tx = progressW.coerceIn(handleW.toPx() * 0.5f, (size.width - handleW.toPx() * 0.5f).coerceAtLeast(handleW.toPx() * 0.5f))
                val hw = handleW.toPx()
                val hh = handleH.toPx()

                // Soft glowing meniscus halo behind bead
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = if (isDragging) 0.52f else 0.30f), Color.Transparent),
                        center = Offset(tx, midY),
                        radius = hh * 0.95f
                    ),
                    radius = hh * 0.95f,
                    center = Offset(tx, midY)
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, accentColor, lerpColor(accentColor, Color.White, 0.25f)),
                        startY = midY - hh * 0.5f,
                        endY = midY + hh * 0.5f
                    ),
                    topLeft = Offset(tx - hw * 0.5f, midY - hh * 0.5f),
                    size = Size(hw, hh),
                    cornerRadius = CornerRadius(hw * 0.5f, hw * 0.5f)
                )
                // Crisp specular dot near top of tear bead
                drawCircle(
                    color = Color.White,
                    radius = hw * 0.22f,
                    center = Offset(tx - hw * 0.14f, midY - hh * 0.22f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMsToTime(currentPos),
                fontFamily = AppFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                color = Color.White.copy(alpha = 0.78f)
            )
            Text(
                text = "-${formatMsToTime(remainingMs)}",
                fontFamily = AppFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                color = Color.White.copy(alpha = 0.50f)
            )
        }
    }
}

/**
 * Completely redesigned Liquid Droplet playback control trio:
 * - Side Skip pebbles: sleek translucent glass capsules with bespoke geometric skip-bar icons
 * - Center Play/Pause: suspended liquid-mercury lens orb with clean specular crown highlight
 */
@Composable
fun LiquidDropletPlaybackControls(
    isPlaying: Boolean,
    palette: ExtractedPalette,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    onSeek: (Long) -> Unit = {},
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = palette.lightAccent,
    deepPrimaryColor: Color = palette.primaryColor,
) {
    val orbCornerDp by animateDpAsState(
        targetValue = if (isPlaying) 30.dp else 42.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "playOrbMorph"
    )
    val playIconTint = if (ColorUtils.calculateLuminance(lerpColor(deepPrimaryColor, accentColor, 0.35f).toArgb()) > 0.54) {
        Color(0xFF060B18)
    } else {
        Color.White
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Previous Pebble
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 54.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 20.dp, bottomEnd = 20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f))
                    ),
                    shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 20.dp, bottomEnd = 20.dp)
                )
                .bounceSeekHoldClick(
                    scaleDown = 0.86f,
                    isForward = false,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    onClick = onPrevious
                )
                .testTag("droplet_prev_button")
                .semantics { contentDescription = "Previous track" },
            contentAlignment = Alignment.Center
        ) {
            DropletSkipIcon(
                isNext = false,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(24.dp)
            )
        }

        // Center Commanding Suspended Liquid-Mercury Orb
        Box(
            modifier = Modifier.size(92.dp),
            contentAlignment = Alignment.Center
        ) {

            val orbShape = RoundedCornerShape(orbCornerDp)
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                    .clip(orbShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                lerpColor(accentColor, Color.White, 0.22f),
                                deepPrimaryColor,
                                lerpColor(deepPrimaryColor, Color(0xFF060B18), 0.30f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(140f, 180f)
                        )
                    )
                    .border(
                        width = 1.1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.82f),
                                accentColor.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.14f)
                            )
                        ),
                        shape = orbShape
                    )
                    .testTag("droplet_play_pause_button")
                    .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
                contentAlignment = Alignment.Center
            ) {
                // Sculpted crown specular highlight arc inside orb
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val crown = Path().apply {
                        moveTo(w * 0.24f, h * 0.26f)
                        quadraticTo(w * 0.50f, h * 0.08f, w * 0.76f, h * 0.26f)
                    }
                    drawPath(
                        path = crown,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.58f), Color.Transparent)
                        ),
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                MorphingPlayPauseIcon(
                    isPlaying = isPlaying,
                    tint = playIconTint,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // Next Pebble
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 54.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 28.dp, bottomEnd = 28.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f))
                    ),
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 28.dp, bottomEnd = 28.dp)
                )
                .bounceSeekHoldClick(
                    scaleDown = 0.86f,
                    isForward = true,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    onClick = onNext
                )
                .testTag("droplet_next_button")
                .semantics { contentDescription = "Next track" },
            contentAlignment = Alignment.Center
        ) {
            DropletSkipIcon(
                isNext = true,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun LiquidDropletVolumeBar(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVol = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var currentVol by remember {
        mutableIntStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2))
    }
    var dragFraction by remember { mutableFloatStateOf(currentVol.toFloat() / maxVol) }
    var isDragging by remember { mutableStateOf(false) }

    DisposableEffect(context, audioManager) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                if (!isDragging) {
                    val v = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVol
                    currentVol = v
                    dragFraction = (v.toFloat() / maxVol).coerceIn(0f, 1f)
                }
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    val fraction = if (isDragging) dragFraction else (currentVol.toFloat() / maxVol).coerceIn(0f, 1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DropletVolumeIcon(
            muted = fraction <= 0.01f,
            loud = false,
            tint = Color.White.copy(alpha = 0.56f),
            modifier = Modifier.size(16.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
                .pointerInput(maxVol) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val v = (f * maxVol).roundToInt().coerceIn(0, maxVol)
                        currentVol = v
                        dragFraction = f
                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
                    }
                }
                .pointerInput(maxVol) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            dragFraction = f
                            val v = (f * maxVol).roundToInt().coerceIn(0, maxVol)
                            currentVol = v
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val f = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            dragFraction = f
                            val v = (f * maxVol).roundToInt().coerceIn(0, maxVol)
                            currentVol = v
                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midY = size.height * 0.5f
                val h = if (isDragging) 4.6.dp.toPx() else 3.4.dp.toPx()
                val r = h * 0.5f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(0f, midY - r),
                    size = Size(size.width, h),
                    cornerRadius = CornerRadius(r, r)
                )
                val fillW = (size.width * fraction).coerceAtLeast(0f)
                if (fillW > 1f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.65f), accentColor)
                        ),
                        topLeft = Offset(0f, midY - r),
                        size = Size(fillW, h),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
            }
        }

        DropletVolumeIcon(
            muted = false,
            loud = true,
            tint = Color.White.copy(alpha = 0.68f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun DropletGlassIconOrb(
    onClick: () -> Unit,
    accentColor: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isEmphasized: Boolean = false,
    emphasizedColor: Color = accentColor,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = if (isEmphasized) {
                        listOf(emphasizedColor.copy(alpha = 0.24f), emphasizedColor.copy(alpha = 0.10f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
                    }
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = if (isEmphasized) {
                        listOf(emphasizedColor.copy(alpha = 0.56f), emphasizedColor.copy(alpha = 0.14f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
                    }
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentColor.copy(alpha = 0.28f)),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/* ============================================================================
 * BESPOKE GEOMETRIC HYDRO-OPTICS ICONOGRAPHY (PURE COMPOSE CANVAS)
 * ============================================================================ */

@Composable
private fun DropletChevronDownIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.66f)
            lineTo(w * 0.78f, h * 0.36f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun DropletQueueIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.9.dp.toPx()
        drawLine(tint, Offset(w * 0.16f, h * 0.26f), Offset(w * 0.84f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.82f), Offset(w * 0.16f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.68f), Offset(w * 0.16f, h * 0.74f), Offset(w * 0.52f, h * 0.74f), sw, StrokeCap.Round)
        drawCircle(tint, radius = 2.1.dp.toPx(), center = Offset(w * 0.78f, h * 0.74f))
    }
}

@Composable
private fun DropletThreeBeadsIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val r = 2.0.dp.toPx()
        drawCircle(tint, radius = r, center = Offset(cx, size.height * 0.25f))
        drawCircle(tint.copy(alpha = 0.84f), radius = r, center = Offset(cx, size.height * 0.50f))
        drawCircle(tint.copy(alpha = 0.68f), radius = r, center = Offset(cx, size.height * 0.75f))
    }
}

@Composable
private fun DropletHeartDropIcon(isFilled: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.82f)
            cubicTo(w * 0.12f, h * 0.56f, w * 0.10f, h * 0.22f, w * 0.32f, h * 0.22f)
            cubicTo(w * 0.42f, h * 0.22f, w * 0.48f, h * 0.29f, w * 0.50f, h * 0.35f)
            cubicTo(w * 0.52f, h * 0.29f, w * 0.58f, h * 0.22f, w * 0.68f, h * 0.22f)
            cubicTo(w * 0.90f, h * 0.22f, w * 0.88f, h * 0.56f, w * 0.50f, h * 0.82f)
            close()
        }
        if (isFilled) {
            drawPath(path = path, color = tint)
        } else {
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun DropletSkipIcon(isNext: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dir = if (isNext) 1f else -1f
        val barX = if (isNext) w * 0.76f else w * 0.24f
        val triTipX = if (isNext) w * 0.64f else w * 0.36f
        val triBaseX = if (isNext) w * 0.26f else w * 0.74f

        val triangle = Path().apply {
            moveTo(triBaseX, h * 0.24f)
            lineTo(triTipX, h * 0.50f)
            lineTo(triBaseX, h * 0.76f)
            close()
        }
        drawPath(path = triangle, color = tint)
        drawLine(
            color = tint,
            start = Offset(barX, h * 0.24f),
            end = Offset(barX, h * 0.76f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Subtle tiny water-drop bead accent indicating skip momentum
        drawCircle(
            color = tint.copy(alpha = 0.45f),
            radius = 1.2.dp.toPx(),
            center = Offset(triBaseX - dir * w * 0.10f, h * 0.50f)
        )
    }
}

@Composable
private fun DropletVolumeIcon(muted: Boolean, loud: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val speaker = Path().apply {
            moveTo(w * 0.14f, h * 0.40f)
            lineTo(w * 0.32f, h * 0.40f)
            lineTo(w * 0.54f, h * 0.22f)
            lineTo(w * 0.54f, h * 0.78f)
            lineTo(w * 0.32f, h * 0.60f)
            lineTo(w * 0.14f, h * 0.60f)
            close()
        }
        drawPath(path = speaker, color = tint)
        val sw = 1.5.dp.toPx()
        if (muted) {
            drawLine(tint, Offset(w * 0.68f, h * 0.38f), Offset(w * 0.88f, h * 0.62f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.88f, h * 0.38f), Offset(w * 0.68f, h * 0.62f), sw, StrokeCap.Round)
        } else {
            val arc1 = Path().apply {
                moveTo(w * 0.66f, h * 0.36f)
                quadraticTo(w * 0.76f, h * 0.50f, w * 0.66f, h * 0.64f)
            }
            drawPath(arc1, color = tint, style = Stroke(sw, cap = StrokeCap.Round))
            if (loud) {
                val arc2 = Path().apply {
                    moveTo(w * 0.78f, h * 0.24f)
                    quadraticTo(w * 0.94f, h * 0.50f, w * 0.78f, h * 0.76f)
                }
                drawPath(arc2, color = tint, style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
    }
}
