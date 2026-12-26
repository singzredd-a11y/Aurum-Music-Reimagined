package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.TrackEntity
import com.example.ui.components.ArtworkLoaderCache
import com.example.ui.components.MiniWaveformVisualizer
import com.example.ui.components.formatMsToTime
import com.example.ui.glass.LiquidGlassMiniPlayer
import com.example.ui.theme.AurumTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PerformanceOptimizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `artwork loader calculates power-of-2 sample size and quantized cache buckets`() {
        assertEquals(16, ArtworkLoaderCache.calculateInSampleSize(3000, 3000, 100, 100))
        assertEquals(4, ArtworkLoaderCache.calculateInSampleSize(1200, 1200, 200, 200))
        assertEquals(1, ArtworkLoaderCache.calculateInSampleSize(180, 180, 200, 200))

        assertEquals(192, ArtworkLoaderCache.resolveTargetPixelBucket(50.dp, density = 3f))
        assertEquals(320, ArtworkLoaderCache.resolveTargetPixelBucket(96.dp, density = 3f))
        assertEquals(512, ArtworkLoaderCache.resolveTargetPixelBucket(Dp.Unspecified, density = 3f))

        assertEquals(
            "/cover/album.jpg@192",
            ArtworkLoaderCache.buildArtworkCacheKey("/cover/album.jpg", 192)
        )

        ArtworkLoaderCache.markMissing("/missing/track.mp3")
        assertTrue(ArtworkLoaderCache.isKnownMissing("/missing/track.mp3"))
        ArtworkLoaderCache.clearMissing("/missing/track.mp3")
        assertFalse(ArtworkLoaderCache.isKnownMissing("/missing/track.mp3"))

        // Tracks sharing a MediaStore ALBUM_ID must NOT share sourceKey / miss cache entries
        val keyA = ArtworkLoaderCache.buildSourceKey(
            artworkPath = "content://media/external/audio/albumart/42",
            fallbackFilePath = "/storage/Music/song_a.mp3",
            fallbackContentUri = "content://media/external/audio/media/101"
        )
        val keyB = ArtworkLoaderCache.buildSourceKey(
            artworkPath = "content://media/external/audio/albumart/42",
            fallbackFilePath = "/storage/Music/song_b.mp3",
            fallbackContentUri = "content://media/external/audio/media/102"
        )
        assertTrue(keyA != keyB)
        ArtworkLoaderCache.markMissing(keyA)
        assertTrue(ArtworkLoaderCache.isKnownMissing(keyA))
        assertFalse(ArtworkLoaderCache.isKnownMissing(keyB))
        ArtworkLoaderCache.clearMissing(keyA)

        assertTrue(ArtworkLoaderCache.isUriScheme("content://media/external/audio/albumart/42"))
        assertTrue(ArtworkLoaderCache.isUriScheme("file:///storage/cover.jpg"))
        assertFalse(ArtworkLoaderCache.isUriScheme("/data/user/0/com.example/files/album_art/cover.jpg"))
    }

    @Test
    fun `formatMsToTime formats edge and typical durations accurately`() {
        assertEquals("0:00", formatMsToTime(-500L))
        assertEquals("0:00", formatMsToTime(0L))
        assertEquals("0:05", formatMsToTime(5_000L))
        assertEquals("1:05", formatMsToTime(65_000L))
        assertEquals("60:05", formatMsToTime(3_605_000L))
    }

    @Test
    fun `waveform visualizer renders cleanly across playing and paused states`() {
        var isPlaying by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MiniWaveformVisualizer(
                isPlaying = isPlaying,
                color = Color.White,
                modifier = Modifier.testTag("perf_waveform")
            )
        }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("perf_waveform").assertIsDisplayed()

        composeRule.runOnUiThread { isPlaying = true }
        composeRule.mainClock.advanceTimeBy(240L)
        composeRule.onNodeWithTag("perf_waveform").assertIsDisplayed()
    }

    @Test
    fun `mini player progress flow updates without forcing parent recomposition`() {
        val positionFlow = MutableStateFlow(12_000L)
        val durationFlow = MutableStateFlow(200_000L)
        var parentCompositions by mutableIntStateOf(0)
        val sampleTrack = TrackEntity(
            id = "t1",
            fileName = "song.flac",
            title = "Optimum Flow",
            artist = "Parky",
            album = "Velocity",
            durationMs = 200_000L
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AurumTheme {
                parentCompositions++
                LiquidGlassMiniPlayer(
                    track = sampleTrack,
                    isPlaying = true,
                    positionMs = 0L,
                    durationMs = 200_000L,
                    onTogglePlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onOpenPlayer = {},
                    positionMsFlow = positionFlow,
                    durationMsFlow = durationFlow
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)
        val initialCount = parentCompositions

        positionFlow.value = 45_000L
        composeRule.mainClock.advanceTimeBy(100L)
        positionFlow.value = 90_000L
        composeRule.mainClock.advanceTimeBy(100L)

        assertEquals(initialCount, parentCompositions)
    }
}
