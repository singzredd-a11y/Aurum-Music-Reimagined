package com.example.ui.components.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import kotlin.math.roundToInt
import kotlin.math.sin

internal enum class ArtistSortMode(val label: String) {
    TITLE("Title"),
    ALBUM("Album"),
    DURATION("Duration");

    fun next(): ArtistSortMode = when (this) {
        TITLE -> ALBUM
        ALBUM -> DURATION
        DURATION -> TITLE
    }
}

internal data class ArtistAlbumSummary(
    val name: String,
    val displayName: String,
    val isUnknownAlbum: Boolean,
    val tracks: List<TrackEntity>,
    val representativeTrack: TrackEntity
)

internal fun buildArtistDiscography(artistTracks: List<TrackEntity>): List<ArtistAlbumSummary> {
    if (artistTracks.isEmpty()) return emptyList()
    return artistTracks
        .groupBy { track ->
            val raw = track.album.trim()
            val isUnknown = raw.isBlank() ||
                raw.equals("Unknown Album", ignoreCase = true) ||
                raw.equals("<unknown>", ignoreCase = true) ||
                raw.equals("Unknown", ignoreCase = true)
            if (isUnknown) "" else raw
        }
        .entries
        .map { (key, list) ->
            val sortedList = list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            val isUnknown = key.isEmpty()
            ArtistAlbumSummary(
                name = if (isUnknown) "Unknown Album" else key,
                displayName = if (isUnknown) "Singles" else key,
                isUnknownAlbum = isUnknown,
                tracks = sortedList,
                representativeTrack = sortedList.firstOrNull { !it.artworkPath.isNullOrBlank() } ?: sortedList.first()
            )
        }
        .sortedWith(
            compareBy<ArtistAlbumSummary> { it.isUnknownAlbum }
                .thenByDescending { it.tracks.size }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName }
        )
}

internal fun sortArtistTracks(tracks: List<TrackEntity>, mode: ArtistSortMode): List<TrackEntity> =
    when (mode) {
        ArtistSortMode.TITLE -> tracks.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
        ArtistSortMode.ALBUM -> tracks.sortedWith(
            compareBy<TrackEntity, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        )
        ArtistSortMode.DURATION -> tracks.sortedWith(
            compareByDescending<TrackEntity> { it.durationMs }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        )
    }

private fun formatTrackDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}

