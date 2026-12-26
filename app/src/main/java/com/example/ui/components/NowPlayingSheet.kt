package com.example.ui.components

import android.content.BroadcastReceiver
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
import com.example.ui.theme.AppFontFamily
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import com.example.ui.glass.LiquidGlassAlertDialog
import com.example.ui.glass.LiquidGlassSheetContainer
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.materialYouDarkAccentSurface
import com.example.ui.theme.ExtractedPalette
import com.liquidglass.LiquidGlassStyle as EngineGlassStyle
import com.liquidglass.LiquidGlassSurface as EngineLiquidGlassSurface
import com.liquidglass.LocalLiquidGlassScene
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive tactile squish-and-pop bounce effect on clicking playback control buttons.
 * Enhanced with high-response spring animation and haptic feedback for a remarkable touch feel.
 */
@Composable
fun Modifier.bounceClick(
    scaleDown: Float = 0.84f,
    onClick: () -> Unit
): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    isPressed = true
                    try {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    } catch (_: Exception) {}
                    val released = tryAwaitRelease()
                    isPressed = false
                    if (released) {
                        try {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        } catch (_: Exception) {}
                        currentOnClick()
                    }
                }
            )
        }
}

/**
 * Interactive tactile bounce button for playback controls (Previous / Next).
 * - Quick tap: triggers normal onClick (skip to previous or next song).
 * - Tap and hold: intelligently triggers continuous rewinding or fast-forwarding.
 * - The longer it is held, the faster the progress moves/accelerates.
 */
@Composable
fun Modifier.bounceSeekHoldClick(
    scaleDown: Float = 0.84f,
    isForward: Boolean,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    onClick: () -> Unit
): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestDurationMs by rememberUpdatedState(durationMs)
    var isPressed by remember { mutableStateOf(false) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bounceSeekScale"
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(isForward) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                isPressed = true
                try {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                } catch (_: Exception) {}

                val pressStart = System.currentTimeMillis()
                var isHolding = false
                val seekJob = coroutineScope.launch {
                    delay(260L)
                    isHolding = true
                    try {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    } catch (_: Exception) {}

                    var currentSeekPos = latestPositionMs
                    val totalDuration = latestDurationMs.coerceAtLeast(1L)

                    while (true) {
                        val holdDurationSec = (System.currentTimeMillis() - pressStart - 260L).coerceAtLeast(0L) / 1000f
                        // Progressively accelerate speed: starting at ~1s per step, ramping up quadratically
                        val speedMultiplier = 1f + holdDurationSec * 2.2f + (holdDurationSec * holdDurationSec) * 0.6f
                        val stepMs = (800L * speedMultiplier).toLong().coerceIn(600L, 25000L)

                        if (isForward) {
                            currentSeekPos = (currentSeekPos + stepMs).coerceAtMost(totalDuration)
                        } else {
                            currentSeekPos = (currentSeekPos - stepMs).coerceAtLeast(0L)
                        }
                        currentOnSeek(currentSeekPos)
                        delay(75L)
                    }
                }

                // Wait for release or cancellation
                var releasePointer: androidx.compose.ui.input.pointer.PointerInputChange? = null
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        releasePointer = change
                        break
                    }
                }

                seekJob.cancel()
                isPressed = false

                if (!isHolding) {
                    releasePointer?.consume()
                    try {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    } catch (_: Exception) {}
                    currentOnClick()
                } else {
                    releasePointer?.consume()
                    try {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    } catch (_: Exception) {}
                }
            }
        }
}

/**
 * Three-dot option button with faint colored/less opacity small circular orb background container
 */
@Composable
fun NowPlayingOptionButton(
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    tint: Color = Color.White.copy(alpha = 0.90f),
    backgroundColor: Color = Color.White.copy(alpha = 0.08f),
    borderColor: Color = Color.White.copy(alpha = 0.12f)
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(BorderStroke(0.8.dp, borderColor), CircleShape)
            .bounceClick(scaleDown = 0.85f, onClick = onOpenMenu),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = "Options",
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun NowPlayingStarButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    activeColor: Color = Color(0xFFFF2A55),
    inactiveColor: Color = Color.White.copy(alpha = 0.88f)
) {
    NowPlayingFavoriteHeartButton(
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        modifier = modifier,
        size = size,
        iconSize = iconSize,
        activeColor = activeColor,
        inactiveColor = inactiveColor
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    track: TrackEntity,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    settings: UserSettings,
    palette: ExtractedPalette,
    queue: List<TrackEntity>,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onDismiss: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onPlayTrack: (TrackEntity) -> Unit = {},
    onReorderQueue: ((Int, Int) -> Unit)? = null,
    onRemoveFromQueue: ((String) -> Pair<Int, TrackEntity>?)? = null,
    onRestoreQueueTrack: ((Int, TrackEntity) -> Unit)? = null,
    onMoveQueueTrackToNext: ((String) -> Boolean)? = null,
    onSaveQueueAsPlaylist: ((String, List<String>) -> Unit)? = null,
    sleepTimerRemainingSec: Int? = null,
    sleepTimerEndOfTrack: Boolean = false,
    onStartSleepTimer: ((Int) -> Unit)? = null,
    onToggleSleepTimerEndOfTrack: ((Boolean) -> Unit)? = null,
    onCancelSleepTimer: (() -> Unit)? = null,
    trackTransitionDirection: Int = 1
) {
    var showQueue by remember { mutableStateOf(false) }
    var showSpeedPitch by remember { mutableStateOf(false) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var showKaraokeStage by remember { mutableStateOf(false) }
    var lyricsReloadCounter by remember { mutableIntStateOf(0) }
    var flyingPopupText by remember { mutableStateOf<String?>(null) }

    val syncedLyricsState = rememberTrackSyncedLyrics(
        track = track,
        reloadKey = lyricsReloadCounter
    )

    LaunchedEffect(flyingPopupText) {
        if (flyingPopupText != null) {
            delay(1400)
            flyingPopupText = null
        }
    }

    var verticalSwipeAccumulator by remember { mutableFloatStateOf(0f) }
    val sheetOffsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    var dragAnimationJob by remember { mutableStateOf<Job?>(null) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(Unit) {
        dragAnimationJob?.cancel()
        sheetOffsetY.snapTo(0f)
    }

    LaunchedEffect(track.id) {
        dragAnimationJob?.cancel()
        sheetOffsetY.snapTo(0f)
    }

    val dragFraction = (sheetOffsetY.value / 700f).coerceIn(0f, 1f)
    val dynamicCornerRadius = (dragFraction * 32f).dp
    val dynamicScale = (1f - (dragFraction * 0.08f)).coerceIn(0.88f, 1f)
    val dynamicAlpha = (1f - (dragFraction * 0.35f)).coerceIn(0f, 1f)

    // Dynamic Material You color extraction with exact RGB & HSB levels matching artist details play button
    val animatedPrimary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "npPrimaryAnim"
    )
    val animatedSurface by animateColorAsState(
        targetValue = palette.surfaceColor,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "npSurfaceAnim"
    )
    val animatedBackground by animateColorAsState(
        targetValue = palette.backgroundColor,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "npBgAnim"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "npSecondaryAnim"
    )

    val saturatedHeartAccent = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        if (hsl[1] <= 0.08f) {
            Color(0xFFE2E8F0) // Clean neutral silver for monochrome artworks
        } else {
            Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 1.35f).coerceIn(0.85f, 1.0f), hsl[2].coerceIn(0.48f, 0.60f))))
        }
    }

    val isMinimalOrEclipse = settings.playerTheme == "minimal" || settings.playerTheme == "eclipse" || settings.playerTheme == "yandex" || settings.playerTheme == "fluid"
    val isMaterialDefault = settings.playerTheme == "aurum" || settings.playerTheme.isBlank() || settings.playerTheme == "default"
    val isAdaptiveBlur = settings.playerTheme == "vinyl"
    val isImmersive = settings.playerTheme == "immersive"

    val isLightBgPalette = !palette.isDark || palette.isCloseToWhite || ColorUtils.calculateLuminance(palette.backgroundColor.toArgb()) > 0.45f

    // Gentle Material Default reversed gradient curve (exclusive to Material Default player style):
    // Vice versa / opposite appearance: lighter accent on top, richer accent at bottom.
    // Extremely gentle, velvety, and smooth transitions to avoid heavy or harsh gradient differences.
    val materialDefaultReversedGentleCurveBrush = remember(animatedPrimary, animatedSecondary, animatedBackground, isLightBgPalette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(animatedPrimary.toArgb(), hsl)
        val hue = hsl[0]
        val sat = hsl[1]
        val light = hsl[2]

        val isAchromatic = sat <= 0.08f || (Math.abs(animatedPrimary.red - animatedPrimary.blue) < 0.04f && Math.abs(animatedPrimary.red - animatedPrimary.green) < 0.04f && sat <= 0.14f)

        val lighterAccentTop: Color
        val richerAccentBottom: Color

        if (isAchromatic) {
            // Strictly neutral greyscale: ZERO saturation, locked 0.0f hue, no shift to blueish, yellowish, or brownish
            val topLight = (light * 0.35f + 0.16f).coerceIn(0.18f, 0.30f)
            val botLight = (light * 0.25f + 0.06f).coerceIn(0.08f, 0.14f)
            lighterAccentTop = Color(ColorUtils.HSLToColor(floatArrayOf(0f, 0f, topLight)))
            richerAccentBottom = Color(ColorUtils.HSLToColor(floatArrayOf(0f, 0f, botLight)))
        } else if (isLightBgPalette) {
            // Lighter pastel wash on top, slightly richer pastel at bottom for genuinely light seed colors
            val topSat = (sat * 0.50f + 0.15f).coerceIn(0.20f, 0.45f)
            val topLight = (light * 0.15f + 0.82f).coerceIn(0.88f, 0.94f)
            lighterAccentTop = Color(ColorUtils.HSLToColor(floatArrayOf(hue, topSat, topLight)))

            val botSat = (sat * 0.90f + 0.22f).coerceIn(0.42f, 0.75f)
            val botLight = (light * 0.25f + 0.62f).coerceIn(0.74f, 0.83f)
            richerAccentBottom = Color(ColorUtils.HSLToColor(floatArrayOf(hue, botSat, botLight)))
        } else {
            // Richer-toned palette: Maintains deep, saturated, atmospheric richness without becoming pale or muddy
            val isRichYellowGold = hue in 35.0f..72.0f && sat >= 0.38f
            val isRichRed = (hue in 340.0f..360.0f || hue in 0.0f..25.0f) && sat >= 0.38f

            val topSat = (sat * 0.90f + 0.05f).coerceIn(0.40f, 0.85f)
            val topLight = if (isRichYellowGold) {
                (light * 0.28f + 0.14f).coerceIn(0.20f, 0.32f) // warm golden glow, NOT pale yellow
            } else {
                (light * 0.36f + 0.16f).coerceIn(0.18f, 0.32f)
            }
            lighterAccentTop = Color(ColorUtils.HSLToColor(floatArrayOf(hue, topSat, topLight)))

            // Richer, deeper accent at bottom anchored around playback controls
            val botSat = if (isRichYellowGold || isRichRed) {
                (sat * 1.10f + 0.10f).coerceIn(0.65f, 0.98f)
            } else {
                (sat * 1.12f + 0.08f).coerceIn(0.55f, 0.96f)
            }
            val botLight = if (isRichYellowGold) {
                (light * 0.22f + 0.06f).coerceIn(0.12f, 0.18f) // deep rich golden amber
            } else if (isRichRed) {
                (light * 0.22f + 0.05f).coerceIn(0.10f, 0.16f) // deep velvet ruby/crimson
            } else {
                (light * 0.28f + 0.07f).coerceIn(0.10f, 0.17f)
            }
            richerAccentBottom = Color(ColorUtils.HSLToColor(floatArrayOf(hue, botSat, botLight)))
        }

        // Gentle, seamless curve:
        // Top: Lighter accent (soft glow)
        // Mid: Smooth, transparent blending into animated background
        // Bottom: Richer accent (deep atmospheric warmth)
        Brush.verticalGradient(
            0.0f to lighterAccentTop.copy(alpha = if (isLightBgPalette) 0.32f else 0.26f),
            0.32f to lighterAccentTop.copy(alpha = if (isLightBgPalette) 0.15f else 0.12f),
            0.55f to animatedBackground.copy(alpha = 0.0f),
            0.78f to richerAccentBottom.copy(alpha = if (isLightBgPalette) 0.20f else 0.22f),
            1.0f to richerAccentBottom.copy(alpha = if (isLightBgPalette) 0.38f else 0.38f)
        )
    }

    // Remarkable dynamic Material You background gradient curve for Minimal, Eclipse, and Fluid Wave styles
    val remarkableGradientBrush = remember(animatedPrimary, animatedSecondary, animatedBackground, isLightBgPalette) {
        Brush.verticalGradient(
            0.0f to animatedPrimary.copy(alpha = if (isLightBgPalette) 0.42f else 0.65f),
            0.26f to animatedPrimary.copy(alpha = if (isLightBgPalette) 0.28f else 0.40f),
            0.54f to animatedSecondary.copy(alpha = if (isLightBgPalette) 0.18f else 0.24f),
            0.82f to animatedBackground.copy(alpha = 0.92f),
            1.0f to animatedBackground
        )
    }

    val customThemeBrush = when {
        isImmersive -> null
        isMinimalOrEclipse -> remarkableGradientBrush
        isMaterialDefault -> materialDefaultReversedGentleCurveBrush
        else -> null
    }

    val dynamicM3Scheme = remember(palette) {
        palette.toMaterial3ColorScheme(isDarkTheme = true)
    }

    MaterialTheme(colorScheme = dynamicM3Scheme) {
        val baseBoxModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = sheetOffsetY.value
                scaleX = dynamicScale
                scaleY = dynamicScale
                alpha = dynamicAlpha
                shape = RoundedCornerShape(dynamicCornerRadius)
                clip = true
            }
            .then(
                if (isAdaptiveBlur) Modifier.background(Color.Black)
                else Modifier.background(animatedBackground)
            )

        val boxModifier = if (customThemeBrush != null) {
            baseBoxModifier.background(customThemeBrush)
        } else {
            baseBoxModifier
        }

        Box(
            modifier = boxModifier
            .pointerInput(Unit) {
                var velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        dragAnimationJob?.cancel()
                        verticalSwipeAccumulator = 0f
                        velocityTracker.resetTracking()
                    },
                    onDragEnd = {
                        val velocityY = velocityTracker.calculateVelocity().y
                        val currentY = sheetOffsetY.value
                        val shouldDismiss = currentY > 130f || (currentY > 35f && velocityY > 450f) || velocityY > 950f
                        val shouldOpenQueue = verticalSwipeAccumulator < -80f || velocityY < -600f

                        dragAnimationJob?.cancel()
                        if (shouldDismiss) {
                            currentOnDismiss()
                        } else {
                            dragAnimationJob = coroutineScope.launch {
                                try {
                                    if (shouldOpenQueue) {
                                        showQueue = true
                                    }
                                    sheetOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                } catch (_: Exception) {
                                    sheetOffsetY.snapTo(0f)
                                } finally {
                                    verticalSwipeAccumulator = 0f
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        dragAnimationJob?.cancel()
                        dragAnimationJob = coroutineScope.launch {
                            try {
                                sheetOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            } catch (_: Exception) {
                                sheetOffsetY.snapTo(0f)
                            } finally {
                                verticalSwipeAccumulator = 0f
                            }
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        verticalSwipeAccumulator += dragAmount
                        dragAnimationJob?.cancel()
                        dragAnimationJob = coroutineScope.launch {
                            sheetOffsetY.snapTo((sheetOffsetY.value + dragAmount).coerceAtLeast(0f))
                        }
                    }
                )
            }
    ) {
        if (settings.playerTheme == "eclipse" || settings.playerTheme == "yandex") {
            EclipseNeumorphicNowPlayingLayout(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                settings = settings,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
                onOpenLyrics = { showLyricsDialog = true },
                onOpenSpeedPitch = { showSpeedPitch = true },
                onOpenEqualizer = onOpenEqualizer,
                onOpenQueue = { showQueue = true },
                onUpdateSettings = onUpdateSettings,
                onOpenArtist = onOpenArtist,
                onDismiss = onDismiss,
                sleepTimerRemainingSec = sleepTimerRemainingSec,
                sleepTimerEndOfTrack = sleepTimerEndOfTrack,
                onStartSleepTimer = onStartSleepTimer,
                onToggleSleepTimerEndOfTrack = onToggleSleepTimerEndOfTrack,
                onCancelSleepTimer = onCancelSleepTimer
            )
        } else if (settings.playerTheme == "aurora") {
            GlassAuroraNowPlayingLayout(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                settings = settings,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
                onOpenSpeedPitch = { showSpeedPitch = true },
                onOpenEqualizer = onOpenEqualizer,
                onOpenQueue = { showQueue = true },
                onUpdateSettings = onUpdateSettings,
                onOpenArtist = onOpenArtist,
                onDismiss = onDismiss,
                trackTransitionDirection = trackTransitionDirection
            )
        } else if (settings.playerTheme == "fluid") {
            FluidWaveNowPlayingLayout(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                settings = settings,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
                onOpenSpeedPitch = { showSpeedPitch = true },
                onOpenEqualizer = onOpenEqualizer,
                onOpenQueue = { showQueue = true },
                onUpdateSettings = onUpdateSettings,
                onOpenArtist = onOpenArtist,
                onDismiss = onDismiss,
                trackTransitionDirection = trackTransitionDirection
            )
        } else if (settings.playerTheme == "cassette") {
            RetroCassetteNowPlayingLayout(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                settings = settings,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
                onOpenSpeedPitch = { showSpeedPitch = true },
                onOpenEqualizer = onOpenEqualizer,
                onOpenQueue = { showQueue = true },
                onUpdateSettings = onUpdateSettings,
                onOpenArtist = onOpenArtist,
                onDismiss = onDismiss
            )
        } else if (settings.playerTheme == "minimal") {
            MinimalPureNowPlayingLayout(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                settings = settings,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
                onOpenSpeedPitch = { showSpeedPitch = true },
                onOpenEqualizer = onOpenEqualizer,
                onOpenQueue = { showQueue = true },
                onUpdateSettings = onUpdateSettings,
                onOpenArtist = onOpenArtist,
                onDismiss = onDismiss
            )
        } else if (settings.playerTheme == "vinyl") {
            VinylModernNowPlayingLayout(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                settings = settings,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
                onOpenLyrics = { showSpeedPitch = true },
                onOpenEqualizer = onOpenEqualizer,
                onOpenQueue = { showQueue = true },
                onUpdateSettings = onUpdateSettings,
                onOpenArtist = onOpenArtist,
                onDismiss = onDismiss
            )
        } else if (settings.playerTheme == "immersive") {
            LiquidDropletNowPlayingLayout(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                settings = settings,
                palette = palette,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
                onOpenLyrics = { showLyricsDialog = true },
                onOpenSpeedPitch = { showSpeedPitch = true },
                onOpenEqualizer = onOpenEqualizer,
                onOpenQueue = { showQueue = true },
                onUpdateSettings = onUpdateSettings,
                onOpenArtist = onOpenArtist,
                onDismiss = onDismiss,
                onPlaybackModeChanged = { label -> flyingPopupText = label }
            )
        } else {
            // Liquid Droplet Background: Material You liquid/water glass blur
            if (settings.playerTheme == "immersive") {
                LiquidDropletBackground(
                    track = track,
                    palette = palette,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Sleek top grabber pill
                if (settings.playerTheme == "immersive") {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp, bottom = 8.dp)
                            .width(36.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.35f))
                            .clickable { onDismiss() }
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Theme Content Body (Properly centered flexible upper canvas, double tap = play/pause, gesture swipe)
                val isAurumGlass = settings.playerTheme == "aurum" || settings.playerTheme.isBlank() || settings.playerTheme !in listOf("vinyl", "immersive", "minimal", "cassette", "fluid", "aurora")

                if (isAurumGlass) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AurumStandardThemeContent(
                            track = track,
                            isPlaying = isPlaying,
                            onPrevious = onPrevious,
                            onNext = onNext,
                            onTogglePlayPause = onTogglePlayPause,
                            onOpenMenu = onOpenMenu
                        )
                    }
                } else {
                    var artworkSwipeAccumulator by remember { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        onTogglePlayPause()
                                    },
                                    onLongPress = {
                                        onOpenMenu()
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { artworkSwipeAccumulator = 0f },
                                    onDragEnd = {
                                        if (artworkSwipeAccumulator < -80f) {
                                            onNext()
                                        } else if (artworkSwipeAccumulator > 80f) {
                                            onPrevious()
                                        }
                                        artworkSwipeAccumulator = 0f
                                    },
                                    onDragCancel = { artworkSwipeAccumulator = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        artworkSwipeAccumulator += dragAmount
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                                .widthIn(max = 330.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when (settings.playerTheme) {
                                "immersive" -> LiquidDropletThemeContent(track, isPlaying, palette)
                                "cassette" -> CassetteThemeContent(
                                    track = track,
                                    isPlaying = isPlaying,
                                    progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0.35f
                                )
                                "fluid" -> FluidThemeContent(track, isPlaying, palette)
                                else -> AurumStandardThemeContent(track, isPlaying, onPrevious = onPrevious, onNext = onNext, onTogglePlayPause = onTogglePlayPause, onOpenMenu = onOpenMenu)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isAurumGlass) 38.dp else 18.dp))

                val isLightBg = ColorUtils.calculateLuminance(palette.backgroundColor.toArgb()) > 0.45 ||
                    (palette.backgroundColor.red > 0.80f && palette.backgroundColor.green > 0.80f && palette.backgroundColor.blue > 0.80f) ||
                    palette.isCloseToWhite ||
                    !palette.isDark

                val isNearWhiteOrBright = palette.isCloseToWhite || isLightBg

                // Intelligently compute song title text color for Material Default (Aurum) player theme:
                // - Only on near white, brighter toned or close to white artworks with brighter backgrounds:
                //   Title text is in the inverted Material You extracted color with high contrast (palette.button / dynamicHighContrastTone)
                //   matching the playback control buttons, icons, and bars.
                // - On dark/regular/chromatic artworks:
                //   Dynamic vibrant Material You extracted color with high contrast against the dark background.
                val materialDefaultTitleColor = remember(palette, isNearWhiteOrBright) {
                    if (isNearWhiteOrBright) {
                        palette.button // High-contrast inverted Material You color, identical to playback buttons/icons/bars
                    } else {
                        val accentHsl = FloatArray(3)
                        ColorUtils.colorToHSL(palette.accent.toArgb(), accentHsl)
                        val primaryHsl = FloatArray(3)
                        ColorUtils.colorToHSL(palette.primary.toArgb(), primaryHsl)
                        val lightAccentHsl = FloatArray(3)
                        ColorUtils.colorToHSL(palette.lightAccent.toArgb(), lightAccentHsl)

                        val maxChroma = maxOf(accentHsl[1], primaryHsl[1], lightAccentHsl[1])
                        val isNeutralArtwork = maxChroma < 0.14f

                        if (isNeutralArtwork) {
                            Color(0xFFF8FAFC)
                        } else {
                            val bestHsl = listOf(accentHsl, primaryHsl, lightAccentHsl).maxByOrNull { it[1] } ?: primaryHsl
                            val vibrantHue = bestHsl[0]
                            val vibrantSat = (bestHsl[1] * 1.30f).coerceIn(0.68f, 1.0f)
                            val bgArgb = palette.backgroundColor.toArgb()

                            val candidate = Color(ColorUtils.HSLToColor(floatArrayOf(vibrantHue, vibrantSat, 0.76f)))
                            val contrast = ColorUtils.calculateContrast(candidate.toArgb(), bgArgb)
                            if (contrast >= 3.8) candidate else Color(ColorUtils.HSLToColor(floatArrayOf(vibrantHue, vibrantSat, 0.84f)))
                        }
                    }
                }

                val textColorPrimary = materialDefaultTitleColor
                val textColorSecondary = if (isNearWhiteOrBright) palette.textSecondary else Color.White.copy(alpha = if (isAurumGlass) 0.72f else 0.75f)

                // Title, Artist, Star and 3-Dot Options
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedContent(
                            targetState = Pair(track.id, track.title),
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                                 slideInVertically(animationSpec = tween(320, easing = FastOutSlowInEasing)) { height -> height / 3 })
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { height -> -height / 3 }
                                    )
                            },
                            label = "npTitleAnim"
                        ) { (targetTrackId, targetTitle) ->
                            SinglePassMarqueeTitle(
                                text = targetTitle,
                                trackId = targetTrackId,
                                fontSize = if (isAurumGlass) 25.sp else 25.sp,
                                lineHeight = if (isAurumGlass) 30.sp else 30.sp,
                                fontWeight = if (isAurumGlass) FontWeight.SemiBold else FontWeight.Bold,
                                letterSpacing = if (isAurumGlass) 0.35.sp else 0.25.sp,
                                color = textColorPrimary,
                                isCentered = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(if (isAurumGlass) 4.dp else 2.dp))
                        AnimatedContent(
                            targetState = track.artist.ifBlank { "Unknown Artist" },
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                                 slideInVertically(animationSpec = tween(320, easing = FastOutSlowInEasing)) { height -> height / 4 })
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { height -> -height / 4 }
                                    )
                            },
                            label = "npArtistAnim"
                        ) { artistText ->
                            Text(
                                text = artistText,
                                fontSize = if (isAurumGlass) 18.sp else 16.5.sp,
                                lineHeight = if (isAurumGlass) 23.sp else 20.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = if (isAurumGlass) 0.3.sp else 0.2.sp,
                                color = textColorSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    val target = if (artistText.isNotBlank() && !artistText.equals("<unknown>", ignoreCase = true)) artistText else "Unknown Artist"
                                    onOpenArtist(target)
                                }
                            )
                        }
                    }

                    Row(
                        modifier = if (isAurumGlass) Modifier.offset(x = 12.dp, y = 0.dp) else Modifier.offset(x = (-5).dp, y = 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isAurumGlass) 12.dp else 6.dp)
                    ) {
                        // Heart favorite button with filled dynamic saturated accent color
                        NowPlayingStarButton(
                            isFavorite = track.isFavorite,
                            onToggleFavorite = onToggleFavorite,
                            size = if (isAurumGlass) 44.dp else 38.dp,
                            iconSize = if (isAurumGlass) 24.dp else 20.dp,
                            activeColor = saturatedHeartAccent,
                            inactiveColor = if (isNearWhiteOrBright) palette.button.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.88f)
                        )

                        // Three-dot options button with dynamic Material You extracted color
                        val threeDotsTint = if (isNearWhiteOrBright) palette.button else palette.lightAccent
                        NowPlayingOptionButton(
                            onOpenMenu = onOpenMenu,
                            size = if (isAurumGlass) 44.dp else 38.dp,
                            iconSize = if (isAurumGlass) 24.dp else 22.dp,
                            tint = threeDotsTint,
                            backgroundColor = threeDotsTint.copy(alpha = if (isNearWhiteOrBright) 0.14f else 0.10f),
                            borderColor = threeDotsTint.copy(alpha = if (isNearWhiteOrBright) 0.25f else 0.20f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isAurumGlass) 28.dp else 14.dp))

                // Progress and Seek Bar:
                // Inverted high contrast Material You on near white/bright artworks; vibrant Material You on dark artworks
                val activeBarColor = if (isNearWhiteOrBright) palette.button else palette.lightAccent
                if (settings.playerTheme == "fluid") {
                    FluidCapsuleWavySeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        isPlaying = isPlaying,
                        accentColor = activeBarColor,
                        onSeek = onSeek
                    )
                } else if (settings.playerTheme == "immersive") {
                    LiquidDropletSeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        isPlaying = isPlaying,
                        accentColor = activeBarColor,
                        onSeek = onSeek
                    )
                } else if (isAurumGlass) {
                    AurumGlassSeekBar(
                        track = track,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        settings = settings,
                        accentColor = activeBarColor,
                        onSeek = onSeek
                    )
                } else {
                    StandardSeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        accentColor = activeBarColor,
                        trackHeight = 6.dp,
                        onSeek = onSeek
                    )
                }

                Spacer(modifier = Modifier.height(if (isAurumGlass) 18.dp else 18.dp))

                // Themed Playback Control Buttons (Tailored per style)
                ThemeSpecificPlaybackControls(
                    themeId = settings.playerTheme,
                    isPlaying = isPlaying,
                    palette = palette,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    onPrevious = onPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext
                )

                // Volume Control Slider (Device Hardware Buttons Synced)
                if (settings.showVolumeSlider) {
                    Spacer(modifier = Modifier.height(if (isAurumGlass) 16.dp else 18.dp))

                    if (isAurumGlass) {
                        AurumGlassVolumeSlider(
                            accentColor = activeBarColor
                        )
                    } else {
                        CapsuleVolumeSlider(
                            accentColor = activeBarColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            showThumb = settings.playerTheme != "immersive"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isAurumGlass) 18.dp else 20.dp))

                // Bottom Action Bar: Audio Source Circle, Dolby Shuffle/Repeat Pill Button, Equalizer 4-Bars
                val bottomBarTint = if (isNearWhiteOrBright) palette.button else palette.lightAccent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Speed & Pitch Gauge Icon (Dynamic Material You extracted color)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { showSpeedPitch = true },
                        contentAlignment = Alignment.Center
                    ) {
                        SpeedometerGaugeIcon(
                            tint = bottomBarTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // Center: Active Playback Mode Button with playful pop-elastic spring transition
                    val isModeActive = settings.playbackMode != "Off"
                    val targetFaintBgColor = bottomBarTint.copy(
                        alpha = if (isModeActive) (if (isNearWhiteOrBright) 0.18f else 0.14f) else (if (isNearWhiteOrBright) 0.08f else 0.06f)
                    )
                    val faintBgColor by animateColorAsState(
                        targetValue = targetFaintBgColor,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                        label = "npModeBg"
                    )
                    val modeContentTint by animateColorAsState(
                        targetValue = if (isModeActive) bottomBarTint else bottomBarTint.copy(alpha = 0.80f),
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "npModeTint"
                    )
                    val modeLabel = when (settings.playbackMode) {
                        "Shuffle" -> "Shuffle"
                        "Shuffle & Repeat" -> "Shuffle & Repeat"
                        "Repeat All" -> "Repeat All"
                        "Repeat One" -> "Repeat One"
                        else -> "Shuffle"
                    }
                    Box(
                        modifier = Modifier
                            .playbackModePopElastic(settings.playbackMode)
                            .clip(RoundedCornerShape(12.dp))
                            .background(faintBgColor)
                            .bounceClick(scaleDown = 0.82f, onClick = {
                                val nextMode = when (settings.playbackMode) {
                                    "Shuffle" -> "Shuffle & Repeat"
                                    "Shuffle & Repeat" -> "Repeat All"
                                    "Repeat All" -> "Repeat One"
                                    "Repeat One" -> "Off"
                                    else -> "Shuffle"
                                }
                                onUpdateSettings { it.copy(playbackMode = nextMode) }
                                flyingPopupText = when (nextMode) {
                                    "Shuffle" -> "Shuffle"
                                    "Shuffle & Repeat" -> "Shuffle & Repeat"
                                    "Repeat All" -> "Repeat All"
                                    "Repeat One" -> "Repeat One"
                                    else -> "Repeat Off"
                                }
                            })
                            .padding(horizontal = 12.dp, vertical = 6.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            AnimatedContent(
                                targetState = settings.playbackMode,
                                transitionSpec = {
                                    (scaleIn(
                                        initialScale = 0.45f,
                                        animationSpec = spring(dampingRatio = 0.45f, stiffness = 460f)
                                    ) + fadeIn(tween(150))) togetherWith
                                        (scaleOut(
                                            targetScale = 0.5f,
                                            animationSpec = tween(110)
                                        ) + fadeOut(tween(110)))
                                },
                                label = "npModeIconAnim"
                            ) { _ ->
                                AirPlayIcon(
                                    tint = modeContentTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            AnimatedContent(
                                targetState = modeLabel,
                                transitionSpec = {
                                    (fadeIn(tween(180)) +
                                        slideInVertically(spring(dampingRatio = 0.58f, stiffness = 420f)) { it / 2 } +
                                        scaleIn(initialScale = 0.84f, animationSpec = spring(dampingRatio = 0.52f, stiffness = 440f))) togetherWith
                                        (fadeOut(tween(120)) +
                                            slideOutVertically(tween(120)) { -it / 2 } +
                                            scaleOut(targetScale = 0.86f, animationSpec = tween(120)))
                                },
                                label = "npModeLabelAnim"
                            ) { animatedLabel ->
                                Text(
                                    text = animatedLabel,
                                    fontSize = 13.5.sp,
                                    fontFamily = AppFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = modeContentTint,
                                    letterSpacing = 0.2.sp
                                )
                            }
                        }
                    }

                    // Right: Dedicated Equalizer Button (3-capsule visualizer icon with Material You color)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { onOpenEqualizer() },
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerThreeCapsulesIcon(
                            tint = bottomBarTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Flying mode text popup with no capsule black background, pure white title text with flying to fade-out animation
        AnimatedVisibility(
            visible = flyingPopupText != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240, easing = LinearOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(400, easing = FastOutLinearInEasing)) + slideOutVertically(tween(400, easing = FastOutSlowInEasing)) { -it },
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 60.dp)
        ) {
            flyingPopupText?.let { text ->
                Text(
                    text = text,
                    fontSize = 17.sp,
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Discreet inline synced karaoke ticker pill (visible only when track has time-synced LRC lyrics)
        if (syncedLyricsState.isSynced && !showKaraokeStage && !showLyricsDialog && !showQueue && !showSpeedPitch) {
            KaraokeInlineTickerPill(
                lyricsState = syncedLyricsState,
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                accentColor = animatedPrimary,
                isLightBackdrop = isLightBgPalette,
                onExpand = { showKaraokeStage = true },
                trackKey = track.id,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 48.dp, start = 20.dp, end = 20.dp)
                    .zIndex(20f)
            )
        }

        // Full-screen interactive Karaoke Stage overlay
        KaraokeStageOverlay(
            visible = showKaraokeStage,
            track = track,
            lyricsState = syncedLyricsState,
            palette = palette,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            onOffsetChanged = { lyricsReloadCounter++ },
            onSeek = onSeek,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onOpenFullEditor = {
                showKaraokeStage = false
                showLyricsDialog = true
            },
            onDismiss = { showKaraokeStage = false }
        )

        // Lyrics Sheet
        if (showLyricsDialog) {
            LyricsDialog(
                track = track,
                palette = palette,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                keepScreenOn = settings.keepScreenOnLyrics,
                onToggleKeepScreenOn = { en -> onUpdateSettings { it.copy(keepScreenOnLyrics = en) } },
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onDismiss = {
                    showLyricsDialog = false
                    lyricsReloadCounter++
                }
            )
        }

        // Speed & Pitch Sheet
        if (showSpeedPitch) {
            SpeedPitchDialog(
                settings = settings,
                palette = palette,
                onUpdateSettings = onUpdateSettings,
                onDismiss = { showSpeedPitch = false }
            )
        }

        // Queue Sheet (extracted elastic true Liquid Glass overlay with swipe & drag reorder)
        if (showQueue) {
            QueueSheet(
                queue = queue,
                currentTrack = track,
                palette = palette,
                onClose = { showQueue = false },
                onPlayTrack = onPlayTrack,
                onReorderQueue = onReorderQueue,
                onRemoveFromQueue = onRemoveFromQueue,
                onRestoreQueueTrack = onRestoreQueueTrack,
                onMoveQueueTrackToNext = onMoveQueueTrackToNext,
                onSaveQueueAsPlaylist = onSaveQueueAsPlaylist
            )
        }
    }
}
}

// ====================== TOP EQUALIZER GRABBER BAR ======================

@Composable
fun TopEqualizerGrabberBar(
    tint: Color = Color.White.copy(alpha = 0.40f),
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onDismiss() }
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            val heights = listOf(10.dp, 14.dp, 19.dp, 14.dp, 10.dp)
            heights.forEach { h ->
                Box(
                    modifier = Modifier
                        .width(3.2.dp)
                        .height(h)
                        .clip(CircleShape)
                        .background(tint)
                )
            }
        }
    }
}

