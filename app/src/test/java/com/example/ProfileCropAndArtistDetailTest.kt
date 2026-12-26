package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.model.TrackEntity
import com.example.ui.components.buildAvatarCropMatrix
import com.example.ui.components.screens.ArtistDetailScreen
import com.example.ui.components.screens.ArtistSortMode
import com.example.ui.components.screens.buildArtistDiscography
import com.example.ui.components.screens.sortArtistTracks
import com.example.ui.theme.AurumTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ProfileCropAndArtistDetailTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `avatar crop matrix maps preview circle and 720px output circle identically across zoom pan and rotation`() {
        val scenarios = listOf(
            // (srcW, srcH, previewDiameter, scale, panX, panY, rot)
            floatArrayOf(2400f, 1200f, 846f, 1.0f, 0f, 0f, 0f),
            floatArrayOf(2400f, 1200f, 846f, 1.85f, 92f, -48f, 90f),
            floatArrayOf(1080f, 2400f, 760f, 0.65f, -64f, 110f, 180f),
            floatArrayOf(1600f, 1600f, 858f, 2.75f, 45f, 75f, 270f)
        )
        val probePoints = floatArrayOf(
            1200f, 600f,
            300f, 250f,
            950f, 1100f
        )

        for (s in scenarios) {
            val srcW = s[0]
            val srcH = s[1]
            val previewDiameter = s[2]
            val scale = s[3]
            val panX = s[4]
            val panY = s[5]
            val rot = s[6]

            val previewCx = 450f
            val previewCy = 450f
            val previewRadius = previewDiameter * 0.5f

            val outputSize = 720f
            val outCx = outputSize * 0.5f
            val outCy = outputSize * 0.5f
            val outRadius = outputSize * 0.5f

            val previewMatrix = buildAvatarCropMatrix(
                srcWidth = srcW,
                srcHeight = srcH,
                circleDiameterPx = previewDiameter,
                outputSizePx = previewDiameter,
                targetCenterX = previewCx,
                targetCenterY = previewCy,
                scale = scale,
                panOffsetX = panX,
                panOffsetY = panY,
                rotationAngle = rot
            )

            val outputMatrix = buildAvatarCropMatrix(
                srcWidth = srcW,
                srcHeight = srcH,
                circleDiameterPx = previewDiameter,
                outputSizePx = outputSize,
                targetCenterX = outCx,
                targetCenterY = outCy,
                scale = scale,
                panOffsetX = panX,
                panOffsetY = panY,
                rotationAngle = rot
            )

            val pOut = probePoints.copyOf()
            val oOut = probePoints.copyOf()
            previewMatrix.mapPoints(pOut)
            outputMatrix.mapPoints(oOut)

            for (i in 0 until probePoints.size / 2) {
                val uPrev = (pOut[i * 2] - previewCx) / previewRadius
                val vPrev = (pOut[i * 2 + 1] - previewCy) / previewRadius
                val uSave = (oOut[i * 2] - outCx) / outRadius
                val vSave = (oOut[i * 2 + 1] - outCy) / outRadius

                assertEquals("Normalized X must match between preview and cropped PNG", uPrev, uSave, 0.001f)
                assertEquals("Normalized Y must match between preview and cropped PNG", vPrev, vSave, 0.001f)
            }
        }
    }

    @Test
    fun `artist discography groups albums cleanly and sorts tracks by title album and duration`() {
        val tracks = listOf(
            TrackEntity(id = "1", fileName = "1.mp3", title = "Zephyr", artist = "Luna", album = "Afterglow", durationMs = 190_000L),
            TrackEntity(id = "2", fileName = "2.mp3", title = "Aurora", artist = "Luna", album = "Cosmos", durationMs = 280_000L),
            TrackEntity(id = "3", fileName = "3.mp3", title = "Starfall", artist = "Luna", album = "Afterglow", durationMs = 215_000L)
        )

        val albums = buildArtistDiscography(tracks)
        assertEquals(2, albums.size)
        assertEquals("Afterglow", albums[0].displayName)
        assertEquals(2, albums[0].tracks.size)
        assertEquals("Cosmos", albums[1].displayName)

        assertEquals(listOf("2", "3", "1"), sortArtistTracks(tracks, ArtistSortMode.TITLE).map { it.id })
        assertEquals(listOf("3", "1", "2"), sortArtistTracks(tracks, ArtistSortMode.ALBUM).map { it.id })
        assertEquals(listOf("2", "3", "1"), sortArtistTracks(tracks, ArtistSortMode.DURATION).map { it.id })
    }

    @Test
    fun `artist detail screen renders hero discography tracks and interactive actions`() {
        val sampleTracks = listOf(
            TrackEntity(id = "t1", fileName = "1.flac", title = "Midnight Echo", artist = "Aether", album = "Nocturne", durationMs = 200_000L),
            TrackEntity(id = "t2", fileName = "2.flac", title = "Solar Drift", artist = "Aether", album = "Solstice", durationMs = 240_000L),
            TrackEntity(id = "t3", fileName = "3.flac", title = "Dawn Chorus", artist = "Aether", album = "Nocturne", durationMs = 180_000L),
            TrackEntity(id = "other", fileName = "4.flac", title = "Unrelated", artist = "Someone Else", album = "Other", durationMs = 150_000L)
        )

        var playedFirstTitle: String? = null
        var openedAlbum: String? = null
        var backPressed = false
        var activeTrack by mutableStateOf<TrackEntity?>(null)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme {
                ArtistDetailScreen(
                    artistName = "Aether",
                    tracks = sampleTracks,
                    currentTrack = activeTrack,
                    isPlaying = activeTrack != null,
                    onBack = { backPressed = true },
                    onPlayTracks = { list, idx ->
                        playedFirstTitle = list[idx].title
                        activeTrack = list[idx]
                    },
                    onTogglePlayPause = {},
                    onOpenAlbum = { openedAlbum = it },
                    onOpenTrackMenu = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(800L)

        composeRule.onNodeWithTag("artist_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("artist_detail_title").assertIsDisplayed()
        composeRule.onNodeWithText("Aether").assertIsDisplayed()
        composeRule.onNodeWithTag("artist_detail_stats").assertIsDisplayed()

        // Tap Play triggers playback cleanly
        composeRule.onNodeWithTag("artist_detail_play_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(180L)
        assertTrue(playedFirstTitle != null)

        // Discography Albums carousel is visible on phone viewport (or after controlled scroll)
        composeRule.onNodeWithTag("artist_detail_screen").performTouchInput {
            swipeUp(startY = centerY + 120f, endY = centerY - 120f, durationMillis = 500L)
        }
        composeRule.mainClock.advanceTimeBy(350L)

        composeRule.onNodeWithTag("artist_detail_albums_row").assertIsDisplayed()
        composeRule.onNodeWithTag("artist_detail_album_card_0").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(80L)
        assertEquals("Nocturne", openedAlbum)

        composeRule.onNodeWithTag("artist_detail_screen").performTouchInput {
            swipeUp(startY = bottom * 0.85f, endY = top + height * 0.25f, durationMillis = 500L)
        }
        composeRule.mainClock.advanceTimeBy(350L)

        composeRule.onNodeWithTag("artist_detail_sort_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(260L)
        composeRule.onNodeWithText("Album").assertIsDisplayed()

        // Back orb dismisses detail
        composeRule.onNodeWithTag("artist_detail_back_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(80L)
        assertTrue(backPressed)
    }
}