private fun formatArtistTotalDuration(totalMs: Long): String {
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
fun ArtistDetailScreen(
    artistName: String,
    tracks: List<TrackEntity>,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current

    val artistTracks = remember(artistName, tracks) {
        val artTarget = artistName.trim()
        val isUnknown = artTarget.isBlank() ||
            artTarget.equals("Unknown Artist", ignoreCase = true) ||
            artTarget.equals("<unknown>", ignoreCase = true) ||
            artTarget.equals("Unknown", ignoreCase = true)
        if (isUnknown) {
            tracks.filter {
                val art = it.artist.trim()
                art.isBlank() ||
                    art.equals("Unknown Artist", ignoreCase = true) ||
                    art.equals("<unknown>", ignoreCase = true) ||
                    art.equals("Unknown", ignoreCase = true)
            }
        } else {
            tracks.filter { it.artist.trim().equals(artTarget, ignoreCase = true) }
        }
    }

    var sortMode by remember(artistName) { mutableStateOf(ArtistSortMode.TITLE) }
    val sortedTracks = remember(artistTracks, sortMode) {
        sortArtistTracks(artistTracks, sortMode)
    }
    val discography = remember(artistTracks) {
        buildArtistDiscography(artistTracks)
    }

    val heroTrack = remember(discography, artistTracks) {
        discography.firstOrNull()?.representativeTrack
            ?: artistTracks.firstOrNull { !it.artworkPath.isNullOrBlank() }
            ?: artistTracks.firstOrNull()
    }
    val reactiveArtistPalette = rememberMaterialYouArtworkColors(track = heroTrack)
    val palette: ExtractedColors = remember(heroTrack?.id, reactiveArtistPalette, artistName) {
        if (heroTrack != null) {
            reactiveArtistPalette
        } else {
            MaterialYouColorExtractor.getProceduralColors(artistName, null)
        }
    }

    val isArtistPlayingNow = remember(currentTrack?.id, isPlaying, artistTracks) {
        currentTrack != null && isPlaying && artistTracks.any { it.id == currentTrack.id }
    }
    val isArtistActiveInQueue = remember(currentTrack?.id, artistTracks) {
        currentTrack != null && artistTracks.any { it.id == currentTrack.id }
    }

    val totalDurationMs = remember(artistTracks) {
        artistTracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    }

    // Hero entrance spring progression
    val heroReveal = remember(artistName) { Animatable(0f) }
    LaunchedEffect(artistName) {
        heroReveal.snapTo(0f)
        heroReveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = 340f
            )
        )
    }

    // Living subtle orbital ambient drift behind the artist hero
    val ambientTransition = rememberInfiniteTransition(label = "artistAmbientDrift")
    val driftPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "artistDriftPhase"
    )
    val playingHaloPulse by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "artistPlayingHalo"
    )

    val listState = rememberLazyListState()
    val momentumFling = rememberMomentumFlingBehavior()
    val backdropState = rememberLiquidGlassBackdropState()

    val collapseRangePx = with(density) { 210.dp.toPx() }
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
        label = "artistStickyScale"
    )

    val glassTint = remember(palette) {
        palette.navigationBar.copy(alpha = 0.42f)
    }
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
            .testTag("artist_detail_screen")
    ) {
        LiquidGlassBackdropSource(
            state = backdropState,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        // Deep editorial obsidian canvas + subtly breathing radial color aura behind hero
                        drawRect(Color(0xFF090A0F))

                        val auraAlphaScale = (1f - heroCollapseFraction * 0.72f).coerceIn(0.18f, 1f)
                        val orb1Offset = Offset(
                            x = size.width * (0.42f + 0.08f * cos(driftPhase)),
                            y = size.height * (0.14f + 0.03f * sin(driftPhase))
                        )
                        val orb2Offset = Offset(
                            x = size.width * (0.62f - 0.07f * cos(driftPhase * 0.8f)),
                            y = size.height * (0.24f + 0.04f * sin(driftPhase * 1.1f))
                        )

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.primary.copy(alpha = 0.34f * auraAlphaScale),
                                    palette.primary.copy(alpha = 0.11f * auraAlphaScale),
                                    Color.Transparent
                                ),
                                center = orb1Offset,
                                radius = size.width * 0.86f
                            ),
                            center = orb1Offset,
                            radius = size.width * 0.86f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.accent.copy(alpha = 0.22f * auraAlphaScale),
                                    Color.Transparent
                                ),
                                center = orb2Offset,
                                radius = size.width * 0.65f
                            ),
                            center = orb2Offset,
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
                    // 1. Minimal Editorial Parallax Hero
                    item(key = "artist_hero") {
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
                            // Centered circular Artist Portrait Medallion with ambient halo & live playing ring
                            Box(
                                modifier = Modifier.size(142.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // Living breathing glow aura behind artwork
                                Box(
                                    modifier = Modifier
                                        .size(142.dp)
                                        .graphicsLayer {
                                            val pulseScale = if (isArtistPlayingNow) {
                                                1.0f + 0.055f * playingHaloPulse
                                            } else {
                                                1.0f
                                            }
                                            scaleX = pulseScale
                                            scaleY = pulseScale
                                        }
                                        .background(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    palette.primary.copy(alpha = if (isArtistPlayingNow) 0.42f else 0.24f),
                                                    palette.accent.copy(alpha = 0.10f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                )

                                // Precision specular portrait container
                                Box(
                                    modifier = Modifier
                                        .size(124.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF141720))
                                        .border(
                                            width = if (isArtistPlayingNow) 1.5.dp else 1.dp,
                                            brush = Brush.sweepGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.72f),
                                                    palette.lightAccent.copy(alpha = if (isArtistPlayingNow) 0.90f else 0.45f),
                                                    Color.White.copy(alpha = 0.16f),
                                                    palette.primary.copy(alpha = 0.55f),
                                                    Color.White.copy(alpha = 0.72f)
                                                )
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ArtworkImage(
                                        artworkPath = heroTrack?.artworkPath,
                                        fallbackFilePath = heroTrack?.filePath,
                                        fallbackContentUri = heroTrack?.contentUri,
                                        size = 124.dp,
                                        cornerRadius = 62.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Tracked micro-eyebrow
                            Text(
                                text = "ARTIST",
                                fontFamily = AppFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.6.sp,
                                color = palette.lightAccent.copy(alpha = 0.86f)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Crisp editorial display name
                            Text(
                                text = artistName,
                                fontFamily = AppFontFamily,
                                fontSize = 28.sp,
                                lineHeight = 33.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .widthIn(max = 520.dp)
                                    .testTag("artist_detail_title")
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Tabular stats line
                            val songWord = if (artistTracks.size == 1) "song" else "songs"
                            val albumCount = discography.size
                            val albumWord = if (albumCount == 1) "album" else "albums"
                            val statsText = buildString {
                                append("${artistTracks.size} $songWord")
                                if (albumCount > 0) {
                                    append("  \u2022  $albumCount $albumWord")
                                }
                                if (totalDurationMs > 0L) {
                                    append("  \u2022  ${formatArtistTotalDuration(totalDurationMs)}")
                                }
                            }
                            Text(
                                text = statsText,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.64f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("artist_detail_stats")
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Tactile Action Capsules: Primary Play/Pause + Liquid Glass Shuffle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 460.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ArtistPrimaryActionPill(
                                    isPlayingArtist = isArtistPlayingNow,
                                    isActiveArtist = isArtistActiveInQueue,
                                    enabled = sortedTracks.isNotEmpty(),
                                    accentColor = palette.primary,
                                    contentColor = accentContentColor,
                                    onClick = {
                                        if (isArtistActiveInQueue) {
                                            onTogglePlayPause()
                                        } else if (sortedTracks.isNotEmpty()) {
                                            onPlayTracks(sortedTracks, 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("artist_detail_play_button")
                                )

                                ArtistSecondaryShufflePill(
                                    enabled = artistTracks.isNotEmpty(),
                                    isLiquidGlassEnabled = isLiquidGlassEnabled,
                                    accentTint = palette.lightAccent,
                                    glassTint = glassTint,
                                    fallbackColor = fallbackSurface,
                                    onClick = {
                                        if (artistTracks.isNotEmpty()) {
                                            onPlayTracks(artistTracks.shuffled(), 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("artist_detail_shuffle_button")
                                )
                            }
                        }
                    }

                    // 2. Discography Albums Carousel (when artist has releases)
                    if (discography.isNotEmpty()) {
                        item(key = "artist_albums_section") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 28.dp)
                                    .graphicsLayer {
                                        val reveal = ((heroReveal.value - 0.14f) / 0.86f).coerceIn(0f, 1f)
                                        alpha = reveal
                                        translationY = (1f - reveal) * 18.dp.toPx()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Albums",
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
                                                text = "${discography.size}",
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                                fontFamily = AppFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.lightAccent
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("artist_detail_albums_row")
                                ) {
                                    itemsIndexed(discography, key = { _, alb -> alb.name }) { idx, album ->
                                        ArtistAlbumCarouselCard(
                                            album = album,
                                            index = idx,
                                            accentColor = palette.lightAccent,
                                            onClick = {
                                                if (!album.isUnknownAlbum) {
                                                    onOpenAlbum(album.name)
                                                } else {
                                                    onPlayTracks(album.tracks, 0)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Songs Section Header with Minimal Sort Mode Pill
                    item(key = "artist_songs_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Songs",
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
                                        color = Color.White.copy(alpha = 0.72f)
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
                                        .testTag("artist_detail_sort_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = "Sort songs",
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
                                        label = "artistSortLabelAnim"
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

                    // 4. Empty State or Editorial Track Rows
                    if (sortedTracks.isEmpty()) {
                        item(key = "artist_empty_state") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 32.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No songs found for this artist",
                                    fontFamily = AppFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.60f)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(sortedTracks, key = { _, track -> track.id }) { index, track ->
                            ArtistTrackEntrance(index = index, triggerKey = "${artistName}_$sortMode") {
                                ArtistEditorialTrackRow(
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
                                        .testTag("artist_detail_track_${track.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fast right-edge scrollbar
        FastVerticalScrollBar(
            listState = listState,
            totalItemCount = sortedTracks.size,
            modifier = Modifier.align(Alignment.CenterEnd)
        )

        // 5. Floating Liquid Glass Sticky Top Navigation Bar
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
            // Top-left Back Orb
            FloatingHeaderOrb(
                isLiquidGlassEnabled = isLiquidGlassEnabled,
                glassTint = glassTint,
                fallbackColor = fallbackSurface,
                onClick = onBack,
                contentDescription = "Back",
                modifier = Modifier
                    .size(48.dp)
                    .testTag("artist_detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Center morphing compact Artist Title Capsule (appears fluidly on scroll)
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
                StickyTitleContainer(
                    isLiquidGlassEnabled = isLiquidGlassEnabled,
                    glassTint = glassTint,
                    fallbackColor = fallbackSurface,
                    accentBorder = palette.lightAccent
                ) {
                    Row(
                        modifier = Modifier.padding(start = 7.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            artworkPath = heroTrack?.artworkPath,
                            fallbackFilePath = heroTrack?.filePath,
                            fallbackContentUri = heroTrack?.contentUri,
                            size = 30.dp,
                            cornerRadius = 15.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = artistName,
                            fontFamily = AppFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right quick Play/Pause Orb when scrolled down (maintains layout balance otherwise)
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
                    FloatingHeaderOrb(
                        isLiquidGlassEnabled = isLiquidGlassEnabled,
                        glassTint = palette.primary.copy(alpha = 0.56f),
                        fallbackColor = palette.primary,
                        onClick = {
                            if (isArtistActiveInQueue) {
                                onTogglePlayPause()
                            } else if (sortedTracks.isNotEmpty()) {
                                onPlayTracks(sortedTracks, 0)
                            }
                        },
                        contentDescription = if (isArtistPlayingNow) "Pause" else "Play $artistName",
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("artist_detail_sticky_play_button")
                    ) {
                        if (isArtistPlayingNow) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = "Pause",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun FloatingHeaderOrb(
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
        label = "floatingOrbScale"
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
private fun StickyTitleContainer(
    isLiquidGlassEnabled: Boolean,
    glassTint: Color,
    fallbackColor: Color,
    accentBorder: Color,
    content: @Composable () -> Unit
) {
    if (isLiquidGlassEnabled) {
        LiquidGlassSurface(
            shape = CircleShape,
            style = LiquidGlassDefaults.buttonStyle(tintColor = glassTint),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    } else {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(fallbackColor)
                .border(0.75.dp, accentBorder.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun ArtistPrimaryActionPill(
    isPlayingArtist: Boolean,
    isActiveArtist: Boolean,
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
        label = "artistPlayPillScale"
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
                        Color(
                            ColorUtils.blendARGB(accentColor.toArgb(), Color.White.toArgb(), 0.12f)
                        )
                    )
                )
            )
            .border(
                width = 0.9.dp,
                color = Color.White.copy(alpha = 0.30f),
                shape = CircleShape
            )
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
            targetState = isPlayingArtist,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.90f))
                    .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.90f))
            },
            label = "artistPlayStateContent"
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
                        text = if (isActiveArtist) "Resume" else "Play",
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
private fun ArtistSecondaryShufflePill(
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
        label = "artistShufflePillScale"
    )

    val pillContent: @Composable () -> Unit = {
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
                color = accentTint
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
            style = LiquidGlassDefaults.buttonStyle(
                tintColor = Color(
                    ColorUtils.blendARGB(glassTint.toArgb(), accentTint.toArgb(), 0.34f)
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(accentTint.copy(alpha = 0.20f))
                    .border(1.dp, accentTint.copy(alpha = 0.48f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                pillContent()
            }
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
                .background(
                    Color(
                        ColorUtils.blendARGB(fallbackColor.toArgb(), accentTint.toArgb(), 0.28f)
                    )
                )
                .border(1.dp, accentTint.copy(alpha = 0.48f), CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            pillContent()
        }
    }
}

@Composable
private fun ArtistAlbumCarouselCard(
    album: ArtistAlbumSummary,
    index: Int,
    accentColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "artistAlbumScale_$index"
    )

    Column(
        modifier = Modifier
            .width(134.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .padding(2.dp)
            .testTag("artist_detail_album_card_$index")
    ) {
        Box(
            modifier = Modifier
                .size(130.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF151822))
                .border(
                    width = 0.8.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.24f),
                            accentColor.copy(alpha = 0.14f)
                        )
                    ),
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            ArtworkImage(
                artworkPath = album.representativeTrack.artworkPath,
                fallbackFilePath = album.representativeTrack.filePath,
                fallbackContentUri = album.representativeTrack.contentUri,
                size = 130.dp,
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxSize()
            )
            if (album.isUnknownAlbum) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.50f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.displayName,
            fontFamily = AppFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Text(
            text = "${album.tracks.size} ${if (album.tracks.size == 1) "song" else "songs"}",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontFamily = AppFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Normal,
            color = Color.White.copy(alpha = 0.56f),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun ArtistTrackEntrance(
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
private fun ArtistEditorialTrackRow(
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
        label = "artistRowBg_${track.id}"
    )
    val rowBorderColor by animateColorAsState(
        targetValue = if (isActive) lightAccent.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.05f),
        animationSpec = tween(durationMillis = 220),
        label = "artistRowBorder_${track.id}"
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
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Track index / live playing waveform indicator
        Box(
            modifier = Modifier.width(28.dp),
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
                    fontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) lightAccent else Color.White.copy(alpha = 0.44f)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        ArtworkImage(
            artworkPath = track.artworkPath,
            fallbackFilePath = track.filePath,
            fallbackContentUri = track.contentUri,
            size = 48.dp,
            cornerRadius = 12.dp,
            modifier = Modifier
                .border(
                    width = if (isActive) 1.dp else 0.5.dp,
                    color = if (isActive) lightAccent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp)
                )
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontFamily = AppFontFamily,
                fontSize = 15.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) lightAccent else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val albumLabel = track.album.trim().takeIf {
                it.isNotBlank() &&
                    !it.equals("<unknown>", ignoreCase = true) &&
                    !it.equals("Unknown Album", ignoreCase = true)
            } ?: "Single"
            Text(
                text = "$albumLabel  \u2022  ${formatTrackDuration(track.durationMs)}",
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontFamily = AppFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = if (isActive) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.54f),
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
                tint = Color.White.copy(alpha = 0.60f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
