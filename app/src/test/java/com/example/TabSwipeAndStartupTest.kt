package com.example

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.MusicRepository
import com.example.ui.components.TabSwipeHost
import com.example.ui.components.computeTabDragParallaxOffset
import com.example.ui.components.resolveTabSwipeTarget
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.getAppTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TabSwipeAndStartupTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `resolveTabSwipeTarget handles forward, backward, flicks, jitter, and boundaries`() {
        val width = 1080f

        // Left swipe -> next tab
        assertEquals(1, resolveTabSwipeTarget(0, -240f, 0f, width))
        assertEquals(2, resolveTabSwipeTarget(1, -240f, 0f, width))
        assertEquals(3, resolveTabSwipeTarget(2, -240f, 0f, width))
        assertNull(resolveTabSwipeTarget(3, -240f, 0f, width))

        // Right swipe -> previous tab
        assertNull(resolveTabSwipeTarget(0, 240f, 0f, width))
        assertEquals(0, resolveTabSwipeTarget(1, 240f, 0f, width))
        assertEquals(1, resolveTabSwipeTarget(2, 240f, 0f, width))
        assertEquals(2, resolveTabSwipeTarget(3, 240f, 0f, width))

        // Fast flick with sufficient displacement triggers cleanly
        assertEquals(1, resolveTabSwipeTarget(0, -60f, -650f, width))
        assertEquals(1, resolveTabSwipeTarget(2, 60f, 650f, width))

        // Small jitter below threshold never switches tabs
        assertNull(resolveTabSwipeTarget(1, -25f, -900f, width))
        assertNull(resolveTabSwipeTarget(1, 90f, 120f, width))
    }

    @Test
    fun `computeTabDragParallaxOffset damps edge bounds tighter than valid neighbor transitions`() {
        val maxShift = 120f
        val edgeShift = 40f

        val forwardFromHome = abs(computeTabDragParallaxOffset(-200f, currentTab = 0, maxShiftPx = maxShift, edgeRubberBandPx = edgeShift))
        val overscrollAtHome = abs(computeTabDragParallaxOffset(200f, currentTab = 0, maxShiftPx = maxShift, edgeRubberBandPx = edgeShift))

        assertTrue(forwardFromHome > overscrollAtHome)
        assertTrue(overscrollAtHome <= edgeShift)
        assertTrue(forwardFromHome <= maxShift)
    }

    @Test
    fun `TabSwipeHost switches tabs via swipe and yields to child horizontal scrollers or disabled state`() {
        var currentTab by mutableIntStateOf(0)
        var enabled by mutableStateOf(true)

        composeRule.setContent {
            TabSwipeHost(
                currentTab = currentTab,
                enabled = enabled,
                hapticsEnabled = false,
                onSwitchTab = { currentTab = it },
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Inner horizontal scroller that must claim its own swipes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .horizontalScroll(rememberScrollState())
                            .testTag("inner_horizontal_strip")
                    ) {
                        Box(modifier = Modifier.width(900.dp)) {
                            Text("Scrollable carousel stand-in")
                        }
                    }

                    // Body surface below should trigger tab swipes
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("tab_body_surface")
                    ) {
                        Text("Tab $currentTab")
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Swiping inside the child horizontal scroller must NOT change tabs
        composeRule.onNodeWithTag("inner_horizontal_strip").performTouchInput {
            swipeLeft(startX = right * 0.8f, endX = right * 0.2f, durationMillis = 120L)
        }
        composeRule.waitForIdle()
        assertEquals(0, currentTab)

        // Swiping left on tab body switches 0 -> 1
        composeRule.onNodeWithTag("tab_body_surface").performTouchInput {
            swipeLeft(startX = right * 0.8f, endX = right * 0.15f, durationMillis = 160L)
        }
        composeRule.waitForIdle()
        assertEquals(1, currentTab)

        // Swiping right returns 1 -> 0
        composeRule.onNodeWithTag("tab_body_surface").performTouchInput {
            swipeRight(startX = right * 0.2f, endX = right * 0.85f, durationMillis = 160L)
        }
        composeRule.waitForIdle()
        assertEquals(0, currentTab)

        // When disabled (detail view / player open / select mode), swiping must do nothing
        composeRule.runOnIdle { enabled = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_body_surface").performTouchInput {
            swipeLeft(startX = right * 0.8f, endX = right * 0.15f, durationMillis = 160L)
        }
        composeRule.waitForIdle()
        assertEquals(0, currentTab)
    }

    @Test
    fun `startup optimizations reuse cached Typography and repository settings flow`() {
        val firstTypo = getAppTypography(ManropeFontFamily)
        val secondTypo = getAppTypography(ManropeFontFamily)
        assertSame(firstTypo, secondTypo)

        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo1 = MusicRepository(context)
        val repo2 = MusicRepository(context)
        assertSame(repo1.settings, repo2.settings)
    }

    @Test
    fun `navigation tree clears stale detail state on tab switch and returns directly to Home`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.MusicViewModel(app)

        // Simulate: Albums tab -> Now Playing -> Playlist detail -> switch to Settings tab
        vm.setSelectedTab(1)
        vm.setLibraryTab("albums")
        vm.setPlayerOpen(true)
        vm.openPlaylistDetail(playlistId = "favorites", fromNowPlaying = true)
        assertEquals(1, vm.selectedTab.value)
        assertEquals(com.example.ui.DetailView.PlaylistDetail("favorites"), vm.detailView.value)

        // Switching to Settings must drop stale detail view, detail origin, and player origin
        vm.setSelectedTab(2)
        assertEquals(2, vm.selectedTab.value)
        assertNull(vm.detailView.value)
        assertEquals(false, vm.isPlayerOpen.value)

        // Pressing Back on Settings goes directly to Home (0), then reports false to exit app
        assertTrue(vm.popTabBackStack())
        assertEquals(0, vm.selectedTab.value)
        assertEquals(false, vm.popTabBackStack())

        // Re-tapping Library while inside a detail view closes back to Library root
        vm.setSelectedTab(1)
        vm.openAlbumDetail("Test Album", fromNowPlaying = false)
        assertEquals(com.example.ui.DetailView.AlbumDetail("Test Album"), vm.detailView.value)
        vm.setSelectedTab(1)
        assertNull(vm.detailView.value)
        assertEquals(1, vm.selectedTab.value)
    }
}