// ====================== EQUALIZER 4-BARS ICON ======================

@Composable
fun EqualizerFourBarsIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.8.dp, Alignment.CenterHorizontally)
    ) {
        val heights = listOf(12.dp, 21.dp, 14.dp, 19.dp)
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.2.dp)
                    .height(h)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
    }
}

// ====================== CIRCULAR LYRICS ICON ======================

@Composable
fun CircularLyricsIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(27.dp)
) {
    LyricsSpeechBubbleIcon(
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun SpeedometerGaugeIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.088f

        // Open semicircular speedometer arc matching attached gauge style
        val arcDiameter = w * 0.78f
        val arcLeft = (w - arcDiameter) * 0.5f
        val arcTop = h * 0.22f
        drawArc(
            color = tint,
            startAngle = 152f,
            sweepAngle = 236f,
            useCenter = false,
            topLeft = Offset(arcLeft, arcTop),
            size = Size(arcDiameter, arcDiameter),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Centered solid pivot dot inside the bottom middle of the arc
        val pivot = Offset(w * 0.50f, arcTop + arcDiameter * 0.52f)
        val dotRadius = w * 0.092f
        drawCircle(
            color = tint,
            radius = dotRadius,
            center = pivot
        )

        // Short rounded needle extending diagonally up-right (~44 degrees)
        val needleLen = arcDiameter * 0.34f
        val needleAngleRad = Math.toRadians(-44.0)
        val needleEnd = Offset(
            x = pivot.x + (needleLen * cos(needleAngleRad)).toFloat(),
            y = pivot.y + (needleLen * sin(needleAngleRad)).toFloat()
        )
        drawLine(
            color = tint,
            start = pivot,
            end = needleEnd,
            strokeWidth = strokeW * 0.90f,
            cap = StrokeCap.Round
        )
    }
}

// ====================== AUDIO SOURCE CIRCLE ICON ======================

@Composable
fun AudioSourceCircleIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.6.dp.toPx()
        val strokeStyle = Stroke(width = strokeW, cap = StrokeCap.Round)
        val r = w / 2f - strokeW / 2f
        val cx = w / 2f
        val cy = h / 2f

        // Outer circle
        drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = strokeStyle)

        // 3 horizontal slightly curved audio lines inside
        val line1Y = cy - h * 0.16f
        val line2Y = cy + h * 0.04f
        val line3Y = cy + h * 0.22f

        // Top line
        val p1 = Path().apply {
            moveTo(cx - w * 0.22f, line1Y + h * 0.025f)
            quadraticTo(cx, line1Y - h * 0.025f, cx + w * 0.22f, line1Y + h * 0.025f)
        }
        drawPath(p1, color = tint, style = strokeStyle)

        // Middle line
        val p2 = Path().apply {
            moveTo(cx - w * 0.18f, line2Y + h * 0.02f)
            quadraticTo(cx, line2Y - h * 0.02f, cx + w * 0.18f, line2Y + h * 0.02f)
        }
        drawPath(p2, color = tint, style = strokeStyle)

        // Bottom line
        val p3 = Path().apply {
            moveTo(cx - w * 0.12f, line3Y + h * 0.015f)
            quadraticTo(cx, line3Y - h * 0.015f, cx + w * 0.12f, line3Y + h * 0.015f)
        }
        drawPath(p3, color = tint, style = strokeStyle)
    }
}

// ====================== EQUALIZER 3-CAPSULE ICON ======================

@Composable
fun EqualizerThreeCapsulesIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barWidth = 3.2.dp.toPx()
        val spacing = 2.dp.toPx()
        val totalW = (barWidth * 3) + (spacing * 2)
        val startX = (w - totalW) / 2f
        val cy = h / 2f

        val hSide = 14.5.dp.toPx()
        val hCenter = 22.dp.toPx()
        val r = CornerRadius(barWidth / 2f, barWidth / 2f)

        // Left capsule
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX, cy - hSide / 2f),
            size = Size(barWidth, hSide),
            cornerRadius = r
        )

        // Center capsule (taller)
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX + barWidth + spacing, cy - hCenter / 2f),
            size = Size(barWidth, hCenter),
            cornerRadius = r
        )

        // Right capsule
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX + (barWidth + spacing) * 2, cy - hSide / 2f),
            size = Size(barWidth, hSide),
            cornerRadius = r
        )
    }
}

// ====================== AIRPLAY / RADIO BROADCAST ICON ======================

@Composable
fun AirPlayBroadcastIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.15.dp.toPx()
        val strokeStyle = Stroke(width = strokeW, cap = StrokeCap.Round)

        val cx = w / 2f
        val cy = h * 0.60f

        // 1. Upward-pointing clean triangle outline at the bottom center
        val triBaseHalfW = w * 0.22f
        val triBottomY = h * 0.88f
        val triTopY = h * 0.54f

        val triPath = Path().apply {
            moveTo(cx, triTopY)
            lineTo(cx + triBaseHalfW, triBottomY)
            lineTo(cx - triBaseHalfW, triBottomY)
            close()
        }
        drawPath(triPath, color = tint, style = strokeStyle)

        // 2. Three concentric curved broadcast arches over the triangle
        val r1 = w * 0.17f
        val r2 = w * 0.29f
        val r3 = w * 0.41f

        val startAngle = 155f
        val sweepAngle = 230f

        // Inner Arc
        drawArc(
            color = tint,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(cx - r1, cy - r1),
            size = Size(r1 * 2, r1 * 2),
            style = strokeStyle
        )

        // Middle Arc
        drawArc(
            color = tint,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(cx - r2, cy - r2),
            size = Size(r2 * 2, r2 * 2),
            style = strokeStyle
        )

        // Outer Arc
        drawArc(
            color = tint,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(cx - r3, cy - r3),
            size = Size(r3 * 2, r3 * 2),
            style = strokeStyle
        )
    }
}

// ====================== AURUM GLASS PLAYBACK ICONS ======================

@Composable
fun AurumGlassPauseIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 50.dp, height = 48.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barWidth = w * 0.32f
        val barHeight = h * 0.82f
        val spacing = w * 0.15f
        val topY = (h - barHeight) / 2f
        val totalWidth = (barWidth * 2f) + spacing
        val startX = ((w - totalWidth) / 2f).coerceAtLeast(0f)
        val corner = 4.dp.toPx()

        // Left pause bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX, topY),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(corner, corner)
        )
        // Right pause bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX + barWidth + spacing, topY),
            size = Size(barWidth, barHeight),
            cornerRadius = CornerRadius(corner, corner)
        )
    }
}

@Composable
fun AurumGlassPlayIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 54.dp, height = 48.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val startX = w * 0.12f
        val endX = w * 0.94f
        val topY = h * 0.09f
        val bottomY = h * 0.91f
        val midY = h / 2f
        val corner = 6.dp.toPx()

        val path = Path().apply {
            moveTo(startX + corner, topY)
            lineTo(endX - corner, midY - corner * 0.7f)
            quadraticTo(endX, midY, endX - corner, midY + corner * 0.7f)
            lineTo(startX + corner, bottomY)
            quadraticTo(startX, bottomY, startX, bottomY - corner)
            lineTo(startX, topY + corner)
            quadraticTo(startX, topY, startX + corner, topY)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
fun AurumGlassRewindIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 40.dp, height = 34.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val triWidth = w * 0.55f
        val triHeight = h * 0.82f
        val topY = (h - triHeight) / 2f
        val bottomY = topY + triHeight
        val midY = h / 2f
        val corner = 4.dp.toPx()

        // Left triangle
        val p1 = Path().apply {
            val sX = 0f
            moveTo(sX + triWidth - corner, topY)
            lineTo(sX + corner, midY - corner * 0.7f)
            quadraticTo(sX, midY, sX + corner, midY + corner * 0.7f)
            lineTo(sX + triWidth - corner, bottomY)
            quadraticTo(sX + triWidth, bottomY, sX + triWidth, bottomY - corner)
            lineTo(sX + triWidth, topY + corner)
            quadraticTo(sX + triWidth, topY, sX + triWidth - corner, topY)
            close()
        }
        drawPath(p1, color = tint)

        // Right triangle
        val p2 = Path().apply {
            val sX = w * 0.45f
            moveTo(sX + triWidth - corner, topY)
            lineTo(sX + corner, midY - corner * 0.7f)
            quadraticTo(sX, midY, sX + corner, midY + corner * 0.7f)
            lineTo(sX + triWidth - corner, bottomY)
            quadraticTo(sX + triWidth, bottomY, sX + triWidth, bottomY - corner)
            lineTo(sX + triWidth, topY + corner)
            quadraticTo(sX + triWidth, topY, sX + triWidth - corner, topY)
            close()
        }
        drawPath(p2, color = tint)
    }
}

@Composable
fun AurumGlassFastForwardIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 40.dp, height = 34.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val triWidth = w * 0.55f
        val triHeight = h * 0.82f
        val topY = (h - triHeight) / 2f
        val bottomY = topY + triHeight
        val midY = h / 2f
        val corner = 4.dp.toPx()

        // Left triangle
        val p1 = Path().apply {
            val sX = 0f
            moveTo(sX + corner, topY)
            lineTo(sX + triWidth - corner, midY - corner * 0.7f)
            quadraticTo(sX + triWidth, midY, sX + triWidth - corner, midY + corner * 0.7f)
            lineTo(sX + corner, bottomY)
            quadraticTo(sX, bottomY, sX, bottomY - corner)
            lineTo(sX, topY + corner)
            quadraticTo(sX, topY, sX + corner, topY)
            close()
        }
        drawPath(p1, color = tint)

        // Right triangle
        val p2 = Path().apply {
            val sX = w * 0.45f
            moveTo(sX + corner, topY)
            lineTo(sX + triWidth - corner, midY - corner * 0.7f)
            quadraticTo(sX + triWidth, midY, sX + triWidth - corner, midY + corner * 0.7f)
            lineTo(sX + corner, bottomY)
            quadraticTo(sX, bottomY, sX, bottomY - corner)
            lineTo(sX, topY + corner)
            quadraticTo(sX, topY, sX + corner, topY)
            close()
        }
        drawPath(p2, color = tint)
    }
}

