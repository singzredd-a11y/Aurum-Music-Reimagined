package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.ui.components.TagEditorDialog
import com.example.ui.components.screens.ModernEmptyPlaylistsCard
import com.example.ui.components.screens.ModernFavoritesSpotlightCard
import com.example.ui.components.screens.ModernPlaylistGridCard
import com.example.ui.components.screens.ModernPlaylistsSectionHeader
import com.example.ui.components.screens.PlaylistDetailScreen
import com.example.ui.components.screens.PlaylistSortMode
import com.example.ui.components.screens.resolvePlaylistTracks
import com.example.ui.components.screens.sortPlaylistTracks
import com.example.ui.theme.AurumTheme
import com.example.ui.theme.ExtractedColors
import com.example.util.TrackSorter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SortingPlaylistsAndCropTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `track sorter date added ascending and descending are strict deterministic inversions`() {
        val oldest = TrackEntity(
            id = "mediastore-101",
            fileName = "01_oldest.mp3",
            filePath = "/music/01_oldest.mp3",
            title = "Sunrise",
            artist = "A",
            album = "Al",
            durationMs = 180_000L,
            addedAt = 1_700_000_000_000L
        )
        val sameSecOlderId = TrackEntity(
            id = "mediastore-204",
            fileName = "02_same_sec.mp3",
            filePath = "/music/02_same_sec.mp3",
            title = "Zebra",
            artist = "B",
            album = "Al",
            durationMs = 200_000L,
            addedAt = 1_700_005_000_000L
        )
        val sameSecNewerId = TrackEntity(
            id = "mediastore-209",
            fileName = "03_same_sec_newer.mp3",
            filePath = "/music/03_same_sec_newer.mp3",
            title = "Alpha",
            artist = "C",
            album = "Al",
            durationMs = 220_000L,
            addedAt = 1_700_005_000_000L
        )
        val newest = TrackEntity(
            id = "mediastore-512",
            fileName = "04_newest.mp3",
            filePath = "/music/04_newest.mp3",
            title = "Echo",
            artist = "D",
            album = "Al",
            durationMs = 240_000L,
            addedAt = 1_700_010_000_000L
        )

        val shuffled = listOf(sameSecNewerId, oldest, newest, sameSecOlderId)

        val ascIds = TrackSorter.sortTracks(shuffled, sortKey = "added", sortAsc = true).map { it.id }
        val descIds = TrackSorter.sortTracks(shuffled, sortKey = "added", sortAsc = false).map { it.id }

        assertEquals(
            listOf("mediastore-101", "mediastore-204", "mediastore-209", "mediastore-512"),
            ascIds
        )
        assertEquals(ascIds.reversed(), descIds)
    }

    @Test
    fun `mediastore timestamp normalization converts seconds to milliseconds consistently`() {
        val fromSeconds = TrackSorter.normalizeMediaStoreTimestampMs(
            dateAddedRaw = 1_700_123_456L,
            dateModifiedRaw = 0L,
            fileLastModifiedMs = null,
            fallbackMs = 999L
        )
        assertEquals(1_700_123_456_000L, fromSeconds)

        val fromModifiedWhenAddedZero = TrackSorter.normalizeMediaStoreTimestampMs(
            dateAddedRaw = 0L,
            dateModifiedRaw = 1_699_000_000L,
            fileLastModifiedMs = null,
            fallbackMs = 999L
        )
        assertEquals(1_699_000_000_000L, fromModifiedWhenAddedZero)

        val alreadyMillis = TrackSorter.normalizeMediaStoreTimestampMs(
            dateAddedRaw = 1_700_123_456_789L,
            dateModifiedRaw = 0L,
            fileLastModifiedMs = null,
            fallbackMs = 999L
        )
        assertEquals(1_700_123_456_789L, alreadyMillis)

        val fallback = TrackSorter.normalizeMediaStoreTimestampMs(
            dateAddedRaw = 0L,
            dateModifiedRaw = 0L,
            fileLastModifiedMs = null,
            fallbackMs = 42_000L
        )
        assertEquals(42_000L, fallback)

        // Reject bogus future and pre-2000 timestamps when maxValidMs is specified
        val maxValid = 1_800_000_000_000L
        val sanitized = TrackSorter.normalizeMediaStoreTimestampMs(
            dateAddedRaw = 2_500_000_000L, // year 2049 (> maxValid)
            dateModifiedRaw = 1_750_000_000L, // valid seconds
            fileLastModifiedMs = null,
            fallbackMs = 0L,
            maxValidMs = maxValid
        )
        assertEquals(1_750_000_000_000L, sanitized)

        // Mixed units already stored in DB still sort strictly monotonically and invert cleanly
        val unknownDate = TrackEntity(id = "mediastore-1", fileName = "u.mp3", title = "Unknown", artist = "A", album = "Al", durationMs = 100L, addedAt = 0L)
        val storedSeconds = TrackEntity(id = "mediastore-2", fileName = "s.mp3", title = "Sec", artist = "A", album = "Al", durationMs = 100L, addedAt = 1_700_000_000L)
        val storedMillisNewer = TrackEntity(id = "mediastore-3", fileName = "m.mp3", title = "Ms", artist = "A", album = "Al", durationMs = 100L, addedAt = 1_720_000_000_000L)
        val storedMicrosNewest = TrackEntity(id = "mediastore-4", fileName = "u2.mp3", title = "Micro", artist = "A", album = "Al", durationMs = 100L, addedAt = 1_740_000_000_000_000L)

        val mixed = listOf(storedMillisNewer, unknownDate, storedMicrosNewest, storedSeconds)
        val ascMixed = TrackSorter.sortTracks(mixed, "added", true).map { it.id }
        val descMixed = TrackSorter.sortTracks(mixed, "added", false).map { it.id }
        assertEquals(listOf("mediastore-1", "mediastore-2", "mediastore-3", "mediastore-4"), ascMixed)
        assertEquals(ascMixed.reversed(), descMixed)
    }

    @Test
    fun `playlist helpers resolve tracks in curated order and sort cleanly`() {
        val t1 = TrackEntity(id = "t1", fileName = "1.mp3", title = "Vesper", artist = "Aria", album = "Night", durationMs = 150_000L, addedAt = 100L, isFavorite = true)
        val t2 = TrackEntity(id = "t2", fileName = "2.mp3", title = "Amber", artist = "Kairo", album = "Dawn", durationMs = 260_000L, addedAt = 300L, isFavorite = false)
        val t3 = TrackEntity(id = "t3", fileName = "3.mp3", title = "Mirage", artist = "Boreal", album = "Mist", durationMs = 200_000L, addedAt = 200L, isFavorite = true)
        val playlist = PlaylistEntity(id = "pl_1", name = "Late Drive", trackIdsJson = "[\"t3\",\"t1\",\"t2\"]")

        val favResolved = resolvePlaylistTracks("favorites", listOf(t1, t2, t3), listOf(playlist))
        assertEquals(listOf("t3", "t1"), favResolved.map { it.id })

        val customResolved = resolvePlaylistTracks("pl_1", listOf(t1, t2, t3), listOf(playlist))
        assertEquals(listOf("t3", "t1", "t2"), customResolved.map { it.id })
        assertEquals(listOf("t3", "t1", "t2"), sortPlaylistTracks(customResolved, PlaylistSortMode.CURATED).map { it.id })
        assertEquals(listOf("t2", "t3", "t1"), sortPlaylistTracks(customResolved, PlaylistSortMode.TITLE).map { it.id })
        assertEquals(listOf("t2", "t3", "t1"), sortPlaylistTracks(customResolved, PlaylistSortMode.DURATION).map { it.id })
        assertEquals(listOf("t2", "t3", "t1"), sortPlaylistTracks(customResolved, PlaylistSortMode.RECENT).map { it.id })
    }

    @Test
    fun `modern playlist detail screen renders hero actions sort toggle and track clicks`() {
        val tracks = listOf(
            TrackEntity(id = "p1", fileName = "1.mp3", title = "Neon Skyline", artist = "Luna", album = "Drift", durationMs = 195_000L, addedAt = 10L),
            TrackEntity(id = "p2", fileName = "2.mp3", title = "Velvet Tide", artist = "Sol", album = "Drift", durationMs = 225_000L, addedAt = 20L),
            TrackEntity(id = "p3", fileName = "3.mp3", title = "Glass Harbor", artist = "Koi", album = "Drift", durationMs = 180_000L, addedAt = 30L)
        )
        val playlist = PlaylistEntity(id = "pl_night", name = "Midnight Focus", trackIdsJson = "[\"p1\",\"p2\",\"p3\"]")

        var playedTrackId: String? = null
        var backPressed = false

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme {
                PlaylistDetailScreen(
                    playlistId = "pl_night",
                    tracks = tracks,
                    playlists = listOf(playlist),
                    currentTrack = null,
                    isPlaying = false,
                    onBack = { backPressed = true },
                    onPlayTracks = { list, idx -> playedTrackId = list[idx].id },
                    onTogglePlayPause = {},
                    onOpenTrackMenu = {},
                    onOpenPlaylistMenu = {},
                    onAddSongsToPlaylist = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(800L)

        composeRule.onNodeWithTag("playlist_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_detail_title").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight Focus").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_detail_stats").assertIsDisplayed()

        composeRule.onNodeWithTag("playlist_detail_play_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(120L)
        assertEquals("p1", playedTrackId)

        composeRule.onNodeWithTag("playlist_detail_screen").performTouchInput {
            swipeUp(startY = centerY + 140f, endY = centerY - 160f, durationMillis = 120L)
        }
        composeRule.mainClock.advanceTimeBy(350L)

        composeRule.onNodeWithTag("playlist_detail_sort_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(260L)
        composeRule.onNodeWithText("Title").assertIsDisplayed()

        composeRule.onNodeWithTag("playlist_detail_track_p2").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(120L)
        assertEquals("p2", playedTrackId)

        composeRule.onNodeWithTag("playlist_detail_back_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(80L)
        assertTrue(backPressed)
    }

    @Test
    fun `modern playlists tab cards render and handle actions`() {
        val t1 = TrackEntity(id = "f1", fileName = "1.mp3", title = "One", artist = "A", album = "X", durationMs = 180_000L, isFavorite = true)
        val pl = PlaylistEntity(id = "mix1", name = "Synth Mix", trackIdsJson = "[\"f1\"]")
        val palette = ExtractedColors(
            primary = Color(0xFF38BDF8),
            secondary = Color(0xFF0F172A),
            accent = Color(0xFF7DD3FC)
        )

        var openedFav = false
        var openedNew = false
        var openedGridPlaylist = false
        var quickPlayedGridPlaylist = false

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme {
                androidx.compose.foundation.layout.Column {
                    ModernFavoritesSpotlightCard(
                        favorites = listOf(t1),
                        onOpenFavorites = { openedFav = true },
                        onPlayFavorites = {}
                    )
                    ModernPlaylistsSectionHeader(
                        playlistCount = 1,
                        accentColor = palette.primary,
                        lightAccent = palette.lightAccent,
                        onCreateNew = { openedNew = true }
                    )
                    androidx.compose.foundation.layout.Row {
                        ModernPlaylistGridCard(
                            playlist = pl,
                            playlistTracks = listOf(t1),
                            palette = palette,
                            onOpenPlaylist = { openedGridPlaylist = true },
                            onPlayPlaylist = { quickPlayedGridPlaylist = true },
                            onOpenMenu = {},
                            modifier = androidx.compose.ui.Modifier.weight(1f)
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.ui.Modifier.weight(1f))
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(400L)

        composeRule.onNodeWithTag("playlists_favorites_card").assertIsDisplayed().performClick()
        assertTrue(openedFav)

        composeRule.onNodeWithTag("playlists_new_button").assertIsDisplayed().performClick()
        assertTrue(openedNew)

        composeRule.onNodeWithTag("playlist_quick_play_mix1").assertIsDisplayed().performClick()
        assertTrue(quickPlayedGridPlaylist)

        composeRule.onNodeWithTag("playlist_card_mix1").assertIsDisplayed().performClick()
        assertTrue(openedGridPlaylist)
    }

    @Test
    fun `modern empty playlists card renders and invokes create callback`() {
        val palette = ExtractedColors(
            primary = Color(0xFF38BDF8),
            secondary = Color(0xFF0F172A),
            accent = Color(0xFF7DD3FC)
        )
        var emptyCreateClicked = false

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme {
                ModernEmptyPlaylistsCard(
                    accentColor = palette.primary,
                    lightAccent = palette.lightAccent,
                    onCreateNew = { emptyCreateClicked = true }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(250L)

        composeRule.onNodeWithTag("playlists_empty_card").assertIsDisplayed()
        composeRule.onNodeWithText("Create Playlist").assertIsDisplayed().performClick()
        assertTrue(emptyCreateClicked)
    }

    @Test
    fun `expanded tag editor dialog renders full width fields and actions`() {
        val track = TrackEntity(
            id = "tag_1",
            fileName = "song.mp3",
            title = "Astral Drift",
            artist = "Vega",
            album = "Orbit",
            durationMs = 210_000L
        )
        var dismissed = false

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme {
                TagEditorDialog(
                    track = track,
                    onDismiss = { dismissed = true },
                    onSave = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(250L)

        composeRule.onNodeWithText("Edit Track Tags & Artwork").assertIsDisplayed()
        composeRule.onNodeWithText("Pick Art").assertIsDisplayed()
        composeRule.onNodeWithText("Online Fetch").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }
}
