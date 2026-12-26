package com.example.ui.components

import android.content.Context
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.TrackEntity
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedPalette
import com.example.util.Id3LyricsHelper
import com.example.util.LrcParser
import com.example.util.LyricLine
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val LYRICS_OFFSET_PREFS = "parky_lyrics_offsets"
private const val LYRICS_OFFSET_STEP_MS = 250L

@Immutable
data class SyncedLyricsState(
    val lines: List<LyricLine> = emptyList(),
    val isSynced: Boolean = false,
    val isLoading: Boolean = false,
    val offsetMs: Long = 0L,
    val source: String = "Local"
) {
    val hasRenderableLyrics: Boolean get() = lines.isNotEmpty()
}

/**
 * Loads embedded/sidecar/cached lyrics for [track] using the existing [Id3LyricsHelper]
 * and [LrcParser], along with the persisted per-track timing offset nudge.
 */
@Composable
fun rememberTrackSyncedLyrics(
    track: TrackEntity,
    reloadKey: Any? = Unit
): SyncedLyricsState {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(LYRICS_OFFSET_PREFS, Context.MODE_PRIVATE)
    }

    var state by remember(track.id) {
        mutableStateOf(
            SyncedLyricsState(
                isLoading = true,
                offsetMs = prefs.getLong("offset_${track.id}", 0L)
            )
        )
    }

    LaunchedEffect(track.id, reloadKey) {
        val offset = prefs.getLong("offset_${track.id}", 0L)
        val loaded = Id3LyricsHelper.loadLyrics(context, track)
        val rawSynced = loaded.syncedLyrics
        val rawPlain = loaded.plainLyrics

        val parsedLines: List<LyricLine>
        val synced: Boolean
        when {
            !rawSynced.isNullOrBlank() -> {
                val parsed = LrcParser.parse(rawSynced).filter { it.text.isNotBlank() }
                parsedLines = parsed
                synced = parsed.isNotEmpty()
            }
            !rawPlain.isNullOrBlank() && LrcParser.isLrcFormat(rawPlain) -> {
                val parsed = LrcParser.parse(rawPlain).filter { it.text.isNotBlank() }
                parsedLines = parsed
                synced = parsed.isNotEmpty()
            }
            !rawPlain.isNullOrBlank() -> {
                parsedLines = rawPlain.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { LyricLine(timeMs = 0L, text = it) }
                synced = false
            }
            else -> {
                parsedLines = emptyList()
                synced = false
            }
        }

        state = SyncedLyricsState(
            lines = parsedLines,
            isSynced = synced,
            isLoading = false,
            offsetMs = offset,
            source = loaded.source
        )
    }

    return state
}

/**
 * O(log n) binary search locating the currently active lyric line index for [positionMs].
 */