// ====================== IOS MUSIC COMPACT PLAYBACK ICONS ======================

@Composable
fun IosPauseIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 50.dp, height = 50.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barWidth = w * 0.36f
        val gap = w * 0.16f
        val cornerRadius = CornerRadius(barWidth * 0.12f, barWidth * 0.12f)
        val totalWidth = (barWidth * 2) + gap
        val startX = ((w - totalWidth) / 2f).coerceAtLeast(0f)

        // Left rounded vertical bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX, 0f),
            size = Size(barWidth, h),
            cornerRadius = cornerRadius
        )
        // Right rounded vertical bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX + barWidth + gap, 0f),
            size = Size(barWidth, h),
            cornerRadius = cornerRadius
        )
    }
}

@Composable
fun IosPlayIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 52.dp, height = 52.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = h * 0.08f
        val path = Path().apply {
            moveTo(0f + r, 0f)
            lineTo(w - r * 1.5f, h / 2f - r)
            quadraticTo(w, h / 2f, w - r * 1.5f, h / 2f + r)
            lineTo(0f + r, h)
            quadraticTo(0f, h, 0f, h - r)
            lineTo(0f, r)
            quadraticTo(0f, 0f, 0f + r, 0f)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Composable
fun IosRewindIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 46.dp, height = 24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val singleWidth = w / 2f
        val r = 2.2.dp.toPx()

        fun drawLeftTri(startX: Float) {
            val p = Path().apply {
                moveTo(startX + singleWidth - r, 0f)
                lineTo(startX + r * 1.15f, h / 2f - r)
                quadraticTo(startX, h / 2f, startX + r * 1.15f, h / 2f + r)
                lineTo(startX + singleWidth - r, h)
                quadraticTo(startX + singleWidth, h, startX + singleWidth, h - r)
                lineTo(startX + singleWidth, r)
                quadraticTo(startX + singleWidth, 0f, startX + singleWidth - r, 0f)
                close()
            }
            drawPath(p, color = tint)
        }

        // Left triangle and right triangle touching each other seamlessly
        drawLeftTri(0f)
        drawLeftTri(singleWidth)
    }
}

@Composable
fun IosFastForwardIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 46.dp, height = 24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val singleWidth = w / 2f
        val r = 2.2.dp.toPx()

        fun drawRightTri(startX: Float) {
            val p = Path().apply {
                moveTo(startX + r, 0f)
                lineTo(startX + singleWidth - r * 1.15f, h / 2f - r)
                quadraticTo(startX + singleWidth, h / 2f, startX + singleWidth - r * 1.15f, h / 2f + r)
                lineTo(startX + r, h)
                quadraticTo(startX, h, startX, h - r)
                lineTo(startX, r)
                quadraticTo(startX, 0f, startX + r, 0f)
                close()
            }
            drawPath(p, color = tint)
        }

        // Left triangle and right triangle touching each other seamlessly
        drawRightTri(0f)
        drawRightTri(singleWidth)
    }
}

// ====================== THEME-SPECIFIC PLAYBACK CONTROLS ======================

/**
 * Refined Play/Pause morphing animated icon with seamless scale and fade transition.
 */
@Composable
fun MorphingPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(animationSpec = tween(95)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )).togetherWith(
                fadeOut(animationSpec = tween(70)) + scaleOut(
                    targetScale = 0.78f,
                    animationSpec = tween(70)
                )
            )
        },
        label = "PlayPauseMorphTransition",
        modifier = modifier
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pause" else "Play",
            tint = tint,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ThemeSpecificPlaybackControls(
    themeId: String,
    isPlaying: Boolean,
    palette: ExtractedPalette,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    onSeek: (Long) -> Unit = {},
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val isLightBg = ColorUtils.calculateLuminance(palette.backgroundColor.toArgb()) > 0.45 ||
        (palette.backgroundColor.red > 0.80f && palette.backgroundColor.green > 0.80f && palette.backgroundColor.blue > 0.80f) ||
        palette.isCloseToWhite ||
        !palette.isDark

    val isNearWhiteOrBright = isLightBg || palette.isCloseToWhite
    val controlsTint = if (isNearWhiteOrBright) palette.button else palette.lightAccent
    val playPauseBg = if (isNearWhiteOrBright) palette.button else palette.lightAccent
    val playPauseIconTint = if (isNearWhiteOrBright) Color.White else Color.Black

    when (themeId) {
        "default" -> {
            // Material Default clean M3 Playback Controls with tactile spring scale bounce
            // Only on near white, brighter toned or close to white artworks with brighter backgrounds:
            // Have inverted Material You color icons, buttons, and bars (palette.button).
            // On dark / regular artworks: vibrant Material You extracted color (palette.lightAccent).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Previous Button
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(controlsTint.copy(alpha = if (isNearWhiteOrBright) 0.14f else 0.12f))
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onPrevious
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = controlsTint,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Play / Pause Central Anchor with Morphing Icon
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(playPauseBg)
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    MorphingPlayPauseIcon(
                        isPlaying = isPlaying,
                        tint = playPauseIconTint,
                        modifier = Modifier.size(42.dp)
                    )
                }

                // Next Button
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(controlsTint.copy(alpha = if (isNearWhiteOrBright) 0.14f else 0.12f))
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onNext
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = controlsTint,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        "vinyl" -> {
            // Analog Turntable & Vinyl aesthetic using harmonious Material You palette
            val buttonColor = controlsTint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rewind
                Surface(
                    shape = CircleShape,
                    color = buttonColor.copy(alpha = if (isNearWhiteOrBright) 0.14f else 0.15f),
                    border = BorderStroke(1.2.dp, buttonColor.copy(alpha = if (isNearWhiteOrBright) 0.35f else 0.45f)),
                    modifier = Modifier
                        .size(54.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onPrevious
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = buttonColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Turntable center Play Knob
                Surface(
                    shape = CircleShape,
                    color = buttonColor.copy(alpha = if (isNearWhiteOrBright) 0.18f else 0.22f),
                    border = BorderStroke(2.dp, buttonColor),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(playPauseBg),
                            contentAlignment = Alignment.Center
                        ) {
                            MorphingPlayPauseIcon(
                                isPlaying = isPlaying,
                                tint = playPauseIconTint,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                // Next
                Surface(
                    shape = CircleShape,
                    color = buttonColor.copy(alpha = if (isNearWhiteOrBright) 0.14f else 0.15f),
                    border = BorderStroke(1.2.dp, buttonColor.copy(alpha = if (isNearWhiteOrBright) 0.35f else 0.45f)),
                    modifier = Modifier
                        .size(54.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onNext
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = buttonColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        "immersive" -> {
            // Liquid Droplet Playback Controls: Modern liquid water-drop pebble controls with fluid reflections
            LiquidDropletPlaybackControls(
                isPlaying = isPlaying,
                palette = palette,
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = onSeek,
                onPrevious = onPrevious,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext
            )
        }

        "aurora" -> {
            // Ethereal Glowing Aurora Capsules with increased width for previous and next buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.35f) else palette.lightAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .size(width = 78.dp, height = 52.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.85f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onPrevious
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = controlsTint,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .blur(24.dp)
                            .background(controlsTint.copy(alpha = if (isNearWhiteOrBright) 0.35f else 0.6f), CircleShape)
                    )
                    Surface(
                        shape = CircleShape,
                        color = playPauseBg,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MorphingPlayPauseIcon(
                                isPlaying = isPlaying,
                                tint = playPauseIconTint,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.35f) else palette.lightAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .size(width = 78.dp, height = 52.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.85f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onNext
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = controlsTint,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        "minimal" -> {
            // Swiss Hairline Geometric Monochromatic
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onPrevious
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Previous",
                        tint = if (isNearWhiteOrBright) controlsTint else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, if (isNearWhiteOrBright) controlsTint else Color.White),
                    modifier = Modifier
                        .size(64.dp)
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MorphingPlayPauseIcon(
                            isPlaying = isPlaying,
                            tint = if (isNearWhiteOrBright) controlsTint else Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onNext
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Next",
                        tint = if (isNearWhiteOrBright) controlsTint else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        "cassette" -> {
            // Retro Cassette Deck Playback Controls styled identical to Immersive Canvas player style
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Previous: Single Arrowed, Big Size (matching Immersive Canvas style)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(62.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onPrevious
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous",
                            tint = if (isNearWhiteOrBright) controlsTint else Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                // Play / Pause: Squircle Shaped Background (matching Immersive Canvas style)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = playPauseBg,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .size(86.dp)
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MorphingPlayPauseIcon(
                            isPlaying = isPlaying,
                            tint = playPauseIconTint,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                // Next: Single Arrowed, Big Size (matching Immersive Canvas style)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(62.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onNext
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Next",
                            tint = if (isNearWhiteOrBright) controlsTint else Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }

        "fluid" -> {
            // Fluid Wave Morphing Squircle Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(54.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onPrevious
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = if (isNearWhiteOrBright) controlsTint else Color.White, modifier = Modifier.size(30.dp))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = playPauseBg,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(68.dp)
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MorphingPlayPauseIcon(
                            isPlaying = isPlaying,
                            tint = playPauseIconTint,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isNearWhiteOrBright) controlsTint.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(54.dp)
                        .bounceSeekHoldClick(
                            scaleDown = 0.84f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onNext
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = if (isNearWhiteOrBright) controlsTint else Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }

        else -> {
            // Aurum Glass Primary Playback Controls with increased width on previous and next buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rewind Button with increased width
                Box(
                    modifier = Modifier
                        .size(width = 86.dp, height = 64.dp)
                        .clip(CircleShape)
                        .bounceSeekHoldClick(
                            scaleDown = 0.85f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onPrevious
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AurumGlassRewindIcon(
                        tint = controlsTint,
                        modifier = Modifier.size(width = 48.dp, height = 34.dp)
                    )
                }

                // Play / Pause Central Anchor
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) {
                        AurumGlassPauseIcon(
                            tint = controlsTint,
                            modifier = Modifier.size(width = 50.dp, height = 48.dp)
                        )
                    } else {
                        AurumGlassPlayIcon(
                            tint = controlsTint,
                            modifier = Modifier.size(width = 54.dp, height = 48.dp)
                        )
                    }
                }

                // Fast Forward Button with increased width
                Box(
                    modifier = Modifier
                        .size(width = 86.dp, height = 64.dp)
                        .clip(CircleShape)
                        .bounceSeekHoldClick(
                            scaleDown = 0.85f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = onNext
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AurumGlassFastForwardIcon(
                        tint = controlsTint,
                        modifier = Modifier.size(width = 48.dp, height = 34.dp)
                    )
                }
            }
        }
    }
}

// ====================== AURUM GLASS VOLUME SLIDER ======================

@Composable
fun AurumGlassVolumeSlider(
    accentColor: Color
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    fun getCurrentVolumeFraction(): Float {
        return audioManager?.let { am ->
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
            if (max > 0) cur / max else 0.5f
        } ?: 0.5f
    }

    var volumeFraction by remember { mutableFloatStateOf(getCurrentVolumeFraction()) }
    var isDragging by remember { mutableStateOf(false) }

    // Sync with hardware physical volume buttons and system audio changes in real-time
    DisposableEffect(context, audioManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                volumeFraction = getCurrentVolumeFraction()
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        try {
            context.registerReceiver(receiver, filter)
        } catch (_: Exception) {}

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                volumeFraction = getCurrentVolumeFraction()
            }
        }
        try {
            context.contentResolver.registerContentObserver(
                android.provider.Settings.System.CONTENT_URI,
                true,
                observer
            )
        } catch (_: Exception) {}

        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
            try {
                context.contentResolver.unregisterContentObserver(observer)
            } catch (_: Exception) {}
        }
    }

    fun updateVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        volumeFraction = clamped
        audioManager?.let { am ->
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (clamped * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (isDragging) 14.dp else 10.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "aurumVolumeTrackExpansion"
    )

    val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.25
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = "Volume Down",
            tint = accentColor.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp)
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val newProg = (offset.x / size.width).coerceIn(0f, 1f)
                        updateVolume(newProg)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val newProg = (change.position.x / size.width).coerceIn(0f, 1f)
                            updateVolume(newProg)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Inactive background track: matches AurumGlassSeekBar thickness (10.dp resting, 14.dp dragging)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedTrackHeight)
                    .clip(CircleShape)
                    .background(if (isDarkAccent) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.15f))
            )

            // Active fill track: matches AurumGlassSeekBar thickness with smooth capsule shape and matching gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth(volumeFraction)
                    .height(animatedTrackHeight)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accentColor.copy(alpha = 0.85f),
                                accentColor
                            )
                        )
                    )
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Volume Up",
            tint = accentColor.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp)
        )
    }
}

// ====================== HARDWARE-SYNCED VOLUME SLIDER ======================

@Composable
fun CapsuleVolumeSlider(
    accentColor: Color,
    modifier: Modifier = Modifier,
    showThumb: Boolean = true
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    fun getCurrentVolumeFraction(): Float {
        return audioManager?.let { am ->
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
            if (max > 0) cur / max else 0.5f
        } ?: 0.5f
    }

    var volumeFraction by remember { mutableFloatStateOf(getCurrentVolumeFraction()) }

    // Sync with hardware physical volume buttons and system audio changes in real-time
    DisposableEffect(context, audioManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                volumeFraction = getCurrentVolumeFraction()
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        try {
            context.registerReceiver(receiver, filter)
        } catch (_: Exception) {}

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                volumeFraction = getCurrentVolumeFraction()
            }
        }
        try {
            context.contentResolver.registerContentObserver(
                android.provider.Settings.System.CONTENT_URI,
                true,
                observer
            )
        } catch (_: Exception) {}

        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
            try {
                context.contentResolver.unregisterContentObserver(observer)
            } catch (_: Exception) {}
        }
    }

    fun updateVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        volumeFraction = clamped
        audioManager?.let { am ->
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (clamped * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.38
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = "Volume Down",
            tint = accentColor.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        var isDraggingVolume by remember { mutableStateOf(false) }
        val animatedTrackHeight by animateDpAsState(
            targetValue = if (isDraggingVolume) 11.dp else 8.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            label = "volumeTrackHeight"
        )
        val animatedThumbRadius by animateDpAsState(
            targetValue = if (isDraggingVolume) 8.dp else 4.dp,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "volumeThumbRadius"
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isDraggingVolume = true
                            tryAwaitRelease()
                            isDraggingVolume = false
                        },
                        onTap = { offset ->
                            val newProg = (offset.x / size.width).coerceIn(0f, 1f)
                            updateVolume(newProg)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDraggingVolume = true },
                        onDragEnd = { isDraggingVolume = false },
                        onDragCancel = { isDraggingVolume = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val newProg = (change.position.x / size.width).coerceIn(0f, 1f)
                            updateVolume(newProg)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val thumbPx = with(LocalDensity.current) { animatedThumbRadius.toPx() }
            val thumbOffset = ((widthPx - thumbPx * 2f) * volumeFraction).coerceIn(0f, widthPx - thumbPx * 2f)

            // Capsule Track Background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedTrackHeight)
                    .clip(CircleShape)
                    .background(if (isDarkAccent) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.22f))
            ) {
                // Active Filled Track
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(volumeFraction)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }

            // Expanding thumb dot on touch points (hidden on Glass Aurora)
            if (showThumb && (isDraggingVolume || volumeFraction > 0.02f)) {
                Box(
                    modifier = Modifier
                        .offset { androidx.compose.ui.unit.IntOffset(thumbOffset.toInt(), 0) }
                        .size(animatedThumbRadius * 2)
                        .clip(CircleShape)
                        .background(if (isDarkAccent) accentColor else Color.White)
                        .border(1.2.dp, accentColor, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Volume Up",
            tint = accentColor.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp)
        )
    }
}

// ====================== THEME BODIES ======================

@Composable
fun AirPlayIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(19.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.44f

        // 1. Solid triangle at bottom base
        val triApexY = h * 0.51f
        val triBaseY = h * 0.86f
        val triHalfBase = w * 0.22f
        val triPath = Path().apply {
            moveTo(cx, triApexY)
            lineTo(cx + triHalfBase, triBaseY)
            lineTo(cx - triHalfBase, triBaseY)
            close()
        }
        drawPath(triPath, color = tint)

        // 2. Three concentric radiating arcs with refined slim stroke weight
        val strokeW = 1.0.dp.toPx()
        val strokeStyle = Stroke(width = strokeW, cap = StrokeCap.Round)

        // Innermost arc
        val r1 = w * 0.20f
        drawArc(
            color = tint,
            startAngle = 142f,
            sweepAngle = 256f,
            useCenter = false,
            topLeft = Offset(cx - r1, cy - r1),
            size = Size(r1 * 2f, r1 * 2f),
            style = strokeStyle
        )

        // Middle arc
        val r2 = w * 0.31f
        drawArc(
            color = tint,
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(cx - r2, cy - r2),
            size = Size(r2 * 2f, r2 * 2f),
            style = strokeStyle
        )

        // Outermost arc
        val r3 = w * 0.42f
        drawArc(
            color = tint,
            startAngle = 138f,
            sweepAngle = 264f,
            useCenter = false,
            topLeft = Offset(cx - r3, cy - r3),
            size = Size(r3 * 2f, r3 * 2f),
            style = strokeStyle
        )
    }
}

@Composable
fun DolbyAtmosFilledIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 15.dp, height = 9.dp)) {
        val w = size.width
        val h = size.height
        val dWidth = w * 0.46f
        val corner = h * 0.44f

        // Left solid filled D (facing right) - solid white fill with no empty hollow gaps
        val leftPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(dWidth - corner, 0f)
            quadraticTo(dWidth, 0f, dWidth, corner)
            lineTo(dWidth, h - corner)
            quadraticTo(dWidth, h, dWidth - corner, h)
            lineTo(0f, h)
            close()
        }
        drawPath(leftPath, color = tint)

        // Right solid filled D (facing left) - solid white fill with no empty hollow gaps
        val rightX = w - dWidth
        val rightPath = Path().apply {
            moveTo(w, 0f)
            lineTo(rightX + corner, 0f)
            quadraticTo(rightX, 0f, rightX, corner)
            lineTo(rightX, h - corner)
            quadraticTo(rightX, h, rightX + corner, h)
            lineTo(w, h)
            close()
        }
        drawPath(rightPath, color = tint)
    }
}

/**
 * Playful pop-elastic spring animation modifier triggered whenever [triggerKey] changes
 * (used on Shuffle / Repeat mode buttons and pills across Now Playing themes).
 */
@Composable
fun Modifier.playbackModePopElastic(triggerKey: Any): Modifier {
    val popScale = remember { Animatable(1f) }
    val popTilt = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerKey) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        launch {
            popScale.snapTo(0.80f)
            popScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.36f,
                    stiffness = 460f
                )
            )
        }
        launch {
            popTilt.snapTo(-9f)
            popTilt.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.38f,
                    stiffness = 420f
                )
            )
        }
    }

    return this.graphicsLayer {
        scaleX = popScale.value
        scaleY = popScale.value
        rotationZ = popTilt.value
    }
}

/**
 * Custom smooth-stroked playback mode icon with perfect circular stroke style and curved arrows.
 */
@Composable
fun AdaptiveRoundedPlaybackModeIcon(
    mode: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            (scaleIn(
                initialScale = 0.40f,
                animationSpec = spring(dampingRatio = 0.44f, stiffness = 460f)
            ) + fadeIn(tween(150))) togetherWith
                (scaleOut(
                    targetScale = 0.45f,
                    animationSpec = tween(110)
                ) + fadeOut(tween(110)))
        },
        label = "adaptiveModeIconTransition"
    ) { targetMode ->
        when (targetMode) {
            "Shuffle" -> CurvedShuffleIcon(tint = tint, modifier = modifier)
            "Repeat One" -> CircularRepeatIcon(tint = tint, isRepeatOne = true, modifier = modifier)
            "Repeat All" -> CircularRepeatIcon(tint = tint, isRepeatOne = false, modifier = modifier)
            else -> CircularRepeatIcon(tint = tint, isRepeatOne = false, modifier = modifier)
        }
    }
}

