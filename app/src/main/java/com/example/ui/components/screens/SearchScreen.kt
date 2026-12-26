package com.example.ui.components.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.data.model.trackIds
import com.example.ui.MusicViewModel
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SmoothTabStaggerEntrance
import com.example.ui.components.TrackItemRow
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.theme.AppFontFamily

@Composable
fun SearchScreen(
    viewModel: MusicViewModel,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier,
    tabVisitKey: Any? = null
) {
    val focusManager = LocalFocusManager.current
    val isGlass = LocalLiquidGlassEnabled.current
    val tracks by viewModel.tracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchFilter by viewModel.searchFilter.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()

    val trimmedQuery = searchQuery.trim()
    val q = trimmedQuery.lowercase()

    val filteredTracks = remember(tracks, q, searchFilter) {
        filterSearchTracks(tracks, q, searchFilter)
    }

    val filteredArtists = remember(tracks, q, searchFilter) {
        filterSearchArtists(tracks, q, searchFilter)
    }

    val filteredAlbums = remember(tracks, q, searchFilter) {
        filterSearchAlbums(tracks, q, searchFilter)
    }

    val filteredPlaylists = remember(playlists, q, searchFilter) {
        filterSearchPlaylists(playlists, q, searchFilter)
    }

    val quickSuggestions = remember(tracks) {
        extractQuickBrowseSuggestions(tracks)
    }

    val totalResults = filteredTracks.size + filteredArtists.size + filteredAlbums.size + filteredPlaylists.size
    val momentumFling = rememberMomentumFlingBehavior()

    LazyColumn(
        flingBehavior = momentumFling,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .testTag("search_screen_root")
    ) {
        item(key = "search_header") {
            Spacer(modifier = Modifier.height(14.dp))

            SmoothTabStaggerEntrance(index = 0, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
                Column {
                    Text(
                        text = "DISCOVER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = AppFontFamily,
                        letterSpacing = 1.6.sp,
                        color = Color.White.copy(alpha = 0.60f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Search",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        fontFamily = AppFontFamily,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SmoothTabStaggerEntrance(index = 1, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = {
                        Text(
                            text = "Songs, artists, albums, playlists...",
                            fontSize = 13.5.sp,
                            fontFamily = AppFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setSearchQuery("") },
                                modifier = Modifier.testTag("search_clear_button")
                            ) {
                                Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (trimmedQuery.isNotEmpty()) {
                                viewModel.commitRecentSearch(trimmedQuery)
                            }
                            focusManager.clearFocus()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = if (isGlass) Color.White.copy(alpha = 0.08f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = if (isGlass) Color.White.copy(alpha = 0.05f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        unfocusedBorderColor = Color.White.copy(alpha = if (isGlass) 0.16f else 0.08f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input_field")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Filter Chips (48.dp touch target)
            SmoothTabStaggerEntrance(index = 2, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(SEARCH_FILTERS, key = { it }) { filter ->
                        val active = searchFilter == filter
                        Surface(
                            onClick = { viewModel.setSearchFilter(filter) },
                            shape = CircleShape,
                            color = when {
                                active -> MaterialTheme.colorScheme.primary
                                isGlass -> Color.White.copy(alpha = 0.08f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                width = if (active) 0.dp else 0.8.dp,
                                color = if (active) Color.Transparent else Color.White.copy(alpha = if (isGlass) 0.18f else 0.08f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .padding(vertical = 5.dp)
                                .testTag("search_filter_${filter.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = filter,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = AppFontFamily,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Empty state: Quick-browse chips + Recent search history
        if (q.isEmpty()) {
            if (quickSuggestions.isNotEmpty()) {
                item(key = "quick_browse_section") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "QUICK BROWSE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppFontFamily,
                            letterSpacing = 1.4.sp,
                            color = Color.White.copy(alpha = 0.62f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(quickSuggestions, key = { "quick_$it" }) { suggestion ->
                                Surface(
                                    onClick = {
                                        viewModel.setSearchQuery(suggestion)
                                        viewModel.commitRecentSearch(suggestion)
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        width = 0.8.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .padding(vertical = 6.dp)
                                        .testTag("search_quick_chip")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = suggestion,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = AppFontFamily,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }

            if (recentSearches.isNotEmpty()) {
                item(key = "recent_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT SEARCHES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppFontFamily,
                            letterSpacing = 1.4.sp,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                        TextButton(
                            onClick = { viewModel.clearRecentSearches() },
                            modifier = Modifier.testTag("search_clear_history_button")
                        ) {
                            Text(
                                text = "Clear",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = AppFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                items(recentSearches, key = { "recent_$it" }) { historyItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.setSearchQuery(historyItem)
                                viewModel.commitRecentSearch(historyItem)
                            }
                            .padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("search_recent_item"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = historyItem,
                            fontSize = 14.5.sp,
                            fontFamily = AppFontFamily,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.removeRecentSearch(historyItem) },
                            modifier = Modifier.testTag("search_recent_remove")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove $historyItem from history",
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                item(key = "search_empty_prompt") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Type a song, artist, album, or playlist to start searching.",
                            fontSize = 14.sp,
                            fontFamily = AppFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (totalResults == 0) {
            item(key = "search_no_results") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No results found matching \"$trimmedQuery\"",
                        fontSize = 14.sp,
                        fontFamily = AppFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            item(key = "search_result_count") {
                Text(
                    text = "$totalResults ${if (totalResults == 1) "result" else "results"} found",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (filteredArtists.isNotEmpty()) {
                item(key = "section_artists") {
                    SearchSectionHeader(
                        title = "Artists",
                        count = filteredArtists.size
                    )
                }
                items(filteredArtists, key = { "artist_${it.name}" }) { artist ->
                    SearchEntityRow(
                        title = artist.name,
                        subtitle = "${artist.songCount} ${if (artist.songCount == 1) "song" else "songs"}",
                        sampleTrack = artist.sampleTrack,
                        circular = true,
                        isGlass = isGlass,
                        fallbackIcon = Icons.Rounded.Person,
                        onClick = {
                            viewModel.commitRecentSearch(trimmedQuery)
                            viewModel.openArtistDetail(artist.name)
                        }
                    )
                }
            }

            if (filteredAlbums.isNotEmpty()) {
                item(key = "section_albums") {
                    Spacer(modifier = Modifier.height(10.dp))
                    SearchSectionHeader(
                        title = "Albums",
                        count = filteredAlbums.size
                    )
                }
                items(filteredAlbums, key = { "album_${it.name}" }) { album ->
                    SearchEntityRow(
                        title = album.name,
                        subtitle = "${album.artist} · ${album.songCount} ${if (album.songCount == 1) "song" else "songs"}",
                        sampleTrack = album.sampleTrack,
                        circular = false,
                        isGlass = isGlass,
                        fallbackIcon = Icons.Rounded.Album,
                        onClick = {
                            viewModel.commitRecentSearch(trimmedQuery)
                            viewModel.openAlbumDetail(album.name)
                        }
                    )
                }
            }

            if (filteredPlaylists.isNotEmpty()) {
                item(key = "section_playlists") {
                    Spacer(modifier = Modifier.height(10.dp))
                    SearchSectionHeader(
                        title = "Playlists",
                        count = filteredPlaylists.size
                    )
                }
                items(filteredPlaylists, key = { "playlist_${it.id}" }) { playlist ->
                    SearchPlaylistRow(
                        playlist = playlist,
                        isGlass = isGlass,
                        onClick = {
                            viewModel.commitRecentSearch(trimmedQuery)
                            viewModel.openPlaylistDetail(playlist.id)
                        }
                    )
                }
            }

            if (filteredTracks.isNotEmpty()) {
                item(key = "section_songs") {
                    Spacer(modifier = Modifier.height(10.dp))
                    SearchSectionHeader(
                        title = "Songs",
                        count = filteredTracks.size
                    )
                }
                itemsIndexed(filteredTracks, key = { _, track -> track.id }) { index, track ->
                    SmoothTabStaggerEntrance(
                        index = index,
                        triggerKey = "${searchQuery}_${searchFilter}_$tabVisitKey",
                        reducedMotion = settings.reducedMotion
                    ) {
                        TrackItemRow(
                            track = track,
                            isActive = currentTrack?.id == track.id,
                            isPlaying = isPlaying,
                            selectMode = false,
                            isSelected = false,
                            isCircularArtwork = false,
                            contentPadding = PaddingValues(start = 2.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            onTrackClick = {
                                viewModel.commitRecentSearch(trimmedQuery)
                                viewModel.playTracks(filteredTracks, index)
                            },
                            onTrackLongClick = { onOpenTrackMenu(track) },
                            onMenuClick = { onOpenTrackMenu(track) }
                        )
                    }
                }
            }
        }

        item(key = "search_bottom_pad") {
            Spacer(modifier = Modifier.height(140.dp))
        }
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = AppFontFamily,
            color = Color.White
        )
        Text(
            text = count.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = AppFontFamily,
            color = Color.White.copy(alpha = 0.55f)
        )
    }
}

@Composable
private fun SearchEntityRow(
    title: String,
    subtitle: String,
    sampleTrack: TrackEntity,
    circular: Boolean,
    isGlass: Boolean,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isGlass) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.03f))
            .border(
                width = 0.6.dp,
                color = Color.White.copy(alpha = if (isGlass) 0.12f else 0.06f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            ArtworkImage(
                artworkPath = sampleTrack.artworkPath,
                fallbackFilePath = sampleTrack.filePath,
                fallbackContentUri = sampleTrack.contentUri,
                size = 46.dp,
                cornerRadius = if (circular) 23.dp else 12.dp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AppFontFamily,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                fontFamily = AppFontFamily,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SearchPlaylistRow(
    playlist: PlaylistEntity,
    isGlass: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isGlass) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.03f))
            .border(
                width = 0.6.dp,
                color = Color.White.copy(alpha = if (isGlass) 0.12f else 0.06f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = AppFontFamily,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${playlist.trackIds.size} ${if (playlist.trackIds.size == 1) "song" else "songs"}",
                fontSize = 12.5.sp,
                fontFamily = AppFontFamily,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
