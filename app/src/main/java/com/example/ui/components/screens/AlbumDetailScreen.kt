package com.example.ui.components.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.TrackEntity
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CurvedShuffleIcon
import com.example.ui.components.FastVerticalScrollBar
import com.example.ui.components.MiniWaveformVisualizer
import com.example.ui.glass.LiquidGlassBackdropSource
import com.example.ui.glass.LiquidGlassDefaults
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.glass.LocalLiquidGlassBackdrop
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.materialYouDarkAccentSurface
import com.example.ui.glass.rememberLiquidGlassBackdropState
import com.liquidglass.LocalLiquidGlassScene
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedColors
import com.example.ui.theme.MaterialYouColorExtractor
import com.example.ui.theme.rememberMaterialYouArtworkColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class AlbumSortMode(val label: String) {
    TITLE("Title"),
    DURATION("Duration"),
    RECENT("Added");

    fun next(): AlbumSortMode = when (this) {
        TITLE -> DURATION
        DURATION -> RECENT
        RECENT -> TITLE
    }
}

internal fun filterAlbumTracks(albumName: String, tracks: List<TrackEntity>): List<TrackEntity> {
    val albTarget = albumName.trim()
    val isUnknown = albTarget.isBlank() ||
        albTarget.equals("Unknown Album", ignoreCase = true) ||
        albTarget.equals("<unknown>", ignoreCase = true) ||
        albTarget.equals("Unknown", ignoreCase = true)
    return if (isUnknown) {
        tracks.filter {
            val alb = it.album.trim()
            alb.isBlank() ||
                alb.equals("Unknown Album", ignoreCase = true) ||
                alb.equals("<unknown>", ignoreCase = true) ||
                alb.equals("Unknown", ignoreCase = true)
        }
    } else {
        tracks.filter { it.album.trim().equals(albTarget, ignoreCase = true) }
    }
}

internal fun sortAlbumTracks(tracks: List<TrackEntity>, mode: AlbumSortMode): List<TrackEntity> =
    when (mode) {
        AlbumSortMode.TITLE -> com.example.util.TrackSorter.sortTracks(tracks, sortKey = "name", sortAsc = true)
        AlbumSortMode.DURATION -> com.example.util.TrackSorter.sortTracks(tracks, sortKey = "duration", sortAsc = false)
        AlbumSortMode.RECENT -> com.example.util.TrackSorter.sortTracks(tracks, sortKey = "added", sortAsc = false)
    }

private fun formatAlbumTrackDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}

private fun formatAlbumTotalDuration(totalMs: Long): String {
    val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0L)
    return if (totalMinutes >= 60L) {
        val hours = totalMinutes / 60L
        val remMin = totalMinutes % 60L
        "${hours}h ${remMin}m"
    } else {
        "${totalMinutes.coerceAtLeast(1L)} min"
    }
}

