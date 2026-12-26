package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.model.TrackEntity
import com.example.ui.components.NowPlayingFavoriteHeartButton
import com.example.ui.components.RecentlyAddedCarousel
import com.example.ui.components.computeCarouselCardTransform
import com.example.ui.components.computeStarWheelSpinTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeCarouselAndFavoriteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `carousel transforms stack trailing cards and squeeze viewport edges smoothly`() {
        val cardWidthPx = 600f

        val front = computeCarouselCardTransform(pageOffset = 0f, cardWidthPx = cardWidthPx)
        assertEquals(1f, front.scaleX, 0.001f)
        assertEquals(1f, front.scaleY, 0.001f)
        assertEquals(1f, front.alpha, 0.001f)
        assertEquals(100f, front.zIndex, 0.001f)

        // Left viewport squeeze-out
        val midLeft = computeCarouselCardTransform(pageOffset = 0.5f, cardWidthPx = cardWidthPx)
        val fullLeft = computeCarouselCardTransform(pageOffset = 1.0f, cardWidthPx = cardWidthPx)
        assertTrue(midLeft.scaleX in 0.68f..0.99f)
        assertTrue(fullLeft.scaleX < midLeft.scaleX)
        assertTrue(fullLeft.scaleY < midLeft.scaleY)
        assertTrue(fullLeft.alpha < midLeft.alpha)

        // Trailing stacked deck depth + right edge squeeze
        val stack1 = computeCarouselCardTransform(pageOffset = -1.0f, cardWidthPx = cardWidthPx)
        val stack2 = computeCarouselCardTransform(pageOffset = -2.0f, cardWidthPx = cardWidthPx)
        val rightSqueeze = computeCarouselCardTransform(pageOffset = -2.6f, cardWidthPx = cardWidthPx)

        assertTrue(stack1.scaleX < front.scaleX && stack1.zIndex < front.zIndex)
        assertTrue(stack2.scaleX < stack1.scaleX && stack2.zIndex < stack1.zIndex)
        assertTrue(stack2.alpha >= 0.85f && stack2.scaleX >= 0.78f)
        assertTrue(rightSqueeze.scaleX < stack2.scaleX && rightSqueeze.alpha < stack2.alpha)
    }

    @Test
    fun `star wheel spin rotates clockwise on add and anticlockwise on remove`() {
        val cwTarget = computeStarWheelSpinTarget(currentAngle = 0f, willBeFavorite = true)
        assertEquals(360f, cwTarget, 0.001f)

        val ccwTarget = computeStarWheelSpinTarget(currentAngle = 360f, willBeFavorite = false)
        assertEquals(0f, ccwTarget, 0.001f)

        // Mid-spin reversal always guarantees >= 180° smooth completion in intended direction
        val midCcw = computeStarWheelSpinTarget(currentAngle = 110f, willBeFavorite = false)
        assertTrue(midCcw <= 110f - 180f)
    }

    @Test
    fun `favorite button separates orb container and independent spinning star layer`() {
        var favorite = false
        composeRule.setContent {
            NowPlayingFavoriteHeartButton(
                isFavorite = favorite,
                onToggleFavorite = { favorite = !favorite },
                activeColor = Color(0xFF42A5F5)
            )
        }

        composeRule.onNodeWithTag("favorite_orb_container", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("favorite_star_icon", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("favorite_orb_container", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        assertTrue(favorite)
    }

    @Test
    fun `recently added carousel renders at least three stacked cards in viewport, animates waveform while playing, and triggers track selection`() {
        val sampleTracks = listOf(
            TrackEntity(id = "1", fileName = "1.flac", title = "Midnight Echoes", artist = "Aura", album = "Night", durationMs = 180_000L, filePath = "/music/1.flac"),
            TrackEntity(id = "2", fileName = "2.flac", title = "Velvet Skyline", artist = "Nova", album = "Dusk", durationMs = 205_000L, filePath = "/music/2.flac"),
            TrackEntity(id = "3", fileName = "3.flac", title = "Glass Horizon", artist = "Pulse", album = "Dawn", durationMs = 192_000L, filePath = "/music/3.flac"),
            TrackEntity(id = "4", fileName = "4.flac", title = "Solar Drift", artist = "Echo", album = "Noon", durationMs = 214_000L, filePath = "/music/4.flac")
        )
        var clickedIndex = -1
        var isPlaying by mutableStateOf(true)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            RecentlyAddedCarousel(
                tracks = sampleTracks,
                currentTrackId = "1",
                isPlaying = isPlaying,
                accentColor = Color(0xFF80D8FF),
                onTrackClick = { _, index -> clickedIndex = index }
            )
        }
        composeRule.mainClock.advanceTimeBy(160L)

        composeRule.onNodeWithTag("recently_added_carousel").assertIsDisplayed()
        composeRule.onNodeWithTag("recently_added_card_0").assertIsDisplayed()
        composeRule.onNodeWithTag("recently_added_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("recently_added_card_2").assertIsDisplayed()
        composeRule.onNodeWithTag("recently_added_waveform_0", useUnmergedTree = true).assertIsDisplayed()

        // Pausing hides the animated waveform badge
        composeRule.runOnUiThread { isPlaying = false }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.onNodeWithTag("recently_added_waveform_0", useUnmergedTree = true).assertDoesNotExist()

        composeRule.onNodeWithTag("recently_added_card_0").performClick()
        composeRule.mainClock.advanceTimeBy(60L)
        assertEquals(0, clickedIndex)
    }
}
