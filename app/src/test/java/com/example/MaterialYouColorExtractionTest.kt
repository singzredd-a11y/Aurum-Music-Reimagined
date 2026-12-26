package com.example

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.MaterialYouColorExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MaterialYouColorExtractionTest {

    private fun createAlmostWhiteBitmap(accentRgb: Int): Bitmap {
        val size = 64
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val nearWhite = AndroidColor.rgb(250, 250, 252)

        for (y in 0 until size) {
            for (x in 0 until size) {
                // Outer area is near-white background, inner region has the delicate accent color
                val isAccentRegion = x in (size * 0.25).toInt()..(size * 0.75).toInt() &&
                                     y in (size * 0.25).toInt()..(size * 0.75).toInt()
                bitmap.setPixel(x, y, if (isAccentRegion) accentRgb else nearWhite)
            }
        }
        return bitmap
    }

    @Test
    fun testPalePinkArtworkProducesMatchingPalePinkBackground() {
        // Pale pink: RGB(250, 205, 218)
        val palePink = AndroidColor.rgb(250, 205, 218)
        val bitmap = createAlmostWhiteBitmap(palePink)

        val palette = MaterialYouColorExtractor.extractFromBitmap(bitmap)
        val bgHsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.background.toArgb(), bgHsl)

        // Hue should be in the pink/red-purple spectrum (320..360 or 0..25)
        val isPinkHue = bgHsl[0] in 320.0f..360.0f || bgHsl[0] in 0.0f..25.0f
        assertTrue("Background hue should match pale pink, got: ${bgHsl[0]}", isPinkHue)
        assertTrue("Background should have visible saturation (not plain white), got: ${bgHsl[1]}", bgHsl[1] >= 0.30f)
        assertTrue("Background should be luminous/light, got: ${bgHsl[2]}", bgHsl[2] in 0.78f..0.90f)
    }

    @Test
    fun testLightBlueArtworkProducesMatchingLightBlueBackground() {
        // Light blue: RGB(190, 220, 250)
        val lightBlue = AndroidColor.rgb(190, 220, 250)
        val bitmap = createAlmostWhiteBitmap(lightBlue)

        val palette = MaterialYouColorExtractor.extractFromBitmap(bitmap)
        val bgHsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.background.toArgb(), bgHsl)

        // Hue should be in the cyan/blue spectrum (185..245)
        val isBlueHue = bgHsl[0] in 185.0f..245.0f
        assertTrue("Background hue should match light blue, got: ${bgHsl[0]}", isBlueHue)
        assertTrue("Background should have visible saturation, got: ${bgHsl[1]}", bgHsl[1] >= 0.30f)
        assertTrue("Background should be luminous/light, got: ${bgHsl[2]}", bgHsl[2] in 0.78f..0.90f)
    }

    @Test
    fun testLighterYellowArtworkProducesMatchingLighterYellowBackground() {
        // Lighter yellow: RGB(255, 245, 170)
        val lighterYellow = AndroidColor.rgb(255, 245, 170)
        val bitmap = createAlmostWhiteBitmap(lighterYellow)

        val palette = MaterialYouColorExtractor.extractFromBitmap(bitmap)
        val bgHsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.background.toArgb(), bgHsl)

        // Hue should be in the yellow spectrum (40..75)
        val isYellowHue = bgHsl[0] in 40.0f..75.0f
        assertTrue("Background hue should match lighter yellow, got: ${bgHsl[0]}", isYellowHue)
        assertTrue("Background should have visible saturation, got: ${bgHsl[1]}", bgHsl[1] >= 0.30f)
    }

    @Test
    fun testPalePurpleArtworkProducesMatchingPalePurpleBackground() {
        // Pale purple / lilac: RGB(225, 200, 248)
        val palePurple = AndroidColor.rgb(225, 200, 248)
        val bitmap = createAlmostWhiteBitmap(palePurple)

        val palette = MaterialYouColorExtractor.extractFromBitmap(bitmap)
        val bgHsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.background.toArgb(), bgHsl)

        // Hue should be in purple/violet spectrum (255..320)
        val isPurpleHue = bgHsl[0] in 255.0f..320.0f
        assertTrue("Background hue should match pale purple, got: ${bgHsl[0]}", isPurpleHue)
        assertTrue("Background should have visible saturation, got: ${bgHsl[1]}", bgHsl[1] >= 0.30f)
    }

    @Test
    fun testTrueAchromaticPureWhiteProducesNeutralWhite() {
        // Pure monochrome white: RGB(255, 255, 255)
        val pureWhite = AndroidColor.rgb(255, 255, 255)
        val bitmap = createAlmostWhiteBitmap(pureWhite)

        val palette = MaterialYouColorExtractor.extractFromBitmap(bitmap)
        val bgHsl = FloatArray(3)
        ColorUtils.colorToHSL(palette.background.toArgb(), bgHsl)

        // For truly achromatic pure white, saturation should be 0.0f
        assertTrue("Pure white artwork should produce 0 saturation background, got: ${bgHsl[1]}", bgHsl[1] <= 0.05f)
    }
}