@Composable
fun AlbumDetailScreen(
    albumName: String,
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current

    val albumTracks = remember(albumName, tracks) {
        filterAlbumTracks(albumName, tracks)
    }

    var sortMode by remember(albumName) { mutableStateOf(AlbumSortMode.TITLE) }
    val sortedTracks = remember(albumTracks, sortMode) {
        sortAlbumTracks(albumTracks, sortMode)
    }

    val distinctArtists = remember(albumTracks) {
        albumTracks.map { it.artist.trim() }
            .filter {
                it.isNotBlank() &&
                    !it.equals("<unknown>", ignoreCase = true) &&
                    !it.equals("Unknown Artist", ignoreCase = true)
            }
            .distinctBy { it.lowercase() }
    }
    val primaryArtistForLink = remember(distinctArtists, albumTracks) {
        when {
            distinctArtists.size == 1 -> distinctArtists.first()
            distinctArtists.isNotEmpty() -> distinctArtists.first()
            else -> albumTracks.firstOrNull()?.artist?.trim()?.ifBlank { "Unknown Artist" } ?: "Unknown Artist"
        }
    }
    val artistDisplayLabel = remember(distinctArtists, albumTracks) {
        when {
            distinctArtists.size > 1 -> "${distinctArtists.first()} & ${distinctArtists.size - 1} more"
            distinctArtists.size == 1 -> distinctArtists.first()
            else -> albumTracks.firstOrNull()?.artist?.trim()?.ifBlank { "Unknown Artist" } ?: "Unknown Artist"
        }
    }
    val isArtistTappable = remember(distinctArtists) { distinctArtists.isNotEmpty() }

    val heroTrack = remember(albumTracks) {
        albumTracks.firstOrNull { !it.artworkPath.isNullOrBlank() } ?: albumTracks.firstOrNull()
    }
    val reactiveAlbumPalette = rememberMaterialYouArtworkColors(track = heroTrack)
    val palette: ExtractedColors = remember(heroTrack?.id, reactiveAlbumPalette, albumName) {
        if (heroTrack != null) {
            reactiveAlbumPalette
        } else {
            MaterialYouColorExtractor.getProceduralColors(albumName, null)
        }
    }

    val isAlbumPlayingNow = remember(currentTrack?.id, isPlaying, albumTracks) {
        currentTrack != null && isPlaying && albumTracks.any { it.id == currentTrack.id }
    }
    val isAlbumActiveInQueue = remember(currentTrack?.id, albumTracks) {
        currentTrack != null && albumTracks.any { it.id == currentTrack.id }
    }

    val totalDurationMs = remember(albumTracks) {
        albumTracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    }
    val releaseYear = remember(albumTracks) {
        albumTracks.firstNotNullOfOrNull { it.year?.trim()?.takeIf { y -> y.length >= 4 } }
    }

    val heroReveal = remember(albumName) { Animatable(0f) }
    LaunchedEffect(albumName) {
        heroReveal.snapTo(0f)
        heroReveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = 340f
            )
        )
    }

    val ambientTransition = rememberInfiniteTransition(label = "albumAmbientDrift")
    val driftPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "albumDriftPhase"
    )
    val playingHaloPulse by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "albumPlayingHalo"
    )

    val listState = rememberLazyListState()
    val momentumFling = rememberMomentumFlingBehavior()
    val backdropState = rememberLiquidGlassBackdropState()

    val collapseRangePx = with(density) { 215.dp.toPx() }
    val scrollOffsetPx by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                collapseRangePx
            } else {
                listState.firstVisibleItemScrollOffset.toFloat().coerceAtLeast(0f)
            }
        }
    }
    val heroCollapseFraction by remember(collapseRangePx) {
        derivedStateOf { (scrollOffsetPx / collapseRangePx).coerceIn(0f, 1f) }
    }
    val showStickyHeader by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || heroCollapseFraction > 0.68f }
    }

    val stickyPillScale by animateFloatAsState(
        targetValue = if (showStickyHeader) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "albumStickyScale"
    )

    val glassTint = remember(palette) { palette.navigationBar.copy(alpha = 0.42f) }
    val fallbackSurface = remember(palette) {
        materialYouDarkAccentSurface(
            accentColor = palette.primary,
            baseSurfaceColor = palette.navigationBar
        )
    }
    val accentContentColor = remember(palette) {
        if (ColorUtils.calculateLuminance(palette.primary.toArgb()) > 0.48) Color.Black else Color.White
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090A0F))
            .testTag("album_detail_screen")
    ) {
        LiquidGlassBackdropSource(
            state = backdropState,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(Color(0xFF090A0F))

                        val auraAlphaScale = (1f - heroCollapseFraction * 0.74f).coerceIn(0.18f, 1f)
                        val orb1 = Offset(
                            x = size.width * (0.48f + 0.07f * cos(driftPhase)),
                            y = size.height * (0.15f + 0.03f * sin(driftPhase))
                        )
                        val orb2 = Offset(
                            x = size.width * (0.56f - 0.08f * cos(driftPhase * 0.85f)),
                            y = size.height * (0.25f + 0.04f * sin(driftPhase * 1.15f))
                        )

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.primary.copy(alpha = 0.36f * auraAlphaScale),
                                    palette.primary.copy(alpha = 0.12f * auraAlphaScale),
                                    Color.Transparent
                                ),
                                center = orb1,
                                radius = size.width * 0.88f
                            ),
                            center = orb1,
                            radius = size.width * 0.88f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.accent.copy(alpha = 0.22f * auraAlphaScale),
                                    Color.Transparent
                                ),
                                center = orb2,
                                radius = size.width * 0.65f
                            ),
                            center = orb2,
                            radius = size.width * 0.65f
                        )
                    }
            ) {
                LazyColumn(
                    state = listState,
                    flingBehavior = momentumFling,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 148.dp)
                ) {
                    // 1. Minimal Editorial Album Artwork Parallax Hero
                    item(key = "album_hero") {
                        val heroFade = (1f - heroCollapseFraction * 0.85f).coerceIn(0f, 1f)
                        val heroScale = 1f - heroCollapseFraction * 0.10f
                        val heroParallaxY = -scrollOffsetPx * 0.22f

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(top = 52.dp, start = 20.dp, end = 20.dp)
                                .graphicsLayer {
                                    val reveal = heroReveal.value.coerceIn(0f, 1.08f)
                                    alpha = (reveal.coerceIn(0f, 1f)) * heroFade
                                    translationY = ((1f - reveal) * 24.dp.toPx()) + heroParallaxY
                                    val s = (0.92f + 0.08f * reveal) * heroScale
                                    scaleX = s
                                    scaleY = s
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Centered Square-Squircle Album Sleeve Stage with ambient glow
                            Box(
                                modifier = Modifier.size(168.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(168.dp)
                                        .graphicsLayer {
                                            val pulse = if (isAlbumPlayingNow) {
                                                1.0f + 0.055f * playingHaloPulse
                                            } else {
                                                1.0f
                                            }
                                            scaleX = pulse
                                            scaleY = pulse
                                        }
                                        .background(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    palette.primary.copy(alpha = if (isAlbumPlayingNow) 0.44f else 0.26f),
                                                    palette.accent.copy(alpha = 0.12f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = RoundedCornerShape(36.dp)
                                        )
                                )

                                Box(
                                    modifier = Modifier
                                        .size(146.dp)
                                        .shadow(
                                            elevation = 20.dp,
                                            shape = RoundedCornerShape(24.dp),
                                            ambientColor = palette.primary,
                                            spotColor = palette.primary
                                        )
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Color(0xFF141720))
                                        .border(
                                            width = if (isAlbumPlayingNow) 1.5.dp else 1.dp,
                                            brush = Brush.sweepGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.72f),
                                                    palette.lightAccent.copy(alpha = if (isAlbumPlayingNow) 0.90f else 0.45f),
                                                    Color.White.copy(alpha = 0.16f),
                                                    palette.primary.copy(alpha = 0.55f),
                                                    Color.White.copy(alpha = 0.72f)
                                                )
                                            ),
                                            shape = RoundedCornerShape(24.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ArtworkImage(
                                        artworkPath = heroTrack?.artworkPath,
                                        fallbackFilePath = heroTrack?.filePath,
                                        fallbackContentUri = heroTrack?.contentUri,
                                        size = 146.dp,
                                        cornerRadius = 24.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Tracked micro-eyebrow
                            Text(
                                text = "ALBUM",
                                fontFamily = AppFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.6.sp,
                                color = palette.lightAccent.copy(alpha = 0.86f)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Display Album Title
                            Text(
                                text = albumName,
                                fontFamily = AppFontFamily,
                                fontSize = 27.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .widthIn(max = 520.dp)
                                    .testTag("album_detail_title")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Tappable Artist Pill attribution
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, palette.lightAccent.copy(alpha = 0.24f), CircleShape)
                                    .then(
                                        if (isArtistTappable) {
                                            Modifier.clickable(role = Role.Button) {
                                                onOpenArtist(primaryArtistForLink)
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(
                                        start = 10.dp,
                                        end = if (isArtistTappable) 8.dp else 12.dp,
                                        top = 5.dp,
                                        bottom = 5.dp
                                    )
                                    .testTag("album_detail_artist_chip")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = palette.lightAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = artistDisplayLabel,
                                    fontFamily = AppFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isArtistTappable) {
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open artist",
                                        tint = Color.White.copy(alpha = 0.55f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Tabular stats line
                            val songWord = if (albumTracks.size == 1) "song" else "songs"
                            val statsText = buildString {
                                if (releaseYear != null) {
                                    append("$releaseYear  \u2022  ")
                                }
                                append("${albumTracks.size} $songWord")
                                if (totalDurationMs > 0L) {
                                    append("  \u2022  ${formatAlbumTotalDuration(totalDurationMs)}")
                                }
                            }
                            Text(
                                text = statsText,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.62f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("album_detail_stats")
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Primary Play/Pause & Liquid Glass Shuffle Action Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 460.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AlbumPrimaryActionPill(
                                    isPlayingAlbum = isAlbumPlayingNow,
                                    isActiveAlbum = isAlbumActiveInQueue,
                                    enabled = sortedTracks.isNotEmpty(),
                                    accentColor = palette.primary,
                                    contentColor = accentContentColor,
                                    onClick = {
                                        if (isAlbumActiveInQueue) {
                                            onTogglePlayPause()
                                        } else if (sortedTracks.isNotEmpty()) {
                                            onPlayTracks(sortedTracks, 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("album_detail_play_button")
                                )

                                AlbumSecondaryShufflePill(
                                    enabled = albumTracks.isNotEmpty(),
                                    isLiquidGlassEnabled = isLiquidGlassEnabled,
                                    accentTint = palette.lightAccent,
                                    glassTint = glassTint,
                                    fallbackColor = fallbackSurface,
                                    onClick = {
                                        if (albumTracks.isNotEmpty()) {
                                            onPlayTracks(albumTracks.shuffled(), 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("album_detail_shuffle_button")
                                )
                            }
                        }
                    }

                    // 2. Tracklist Header + Sort Pill
                    item(key = "album_tracks_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Tracklist",
                                    fontFamily = AppFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${sortedTracks.size}",
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        fontFamily = AppFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.lightAccent
                                    )
                                }
                            }

                            if (sortedTracks.size > 1) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.07f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                        .clickable(role = Role.Button) {
                                            sortMode = sortMode.next()
                                        }
                                        .padding(horizontal = 12.dp)
                                        .testTag("album_detail_sort_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = "Sort tracks",
                                        tint = palette.lightAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AnimatedContent(
                                        targetState = sortMode.label,
                                        transitionSpec = {
                                            (fadeIn(tween(180)) + slideInVertically { it / 2 })
                                                .togetherWith(fadeOut(tween(130)) + slideOutVertically { -it / 2 })
                                        },
                                        label = "albumSortLabelAnim"
                                    ) { label ->
                                        Text(
                                            text = label,
                                            fontFamily = AppFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Empty State or Editorial Album Track Rows
                    if (sortedTracks.isEmpty()) {
                        item(key = "album_empty_state") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 32.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Album,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No songs found in this album",
                                    fontFamily = AppFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.60f)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(sortedTracks, key = { _, track -> track.id }) { index, track ->
                            AlbumTrackEntrance(index = index, triggerKey = "${albumName}_$sortMode") {
                                AlbumEditorialTrackRow(
                                    index = index,
                                    track = track,
                                    isActive = currentTrack?.id == track.id,
                                    isPlaying = isPlaying,
                                    accentColor = palette.primary,
                                    lightAccent = palette.lightAccent,
                                    onClick = { onPlayTracks(sortedTracks, index) },
                                    onLongClick = { onOpenTrackMenu(track) },
                                    onMenuClick = { onOpenTrackMenu(track) },
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 3.dp)
                                        .testTag("album_detail_track_${track.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        FastVerticalScrollBar(
            listState = listState,
            totalItemCount = sortedTracks.size,
            modifier = Modifier.align(Alignment.CenterEnd)
        )

        // 4. Floating Liquid Glass Sticky Top Navigation Bar
        androidx.compose.runtime.CompositionLocalProvider(
            LocalLiquidGlassBackdrop provides backdropState,
            LocalLiquidGlassScene provides backdropState.graphicsLayer
        ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AlbumFloatingOrb(
                isLiquidGlassEnabled = isLiquidGlassEnabled,
                glassTint = glassTint,
                fallbackColor = fallbackSurface,
                onClick = onBack,
                contentDescription = "Back",
                modifier = Modifier
                    .size(48.dp)
                    .testTag("album_detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            AnimatedVisibility(
                visible = showStickyHeader,
                enter = fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                ),
                exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.92f),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 10.dp)
                    .graphicsLayer {
                        scaleX = stickyPillScale
                        scaleY = stickyPillScale
                    }
            ) {
                val titleBarContent: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.padding(start = 7.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            artworkPath = heroTrack?.artworkPath,
                            fallbackFilePath = heroTrack?.filePath,
                            fallbackContentUri = heroTrack?.contentUri,
                            size = 28.dp,
                            cornerRadius = 8.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = albumName,
                            fontFamily = AppFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isLiquidGlassEnabled) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        style = LiquidGlassDefaults.buttonStyle(tintColor = glassTint),
                        contentAlignment = Alignment.Center
                    ) {
                        titleBarContent()
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(fallbackSurface)
                            .border(0.75.dp, palette.lightAccent.copy(alpha = 0.24f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        titleBarContent()
                    }
                }
            }

            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showStickyHeader && sortedTracks.isNotEmpty(),
                    enter = fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.80f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                    ),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.80f)
                ) {
                    AlbumFloatingOrb(
                        isLiquidGlassEnabled = isLiquidGlassEnabled,
                        glassTint = palette.primary.copy(alpha = 0.56f),
                        fallbackColor = palette.primary,
                        onClick = {
                            if (isAlbumActiveInQueue) {
                                onTogglePlayPause()
                            } else if (sortedTracks.isNotEmpty()) {
                                onPlayTracks(sortedTracks, 0)
                            }
                        },
                        contentDescription = if (isAlbumPlayingNow) "Pause" else "Play $albumName",
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("album_detail_sticky_play_button")
                    ) {
                        Icon(
                            imageVector = if (isAlbumPlayingNow) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isAlbumPlayingNow) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(if (isAlbumPlayingNow) 22.dp else 24.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
internal fun AlbumFloatingOrb(
    isLiquidGlassEnabled: Boolean,
    glassTint: Color,
    fallbackColor: Color,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 500f),
        label = "albumFloatingOrbScale"
    )

    if (isLiquidGlassEnabled) {
        LiquidGlassSurface(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onClick = onClick
                ),
            shape = CircleShape,
            style = LiquidGlassDefaults.buttonStyle(tintColor = glassTint),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    } else {
        Box(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(fallbackColor)
                .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
internal fun AlbumPrimaryActionPill(
    isPlayingAlbum: Boolean,
    isActiveAlbum: Boolean,
    enabled: Boolean,
    accentColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 480f),
        label = "albumPlayPillScale"
    )

    Box(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accentColor,
                        Color(ColorUtils.blendARGB(accentColor.toArgb(), Color.White.toArgb(), 0.12f))
                    )
                )
            )
            .border(0.9.dp, Color.White.copy(alpha = 0.30f), CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isPlayingAlbum,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.90f))
            },
            label = "albumPlayStateContent"
        ) { playing ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 18.dp)
            ) {
                if (playing) {
                    MiniWaveformVisualizer(
                        isPlaying = true,
                        color = contentColor,
                        barWidth = 2.5.dp,
                        height = 16.dp,
                        barCount = 3
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Pause",
                        fontFamily = AppFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isActiveAlbum) "Resume" else "Play",
                        fontFamily = AppFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }
        }
    }
}

@Composable
internal fun AlbumSecondaryShufflePill(
    enabled: Boolean,
    isLiquidGlassEnabled: Boolean,
    accentTint: Color,
    glassTint: Color,
    fallbackColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 480f),
        label = "albumShufflePillScale"
    )

    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            CurvedShuffleIcon(
                tint = accentTint,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Shuffle",
                fontFamily = AppFontFamily,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }

    if (isLiquidGlassEnabled) {
        LiquidGlassSurface(
            modifier = modifier
                .height(50.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.45f
                }
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    role = Role.Button,
                    onClick = onClick
                ),
            shape = CircleShape,
            style = LiquidGlassDefaults.buttonStyle(tintColor = glassTint),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    } else {
        Box(
            modifier = modifier
                .height(50.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.45f
                }
                .clip(CircleShape)
                .background(fallbackColor)
                .border(0.9.dp, accentTint.copy(alpha = 0.34f), CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun AlbumTrackEntrance(
    index: Int,
    triggerKey: Any?,
    content: @Composable () -> Unit
) {
    val progress = remember(triggerKey) { Animatable(if (index < 12) 0f else 1f) }
    LaunchedEffect(triggerKey) {
        if (index < 12) {
            progress.snapTo(0f)
            delay((index * 26L).coerceAtMost(260L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = 380f
                )
            )
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1.05f)
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * 18.dp.toPx()
        }
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumEditorialTrackRow(
    index: Int,
    track: TrackEntity,
    isActive: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    lightAccent: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rowBgColor by animateColorAsState(
        targetValue = if (isActive) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.03f),
        animationSpec = tween(durationMillis = 220),
        label = "albumRowBg_${track.id}"
    )
    val rowBorderColor by animateColorAsState(
        targetValue = if (isActive) lightAccent.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.05f),
        animationSpec = tween(durationMillis = 220),
        label = "albumRowBorder_${track.id}"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBgColor)
            .border(0.75.dp, rowBorderColor, RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(30.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isActive && isPlaying) {
                MiniWaveformVisualizer(
                    isPlaying = true,
                    color = lightAccent,
                    barWidth = 2.3.dp,
                    height = 14.dp,
                    barCount = 3
                )
            } else {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontFamily = AppFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) lightAccent else Color.White.copy(alpha = 0.44f)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontFamily = AppFontFamily,
                fontSize = 15.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) lightAccent else Color(0xFFF8FAFC),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val artistLabel = track.artist.trim().ifBlank { "Unknown Artist" }
            Text(
                text = "$artistLabel  \u2022  ${formatAlbumTrackDuration(track.durationMs)}",
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontFamily = AppFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = if (isActive) Color(0xFFCBD5E1) else Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options for ${track.title}",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
