package com.example.ui.components.screens

import androidx.compose.runtime.Immutable
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity

val SEARCH_FILTERS = listOf("All", "Songs", "Artists", "Albums", "Playlists")

@Immutable
data class ArtistSearchItem(
    val name: String,
    val songCount: Int,
    val sampleTrack: TrackEntity
)

@Immutable
data class AlbumSearchItem(
    val name: String,
    val artist: String,
    val songCount: Int,
    val sampleTrack: TrackEntity
)

/**
 * Pure filtering helpers extracted from [SearchScreen] to keep composition lean
 * and prevent duplicate inline collection pipelines during recomposition.
 */
internal fun filterSearchTracks(
    tracks: List<TrackEntity>,
    normalizedQuery: String,
    filter: String
): List<TrackEntity> {
    if (normalizedQuery.isEmpty() || (filter != "All" && filter != "Songs")) return emptyList()
    return tracks.filter { track ->
        track.title.contains(normalizedQuery, ignoreCase = true) ||
            track.artist.contains(normalizedQuery, ignoreCase = true) ||
            track.album.contains(normalizedQuery, ignoreCase = true) ||
            (track.genre?.contains(normalizedQuery, ignoreCase = true) == true)
    }
}

internal fun filterSearchArtists(
    tracks: List<TrackEntity>,
    normalizedQuery: String,
    filter: String
): List<ArtistSearchItem> {
    if (normalizedQuery.isEmpty() || (filter != "All" && filter != "Artists")) return emptyList()
    return tracks
        .groupBy { it.artist.ifBlank { "Unknown Artist" } }
        .filterKeys { it.contains(normalizedQuery, ignoreCase = true) }
        .map { (name, list) -> ArtistSearchItem(name, list.size, list.first()) }
        .sortedByDescending { it.songCount }
}

internal fun filterSearchAlbums(
    tracks: List<TrackEntity>,
    normalizedQuery: String,
    filter: String
): List<AlbumSearchItem> {
    if (normalizedQuery.isEmpty() || (filter != "All" && filter != "Albums")) return emptyList()
    return tracks
        .groupBy { it.album.ifBlank { "Unknown Album" } }
        .filterKeys { it.contains(normalizedQuery, ignoreCase = true) }
        .map { (name, list) ->
            AlbumSearchItem(
                name = name,
                artist = list.first().artist.ifBlank { "Unknown Artist" },
                songCount = list.size,
                sampleTrack = list.first()
            )
        }
        .sortedByDescending { it.songCount }
}

internal fun filterSearchPlaylists(
    playlists: List<PlaylistEntity>,
    normalizedQuery: String,
    filter: String
): List<PlaylistEntity> {
    if (normalizedQuery.isEmpty() || (filter != "All" && filter != "Playlists")) return emptyList()
    return playlists.filter { it.name.contains(normalizedQuery, ignoreCase = true) }
}

/**
 * Derives up to 8 quick-browse suggestions (top genres followed by top artists)
 * directly from the user's actual local library for 1-tap search discovery.
 */
internal fun extractQuickBrowseSuggestions(tracks: List<TrackEntity>): List<String> {
    if (tracks.isEmpty()) return emptyList()
    val genres = tracks.mapNotNull { it.genre?.trim()?.takeIf { g -> g.length >= 2 } }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key }
        .take(5)
    val artists = tracks.map { it.artist.trim() }
        .filter { it.isNotEmpty() && !it.equals("Unknown Artist", ignoreCase = true) }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key }
        .take((8 - genres.size).coerceAtLeast(2))
    return (genres + artists).distinct().take(8)
}
