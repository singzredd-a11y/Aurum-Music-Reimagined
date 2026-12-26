package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.TrackEntity
import com.example.ui.components.LibraryFloatingHeaderOverlay
import com.example.ui.components.MetaballCategoryRowGeometry
import com.example.ui.theme.AurumTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LibraryMorphingHeaderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTrack = TrackEntity(
        id = "track_1",
        fileName = "starlight.mp3",
        title = "Starlight",
        artist = "Muse",
        album = "Black Holes",
        durationMs = 240_000L
    )

    @Test
    fun `metaball category geometry stays single orb at rest and fits all 5 pills non-overlapping on single row`() {
        val geo = MetaballCategoryRowGeometry()
        val widthPx = 1044f // 348dp inner width at 3x density
        val heightPx = 150f // 50dp at 3x density matching circular song artwork size
        val density = 3f

        // 1. Collapsed state: single circular orb at top-left
        geo.update(widthPx, heightPx, density, floatArrayOf(0f, 0f, 0f, 0f, 0f), anchorDescentProgress = 0f)
        assertEquals(0f, geo.boundingLeftPx, 0.5f)
        assertTrue(geo.boundingRightPx <= heightPx + 2f)
        assertEquals(heightPx * 0.5f, geo.anchorCenterYPx, 0.5f)

        // 2. Staggered mid-morph ("giving birth"): active droplets emerge rightward while anchor descends smoothly
        geo.update(widthPx, heightPx, density, floatArrayOf(0.85f, 0.58f, 0.32f, 0.10f, 0f), anchorDescentProgress = 0.5f)
        assertTrue(geo.currentCenterXPx[1] > geo.anchorCenterXPx)
        assertTrue(geo.currentCenterXPx[2] > geo.anchorCenterXPx)
        assertTrue(geo.currentCenterXPx[3] > geo.anchorCenterXPx)
        assertTrue("Library orb should be descending toward Row 2", geo.anchorCenterYPx > heightPx * 0.5f)

        // 3. Fully expanded: all 5 categories span full screen width comfortably while Library orb sits strictly beneath "Songs"
        geo.update(widthPx, heightPx, density, floatArrayOf(1f, 1f, 1f, 1f, 1f), anchorDescentProgress = 1f)
        assertEquals(0f, geo.slotLeftPx[0], 0.5f)
        assertTrue(
            "Library orb must sit cleanly below Row 1 capsules",
            geo.anchorCenterYPx - geo.anchorRadiusPx > heightPx
        )
        assertEquals(
            "Library orb must align horizontally beneath the Songs capsule",
            geo.slotCenterXPx[0],
            geo.anchorCenterXPx,
            0.5f
        )
        for (i in 0 until MetaballCategoryRowGeometry.TAB_COUNT - 1) {
            assertTrue(
                "Category $i should sit cleanly left of ${i + 1}",
                geo.slotRightPx[i] < geo.slotLeftPx[i + 1]
            )
            assertTrue("Category $i width should be generous", geo.slotWidthPx[i] > 150f)
        }
        assertTrue(
            "Last pill (Folders) must fit strictly within screen width",
            geo.slotRightPx[4] <= widthPx + 0.5f
        )
    }

    @Test
    fun `library floating header expands staggered categories and relaxes back on tap`() {
        var expanded by mutableStateOf(false)
        var selectedTab by mutableStateOf("songs")

        composeRule.setContent {
            AurumTheme {
                LibraryFloatingHeaderOverlay(
                    libraryTab = selectedTab,
                    isCategoriesExpanded = expanded,
                    isMenuExpanded = false,
                    sortKey = "added",
                    sortAsc = false,
                    selectMode = false,
                    currentTrack = sampleTrack,
                    navTintBase = Color(0xFF1A1F2B),
                    accentColor = Color(0xFF7B9EFF),
                    onToggleCategories = { expanded = !expanded },
                    onSelectCategory = { selectedTab = it },
                    onToggleMenu = {},
                    onDismissMenu = {},
                    onLocateCurrentSong = {},
                    onToggleSelectMode = {},
                    onCreateNewPlaylist = {},
                    onSelectSortKey = {},
                    onToggleSortDirection = {}
                )
            }
        }

        // Top-left Library orb & top-right More Options orb visible; no "Library" title text
        composeRule.onNodeWithTag("library_categories_toggle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("library_more_options_button").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Library").fetchSemanticsNodes().size)

        // Tap Library orb to expand all 5 single-row category capsules
        composeRule.onNodeWithTag("library_categories_toggle_button").performClick()
        composeRule.waitForIdle()

        listOf("Songs", "Artists", "Albums", "Playlists", "Folders").forEach { title ->
            composeRule.onNodeWithText(title).assertIsDisplayed()
        }

        // Select "Playlists" category
        composeRule.onNodeWithTag("library_category_playlists").performClick()
        composeRule.waitForIdle()
        assertEquals("playlists", selectedTab)

        // Tap Library orb again to relax back into single button
        composeRule.onNodeWithTag("library_categories_toggle_button").performClick()
        composeRule.waitForIdle()
        assertEquals(false, expanded)
        composeRule.onNodeWithTag("library_more_options_button").assertIsDisplayed()
    }

    @Test
    fun `more options button morphs into popup menu with locate selection playlist and sort options`() {
        var menuExpanded by mutableStateOf(false)
        var locateCount = 0
        var selectToggled = false
        var createPlaylistOpened = false
        var sortKey by mutableStateOf("added")

        composeRule.setContent {
            AurumTheme {
                LibraryFloatingHeaderOverlay(
                    libraryTab = "songs",
                    isCategoriesExpanded = false,
                    isMenuExpanded = menuExpanded,
                    sortKey = sortKey,
                    sortAsc = true,
                    selectMode = false,
                    currentTrack = sampleTrack,
                    navTintBase = Color(0xFF1A1F2B),
                    accentColor = Color(0xFF7B9EFF),
                    onToggleCategories = {},
                    onSelectCategory = {},
                    onToggleMenu = { menuExpanded = !menuExpanded },
                    onDismissMenu = { menuExpanded = false },
                    onLocateCurrentSong = { locateCount++ },
                    onToggleSelectMode = { selectToggled = true },
                    onCreateNewPlaylist = { createPlaylistOpened = true },
                    onSelectSortKey = { sortKey = it },
                    onToggleSortDirection = {}
                )
            }
        }

        composeRule.onNodeWithTag("library_more_options_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Locate Current Song").assertIsDisplayed()
        composeRule.onNodeWithText("Selection Mode").assertIsDisplayed()
        composeRule.onNodeWithText("Create New Playlist").assertIsDisplayed()
        composeRule.onNodeWithText("Date Added").assertIsDisplayed()
        composeRule.onNodeWithText("Title").assertIsDisplayed()
        composeRule.onNodeWithText("Duration").assertIsDisplayed()

        // Sort by Title keeps menu open until dismissed
        composeRule.onNodeWithTag("library_menu_sort_name").performClick()
        composeRule.waitForIdle()
        assertEquals("name", sortKey)

        // Locate Current Song invokes callback and dismisses
        composeRule.onNodeWithTag("library_menu_locate").performClick()
        composeRule.waitForIdle()
        assertEquals(1, locateCount)
        assertEquals(false, menuExpanded)

        // Reopen and trigger Create New Playlist & Selection Mode
        composeRule.onNodeWithTag("library_more_options_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_menu_create_playlist").performClick()
        composeRule.waitForIdle()
        assertTrue(createPlaylistOpened)

        composeRule.onNodeWithTag("library_more_options_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_menu_select_mode").performClick()
        composeRule.waitForIdle()
        assertTrue(selectToggled)

        // Reopen and verify touching outside on scrim dismisses the popup menu
        composeRule.onNodeWithTag("library_more_options_button").performClick()
        composeRule.waitForIdle()
        assertTrue(menuExpanded)
        composeRule.onNodeWithTag("library_menu_scrim").performClick()
        composeRule.waitForIdle()
        assertEquals(false, menuExpanded)
    }
}
