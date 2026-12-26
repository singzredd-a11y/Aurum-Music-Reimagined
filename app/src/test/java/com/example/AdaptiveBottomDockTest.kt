package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.data.model.TrackEntity
import com.example.ui.components.AdaptiveBottomDock
import com.example.ui.components.AdaptiveDockScrollController
import com.example.ui.components.MetaballNavGeometry
import com.example.ui.theme.AurumTheme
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
class AdaptiveBottomDockTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTrack = TrackEntity(
        id = "track_1",
        fileName = "midnight_city.mp3",
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        durationMs = 243_000L
    )

    @Test
    fun `scroll controller enforces hysteresis deadzone and smooth bidirectional scrubbing`() {
        val controller = AdaptiveDockScrollController()

        // Small tremor below 10dp hysteresis does not flicker dock
        controller.onScrollDeltaDp(6f, canCollapse = true, isUserInput = true)
        assertEquals(0f, controller.collapseProgress.value, 0.001f)
        assertFalse(controller.isActivelyScrubbing.value)

        // Fling coasting SideEffect while settled at 0f does not start scrubbing
        controller.onScrollDeltaDp(25f, canCollapse = true, isUserInput = false)
        assertEquals(0f, controller.collapseProgress.value, 0.001f)

        // Intentional user scroll breaks deadzone and scrubs proportionally
        controller.onScrollDeltaDp(50f, canCollapse = true, isUserInput = true)
        assertTrue(controller.isActivelyScrubbing.value)
        assertTrue(controller.collapseProgress.value > 0.25f)

        // Mid-drag direction reversal smoothly moves back toward 0f
        val midProgress = controller.collapseProgress.value
        controller.onScrollDeltaDp(-20f, canCollapse = true, isUserInput = true)
        assertTrue(controller.collapseProgress.value < midProgress)

        // Slow release above 0.42 commits cleanly to Collapsed (1f)
        controller.onScrollDeltaDp(60f, canCollapse = true, isUserInput = true)
        controller.onReleaseOrFlingDp(velocityDownDpPerSec = 40f, canCollapse = true)
        assertEquals(1f, controller.collapseProgress.value, 0.001f)
        assertFalse(controller.isActivelyScrubbing.value)

        // Small tremor upward at 1f is absorbed by hysteresis
        controller.onScrollDeltaDp(-5f, canCollapse = true, isUserInput = true)
        assertEquals(1f, controller.collapseProgress.value, 0.001f)

        // Fast upward fling commits immediately back to Expanded (0f)
        controller.onReleaseOrFlingDp(velocityDownDpPerSec = -500f, canCollapse = true)
        assertEquals(0f, controller.collapseProgress.value, 0.001f)
    }

    @Test
    fun `scroll controller resets to expanded when no track is collapsible`() {
        val controller = AdaptiveDockScrollController()
        controller.onReleaseOrFlingDp(velocityDownDpPerSec = 600f, canCollapse = true)
        assertEquals(1f, controller.collapseProgress.value, 0.001f)

        controller.onScrollDeltaDp(10f, canCollapse = false, isUserInput = true)
        assertEquals(0f, controller.collapseProgress.value, 0.001f)
    }

    @Test
    fun `metaball geometry transitions cleanly through stretch, pinch-off, droplet, and exact circular recoil`() {
        val geo = MetaballNavGeometry()
        val widthPx = 1000f
        val heightPx = 162f // 54.dp at 3x density matching mini-player height
        val gapPx = 30f
        val density = 3f
        val radius = heightPx * 0.5f

        // 1. Expanded (0f) and initial micro-jitter (0.01f): Search orb is a 100% exact circle
        for (restP in floatArrayOf(0f, 0.01f)) {
            geo.update(widthPx, heightPx, gapPx, density, restP)
            assertFalse(geo.isSeparated)
            assertTrue(geo.hasSecondaryPath)
            assertEquals(radius, geo.homeCenterX, 0.5f)
            assertEquals(widthPx - radius, geo.searchCenterX, 0.5f)

            val searchBounds = geo.secondaryPath.getBounds()
            assertEquals("Resting Search orb must have exact circular width at p=$restP", heightPx, searchBounds.width, 0.25f)
            assertEquals("Resting Search orb must have exact circular height at p=$restP", heightPx, searchBounds.height, 0.25f)
            assertEquals("Resting Search orb must have no left teardrop pinch at p=$restP", geo.searchCenterX - radius, searchBounds.left, 0.25f)
        }

        // 2. Peak viscoelastic tension before snap-off (~0.36f)
        geo.update(widthPx, heightPx, gapPx, density, 0.36f)
        assertFalse(geo.isSeparated)
        assertTrue("Home should stretch inward under tension", geo.homeCenterX > radius + 10f)
        assertTrue("Search should stretch inward under tension", geo.searchCenterX < widthPx - radius - 10f)

        // 3. Snap-off moment (~0.58f): detached orbs + transient surface-tension droplet
        geo.update(widthPx, heightPx, gapPx, density, 0.58f)
        assertTrue(geo.isSeparated)
        assertTrue(geo.hasSecondaryPath)
        assertTrue("Transient snap droplet should appear briefly right after pinch-off", geo.dropletRadiusPx > 0.5f)

        // 4. Settled Collapsed (0.76f..1f) + spring overshoot: exact 1:1 circles with zero protrusion
        for (settledP in floatArrayOf(0.76f, 1.0f, 1.04f)) {
            geo.update(widthPx, heightPx, gapPx, density, settledP)
            assertTrue(geo.isSeparated)
            assertTrue(geo.hasSecondaryPath)
            assertEquals(0f, geo.dropletRadiusPx, 0.01f)
            assertEquals(radius, geo.homeCenterX, 0.5f)
            assertEquals(widthPx - radius, geo.searchCenterX, 0.5f)

            val homeBounds = geo.primaryPath.getBounds()
            val searchBounds = geo.secondaryPath.getBounds()
            assertEquals("Home orb must be exact circle width at p=$settledP", heightPx, homeBounds.width, 0.5f)
            assertEquals("Home orb must be exact circle height at p=$settledP", heightPx, homeBounds.height, 0.5f)
            assertEquals("Search orb must be exact circle width at p=$settledP", heightPx, searchBounds.width, 0.5f)
            assertEquals("Search orb must be exact circle height at p=$settledP", heightPx, searchBounds.height, 0.5f)
        }

        // Overshoot bounds & early stretch (0.06f) & narrow screens stay finite and valid
        geo.update(widthPx, heightPx, gapPx, density, 0.06f)
        assertFalse(geo.isSeparated)
        geo.update(widthPx, heightPx, gapPx, density, -0.03f)
        assertFalse(geo.isSeparated)
        geo.update(320f * 2f, 54f * 2f, 10f * 2f, 2f, 0.45f)
        assertFalse(geo.isSeparated)
        assertTrue(geo.homeCenterX.isFinite() && geo.searchCenterX.isFinite())
    }

    @Test
    fun `adaptive bottom dock transitions cleanly between expanded and collapsed preserving playback and navigation`() {
        var collapseProgress by mutableFloatStateOf(0f)
        var selectedTab by mutableIntStateOf(0)
        var isPlaying by androidx.compose.runtime.mutableStateOf(true)
        var playPauseClicks = 0
        var nextClicks = 0
        var prevClicks = 0

        // Pause autoAdvance because continuous vinyl artwork rotation while isPlaying=true
        // runs an ongoing animation loop; we step frames deterministically instead.
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AurumTheme {
                AdaptiveBottomDock(
                    collapseProgress = collapseProgress,
                    isActivelyScrolling = false,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    track = sampleTrack,
                    isPlaying = isPlaying,
                    positionMs = 45_000L,
                    durationMs = 243_000L,
                    onTogglePlayPause = {
                        isPlaying = !isPlaying
                        playPauseClicks++
                    },
                    onNext = { nextClicks++ },
                    onPrevious = { prevClicks++ },
                    onOpenPlayer = {},
                    showMiniPlayer = true
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(300L)

        // Expanded (relaxed) state checks: all 4 tabs + Play/Pause & Next visible; Previous button removed
        composeRule.onNodeWithTag("adaptive_mini_player").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_mini_play_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_mini_prev_button").assertDoesNotExist()
        composeRule.onNodeWithTag("adaptive_mini_next_button").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_2").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_3").assertIsDisplayed()

        composeRule.onNodeWithTag("adaptive_mini_next_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(0, prevClicks)
        assertEquals(1, nextClicks)

        // Transition to Collapsed state (1f) and settle spring
        composeRule.runOnUiThread {
            collapseProgress = 1f
        }
        composeRule.mainClock.advanceTimeBy(1200L)

        // Collapsed state checks: Home + Mini-Player (Play/Pause) + Search visible; Prev/Next & Library/Settings hidden
        composeRule.onNodeWithTag("adaptive_mini_player").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_mini_play_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_3").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_mini_prev_button").assertDoesNotExist()
        composeRule.onNodeWithTag("adaptive_mini_next_button").assertDoesNotExist()
        composeRule.onNodeWithTag("adaptive_nav_tab_1").assertDoesNotExist()
        composeRule.onNodeWithTag("adaptive_nav_tab_2").assertDoesNotExist()

        // Interactive playback toggle & Search navigation work while collapsed
        composeRule.onNodeWithTag("adaptive_mini_play_pause_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(1, playPauseClicks)
        assertFalse(isPlaying)

        composeRule.onNodeWithTag("adaptive_nav_tab_3").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        assertEquals(3, selectedTab)

        // Reverse transition back to Expanded (0f): all controls & nav tabs return
        composeRule.runOnUiThread {
            collapseProgress = 0f
        }
        composeRule.mainClock.advanceTimeBy(1200L)

        composeRule.onNodeWithTag("adaptive_mini_prev_button").assertDoesNotExist()
        composeRule.onNodeWithTag("adaptive_mini_next_button").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_1").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_2").assertIsDisplayed()
    }

    @Test
    fun `favorite star button toggles fill and runs wheel-spin animation cleanly`() {
        var isFav by androidx.compose.runtime.mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AurumTheme {
                com.example.ui.components.NowPlayingFavoriteHeartButton(
                    isFavorite = isFav,
                    onToggleFavorite = { isFav = !isFav }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)

        composeRule.onNodeWithContentDescription("Add to favorites").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        assertTrue(isFav)

        composeRule.onNodeWithContentDescription("Remove from favorites").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        assertFalse(isFav)
    }
}
