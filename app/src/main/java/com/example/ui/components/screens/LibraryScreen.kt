package com.example.ui.components.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.material.icons.rounded.MoreVert
import com.example.ui.components.dialogs.PlaylistOptionsMenuSheet
import com.example.ui.components.dialogs.DeletePlaylistConfirmDialog
import com.example.ui.components.dialogs.ClearPlaylistConfirmDialog
import com.example.ui.components.dialogs.RenamePlaylistDialog
import com.example.ui.components.dialogs.AddSongsToPlaylistDialog
import com.example.data.model.trackIds
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import com.example.ui.glass.LiquidGlassAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.ui.DetailView
import com.example.ui.MusicViewModel
import com.example.ui.components.ArtworkImage
import com.example.ui.components.CurvedShuffleIcon
import com.example.ui.components.FastVerticalScrollBar
import com.example.ui.components.LibraryFloatingHeaderOverlay
import com.example.ui.components.MetaballNavGeometry
import kotlin.math.roundToInt
import com.example.ui.components.GENRE_CHIP_ALL
import com.example.ui.components.LibraryGenreChipRow
import com.example.ui.components.PlaylistPickerSheet
import com.example.ui.components.SmartAutoPlaylistsRow
import com.example.ui.components.SmoothTabStaggerEntrance
import com.example.ui.components.TrackItemRow
import com.example.ui.components.TrackRowSkeletonPlaceholder
import com.example.ui.components.rememberSkeletonShimmerBrush
import com.example.ui.components.bounceClick
import com.example.ui.components.extractAvailableGenreChips
import com.example.ui.components.filterTracksByGenreChip
import com.example.ui.components.sharedAxisDetailTransitionSpec
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import com.example.ui.glass.LiquidGlassBackdropSource
import com.example.ui.glass.LiquidGlassButton
import com.example.ui.glass.LiquidGlassDefaults
import com.example.ui.glass.LocalLiquidGlassBackdrop
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.example.ui.glass.materialYouDarkAccentSurface
import com.example.ui.glass.rememberAdaptiveLiquidGlassContrast
import com.example.ui.glass.rememberLiquidGlassBackdropState
import com.example.ui.glass.trueLiquidGlassWindowSpec
import com.liquidglass.LiquidGlassSurface as EngineLiquidGlassSurface
import com.example.ui.theme.AppBackgroundStyle
import com.example.ui.theme.MaterialYouColorExtractor
import com.example.ui.theme.rememberMaterialYouArtworkColors
import java.io.File

@Composable
fun rememberMomentumFlingBehavior(): FlingBehavior {
    val decaySpec = rememberSplineBasedDecay<Float>()
    return remember(decaySpec) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                var lastValue = 0f
                val boostedVelocity = initialVelocity * 1.15f
                return if (kotlin.math.abs(boostedVelocity) > 1f) {
                    AnimationState(
                        initialValue = 0f,
                        initialVelocity = boostedVelocity
                    ).animateDecay(decaySpec) {
                        val delta = value - lastValue
                        val consumed = scrollBy(delta)
                        lastValue = value
                        if (kotlin.math.abs(delta - consumed) > 0.5f) {
                            cancelAnimation()
                        }
                    }
                    0f
                } else {
                    boostedVelocity
                }
            }
        }
    }
}

@Composable
fun StaggeredSlideFadeIn(
    index: Int,
    triggerKey: Any? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    SmoothTabStaggerEntrance(
        index = index,
        triggerKey = triggerKey,
        modifier = modifier,
        content = content
    )
}

@Composable
fun SlowMotionStaggeredSlideFadeIn(
    index: Int,
    triggerKey: Any? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animProgress = remember(triggerKey) { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        val delayMs = (index.coerceAtMost(14) * 52).toLong()
        if (delayMs > 0) delay(delayMs)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = 580,
                easing = com.example.ui.components.ParkyMotion.EmphasizedDecelerateEasing
            )
        )
    }

    val alpha = animProgress.value.coerceIn(0f, 1f)
    val offsetY = (1f - animProgress.value) * 26f

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = offsetY
        }
    ) {
        content()
    }
}

