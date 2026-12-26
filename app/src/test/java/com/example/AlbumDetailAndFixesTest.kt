package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.model.TrackEntity
import com.example.ui.components.TrackItemRow
import com.example.ui.components.resolveTrackRowSubtitleColor
import com.example.ui.components.resolveTrackRowTitleColor
import com.example.ui.components.screens.AlbumDetailScreen
import com.example.ui.components.screens.AlbumSortMode
import com.example.ui.components.screens.filterAlbumTracks
import com.example.ui.components.screens.sortAlbumTracks
import com.example.ui.theme.AppBackgroundStyle
import com.example.ui.theme.AurumTheme
import com.example.ui.theme.ExtractedColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlbumDetailAndFixesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `inactive song rows keep neutral text color even when bright artwork produces colored theme tokens`() {
        val brightArtPalette = ExtractedColors(
            primary = Color(0xFF00C2A8),
            secondary = Color(0xFF10302E),
            background = Color(0xFFEAF7F5),
            surface = Color(0xFFDDF0ED),
            card = Color(0xFFCCE8E4),
            navigationBar = Color(0xFF12302D),
            miniPlayer = Color(0xFF173D39),
            button = Color(0xFF00C2A8),
            textPrimary = Color(0xFFFF00AA),
            textSecondary = Color(0xFF00E5FF),
            accent = Color(0xFF5CE1E6),
            isDark = false,
            isCloseToWhite = true
        )

        val inactiveTitleColor = resolveTrackRowTitleColor(
            isActive = false,
            cachedColors = brightArtPalette,
            fallbackAccent = Color(0xFF00C2A8)
        )
        val inactiveSubtitleColor = resolveTrackRowSubtitleColor(isActive = false)

        assertEquals(Color(0xFFF8FAFC), inactiveTitleColor)
        assertEquals(Color(0xFF94A3B8), inactiveSubtitleColor)

        val activeTitleColor = resolveTrackRowTitleColor(
            isActive = true,
            cachedColors = brightArtPalette,
            fallbackAccent = Color(0xFFFF2A55)
        )
        assertEquals(brightArtPalette.primary, activeTitleColor)
        assertNotEquals(Color(0xFFF8FAFC), activeTitleColor)

        var observedOnSurface: Color? = null
        var observedOnSurfaceVariant: Color? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme(
                themeMode = "light",
                dynamicColor = true,
                extractedColors = brightArtPalette
            ) {
                observedOnSurface = MaterialTheme.colorScheme.onSurface
                observedOnSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

                TrackItemRow(
                    track = TrackEntity(
                        id = "inactive_1",
                        fileName = "song.mp3",
                        title = "Quiet Horizon",
                        artist = "Nova",
                        album = "Skylines",
                        durationMs = 195_000L
                    ),
                    isActive = false,
                    isPlaying = false,
                    selectMode = false,
                    isSelected = false,
                    onTrackClick = {},
                    onTrackLongClick = {},
                    onMenuClick = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(350L)

        assertEquals(Color(0xFFF8FAFC), observedOnSurface)
        assertEquals(Color(0xFF94A3B8), observedOnSurfaceVariant)
        composeRule.onNodeWithText("Quiet Horizon").assertIsDisplayed()
    }

    @Test
    fun `charcoal and deep brown background styles are registered and drive theme background`() {
        val ids = AppBackgroundStyle.entries.map { it.id }
        assertTrue(ids.contains("charcoal"))
        assertTrue(ids.contains("deep_brown"))
        assertEquals(AppBackgroundStyle.CHARCOAL, AppBackgroundStyle.fromId("charcoal"))
        assertEquals("Charcoal", AppBackgroundStyle.CHARCOAL.displayName)
        assertEquals(AppBackgroundStyle.DEEP_BROWN, AppBackgroundStyle.fromId("deep_brown"))
        assertEquals("Deep Brown", AppBackgroundStyle.DEEP_BROWN.displayName)

        var charcoalBg: Color? = null
        var brownBg: Color? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme(appBackgroundStyle = "charcoal") {
                charcoalBg = MaterialTheme.colorScheme.background
            }
            AurumTheme(appBackgroundStyle = "deep_brown") {
                brownBg = MaterialTheme.colorScheme.background
            }
        }
        composeRule.mainClock.advanceTimeBy(120L)

        assertEquals(AppBackgroundStyle.CHARCOAL.backgroundColor, charcoalBg)
        assertEquals(AppBackgroundStyle.DEEP_BROWN.backgroundColor, brownBg)
    }

    @Test
    fun `build version name matches 2_0`() {
        assertEquals("2.0", BuildConfig.VERSION_NAME)
    }

    @Test
    fun `album track filter and sort helper functions work accurately`() {
        val tracks = listOf(
            TrackEntity(id = "a1", fileName = "1.mp3", title = "Velvet Sky", artist = "Kairo", album = "Afterglow", durationMs = 180_000L, addedAt = 100L),
            TrackEntity(id = "a2", fileName = "2.mp3", title = "Amber Glow", artist = "Kairo", album = "Afterglow", durationMs = 260_000L, addedAt = 300L),
            TrackEntity(id = "a3", fileName = "3.mp3", title = "Midnight Rain", artist = "Kairo", album = "Afterglow", durationMs = 210_000L, addedAt = 200L),
            TrackEntity(id = "b1", fileName = "4.mp3", title = "Other Track", artist = "Other", album = "Different", durationMs = 120_000L, addedAt = 500L)
        )

        val filtered = filterAlbumTracks("afterglow", tracks)
        assertEquals(3, filtered.size)
        assertEquals(listOf("a2", "a3", "a1"), sortAlbumTracks(filtered, AlbumSortMode.TITLE).map { it.id })
        assertEquals(listOf("a2", "a3", "a1"), sortAlbumTracks(filtered, AlbumSortMode.DURATION).map { it.id })
        assertEquals(listOf("a2", "a3", "a1"), sortAlbumTracks(filtered, AlbumSortMode.RECENT).map { it.id })

        val tieBreakTracks = listOf(
            TrackEntity(id = "t1", fileName = "1.mp3", title = "Zeta", artist = "Kairo", album = "Afterglow", durationMs = 180_000L, addedAt = 100L),
            TrackEntity(id = "t2", fileName = "2.mp3", title = "Alpha", artist = "Kairo", album = "Afterglow", durationMs = 240_000L, addedAt = 50L),
            TrackEntity(id = "t3", fileName = "3.mp3", title = "Beta", artist = "Kairo", album = "Afterglow", durationMs = 200_000L, addedAt = 300L)
        )
        assertEquals(listOf("t2", "t3", "t1"), sortAlbumTracks(tieBreakTracks, AlbumSortMode.TITLE).map { it.id })
        assertEquals(listOf("t2", "t3", "t1"), sortAlbumTracks(tieBreakTracks, AlbumSortMode.DURATION).map { it.id })
        assertEquals(listOf("t3", "t1", "t2"), sortAlbumTracks(tieBreakTracks, AlbumSortMode.RECENT).map { it.id })
    }

    @Test
    fun `album detail screen renders hero artist link tracks sort toggle and navigation actions`() {
        val sampleTracks = listOf(
            TrackEntity(id = "t1", fileName = "1.flac", title = "Golden Hour", artist = "Aether", album = "Nocturne", durationMs = 210_000L, year = "2025"),
            TrackEntity(id = "t2", fileName = "2.flac", title = "Blue Mirage", artist = "Aether", album = "Nocturne", durationMs = 245_000L, year = "2025"),
            TrackEntity(id = "t3", fileName = "3.flac", title = "Starlight", artist = "Aether", album = "Nocturne", durationMs = 190_000L, year = "2025"),
            TrackEntity(id = "other", fileName = "4.flac", title = "Elsewhere", artist = "Boreal", album = "Solstice", durationMs = 150_000L)
        )

        var playedTrackId: String? = null
        var openedArtist: String? = null
        var backPressed = false
        var activeTrack by mutableStateOf<TrackEntity?>(null)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme {
                AlbumDetailScreen(
                    albumName = "Nocturne",
                    tracks = sampleTracks,
                    currentTrack = activeTrack,
                    isPlaying = activeTrack != null,
                    onBack = { backPressed = true },
                    onPlayTracks = { list, idx ->
                        playedTrackId = list[idx].id
                        activeTrack = list[idx]
                    },
                    onTogglePlayPause = {},
                    onOpenArtist = { openedArtist = it },
                    onOpenTrackMenu = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(800L)

        composeRule.onNodeWithTag("album_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("album_detail_title").assertIsDisplayed()
        composeRule.onNodeWithText("Nocturne").assertIsDisplayed()
        composeRule.onNodeWithTag("album_detail_stats").assertIsDisplayed()

        // Tap artist pill navigates to Artist Detail
        composeRule.onNodeWithTag("album_detail_artist_chip").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(80L)
        assertEquals("Aether", openedArtist)

        // Tap Play button starts album playback
        composeRule.onNodeWithTag("album_detail_play_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(180L)
        assertTrue(playedTrackId != null)

        // Swipe up cleanly without performScrollTo() to inspect tracklist and sort pill
        composeRule.onNodeWithTag("album_detail_screen").performTouchInput {
            swipeUp(startY = centerY + 140f, endY = centerY - 160f, durationMillis = 120L)
        }
        composeRule.mainClock.advanceTimeBy(350L)

        composeRule.onNodeWithTag("album_detail_sort_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(260L)
        composeRule.onNodeWithText("Duration").assertIsDisplayed()

        composeRule.onNodeWithTag("album_detail_track_t1").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(120L)
        assertEquals("t1", playedTrackId)

        // Back button closes Album Detail
        composeRule.onNodeWithTag("album_detail_back_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(80L)
        assertTrue(backPressed)
    }
}
