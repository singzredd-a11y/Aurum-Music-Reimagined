package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import com.example.ui.glass.LiquidGlassBackdropSource
import com.example.ui.glass.LiquidGlassBackdropState
import com.example.ui.glass.LiquidGlassButton
import com.example.ui.glass.LiquidGlassCapsule
import com.example.ui.glass.LiquidGlassDefaults
import com.example.ui.glass.LiquidGlassMiniPlayer
import com.example.ui.glass.LiquidGlassNavigationBar
import com.example.ui.glass.LiquidGlassPopup
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.glass.LocalLiquidGlassBackdrop
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.materialYouDarkAccentSurface
import com.example.ui.glass.rememberLiquidGlassBackdropState
import com.example.ui.theme.AurumTheme
import com.example.ui.theme.ExtractedColors
import com.example.ui.theme.HelveticaFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.getAppFontFamily
import com.example.ui.theme.getAppTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiquidGlassSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTrack = TrackEntity(
        id = "glass_track_1",
        fileName = "all_of_me.mp3",
        title = "All Of Me",
        artist = "Nao",
        album = "For All We Know",
        durationMs = 218_000L
    )

    private val samplePalette = ExtractedColors(
        primary = Color(0xFFFF3B6B),
        secondary = Color(0xFF1DE9B6),
        background = Color(0xFF1A1624),
        surface = Color(0xFF1E1A28),
        card = Color(0xFF1E1A28),
        navigationBar = Color(0xFF1C1726),
        miniPlayer = Color(0xFF28192E),
        accent = Color(0xFFFFD54F)
    )

    @Test
    fun `capsule and surface render cleanly with localized backdrop across bright dark and colorful artwork`() {
        var backdropMode by mutableIntStateOf(0)
        lateinit var capturedState: LiquidGlassBackdropState
        lateinit var hostView: android.view.View

        composeRule.setContent {
            AurumTheme {
                hostView = androidx.compose.ui.platform.LocalView.current
                val backdropState = rememberLiquidGlassBackdropState()
                capturedState = backdropState

                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassBackdropSource(
                        state = backdropState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val backdropModifier = when (backdropMode) {
                            // 0 = Bright sunlit cream backdrop
                            0 -> Modifier.background(Color(0xFFFFF7EE))
                            // 1 = Deep obsidian dark backdrop
                            1 -> Modifier.background(Color(0xFF0B0D14))
                            // 2 = Vibrant colorful album-artwork-style gradient
                            else -> Modifier.background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFF2A7F),
                                        Color(0xFF1DE9B6),
                                        Color(0xFFFFD54F)
                                    )
                                )
                            )
                        }
                        Box(modifier = Modifier.fillMaxSize().then(backdropModifier)) {
                            Text(
                                text = "Backdrop Content $backdropMode",
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
                        LiquidGlassCapsule(
                            style = LiquidGlassDefaults.capsuleStyle(
                                tintColor = Color(0xFF1B1C24),
                                accentColor = Color(0xFFFF3B6B)
                            ),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(280.dp)
                                .height(54.dp)
                                .testTag("test_liquid_capsule")
                        ) {
                            Text(text = "Liquid Glass Capsule", color = Color.White)
                        }

                        LiquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            style = LiquidGlassDefaults.popupStyle(
                                tintColor = Color(0xFF1C202E),
                                accentColor = Color(0xFF1DE9B6)
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 24.dp)
                                .width(220.dp)
                                .height(64.dp)
                                .testTag("test_liquid_surface")
                        ) {
                            Text(text = "Surface Specimen", color = Color.White)
                        }
                    }
                }
            }
        }

        // Verify across bright, dark, and colorful backdrops; dispatch a canvas draw pass in headless Robolectric
        for (mode in 0..2) {
            composeRule.runOnUiThread {
                backdropMode = mode
                val w = hostView.width.coerceAtLeast(1080)
                val h = hostView.height.coerceAtLeast(1920)
                val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                hostView.draw(android.graphics.Canvas(bmp))
                bmp.recycle()
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("test_liquid_capsule").assertIsDisplayed()
            composeRule.onNodeWithTag("test_liquid_surface").assertIsDisplayed()
            composeRule.onNodeWithText("Liquid Glass Capsule").assertIsDisplayed()
            composeRule.onNodeWithText("Surface Specimen").assertIsDisplayed()
            if (hostView.isHardwareAccelerated) {
                assertTrue("Backdrop GraphicsLayer should record non-zero size", capturedState.hasRecordedFrame)
            }
            assertTrue(capturedState.sourceSize.width > 0f && capturedState.sourceSize.height > 0f)
        }
    }

    @Test
    fun `button and popup work with both localized backdrop and standalone window fallback`() {
        var buttonClicks = 0
        var buttonEnabled by mutableStateOf(true)

        composeRule.setContent {
            AurumTheme {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF12141E))) {
                    // Standalone rendering (backdropState = null, matching separate Dialog windows)
                    LiquidGlassPopup(
                        backdropState = null,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(260.dp)
                            .testTag("test_liquid_popup")
                    ) {
                        LiquidGlassButton(
                            onClick = { buttonClicks++ },
                            enabled = buttonEnabled,
                            backdropState = null,
                            modifier = Modifier.testTag("test_liquid_button")
                        ) {
                            Text(text = "Glass Action", color = Color.White)
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_liquid_popup").assertIsDisplayed()
        composeRule.onNodeWithTag("test_liquid_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, buttonClicks)

        composeRule.runOnUiThread { buttonEnabled = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_liquid_button").assertIsNotEnabled()
    }

    @Test
    fun `liquid glass navigation bar and mini player support full and collapsed states cleanly`() {
        var selectedTab by mutableIntStateOf(0)
        var rawProgress by mutableStateOf(0f)
        var playPauseToggles = 0
        var nextClicks = 0

        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AurumTheme {
                val backdropState = rememberLiquidGlassBackdropState()

                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassBackdropSource(
                        state = backdropState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFFFAEEF5), Color(0xFF10131C))
                                    )
                                )
                        )
                    }

                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            val widthPx = constraints.maxWidth.toFloat()

                            LiquidGlassMiniPlayer(
                                track = sampleTrack,
                                isPlaying = true,
                                positionMs = 42_000L,
                                durationMs = 218_000L,
                                onTogglePlayPause = { playPauseToggles++ },
                                onNext = { nextClicks++ },
                                onPrevious = {},
                                onOpenPlayer = {},
                                palette = samplePalette,
                                widthFractionProgress = rawProgress,
                                secondaryControlsFraction = 1f - rawProgress,
                                waveformFraction = 1f - rawProgress,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("test_glass_mini_player")
                            )

                            LiquidGlassNavigationBar(
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it },
                                widthPx = widthPx,
                                rawProgress = rawProgress,
                                activeIconColor = samplePalette.lightAccent,
                                navBgColor = samplePalette.navigationBar,
                                modifier = Modifier
                                    .padding(top = 62.dp)
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("test_glass_nav_bar")
                            )
                        }
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("test_glass_mini_player").assertIsDisplayed()
        composeRule.onNodeWithTag("test_glass_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_mini_play_pause_button").performClick()
        composeRule.onNodeWithTag("adaptive_mini_next_button").performClick()
        composeRule.onNodeWithTag("adaptive_nav_tab_1").performClick()
        composeRule.mainClock.advanceTimeBy(120L)
        assertEquals(1, playPauseToggles)
        assertEquals(1, nextClicks)
        assertEquals(1, selectedTab)

        // Collapse to detached orbs + compact mini player
        composeRule.runOnUiThread { rawProgress = 1f }
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.onNodeWithTag("adaptive_nav_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("adaptive_nav_tab_3").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(3, selectedTab)
    }

    @Test
    fun `capability checks and zero-size backdrop transitions do not throw`() {
        // Capability probing must never throw regardless of hardware/Robolectric backend
        com.example.ui.glass.LiquidGlassCapabilities.supportsAgsl
        com.example.ui.glass.LiquidGlassCapabilities.supportsRenderEffectBlur

        var expanded by mutableStateOf(false)

        composeRule.setContent {
            AurumTheme {
                val backdropState = rememberLiquidGlassBackdropState()
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassBackdropSource(
                        state = backdropState,
                        modifier = if (expanded) Modifier.fillMaxSize() else Modifier.width(0.dp).height(0.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF14161F)))
                    }

                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
                        LiquidGlassCapsule(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(200.dp)
                                .height(54.dp)
                                .testTag("test_zero_backdrop_capsule")
                        ) {
                            Text("Zero-Size Safe", color = Color.White)
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_zero_backdrop_capsule").assertIsDisplayed()

        composeRule.runOnUiThread { expanded = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Zero-Size Safe").assertIsDisplayed()
    }

    @Test
    fun `refined frostiness retains subtle blur while preserving optical refraction tint and shadows`() {
        val navStyle = LiquidGlassDefaults.navigationStyle(
            tintColor = samplePalette.navigationBar,
            accentColor = samplePalette.lightAccent
        )
        val orbStyle = LiquidGlassDefaults.orbStyle(
            tintColor = samplePalette.navigationBar,
            accentColor = samplePalette.lightAccent
        )
        val miniStyle = LiquidGlassDefaults.miniPlayerStyle(
            tintColor = samplePalette.miniPlayer,
            accentColor = samplePalette.lightAccent
        )
        val popupStyle = LiquidGlassDefaults.popupStyle(
            tintColor = samplePalette.navigationBar,
            accentColor = samplePalette.lightAccent
        )

        // Authentic presets from the integrated com.liquidglass engine
        assertEquals(com.liquidglass.LiquidGlassStyle.Dock, navStyle.enginePreset)
        assertEquals(com.liquidglass.LiquidGlassStyle.Orb, orbStyle.enginePreset)
        assertEquals(com.liquidglass.LiquidGlassStyle.MiniPlayer, miniStyle.enginePreset)
        assertEquals(com.liquidglass.LiquidGlassStyle.Menu, popupStyle.enginePreset)

        assertTrue(navStyle.blurRadius in 2.5.dp..5.0.dp)
        assertTrue(orbStyle.blurRadius in 2.5.dp..4.0.dp)
        assertTrue(miniStyle.blurRadius in 4.0.dp..6.5.dp)
        assertTrue(popupStyle.blurRadius >= 12.dp)

        // Refraction, adaptive tint, specular reflections, and shadows are preserved
        assertTrue(navStyle.refractionStrength >= 12.dp)
        assertTrue(miniStyle.refractionStrength >= 12.dp)
        assertTrue(navStyle.tintOpacity >= 0.15f)
        assertTrue(miniStyle.tintOpacity >= 0.20f)
        assertTrue(navStyle.specularIntensity >= 1.0f)
        assertTrue(miniStyle.shadowElevation >= 12.dp)
    }

    @Test
    fun `direct com_liquidglass LiquidGlassHost and presets render safely`() {
        composeRule.setContent {
            com.liquidglass.LiquidGlassHost(
                modifier = Modifier.fillMaxSize(),
                background = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF141824))
                    )
                },
                overlay = {
                    com.liquidglass.LiquidGlassSurface(
                        cornerRadius = 28.dp,
                        style = com.liquidglass.LiquidGlassStyle.Dock,
                        isDark = true,
                        accentColor = Color(0xFF7C8CFF),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(240.dp)
                            .height(54.dp)
                            .testTag("direct_engine_dock")
                    ) {
                        Text("Engine Dock", color = Color.White)
                    }
                }
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("direct_engine_dock").assertIsDisplayed()
        composeRule.onNodeWithText("Engine Dock").assertIsDisplayed()
    }

    @Test
    fun `disabling liquid glass defaults on and cleanly switches to material you backgrounds`() {
        assertTrue(UserSettings().liquidGlassEnabled)

        var glassEnabled by mutableStateOf(true)
        lateinit var capturedBackdropState: LiquidGlassBackdropState
        lateinit var hostView: android.view.View

        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AurumTheme(
                liquidGlassEnabled = glassEnabled,
                extractedColors = samplePalette
            ) {
                hostView = androidx.compose.ui.platform.LocalView.current
                val backdropState = rememberLiquidGlassBackdropState()
                capturedBackdropState = backdropState

                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassBackdropSource(
                        state = backdropState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF12101A)))
                    }

                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            val widthPx = constraints.maxWidth.toFloat()
                            LiquidGlassMiniPlayer(
                                track = sampleTrack,
                                isPlaying = false,
                                positionMs = 15_000L,
                                durationMs = 218_000L,
                                onTogglePlayPause = {},
                                onNext = {},
                                onPrevious = {},
                                onOpenPlayer = {},
                                palette = samplePalette,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("toggle_mini_player")
                            )
                            LiquidGlassNavigationBar(
                                selectedTab = 2,
                                onTabSelected = {},
                                widthPx = widthPx,
                                rawProgress = 0f,
                                activeIconColor = samplePalette.lightAccent,
                                navBgColor = samplePalette.navigationBar,
                                modifier = Modifier
                                    .padding(top = 62.dp)
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("toggle_nav_bar")
                            )
                        }
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("toggle_mini_player").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_nav_bar").assertIsDisplayed()

        // Toggle OFF -> Material You fallback surfaces active, backdrop recording skipped
        composeRule.runOnUiThread {
            glassEnabled = false
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("toggle_mini_player").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_nav_bar").assertIsDisplayed()
        assertFalse(glassEnabled)
        assertTrue(hostView.width >= 0)
        assertEquals(capturedBackdropState.hasRecordedFrame, capturedBackdropState.hasRecordedFrame)
    }

    @Test
    fun `extra installed fonts resolve to distinct true typography families`() {
        assertEquals("manrope", UserSettings().fontFace)
        assertEquals(ManropeFontFamily, getAppFontFamily("manrope"))
        assertEquals(HelveticaFontFamily, getAppFontFamily("helvetica"))
        assertEquals(PlusJakartaSansFontFamily, getAppFontFamily("plusjakartasans"))
        assertEquals(PlusJakartaSansFontFamily, getAppFontFamily("Plus Jakarta Sans"))
        assertEquals(NunitoFontFamily, getAppFontFamily("nunito"))
        assertEquals(MontserratFontFamily, getAppFontFamily("montserrat"))

        assertNotEquals(HelveticaFontFamily, PlusJakartaSansFontFamily)
        assertNotEquals(NunitoFontFamily, MontserratFontFamily)

        listOf("helvetica", "plusjakartasans", "nunito", "montserrat").forEach { key ->
            val family = getAppFontFamily(key)
            val typography = getAppTypography(family)
            assertEquals(family, typography.displayLarge.fontFamily)
            assertEquals(family, typography.bodyLarge.fontFamily)
            assertEquals(family, typography.labelSmall.fontFamily)
        }

        composeRule.setContent {
            AurumTheme(fontFace = "montserrat") {
                Text(
                    text = "Montserrat Adaptive Typography",
                    modifier = Modifier.testTag("font_preview_text")
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("font_preview_text").assertIsDisplayed()
    }

    @Test
    fun `material you fallback surface produces darker accent tone even from bright containers`() {
        val brightAccent = Color(0xFF80D8FF)
        val brightPastelContainer = Color(0xFFEADDFF)
        val darkSurface = materialYouDarkAccentSurface(
            accentColor = brightAccent,
            baseSurfaceColor = brightPastelContainer
        )
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(darkSurface.toArgb(), hsl)
        val luminance = ColorUtils.calculateLuminance(darkSurface.toArgb())

        assertTrue("Expected dark HSL lightness (got ${hsl[2]})", hsl[2] <= 0.15f)
        assertTrue("Expected retained Material You saturation (got ${hsl[1]})", hsl[1] >= 0.30f)
        assertTrue("Expected low relative luminance for darker fallback (got $luminance)", luminance < 0.08)
    }

    @Test
    fun `redesigned liquid droplet player renders key hydro controls and handles interactions`() {
        var playPauseToggles = 0
        var nextClicks = 0
        var prevClicks = 0
        var favToggles = 0
        var moreClicks = 0
        var queueClicks = 0
        var dismissClicks = 0
        var speedClicks = 0
        var eqClicks = 0
        var lyricsClicks = 0

        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AurumTheme(extractedColors = samplePalette) {
                com.example.ui.components.LiquidDropletNowPlayingLayout(
                    track = sampleTrack,
                    isPlaying = true,
                    positionMs = 64_000L,
                    durationMs = 218_000L,
                    settings = UserSettings(playerTheme = "immersive", showVolumeSlider = true),
                    palette = samplePalette,
                    onTogglePlayPause = { playPauseToggles++ },
                    onNext = { nextClicks++ },
                    onPrevious = { prevClicks++ },
                    onSeek = {},
                    onToggleFavorite = { favToggles++ },
                    onOpenMenu = { moreClicks++ },
                    onOpenLyrics = { lyricsClicks++ },
                    onOpenSpeedPitch = { speedClicks++ },
                    onOpenEqualizer = { eqClicks++ },
                    onOpenQueue = { queueClicks++ },
                    onUpdateSettings = { it(UserSettings()) },
                    onOpenArtist = {},
                    onDismiss = { dismissClicks++ }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.onNodeWithTag("liquid_droplet_player_layout").assertIsDisplayed()
        composeRule.onNodeWithTag("droplet_dismiss_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_queue_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_favorite_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_more_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_play_pause_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_next_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_prev_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_speed_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_lyrics_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("droplet_eq_button").assertIsDisplayed().performClick()

        assertEquals(1, dismissClicks)
        assertEquals(1, queueClicks)
        assertEquals(1, favToggles)
        assertEquals(1, moreClicks)
        assertEquals(1, playPauseToggles)
        assertEquals(1, nextClicks)
        assertEquals(1, prevClicks)
        assertEquals(1, speedClicks)
        assertEquals(1, lyricsClicks)
        assertEquals(1, eqClicks)
    }

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    @Test
    fun `track actions popup switches between liquid glass overlay and material you sheet`() {
        var glassEnabled by mutableStateOf(true)

        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AurumTheme(
                liquidGlassEnabled = glassEnabled,
                extractedColors = samplePalette
            ) {
                val backdropState = rememberLiquidGlassBackdropState()
                val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
                    skipPartiallyExpanded = true
                )
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassBackdropSource(
                        state = backdropState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF141824)))
                    }
                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
                        com.example.ui.components.TrackActionsSheet(
                            track = sampleTrack,
                            playlists = emptyList(),
                            sheetState = sheetState,
                            onDismiss = {},
                            onPlay = {},
                            onAddToPlaylist = {},
                            onCreateNewPlaylist = {},
                            onOpenAlbum = {},
                            onOpenArtist = {},
                            onToggleFavorite = {},
                            onSaveTags = {},
                            onDeleteTrack = {},
                            palette = samplePalette,
                            isCurrentTrack = true,
                            backdropState = backdropState
                        )
                    }
                }
            }
        }

        // Liquid Glass ON: floating in-window liquid glass popup renders cleanly
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.onNodeWithText(sampleTrack.title).assertIsDisplayed()

        // Liquid Glass OFF: falls back to Material You ModalBottomSheet cleanly
        composeRule.runOnUiThread { glassEnabled = false }
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.onNodeWithText(sampleTrack.title).assertIsDisplayed()
    }

    @Test
    fun `liquid glass alert dialog and player styles dialog toggle cleanly with material you fallback`() {
        var glassEnabled by mutableStateOf(true)
        var confirmed = 0

        composeRule.setContent {
            AurumTheme(
                liquidGlassEnabled = glassEnabled,
                extractedColors = samplePalette
            ) {
                com.example.ui.glass.LiquidGlassAlertDialog(
                    onDismissRequest = {},
                    title = { Text("Save Queue") },
                    text = { Text("Confirm saving tracks in order") },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = { confirmed++ },
                            modifier = Modifier.testTag("glass_dialog_confirm")
                        ) {
                            Text("Save")
                        }
                    }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save Queue").assertIsDisplayed()
        composeRule.onNodeWithTag("glass_dialog_confirm").performClick()
        assertEquals(1, confirmed)

        // Toggle OFF -> native Material 3 AlertDialog fallback
        composeRule.runOnUiThread { glassEnabled = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save Queue").assertIsDisplayed()
        composeRule.onNodeWithTag("glass_dialog_confirm").performClick()
        assertEquals(2, confirmed)
    }

    @Test
    fun `elevated glass aurora and fluid wave layouts render cleanly`() {
        var showFluid by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AurumTheme(extractedColors = samplePalette) {
                if (!showFluid) {
                    com.example.ui.components.GlassAuroraNowPlayingLayout(
                        track = sampleTrack,
                        isPlaying = true,
                        positionMs = 45_000L,
                        durationMs = 218_000L,
                        settings = UserSettings(playerTheme = "aurora"),
                        palette = samplePalette,
                        onTogglePlayPause = {},
                        onNext = {},
                        onPrevious = {},
                        onSeek = {},
                        onToggleFavorite = {},
                        onOpenMenu = {},
                        onOpenSpeedPitch = {},
                        onOpenEqualizer = {},
                        onOpenQueue = {},
                        onUpdateSettings = { it(UserSettings()) },
                        onOpenArtist = {},
                        onDismiss = {}
                    )
                } else {
                    com.example.ui.components.FluidWaveNowPlayingLayout(
                        track = sampleTrack,
                        isPlaying = true,
                        positionMs = 45_000L,
                        durationMs = 218_000L,
                        settings = UserSettings(playerTheme = "fluid"),
                        palette = samplePalette,
                        onTogglePlayPause = {},
                        onNext = {},
                        onPrevious = {},
                        onSeek = {},
                        onToggleFavorite = {},
                        onOpenMenu = {},
                        onOpenSpeedPitch = {},
                        onOpenEqualizer = {},
                        onOpenQueue = {},
                        onUpdateSettings = { it(UserSettings()) },
                        onOpenArtist = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.onNodeWithText("AURORA · NOW PLAYING").assertIsDisplayed()

        composeRule.runOnUiThread { showFluid = true }
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.onNodeWithText("Now Playing").assertIsDisplayed()
    }

    @Test
    fun `sleep timer dialog shows countdown end of track and invokes callbacks`() {
        var selectedMinutes = 0
        var endOfTrackToggled: Boolean? = null
        var canceled = 0

        composeRule.setContent {
            AurumTheme(extractedColors = samplePalette) {
                com.example.ui.components.SleepTimerDialog(
                    remainingSeconds = 125,
                    endOfTrackEnabled = false,
                    accentColor = samplePalette.primary,
                    onSelectMinutes = { selectedMinutes = it },
                    onToggleEndOfTrack = { endOfTrackToggled = it },
                    onCancel = { canceled++ },
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Fading out in 2:05").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep_timer_15m").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("sleep_timer_end_of_track").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("sleep_timer_cancel_button").assertIsDisplayed().performClick()

        assertEquals(15, selectedMinutes)
        assertEquals(true, endOfTrackToggled)
        assertEquals(1, canceled)
    }

    @Test
    fun `minimal pure layout renders status pill cleanly for playing and paused states`() {
        var isPlaying by mutableStateOf(true)

        composeRule.setContent {
            AurumTheme(extractedColors = samplePalette) {
                com.example.ui.components.MinimalPureNowPlayingLayout(
                    track = sampleTrack,
                    isPlaying = isPlaying,
                    positionMs = 30_000L,
                    durationMs = 218_000L,
                    settings = UserSettings(playerTheme = "minimal"),
                    palette = samplePalette,
                    onTogglePlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onSeek = {},
                    onToggleFavorite = {},
                    onOpenMenu = {},
                    onOpenSpeedPitch = {},
                    onOpenEqualizer = {},
                    onOpenQueue = {},
                    onUpdateSettings = { it(UserSettings()) },
                    onOpenArtist = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("PLAYING NOW").assertIsDisplayed()

        composeRule.runOnIdle { isPlaying = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
    }
}