@Composable
fun LibraryScreen(
    viewModel: MusicViewModel,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier,
    tabVisitKey: Any? = null
) {
    val context = LocalContext.current
    val tracks by viewModel.tracks.collectAsState()
    val isInitialTracksLoading by viewModel.isInitialTracksLoading.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val libraryTab by viewModel.libraryTab.collectAsState()
    val detailView by viewModel.detailView.collectAsState()

    val selectMode by viewModel.selectMode.collectAsState()
    val selectedTrackIds by viewModel.selectedTrackIds.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extractedPalette by viewModel.extractedPalette.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()

    val sortKey = settings.sortKey
    val sortAsc = settings.sortAsc

    var isCategoriesExpanded by remember { mutableStateOf(false) }
    var isMoreMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (selectedTab != 1) {
            isMoreMenuExpanded = false
        }
    }

    var showBulkPlaylistPicker by remember { mutableStateOf(false) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistDialogInput by remember { mutableStateOf("") }

    var menuTargetPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var playlistToDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    var playlistToClear by remember { mutableStateOf<PlaylistEntity?>(null) }
    var playlistToRename by remember { mutableStateOf<PlaylistEntity?>(null) }
    var playlistToAddSongs by remember { mutableStateOf<PlaylistEntity?>(null) }
    var importTargetPlaylistId by remember { mutableStateOf<String?>(null) }

    val playlistAudioImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val targetId = importTargetPlaylistId
        if (uris.isNotEmpty() && targetId != null) {
            val plName = playlists.find { it.id == targetId }?.name ?: "Playlist"
            viewModel.importAudioUrisToPlaylist(uris, targetId) { count ->
                Toast.makeText(context, "Imported $count songs to $plName", Toast.LENGTH_SHORT).show()
            }
        }
        importTargetPlaylistId = null
    }

    var highlightedTrackId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Minimal floating action button (FAB) for scrolling to top of songs list
    var showScrollToTopFab by remember { mutableStateOf(false) }

    LaunchedEffect(listState) {
        snapshotFlow {
            Pair(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }.collect { (currentIndex, currentOffset) ->
            showScrollToTopFab = (currentIndex > 2 || (currentIndex == 2 && currentOffset > 30))
        }
    }

    val sortedTracks by viewModel.sortedTracks.collectAsState()
    val tracksById by viewModel.tracksById.collectAsState()
    val favorites by viewModel.favoritesList.collectAsState()
    val albumsList by viewModel.albumsList.collectAsState()
    val artistsList by viewModel.artistsList.collectAsState()
    val foldersList by viewModel.foldersList.collectAsState()
    val playlistRows by viewModel.playlistRows.collectAsState()

    val genreChips = remember(tracks) { extractAvailableGenreChips(tracks) }
    var selectedGenreChip by remember { mutableStateOf(GENRE_CHIP_ALL) }
    LaunchedEffect(genreChips) {
        if (selectedGenreChip != GENRE_CHIP_ALL && selectedGenreChip !in genreChips) {
            selectedGenreChip = GENRE_CHIP_ALL
        }
    }
    val filteredSortedTracks = remember(sortedTracks, selectedGenreChip) {
        filterTracksByGenreChip(sortedTracks, selectedGenreChip)
    }

    val staggerTrigger = "${libraryTab}_$tabVisitKey"

    var previousSortState by remember { mutableStateOf(sortKey to sortAsc) }
    LaunchedEffect(sortKey, sortAsc) {
        val nextSortState = sortKey to sortAsc
        if (nextSortState != previousSortState) {
            previousSortState = nextSortState
            if (libraryTab == "songs" && listState.firstVisibleItemIndex > 0) {
                listState.scrollToItem(0)
            }
        }
    }

    AnimatedContent(
        targetState = detailView,
        transitionSpec = {
            val isPushing = targetState != null && initialState == null
            val isArtistToAlbum = initialState is DetailView.ArtistDetail && targetState is DetailView.AlbumDetail
            sharedAxisDetailTransitionSpec(
                isPushingDetail = isPushing || isArtistToAlbum,
                reducedMotion = settings.reducedMotion
            )
        },
        label = "libraryDetailSharedAxis",
        modifier = modifier.fillMaxSize()
    ) { activeDetail ->
        if (activeDetail is DetailView.ArtistDetail) {
            ArtistDetailScreen(
                artistName = activeDetail.artistName,
                tracks = tracks,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                onBack = { viewModel.setDetailView(null) },
                onPlayTracks = { list, idx -> viewModel.playTracks(list, idx) },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onOpenAlbum = { albumName -> viewModel.openAlbumDetail(albumName) },
                onOpenTrackMenu = onOpenTrackMenu
            )
        } else if (activeDetail is DetailView.AlbumDetail) {
            AlbumDetailScreen(
                albumName = activeDetail.albumName,
                tracks = tracks,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                onBack = { viewModel.setDetailView(null) },
                onPlayTracks = { list, idx -> viewModel.playTracks(list, idx) },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onOpenArtist = { artistName -> viewModel.openArtistDetail(artistName) },
                onOpenTrackMenu = onOpenTrackMenu
            )
        } else if (activeDetail is DetailView.PlaylistDetail) {
            PlaylistDetailScreen(
                playlistId = activeDetail.playlistId,
                tracks = tracks,
                playlists = playlists,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                onBack = { viewModel.setDetailView(null) },
                onPlayTracks = { list, idx -> viewModel.playTracks(list, idx) },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenPlaylistMenu = { pl -> menuTargetPlaylist = pl },
                onAddSongsToPlaylist = { pl -> playlistToAddSongs = pl }
            )
        } else if (activeDetail != null) {
            DetailScreenView(
                detailView = activeDetail,
                tracks = tracks,
                playlists = playlists,
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                onBack = { viewModel.setDetailView(null) },
                onPlayTracks = { list, idx -> viewModel.playTracks(list, idx) },
                onOpenTrackMenu = onOpenTrackMenu,
                onOpenPlaylistMenu = { pl -> menuTargetPlaylist = pl }
            )
        } else {
            val momentumFling = rememberMomentumFlingBehavior()
            val libraryBackdropState = rememberLiquidGlassBackdropState()
            val currentBgStyle = remember(settings.appBackgroundStyle) {
                AppBackgroundStyle.fromId(settings.appBackgroundStyle)
            }

            val totalListItems = when (libraryTab) {
                "songs" -> filteredSortedTracks.size
                "artists" -> artistsList.size
                "albums" -> albumsList.size
                "playlists" -> playlistRows.size + 3
                "folders" -> foldersList.size
                else -> filteredSortedTracks.size
            }

        Box(modifier = modifier.fillMaxSize()) {
            // 1. Live scrolling backdrop source captured cleanly for floating top Liquid Glass controls
            LiquidGlassBackdropSource(
                state = libraryBackdropState,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(currentBgStyle.backgroundColor)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    currentBgStyle.gradient.first().copy(alpha = 0.55f),
                                    currentBgStyle.gradient[1].copy(alpha = 0.25f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = 1200f
                            )
                        )
                ) {
                    LazyColumn(
                        state = listState,
                        flingBehavior = momentumFling,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        item(key = "top_spacer", contentType = "spacer") {
                            Spacer(
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .height(84.dp)
                            )
                        }

                        when (libraryTab) {
                            "songs" -> {
                                if (genreChips.isNotEmpty()) {
                                    item(key = "genre_chip_bar", contentType = "genre_chips") {
                                        LibraryGenreChipRow(
                                            chips = genreChips,
                                            selectedChip = selectedGenreChip,
                                            accentColor = extractedPalette.primary,
                                            lightAccent = extractedPalette.lightAccent,
                                            onSelectChip = { chip ->
                                                selectedGenreChip = chip
                                                coroutineScope.launch {
                                                    if (listState.firstVisibleItemIndex > 0) {
                                                        listState.animateScrollToItem(0)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }

                                if (selectMode) {
                                    item(key = "selection_bar", contentType = "selection_bar") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { viewModel.toggleSelectMode() }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Exit Selection", tint = Color.White)
                                                }
                                                Text(
                                                    "${selectedTrackIds.size} selected",
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }

                                            TextButton(
                                                onClick = {
                                                    viewModel.selectAllTracks(filteredSortedTracks.map { it.id })
                                                }
                                            ) {
                                                Text(
                                                    if (selectedTrackIds.size == filteredSortedTracks.size && filteredSortedTracks.isNotEmpty()) "Deselect All" else "Select All",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isInitialTracksLoading && filteredSortedTracks.isEmpty()) {
                                    item(key = "songs_skeleton_loader", contentType = "skeleton") {
                                        val shimmer = rememberSkeletonShimmerBrush(settings.reducedMotion)
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            repeat(10) {
                                                TrackRowSkeletonPlaceholder(shimmer = shimmer)
                                            }
                                        }
                                    }
                                }

                    itemsIndexed(
                        filteredSortedTracks,
                        key = { _, track -> track.id },
                        contentType = { _, _ -> "track" }
                    ) { index, track ->
                        SmoothTabStaggerEntrance(index = index, triggerKey = "${staggerTrigger}_$selectedGenreChip", reducedMotion = settings.reducedMotion) {
                            TrackItemRow(
                                track = track,
                                isActive = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                selectMode = selectMode,
                                isSelected = selectedTrackIds.contains(track.id),
                                isCircularArtwork = false,
                                contentPadding = PaddingValues(start = 2.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                isHighlighted = highlightedTrackId == track.id,
                                onTrackClick = {
                                    if (selectMode) {
                                        viewModel.toggleTrackSelection(track.id)
                                    } else {
                                        viewModel.playTracks(filteredSortedTracks, index)
                                    }
                                },
                                onTrackLongClick = {
                                    if (!selectMode) {
                                        viewModel.toggleSelectMode()
                                        viewModel.toggleTrackSelection(track.id)
                                    } else {
                                        viewModel.toggleTrackSelection(track.id)
                                    }
                                },
                                onMenuClick = { onOpenTrackMenu(track) }
                            )
                        }
                    }
                }

                "albums" -> {
                    itemsIndexed(
                        albumsList,
                        key = { _, it -> it.first },
                        contentType = { _, _ -> "album" }
                    ) { index, (albumName, albumTracks) ->
                        SmoothTabStaggerEntrance(index = index, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        viewModel.setDetailView(DetailView.AlbumDetail(albumName))
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkImage(
                                    artworkPath = albumTracks.firstOrNull()?.artworkPath,
                                    fallbackFilePath = albumTracks.firstOrNull()?.filePath,
                                    fallbackContentUri = albumTracks.firstOrNull()?.contentUri,
                                    size = 68.dp,
                                    cornerRadius = 16.dp
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = albumName,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${albumTracks.firstOrNull()?.artist} \u2022 ${albumTracks.size} songs",
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                "artists" -> {
                    itemsIndexed(
                        artistsList,
                        key = { _, it -> it.first },
                        contentType = { _, _ -> "artist" }
                    ) { index, (artistName, artistTracks) ->
                        SmoothTabStaggerEntrance(index = index, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.setDetailView(DetailView.ArtistDetail(artistName))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkImage(
                                    artworkPath = artistTracks.firstOrNull()?.artworkPath,
                                    fallbackFilePath = artistTracks.firstOrNull()?.filePath,
                                    fallbackContentUri = artistTracks.firstOrNull()?.contentUri,
                                    size = 52.dp,
                                    cornerRadius = 14.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artistName,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${artistTracks.size} ${if (artistTracks.size == 1) "song" else "songs"}",
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                "playlists" -> {
                    item(key = "fav_playlist_pinned", contentType = "fav_spotlight") {
                        SmoothTabStaggerEntrance(index = 0, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                            ModernFavoritesSpotlightCard(
                                favorites = favorites,
                                onOpenFavorites = {
                                    viewModel.setDetailView(DetailView.PlaylistDetail("favorites"))
                                },
                                onPlayFavorites = {
                                    if (favorites.isNotEmpty()) {
                                        viewModel.playTracks(favorites, 0)
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    item(key = "playlists_section_header", contentType = "playlist_header") {
                        SmoothTabStaggerEntrance(index = 1, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                            ModernPlaylistsSectionHeader(
                                playlistCount = playlists.size,
                                accentColor = extractedPalette.primary,
                                lightAccent = extractedPalette.lightAccent,
                                onCreateNew = {
                                    newPlaylistDialogInput = ""
                                    showCreatePlaylistDialog = true
                                }
                            )
                        }
                    }

                    if (playlists.isEmpty()) {
                        item(key = "empty_pl", contentType = "empty_playlists") {
                            SmoothTabStaggerEntrance(index = 2, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                                ModernEmptyPlaylistsCard(
                                    accentColor = extractedPalette.primary,
                                    lightAccent = extractedPalette.lightAccent,
                                    onCreateNew = {
                                        newPlaylistDialogInput = ""
                                        showCreatePlaylistDialog = true
                                    }
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            playlistRows,
                            key = { rowIdx, row -> "${rowIdx}_${row.first().id}" },
                            contentType = { _, _ -> "playlist_row" }
                        ) { rowIndex, rowPlaylists ->
                            SmoothTabStaggerEntrance(index = rowIndex + 2, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    for (playlist in rowPlaylists) {
                                        val plTracks = remember(playlist.id, playlist.trackIdsJson, tracksById) {
                                            playlist.trackIds.mapNotNull { tracksById[it] }
                                        }
                                        val leadTrack = plTracks.firstOrNull()
                                        val cardPalette = if (leadTrack != null) {
                                            rememberMaterialYouArtworkColors(track = leadTrack)
                                        } else {
                                            extractedPalette
                                        }
                                        ModernPlaylistGridCard(
                                            playlist = playlist,
                                            playlistTracks = plTracks,
                                            palette = cardPalette,
                                            onOpenPlaylist = {
                                                viewModel.setDetailView(DetailView.PlaylistDetail(playlist.id))
                                            },
                                            onPlayPlaylist = {
                                                if (plTracks.isEmpty()) {
                                                    Toast.makeText(context, "Playlist is empty", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    viewModel.playTracks(plTracks, 0)
                                                }
                                            },
                                            onOpenMenu = { menuTargetPlaylist = playlist },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowPlaylists.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Smart Mixes positioned below Your Playlists
                    item(key = "smart_playlists_section", contentType = "smart_playlists") {
                        Spacer(modifier = Modifier.height(10.dp))
                        SmoothTabStaggerEntrance(index = playlistRows.size + 2, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                            SmartAutoPlaylistsRow(
                                tracks = tracks,
                                onOpenSmartPlaylist = { smartId ->
                                    viewModel.setDetailView(DetailView.PlaylistDetail(smartId))
                                },
                                onPlaySmartPlaylist = { list ->
                                    if (list.isNotEmpty()) {
                                        viewModel.playTracks(list, 0)
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                "folders" -> {
                    if (foldersList.isEmpty()) {
                        item(key = "empty_folders", contentType = "empty_folders") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No folders found",
                                    fontSize = 14.sp,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        foldersList,
                        key = { _, it -> it.first },
                        contentType = { _, _ -> "folder" }
                    ) { index, (folderPath, folderTracks) ->
                        val folderName = if (folderPath == "Music") "Music" else File(folderPath).name.ifBlank { "Music" }
                        SmoothTabStaggerEntrance(index = index, triggerKey = staggerTrigger, reducedMotion = settings.reducedMotion) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .clickable {
                                        viewModel.setDetailView(DetailView.FolderDetail(folderPath, folderName))
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folderName,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${folderTracks.size} songs \u2022 $folderPath",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

                    item(key = "bottom_space", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(140.dp))
                    }
                    }

                    // Fast vertical scrollbar for quick song list navigation
                    FastVerticalScrollBar(
                        listState = listState,
                        totalItemCount = totalListItems,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }

            // 2. Liquid Glass / Material You Scroll-to-Top Floating Action Button
            val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
            val m3Primary = MaterialTheme.colorScheme.primary
            val m3PrimaryContainer = MaterialTheme.colorScheme.primaryContainer
            val scrollFabGlassTint = remember(extractedPalette.navigationBar, extractedPalette.lightAccent, isLiquidGlassEnabled, m3Primary, m3PrimaryContainer) {
                if (!isLiquidGlassEnabled) {
                    materialYouDarkAccentSurface(
                        accentColor = androidx.compose.ui.graphics.lerp(extractedPalette.lightAccent, m3Primary, 0.30f),
                        baseSurfaceColor = androidx.compose.ui.graphics.lerp(extractedPalette.navigationBar, m3PrimaryContainer, 0.25f)
                    )
                } else {
                    val hsl = FloatArray(3)
                    ColorUtils.colorToHSL(extractedPalette.navigationBar.toArgb(), hsl)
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
            val scrollFabIconTint = if (!isLiquidGlassEnabled && ColorUtils.calculateLuminance(scrollFabGlassTint.toArgb()) > 0.48) {
                Color(0xFF1C1B1F)
            } else {
                Color.White
            }
            val scrollFabGlassStyle = remember(scrollFabGlassTint, extractedPalette.lightAccent) {
                LiquidGlassDefaults.buttonStyle(
                    tintColor = scrollFabGlassTint,
                    accentColor = extractedPalette.lightAccent,
                    isEmphasized = false
                ).copy(
                    tintOpacity = 0.22f,
                    blurRadius = 3.8.dp,
                    shadowElevation = 12.dp,
                    accentRimStrength = 0.24f
                )
            }

            val density = LocalDensity.current
            val dockCollapseProgress by viewModel.dockCollapseProgress.collectAsState()
            val isDockActivelyScrubbing by viewModel.isDockActivelyScrubbing.collectAsState()
            val hasMiniPlayer = currentTrack != null && !selectMode
            val fabCollapseTarget = if (hasMiniPlayer) dockCollapseProgress.coerceIn(0f, 1f) else 1f
            val fabCollapseAnim = remember { Animatable(fabCollapseTarget) }

            LaunchedEffect(fabCollapseTarget, isDockActivelyScrubbing) {
                if (isDockActivelyScrubbing && fabCollapseTarget in 0.01f..0.99f) {
                    fabCollapseAnim.animateTo(
                        targetValue = fabCollapseTarget,
                        animationSpec = spring(
                            dampingRatio = 0.90f,
                            stiffness = 560f
                        )
                    )
                } else {
                    fabCollapseAnim.animateTo(
                        targetValue = fabCollapseTarget,
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = 215f
                        )
                    )
                }
            }

            // Dive progress matches AdaptiveBottomDock: 0 = mini player expanded above nav bar (+60.dp),
            // 1 = mini player tucked/relaxed inside nav bar (+0.dp above nav bar baseline).
            val diveProgress = MetaballNavGeometry.smoothstep(
                0.36f,
                0.96f,
                fabCollapseAnim.value.coerceIn(0f, 1f)
            )
            val miniPlayerLiftFraction = if (hasMiniPlayer) (1f - diveProgress).coerceIn(0f, 1f) else 0f
            val fabExtraLiftPx = with(density) { 72.dp.toPx() } * miniPlayerLiftFraction

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 84.dp)
                    .offset { IntOffset(0, -fabExtraLiftPx.roundToInt()) }
            ) {
                AnimatedVisibility(
                    visible = showScrollToTopFab && libraryTab == "songs" && detailView == null,
                    enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.82f, animationSpec = tween(220)),
                    exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.82f, animationSpec = tween(260))
                ) {
                    LiquidGlassButton(
                        onClick = {
                            coroutineScope.launch {
                                if (listState.firstVisibleItemIndex > 6) {
                                    listState.scrollToItem(6)
                                }
                                listState.animateScrollToItem(0)
                                viewModel.snapDockExpanded()
                            }
                        },
                        shape = CircleShape,
                        style = scrollFabGlassStyle,
                        backdropState = libraryBackdropState,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("library_scroll_to_top_button")
                    ) {
                        DoubleChevronUpIcon(
                            tint = scrollFabIconTint,
                            modifier = Modifier
                                .size(22.dp)
                                .semantics { contentDescription = "Scroll to top" }
                        )
                    }
                }
            }

            // 3. Bulk selection action bar (Clear Liquid Glass pill with Apple iOS-style icons + adaptive contrast)
            AnimatedVisibility(
                visible = selectMode && selectedTrackIds.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val isGlass = LocalLiquidGlassEnabled.current
                var pillBounds by remember { mutableStateOf<Rect?>(null) }
                val pillContrast = rememberAdaptiveLiquidGlassContrast(
                    isGlass = isGlass,
                    sceneLayer = libraryBackdropState.graphicsLayer,
                    boundsInRoot = pillBounds,
                    sampleTrigger = selectedTrackIds.size
                )
                val pillIconTint = if (isGlass) pillContrast.primaryText else Color.White
                val pillTrashTint = if (isGlass && pillContrast.isDarkContent) Color(0xFFD70015) else Color(0xFFFF453A)
                val pillContent: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showBulkPlaylistPicker = true },
                            modifier = Modifier.testTag("selection_add_to_playlist_button")
                        ) {
                            IosPlaylistAddIcon(
                                tint = pillIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val selectedTracks = tracks.filter { selectedTrackIds.contains(it.id) }
                                val text = selectedTracks.joinToString("\n") { "${it.title} - ${it.artist}" }
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Songs"))
                            },
                            modifier = Modifier.testTag("selection_share_button")
                        ) {
                            IosShareIcon(
                                tint = pillIconTint,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        IconButton(
                            onClick = { showBulkDeleteConfirm = true },
                            modifier = Modifier.testTag("selection_delete_button")
                        ) {
                            IosTrashIcon(
                                tint = pillTrashTint,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isGlass) {
                        val selectionGlassSpec = remember {
                            trueLiquidGlassWindowSpec(isSheet = true)
                        }
                        CompositionLocalProvider(
                            LocalLiquidGlassBackdrop provides libraryBackdropState,
                            com.liquidglass.LocalLiquidGlassScene provides libraryBackdropState.graphicsLayer
                        ) {
                            EngineLiquidGlassSurface(
                                cornerRadius = 31.dp,
                                spec = selectionGlassSpec,
                                sceneLayer = libraryBackdropState.graphicsLayer,
                                isDark = !pillContrast.isDarkContent,
                                accentColor = pillContrast.rimAccent,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(62.dp)
                                    .onGloballyPositioned { coords -> pillBounds = coords.boundsInRoot() }
                                    .testTag("selection_action_pill")
                            ) {
                                pillContent()
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .height(62.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF161920).copy(alpha = 0.95f))
                                .border(1.2.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                .testTag("selection_action_pill")
                        ) {
                            pillContent()
                        }
                    }
                }
            }

            // 4. Floating Liquid Glass Top Header (rendered last so popup scrim covers full Library screen)
            CompositionLocalProvider(
                LocalLiquidGlassBackdrop provides libraryBackdropState,
                com.liquidglass.LocalLiquidGlassScene provides libraryBackdropState.graphicsLayer
            ) {
                LibraryFloatingHeaderOverlay(
                    libraryTab = libraryTab,
                    isCategoriesExpanded = isCategoriesExpanded,
                    isMenuExpanded = isMoreMenuExpanded,
                    sortKey = sortKey,
                    sortAsc = sortAsc,
                    selectMode = selectMode,
                    currentTrack = currentTrack,
                    navTintBase = extractedPalette.navigationBar,
                    accentColor = extractedPalette.lightAccent,
                    onToggleCategories = {
                        isMoreMenuExpanded = false
                        isCategoriesExpanded = !isCategoriesExpanded
                    },
                    onSelectCategory = { selectedCategory ->
                        viewModel.setLibraryTab(selectedCategory)
                    },
                    onToggleMenu = {
                        isCategoriesExpanded = false
                        isMoreMenuExpanded = !isMoreMenuExpanded
                    },
                    onDismissMenu = {
                        isMoreMenuExpanded = false
                    },
                    onLocateCurrentSong = {
                        val curr = currentTrack
                        if (curr != null) {
                            val needsTabSwitch = libraryTab != "songs"
                            if (needsTabSwitch) {
                                viewModel.setLibraryTab("songs")
                            }
                            val idx = sortedTracks.indexOfFirst { it.id == curr.id }
                            if (idx >= 0) {
                                highlightedTrackId = curr.id
                                coroutineScope.launch {
                                    if (needsTabSwitch) delay(90)
                                    val headerOffset = if (selectMode) 2 else 1
                                    val targetIndex = (idx + headerOffset).coerceAtLeast(0)
                                    val currentIndex = listState.firstVisibleItemIndex
                                    val distance = kotlin.math.abs(targetIndex - currentIndex)

                                    if (distance > 12) {
                                        val intermediateIndex = if (targetIndex > currentIndex) {
                                            (targetIndex - 6).coerceAtLeast(0)
                                        } else {
                                            (targetIndex + 6).coerceAtMost(sortedTracks.size + headerOffset)
                                        }
                                        listState.scrollToItem(intermediateIndex)
                                    }

                                    listState.animateScrollToItem(
                                        index = targetIndex,
                                        scrollOffset = -180
                                    )

                                    delay(3000)
                                    if (highlightedTrackId == curr.id) {
                                        highlightedTrackId = null
                                    }
                                }
                            }
                        }
                    },
                    onToggleSelectMode = {
                        if (!selectMode && libraryTab != "songs") {
                            viewModel.setLibraryTab("songs")
                        }
                        viewModel.toggleSelectMode()
                    },
                    onCreateNewPlaylist = {
                        newPlaylistDialogInput = ""
                        showCreatePlaylistDialog = true
                    },
                    onSelectSortKey = { key ->
                        if (sortKey == key) {
                            viewModel.updateSettings { it.copy(sortAsc = !it.sortAsc) }
                        } else {
                            viewModel.updateSettings {
                                it.copy(
                                    sortKey = key,
                                    sortAsc = key == "name"
                                )
                            }
                        }
                    },
                    onToggleSortDirection = {
                        viewModel.updateSettings { it.copy(sortAsc = !it.sortAsc) }
                    },
                    backdropState = libraryBackdropState
                )
            }
        }
    }
    }

    // Playlist 3-Dot Options Bottom Sheet (9 items: Play all, Shuffle, Add songs, Rename, Clear, Delete, Export M3U, Import, Close)
    if (menuTargetPlaylist != null) {
        val target = menuTargetPlaylist!!
        PlaylistOptionsMenuSheet(
            playlist = target,
            tracks = tracks,
            onPlayAll = {
                val plTracks = tracks.filter { target.trackIds.contains(it.id) }
                if (plTracks.isEmpty()) {
                    Toast.makeText(context, "Playlist is empty", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.playTracks(plTracks, 0)
                }
                menuTargetPlaylist = null
            },
            onShuffle = {
                val plTracks = tracks.filter { target.trackIds.contains(it.id) }
                if (plTracks.isEmpty()) {
                    Toast.makeText(context, "Playlist is empty", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.playTracks(plTracks.shuffled(), 0)
                }
                menuTargetPlaylist = null
            },
            onAddSongs = {
                val pl = menuTargetPlaylist
                menuTargetPlaylist = null
                playlistToAddSongs = pl
            },
            onRename = {
                val pl = menuTargetPlaylist
                menuTargetPlaylist = null
                playlistToRename = pl
            },
            onClear = {
                val pl = menuTargetPlaylist
                menuTargetPlaylist = null
                playlistToClear = pl
            },
            onDelete = {
                val pl = menuTargetPlaylist
                menuTargetPlaylist = null
                playlistToDelete = pl
            },
            onImport = {
                val pl = menuTargetPlaylist
                importTargetPlaylistId = pl?.id
                menuTargetPlaylist = null
                playlistAudioImportLauncher.launch(arrayOf("audio/*", "application/ogg", "application/x-ogg", "*/*"))
            },
            onDismiss = {
                menuTargetPlaylist = null
            }
        )
    }

    // Confirmation dialog before deleting playlist
    if (playlistToDelete != null) {
        val target = playlistToDelete!!
        DeletePlaylistConfirmDialog(
            playlistName = target.name,
            onConfirm = {
                viewModel.deletePlaylist(target.id)
                if (detailView is DetailView.PlaylistDetail && (detailView as DetailView.PlaylistDetail).playlistId == target.id) {
                    viewModel.setDetailView(null)
                }
                playlistToDelete = null
            },
            onDismiss = { playlistToDelete = null }
        )
    }

    // Confirmation dialog before clearing playlist
    if (playlistToClear != null) {
        val target = playlistToClear!!
        ClearPlaylistConfirmDialog(
            playlistName = target.name,
            onConfirm = {
                viewModel.clearPlaylist(target.id)
                playlistToClear = null
            },
            onDismiss = { playlistToClear = null }
        )
    }

    // Dialog to rename playlist
    if (playlistToRename != null) {
        val target = playlistToRename!!
        RenamePlaylistDialog(
            currentName = target.name,
            onConfirm = { newName ->
                viewModel.renamePlaylist(target.id, newName)
                playlistToRename = null
            },
            onDismiss = { playlistToRename = null }
        )
    }

    // Dialog to add or remove songs from playlist
    if (playlistToAddSongs != null) {
        val target = playlistToAddSongs!!
        AddSongsToPlaylistDialog(
            playlist = target,
            allTracks = tracks,
            onSave = { updatedTrackIds ->
                viewModel.updatePlaylistTracks(target.id, updatedTrackIds)
            },
            onDismiss = { playlistToAddSongs = null }
        )
    }

    if (showBulkPlaylistPicker) {
        PlaylistPickerSheet(
            playlists = playlists,
            onDismiss = { showBulkPlaylistPicker = false },
            onSelectPlaylist = { playlistId ->
                selectedTrackIds.forEach { trackId ->
                    viewModel.addToPlaylist(playlistId, trackId)
                }
                showBulkPlaylistPicker = false
                viewModel.toggleSelectMode()
            },
            onCreateNewPlaylist = { name ->
                viewModel.createPlaylist(name, selectedTrackIds.toList())
                showBulkPlaylistPicker = false
                viewModel.toggleSelectMode()
            }
        )
    }

    if (showBulkDeleteConfirm) {
        LiquidGlassAlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            modifier = Modifier.fillMaxWidth(0.92f),
            accentColor = MaterialTheme.colorScheme.error,
            title = { Text("Delete ${selectedTrackIds.size} Songs", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete these songs from your device?", fontSize = 16.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.requestDeleteTracks(selectedTrackIds.toList())
                        showBulkDeleteConfirm = false
                        viewModel.toggleSelectMode()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text("Cancel", fontSize = 16.sp)
                }
            }
        )
    }

    if (showCreatePlaylistDialog) {
        LiquidGlassAlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = {
                val c = LocalLiquidGlassPopupContrast.current
                Text(
                    text = "Create New Playlist",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = c.primaryText
                )
            },
            text = {
                val c = LocalLiquidGlassPopupContrast.current
                Column {
                    Text(
                        text = "Enter a name for your new playlist:",
                        fontSize = 16.sp,
                        color = if (c.isDarkContent) c.secondaryText else Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = newPlaylistDialogInput,
                        onValueChange = { newPlaylistDialogInput = it },
                        placeholder = { Text("Playlist name", fontSize = 16.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistDialogInput.isNotBlank()) {
                            viewModel.createPlaylist(newPlaylistDialogInput.trim())
                            newPlaylistDialogInput = ""
                            showCreatePlaylistDialog = false
                        }
                    },
                    enabled = newPlaylistDialogInput.isNotBlank()
                ) {
                    Text("Create", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", fontSize = 16.sp)
                }
            },
            fallbackContainerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun DetailScreenView(
    detailView: DetailView,
    tracks: List<TrackEntity>,
    playlists: List<PlaylistEntity>,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<TrackEntity>, Int) -> Unit,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    onOpenPlaylistMenu: (PlaylistEntity) -> Unit
) {
    val filteredTracks = remember(detailView, tracks, playlists) {
        when (detailView) {
            is DetailView.AlbumDetail -> {
                val albTarget = detailView.albumName.trim()
                val isUnknown = albTarget.isBlank() || albTarget.equals("Unknown Album", ignoreCase = true) || albTarget.equals("<unknown>", ignoreCase = true) || albTarget.equals("Unknown", ignoreCase = true)
                val list = if (isUnknown) {
                    tracks.filter {
                        val alb = it.album.trim()
                        alb.isBlank() || alb.equals("Unknown Album", ignoreCase = true) || alb.equals("<unknown>", ignoreCase = true) || alb.equals("Unknown", ignoreCase = true)
                    }
                } else {
                    tracks.filter { it.album.trim().equals(albTarget, ignoreCase = true) }
                }
                list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            is DetailView.ArtistDetail -> {
                val artTarget = detailView.artistName.trim()
                val isUnknown = artTarget.isBlank() || artTarget.equals("Unknown Artist", ignoreCase = true) || artTarget.equals("<unknown>", ignoreCase = true) || artTarget.equals("Unknown", ignoreCase = true)
                val list = if (isUnknown) {
                    tracks.filter {
                        val art = it.artist.trim()
                        art.isBlank() || art.equals("Unknown Artist", ignoreCase = true) || art.equals("<unknown>", ignoreCase = true) || art.equals("Unknown", ignoreCase = true)
                    }
                } else {
                    tracks.filter { it.artist.trim().equals(artTarget, ignoreCase = true) }
                }
                list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            is DetailView.FolderDetail -> {
                tracks.filter {
                    val parent = if (!it.filePath.isNullOrBlank()) File(it.filePath).parent ?: "Music" else "Music"
                    parent == detailView.folderPath
                }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }
            is DetailView.PlaylistDetail -> {
                if (detailView.playlistId == "favorites") {
                    tracks.filter { it.isFavorite }
                } else {
                    val pl = playlists.find { it.id == detailView.playlistId }
                    if (pl != null) {
                        val jsonArray = org.json.JSONArray(pl.trackIdsJson)
                        val ids = mutableListOf<String>()
                        for (i in 0 until jsonArray.length()) ids.add(jsonArray.getString(i))
                        tracks.filter { ids.contains(it.id) }
                    } else emptyList()
                }
            }
        }
    }

    val title = when (detailView) {
        is DetailView.AlbumDetail -> detailView.albumName
        is DetailView.ArtistDetail -> detailView.artistName
        is DetailView.FolderDetail -> detailView.folderName
        is DetailView.PlaylistDetail -> if (detailView.playlistId == "favorites") "Favorites" else playlists.find { it.id == detailView.playlistId }?.name ?: "Playlist"
    }

    val context = LocalContext.current
    val firstTrack = filteredTracks.firstOrNull()
    val detailPalette = remember(firstTrack?.id, firstTrack?.artworkPath, detailView) {
        if (firstTrack != null) {
            MaterialYouColorExtractor.getColors(context, firstTrack.artworkPath, firstTrack.title, firstTrack.artist)
        } else {
            MaterialYouColorExtractor.getProceduralColors(title, null)
        }
    }

    val detailListState = rememberLazyListState()
    val momentumFling = rememberMomentumFlingBehavior()
    val headerAnim = remember(detailView) { Animatable(0f) }

    LaunchedEffect(detailView) {
        headerAnim.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = 750,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = detailListState,
            flingBehavior = momentumFling,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
        item(key = "nav_header") {
            Box(
                modifier = Modifier.graphicsLayer {
                    this.alpha = headerAnim.value.coerceIn(0f, 1f)
                    this.translationY = (1f - headerAnim.value) * 20f
                }
            ) {
                Column {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.bounceClick(scaleDown = 0.85f, onClick = onBack)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Back", modifier = Modifier.size(34.dp), tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Library", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                        }

                        if (detailView is DetailView.PlaylistDetail && detailView.playlistId != "favorites") {
                            val curPl = playlists.find { it.id == detailView.playlistId }
                            if (curPl != null) {
                                IconButton(
                                    onClick = { onOpenPlaylistMenu(curPl) },
                                    modifier = Modifier.bounceClick(scaleDown = 0.85f, onClick = { onOpenPlaylistMenu(curPl) })
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "Playlist Options",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        detailPalette.primary.copy(alpha = 0.20f),
                                        detailPalette.surfaceColor.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(BorderStroke(1.dp, detailPalette.lightAccent.copy(alpha = 0.18f)), RoundedCornerShape(26.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            artworkPath = filteredTracks.firstOrNull()?.artworkPath,
                            fallbackFilePath = filteredTracks.firstOrNull()?.filePath,
                            fallbackContentUri = filteredTracks.firstOrNull()?.contentUri,
                            size = 96.dp,
                            cornerRadius = 20.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "${filteredTracks.size} songs",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = detailPalette.lightAccent.copy(alpha = 0.90f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Action Capsules: Play & Shuffle with extracted Material You accent colors and ripple bounce
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { onPlayTracks(filteredTracks, 0) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = detailPalette.primary),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .bounceClick(scaleDown = 0.88f, onClick = { onPlayTracks(filteredTracks, 0) })
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Play", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                            }
                        }

                        Button(
                            onClick = { onPlayTracks(filteredTracks.shuffled(), 0) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = detailPalette.getDarkerPaletteColor().copy(alpha = 0.85f)
                            ),
                            border = BorderStroke(1.dp, detailPalette.lightAccent.copy(alpha = 0.40f)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .bounceClick(scaleDown = 0.88f, onClick = { onPlayTracks(filteredTracks.shuffled(), 0) })
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CurvedShuffleIcon(tint = detailPalette.lightAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Shuffle", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        itemsIndexed(
            filteredTracks,
            key = { _, track -> track.id },
            contentType = { _, _ -> "detail_track" }
        ) { index, track ->
            SlowMotionStaggeredSlideFadeIn(index = index, triggerKey = detailView) {
                TrackItemRow(
                    track = track,
                    isActive = currentTrack?.id == track.id,
                    isPlaying = isPlaying,
                    selectMode = false,
                    isSelected = false,
                    onTrackClick = { onPlayTracks(filteredTracks, index) },
                    onTrackLongClick = { onOpenTrackMenu(track) },
                    onMenuClick = { onOpenTrackMenu(track) }
                )
            }
        }

        item(key = "bottom_pad", contentType = "spacer") {
            Spacer(modifier = Modifier.height(140.dp))
        }
    }

    FastVerticalScrollBar(
        listState = detailListState,
        totalItemCount = filteredTracks.size,
        modifier = Modifier.align(Alignment.CenterEnd)
    )
}
}

@Composable
private fun IosPlaylistAddIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.088f
        val cap = StrokeCap.Round

        // Three stacked horizontal playlist lines (SF Symbols text.badge.plus style)
        drawLine(tint, Offset(w * 0.14f, h * 0.25f), Offset(w * 0.80f, h * 0.25f), strokeW, cap)
        drawLine(tint, Offset(w * 0.14f, h * 0.49f), Offset(w * 0.80f, h * 0.49f), strokeW, cap)
        drawLine(tint, Offset(w * 0.14f, h * 0.73f), Offset(w * 0.47f, h * 0.73f), strokeW, cap)

        // Crisp plus badge in lower-right corner
        val cx = w * 0.72f
        val cy = h * 0.72f
        val arm = w * 0.15f
        drawLine(tint, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeW, cap)
        drawLine(tint, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeW, cap)
    }
}

@Composable
private fun IosShareIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.088f
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Open rounded square share tray (SF Symbols square.and.arrow.up style)
        val trayPath = Path().apply {
            moveTo(w * 0.36f, h * 0.36f)
            lineTo(w * 0.27f, h * 0.36f)
            quadraticTo(w * 0.18f, h * 0.36f, w * 0.18f, h * 0.45f)
            lineTo(w * 0.18f, h * 0.80f)
            quadraticTo(w * 0.18f, h * 0.89f, w * 0.27f, h * 0.89f)
            lineTo(w * 0.73f, h * 0.89f)
            quadraticTo(w * 0.82f, h * 0.89f, w * 0.82f, h * 0.80f)
            lineTo(w * 0.82f, h * 0.45f)
            quadraticTo(w * 0.82f, h * 0.36f, w * 0.73f, h * 0.36f)
            lineTo(w * 0.64f, h * 0.36f)
        }
        drawPath(trayPath, color = tint, style = stroke)

        // Center vertical upward shaft
        drawLine(tint, Offset(w * 0.50f, h * 0.62f), Offset(w * 0.50f, h * 0.12f), strokeW, StrokeCap.Round)

        // Rounded chevron arrowhead
        val arrowPath = Path().apply {
            moveTo(w * 0.34f, h * 0.28f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.66f, h * 0.28f)
        }
        drawPath(arrowPath, color = tint, style = stroke)
    }
}

@Composable
private fun IosTrashIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.088f
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Horizontal lid line (SF Symbols trash style)
        drawLine(tint, Offset(w * 0.15f, h * 0.26f), Offset(w * 0.85f, h * 0.26f), strokeW, StrokeCap.Round)

        // Rounded handle tab centered above lid
        val handlePath = Path().apply {
            moveTo(w * 0.36f, h * 0.26f)
            lineTo(w * 0.36f, h * 0.19f)
            quadraticTo(w * 0.36f, h * 0.13f, w * 0.43f, h * 0.13f)
            lineTo(w * 0.57f, h * 0.13f)
            quadraticTo(w * 0.64f, h * 0.13f, w * 0.64f, h * 0.19f)
            lineTo(w * 0.64f, h * 0.26f)
        }
        drawPath(handlePath, color = tint, style = stroke)

        // Slightly tapered rounded bin body
        val bodyPath = Path().apply {
            moveTo(w * 0.24f, h * 0.27f)
            lineTo(w * 0.275f, h * 0.79f)
            quadraticTo(w * 0.285f, h * 0.89f, w * 0.38f, h * 0.89f)
            lineTo(w * 0.62f, h * 0.89f)
            quadraticTo(w * 0.715f, h * 0.89f, w * 0.725f, h * 0.79f)
            lineTo(w * 0.76f, h * 0.27f)
        }
        drawPath(bodyPath, color = tint, style = stroke)

        // Two crisp vertical inner ribs
        drawLine(tint, Offset(w * 0.42f, h * 0.41f), Offset(w * 0.43f, h * 0.74f), strokeW * 0.88f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.41f), Offset(w * 0.57f, h * 0.74f), strokeW * 0.88f, StrokeCap.Round)
    }
}

@Composable
private fun DoubleChevronUpIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = w * 0.115f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val topChevron = Path().apply {
            moveTo(w * 0.22f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.19f)
            lineTo(w * 0.78f, h * 0.46f)
        }
        val bottomChevron = Path().apply {
            moveTo(w * 0.22f, h * 0.78f)
            lineTo(w * 0.50f, h * 0.51f)
            lineTo(w * 0.78f, h * 0.78f)
        }
        drawPath(topChevron, color = tint, style = stroke)
        drawPath(bottomChevron, color = tint, style = stroke)
    }
}