@Composable
private fun AurumStandardThemeContent(
    track: TrackEntity,
    isPlaying: Boolean,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onOpenMenu: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "aurumArtScale"
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val dragThreshold = widthPx * 0.22f
        val currentOffset = dragOffsetX.value

        val isDragging = abs(currentOffset) > 0.5f
        val dragScaleFactor = (1f - (abs(currentOffset) / widthPx * 0.08f)).coerceIn(0.90f, 1f)
        val rotationAngle = (currentOffset / widthPx).coerceIn(-1f, 1f) * 6.5f

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f)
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
                            val curr = dragOffsetX.value
                            if (curr < -dragThreshold) {
                                coroutineScope.launch {
                                    dragOffsetX.animateTo(-widthPx * 1.15f, tween(180, easing = FastOutLinearInEasing))
                                    onNext()
                                    dragOffsetX.snapTo(widthPx * 0.35f)
                                    dragOffsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            } else if (curr > dragThreshold) {
                                coroutineScope.launch {
                                    dragOffsetX.animateTo(widthPx * 1.15f, tween(180, easing = FastOutLinearInEasing))
                                    onPrevious()
                                    dragOffsetX.snapTo(-widthPx * 0.35f)
                                    dragOffsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            } else {
                                coroutineScope.launch {
                                    dragOffsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                dragOffsetX.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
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
                }
                .graphicsLayer {
                    translationX = currentOffset
                    rotationZ = rotationAngle
                    transformOrigin = TransformOrigin.Center
                    scaleX = playScale * dragScaleFactor
                    scaleY = playScale * dragScaleFactor
                },
            contentAlignment = Alignment.Center
        ) {
            // Enhanced dark shadow glow halo under artwork for Material Default style
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Black.copy(alpha = 0.38f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Foreground card with enriched dark shadow strictly tracing and clipping to the 16.dp rounded corner
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(16.dp),
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.65f),
                        spotColor = Color.Black.copy(alpha = 0.80f)
                    )
                    .clip(RoundedCornerShape(16.dp))
            ) {
                AnimatedContent(
                    targetState = track.id,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(380, easing = FastOutSlowInEasing)) +
                         scaleIn(initialScale = 0.95f, animationSpec = tween(380, easing = FastOutSlowInEasing)))
                            .togetherWith(
                                fadeOut(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 1.03f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                            )
                    },
                    label = "aurumArtworkTransition"
                ) { _ ->
                    ArtworkImage(
                        artworkPath = track.artworkPath,
                        fallbackFilePath = track.filePath,
                        fallbackContentUri = track.contentUri,
                        cornerRadius = 16.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun VinylAnimatedWaveformSeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val currentProgress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val displayProgress = if (isDragging) dragProgress else currentProgress
    val currentPos = if (isDragging) (dragProgress * safeDuration).toLong() else positionMs

    // Animated breathing wave pulse when playing - perfectly continuous and fluid without restarting jump
    val infiniteTransition = rememberInfiniteTransition(label = "vinylWaveAnim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(5800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveformPhase"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { offset ->
                            isDragging = true
                            dragProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val released = tryAwaitRelease()
                            if (released) {
                                onSeek((dragProgress * safeDuration).toLong())
                            }
                            isDragging = false
                        },
                        onTap = { offset ->
                            val tapProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragProgress = tapProgress
                            onSeek((tapProgress * safeDuration).toLong())
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            isDragging = false
                            onSeek((dragProgress * safeDuration).toLong())
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val totalBars = 36
            val barGap = 3.2.dp
            val barCorner = 2.dp

            Canvas(modifier = Modifier.fillMaxSize()) {
                val availableW = size.width
                val h = size.height
                val midY = h / 2f
                val gapPx = barGap.toPx()
                val totalGaps = (totalBars - 1) * gapPx
                val barWidth = ((availableW - totalGaps) / totalBars.toFloat()).coerceAtLeast(2f)
                val thumbX = displayProgress * availableW

                // Precomputed pseudo-waveform heights with uneven dramatic crests & troughs and tapered sleek edges
                for (i in 0 until totalBars) {
                    val x = i * (barWidth + gapPx)
                    val barCenter = x + barWidth / 2f

                    val normIdx = i.toFloat() / (totalBars - 1).toFloat()
                    val dynamicPhase = if (isPlaying) wavePhase else 0f

                    // Rich multi-harmonic oscillation for uneven dramatic peaks and valleys with seamless periodic looping
                    val pseudoRand = (kotlin.math.sin(i * 12.9898f + 78.233f) * 43758.5453f).let { it - kotlin.math.floor(it) }
                    val wave1 = kotlin.math.sin(normIdx * 4f * Math.PI.toFloat() + dynamicPhase)
                    val wave2 = kotlin.math.cos(normIdx * 8f * Math.PI.toFloat() - 2f * dynamicPhase)
                    val wave3 = kotlin.math.sin(normIdx * 12f * Math.PI.toFloat() + dynamicPhase + i * 0.45f)
                    val rawVariation = 0.38f + 0.36f * wave1 + 0.26f * wave2 + 0.18f * wave3 + 0.14f * (pseudoRand - 0.5f)
                    val dramaticFactor = rawVariation.coerceIn(0.10f, 1.0f)

                    // Sinusoidal envelope to strictly taper and keep left and right edges sleek and thin
                    val edgeEnvelope = kotlin.math.sin(normIdx * Math.PI.toFloat()).coerceIn(0.02f, 1f).let { Math.pow(it.toDouble(), 0.65).toFloat() }
                    val finalFactor = (0.09f + dramaticFactor * edgeEnvelope * 0.90f).coerceIn(0.09f, 0.98f)
                    val barH = (h * 0.85f) * finalFactor

                    val isPlayed = barCenter <= thumbX
                    val barColor = if (isPlayed) accentColor else Color.White.copy(alpha = 0.22f)

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, midY - barH / 2f),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barCorner.toPx(), barCorner.toPx())
                    )
                }

                // Glowing Thumb Circle at Current Playback Position
                val clampedThumbX = thumbX.coerceIn(0f, availableW)

                // Outer subtle glow halo
                drawCircle(
                    color = accentColor.copy(alpha = 0.35f),
                    radius = 8.dp.toPx(),
                    center = Offset(clampedThumbX, midY)
                )
                // Solid white thumb
                drawCircle(
                    color = Color.White,
                    radius = 4.5.dp.toPx(),
                    center = Offset(clampedThumbX, midY)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Time indicators row: Left = Current elapsed time, Right = Total track duration
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMsToTime(currentPos),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AppFontFamily,
                color = Color.White.copy(alpha = 0.70f)
            )
            Text(
                text = formatMsToTime(durationMs),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = AppFontFamily,
                color = Color.White.copy(alpha = 0.70f)
            )
        }
    }
}

@Composable
fun VinylModernNowPlayingLayout(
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
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var modeToastText by remember { mutableStateOf<String?>(null) }
    var artworkSwipeAccumulator by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(modeToastText) {
        if (modeToastText != null) {
            delay(1400)
            modeToastText = null
        }
    }

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "vinylArtworkScale"
    )

    val animatedPrimary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "vinylPrimaryAnim"
    )
    val animatedBgColor by animateColorAsState(
        targetValue = palette.backgroundColor,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "vinylBgAnim"
    )

    val saturatedHeartAccent = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 1.35f).coerceIn(0.85f, 1.0f), hsl[2].coerceIn(0.48f, 0.60f))))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 1. Fullscreen Artwork Blur Background for Adaptive Blur style
        ArtworkImage(
            artworkPath = track.artworkPath,
            fallbackFilePath = track.filePath,
            fallbackContentUri = track.contentUri,
            size = 900.dp,
            cornerRadius = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .blur(48.dp)
                .alpha(0.88f)
        )

        // Soft dark contrast scrim to ensure text legibility while preserving genuine artwork blur
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.40f),
                            Color.Black.copy(alpha = 0.68f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Drag Handle Indicator
            Box(
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.30f))
                    .clickable { onDismiss() }
            )

            // 2. Rounded Square Artwork Area with Swipe and Tap Gestures
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = artworkScale
                            scaleY = artworkScale
                        }
                        .shadow(
                            elevation = 18.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = Color.Black.copy(alpha = 0.50f),
                            spotColor = Color.Black.copy(alpha = 0.60f)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)), RoundedCornerShape(26.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { onTogglePlayPause() },
                                onLongPress = { onOpenMenu() }
                            )
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { artworkSwipeAccumulator = 0f },
                                onDragEnd = {
                                    if (artworkSwipeAccumulator < -80f) onNext()
                                    else if (artworkSwipeAccumulator > 80f) onPrevious()
                                    artworkSwipeAccumulator = 0f
                                },
                                onDragCancel = { artworkSwipeAccumulator = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    artworkSwipeAccumulator += dragAmount
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        artworkPath = track.artworkPath,
                        fallbackFilePath = track.filePath,
                        fallbackContentUri = track.contentUri,
                        size = 380.dp,
                        cornerRadius = 26.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Sub-action Row: Lyrics Icon (Left) | Repeat/Playback Mode (Center) | 3-Dots Menu (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Speed & Pitch Gauge Icon
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .bounceClick(scaleDown = 0.84f, onClick = onOpenLyrics),
                    contentAlignment = Alignment.Center
                ) {
                    SpeedometerGaugeIcon(
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Center: Playback / Repeat Mode Toggle with Animated Status Feedback
                val isPlaybackModeActive = settings.playbackMode != "Off" && settings.playbackMode != "Normal"
                val repeatTint = if (isPlaybackModeActive) palette.lightAccent else Color.White.copy(alpha = 0.65f)

                Box(
                    modifier = Modifier
                        .playbackModePopElastic(settings.playbackMode)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaybackModeActive) palette.lightAccent.copy(alpha = 0.15f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .bounceClick(
                            scaleDown = 0.82f,
                            onClick = {
                                val nextMode = when (settings.playbackMode.trim()) {
                                    "Repeat All" -> {
                                        modeToastText = "Repeat One"
                                        "Repeat One"
                                    }
                                    "Repeat One" -> {
                                        modeToastText = "Shuffle"
                                        "Shuffle"
                                    }
                                    "Shuffle" -> {
                                        modeToastText = "Shuffle & Repeat"
                                        "Shuffle & Repeat"
                                    }
                                    "Shuffle & Repeat" -> {
                                        modeToastText = "Repeat Off"
                                        "Off"
                                    }
                                    else -> {
                                        modeToastText = "Repeat All"
                                        "Repeat All"
                                    }
                                }
                                onUpdateSettings { it.copy(playbackMode = nextMode) }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AdaptiveRoundedPlaybackModeIcon(
                        mode = settings.playbackMode,
                        tint = repeatTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Right: 3-Dots More Options Menu with circular orb background container
                val optTint = if (palette.isCloseToWhite) palette.button else palette.lightAccent
                NowPlayingOptionButton(
                    onOpenMenu = onOpenMenu,
                    size = 42.dp,
                    iconSize = 22.dp,
                    tint = optTint,
                    backgroundColor = optTint.copy(alpha = if (palette.isCloseToWhite) 0.12f else 0.08f),
                    borderColor = optTint.copy(alpha = if (palette.isCloseToWhite) 0.25f else 0.16f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Centered Metadata (Title & Artist)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SinglePassMarqueeTitle(
                    text = track.title,
                    trackId = track.id,
                    fontSize = 23.5.sp,
                    lineHeight = 27.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppFontFamily,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    isCentered = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = track.artist.ifBlank { "Unknown Artist" },
                    fontSize = 15.5.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AppFontFamily,
                    color = palette.lightAccent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        val target = if (track.artist.isNotBlank() && !track.artist.equals("<unknown>", ignoreCase = true)) track.artist else "Unknown Artist"
                        onOpenArtist(target)
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Animated Waveform Progress Bar
            VinylAnimatedWaveformSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                accentColor = palette.lightAccent,
                onSeek = onSeek
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 6. Glassy / Material You Capsule Container for Playback Controls
            val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                shape = RoundedCornerShape(40.dp),
                color = if (isLiquidGlassEnabled) {
                    Color.White.copy(alpha = 0.10f)
                } else {
                    materialYouDarkAccentSurface(
                        accentColor = palette.primary,
                        baseSurfaceColor = palette.card
                    )
                },
                border = BorderStroke(
                    1.dp,
                    if (isLiquidGlassEnabled) {
                        Color.White.copy(alpha = 0.18f)
                    } else {
                        palette.lightAccent.copy(alpha = 0.28f)
                    }
                ),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Star / Favorite Button (Leftmost) - Filled dynamic accent on starred
                    NowPlayingStarButton(
                        isFavorite = track.isFavorite,
                        onToggleFavorite = onToggleFavorite,
                        size = 46.dp,
                        iconSize = 24.dp,
                        activeColor = saturatedHeartAccent
                    )

                    // Previous Button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .bounceSeekHoldClick(
                                scaleDown = 0.85f,
                                isForward = false,
                                positionMs = positionMs,
                                durationMs = durationMs,
                                onSeek = onSeek,
                                onClick = onPrevious
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = palette.lightAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Elevated Center Play/Pause Button
                    Surface(
                        shape = CircleShape,
                        color = palette.lightAccent,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(62.dp)
                            .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MorphingPlayPauseIcon(
                                isPlaying = isPlaying,
                                tint = Color.Black,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Next Button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .bounceSeekHoldClick(
                                scaleDown = 0.85f,
                                isForward = true,
                                positionMs = positionMs,
                                durationMs = durationMs,
                                onSeek = onSeek,
                                onClick = onNext
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = palette.lightAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Equalizer / Sound Studio Button (Rightmost)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = 0.30f),
                                spotColor = Color.Black.copy(alpha = 0.20f)
                            )
                            .clip(CircleShape)
                            .then(
                                if (isLiquidGlassEnabled) {
                                    Modifier
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.18f),
                                                    Color.White.copy(alpha = 0.08f),
                                                    Color.White.copy(alpha = 0.03f)
                                                )
                                            )
                                        )
                                        .border(
                                            BorderStroke(
                                                1.1.dp,
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = 0.42f),
                                                        Color.White.copy(alpha = 0.14f)
                                                    )
                                                )
                                            ),
                                            CircleShape
                                        )
                                } else {
                                    Modifier
                                        .background(
                                            materialYouDarkAccentSurface(
                                                accentColor = palette.primary,
                                                baseSurfaceColor = palette.card
                                            )
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = palette.lightAccent.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                }
                            )
                            .bounceClick(scaleDown = 0.85f, onClick = onOpenEqualizer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SurroundSound,
                            contentDescription = "Sound Studio",
                            tint = palette.lightAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        // Mode Toast Overlay Feedback
        AnimatedVisibility(
            visible = modeToastText != null,
            enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 60.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = modeToastText.orEmpty(),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = AppFontFamily,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun ImmersiveThemeContent(track: TrackEntity, isPlaying: Boolean) {
    LiquidDropletThemeContent(
        track = track,
        isPlaying = isPlaying,
        palette = ExtractedPalette(primary = Color(0xFFDC2626), secondary = Color(0xFF140505))
    )
}

@Composable
private fun GlassAuroraSeekBar(
    positionMs: Long,
    durationMs: Long,
    accentColor: Color,
    onSeek: (Long) -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val actualProgress = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    val displayProgress = if (isDragging) dragProgress else actualProgress

    val currentPos = if (isDragging) (dragProgress * safeDuration).toLong() else positionMs
    val remainingMs = (durationMs - currentPos).coerceAtLeast(0L)

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 4.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "auroraTrackExpansion"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            isDragging = false
                            onSeek((dragProgress * safeDuration).toLong())
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { offset ->
                            isDragging = true
                            dragProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val released = tryAwaitRelease()
                            if (released) {
                                onSeek((dragProgress * safeDuration).toLong())
                            }
                            isDragging = false
                        },
                        onTap = { offset ->
                            val tapProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragProgress = tapProgress
                            onSeek((tapProgress * safeDuration).toLong())
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val widthPx = constraints.maxWidth.toFloat()

            val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.25
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedTrackHeight)
            ) {
                // Inactive track
                drawRoundRect(
                    color = if (isDarkAccent) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.20f),
                    cornerRadius = CornerRadius(size.height / 2, size.height / 2)
                )
                // Active track without progressive ballhead thumb
                val activeWidth = (widthPx * displayProgress).coerceIn(0f, widthPx)
                drawRoundRect(
                    color = accentColor,
                    size = Size(activeWidth, size.height),
                    cornerRadius = CornerRadius(size.height / 2, size.height / 2)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.25
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatMsToTime(currentPos),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.65f),
                fontFamily = AppFontFamily
            )
            Text(
                text = "-${formatMsToTime(remainingMs)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.65f),
                fontFamily = AppFontFamily
            )
        }
    }
}

@Composable
fun GlassAuroraNowPlayingLayout(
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
    onOpenSpeedPitch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit,
    trackTransitionDirection: Int = 1
) {
    val isNearWhiteOrBright = palette.isCloseToWhite || !palette.isDark || ColorUtils.calculateLuminance(palette.backgroundColor.toArgb()) > 0.45
    val materialYouColor = if (isNearWhiteOrBright) palette.button else palette.lightAccent
    var modeToastText by remember { mutableStateOf<String?>(null) }
    var carouselDirection by remember { mutableStateOf(trackTransitionDirection) }

    LaunchedEffect(trackTransitionDirection) {
        carouselDirection = trackTransitionDirection
    }

    LaunchedEffect(modeToastText) {
        if (modeToastText != null) {
            delay(1400)
            modeToastText = null
        }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "auroraPrimaryAnim"
    )
    val animatedBgColor by animateColorAsState(
        targetValue = palette.backgroundColor,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "auroraBgAnim"
    )

    val saturatedHeartAccent = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 1.35f).coerceIn(0.85f, 1.0f), hsl[2].coerceIn(0.48f, 0.60f))))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isNearWhiteOrBright) animatedBgColor else Color.Black)
    ) {
        // 1. Smoothly Crossfading Blurred Album Artwork Background
        AnimatedContent(
            targetState = track.id,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing))
                    .togetherWith(fadeOut(animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing)))
            },
            label = "auroraBlurredArtworkBg",
            modifier = Modifier.fillMaxSize()
        ) { _ ->
            ArtworkImage(
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri,
                size = 600.dp,
                cornerRadius = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(54.dp)
                    .alpha(0.55f)
            )
        }

        // Dynamic background gradient utilizing exact RGB & HSB levels of extracted Material You primary color
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            animatedPrimary.copy(alpha = 0.42f),
                            animatedBgColor.copy(alpha = 0.62f),
                            animatedBgColor.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        // Elevated animated Aurora Borealis curtains flowing softly behind the glass card
        var auroraPhase by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(isPlaying) {
            if (isPlaying) {
                var lastNanos = withFrameNanos { it }
                while (isActive) {
                    withFrameNanos { now ->
                        val dt = (now - lastNanos) / 1_000_000_000f
                        lastNanos = now
                        auroraPhase += dt * 0.42f
                    }
                }
            }
        }
        val animatedAuroraSecondary by animateColorAsState(
            targetValue = palette.secondary,
            animationSpec = tween(durationMillis = 700, easing = LinearOutSlowInEasing),
            label = "auroraSecondaryAnim"
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Upper emerald-tinted / palette-secondary ribbon
            val c1 = Offset(
                x = w * (0.28f + 0.16f * sin(auroraPhase)),
                y = h * (0.18f + 0.05f * cos(auroraPhase * 0.7f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedAuroraSecondary.copy(alpha = 0.36f),
                        animatedPrimary.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = c1,
                    radius = w * 0.72f
                ),
                center = c1,
                radius = w * 0.72f
            )
            // Counter-drifting zenith curtain
            val c2 = Offset(
                x = w * (0.76f + 0.14f * cos(auroraPhase * 0.85f)),
                y = h * (0.34f + 0.06f * sin(auroraPhase * 0.65f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.lightAccent.copy(alpha = 0.28f),
                        animatedPrimary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = c2,
                    radius = w * 0.64f
                ),
                center = c2,
                radius = w * 0.64f
            )
            // Lower soft horizon glow
            val c3 = Offset(
                x = w * (0.50f + 0.12f * sin(auroraPhase * 0.55f + 1.4f)),
                y = h * 0.76f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.24f),
                        animatedAuroraSecondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = c3,
                    radius = w * 0.78f
                ),
                center = c3,
                radius = w * 0.78f
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            val totalHeight = maxHeight
            val artworkSize = (totalHeight * 0.40f).coerceIn(255.dp, 320.dp)

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Drag Handle Indicator
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 8.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .background(
                            if (palette.isCloseToWhite) palette.textSecondary.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.40f),
                            RoundedCornerShape(2.dp)
                        )
                )

                // Ambient Aurora Status Caption Pill with playful dramatic playing/paused animation
                val auroraPillScale = remember { Animatable(1f) }
                val auroraPillRotation = remember { Animatable(0f) }
                val auroraPillOffsetY = remember { Animatable(0f) }
                var auroraPillMounted by remember { mutableStateOf(false) }

                LaunchedEffect(isPlaying) {
                    if (!auroraPillMounted) {
                        auroraPillMounted = true
                        return@LaunchedEffect
                    }
                    launch {
                        auroraPillScale.snapTo(if (isPlaying) 1.24f else 0.80f)
                        auroraPillScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = 0.36f,
                                stiffness = 360f
                            )
                        )
                    }
                    launch {
                        auroraPillRotation.snapTo(if (isPlaying) -7f else 7f)
                        auroraPillRotation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.34f,
                                stiffness = 320f
                            )
                        )
                    }
                    launch {
                        auroraPillOffsetY.snapTo(if (isPlaying) -10f else 8f)
                        auroraPillOffsetY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.42f,
                                stiffness = 380f
                            )
                        )
                    }
                }

                val auroraPulseTransition = rememberInfiniteTransition(label = "auroraPillPulse")
                val auroraDotPulseScale by auroraPulseTransition.animateFloat(
                    initialValue = 0.85f,
                    targetValue = 1.38f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "auroraDotPulseScale"
                )
                val auroraDotPulseAlpha by auroraPulseTransition.animateFloat(
                    initialValue = 0.65f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "auroraDotPulseAlpha"
                )

                val auroraPillBg by animateColorAsState(
                    targetValue = if (isPlaying) {
                        if (palette.isCloseToWhite) materialYouColor.copy(alpha = 0.16f)
                        else materialYouColor.copy(alpha = 0.22f)
                    } else {
                        if (palette.isCloseToWhite) Color.Black.copy(alpha = 0.08f)
                        else Color.White.copy(alpha = 0.08f)
                    },
                    animationSpec = tween(durationMillis = 280),
                    label = "auroraPillBg"
                )
                val auroraPillBorder by animateColorAsState(
                    targetValue = if (isPlaying) {
                        materialYouColor.copy(alpha = if (palette.isCloseToWhite) 0.55f else 0.60f)
                    } else {
                        if (palette.isCloseToWhite) Color.Black.copy(alpha = 0.14f)
                        else Color.White.copy(alpha = 0.18f)
                    },
                    animationSpec = tween(durationMillis = 280),
                    label = "auroraPillBorder"
                )
                val auroraPillGlowElevation by animateDpAsState(
                    targetValue = if (isPlaying) 8.dp else 0.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "auroraPillGlow"
                )

                Surface(
                    shape = CircleShape,
                    color = auroraPillBg,
                    border = BorderStroke(1.dp, auroraPillBorder),
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .graphicsLayer {
                            scaleX = auroraPillScale.value
                            scaleY = auroraPillScale.value
                            rotationZ = auroraPillRotation.value
                            translationY = auroraPillOffsetY.value
                        }
                        .shadow(
                            elevation = auroraPillGlowElevation,
                            shape = CircleShape,
                            spotColor = materialYouColor.copy(alpha = 0.55f),
                            ambientColor = materialYouColor.copy(alpha = 0.35f)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                (scaleIn(
                                    initialScale = 0.25f,
                                    animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f)
                                ) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(
                                        targetScale = 0.25f,
                                        animationSpec = tween(140)
                                    ) + fadeOut(tween(120)))
                            },
                            label = "auroraPillBadge"
                        ) { playing ->
                            if (playing) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .graphicsLayer {
                                            scaleX = auroraDotPulseScale
                                            scaleY = auroraDotPulseScale
                                            alpha = auroraDotPulseAlpha
                                        }
                                        .clip(CircleShape)
                                        .background(materialYouColor)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = "Paused",
                                    tint = if (palette.isCloseToWhite) palette.textPrimary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                val enterOffset: (Int) -> Int = if (targetState) { h -> h } else { h -> -h }
                                val exitOffset: (Int) -> Int = if (targetState) { h -> -h } else { h -> h }
                                (slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
                                    initialOffsetY = enterOffset
                                ) + scaleIn(
                                    initialScale = 0.82f,
                                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f)
                                ) + fadeIn(tween(200))) togetherWith
                                    (slideOutVertically(
                                        animationSpec = tween(170, easing = FastOutLinearInEasing),
                                        targetOffsetY = exitOffset
                                    ) + scaleOut(
                                        targetScale = 0.82f,
                                        animationSpec = tween(150)
                                    ) + fadeOut(tween(140))) using SizeTransform(clip = false)
                            },
                            label = "auroraPillText"
                        ) { playing ->
                            Text(
                                text = if (playing) "AURORA · NOW PLAYING" else "AURORA · PAUSED",
                                fontSize = 10.5.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = AppFontFamily,
                                color = if (palette.isCloseToWhite) palette.textPrimary.copy(alpha = 0.84f) else Color.White.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Main Floating Frosted Glass Card
                var artworkSwipeAccumulator by remember { mutableFloatStateOf(0f) }

                val artworkScale by animateFloatAsState(
                    targetValue = if (isPlaying) 1.0f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "auroraArtworkScale"
                )

                val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
                val auroraCardContent: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 1. Artwork inside Glass Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(artworkSize)
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    scaleX = artworkScale
                                    scaleY = artworkScale
                                }
                                .clip(RoundedCornerShape(24.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { onTogglePlayPause() },
                                        onLongPress = { onOpenMenu() }
                                    )
                                }
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { artworkSwipeAccumulator = 0f },
                                        onDragEnd = {
                                            if (artworkSwipeAccumulator < -80f) {
                                                carouselDirection = 1
                                                onNext()
                                            } else if (artworkSwipeAccumulator > 80f) {
                                                carouselDirection = -1
                                                onPrevious()
                                            }
                                            artworkSwipeAccumulator = 0f
                                        },
                                        onDragCancel = { artworkSwipeAccumulator = 0f },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            artworkSwipeAccumulator += dragAmount
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = track.id,
                                transitionSpec = {
                                    if (targetState == initialState) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        val isNext = carouselDirection >= 0
                                        val slideInOffset: (Int) -> Int = { fullWidth -> if (isNext) (fullWidth * 0.75f).toInt() else -(fullWidth * 0.75f).toInt() }
                                        val slideOutOffset: (Int) -> Int = { fullWidth -> if (isNext) -(fullWidth * 0.75f).toInt() else (fullWidth * 0.75f).toInt() }

                                        (slideInHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            ),
                                            initialOffsetX = slideInOffset
                                        ) + fadeIn(
                                            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                                        ) + scaleIn(
                                            initialScale = 0.88f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )).togetherWith(
                                            slideOutHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                ),
                                                targetOffsetX = slideOutOffset
                                            ) + fadeOut(
                                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                            ) + scaleOut(
                                                targetScale = 0.88f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        ).using(SizeTransform(clip = false))
                                    }
                                },
                                label = "auroraArtworkCarousel"
                            ) { _ ->
                                ArtworkImage(
                                    artworkPath = track.artworkPath,
                                    fallbackFilePath = track.filePath,
                                    fallbackContentUri = track.contentUri,
                                    size = 360.dp,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Floating mode toast notification positioned cleanly on the bottom center of the artwork
                            androidx.compose.animation.AnimatedVisibility(
                                visible = modeToastText != null,
                                enter = fadeIn(tween(200)) + slideInVertically(tween(240, easing = LinearOutSlowInEasing)) { it / 2 },
                                exit = fadeOut(tween(400, easing = FastOutLinearInEasing)) + slideOutVertically(tween(400, easing = FastOutSlowInEasing)) { -it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                            ) {
                                modeToastText?.let { title ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.Black.copy(alpha = 0.70f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 14.sp,
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                        Spacer(modifier = Modifier.height(20.dp))

                        // 2. Track Title, Artist & Star/3-Dots Circular Action Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                SinglePassMarqueeTitle(
                                    text = track.title,
                                    trackId = track.id,
                                    fontSize = 23.sp,
                                    lineHeight = 27.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (palette.isCloseToWhite) palette.textPrimary else Color.White,
                                    fontFamily = AppFontFamily,
                                    isCentered = false,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = track.artist.ifBlank { "Unknown Artist" },
                                    fontSize = 15.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = if (palette.isCloseToWhite) palette.textSecondary else Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = AppFontFamily,
                                    modifier = Modifier.clickable {
                                        val target = if (track.artist.isNotBlank() && !track.artist.equals("<unknown>", ignoreCase = true)) track.artist else "Unknown Artist"
                                        onOpenArtist(target)
                                    }
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Star Favorite Button with remarkable visual indicator
                                NowPlayingStarButton(
                                    isFavorite = track.isFavorite,
                                    onToggleFavorite = onToggleFavorite,
                                    size = 44.dp,
                                    iconSize = 24.dp,
                                    activeColor = if (palette.isCloseToWhite) palette.accent else saturatedHeartAccent
                                )

                                // 3-Dots More Options Button with dynamic Material You extracted color
                                val glassOptTint = if (palette.isCloseToWhite) palette.button else palette.lightAccent
                                NowPlayingOptionButton(
                                    onOpenMenu = onOpenMenu,
                                    size = 44.dp,
                                    iconSize = 24.dp,
                                    tint = glassOptTint,
                                    backgroundColor = if (palette.isCloseToWhite) palette.button.copy(alpha = 0.12f) else glassOptTint.copy(alpha = 0.10f),
                                    borderColor = if (palette.isCloseToWhite) palette.button.copy(alpha = 0.22f) else glassOptTint.copy(alpha = 0.20f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // 3. Progress / Seek Bar (Aurum Glass Style with Thumb Expansion & Remaining time)
                        AurumGlassSeekBar(
                            track = track,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            settings = settings,
                            accentColor = materialYouColor,
                            onSeek = onSeek,
                            isCompact = false
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                    // 4. Playback Controls Row (Aurum Glass Custom Controls with Tactile Bounce)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rewind Button
                        Box(
                            modifier = Modifier
                                .size(width = 78.dp, height = 54.dp)
                                .clip(CircleShape)
                                .background(if (palette.isCloseToWhite) palette.button.copy(alpha = 0.10f) else Color.Transparent)
                                .bounceSeekHoldClick(
                                    scaleDown = 0.85f,
                                    isForward = false,
                                    positionMs = positionMs,
                                    durationMs = durationMs,
                                    onSeek = onSeek,
                                    onClick = {
                                        carouselDirection = -1
                                        onPrevious()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AurumGlassRewindIcon(
                                tint = materialYouColor,
                                modifier = Modifier.size(width = 46.dp, height = 30.dp)
                            )
                        }

                        // Play / Pause Central Anchor
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        if (palette.isCloseToWhite) {
                                            listOf(
                                                palette.button.copy(alpha = 0.20f),
                                                palette.button.copy(alpha = 0.08f)
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.14f),
                                                Color.White.copy(alpha = 0.05f)
                                            )
                                        }
                                    ),
                                    CircleShape
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        Brush.verticalGradient(
                                            if (palette.isCloseToWhite) {
                                                listOf(
                                                    palette.button.copy(alpha = 0.40f),
                                                    palette.button.copy(alpha = 0.15f)
                                                )
                                            } else {
                                                listOf(
                                                    Color.White.copy(alpha = 0.35f),
                                                    Color.White.copy(alpha = 0.12f)
                                                )
                                            }
                                        )
                                    ),
                                    CircleShape
                                )
                                .bounceClick(onClick = onTogglePlayPause),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPlaying) {
                                AurumGlassPauseIcon(
                                    tint = materialYouColor,
                                    modifier = Modifier.size(width = 46.dp, height = 44.dp)
                                )
                            } else {
                                AurumGlassPlayIcon(
                                    tint = materialYouColor,
                                    modifier = Modifier.size(width = 48.dp, height = 44.dp)
                                )
                            }
                        }

                        // Fast Forward Button
                        Box(
                            modifier = Modifier
                                .size(width = 78.dp, height = 54.dp)
                                .clip(CircleShape)
                                .background(if (palette.isCloseToWhite) palette.button.copy(alpha = 0.10f) else Color.Transparent)
                                .bounceSeekHoldClick(
                                    scaleDown = 0.85f,
                                    isForward = true,
                                    positionMs = positionMs,
                                    durationMs = durationMs,
                                    onSeek = onSeek,
                                    onClick = {
                                        carouselDirection = 1
                                        onNext()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AurumGlassFastForwardIcon(
                                tint = materialYouColor,
                                modifier = Modifier.size(width = 46.dp, height = 30.dp)
                            )
                        }
                    }
                }
                }
                if (isLiquidGlassEnabled) {
                    val activeScene = LocalLiquidGlassScene.current
                    val auroraSpec = remember(animatedBgColor, palette.isCloseToWhite) {
                        val base = EngineGlassStyle.Menu.spec
                        base.copy(
                            blurDp = 16f,
                            darkTintAlpha = 0.30f,
                            lightTintAlpha = 0.14f,
                            darkFallbackColor = animatedBgColor.copy(alpha = 0.48f),
                            outerStrokeDp = 0.85f,
                            innerRimStrokeDp = 0.45f,
                            elevationDp = 18f
                        )
                    }
                    EngineLiquidGlassSurface(
                        cornerRadius = 32.dp,
                        spec = auroraSpec,
                        sceneLayer = activeScene,
                        isDark = !palette.isCloseToWhite,
                        accentColor = materialYouColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    ) {
                        auroraCardContent()
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        shape = RoundedCornerShape(32.dp),
                        color = materialYouDarkAccentSurface(
                            accentColor = palette.primary,
                            baseSurfaceColor = palette.card
                        ),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    palette.lightAccent.copy(alpha = 0.32f),
                                    palette.primary.copy(alpha = 0.14f)
                                )
                            )
                        )
                    ) {
                        auroraCardContent()
                    }
                }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(4.dp))

            // Volume Slider Row
            if (settings.showVolumeSlider) {
                CapsuleVolumeSlider(
                    accentColor = materialYouColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    showThumb = false
                )
                Spacer(modifier = Modifier.height(18.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Bottom 3 Action Buttons (Speedometer, AirPlay Mode Pill, Audio Equalizer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Speed & Pitch Gauge Icon (Dynamic Material You color)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSpeedPitch),
                    contentAlignment = Alignment.Center
                ) {
                    SpeedometerGaugeIcon(
                        tint = materialYouColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Center: Playback Mode Button with AirPlay icon
                val isModeActive = settings.playbackMode != "Off"
                val modeLabel2 = when (settings.playbackMode) {
                    "Shuffle" -> "Shuffle"
                    "Shuffle & Repeat" -> "Shuffle & Repeat"
                    "Repeat All" -> "Repeat All"
                    "Repeat One" -> "Repeat One"
                    else -> "Shuffle"
                }
                val modeTint2 by animateColorAsState(
                    targetValue = if (isModeActive) materialYouColor else if (palette.isCloseToWhite) palette.textPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.85f),
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    label = "modeTint2"
                )
                Box(
                    modifier = Modifier
                        .playbackModePopElastic(settings.playbackMode)
                        .clip(RoundedCornerShape(20.dp))
                        .then(
                            if (isLiquidGlassEnabled) {
                                Modifier.background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (isModeActive) 0.18f else 0.08f),
                                            Color.White.copy(alpha = if (isModeActive) 0.08f else 0.03f)
                                        )
                                    )
                                )
                            } else {
                                val darkFallback = materialYouDarkAccentSurface(
                                    accentColor = palette.primary,
                                    baseSurfaceColor = palette.card
                                )
                                Modifier.background(
                                    if (isModeActive) {
                                        androidx.compose.ui.graphics.lerp(darkFallback, palette.primary, 0.28f)
                                    } else {
                                        darkFallback
                                    }
                                )
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isModeActive) materialYouColor.copy(alpha = 0.45f) else if (palette.isCloseToWhite) palette.button.copy(alpha = 0.22f) else if (isLiquidGlassEnabled) Color.White.copy(alpha = 0.15f) else palette.button.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .bounceClick(scaleDown = 0.82f, onClick = {
                            val nextMode = when (settings.playbackMode) {
                                "Shuffle" -> "Shuffle & Repeat"
                                "Shuffle & Repeat" -> "Repeat All"
                                "Repeat All" -> "Repeat One"
                                "Repeat One" -> "Off"
                                else -> "Shuffle"
                            }
                            onUpdateSettings { it.copy(playbackMode = nextMode) }
                            modeToastText = when (nextMode) {
                                "Shuffle" -> "Shuffle"
                                "Shuffle & Repeat" -> "Shuffle & Repeat"
                                "Repeat All" -> "Repeat All"
                                "Repeat One" -> "Repeat One"
                                else -> "Repeat Off"
                            }
                        })
                        .padding(horizontal = 14.dp, vertical = 7.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AirPlayIcon(
                            tint = modeTint2,
                            modifier = Modifier.size(18.dp)
                        )
                        AnimatedContent(
                            targetState = modeLabel2,
                            transitionSpec = {
                                (fadeIn(tween(180)) +
                                    slideInVertically(spring(dampingRatio = 0.58f, stiffness = 420f)) { it / 2 } +
                                    scaleIn(initialScale = 0.84f, animationSpec = spring(dampingRatio = 0.52f, stiffness = 440f))) togetherWith
                                    (fadeOut(tween(120)) +
                                        slideOutVertically(tween(120)) { -it / 2 } +
                                        scaleOut(targetScale = 0.86f, animationSpec = tween(120)))
                            },
                            label = "modeLabel2Anim"
                        ) { animatedText ->
                            Text(
                                text = animatedText,
                                fontSize = 13.5.sp,
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = modeTint2,
                                letterSpacing = 0.2.sp
                            )
                        }
                    }
                }

                // Right: Audio Equalizer 3-Capsule Icon (Dynamic Material You color)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenEqualizer),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerThreeCapsulesIcon(
                        tint = materialYouColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
}

