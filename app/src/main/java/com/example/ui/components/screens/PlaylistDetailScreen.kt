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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.data.model.trackIds
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CurvedShuffleIcon
import com.example.ui.components.FastVerticalScrollBar
import com.example.ui.components.MiniWaveformVisualizer
import com.example.ui.components.SmoothTabStaggerEntrance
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
import com.example.util.TrackSorter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class PlaylistSortMode(val label: String) {
    CURATED("Order"),
    TITLE("Title"),
    DURATION("Duration"),
    RECENT("Added");

    fun next(isFavorites: Boolean): PlaylistSortMode = when (this) {
        CURATED -> TITLE
        TITLE -> DURATION
        DURATION -> RECENT
        RECENT -> if (isFavorites) TITLE else CURATED
    }
}

internal fun resolvePlaylistTracks(
    playlistId: String,
    tracks: List<TrackEntity>,
    playlists: List<PlaylistEntity>
): List<TrackEntity> {
    if (playlistId == "favorites") {
        return TrackSorter.sortTracks(tracks.filter { it.isFavorite }, sortKey = "added", sortAsc = false)
    }
    if (com.example.ui.components.isSmartPlaylistId(playlistId)) {
        return com.example.ui.components.resolveSmartPlaylistTracks(playlistId, tracks)
    }
    val pl = playlists.find { it.id == playlistId } ?: return emptyList()
    val byId = tracks.associateBy { it.id }
    return pl.trackIds.mapNotNull { byId[it] }
}

internal fun sortPlaylistTracks(
    tracks: List<TrackEntity>,
    mode: PlaylistSortMode
): List<TrackEntity> = when (mode) {
    PlaylistSortMode.CURATED -> tracks
    PlaylistSortMode.TITLE -> TrackSorter.sortTracks(tracks, sortKey = "name", sortAsc = true)
    PlaylistSortMode.DURATION -> TrackSorter.sortTracks(tracks, sortKey = "duration", sortAsc = false)
    PlaylistSortMode.RECENT -> TrackSorter.sortTracks(tracks, sortKey = "added", sortAsc = false)
}

internal fun formatPlaylistTrackDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}