fun findActiveLyricIndex(lines: List<LyricLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    var low = 0
    var high = lines.lastIndex
    var result = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (lines[mid].timeMs <= positionMs) {
            result = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return result
}

/**
 * Computes normalized 0f..1f karaoke sweep fill progress within the active lyric line.
 */
fun computeKaraokeLineProgress(
    lines: List<LyricLine>,
    activeIndex: Int,
    adjustedPositionMs: Long,
    durationMs: Long
): Float {
    if (activeIndex !in lines.indices) return 0f
    val startMs = lines[activeIndex].timeMs
    val endMs = if (activeIndex < lines.lastIndex) {
        lines[activeIndex + 1].timeMs.coerceAtLeast(startMs + 600L)
    } else {
        durationMs.coerceAtLeast(startMs + 3500L)
    }
    val span = (endMs - startMs).coerceAtLeast(400L).toFloat()
    return ((adjustedPositionMs - startMs) / span).coerceIn(0f, 1f)
}

/**
 * Smoothly interpolates playback position at display frame rate between periodic
 * MediaPlayer position ticks (~300ms) while playing, snapping immediately on pause,
 * seek, or track change. Keeps karaoke sweeping fluid without jitter.
 */
@Composable
fun rememberSmoothPlaybackPositionMs(
    positionMs: Long,
    isPlaying: Boolean,
    trackKey: Any?
): Long {
    var smoothPosMs by remember(trackKey) { mutableLongStateOf(positionMs) }

    LaunchedEffect(trackKey, positionMs, isPlaying) {
        val anchorElapsed = SystemClock.elapsedRealtime()
        smoothPosMs = positionMs
        if (!isPlaying) return@LaunchedEffect

        while (isActive) {
            withFrameMillis {
                val delta = (SystemClock.elapsedRealtime() - anchorElapsed).coerceIn(0L, 1200L)
                smoothPosMs = positionMs + delta
            }
        }
    }

    return smoothPosMs
}

/**
 * Compact floating karaoke ticker pill shown discreetly inside Now Playing when
 * time-synced LRC lyrics exist for the active track. Tap to expand the full karaoke stage.
 */
@Composable
fun KaraokeInlineTickerPill(
    lyricsState: SyncedLyricsState,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    accentColor: Color,
    isLightBackdrop: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    trackKey: Any? = Unit
) {
    if (!lyricsState.isSynced || lyricsState.lines.isEmpty()) return

    val livePosMs = rememberSmoothPlaybackPositionMs(
        positionMs = positionMs,
        isPlaying = isPlaying,
        trackKey = trackKey
    )
    val adjustedPos = (livePosMs + lyricsState.offsetMs).coerceAtLeast(0L)
    val activeIndex = findActiveLyricIndex(lyricsState.lines, adjustedPos).coerceAtLeast(0)
    val activeLine = lyricsState.lines[activeIndex]
    val progress = computeKaraokeLineProgress(lyricsState.lines, activeIndex, adjustedPos, durationMs)

    val pulseTransition = rememberInfiniteTransition(label = "karaokeDotPulse")
    val dotScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "karaokeDotScale"
    )

    val containerBg = if (isLightBackdrop) {
        Color(0xFF0E131D).copy(alpha = 0.72f)
    } else {
        Color.Black.copy(alpha = 0.36f)
    }

    val karaokeBrush = remember(progress, accentColor) {
        val lit = (progress + 0.02f).coerceIn(0.02f, 0.99f)
        val fadeEnd = (lit + 0.09f).coerceAtMost(1f)
        Brush.horizontalGradient(
            0f to Color.White,
            lit to Color.White,
            fadeEnd to Color.White.copy(alpha = 0.42f),
            1f to Color.White.copy(alpha = 0.36f)
        )
    }

    Row(
        modifier = modifier
            .widthIn(max = 360.dp)
            .clip(CircleShape)
            .background(containerBg)
            .border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .clickable(onClick = onExpand)
            .padding(horizontal = 13.dp, vertical = 7.dp)
            .testTag("now_playing_karaoke_ticker"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .graphicsLayer {
                    val s = if (isPlaying) dotScale else 1f
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(accentColor)
        )

        AnimatedContent(
            targetState = activeIndex to activeLine.text,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                    (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 3 })
            },
            label = "karaokeTickerLine",
            modifier = Modifier.weight(1f, fill = false)
        ) { (_, text) ->
            Text(
                text = text,
                style = TextStyle(
                    brush = karaokeBrush,
                    fontFamily = AppFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.Lyrics,
            contentDescription = "Open synced karaoke lyrics",
            tint = Color.White.copy(alpha = 0.68f),
            modifier = Modifier.size(14.dp)
        )
    }
}

/**
 * Full-bleed interactive karaoke stage overlay rendered inside Now Playing across every
 * player theme. Supports progressive left-to-right karaoke fill, auto-scrolling centered
 * lines, tap-any-line to seek, persisted ±0.25s offset tuning, and mini playback controls.
 */
@Composable
fun KaraokeStageOverlay(
    visible: Boolean,
    track: TrackEntity,
    lyricsState: SyncedLyricsState,
    palette: ExtractedPalette,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOffsetChanged: (Long) -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpenFullEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(LYRICS_OFFSET_PREFS, Context.MODE_PRIVATE)
    }
    var localOffsetMs by remember(track.id, lyricsState.offsetMs) {
        mutableLongStateOf(lyricsState.offsetMs)
    }

    val livePosMs = rememberSmoothPlaybackPositionMs(
        positionMs = positionMs,
        isPlaying = isPlaying,
        trackKey = track.id
    )

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    var userScrolledRecently by remember(track.id) { mutableStateOf(false) }
    var viewportHeightPx by remember { mutableLongStateOf(0L) }
    var lastScrolledTrackId by remember { mutableStateOf<String?>(null) }

    val adjustedPos = (livePosMs + localOffsetMs).coerceAtLeast(0L)
    val activeIndex = if (lyricsState.isSynced) {
        findActiveLyricIndex(lyricsState.lines, adjustedPos)
    } else {
        -1
    }

    // Pause auto-scroll ONLY on actual user drag gestures (never on programmatic animateScrollToItem)
    LaunchedEffect(isUserDragging, visible) {
        if (!visible) {
            userScrolledRecently = false
            return@LaunchedEffect
        }
        if (isUserDragging) {
            userScrolledRecently = true
        } else if (userScrolledRecently) {
            delay(3200)
            userScrolledRecently = false
        }
    }

    // When opening the stage or switching tracks, immediately jump cleanly to the active line
    LaunchedEffect(visible, track.id, lyricsState.lines.size, viewportHeightPx) {
        if (visible && lyricsState.isSynced && lyricsState.lines.isNotEmpty() && viewportHeightPx > 0L) {
            val targetIdx = activeIndex.coerceAtLeast(0)
            val centerOffset = -(viewportHeightPx * 0.30f).toInt()
            if (lastScrolledTrackId != track.id) {
                lastScrolledTrackId = track.id
                listState.scrollToItem(index = targetIdx, scrollOffset = centerOffset)
            } else {
                listState.animateScrollToItem(index = targetIdx, scrollOffset = centerOffset)
            }
        } else if (!visible) {
            lastScrolledTrackId = null
        }
    }

    // Continuously follow active line as the song plays
    LaunchedEffect(visible, activeIndex, userScrolledRecently, viewportHeightPx) {
        if (visible && lyricsState.isSynced && activeIndex >= 0 && !userScrolledRecently && viewportHeightPx > 0L) {
            val centerOffset = -(viewportHeightPx * 0.30f).toInt()
            listState.animateScrollToItem(index = activeIndex, scrollOffset = centerOffset)
        }
    }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + scaleIn(
            initialScale = 0.94f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f)
        ),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f, animationSpec = tween(180)),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(90f)
    ) {
        val bgBrush = remember(palette.backgroundColor, palette.primary) {
            Brush.verticalGradient(
                0f to palette.primary.copy(alpha = 0.34f),
                0.35f to palette.backgroundColor.copy(alpha = 0.95f),
                1f to Color(0xFF0A0A0E).copy(alpha = 0.98f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0B10))
                .background(bgBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    detectTapGestures { }
                }
                .testTag("karaoke_stage_overlay")
        ) {
            // Top bar: Track identity + Sync badge + Edit + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkImage(
                    artworkPath = track.artworkPath,
                    fallbackFilePath = track.filePath,
                    fallbackContentUri = track.contentUri,
                    size = 44.dp,
                    cornerRadius = 11.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = track.title,
                            fontFamily = AppFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (lyricsState.isSynced) {
                            Text(
                                text = "SYNCED",
                                fontFamily = AppFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = Color.White,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.primary.copy(alpha = 0.42f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = track.artist,
                        fontFamily = AppFontFamily,
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenFullEditor,
                    modifier = Modifier.testTag("karaoke_open_editor_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = "Edit or search lyrics",
                        tint = Color.White.copy(alpha = 0.86f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("karaoke_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close karaoke lyrics",
                        tint = Color.White
                    )
                }
            }

            // Timing nudge bar for synced LRC lyrics
            if (lyricsState.isSynced) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tap any line to jump",
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.50f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable {
                                    val updated = (localOffsetMs - LYRICS_OFFSET_STEP_MS).coerceIn(-10_000L, 10_000L)
                                    localOffsetMs = updated
                                    prefs.edit().putLong("offset_${track.id}", updated).apply()
                                    onOffsetChanged(updated)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("karaoke_offset_minus"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Delay lyrics by 0.25s",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (localOffsetMs == 0L) "0.0s" else String.format("%+.2fs", localOffsetMs / 1000f),
                            fontFamily = AppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (localOffsetMs == 0L) Color.White.copy(alpha = 0.72f) else palette.lightAccent
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable {
                                    val updated = (localOffsetMs + LYRICS_OFFSET_STEP_MS).coerceIn(-10_000L, 10_000L)
                                    localOffsetMs = updated
                                    prefs.edit().putLong("offset_${track.id}", updated).apply()
                                    onOffsetChanged(updated)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("karaoke_offset_plus"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Advance lyrics by 0.25s",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Scrolling Karaoke Lyrics Body
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val measuredHeightPx = constraints.maxHeight.toLong()
                LaunchedEffect(measuredHeightPx) {
                    if (measuredHeightPx > 0L) viewportHeightPx = measuredHeightPx
                }
                val topPad = (maxHeight * 0.22f).coerceAtLeast(32.dp)
                val bottomPad = (maxHeight * 0.42f).coerceAtLeast(64.dp)

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 24.dp,
                        end = 24.dp,
                        top = topPad,
                        bottom = bottomPad
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = lyricsState.lines,
                        key = { idx, line -> "${idx}_${line.timeMs}" }
                    ) { index, line ->
                        val isActive = lyricsState.isSynced && index == activeIndex
                        val isPast = lyricsState.isSynced && index < activeIndex
                        val scale by animateFloatAsState(
                            targetValue = if (isActive) 1.035f else 0.96f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
                            label = "karaokeScale"
                        )
                        val lineAlpha by animateFloatAsState(
                            targetValue = when {
                                !lyricsState.isSynced -> 0.88f
                                isActive -> 1f
                                isPast -> 0.44f
                                else -> 0.34f
                            },
                            animationSpec = tween(durationMillis = 220),
                            label = "karaokeAlpha"
                        )

                        val progress = if (isActive) {
                            computeKaraokeLineProgress(lyricsState.lines, index, adjustedPos, durationMs)
                        } else {
                            if (isPast) 1f else 0f
                        }

                        val lineStyle = if (isActive) {
                            val lit = (progress + 0.02f).coerceIn(0.02f, 0.99f)
                            val feather = (lit + 0.11f).coerceAtMost(1f)
                            TextStyle(
                                brush = Brush.horizontalGradient(
                                    0f to Color.White,
                                    lit to palette.lightAccent.copy(alpha = 0.98f),
                                    feather to Color.White.copy(alpha = 0.42f),
                                    1f to Color.White.copy(alpha = 0.34f)
                                ),
                                fontFamily = AppFontFamily,
                                fontSize = 27.sp,
                                lineHeight = 35.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                textAlign = TextAlign.Start
                            )
                        } else {
                            TextStyle(
                                color = Color.White,
                                fontFamily = AppFontFamily,
                                fontSize = if (lyricsState.isSynced) 22.sp else 19.sp,
                                lineHeight = if (lyricsState.isSynced) 29.sp else 27.sp,
                                fontWeight = if (isPast) FontWeight.SemiBold else FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                                textAlign = TextAlign.Start
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    enabled = lyricsState.isSynced,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    val seekTarget = (line.timeMs - localOffsetMs).coerceAtLeast(0L)
                                    onSeek(seekTarget)
                                    userScrolledRecently = false
                                    coroutineScope.launch {
                                        val centerOffset = -(viewportHeightPx * 0.30f).toInt()
                                        listState.animateScrollToItem(index, centerOffset)
                                    }
                                }
                                .padding(vertical = 4.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = lineAlpha
                                }
                        ) {
                            Text(
                                text = line.text,
                                style = lineStyle
                            )
                        }
                    }
                }
            }

            // Compact bottom transport bar with progress hairline
            val fraction = if (durationMs > 0L) (livePosMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = LrcParser.formatTime(livePosMs),
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.58f)
                    )
                    Text(
                        text = LrcParser.formatTime(durationMs),
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.58f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp)
                ) {
                    IconButton(onClick = onPrevious) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("karaoke_play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}