@Composable
private fun AuroraThemeContent(track: TrackEntity, isPlaying: Boolean, palette: ExtractedPalette) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val artSize = min(min(maxWidth * 0.88f, maxHeight * 0.88f), 300.dp)
        Box(
            modifier = Modifier
                .size(artSize * 0.95f)
                .blur(60.dp)
                .background(palette.lightAccent.copy(alpha = 0.65f), CircleShape)
        )

        Box(
            modifier = Modifier
                .size(artSize)
                .clip(RoundedCornerShape(32.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(32.dp))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            ArtworkImage(
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri,
                size = artSize * 0.88f,
                cornerRadius = 24.dp
            )
        }
    }
}

@Composable
fun MinimalPureNowPlayingLayout(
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
    onOpenSpeedPitch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }
    val currentRatio = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val displayRatio = if (isScrubbing) scrubProgress else currentRatio
    val displayPos = if (isScrubbing) (scrubProgress * durationMs).toLong() else positionMs
    val remainingMs = (durationMs - displayPos).coerceAtLeast(0L)

    var horizontalDragAccumulator by remember { mutableFloatStateOf(0f) }

    val saturatedHeartColor = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 1.35f).coerceIn(0.85f, 1.0f), hsl[2].coerceIn(0.48f, 0.60f))))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // TOP BAR: <  PLAYING NOW  ⋮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceColor.copy(alpha = 0.55f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = if (palette.isCloseToWhite) palette.button else Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Refined Minimal Pure status badge with hairline divider feel
            Surface(
                shape = CircleShape,
                color = if (palette.isCloseToWhite) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.07f),
                border = BorderStroke(
                    0.8.dp,
                    if (palette.isCloseToWhite) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.14f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPlaying) {
                                    if (palette.isCloseToWhite) palette.button else palette.lightAccent
                                } else Color.White.copy(alpha = 0.35f)
                            )
                    )
                    Text(
                        text = if (isPlaying) "PLAYING NOW" else "PAUSED",
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = AppFontFamily,
                        color = if (palette.isCloseToWhite) palette.button.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.88f),
                        letterSpacing = 2.2.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            val neoOptTint = if (palette.isCloseToWhite) palette.button else palette.lightAccent
            NowPlayingOptionButton(
                onOpenMenu = onOpenMenu,
                size = 48.dp,
                iconSize = 24.dp,
                tint = neoOptTint,
                backgroundColor = if (palette.isCloseToWhite) palette.button.copy(alpha = 0.12f) else neoOptTint.copy(alpha = 0.10f),
                borderColor = if (palette.isCloseToWhite) palette.button.copy(alpha = 0.22f) else neoOptTint.copy(alpha = 0.18f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // CENTERPIECE: NEUMORPHIC CIRCULAR DIAL WITH RADIAL PROGRESS ARC
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val dialSize = min(min(maxWidth * 0.86f, maxHeight * 0.86f), 320.dp)
            val strokeThickness = 7.dp
            val activeArcColor = if (palette.isCloseToWhite) palette.button else palette.lightAccent

            Box(
                modifier = Modifier
                    .size(dialSize)
                    .shadow(
                        elevation = 20.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.70f),
                        spotColor = Color.Black.copy(alpha = 0.85f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.surfaceColor.copy(alpha = 0.95f),
                                palette.getDarkerPaletteColor().copy(alpha = 0.98f),
                                Color(0xFF10131A)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
                    .pointerInput(durationMs) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                isScrubbing = true
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val angle = ((Math.toDegrees(atan2((offset.y - center.y).toDouble(), (offset.x - center.x).toDouble())) + 90.0 + 360.0) % 360.0).toFloat()
                                scrubProgress = (angle / 360f).coerceIn(0f, 1f)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val angle = ((Math.toDegrees(atan2((change.position.y - center.y).toDouble(), (change.position.x - center.x).toDouble())) + 90.0 + 360.0) % 360.0).toFloat()
                                scrubProgress = (angle / 360f).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                isScrubbing = false
                                onSeek((scrubProgress * durationMs).toLong())
                            },
                            onDragCancel = {
                                isScrubbing = false
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // Background Track and Radial Progress Arc
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(strokeThickness / 2)
                ) {
                    val strokePx = strokeThickness.toPx()
                    val diameter = size.minDimension - strokePx
                    val topLeft = Offset(strokePx / 2, strokePx / 2)
                    val arcSize = Size(diameter, diameter)

                    // Track ring
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Active progress arc sweeping clockwise
                    if (displayRatio > 0.002f) {
                        drawArc(
                            color = activeArcColor,
                            startAngle = -90f,
                            sweepAngle = displayRatio * 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                // Inner Circular Artwork with Gestures
                val artSize = dialSize * 0.78f
                Box(
                    modifier = Modifier
                        .size(artSize)
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.60f),
                            spotColor = Color.Black.copy(alpha = 0.80f)
                        )
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = Color.White.copy(alpha = 0.15f),
                            shape = CircleShape
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { onTogglePlayPause() },
                                onLongPress = { onOpenMenu() }
                            )
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { horizontalDragAccumulator = 0f },
                                onDragEnd = {
                                    if (horizontalDragAccumulator < -60f) {
                                        onNext()
                                    } else if (horizontalDragAccumulator > 60f) {
                                        onPrevious()
                                    }
                                    horizontalDragAccumulator = 0f
                                },
                                onDragCancel = { horizontalDragAccumulator = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    horizontalDragAccumulator += dragAmount
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        artworkPath = track.artworkPath,
                        fallbackFilePath = track.filePath,
                        fallbackContentUri = track.contentUri,
                        size = artSize,
                        cornerRadius = artSize / 2,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // METADATA & SIDE ACTIONS: [Heart]  Title & Artist  [Repeat]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Favorite heart button with dynamic saturated fill indicator
            NowPlayingFavoriteHeartButton(
                isFavorite = track.isFavorite,
                onToggleFavorite = onToggleFavorite,
                size = 46.dp,
                iconSize = 24.dp,
                activeColor = saturatedHeartColor
            )

            // Title & Artist
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SinglePassMarqueeTitle(
                    text = track.title,
                    trackId = track.id,
                    fontSize = 22.5.sp,
                    lineHeight = 26.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppFontFamily,
                    color = if (palette.isCloseToWhite) palette.button else Color.White,
                    textAlign = TextAlign.Center,
                    isCentered = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = track.artist.ifBlank { "Unknown Artist" },
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = AppFontFamily,
                    color = if (palette.isCloseToWhite) palette.textSecondary else Color.White.copy(alpha = 0.70f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        val target = if (track.artist.isNotBlank() && !track.artist.equals("<unknown>", ignoreCase = true)) track.artist else "Unknown Artist"
                        onOpenArtist(target)
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatMsToTime(displayPos),
                        fontSize = 12.sp,
                        fontFamily = AppFontFamily,
                        color = if (palette.isCloseToWhite) palette.textSecondary else Color.White.copy(alpha = 0.55f)
                    )
                    Text(
                        text = "•",
                        fontSize = 12.sp,
                        color = if (palette.isCloseToWhite) palette.textSecondary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.35f)
                    )
                    Text(
                        text = "-${formatMsToTime(remainingMs)}",
                        fontSize = 12.sp,
                        fontFamily = AppFontFamily,
                        color = if (palette.isCloseToWhite) palette.textSecondary else Color.White.copy(alpha = 0.55f)
                    )
                }
            }

            // Playback Mode / Repeat / Shuffle button with ripple bounce feedback
            val isModeActive = settings.playbackMode != "Normal" && settings.playbackMode != "Off"
            Box(
                modifier = Modifier
                    .playbackModePopElastic(settings.playbackMode)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (isModeActive) (if (palette.isCloseToWhite) palette.button.copy(alpha = 0.22f) else palette.lightAccent.copy(alpha = 0.22f))
                        else palette.surfaceColor.copy(alpha = 0.60f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isModeActive) (if (palette.isCloseToWhite) palette.button.copy(alpha = 0.60f) else palette.lightAccent.copy(alpha = 0.60f)) else if (palette.isCloseToWhite) palette.button.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.10f),
                        shape = CircleShape
                    )
                    .bounceClick(scaleDown = 0.82f, onClick = {
                        val nextMode = when (settings.playbackMode.trim()) {
                            "Repeat All" -> "Repeat One"
                            "Repeat One" -> "Shuffle"
                            "Shuffle" -> "Shuffle & Repeat"
                            "Shuffle & Repeat" -> "Off"
                            else -> "Repeat All"
                        }
                        onUpdateSettings { it.copy(playbackMode = nextMode) }
                    }),
                contentAlignment = Alignment.Center
            ) {
                val modeTint = if (isModeActive) (if (palette.isCloseToWhite) palette.button else palette.lightAccent) else (if (palette.isCloseToWhite) palette.button.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.80f))
                AdaptiveRoundedPlaybackModeIcon(
                    mode = settings.playbackMode,
                    tint = modeTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // BOTTOM PLAYBACK CONTROLS: [<<]  [ ▶ / ⏸ ]  [>>]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous Disc (<<)
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.65f),
                        spotColor = Color.Black.copy(alpha = 0.80f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.surfaceColor.copy(alpha = 0.95f),
                                palette.getDarkerPaletteColor().copy(alpha = 0.95f),
                                Color(0xFF141720)
                            )
                        )
                    )
                    .border(1.2.dp, if (palette.isCloseToWhite) palette.button.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f), CircleShape)
                    .bounceSeekHoldClick(
                        scaleDown = 0.85f,
                        isForward = false,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onSeek = onSeek,
                        onClick = { onPrevious() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = "Previous",
                    tint = if (palette.isCloseToWhite) palette.button else Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(26.dp)
                )
            }

            // Large Elevated Play / Pause Disc
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.75f),
                        spotColor = if (palette.isCloseToWhite) palette.button.copy(alpha = 0.35f) else palette.lightAccent.copy(alpha = 0.45f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.surfaceColor,
                                palette.getDarkerPaletteColor(),
                                Color(0xFF181C26)
                            )
                        )
                    )
                    .border(2.dp, if (palette.isCloseToWhite) palette.button else palette.lightAccent.copy(alpha = 0.50f), CircleShape)
                    .bounceClick(scaleDown = 0.88f, onClick = { onTogglePlayPause() }),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = if (palette.isCloseToWhite) palette.button else Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }

            // Next Disc (>>)
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.65f),
                        spotColor = Color.Black.copy(alpha = 0.80f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.surfaceColor.copy(alpha = 0.95f),
                                palette.getDarkerPaletteColor().copy(alpha = 0.95f),
                                Color(0xFF141720)
                            )
                        )
                    )
                    .border(1.2.dp, if (palette.isCloseToWhite) palette.button.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f), CircleShape)
                    .bounceSeekHoldClick(
                        scaleDown = 0.85f,
                        isForward = true,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onSeek = onSeek,
                        onClick = { onNext() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Next",
                    tint = if (palette.isCloseToWhite) palette.button else Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // AUXILIARY BAR: Queue & Sound Studio / Equalizer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenQueue,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceColor.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Playing Queue",
                    tint = if (palette.isCloseToWhite) palette.button else Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenSpeedPitch,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceColor.copy(alpha = 0.45f))
            ) {
                SpeedometerGaugeIcon(
                    tint = if (palette.isCloseToWhite) palette.button else Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenEqualizer,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceColor.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.SurroundSound,
                    contentDescription = "Sound Studio",
                    tint = if (palette.isCloseToWhite) palette.button else Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun CassetteThemeContent(
    track: TrackEntity,
    isPlaying: Boolean,
    progress: Float = 0.35f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "reelSpin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reelRotation"
    )
    val clampedProgress = progress.coerceIn(0f, 1f)
    val leftTapeFraction = (1f - clampedProgress).coerceIn(0.18f, 0.92f)
    val rightTapeFraction = clampedProgress.coerceIn(0.18f, 0.92f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        val cassetteWidth = min(maxWidth * 0.94f, 344.dp)
        // Brushed-analog Cassette Shell
        Box(
            modifier = Modifier
                .width(cassetteWidth)
                .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(alpha = 0.7f))
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF282420),
                            Color(0xFF1A1714),
                            Color(0xFF12100E)
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFD9B26F).copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.12f),
                            Color.Black.copy(alpha = 0.65f)
                        )
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top brushed metallic label bar with LED status light
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPlaying) Color(0xFFFFA726) else Color(0xFF6B5B4A)
                                )
                        )
                        Text(
                            text = "SIDE A  ·  TYPE II CHROME",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppFontFamily,
                            color = Color(0xFFE7CFA0).copy(alpha = 0.90f),
                            letterSpacing = 1.2.sp
                        )
                    }
                    Text(
                        text = "90",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = AppFontFamily,
                        color = Color(0xFFD99A4E)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Warm Cream Vintage Label Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFEDE1C7), Color(0xFFD7C6A2))
                            )
                        )
                        .border(1.dp, Color(0xFF3E3224).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title.ifBlank { "Untitled Track" },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppFontFamily,
                        color = Color(0xFF231C14),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Recessed smoked-glass tape window with dynamic reels & artwork center
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E1915))
                            .border(1.dp, Color(0xFF4A3D30), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CassetteSpoolReel(
                                isPlaying = isPlaying,
                                rotationDeg = if (isPlaying) rotation else 0f,
                                tapeFraction = leftTapeFraction
                            )

                            ArtworkImage(
                                artworkPath = track.artworkPath,
                                fallbackFilePath = track.filePath,
                                fallbackContentUri = track.contentUri,
                                size = 62.dp,
                                cornerRadius = 8.dp
                            )

                            CassetteSpoolReel(
                                isPlaying = isPlaying,
                                rotationDeg = if (isPlaying) -rotation * 1.15f else 0f,
                                tapeFraction = rightTapeFraction
                            )
                        }

                        // Subtle angled glass window reflection sheen
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.14f),
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.04f)
                                        )
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Lower trapezoid deck detail with corner screw dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF5A5248))
                    )
                    Text(
                        text = if (isPlaying) "HIGH BIAS · PLAYING" else "HIGH BIAS · STANDBY",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = AppFontFamily,
                        color = Color(0xFFD9B26F).copy(alpha = 0.72f),
                        letterSpacing = 1.4.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF5A5248))
                    )
                }
            }
        }
    }
}