internal fun formatPlaylistTotalDuration(totalMs: Long): String {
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
fun PlaylistDetailScreen(
    playlistId: String,
    tracks: List<TrackEntity>,
    playlists: List<PlaylistEntity>,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    onOpenPlaylistMenu: ((PlaylistEntity) -> Unit)? = null,
    onAddSongsToPlaylist: ((PlaylistEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current

    val isFavorites = playlistId == "favorites"
    val smartDef = remember(playlistId) { com.example.ui.components.getSmartPlaylistDef(playlistId) }
    val isBuiltInCollection = isFavorites || smartDef != null
    val playlistEntity = remember(playlistId, playlists, isBuiltInCollection) {
        if (isBuiltInCollection) null else playlists.find { it.id == playlistId }
    }
    val playlistTitle = when {
        isFavorites -> "Favorites"
        smartDef != null -> smartDef.title
        else -> playlistEntity?.name ?: "Playlist"
    }

    val basePlaylistTracks = remember(playlistId, tracks, playlists) {
        resolvePlaylistTracks(playlistId, tracks, playlists)
    }

    var sortMode by remember(playlistId) {
        mutableStateOf(
            when {
                isFavorites -> PlaylistSortMode.RECENT
                else -> PlaylistSortMode.CURATED
            }
        )
    }
    val sortedTracks = remember(basePlaylistTracks, sortMode) {
        sortPlaylistTracks(basePlaylistTracks, sortMode)
    }

    val heroArtTracks = remember(basePlaylistTracks) {
        val withArt = basePlaylistTracks.filter { !it.artworkPath.isNullOrBlank() || !it.contentUri.isNullOrBlank() }
        val uniqueByAlbumOrArt = withArt.distinctBy { it.artworkPath ?: it.album }
        when {
            uniqueByAlbumOrArt.size >= 4 -> uniqueByAlbumOrArt.take(4)
            withArt.size >= 4 -> withArt.take(4)
            else -> basePlaylistTracks.take(4)
        }
    }
    val heroTrack = heroArtTracks.firstOrNull()
    val reactiveHeroPalette = rememberMaterialYouArtworkColors(track = heroTrack)

    val palette: ExtractedColors = remember(playlistId, heroTrack?.id, reactiveHeroPalette, smartDef) {
        when {
            isFavorites -> {
                val rosePrimary = Color(0xFFE11D48)
                val roseLight = Color(0xFFFB7185)
                ExtractedColors(
                    primary = rosePrimary,
                    secondary = Color(0xFF4C0519),
                    background = Color(0xFF0A060A),
                    surface = Color(0xFF1A0911),
                    navigationBar = Color(0xFF210B14),
                    accent = roseLight
                )
            }
            smartDef != null -> {
                ExtractedColors(
                    primary = smartDef.primaryColor,
                    secondary = smartDef.secondaryColor,
                    background = Color(0xFF090A0F),
                    surface = smartDef.secondaryColor.copy(alpha = 0.65f),
                    navigationBar = smartDef.secondaryColor.copy(alpha = 0.78f),
                    accent = smartDef.lightAccent
                )
            }
            heroTrack != null -> reactiveHeroPalette
            else -> MaterialYouColorExtractor.getProceduralColors(playlistTitle, null)
        }
    }

    val isPlaylistPlayingNow = remember(currentTrack?.id, isPlaying, basePlaylistTracks) {
        currentTrack != null && isPlaying && basePlaylistTracks.any { it.id == currentTrack.id }
    }
    val isPlaylistActiveInQueue = remember(currentTrack?.id, basePlaylistTracks) {
        currentTrack != null && basePlaylistTracks.any { it.id == currentTrack.id }
    }

    val totalDurationMs = remember(basePlaylistTracks) {
        basePlaylistTracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    }

    val heroReveal = remember(playlistId) { Animatable(0f) }
    LaunchedEffect(playlistId) {
        heroReveal.snapTo(0f)
        heroReveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = 320f
            )
        )
    }

    val ambientTransition = rememberInfiniteTransition(label = "playlistAmbientDrift")
    val driftPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "playlistDriftPhase"
    )
    val playingHaloPulse by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "playlistPlayingHalo"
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
        label = "playlistStickyScale"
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
            .testTag("playlist_detail_screen")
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
                    // 1. Editorial Playlist Hero
                    item(key = "playlist_hero") {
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
                                    alpha = reveal.coerceIn(0f, 1f) * heroFade
                                    translationY = ((1f - reveal) * 24.dp.toPx()) + heroParallaxY
                                    val s = (0.92f + 0.08f * reveal) * heroScale
                                    scaleX = s
                                    scaleY = s
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Centered Hero Artwork Collage Stage
                            Box(
                                modifier = Modifier.size(172.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(172.dp)
                                        .graphicsLayer {
                                            val pulse = if (isPlaylistPlayingNow) {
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
                                                    palette.primary.copy(alpha = if (isPlaylistPlayingNow) 0.44f else 0.26f),
                                                    palette.accent.copy(alpha = 0.12f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = RoundedCornerShape(36.dp)
                                        )
                                )

                                Box(
                                    modifier = Modifier
                                        .size(150.dp)
                                        .shadow(
                                            elevation = 20.dp,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = palette.primary,
                                            spotColor = palette.primary
                                        )
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(Color(0xFF141720))
                                        .border(
                                            width = if (isPlaylistPlayingNow) 1.5.dp else 1.dp,
                                            brush = Brush.sweepGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.72f),
                                                    palette.lightAccent.copy(alpha = if (isPlaylistPlayingNow) 0.90f else 0.45f),
                                                    Color.White.copy(alpha = 0.16f),
                                                    palette.primary.copy(alpha = 0.55f),
                                                    Color.White.copy(alpha = 0.72f)
                                                )
                                            ),
                                            shape = RoundedCornerShape(26.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PlaylistCoverArtwork(
                                        tracks = heroArtTracks,
                                        isFavorites = isFavorites,
                                        accentColor = palette.primary,
                                        lightAccent = palette.lightAccent,
                                        size = 150.dp,
                                        cornerRadius = 26.dp,
                                        fallbackIcon = smartDef?.icon
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = when {
                                    isFavorites -> "FAVORITES COLLECTION"
                                    smartDef != null -> smartDef.eyebrow
                                    else -> "CURATED PLAYLIST"
                                },
                                fontFamily = AppFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.6.sp,
                                color = palette.lightAccent.copy(alpha = 0.88f)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = playlistTitle,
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
                                    .testTag("playlist_detail_title")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            val songWord = if (basePlaylistTracks.size == 1) "song" else "songs"
                            val statsText = buildString {
                                append("${basePlaylistTracks.size} $songWord")
                                if (totalDurationMs > 0L) {
                                    append("  \u2022  ${formatPlaylistTotalDuration(totalDurationMs)}")
                                }
                            }
                            Text(
                                text = statsText,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontFamily = AppFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.64f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("playlist_detail_stats")
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Action Bar: Play & Shuffle Capsules
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 460.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AlbumPrimaryActionPill(
                                    isPlayingAlbum = isPlaylistPlayingNow,
                                    isActiveAlbum = isPlaylistActiveInQueue,
                                    enabled = sortedTracks.isNotEmpty(),
                                    accentColor = palette.primary,
                                    contentColor = accentContentColor,
                                    onClick = {
                                        if (isPlaylistActiveInQueue) {
                                            onTogglePlayPause()
                                        } else if (sortedTracks.isNotEmpty()) {
                                            onPlayTracks(sortedTracks, 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("playlist_detail_play_button")
                                )

                                AlbumSecondaryShufflePill(
                                    enabled = basePlaylistTracks.isNotEmpty(),
                                    isLiquidGlassEnabled = isLiquidGlassEnabled,
                                    accentTint = palette.lightAccent,
                                    glassTint = glassTint,
                                    fallbackColor = fallbackSurface,
                                    onClick = {
                                        if (basePlaylistTracks.isNotEmpty()) {
                                            onPlayTracks(basePlaylistTracks.shuffled(), 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("playlist_detail_shuffle_button")
                                )
                            }
                        }
                    }

                    // 2. Tracklist Header + Sort Pill
                    item(key = "playlist_tracks_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 10.dp),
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
                                            sortMode = sortMode.next(isFavorites)
                                        }
                                        .padding(horizontal = 12.dp)
                                        .testTag("playlist_detail_sort_button")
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
                                        label = "playlistSortLabelAnim"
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

                    // 3. Empty State or Editorial Track Rows
                    if (sortedTracks.isEmpty()) {
                        item(key = "playlist_empty_state") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp, vertical = 40.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                                    .padding(horizontal = 22.dp, vertical = 30.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = when {
                                        isFavorites -> Icons.Rounded.Favorite
                                        smartDef != null -> smartDef.icon
                                        else -> Icons.Rounded.QueueMusic
                                    },
                                    contentDescription = null,
                                    tint = palette.lightAccent.copy(alpha = 0.65f),
                                    modifier = Modifier.size(42.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = when {
                                        isFavorites -> "No favorite songs yet"
                                        smartDef != null -> smartDef.emptyTitle
                                        else -> "This playlist is empty"
                                    },
                                    fontFamily = AppFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.90f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when {
                                        isFavorites -> "Tap the star or heart on any playing track to collect your favorites here."
                                        smartDef != null -> smartDef.emptySubtitle
                                        else -> "Add songs from your library to start curating this mix."
                                    },
                                    fontFamily = AppFontFamily,
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.56f),
                                    textAlign = TextAlign.Center
                                )
                                if (!isBuiltInCollection && playlistEntity != null && onAddSongsToPlaylist != null) {
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Button(
                                        onClick = { onAddSongsToPlaylist(playlistEntity) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.primary,
                                            contentColor = accentContentColor
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Songs", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(sortedTracks, key = { idx, track -> "${track.id}_$idx" }) { index, track ->
                            SmoothTabStaggerEntrance(index = index, triggerKey = "${playlistId}_$sortMode") {
                                PlaylistEditorialTrackRow(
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
                                        .testTag("playlist_detail_track_${track.id}")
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

        // 4. Sticky Floating Liquid Glass Top Navigation Bar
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
                    .testTag("playlist_detail_back_button")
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
                        if (isBuiltInCollection && heroArtTracks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.primary.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = smartDef?.icon ?: Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = palette.lightAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            ArtworkImage(
                                artworkPath = heroTrack?.artworkPath,
                                fallbackFilePath = heroTrack?.filePath,
                                fallbackContentUri = heroTrack?.contentUri,
                                size = 28.dp,
                                cornerRadius = 8.dp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = playlistTitle,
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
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
                            if (isPlaylistActiveInQueue) {
                                onTogglePlayPause()
                            } else if (sortedTracks.isNotEmpty()) {
                                onPlayTracks(sortedTracks, 0)
                            }
                        },
                        contentDescription = if (isPlaylistPlayingNow) "Pause" else "Play $playlistTitle",
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaylistPlayingNow) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaylistPlayingNow) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (!isBuiltInCollection && playlistEntity != null && onOpenPlaylistMenu != null) {
                    AlbumFloatingOrb(
                        isLiquidGlassEnabled = isLiquidGlassEnabled,
                        glassTint = glassTint,
                        fallbackColor = fallbackSurface,
                        onClick = { onOpenPlaylistMenu(playlistEntity) },
                        contentDescription = "Playlist Options",
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("playlist_detail_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Playlist Options",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else if (!showStickyHeader) {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }
        }
        }
    }
}

/**
 * Renders a 2x2 artwork collage when 4 artworks are available, a single crisp cover for 1-3 tracks,
 * or a glowing editorial icon emblem when a playlist has no tracks yet.
 */
@Composable
internal fun PlaylistCoverArtwork(
    tracks: List<TrackEntity>,
    isFavorites: Boolean,
    accentColor: Color,
    lightAccent: Color,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val coverTracks = remember(tracks) {
        val withArt = tracks.filter { !it.artworkPath.isNullOrBlank() || !it.contentUri.isNullOrBlank() }
        val distinct = withArt.distinctBy { it.artworkPath ?: it.album }
        when {
            distinct.size >= 4 -> distinct.take(4)
            withArt.size >= 4 -> withArt.take(4)
            else -> tracks.take(4)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.28f),
                        Color(0xFF141722)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            coverTracks.size >= 4 -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ArtworkImage(
                            artworkPath = coverTracks[0].artworkPath,
                            fallbackFilePath = coverTracks[0].filePath,
                            fallbackContentUri = coverTracks[0].contentUri,
                            size = size / 2,
                            cornerRadius = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        ArtworkImage(
                            artworkPath = coverTracks[1].artworkPath,
                            fallbackFilePath = coverTracks[1].filePath,
                            fallbackContentUri = coverTracks[1].contentUri,
                            size = size / 2,
                            cornerRadius = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ArtworkImage(
                            artworkPath = coverTracks[2].artworkPath,
                            fallbackFilePath = coverTracks[2].filePath,
                            fallbackContentUri = coverTracks[2].contentUri,
                            size = size / 2,
                            cornerRadius = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        ArtworkImage(
                            artworkPath = coverTracks[3].artworkPath,
                            fallbackFilePath = coverTracks[3].filePath,
                            fallbackContentUri = coverTracks[3].contentUri,
                            size = size / 2,
                            cornerRadius = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
            coverTracks.isNotEmpty() -> {
                val lead = coverTracks.first()
                ArtworkImage(
                    artworkPath = lead.artworkPath,
                    fallbackFilePath = lead.filePath,
                    fallbackContentUri = lead.contentUri,
                    size = size,
                    cornerRadius = cornerRadius,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size((size.value * 0.44f).dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fallbackIcon ?: if (isFavorites) Icons.Rounded.Favorite else Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = lightAccent,
                        modifier = Modifier.size((size.value * 0.24f).dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistEditorialTrackRow(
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "playlistRowScale"
    )
    // Resolve the playing song's own artwork Material You color (never a generic red or playlist hero color)
    val trackPalette = if (isActive) rememberMaterialYouArtworkColors(track = track) else null
    val activeHighlightBase = remember(trackPalette, accentColor) {
        trackPalette?.primary ?: accentColor
    }
    val activeHighlightAccent = remember(trackPalette, activeHighlightBase, lightAccent) {
        if (trackPalette == null) {
            lightAccent
        } else {
            val raw = trackPalette.primary
            val lum = ColorUtils.calculateLuminance(raw.toArgb())
            when {
                lum >= 0.22 -> raw
                ColorUtils.calculateLuminance(trackPalette.lightAccent.toArgb()) >= 0.22 -> trackPalette.lightAccent
                else -> {
                    val hsl = FloatArray(3)
                    ColorUtils.colorToHSL(raw.toArgb(), hsl)
                    hsl[2] = hsl[2].coerceAtLeast(0.68f)
                    Color(ColorUtils.HSLToColor(hsl))
                }
            }
        }
    }

    val rowBg by animateColorAsState(
        targetValue = if (isActive) activeHighlightBase.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.03f),
        animationSpec = tween(220),
        label = "playlistRowBg"
    )
    val borderColor = if (isActive) activeHighlightAccent.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.05f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .background(rowBg)
            .border(0.75.dp, borderColor, RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = activeHighlightAccent.copy(alpha = 0.24f)),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 10.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isActive) {
                MiniWaveformVisualizer(
                    isPlaying = isPlaying,
                    color = activeHighlightAccent,
                    barCount = 3,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = "${index + 1}",
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontFamily = AppFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.44f)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        ArtworkImage(
            artworkPath = track.artworkPath,
            fallbackFilePath = track.filePath,
            fallbackContentUri = track.contentUri,
            size = 46.dp,
            cornerRadius = 12.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontFamily = AppFontFamily,
                fontSize = 15.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) activeHighlightAccent else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${track.artist}  \u2022  ${formatPlaylistTrackDuration(track.durationMs)}",
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontFamily = AppFontFamily,
                fontSize = 12.5.sp,
                color = Color.White.copy(alpha = 0.58f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Song options for ${track.title}",
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