@Composable
private fun CassetteSpoolReel(
    isPlaying: Boolean,
    rotationDeg: Float,
    tapeFraction: Float
) {
    Canvas(modifier = Modifier.size(50.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f
        val tapeR = maxR * (0.58f + 0.36f * tapeFraction)
        // Magnetic tape coil ring
        drawCircle(
            color = Color(0xFF3A291C),
            radius = tapeR,
            center = center
        )
        drawCircle(
            color = Color(0xFF5A402C),
            radius = tapeR,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
        // Rotating inner white hub with 6 radial spokes
        withTransform({
            rotate(degrees = rotationDeg, pivot = center)
        }) {
            val hubR = maxR * 0.44f
            drawCircle(
                color = Color(0xFFF3EFE6),
                radius = hubR,
                center = center
            )
            for (i in 0 until 6) {
                val angleRad = Math.toRadians((i * 60).toDouble())
                val start = Offset(
                    x = center.x + (cos(angleRad) * hubR * 0.32f).toFloat(),
                    y = center.y + (sin(angleRad) * hubR * 0.32f).toFloat()
                )
                val end = Offset(
                    x = center.x + (cos(angleRad) * hubR * 0.92f).toFloat(),
                    y = center.y + (sin(angleRad) * hubR * 0.92f).toFloat()
                )
                drawLine(
                    color = Color(0xFF1F1A16),
                    start = start,
                    end = end,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = if (isPlaying) Color(0xFFD99A4E) else Color(0xFF1F1A16),
                radius = hubR * 0.28f,
                center = center
            )
        }
    }
}

@Composable
private fun FluidThemeContent(track: TrackEntity, isPlaying: Boolean, palette: ExtractedPalette) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val artSize = min(min(maxWidth * 0.85f, maxHeight * 0.85f), 290.dp)
        Box(
            modifier = Modifier
                .size(artSize)
                .blur(50.dp)
                .background(palette.accentColor.copy(alpha = 0.55f), CircleShape)
        )

        AnimatedContent(
            targetState = track.id,
            transitionSpec = {
                if (targetState == initialState) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (slideInHorizontally(
                        initialOffsetX = { (it * 0.70f).toInt() },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(animationSpec = tween(380, easing = LinearOutSlowInEasing)) + scaleIn(
                        initialScale = 0.86f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )).togetherWith(
                        slideOutHorizontally(
                            targetOffsetX = { -(it * 0.70f).toInt() },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeOut(animationSpec = tween(320, easing = FastOutLinearInEasing)) + scaleOut(
                            targetScale = 0.86f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    )
                }
            },
            label = "fluidThemeArtworkCarousel"
        ) { _ ->
            ArtworkImage(
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri,
                size = artSize * 0.94f,
                cornerRadius = 48.dp
            )
        }
    }
}

// ====================== SEEK BARS ======================

@Composable
fun AurumGlassSeekBar(
    track: TrackEntity,
    positionMs: Long,
    durationMs: Long,
    settings: UserSettings,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    isCompact: Boolean = false
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableLongStateOf(0L) }

    val currentDuration = durationMs.coerceAtLeast(1L)
    val latestDuration by rememberUpdatedState(currentDuration)
    val latestOnSeek by rememberUpdatedState(onSeek)

    val currentPos = if (isDragging) dragPos else positionMs
    val progress = if (durationMs > 0) (currentPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val remainingMs = (durationMs - currentPos).coerceAtLeast(0L)

    val animatedThumbSize by animateDpAsState(
        targetValue = if (isDragging) (if (isCompact) 20.dp else 25.dp) else (if (isCompact) 18.dp else 22.dp),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "aurumThumbExpansion"
    )

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (isDragging) (if (isCompact) 11.dp else 14.dp) else (if (isCompact) 8.dp else 10.dp),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "aurumTrackExpansion"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 28.dp else 36.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val newProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val target = (newProgress * latestDuration).toLong()
                        latestOnSeek(target)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val newProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragPos = (newProgress * latestDuration).toLong()
                        },
                        onDragEnd = {
                            isDragging = false
                            latestOnSeek(dragPos)
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val newProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragPos = (newProgress * latestDuration).toLong()
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val thumbSizePx = with(LocalDensity.current) { animatedThumbSize.toPx() }
            val thumbOffsetXDp = with(LocalDensity.current) {
                ((progress * (widthPx - thumbSizePx))).coerceIn(0f, widthPx - thumbSizePx).toDp()
            }

            val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.25

            // Inactive background track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedTrackHeight)
                    .clip(CircleShape)
                    .background(if (isDarkAccent) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.15f))
            )

            // Active progress track (Capsule shape progress bar without progressive ballhead thumb)
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(animatedTrackHeight)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accentColor.copy(alpha = 0.85f),
                                accentColor
                            )
                        )
                    )
            )
        }

        Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 6.dp))

        val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.25
        // Timestamp & Codec capsule sub-row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMsToTime(currentPos),
                fontSize = 12.sp,
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.55f)
            )

            if (settings.showSongInfo) {
                // Center codec capsule badge
                val codecText = when {
                    track.mime.contains("flac", ignoreCase = true) || track.fileName.endsWith(".flac", ignoreCase = true) -> "LOSSLESS • FLAC"
                    track.mime.contains("alac", ignoreCase = true) || track.fileName.endsWith(".m4a", ignoreCase = true) -> "LOSSLESS • ALAC"
                    track.mime.contains("wav", ignoreCase = true) || track.fileName.endsWith(".wav", ignoreCase = true) -> "HI-RES • WAV"
                    track.mime.contains("ogg", ignoreCase = true) || track.fileName.endsWith(".ogg", ignoreCase = true) -> "OGG"
                    track.mime.contains("aac", ignoreCase = true) || track.fileName.endsWith(".aac", ignoreCase = true) -> "AAC"
                    track.mime.contains("opus", ignoreCase = true) || track.fileName.endsWith(".opus", ignoreCase = true) -> "OPUS"
                    track.fileName.contains(".") -> track.fileName.substringAfterLast('.').uppercase()
                    else -> "LOSSLESS"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDarkAccent) accentColor.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = codecText,
                        fontSize = 10.sp,
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (isDarkAccent) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.70f)
                    )
                }
            }

            Text(
                text = "-${formatMsToTime(remainingMs)}",
                fontSize = 12.sp,
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun StandardSeekBar(
    positionMs: Long,
    durationMs: Long,
    accentColor: Color,
    trackHeight: Dp = 6.dp,
    onSeek: (Long) -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableLongStateOf(0L) }

    val currentDuration = durationMs.coerceAtLeast(1L)
    val latestDuration by rememberUpdatedState(currentDuration)
    val latestOnSeek by rememberUpdatedState(onSeek)

    val currentPos = if (isDragging) dragPos else positionMs
    val progress = if (durationMs > 0) (currentPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val remainingMs = (durationMs - currentPos).coerceAtLeast(0L)

    val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.25
    Column {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(if (isDarkAccent) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.22f))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val newProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestOnSeek((newProgress * latestDuration).toLong())
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val newProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragPos = (newProgress * latestDuration).toLong()
                        },
                        onDragEnd = {
                            isDragging = false
                            latestOnSeek(dragPos)
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val newProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragPos = (newProgress * latestDuration).toLong()
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatMsToTime(currentPos),
                fontSize = 12.sp,
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.65f)
            )
            Text(
                text = "-${formatMsToTime(remainingMs)}",
                fontSize = 12.sp,
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

// ====================== FLUID WAVE NOW PLAYING LAYOUT (1:1 VISUAL MATCH TO SCREENSHOTS) ======================

@Composable
fun FluidWaveNowPlayingLayout(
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
    onOpenSpeedPitch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit,
    trackTransitionDirection: Int = 1
) {
    var modeToastText by remember { mutableStateOf<String?>(null) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var carouselDirection by remember { mutableStateOf(trackTransitionDirection) }

    LaunchedEffect(trackTransitionDirection) {
        carouselDirection = trackTransitionDirection
    }

    LaunchedEffect(modeToastText) {
        if (modeToastText != null) {
            delay(1400)
            modeToastText = null
        }
    }

    var artworkSwipeAccumulator by remember { mutableFloatStateOf(0f) }

    val animatedPrimary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "fluidPrimaryAnim"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "fluidSecondaryAnim"
    )
    val animatedBgColor by animateColorAsState(
        targetValue = palette.backgroundColor,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "fluidBgAnim"
    )

    var waveAnimPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var lastTime = withFrameNanos { it }
            while (isActive) {
                withFrameNanos { frameTime ->
                    val dt = (frameTime - lastTime) / 1_000_000_000f
                    lastTime = frameTime
                    waveAnimPhase += dt * 1.25f
                }
            }
        }
    }

    val isNearWhiteOrBright = palette.isCloseToWhite || !palette.isDark || ColorUtils.calculateLuminance(palette.backgroundColor.toArgb()) > 0.45
    val fluidControlsColor = if (isNearWhiteOrBright) palette.button else palette.lightAccent

    val saturatedHeartAccent = remember(palette) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 1.35f).coerceIn(0.85f, 1.0f), hsl[2].coerceIn(0.48f, 0.60f))))
    }

    val waveLighterAccentTarget = remember(palette, isNearWhiteOrBright) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        val hue = hsl[0]
        val sat = hsl[1]
        if (isNearWhiteOrBright) {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.75f, 1.0f), 0.28f)))
        } else {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.60f, 0.90f), 0.82f)))
        }
    }

    val animatedWaveLighterAccent by animateColorAsState(
        targetValue = waveLighterAccentTarget,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "fluidWaveLighterAccentAnim"
    )

    val waveAccentMidTarget = remember(palette, isNearWhiteOrBright) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
        val hue = hsl[0]
        val sat = hsl[1]
        if (isNearWhiteOrBright) {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.70f, 1.0f), 0.40f)))
        } else {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.70f, 0.95f), 0.65f)))
        }
    }

    val animatedWaveAccentMid by animateColorAsState(
        targetValue = waveAccentMidTarget,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "fluidWaveAccentMidAnim"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to animatedPrimary.copy(alpha = 0.68f),
                    0.24f to animatedPrimary.copy(alpha = 0.42f),
                    0.52f to animatedSecondary.copy(alpha = 0.24f),
                    0.80f to animatedBgColor.copy(alpha = 0.92f),
                    1.0f to animatedBgColor
                )
            )
    ) {
        // Remarkable Material You Dynamic Fluid Wave Gradient Curve (Continuous, smooth outline, no corners)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Soft ambient radial aura behind the artwork
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.42f),
                        animatedSecondary.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.35f),
                    radius = w * 0.75f
                ),
                center = Offset(w * 0.5f, h * 0.35f),
                radius = w * 0.75f
            )

            // 2. Harmonic Fluid Gradient Ocean Wave 1 (Primary to Secondary flowing wave with smooth curve)
            val waveY1 = h * 0.45f
            val amp1 = 26.dp.toPx()
            val freq1 = 0.0038f
            val steps = 60

            val wavePoints1 = ArrayList<Offset>(steps + 1)
            for (i in 0..steps) {
                val x = (w / steps) * i
                val y = waveY1 +
                        sin((x * freq1) + waveAnimPhase) * amp1 +
                        cos((x * freq1 * 0.6f) - waveAnimPhase * 0.8f) * (amp1 * 0.42f) +
                        sin((x * freq1 * 1.3f) + waveAnimPhase * 1.1f) * (amp1 * 0.16f)
                wavePoints1.add(Offset(x, y))
            }

            val fillPath1 = Path().apply {
                moveTo(0f, h)
                lineTo(wavePoints1.first().x, wavePoints1.first().y)
                for (i in 1 until wavePoints1.size) {
                    val pPrev = wavePoints1[i - 1]
                    val pCur = wavePoints1[i]
                    val midX = (pPrev.x + pCur.x) / 2f
                    val midY = (pPrev.y + pCur.y) / 2f
                    quadraticBezierTo(pPrev.x, pPrev.y, midX, midY)
                }
                lineTo(wavePoints1.last().x, wavePoints1.last().y)
                lineTo(w, h)
                close()
            }

            drawPath(
                path = fillPath1,
                brush = Brush.verticalGradient(
                    0.0f to animatedPrimary.copy(alpha = 0.32f),
                    0.45f to animatedSecondary.copy(alpha = 0.18f),
                    1.0f to Color.Transparent,
                    startY = waveY1 - amp1,
                    endY = h * 0.88f
                )
            )

            val strokePath1 = Path().apply {
                moveTo(wavePoints1.first().x, wavePoints1.first().y)
                for (i in 1 until wavePoints1.size) {
                    val pPrev = wavePoints1[i - 1]
                    val pCur = wavePoints1[i]
                    val midX = (pPrev.x + pCur.x) / 2f
                    val midY = (pPrev.y + pCur.y) / 2f
                    quadraticBezierTo(pPrev.x, pPrev.y, midX, midY)
                }
                lineTo(wavePoints1.last().x, wavePoints1.last().y)
            }

            drawPath(
                path = strokePath1,
                brush = Brush.horizontalGradient(
                    0.0f to animatedPrimary.copy(alpha = 0.15f),
                    0.35f to animatedPrimary.copy(alpha = 0.85f),
                    0.65f to animatedSecondary.copy(alpha = 0.85f),
                    1.0f to animatedSecondary.copy(alpha = 0.15f)
                ),
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 3. Counter-Harmonic Fluid Gradient Ocean Wave 2 (Secondary to Primary glowing crest)
            val waveY2 = h * 0.49f
            val amp2 = 20.dp.toPx()
            val freq2 = 0.0046f

            val wavePoints2 = ArrayList<Offset>(steps + 1)
            for (i in 0..steps) {
                val x = (w / steps) * i
                val y = waveY2 +
                        cos((x * freq2) - waveAnimPhase * 0.9f) * amp2 +
                        sin((x * freq2 * 0.55f) + waveAnimPhase * 0.75f) * (amp2 * 0.38f)
                wavePoints2.add(Offset(x, y))
            }

            val fillPath2 = Path().apply {
                moveTo(0f, h)
                lineTo(wavePoints2.first().x, wavePoints2.first().y)
                for (i in 1 until wavePoints2.size) {
                    val pPrev = wavePoints2[i - 1]
                    val pCur = wavePoints2[i]
                    val midX = (pPrev.x + pCur.x) / 2f
                    val midY = (pPrev.y + pCur.y) / 2f
                    quadraticBezierTo(pPrev.x, pPrev.y, midX, midY)
                }
                lineTo(wavePoints2.last().x, wavePoints2.last().y)
                lineTo(w, h)
                close()
            }

            drawPath(
                path = fillPath2,
                brush = Brush.verticalGradient(
                    0.0f to animatedSecondary.copy(alpha = 0.24f),
                    0.50f to animatedPrimary.copy(alpha = 0.12f),
                    1.0f to Color.Transparent,
                    startY = waveY2 - amp2,
                    endY = h * 0.92f
                )
            )

            val strokePath2 = Path().apply {
                moveTo(wavePoints2.first().x, wavePoints2.first().y)
                for (i in 1 until wavePoints2.size) {
                    val pPrev = wavePoints2[i - 1]
                    val pCur = wavePoints2[i]
                    val midX = (pPrev.x + pCur.x) / 2f
                    val midY = (pPrev.y + pCur.y) / 2f
                    quadraticBezierTo(pPrev.x, pPrev.y, midX, midY)
                }
                lineTo(wavePoints2.last().x, wavePoints2.last().y)
            }

            drawPath(
                path = strokePath2,
                brush = Brush.horizontalGradient(
                    0.0f to animatedSecondary.copy(alpha = 0.10f),
                    0.35f to animatedSecondary.copy(alpha = 0.65f),
                    0.75f to animatedPrimary.copy(alpha = 0.65f),
                    1.0f to animatedPrimary.copy(alpha = 0.10f)
                ),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 4. Third delicate sub-harmonic shimmer crest & drifting caustic flecks for ocean depth
            val waveY3 = h * 0.56f
            val amp3 = 14.dp.toPx()
            val freq3 = 0.0054f
            val crestPath3 = Path().apply {
                moveTo(0f, waveY3 + sin(waveAnimPhase * 1.1f) * amp3)
                for (i in 1..steps) {
                    val x = (w / steps) * i
                    val y = waveY3 +
                            sin((x * freq3) + waveAnimPhase * 1.15f + 0.9f) * amp3 +
                            cos((x * freq3 * 0.5f) - waveAnimPhase * 0.6f) * (amp3 * 0.35f)
                    lineTo(x, y)
                }
            }
            drawPath(
                path = crestPath3,
                brush = Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.25f to animatedWaveLighterAccent.copy(alpha = 0.36f),
                    0.50f to Color.White.copy(alpha = 0.28f),
                    0.75f to animatedWaveAccentMid.copy(alpha = 0.34f),
                    1.0f to Color.Transparent
                ),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            )

            for (idx in 0..7) {
                val fx = w * (((idx * 0.137f) + waveAnimPhase * 0.018f * (if (idx % 2 == 0) 1f else -0.7f)) % 1f).let { if (it < 0f) it + 1f else it }
                val fy = waveY1 + sin(fx * freq1 * 1.2f + waveAnimPhase + idx) * (amp1 * 1.4f) - (idx % 3) * 18.dp.toPx()
                val r = (1.6f + (idx % 3) * 1.1f).dp.toPx()
                drawCircle(
                    color = animatedWaveLighterAccent.copy(alpha = 0.18f + 0.12f * sin(waveAnimPhase * 1.4f + idx)),
                    radius = r,
                    center = Offset(fx, fy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Header Bar: Down Caret, "Now Playing", 3-Dots Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular container background for back arrow / collapse button (matching the 3-dot menu button)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            spotColor = animatedWaveLighterAccent.copy(alpha = 0.55f),
                            ambientColor = animatedWaveLighterAccent.copy(alpha = 0.35f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    animatedWaveLighterAccent.copy(alpha = 0.28f),
                                    animatedWaveAccentMid.copy(alpha = 0.18f),
                                    animatedWaveLighterAccent.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                1.4.dp,
                                Brush.linearGradient(
                                    colors = listOf(
                                        animatedWaveLighterAccent.copy(alpha = 0.75f),
                                        animatedWaveAccentMid.copy(alpha = 0.45f)
                                    )
                                )
                            ),
                            CircleShape
                        )
                        .bounceClick(scaleDown = 0.85f, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = animatedWaveLighterAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Luminous translucent status capsule with playful dramatic playing/paused animation
                val wavePillScale = remember { Animatable(1f) }
                val wavePillRotation = remember { Animatable(0f) }
                val wavePillOffsetY = remember { Animatable(0f) }
                var wavePillMounted by remember { mutableStateOf(false) }

                LaunchedEffect(isPlaying) {
                    if (!wavePillMounted) {
                        wavePillMounted = true
                        return@LaunchedEffect
                    }
                    launch {
                        wavePillScale.snapTo(if (isPlaying) 1.24f else 0.80f)
                        wavePillScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = 0.36f,
                                stiffness = 360f
                            )
                        )
                    }
                    launch {
                        wavePillRotation.snapTo(if (isPlaying) -6.5f else 6.5f)
                        wavePillRotation.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.34f,
                                stiffness = 320f
                            )
                        )
                    }
                    launch {
                        wavePillOffsetY.snapTo(if (isPlaying) -10f else 8f)
                        wavePillOffsetY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.42f,
                                stiffness = 380f
                            )
                        )
                    }
                }

                val wavePillBg by animateColorAsState(
                    targetValue = if (isPlaying) {
                        animatedWaveLighterAccent.copy(alpha = 0.18f)
                    } else {
                        Color.White.copy(alpha = 0.08f)
                    },
                    animationSpec = tween(durationMillis = 280),
                    label = "wavePillBg"
                )
                val wavePillBorderStart by animateColorAsState(
                    targetValue = if (isPlaying) {
                        animatedWaveLighterAccent.copy(alpha = 0.65f)
                    } else {
                        Color.White.copy(alpha = 0.24f)
                    },
                    animationSpec = tween(durationMillis = 280),
                    label = "wavePillBorderStart"
                )
                val wavePillBorderEnd by animateColorAsState(
                    targetValue = if (isPlaying) {
                        animatedWaveAccentMid.copy(alpha = 0.36f)
                    } else {
                        Color.White.copy(alpha = 0.12f)
                    },
                    animationSpec = tween(durationMillis = 280),
                    label = "wavePillBorderEnd"
                )
                val wavePillGlow by animateDpAsState(
                    targetValue = if (isPlaying) 10.dp else 0.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "wavePillGlow"
                )

                Surface(
                    shape = CircleShape,
                    color = wavePillBg,
                    border = BorderStroke(
                        1.1.dp,
                        Brush.horizontalGradient(
                            listOf(
                                wavePillBorderStart,
                                wavePillBorderEnd
                            )
                        )
                    ),
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = wavePillScale.value
                            scaleY = wavePillScale.value
                            rotationZ = wavePillRotation.value
                            translationY = wavePillOffsetY.value
                        }
                        .shadow(
                            elevation = wavePillGlow,
                            shape = CircleShape,
                            spotColor = animatedWaveLighterAccent.copy(alpha = 0.55f),
                            ambientColor = animatedWaveAccentMid.copy(alpha = 0.35f)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                (scaleIn(
                                    initialScale = 0.2f,
                                    animationSpec = spring(dampingRatio = 0.40f, stiffness = 420f)
                                ) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(
                                        targetScale = 0.2f,
                                        animationSpec = tween(140)
                                    ) + fadeOut(tween(120)))
                            },
                            label = "wavePillBadge"
                        ) { playing ->
                            if (playing) {
                                MiniWaveformVisualizer(
                                    isPlaying = true,
                                    color = animatedWaveLighterAccent,
                                    height = 12.dp,
                                    barWidth = 2.dp,
                                    barCount = 3
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pause,
                                        contentDescription = "Paused",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                val enterOffset: (Int) -> Int = if (targetState) { h -> h } else { h -> -h }
                                val exitOffset: (Int) -> Int = if (targetState) { h -> -h } else { h -> h }
                                (slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 360f),
                                    initialOffsetY = enterOffset
                                ) + scaleIn(
                                    initialScale = 0.80f,
                                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 360f)
                                ) + fadeIn(tween(200))) togetherWith
                                    (slideOutVertically(
                                        animationSpec = tween(170, easing = FastOutLinearInEasing),
                                        targetOffsetY = exitOffset
                                    ) + scaleOut(
                                        targetScale = 0.80f,
                                        animationSpec = tween(150)
                                    ) + fadeOut(tween(140))) using SizeTransform(clip = false)
                            },
                            label = "wavePillText"
                        ) { playing ->
                            Text(
                                text = if (playing) "Now Playing" else "Playback Paused",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = AppFontFamily,
                                color = if (playing) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.78f),
                                letterSpacing = 0.3.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Prominent three-dot options button with Material You lighter accents (Fluid Wave exclusive)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            spotColor = animatedWaveLighterAccent.copy(alpha = 0.55f),
                            ambientColor = animatedWaveLighterAccent.copy(alpha = 0.35f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    animatedWaveLighterAccent.copy(alpha = 0.28f),
                                    animatedWaveAccentMid.copy(alpha = 0.18f),
                                    animatedWaveLighterAccent.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                1.4.dp,
                                Brush.linearGradient(
                                    colors = listOf(
                                        animatedWaveLighterAccent.copy(alpha = 0.75f),
                                        animatedWaveAccentMid.copy(alpha = 0.45f)
                                    )
                                )
                            ),
                            CircleShape
                        )
                        .bounceClick(scaleDown = 0.85f, onClick = onOpenMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options",
                        tint = animatedWaveLighterAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // 2. Center Album Artwork Container
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = { onTogglePlayPause() },
                            onLongPress = { onOpenMenu() }
                        )
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { artworkSwipeAccumulator = 0f },
                            onDragEnd = {
                                if (artworkSwipeAccumulator < -80f) {
                                    carouselDirection = 1
                                    onNext()
                                } else if (artworkSwipeAccumulator > 80f) {
                                    carouselDirection = -1
                                    onPrevious()
                                }
                                artworkSwipeAccumulator = 0f
                            },
                            onDragCancel = { artworkSwipeAccumulator = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                artworkSwipeAccumulator += dragAmount
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val artSize = min(min(maxWidth * 0.95f, maxHeight * 0.95f), 335.dp)
                AnimatedContent(
                    targetState = track.id,
                    transitionSpec = {
                        if (targetState == initialState) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val isNext = carouselDirection >= 0
                            val slideInOffset: (Int) -> Int = { fullWidth -> if (isNext) (fullWidth * 0.75f).toInt() else -(fullWidth * 0.75f).toInt() }
                            val slideOutOffset: (Int) -> Int = { fullWidth -> if (isNext) -(fullWidth * 0.75f).toInt() else (fullWidth * 0.75f).toInt() }

                            (slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                initialOffsetX = slideInOffset
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                            ) + scaleIn(
                                initialScale = 0.88f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    targetOffsetX = slideOutOffset
                                ) + fadeOut(
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                ) + scaleOut(
                                    targetScale = 0.88f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            ).using(SizeTransform(clip = false))
                        }
                    },
                    label = "fluidArtworkCarousel"
                ) { _ ->
                    ArtworkImage(
                        artworkPath = track.artworkPath,
                        fallbackFilePath = track.filePath,
                        fallbackContentUri = track.contentUri,
                        size = artSize,
                        cornerRadius = 30.dp,
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(30.dp))
                    )
                }
            }

            // 3. Track Info (Centered Title & Artist)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SinglePassMarqueeTitle(
                    text = track.title,
                    trackId = track.id,
                    fontSize = 25.5.sp,
                    lineHeight = 29.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.1).sp,
                    fontFamily = AppFontFamily,
                    color = if (isNearWhiteOrBright) palette.button else Color.White,
                    textAlign = TextAlign.Center,
                    isCentered = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = track.artist.ifBlank { "Unknown Artist" },
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.1.sp,
                    color = if (isNearWhiteOrBright) palette.textSecondary else palette.primaryColor.copy(alpha = 0.95f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        val art = track.artist.trim()
                        val isUnknown = art.isBlank() || art.equals("<unknown>", ignoreCase = true) || art.equals("Unknown Artist", ignoreCase = true) || art.equals("Unknown", ignoreCase = true)
                        val target = if (isUnknown) "Unknown Artist" else art
                        onOpenArtist(target)
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Animated Capsule Wavy Progress Bar
            FluidCapsuleWavySeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                accentColor = fluidControlsColor,
                onSeek = onSeek,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Playback Controls (Shuffle, Prev, Glowing Play/Pause, Next, Repeat)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle Button with smooth curved-path icon & bounce feedback
                val isShuffle = settings.playbackMode == "Shuffle" || settings.playbackMode == "Shuffle & Repeat"
                Box(
                    modifier = Modifier
                        .playbackModePopElastic(isShuffle)
                        .size(52.dp)
                        .clip(CircleShape)
                        .bounceClick(scaleDown = 0.80f, onClick = {
                            val nextMode = when (settings.playbackMode.trim()) {
                                "Shuffle" -> "Shuffle & Repeat"
                                "Shuffle & Repeat" -> "Off"
                                "Repeat All" -> "Shuffle"
                                "Repeat One" -> "Shuffle"
                                else -> "Shuffle"
                            }
                            onUpdateSettings { it.copy(playbackMode = nextMode) }
                            modeToastText = when (nextMode) {
                                "Shuffle" -> "Shuffle Mode"
                                "Shuffle & Repeat" -> "Shuffle & Repeat"
                                else -> "Shuffle Off"
                            }
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    AirPlayIcon(
                        tint = if (isShuffle) fluidControlsColor else (if (isNearWhiteOrBright) palette.button.copy(alpha = 0.70f) else Color.White),
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Previous Track Button with hold-to-rewind
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .bounceSeekHoldClick(
                            scaleDown = 0.85f,
                            isForward = false,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = {
                                carouselDirection = -1
                                onPrevious()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    FluidThickRoundedSkipIcon(
                        isNext = false,
                        tint = fluidControlsColor,
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Glowing Play/Pause Button (Centered play button inside rounded square background)
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    fluidControlsColor.copy(alpha = 0.36f),
                                    fluidControlsColor.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .border(1.4.dp, fluidControlsColor.copy(alpha = 0.40f), RoundedCornerShape(22.dp))
                        .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 9.5.dp, height = 30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(fluidControlsColor)
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 9.5.dp, height = 30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(fluidControlsColor)
                            )
                        }
                    } else {
                        FluidThickPlayIcon(
                            tint = fluidControlsColor,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                // Next Track Button with hold-to-fast-forward
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .bounceSeekHoldClick(
                            scaleDown = 0.85f,
                            isForward = true,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeek = onSeek,
                            onClick = {
                                carouselDirection = 1
                                onNext()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    FluidThickRoundedSkipIcon(
                        isNext = true,
                        tint = fluidControlsColor,
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Repeat Button with smooth curved-path icon & bounce feedback (Cycle All -> One -> Off)
                val isRepeatAll = settings.playbackMode == "Repeat All"
                val isRepeatOne = settings.playbackMode == "Repeat One"
                val isRepeatActive = isRepeatAll || isRepeatOne || settings.playbackMode == "Shuffle & Repeat"
                Box(
                    modifier = Modifier
                        .playbackModePopElastic(settings.playbackMode)
                        .size(52.dp)
                        .clip(CircleShape)
                        .bounceClick(scaleDown = 0.80f, onClick = {
                            val nextMode = when (settings.playbackMode.trim()) {
                                "Repeat All" -> "Repeat One"
                                "Repeat One" -> "Off"
                                "Shuffle & Repeat" -> "Shuffle"
                                "Shuffle" -> "Shuffle & Repeat"
                                else -> "Repeat All"
                            }
                            onUpdateSettings { it.copy(playbackMode = nextMode) }
                            modeToastText = when (nextMode) {
                                "Repeat All" -> "Repeat All"
                                "Repeat One" -> "Repeat One"
                                "Shuffle & Repeat" -> "Shuffle & Repeat"
                                else -> "Repeat Off"
                            }
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    CurvedRepeatIcon(
                        tint = if (isRepeatActive) fluidControlsColor else (if (isNearWhiteOrBright) palette.button.copy(alpha = 0.70f) else Color.White),
                        isRepeatOne = isRepeatOne,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Bottom Action Bar: Lyrics Bubble, Star Favorite, Equalizer 3-Bars
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Speed & Pitch Gauge Icon (Dynamic Material You tint)
                IconButton(
                    onClick = onOpenSpeedPitch,
                    modifier = Modifier.size(44.dp)
                ) {
                    SpeedometerGaugeIcon(
                        tint = fluidControlsColor,
                        modifier = Modifier.size(25.dp)
                    )
                }

                // Center: Star Favorite with remarkable indicator
                NowPlayingStarButton(
                    isFavorite = track.isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    size = 44.dp,
                    iconSize = 24.dp,
                    activeColor = if (isNearWhiteOrBright) palette.button else saturatedHeartAccent
                )

                // Right: Equalizer
                IconButton(
                    onClick = onOpenEqualizer,
                    modifier = Modifier.size(44.dp)
                ) {
                    EqualizerThreeCapsulesIcon(
                        tint = fluidControlsColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        if (showLyricsDialog) {
            LyricsDialog(
                track = track,
                palette = palette,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                keepScreenOn = settings.keepScreenOnLyrics,
                onToggleKeepScreenOn = { en -> onUpdateSettings { it.copy(keepScreenOnLyrics = en) } },
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onDismiss = { showLyricsDialog = false }
            )
        }

        // Floating Mode Toast Overlay with pure white text and flying fade-out animation
        AnimatedVisibility(
            visible = modeToastText != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240, easing = LinearOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(400, easing = FastOutLinearInEasing)) + slideOutVertically(tween(400, easing = FastOutSlowInEasing)) { -it },
            modifier = Modifier
                .padding(bottom = 76.dp)
                .align(Alignment.BottomCenter)
        ) {
            modeToastText?.let { title ->
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ====================== ANIMATED CAPSULE WAVY PROGRESS BAR ======================

@Composable
fun FluidCapsuleWavySeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveAnimation")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831853f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var isSeekingInProgress by remember { mutableStateOf(false) }
    var lastSoughtProgress by remember { mutableFloatStateOf(0f) }

    val currentDuration = durationMs.coerceAtLeast(1L)
    val latestDuration by rememberUpdatedState(currentDuration)
    val latestOnSeek by rememberUpdatedState(onSeek)

    val actualProgress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    LaunchedEffect(positionMs) {
        if (isSeekingInProgress) {
            val diffMs = kotlin.math.abs(positionMs - (lastSoughtProgress * currentDuration).toLong())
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

    val currentProgress = when {
        isDragging -> dragProgress
        isSeekingInProgress -> lastSoughtProgress
        else -> actualProgress
    }
    val currentDisplayMs = (currentProgress * currentDuration).toLong()

    val animatedThumbRadius by animateDpAsState(
        targetValue = if (isDragging) 9.5.dp else 5.5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "fluidThumbExpansion"
    )

    val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.35

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(currentDuration) {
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

                        val finalProg = (curX / totalW).coerceIn(0f, 1f)
                        dragProgress = finalProg
                        lastSoughtProgress = finalProg
                        isSeekingInProgress = true
                        isDragging = false
                        latestOnSeek((finalProg * latestDuration).toLong())
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h / 2f
                val progressX = (currentProgress * w).coerceIn(0f, w)

                // 1. Unplayed straight line from progressX to w
                if (progressX < w) {
                    drawLine(
                        color = if (isDarkAccent) accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.25f),
                        start = Offset(progressX, midY),
                        end = Offset(w, midY),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // 2. Played animated wave path with progressive Material You gradient
                if (progressX > 0f) {
                    val wavePath = Path()
                    val waveGlowPath = Path()

                    val wavelength = 65.dp.toPx()
                    val amplitude = 4.2.dp.toPx()
                    val stepPx = 2f

                    var curX = 0f
                    val currentPhase = if (isPlaying) phase else 0f
                    val startY = midY + sin((curX / wavelength) * 6.2831853f - currentPhase) * amplitude
                    wavePath.moveTo(0f, startY)
                    waveGlowPath.moveTo(0f, startY)

                    val taperLength = (35.dp.toPx()).coerceAtMost(progressX)
                    while (curX < progressX) {
                        curX += stepPx
                        if (curX > progressX) curX = progressX
                        val distToEnd = progressX - curX
                        val damp = if (distToEnd < taperLength && taperLength > 0f) {
                            distToEnd / taperLength
                        } else {
                            1f
                        }
                        val currentY = midY + sin((curX / wavelength) * 6.2831853f - currentPhase) * (amplitude * damp)
                        wavePath.lineTo(curX, currentY)
                        waveGlowPath.lineTo(curX, currentY)
                    }

                    val progressiveBrush = Brush.horizontalGradient(
                        colors = if (isDarkAccent) {
                            listOf(
                                accentColor.copy(alpha = 0.80f),
                                accentColor,
                                accentColor
                            )
                        } else {
                            listOf(
                                accentColor.copy(alpha = 0.70f),
                                accentColor,
                                Color(0xFFE0E0FF)
                            )
                        },
                        startX = 0f,
                        endX = progressX.coerceAtLeast(1f)
                    )

                    // Outer glowing capsule wave ribbon with progressive gradient
                    drawPath(
                        path = waveGlowPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.20f),
                                accentColor.copy(alpha = 0.40f)
                            ),
                            startX = 0f,
                            endX = progressX.coerceAtLeast(1f)
                        ),
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Core crisp progressive wave line
                    drawPath(
                        path = wavePath,
                        brush = progressiveBrush,
                        style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Expanding circular scrubber thumb knob pinned horizontally in a straight line
                    val thumbY = midY
                    drawCircle(
                        color = if (isDarkAccent) accentColor else Color.White,
                        radius = animatedThumbRadius.toPx(),
                        center = Offset(progressX, thumbY)
                    )
                    if (isDragging) {
                        drawCircle(
                            color = if (isDarkAccent) Color.White else accentColor,
                            radius = (animatedThumbRadius - 2.5.dp).toPx().coerceAtLeast(1f),
                            center = Offset(progressX, thumbY)
                        )
                    }
                } else {
                    // Progress is 0 -> draw thumb at start
                    drawCircle(
                        color = if (isDarkAccent) accentColor else Color.White,
                        radius = animatedThumbRadius.toPx(),
                        center = Offset(0f, midY)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Timestamps below the wave
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatMsToTime(currentDisplayMs),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.65f)
            )
            Text(
                text = formatMsToTime(durationMs),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal,
                color = if (isDarkAccent) accentColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

// ====================== LYRICS SPEECH BUBBLE ICON (iOS quote.bubble) ======================

@Composable
fun LyricsSpeechBubbleIcon(
    tint: Color = Color.White.copy(alpha = 0.70f),
    modifier: Modifier = Modifier.size(25.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.086f

        // 1. Circular / oval speech-bubble outline with a smooth bottom-left message tail
        val cx = w * 0.50f
        val cy = h * 0.455f
        val rx = w * 0.39f
        val ry = h * 0.325f
        val bubbleRect = Rect(cx - rx, cy - ry, cx + rx, cy + ry)

        // Sweep around the oval leaving a neat opening at the bottom-left for the tail
        val tailStartAngleDeg = 132f
        val tailEndAngleDeg = 104f
        val sweepDeg = 360f - (tailStartAngleDeg - tailEndAngleDeg)

        val endRad = Math.toRadians(tailEndAngleDeg.toDouble())
        val endX = (cx + rx * kotlin.math.cos(endRad)).toFloat()
        val endY = (cy + ry * kotlin.math.sin(endRad)).toFloat()

        val bubblePath = Path().apply {
            arcTo(
                rect = bubbleRect,
                startAngleDegrees = tailStartAngleDeg,
                sweepAngleDegrees = sweepDeg,
                forceMoveTo = true
            )
            // Smooth tapering curved tail sweeping down-left then connecting seamlessly back to the oval
            quadraticTo(
                w * 0.33f, h * 0.86f,
                w * 0.16f, h * 0.86f
            )
            quadraticTo(
                w * 0.25f, h * 0.77f,
                (cx + rx * kotlin.math.cos(Math.toRadians(tailStartAngleDeg.toDouble()))).toFloat(),
                (cy + ry * kotlin.math.sin(Math.toRadians(tailStartAngleDeg.toDouble()))).toFloat()
            )
            close()
        }

        // Guard variable usage for clarity
        if (endX.isFinite() && endY.isFinite()) {
            drawPath(
                path = bubblePath,
                color = tint,
                style = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // 2. Twin solid closing quotation marks centered cleanly inside the bubble (gently enlarged)
        val hr = w * 0.068f
        val hy = h * 0.402f
        val quoteCentersX = floatArrayOf(w * 0.408f, w * 0.592f)

        quoteCentersX.forEach { hx ->
            // Solid circular upper bulb
            drawCircle(
                color = tint,
                radius = hr,
                center = Offset(hx, hy)
            )
            // Smooth tapering curved comma tail sweeping down-left
            val tailPath = Path().apply {
                moveTo(hx + hr * 0.96f, hy)
                cubicTo(
                    hx + hr * 0.98f, hy + hr * 1.15f,
                    hx + hr * 0.30f, hy + hr * 1.82f,
                    hx - hr * 0.45f, hy + hr * 1.98f
                )
                quadraticTo(
                    hx - hr * 0.60f, hy + hr * 2.00f,
                    hx - hr * 0.48f, hy + hr * 1.75f
                )
                cubicTo(
                    hx - hr * 0.18f, hy + hr * 1.38f,
                    hx - hr * 0.12f, hy + hr * 1.05f,
                    hx - hr * 0.15f, hy + hr * 0.72f
                )
                lineTo(hx + hr * 0.25f, hy + hr * 0.10f)
                close()
            }
            drawPath(path = tailPath, color = tint)
        }
    }
}

// ====================== DEDICATED EQUALIZER SHEET ======================

@Composable
private fun EqualizerSheetContent(
    settings: UserSettings,
    palette: ExtractedPalette,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onClose: () -> Unit
) {
    val presets = listOf("Flat", "Bass Boost", "Vocal", "Acoustic", "Electronic", "Late Night", "Hi_Fi", "Rock", "Pop", "Jazz")
    val bandLabels = listOf("60Hz", "100Hz", "240Hz", "500Hz", "1kHz", "1.8kHz", "3.4kHz", "5.7kHz", "9kHz", "13kHz")
    val bands = settings.eqBands.let { list ->
        if (list.size >= 10) list else List(10) { i -> if (i < list.size) list[i] else 0 }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = palette.surfaceColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.surfaceColor,
                            palette.getDarkerPaletteColor(),
                            Color(0xFF0F1117)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Audio Equalizer",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "10-band parametric EQ (60Hz – 13kHz)",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.70f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PremiumCompactSwitch(
                            checked = settings.eqEnabled,
                            onCheckedChange = { en ->
                                onUpdateSettings { it.copy(eqEnabled = en) }
                            },
                            activeTrackColor = palette.primaryColor,
                            thumbColor = palette.accentColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Presets Pill Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        val active = settings.preset == preset
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (active) palette.accentColor else Color.White.copy(alpha = 0.12f)
                                )
                                .clickable {
                                    val presetBands = when (preset) {
                                        "Bass Boost" -> listOf(6, 5, 3, 1, 0, 0, 1, 2, 2, 1)
                                        "Vocal" -> listOf(-2, -1, 1, 3, 5, 4, 2, 1, 0, -1)
                                        "Acoustic" -> listOf(4, 3, 2, 0, 1, 2, 3, 4, 3, 2)
                                        "Electronic" -> listOf(5, 4, 3, 0, 1, 2, 3, 4, 5, 5)
                                        "Late Night" -> listOf(-3, -2, -1, 1, 2, 3, 2, 1, -1, -2)
                                        "Hi_Fi" -> listOf(4, 3, 1, -1, 0, 1, 2, 3, 4, 4)
                                        "Rock" -> listOf(5, 4, 2, -1, -1, 1, 3, 4, 5, 5)
                                        "Pop" -> listOf(2, 3, 4, 2, 0, 1, 3, 4, 3, 2)
                                        "Jazz" -> listOf(3, 2, 1, 2, -1, 1, 2, 3, 3, 2)
                                        else -> listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
                                    }
                                    onUpdateSettings {
                                        it.copy(preset = preset, eqBands = presetBands)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.Black else Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 10 Vertical EQ Band Sliders
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bandLabels.forEachIndexed { i, label ->
                            val gain = bands[i]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = if (gain > 0) "+$gain" else "$gain",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (settings.eqEnabled) palette.accentColor else Color.White.copy(alpha = 0.4f)
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                VerticalEqSlider(
                                    value = gain,
                                    onValueChange = { valDb ->
                                        onUpdateSettings { s ->
                                            val current = s.eqBands.toMutableList()
                                            while (current.size < 10) current.add(0)
                                            current[i] = valDb
                                            s.copy(eqBands = current, preset = "Custom")
                                        }
                                    },
                                    minVal = -12,
                                    maxVal = 12,
                                    enabled = settings.eqEnabled,
                                    accentColor = palette.accentColor
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = label,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.70f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Preamp & Enhancement Toggles
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Preamp Gain", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                text = "${if (settings.preampDb > 0) "+" else ""}${settings.preampDb} dB",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentColor
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        CapsuleSlider(
                            value = settings.preampDb.toFloat(),
                            onValueChange = { db -> onUpdateSettings { it.copy(preampDb = kotlin.math.round(db).toInt()) } },
                            valueRange = -6f..6f,
                            height = 8.dp,
                            accentColor = palette.accentColor,
                            label = "${if (settings.preampDb > 0) "+" else ""}${settings.preampDb} dB"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = palette.accentColor, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Dolby Atmos Spatial Audio", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Switch(
                                checked = settings.dolbyAtmosEnabled,
                                onCheckedChange = { en -> onUpdateSettings { it.copy(dolbyAtmosEnabled = en) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = palette.accentColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ====================== SPEED & PITCH SHEET ======================

@Composable
private fun SpeedPitchSheetContent(
    settings: UserSettings,
    palette: ExtractedPalette,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onClose: () -> Unit
) {
    val isModified = settings.speedRate != 1.0f || settings.pitchRatio != 1.0f || settings.pitchCorrection

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = palette.surfaceColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.surfaceColor,
                            palette.getDarkerPaletteColor(),
                            Color(0xFF0F1117)
                        )
                    )
                )
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Speed & Pitch Studio", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Tempo & pitch scaling engine", fontSize = 12.sp, color = Color.White.copy(alpha = 0.70f))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Quick Reset Toggle Button
                        Surface(
                            onClick = {
                                onUpdateSettings {
                                    it.copy(
                                        speedRate = 1.0f,
                                        pitchRatio = 1.0f,
                                        pitchCorrection = false
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isModified) palette.accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                if (isModified) palette.accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.15f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "Reset Defaults",
                                    tint = if (isModified) palette.lightAccent else Color.White.copy(alpha = 0.60f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Reset",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isModified) palette.lightAccent else Color.White.copy(alpha = 0.60f)
                                )
                            }
                        }

                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Speed Rate", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.2f", settings.speedRate)}x",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentColor
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CapsuleSlider(
                            value = settings.speedRate,
                            onValueChange = { speed -> onUpdateSettings { it.copy(speedRate = speed) } },
                            valueRange = 0.5f..2.0f,
                            accentColor = palette.accentColor,
                            label = "${String.format(java.util.Locale.US, "%.2f", settings.speedRate)}x"
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pitch Ratio", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.2f", settings.pitchRatio)}x",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentColor
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CapsuleSlider(
                            value = settings.pitchRatio,
                            onValueChange = { pitch -> onUpdateSettings { it.copy(pitchRatio = pitch) } },
                            valueRange = 0.5f..2.0f,
                            accentColor = palette.accentColor,
                            label = "${String.format(java.util.Locale.US, "%.2f", settings.pitchRatio)}x"
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pitch Correction (Time-Stretch)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            PremiumCompactSwitch(
                                checked = settings.pitchCorrection,
                                onCheckedChange = { corr -> onUpdateSettings { it.copy(pitchCorrection = corr) } },
                                activeTrackColor = palette.primaryColor,
                                thumbColor = palette.accentColor
                            )
                        }

                        if (isModified) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            speedRate = 1.0f,
                                            pitchRatio = 1.0f,
                                            pitchCorrection = false
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accentColor.copy(alpha = 0.22f)),
                                border = BorderStroke(1.dp, palette.accentColor.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = palette.lightAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Reset All to Default (1.00x)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.lightAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// QueueSheet extracted to QueueSheet.kt

// ====================== VERTICAL EQ SLIDER ======================

@Composable
fun VerticalEqSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    minVal: Int = -12,
    maxVal: Int = 12,
    enabled: Boolean = true,
    accentColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val totalRange = (maxVal - minVal).toFloat().coerceAtLeast(1f)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var lastSentVal by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (!isDragging) lastSentVal = value
    }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "eqThumbScale"
    )

    Box(
        modifier = modifier
            .width(34.dp)
            .height(118.dp)
            .pointerInput(enabled, minVal, maxVal) {
                if (!enabled) return@pointerInput
                var lastTapMs = 0L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val now = System.currentTimeMillis()
                    val isDoubleTap = (now - lastTapMs) < viewConfiguration.doubleTapTimeoutMillis
                    lastTapMs = if (isDoubleTap) 0L else now

                    val h = size.height.toFloat().coerceAtLeast(1f)
                    fun fractionFor(y: Float): Float {
                        val raw = (1f - (y / h)).coerceIn(0f, 1f)
                        val db = minVal + raw * totalRange
                        return if (abs(db) < 0.30f && minVal < 0 && maxVal > 0) {
                            (0f - minVal) / totalRange
                        } else raw
                    }

                    if (isDoubleTap) {
                        val zeroFrac = ((0f - minVal) / totalRange).coerceIn(0f, 1f)
                        dragFraction = zeroFrac
                        if (lastSentVal != 0) {
                            lastSentVal = 0
                            currentOnValueChange(0)
                        }
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.forEach { it.consume() }
                        } while (ev.changes.any { it.pressed })
                        dragFraction = null
                        return@awaitEachGesture
                    }

                    isDragging = true
                    val startFrac = fractionFor(down.position.y)
                    dragFraction = startFrac
                    val initVal = (minVal + startFrac * totalRange).roundToInt().coerceIn(minVal, maxVal)
                    if (initVal != lastSentVal) {
                        lastSentVal = initVal
                        currentOnValueChange(initVal)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val f = fractionFor(change.position.y)
                        dragFraction = f
                        val nextVal = (minVal + f * totalRange).roundToInt().coerceIn(minVal, maxVal)
                        if (nextVal != lastSentVal) {
                            lastSentVal = nextVal
                            currentOnValueChange(nextVal)
                        }
                    }
                    isDragging = false
                    dragFraction = null
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = drawContext.size.width / 2f
            val h = drawContext.size.height
            val trackW = 4.dp.toPx()
            val thumbRadius = 6.dp.toPx() * thumbScale

            // Background vertical track
            drawLine(
                color = Color.White.copy(alpha = 0.15f),
                start = Offset(cx, 0f),
                end = Offset(cx, h),
                strokeWidth = trackW,
                cap = StrokeCap.Round
            )

            // Center zero mark indicator line
            val zeroY = h * (maxVal.toFloat() / totalRange)
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(cx - 6.dp.toPx(), zeroY),
                end = Offset(cx + 6.dp.toPx(), zeroY),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            val fraction = dragFraction ?: ((value - minVal) / totalRange).coerceIn(0f, 1f)
            val thumbCenterY = h * (1f - fraction)

            // Active Track Segment from Center to Thumb
            drawLine(
                color = if (enabled) accentColor else Color.Gray,
                start = Offset(cx, zeroY),
                end = Offset(cx, thumbCenterY),
                strokeWidth = trackW,
                cap = StrokeCap.Round
            )

            if (isDragging && enabled) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.25f),
                    radius = thumbRadius * 1.75f,
                    center = Offset(cx, thumbCenterY)
                )
            }

            // Thumb
            drawCircle(
                color = if (enabled) accentColor else Color.Gray,
                radius = thumbRadius,
                center = Offset(cx, thumbCenterY)
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius * 0.42f,
                center = Offset(cx, thumbCenterY)
            )
        }
    }
}

// ====================== RETRO CASSETTE NOW PLAYING LAYOUT ======================

@Composable
fun RetroCassetteNowPlayingLayout(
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
    onOpenSpeedPitch: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var modeToastText by remember { mutableStateOf<String?>(null) }
    var showLyricsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(modeToastText) {
        if (modeToastText != null) {
            delay(1400)
            modeToastText = null
        }
    }

    val isNearWhiteOrBright = palette.isCloseToWhite || !palette.isDark || ColorUtils.calculateLuminance(palette.backgroundColor.toArgb()) > 0.45
    val cassetteControlsColor = if (isNearWhiteOrBright) palette.button else palette.lightAccent

    // Material You extracted dark background gradient
    val amberAccent = Color(0xFFE5A044)
    val deckButtonAmber = Color(0xFFE8912D)

    val animatedPrimary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "cassettePrimaryAnim"
    )
    val animatedBgColor by animateColorAsState(
        targetValue = palette.backgroundColor,
        animationSpec = tween(durationMillis = 650, easing = LinearOutSlowInEasing),
        label = "cassetteBgAnim"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.50f),
                        animatedBgColor.copy(alpha = 0.88f),
                        animatedBgColor
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Header Area (A • TDK-90 CHASSIS, Mini Art Thumbnail, Red Recording LED)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "A \u2022 TDK-90  CHASSIS",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = amberAccent,
                        letterSpacing = 1.5.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Mini Artwork Thumbnail
                    ArtworkImage(
                        artworkPath = track.artworkPath,
                        fallbackFilePath = track.filePath,
                        fallbackContentUri = track.contentUri,
                        size = 42.dp,
                        cornerRadius = 8.dp,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    )
                }

                // Top Right: Red Recording LED indicator
                val infinitePulse = rememberInfiniteTransition(label = "redLedPulse")
                val ledAlpha by infinitePulse.animateFloat(
                    initialValue = 0.82f,
                    targetValue = if (isPlaying) 1.0f else 0.82f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "ledAlpha"
                )

                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE53935).copy(alpha = ledAlpha))
                        .border(1.dp, Color(0xFFFF8A80).copy(alpha = 0.6f), CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Floating Cassette Tape Deck Card
            RetroCassetteTapeCard(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                onOpenArtist = onOpenArtist,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 3. Dynamic Segmented VU Level Meter
            RetroVuLevelMeter(
                isPlaying = isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 4. Seek Bar & Monospace Timestamps (Material You extracted color)
            RetroCassetteSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                accentColor = cassetteControlsColor,
                onSeek = onSeek,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 5. Vintage Hi-Fi Deck Playback Controls (Material You color & Aurum Glass style skip buttons)
            RetroDeckPlaybackControls(
                isPlaying = isPlaying,
                materialYouColor = cassetteControlsColor,
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = onSeek,
                onTogglePlayPause = onTogglePlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 6. Bottom Action Bar (Speed & Pitch, Star, Repeat/Shuffle, EQ, Menu)
            RetroBottomActionBar(
                track = track,
                settings = settings,
                palette = palette,
                onToggleFavorite = onToggleFavorite,
                onOpenLyrics = onOpenSpeedPitch,
                onOpenEqualizer = onOpenEqualizer,
                onOpenMenu = onOpenMenu,
                onUpdateSettings = onUpdateSettings,
                onShowToast = { modeToastText = it },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showLyricsDialog) {
            LyricsDialog(
                track = track,
                palette = palette,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                keepScreenOn = settings.keepScreenOnLyrics,
                onToggleKeepScreenOn = { en -> onUpdateSettings { it.copy(keepScreenOnLyrics = en) } },
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onDismiss = { showLyricsDialog = false }
            )
        }

        // Floating Mode Toast Overlay with pure white text and flying fade-out animation
        AnimatedVisibility(
            visible = modeToastText != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(240, easing = LinearOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(400, easing = FastOutLinearInEasing)) + slideOutVertically(tween(400, easing = FastOutSlowInEasing)) { -it },
            modifier = Modifier
                .padding(bottom = 76.dp)
                .align(Alignment.BottomCenter)
        ) {
            modeToastText?.let { title ->
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun RetroCassetteTapeCard(
    track: TrackEntity,
    isPlaying: Boolean,
    positionMs: Long,
    onOpenArtist: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "reelSpin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reelRotation"
    )

    // Dark slate chassis card with smooth shadow
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF2C353E),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        shadowElevation = 18.dp,
        tonalElevation = 4.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top White Label Strip with gold border
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFFFCFCF9))
                .border(1.5.dp, Color(0xFFD4A045), RoundedCornerShape(7.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                SinglePassMarqueeTitle(
                    text = track.title.uppercase(),
                    trackId = track.id,
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF111111),
                    isCentered = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "A: " + track.artist.ifBlank { "UNKNOWN ARTIST" }.uppercase(),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF2B2B2B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        val art = track.artist.trim()
                        val isUnknown = art.isBlank() || art.equals("<unknown>", ignoreCase = true) || art.equals("Unknown Artist", ignoreCase = true) || art.equals("Unknown", ignoreCase = true)
                        val target = if (isUnknown) "Unknown Artist" else art
                        onOpenArtist(target)
                    }
                )
            }

            Text(
                text = "NR [ON]",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF1A1A1A)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Center Recessed Tape Window
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF16191D))
                .border(1.2.dp, Color(0xFF0C0E10), RoundedCornerShape(10.dp))
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left 6-Spoke Spinning Reel Hub
            RetroCassetteReelHub(
                rotationAngle = if (isPlaying) rotation else 0f,
                modifier = Modifier.size(46.dp)
            )

            // Center Digital Tape Counter Box
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF080A0C))
                    .border(1.dp, Color(0xFF22262B), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatMsToTime(positionMs),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFFFB300),
                    letterSpacing = 1.sp
                )
            }

            // Right 6-Spoke Spinning Reel Hub
            RetroCassetteReelHub(
                rotationAngle = if (isPlaying) rotation else 0f,
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Chassis Markings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HIGH BIAS 120µs",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.38f),
                letterSpacing = 1.sp
            )

            Text(
                text = "JAPAN",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.38f),
                letterSpacing = 1.sp
            )
        }
    }
}
}

@Composable
private fun RetroCassetteReelHub(
    rotationAngle: Float,
    modifier: Modifier = Modifier.size(46.dp)
) {
    Canvas(modifier = modifier.rotate(rotationAngle)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerRadius = (w / 2f) - 1.5.dp.toPx()
        val hubRadius = outerRadius * 0.88f
        val innerHoleRadius = outerRadius * 0.32f

        // Outer dark rim
        drawCircle(
            color = Color(0xFF1E2328),
            radius = outerRadius,
            center = Offset(cx, cy)
        )

        // White perimeter ring
        drawCircle(
            color = Color.White,
            radius = hubRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )

        // 6 White Radial Spokes (teeth)
        for (i in 0 until 6) {
            val angleDeg = i * 60.0
            val rad = Math.toRadians(angleDeg)
            val cosVal = cos(rad).toFloat()
            val sinVal = kotlin.math.sin(rad).toFloat()

            drawLine(
                color = Color.White,
                start = Offset(cx + cosVal * innerHoleRadius, cy + sinVal * innerHoleRadius),
                end = Offset(cx + cosVal * hubRadius, cy + sinVal * hubRadius),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Center dark hole
        drawCircle(
            color = Color(0xFF14171A),
            radius = innerHoleRadius,
            center = Offset(cx, cy)
        )

        // Center white axis dot
        drawCircle(
            color = Color.White,
            radius = 2.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun RetroVuLevelMeter(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    // Dynamic animated peak bars
    val infiniteTransition = rememberInfiniteTransition(label = "vuMeter")
    val pulse1 by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vuPulse1"
    )
    val pulse2 by infiniteTransition.animateFloat(
        initialValue = 12f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(280, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vuPulse2"
    )

    val activeCount = if (isPlaying) ((pulse1 + pulse2) / 2f).toInt().coerceIn(4, 20) else 2

    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0F1316))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "L",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.90f)
        )

        Spacer(modifier = Modifier.width(10.dp))

        // 20 Segmented LED Bars
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val totalBars = 20
            for (i in 0 until totalBars) {
                val isActive = i < activeCount
                val segmentColor = when {
                    i < 12 -> Color(0xFF00E676) // Green
                    i < 16 -> Color(0xFFFF9100) // Orange
                    else -> Color(0xFFFF3D00)   // Red
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(
                            if (isActive) segmentColor else segmentColor.copy(alpha = 0.14f)
                        )
                )
            }
        }
    }
}

@Composable
private fun RetroCassetteSeekBar(
    positionMs: Long,
    durationMs: Long,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableLongStateOf(0L) }

    val currentDuration = durationMs.coerceAtLeast(1L)
    val latestDuration by rememberUpdatedState(currentDuration)
    val latestOnSeek by rememberUpdatedState(onSeek)

    val currentPos = if (isDragging) dragPos else positionMs
    val progress = if (durationMs > 0) (currentPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    // Stylized background container behind seek bar for Retro Cassette theme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x66141820),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val newProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            latestOnSeek((newProgress * latestDuration).toLong())
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val newProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragPos = (newProgress * latestDuration).toLong()
                            },
                            onDragEnd = {
                                isDragging = false
                                latestOnSeek(dragPos)
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val newProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragPos = (newProgress * latestDuration).toLong()
                            }
                        )
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                val totalWidthPx = constraints.maxWidth.toFloat()
                val thumbXPx = (totalWidthPx * progress).coerceIn(0f, totalWidthPx)

                // Background inactive line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4A5560).copy(alpha = 0.5f))
                )

                // Active progress line (Material You extracted color)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )

                // Circular thumb (Material You extracted color)
                Box(
                    modifier = Modifier
                        .offset(x = with(LocalDensity.current) { (thumbXPx - 7.dp.toPx()).coerceAtLeast(0f).toDp() })
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatMsToTime(currentPos),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = accentColor
                )

                Text(
                    text = formatMsToTime(durationMs),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun RetroDeckPlaybackControls(
    isPlaying: Boolean,
    materialYouColor: Color,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    onSeek: (Long) -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Previous: Single Arrowed, Big Size (matching Immersive Canvas style)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .size(62.dp)
                .bounceSeekHoldClick(
                    scaleDown = 0.84f,
                    isForward = false,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    onClick = onPrevious
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // Play / Pause: Squircle Shaped Background (matching Immersive Canvas style)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = materialYouColor,
            shadowElevation = 14.dp,
            modifier = Modifier
                .size(86.dp)
                .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
        ) {
            Box(contentAlignment = Alignment.Center) {
                MorphingPlayPauseIcon(
                    isPlaying = isPlaying,
                    tint = Color.Black,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // Next: Single Arrowed, Big Size (matching Immersive Canvas style)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .size(62.dp)
                .bounceSeekHoldClick(
                    scaleDown = 0.84f,
                    isForward = true,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    onClick = onNext
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
private fun RetroBottomActionBar(
    track: TrackEntity,
    settings: UserSettings,
    palette: ExtractedPalette,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenMenu: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFav = track.isFavorite

    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Speed & Pitch Gauge Button
        IconButton(
            onClick = onOpenLyrics,
            modifier = Modifier.size(44.dp)
        ) {
            SpeedometerGaugeIcon(
                tint = if (palette.isCloseToWhite) palette.button else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(25.dp)
            )
        }

        val saturatedHeartColor = remember(palette) {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(palette.primary.toArgb(), hsl)
            Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], (hsl[1] * 1.35f).coerceIn(0.85f, 1.0f), hsl[2].coerceIn(0.48f, 0.60f))))
        }

        // 2. Favorite Heart Button with Dynamic Saturated Fill Indicator, Glow & Orb container
        NowPlayingFavoriteHeartButton(
            isFavorite = isFav,
            onToggleFavorite = onToggleFavorite,
            size = 44.dp,
            iconSize = 24.dp,
            activeColor = if (palette.isCloseToWhite) palette.button else saturatedHeartColor
        )

        // 3. Repeat / Mode Toggle Button with bounce feedback (Material You extracted dynamic color)
        Box(
            modifier = Modifier
                .playbackModePopElastic(settings.playbackMode)
                .size(44.dp)
                .clip(CircleShape)
                .bounceClick(scaleDown = 0.80f, onClick = {
                    val nextMode = when (settings.playbackMode.trim()) {
                        "Repeat All" -> "Repeat One"
                        "Repeat One" -> "Shuffle"
                        "Shuffle" -> "Shuffle & Repeat"
                        "Shuffle & Repeat" -> "Off"
                        else -> "Repeat All"
                    }
                    onUpdateSettings { it.copy(playbackMode = nextMode) }
                    onShowToast(
                        when (nextMode) {
                            "Repeat All" -> "Repeat All"
                            "Repeat One" -> "Repeat One"
                            "Shuffle" -> "Shuffle Mode"
                            "Shuffle & Repeat" -> "Shuffle & Repeat"
                            else -> "Playback Normal"
                        }
                    )
                }),
            contentAlignment = Alignment.Center
        ) {
            val isModeActive = settings.playbackMode != "Normal" && settings.playbackMode != "Off"
            val modeTint = if (isModeActive) (if (palette.isCloseToWhite) palette.button else palette.lightAccent) else (if (palette.isCloseToWhite) palette.button.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.75f))
            AdaptiveRoundedPlaybackModeIcon(
                mode = settings.playbackMode,
                tint = modeTint,
                modifier = Modifier.size(23.dp)
            )
        }

        // 4. Equalizer 3-Capsule Button (Material You dynamic color when active)
        IconButton(
            onClick = onOpenEqualizer,
            modifier = Modifier.size(44.dp)
        ) {
            EqualizerThreeCapsulesIcon(
                tint = if (settings.eqEnabled) (if (palette.isCloseToWhite) palette.button else palette.lightAccent) else (if (palette.isCloseToWhite) palette.button.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.75f)),
                modifier = Modifier.size(22.dp)
            )
        }

        // 5. Options Menu Button with circular orb container
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (palette.isCloseToWhite) palette.button.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.08f))
                .border(BorderStroke(0.8.dp, if (palette.isCloseToWhite) palette.button.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f)), CircleShape)
                .bounceClick(scaleDown = 0.85f, onClick = onOpenMenu),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Options Menu",
                tint = if (palette.isCloseToWhite) palette.button else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

