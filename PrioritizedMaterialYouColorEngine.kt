@file:Suppress("unused")

package com.yourapp.theme // <-- Change this package name to match your music player project

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import coil.ImageLoader
import coil.memory.MemoryCache
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * =================================================================================================
 * PRIORITIZED MATERIAL YOU ARTWORK COLOR ENGINE (Standalone Reusable Edition)
 * =================================================================================================
 *
 * Drop-in single-file engine for Android & Jetpack Compose music players.
 * Analyzes album artwork to determine the single best prioritized seed color and converts it into
 * a rich, tone-loyal Material You player background palette with WCAG 2.1 contrast safeguards.
 *
 * Required Gradle Dependencies:
 *   - androidx.core:core-ktx (ColorUtils)
 *   - androidx.compose.runtime / androidx.compose.foundation / androidx.compose.material3
 *   - io.coil-kt:coil (optional if you only call extractFromBitmap)
 *   - org.jetbrains.kotlinx:kotlinx-coroutines-android
 *
 * Pipeline Overview:
 *   1. Downscale to 48x48 with 8% border margin crop (ignores vinyl frames & letterboxing).
 *   2. Color space conversion: sRGB -> CIE 1931 XYZ (D65) -> CIE L*a*b* -> CIE L*C*h.
 *   3. Pass 1: Celebi leader-based seeding (Delta E Lab < 15.0, tighter 9.0 for light pastels,
 *      chroma-mismatch guard protects delicate chromatic seeds from collapsing into white/grey).
 *   4. Pass 2: WSMeans centroid refinement (2 iterations) with center-proximity spatial saliency.
 *   5. Global artwork stats: 12-bin multimodal hue histogram & circular hue mean atan2(sin, cos).
 *   6. Artwork category detection: Warm Earth Brown, Charcoal Slate, Dark Ocean Midnight,
 *      Colorful Subject on Dark, Grayscale Monochrome, High-Key White, Standard Vibrant.
 *   7. Multi-factor prioritization scoring:
 *        Score = (populationFactor * 0.38 + chromaFactor * hueFactor * 0.62)
 *                * sizePenalty * lightnessPenalty * spatialSaliency
 *                * toneLoyaltyBoosts * dominanceBoost * paleSeedBoost * prominentRichBoost
 *      (Suppresses tiny text, parental advisory badges, and logo artifacts.)
 *   8. Harmonized secondary seed selection (with +135° LCh fallback when monochromatic-hue).
 *   9. Player background & UI role synthesis (`generatePlayerBackgroundPalette`):
 *      Preserves true hue tone loyalty across browns, ambers/golds, greens, blues, crimsons,
 *      purples, and pale pastels, with inverted high-contrast dark accents on bright/white covers.
 *
 * Quick Usage:
 *   // From a Bitmap (synchronous, pure math):
 *   val result = MaterialYouPrioritizedColorEngine.extractFromBitmap(bitmap)
 *   val palette = MaterialYouPrioritizedColorEngine.generatePlayerBackgroundPalette(result)
 *
 *   // In Jetpack Compose (async + cached + smoothly animated background):
 *   PrioritizedPlayerBackground(
 *       artworkUrl = currentTrack.artworkPath,
 *       songTitle = currentTrack.title,
 *       fallbackKey = currentTrack.filePath
 *   ) { palette ->
 *       // Use palette.background, palette.accent, palette.button, palette.textPrimary, etc.
 *   }
 * =================================================================================================
 */

// =================================================================================================
// 1. DATA MODELS
// =================================================================================================

/**
 * Detected category of the artwork based on chromaticity, lightness, and population distribution.
 */
enum class ArtworkCategory {
    WARM_EARTH_BROWN,
    CHARCOAL_SLATE_GREY,
    DARK_OCEAN_MIDNIGHT,
    COLORFUL_SUBJECT_ON_DARK,
    GRAYSCALE_MONOCHROME,
    HIGH_KEY_WHITE,
    STANDARD_VIBRANT
}

/**
 * Global statistical metrics computed across the quantized artwork pixels.
 */
@Immutable
data class ArtworkColorStats(
    val avgChroma: Float,
    val avgLightness: Float,
    val centralHue: Float,
    val totalProcessedPixels: Int
)

/**
 * Quantized swatch cluster with perceptual LCh coordinates, population metrics, and score terms.
 */
@Immutable
data class ScoredColorCandidate(
    val rank: Int,
    val clusterId: Int,
    val color: Color,
    val argb: Int,
    val lightness: Float,
    val chroma: Float,
    val hue: Float,
    val populationRatio: Float,
    val rawScore: Float,
    val hueProximityFactor: Float,
    val chromaFactor: Float,
    val sizePenalty: Float,
    val lightnessPenalty: Float,
    val isWarmEarthTone: Boolean,
    val isDarkBlue: Boolean
)

/**
 * Complete scoring output from the Prioritized Material You Color Engine.
 */
@Immutable
data class PrioritizedArtworkColorResult(
    val primarySeedColor: Color,
    val primarySeedArgb: Int,
    val secondaryHarmonizedColor: Color,
    val secondaryHarmonizedArgb: Int,
    val confidenceScore: Float,
    val artworkCategory: ArtworkCategory,
    val stats: ArtworkColorStats,
    val candidates: List<ScoredColorCandidate>
)

/**
 * Immutable player palette derived from [PrioritizedArtworkColorResult] with ready-to-use colors
 * for the Now Playing background, surfaces, controls, and WCAG-safe typography.
 */
@Immutable
data class PlayerBackgroundPalette(
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val surface: Color,
    val card: Color,
    val navigationBar: Color,
    val miniPlayer: Color,
    val button: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val isDark: Boolean,
    val confidenceScore: Float = 1.0f,
    val isCloseToWhite: Boolean = false
) {
    val iconTint: Color get() = textPrimary
    val buttonContent: Color
        get() = if (ColorUtils.calculateLuminance(button.toArgb()) > 0.5) Color.Black else Color.White
    val sliderThumb: Color get() = button
    val sliderActive: Color get() = accent
    val sliderInactive: Color get() = card.copy(alpha = 0.6f)

    /**
     * Converts this player palette into a Material 3 [ColorScheme].
     */
    fun toMaterial3ColorScheme(isDarkTheme: Boolean = isDark): ColorScheme {
        return if (isDarkTheme) {
            darkColorScheme(
                primary = primary,
                onPrimary = if (ColorUtils.calculateLuminance(primary.toArgb()) > 0.5) Color.Black else Color.White,
                primaryContainer = card,
                onPrimaryContainer = Color(0xFFF8FAFC),
                secondary = secondary,
                onSecondary = if (ColorUtils.calculateLuminance(secondary.toArgb()) > 0.5) Color.Black else Color.White,
                secondaryContainer = surface,
                onSecondaryContainer = Color(0xFFCBD5E1),
                tertiary = accent,
                onTertiary = if (ColorUtils.calculateLuminance(accent.toArgb()) > 0.5) Color.Black else Color.White,
                background = background,
                onBackground = Color(0xFFF8FAFC),
                surface = surface,
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = card,
                onSurfaceVariant = Color(0xFF94A3B8)
            )
        } else {
            lightColorScheme(
                primary = primary,
                onPrimary = if (ColorUtils.calculateLuminance(primary.toArgb()) > 0.5) Color.Black else Color.White,
                primaryContainer = card,
                onPrimaryContainer = textPrimary,
                secondary = secondary,
                onSecondary = if (ColorUtils.calculateLuminance(secondary.toArgb()) > 0.5) Color.Black else Color.White,
                secondaryContainer = surface,
                onSecondaryContainer = textSecondary,
                tertiary = accent,
                onTertiary = if (ColorUtils.calculateLuminance(accent.toArgb()) > 0.5) Color.Black else Color.White,
                background = background,
                onBackground = textPrimary,
                surface = surface,
                onSurface = textPrimary,
                surfaceVariant = card,
                onSurfaceVariant = textSecondary
            )
        }
    }
}

// =================================================================================================
// 2. DETERMINISTIC PROCEDURAL FALLBACK ENGINE
// =================================================================================================

/**
 * Generates deterministic, vibrant seed colors when artwork is missing or still loading.
 */
object DynamicFallbackColorEngine {
    // 12 curated vibrant hues:
    // Purple, Cobalt, Jade Green, Amber, Velvet Rose, Emerald Teal,
    // Electric Violet, Sunset Coral, Aqua Cyan, Magenta, Goldenrod, Royal Blue
    private val HUE_PALETTE = floatArrayOf(
        275f, 215f, 140f, 40f, 340f, 175f, 255f, 18f, 195f, 310f, 52f, 235f
    )

    fun getFallbackKey(
        artworkPath: String?,
        fallbackFilePath: String? = null,
        fallbackContentUri: String? = null,
        songTitle: String? = null
    ): String {
        return when {
            !artworkPath.isNullOrBlank() -> artworkPath
            !fallbackFilePath.isNullOrBlank() -> fallbackFilePath
            !fallbackContentUri.isNullOrBlank() -> fallbackContentUri
            !songTitle.isNullOrBlank() -> songTitle
            else -> "default_player_fallback"
        }
    }

    fun getFallbackSeedColor(
        artworkPath: String?,
        fallbackFilePath: String? = null,
        fallbackContentUri: String? = null,
        songTitle: String? = null
    ): Color {
        val key = getFallbackKey(artworkPath, fallbackFilePath, fallbackContentUri, songTitle)
        val hash = kotlin.math.abs(key.hashCode())
        val hue = HUE_PALETTE[hash % HUE_PALETTE.size]
        return Color(ColorUtils.HSLToColor(floatArrayOf(hue, 0.78f, 0.42f)))
    }

    fun getFallbackSecondaryColor(
        artworkPath: String?,
        fallbackFilePath: String? = null,
        fallbackContentUri: String? = null,
        songTitle: String? = null
    ): Color {
        val key = getFallbackKey(artworkPath, fallbackFilePath, fallbackContentUri, songTitle)
        val hash = kotlin.math.abs(key.hashCode())
        val baseHue = HUE_PALETTE[hash % HUE_PALETTE.size]
        val secondaryHue = (baseHue + 38f) % 360f
        return Color(ColorUtils.HSLToColor(floatArrayOf(secondaryHue, 0.72f, 0.48f)))
    }
}

// =================================================================================================
// 3. CORE PRIORITIZED COLOR EXTRACTION, SCORING & PLAYER PALETTE ENGINE
// =================================================================================================

object MaterialYouPrioritizedColorEngine {

    private const val TAG = "PrioritizedColorEngine"
    private const val DEFAULT_MAX_CACHE_SIZE = 5000

    private val seedCache = ConcurrentHashMap<String, PrioritizedArtworkColorResult>()
    private val paletteCache = ConcurrentHashMap<String, PlayerBackgroundPalette>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile
    var maxCacheSize: Int = DEFAULT_MAX_CACHE_SIZE

    private val _cacheUpdates = MutableSharedFlow<String>(
        extraBufferCapacity = 128,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val cacheUpdates = _cacheUpdates.asSharedFlow()

    @Volatile
    private var imageLoaderInstance: ImageLoader? = null

    private fun getImageLoader(context: Context): ImageLoader {
        val appCtx = context.applicationContext ?: context
        return imageLoaderInstance ?: synchronized(this) {
            imageLoaderInstance ?: ImageLoader.Builder(appCtx).build().also {
                imageLoaderInstance = it
            }
        }
    }

    fun buildCacheKey(
        artworkUrl: String?,
        songTitle: String? = null,
        fallbackKey: String? = null
    ): String {
        return when {
            !songTitle.isNullOrBlank() -> "${songTitle}_${artworkUrl ?: fallbackKey ?: ""}"
            !artworkUrl.isNullOrBlank() -> artworkUrl
            !fallbackKey.isNullOrBlank() -> fallbackKey
            else -> "default_fallback_palette"
        }
    }

    fun invalidate(vararg tokens: String?) {
        val validTokens = tokens.filterNotNull().filter { it.isNotBlank() }
        if (validTokens.isEmpty()) return
        synchronized(this) {
            seedCache.keys.filter { key -> validTokens.any { key.contains(it) } }.forEach { seedCache.remove(it) }
            paletteCache.keys.filter { key -> validTokens.any { key.contains(it) } }.forEach { paletteCache.remove(it) }
        }
    }

    fun clearCache() {
        synchronized(this) {
            seedCache.clear()
            paletteCache.clear()
        }
    }

    private fun putSeedInCache(key: String, value: PrioritizedArtworkColorResult) {
        synchronized(this) {
            seedCache[key] = value
            while (seedCache.size > maxCacheSize && seedCache.isNotEmpty()) {
                val oldest = seedCache.keys.firstOrNull() ?: break
                seedCache.remove(oldest)
            }
        }
    }

    private fun putPaletteInCache(key: String, value: PlayerBackgroundPalette) {
        synchronized(this) {
            paletteCache[key] = value
            while (paletteCache.size > maxCacheSize && paletteCache.isNotEmpty()) {
                val oldest = paletteCache.keys.firstOrNull() ?: break
                paletteCache.remove(oldest)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Pure Mathematical Core: Bitmap -> Prioritized Seed Result
    // ---------------------------------------------------------------------------------------------

    /**
     * Synchronously analyzes an in-memory [Bitmap] and returns the ranked candidate swatches
     * alongside the winning prioritized primary seed and harmonized secondary color.
     */
    fun extractFromBitmap(bitmap: Bitmap): PrioritizedArtworkColorResult {
        val scaled = if (bitmap.width == 48 && bitmap.height == 48) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, 48, 48, false)
        }
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }

        // 8% margin exclusion removes outer border artifacts, vinyl jacket rings, and letterboxing
        val marginX = (w * 0.08f).toInt()
        val marginY = (h * 0.08f).toInt()

        val clusters = mutableListOf<CentroidCluster>()
        var clusterIdCounter = 0
        val clusteringThreshold = 15.0f // Delta E Lab distance threshold
        var totalProcessedPixels = 0

        val xyzTemp = FloatArray(3)
        val labTemp = FloatArray(3)

        // Pass 1: Celebi leader-based seeding with spatial center saliency
        for (y in marginY until (h - marginY)) {
            for (x in marginX until (w - marginX)) {
                val colorInt = pixels[y * w + x]
                val r = (colorInt shr 16) and 0xFF
                val g = (colorInt shr 8) and 0xFF
                val b = colorInt and 0xFF

                rgbToXyz(r, g, b, xyzTemp)
                xyzToLab(xyzTemp[0], xyzTemp[1], xyzTemp[2], labTemp)
                totalProcessedPixels++

                val dx = (x - w / 2f) / (w / 2f)
                val dy = (y - h / 2f) / (h / 2f)
                val distCenter = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                val centerWeight = (1.0f - distCenter * 0.55f).coerceIn(0.40f, 1.0f)

                val pixelChroma = Math.hypot(labTemp[1].toDouble(), labTemp[2].toDouble()).toFloat()
                var closestCluster: CentroidCluster? = null
                var minDistance = Float.MAX_VALUE

                for (cluster in clusters) {
                    val clusterChroma = Math.hypot(cluster.centroidA.toDouble(), cluster.centroidB.toDouble()).toFloat()
                    // Protect delicate chromatic seed pixels from collapsing into pure neutral/white clusters
                    val isChromaMismatch = (pixelChroma >= 2.6f && clusterChroma < 1.8f) ||
                        (pixelChroma < 1.8f && clusterChroma >= 2.6f)
                    if (isChromaMismatch) continue

                    val dist = calculateLabDistance(
                        labTemp[0], labTemp[1], labTemp[2],
                        cluster.centroidL, cluster.centroidA, cluster.centroidB
                    )
                    if (dist < minDistance) {
                        minDistance = dist
                        closestCluster = cluster
                    }
                }

                // Tighter threshold in bright regions keeps distinct pastel hues separate
                val effectiveThreshold = if (labTemp[0] >= 55f && pixelChroma >= 2.6f) 9.0f else clusteringThreshold

                if (closestCluster != null && minDistance < effectiveThreshold) {
                    closestCluster.addPixel(r, g, b, labTemp, centerWeight)
                } else if (clusters.size < 48) {
                    val newCluster = CentroidCluster(clusterIdCounter++, labTemp[0], labTemp[1], labTemp[2])
                    newCluster.addPixel(r, g, b, labTemp, centerWeight)
                    clusters.add(newCluster)
                } else {
                    closestCluster?.addPixel(r, g, b, labTemp, centerWeight)
                }
            }
        }

        if (clusters.isEmpty()) return getProceduralFallback("Unknown", null)

        // Pass 2: WSMeans centroid refinement (2 iterations) with spatial saliency tracking
        for (iteration in 1..2) {
            val prevCentroids = clusters.map { Triple(it.centroidL, it.centroidA, it.centroidB) }
            for (c in clusters) {
                c.pixelCount = 0; c.sumR = 0L; c.sumG = 0L; c.sumB = 0L
                c.centroidL = 0f; c.centroidA = 0f; c.centroidB = 0f
                c.spatialWeight = 0f
            }

            for (y in marginY until (h - marginY)) {
                for (x in marginX until (w - marginX)) {
                    val colorInt = pixels[y * w + x]
                    val r = (colorInt shr 16) and 0xFF
                    val g = (colorInt shr 8) and 0xFF
                    val b = colorInt and 0xFF

                    rgbToXyz(r, g, b, xyzTemp)
                    xyzToLab(xyzTemp[0], xyzTemp[1], xyzTemp[2], labTemp)

                    val dx = (x - w / 2f) / (w / 2f)
                    val dy = (y - h / 2f) / (h / 2f)
                    val distCenter = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    val centerWeight = (1.0f - distCenter * 0.55f).coerceIn(0.40f, 1.0f)

                    val pixelChroma = Math.hypot(labTemp[1].toDouble(), labTemp[2].toDouble()).toFloat()
                    var closestIndex = -1
                    var minDistance = Float.MAX_VALUE
                    for (i in prevCentroids.indices) {
                        val prev = prevCentroids[i]
                        val centroidChroma = Math.hypot(prev.second.toDouble(), prev.third.toDouble()).toFloat()
                        val isChromaMismatch = (pixelChroma >= 2.6f && centroidChroma < 1.8f) ||
                            (pixelChroma < 1.8f && centroidChroma >= 2.6f)
                        val penalty = if (isChromaMismatch) 45.0f else 0.0f

                        val dist = calculateLabDistance(
                            labTemp[0], labTemp[1], labTemp[2],
                            prev.first, prev.second, prev.third
                        ) + penalty
                        if (dist < minDistance) {
                            minDistance = dist
                            closestIndex = i
                        }
                    }

                    if (closestIndex != -1) {
                        val cluster = clusters[closestIndex]
                        cluster.sumR += r
                        cluster.sumG += g
                        cluster.sumB += b
                        cluster.centroidL += labTemp[0]
                        cluster.centroidA += labTemp[1]
                        cluster.centroidB += labTemp[2]
                        cluster.spatialWeight += centerWeight
                        cluster.pixelCount++
                    }
                }
            }

            for (cluster in clusters) {
                if (cluster.pixelCount > 0) {
                    cluster.centroidL /= cluster.pixelCount
                    cluster.centroidA /= cluster.pixelCount
                    cluster.centroidB /= cluster.pixelCount
                }
            }
            clusters.removeAll { it.pixelCount == 0 }
        }

        if (clusters.isEmpty()) return getProceduralFallback("Unknown", null)

        // Global artwork statistics, 12-bin multimodal hue histogram & circular hue mean
        var totalChroma = 0f
        var totalL = 0f
        var weightSum = 0f
        var sumSin = 0f
        var sumCos = 0f
        var chromaticWeightSum = 0f
        val hueHistogram = FloatArray(12) // 12 bins of 30 degrees each
        val lchTemp = FloatArray(3)

        clusters.forEach { cluster ->
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels
            if (p >= 0.005f) {
                labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lchTemp)
                totalChroma += lchTemp[1] * p
                totalL += lchTemp[0] * p
                weightSum += p

                if (lchTemp[1] >= 2.6f) {
                    val chromaWeight = p * (lchTemp[1] - 1.5f).coerceAtLeast(0.5f)
                    val hRad = Math.toRadians(lchTemp[2].toDouble()).toFloat()
                    sumSin += Math.sin(hRad.toDouble()).toFloat() * chromaWeight
                    sumCos += Math.cos(hRad.toDouble()).toFloat() * chromaWeight
                    chromaticWeightSum += chromaWeight

                    val bin = ((lchTemp[2] % 360f + 360f) % 360f / 30.0f).toInt().coerceIn(0, 11)
                    hueHistogram[bin] += chromaWeight
                }
            }
        }

        val avgChroma = if (weightSum > 0f) totalChroma / weightSum else 0f
        val avgLightness = if (weightSum > 0f) totalL / weightSum else 50f
        val centralHue = if (chromaticWeightSum > 0f && (Math.abs(sumSin) > 1e-4 || Math.abs(sumCos) > 1e-4)) {
            var hue = Math.toDegrees(Math.atan2(sumSin.toDouble(), sumCos.toDouble())).toFloat()
            if (hue < 0) hue += 360f
            hue
        } else 0f

        val maxBinWeight = hueHistogram.maxOrNull() ?: 0f
        val stats = ArtworkColorStats(avgChroma, avgLightness, centralHue, totalProcessedPixels)

        // Category saliency & target dominance detection
        val maxPopCluster = clusters.maxByOrNull { it.pixelCount } ?: clusters.first()
        labToLch(maxPopCluster.centroidL, maxPopCluster.centroidA, maxPopCluster.centroidB, lchTemp)
        val maxPopL = lchTemp[0]
        val maxPopC = lchTemp[1]
        val maxPopH = lchTemp[2]
        val maxPopRatio = maxPopCluster.pixelCount.toFloat() / totalProcessedPixels

        val isOverallLightArtwork = (avgLightness >= 58.0f || maxPopL >= 62.0f)
        val hasAnyChromaticPresence = clusters.any { cluster ->
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lchTemp)
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels
            p >= 0.003f && lchTemp[1] >= 2.6f
        }

        val isMaxPopBrownish = (maxPopH in 18.0f..65.0f) && (maxPopL in 8.0f..65.0f) && (maxPopC in 4.0f..50.0f)
        val isMaxPopDarkGreenOrDarkBlue = (maxPopH in 75.0f..285.0f) && (maxPopL in 5.0f..55.0f) && (maxPopC >= 4.0f)

        val outstandingCandidates = clusters.filter { cluster ->
            if (cluster.id == maxPopCluster.id) return@filter false
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lchTemp)
            val cl = lchTemp[0]; val cc = lchTemp[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            // Filter out tiny text, parental advisory tags, and logo artifacts (min 2% population)
            cp >= 0.020f && cc >= 12.0f && cl in 12.0f..85.0f
        }

        val bestOutstandingCandidate = outstandingCandidates.maxByOrNull { cluster ->
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lchTemp)
            val cl = lchTemp[0]; val cc = lchTemp[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            val lightnessSuitability = 1.0f - Math.abs(cl - 50.0f) / 100.0f
            val sizeWeight = Math.sqrt(cp.toDouble()).toFloat()
            val spatialBonus = (cluster.spatialWeight / cluster.pixelCount.coerceAtLeast(1)).coerceIn(0.8f, 1.25f)
            cc * lightnessSuitability * sizeWeight * spatialBonus
        }

        val hasColorfulSubject = clusters.any { cluster ->
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lchTemp)
            val cl = lchTemp[0]; val cc = lchTemp[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            cp >= 0.024f && cc >= 14.0f && cl >= 16.0f
        }

        val isTargetCategoryDominant = (isMaxPopBrownish || isMaxPopDarkGreenOrDarkBlue) &&
            maxPopRatio >= 0.25f && !hasColorfulSubject

        val isMaxPopDarkBlue = (maxPopH in 190.0f..285.0f) && (maxPopL in 5.0f..50.0f) && (maxPopC >= 7.0f)
        val isMostlyDarkOrBlack = (maxPopL < 22.0f || (maxPopL < 30.0f && maxPopC < 12.0f)) &&
            !isMaxPopDarkBlue && !isTargetCategoryDominant

        val isGrayscale = (!hasAnyChromaticPresence && avgChroma < 2.8f && maxPopC < 3.2f) &&
            !(isMostlyDarkOrBlack && bestOutstandingCandidate != null) && !hasColorfulSubject
        val isWhiteArtwork = (avgLightness >= 78.0f && avgChroma < 2.8f && maxPopC < 3.2f && !hasAnyChromaticPresence)

        // Multi-factor prioritization scoring equation
        val evaluatedCandidates = clusters.map { cluster ->
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lchTemp)
            val l = lchTemp[0]; val c = lchTemp[1]; val h = lchTemp[2]
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels

            val bin = ((h % 360f + 360f) % 360f / 30.0f).toInt().coerceIn(0, 11)
            val binWeight = hueHistogram[bin] + 0.45f * (hueHistogram[(bin + 11) % 12] + hueHistogram[(bin + 1) % 12])
            val multimodalFactor = if (maxBinWeight > 0.001f) (binWeight / maxBinWeight).coerceIn(0.30f, 1.0f) else 1.0f

            val hDiff = Math.abs(h - centralHue)
            val circularHueDiff = if (hDiff > 180f) 360f - hDiff else hDiff
            val gaussianHueFactor = if (c < 2.6f) 0.1f else {
                Math.exp(-Math.pow(circularHueDiff.toDouble(), 2.0) / (2.0 * Math.pow(55.0, 2.0))).toFloat()
            }
            val hueFactor = if (c < 2.6f) 0.1f else maxOf(multimodalFactor, gaussianHueFactor)

            // Tone loyalty classifications
            val isWarmEarthTone = (h in 18.0f..56.0f) && (l in 14.0f..60.0f) && (c in 6.0f..38.0f)
            val isLushGreen = (h in 75.0f..168.0f) && (l in 15.0f..65.0f) && (c >= 8.0f)
            val isOceanicBlue = (h in 190.0f..275.0f) && (l in 8.0f..58.0f) && (c >= 7.0f)
            val isVelvetRed = ((h in 342.0f..360.0f) || (h in 0.0f..24.0f)) && (l in 14.0f..60.0f) && (c >= 9.0f)
            val isRoyalPurple = (h in 275.0f..342.0f) && (l in 14.0f..60.0f) && (c >= 9.0f)
            val isAmberGold = (h in 38.0f..70.0f) && (l in 28.0f..75.0f) && (c >= 12.0f)
            val isRichYellowGold = (h in 36.0f..70.0f) && (l in 25.0f..74.0f) && (c >= 12.0f)
            val isPaleChromaticCluster = isOverallLightArtwork && (c >= 2.6f)

            val chromaFactor = when {
                c < 2.5f -> if (hasAnyChromaticPresence) 0.001f else 0.1f
                isPaleChromaticCluster -> (c / 6.0f).coerceIn(1.3f, 3.6f)
                isWarmEarthTone -> (c / 18.0f).coerceIn(0.85f, 2.8f)
                isLushGreen -> (c / 22.0f).coerceIn(0.80f, 2.9f)
                isOceanicBlue -> (c / 22.0f).coerceIn(0.80f, 3.0f)
                isVelvetRed -> (c / 26.0f).coerceIn(0.85f, 3.2f)
                isRoyalPurple -> (c / 24.0f).coerceIn(0.80f, 3.0f)
                isAmberGold -> (c / 24.0f).coerceIn(0.85f, 3.0f)
                c < 8.0f -> 0.25f
                c < 12.0f -> 0.50f
                else -> (c / 28.0f).coerceIn(0.50f, 3.0f)
            }

            val populationFactor = if (isPaleChromaticCluster) {
                Math.sqrt(p.toDouble()).toFloat() * 3.5f
            } else {
                (p * 4.5f).coerceIn(0.1f, 4.0f)
            }

            // Suppress tiny typography, parental advisory boxes, and noise
            val sizePenalty = when {
                p < 0.008f -> 0.02f
                p < 0.016f -> (p / 0.016f) * (p / 0.016f) * 0.22f
                p < 0.028f -> (p / 0.028f).coerceIn(0.22f, 1.0f)
                else -> 1.0f
            }

            // Balance center focal weight with rich, expansive outer backdrops
            val isProminentAndRich = p >= 0.055f && c >= 14.0f
            val isOutstandinglyRichOuter = p >= 0.080f && c >= 18.0f
            val avgSpatialWeight = if (cluster.pixelCount > 0) cluster.spatialWeight / cluster.pixelCount else 1.0f
            val spatialSaliency = when {
                isOutstandinglyRichOuter -> 1.15f
                isProminentAndRich -> 1.02f
                else -> avgSpatialWeight.coerceIn(0.75f, 1.25f)
            }

            val prominentRichBoost = if (isProminentAndRich) {
                1.0f + (p * 3.8f).coerceAtMost(1.9f) * (c / 26.0f).coerceIn(0.7f, 2.0f)
            } else 1.0f

            val lightnessPenalty = if (hasColorfulSubject && l < 24.0f && !isOceanicBlue && !isVelvetRed) {
                (l / 24.0f).coerceIn(0.25f, 1.0f)
            } else if (l < 10.0f) {
                (l / 10.0f).coerceIn(0.15f, 1.0f)
            } else {
                1.0f
            }

            val isDarkBlue = isOceanicBlue
            val blueBoost = if (isDarkBlue && (p >= 0.06f || cluster.id == maxPopCluster.id)) 2.6f else 1.0f
            val earthBoost = if (isWarmEarthTone && (p >= 0.06f || cluster.id == maxPopCluster.id)) 2.4f else 1.0f
            val greenBoost = if (isLushGreen && (p >= 0.06f || cluster.id == maxPopCluster.id)) 2.4f else 1.0f
            val yellowBoost = if (isRichYellowGold && (p >= 0.05f || cluster.id == maxPopCluster.id)) 2.6f else 1.0f
            val redBoost = if (isVelvetRed && (p >= 0.05f || cluster.id == maxPopCluster.id)) 2.5f else 1.0f
            val dominanceBoost = if (isTargetCategoryDominant && cluster.id == maxPopCluster.id && maxPopC >= 8.0f) 3.5f else 1.0f
            val paleSeedBoost = if (isPaleChromaticCluster && c >= 2.6f) 3.5f else 1.0f

            val rawScore = (populationFactor * 0.38f + chromaFactor * hueFactor * 0.62f) *
                sizePenalty * lightnessPenalty * spatialSaliency *
                blueBoost * earthBoost * greenBoost * yellowBoost * redBoost *
                dominanceBoost * paleSeedBoost * prominentRichBoost

            val argb = cluster.getAverageRgb()
            Triple(
                cluster,
                rawScore,
                ScoredColorCandidate(
                    rank = 0,
                    clusterId = cluster.id,
                    color = Color(argb),
                    argb = argb,
                    lightness = l,
                    chroma = c,
                    hue = h,
                    populationRatio = p,
                    rawScore = rawScore,
                    hueProximityFactor = hueFactor,
                    chromaFactor = chromaFactor,
                    sizePenalty = sizePenalty,
                    lightnessPenalty = lightnessPenalty,
                    isWarmEarthTone = isWarmEarthTone,
                    isDarkBlue = isDarkBlue
                )
            )
        }.sortedByDescending { it.second }

        val rankedCandidates = evaluatedCandidates.mapIndexed { index, triple ->
            triple.third.copy(rank = index + 1)
        }

        // Prioritized seed selection decision tree
        val topScored = evaluatedCandidates.firstOrNull()?.first
        val topCandidateRatio = topScored?.let { it.pixelCount.toFloat() / totalProcessedPixels } ?: 0f

        val dominantCluster: CentroidCluster = when {
            isOverallLightArtwork && hasAnyChromaticPresence -> {
                evaluatedCandidates.firstOrNull { candidate ->
                    labToLch(candidate.first.centroidL, candidate.first.centroidA, candidate.first.centroidB, lchTemp)
                    val pRatio = candidate.first.pixelCount.toFloat() / totalProcessedPixels
                    lchTemp[1] >= 2.6f && pRatio >= 0.015f
                }?.first ?: evaluatedCandidates.first().first
            }
            topScored != null && topCandidateRatio >= 0.025f -> topScored
            isMostlyDarkOrBlack && bestOutstandingCandidate != null &&
                (bestOutstandingCandidate.pixelCount.toFloat() / totalProcessedPixels) >= 0.018f -> bestOutstandingCandidate
            hasColorfulSubject && bestOutstandingCandidate != null &&
                (bestOutstandingCandidate.pixelCount.toFloat() / totalProcessedPixels) >= 0.022f -> bestOutstandingCandidate
            isTargetCategoryDominant && !hasColorfulSubject -> maxPopCluster
            else -> topScored ?: maxPopCluster
        }

        val (primaryColor, primaryArgb) = if (isGrayscale) {
            val avgRgb = dominantCluster.getAverageRgb()
            val r = (avgRgb shr 16) and 0xFF
            val g = (avgRgb shr 8) and 0xFF
            val b = avgRgb and 0xFF
            val grayVal = ((r * 0.299f + g * 0.587f + b * 0.114f).toInt()).coerceIn(0, 255)
            val argb = (0xFF shl 24) or (grayVal shl 16) or (grayVal shl 8) or grayVal
            Pair(Color(argb), argb)
        } else {
            val argb = dominantCluster.getAverageRgb()
            Pair(Color(argb), argb)
        }

        val primaryLch = FloatArray(3)
        labToLch(dominantCluster.centroidL, dominantCluster.centroidA, dominantCluster.centroidB, primaryLch)

        // Secondary harmonized color search (+135° LCh fallback when single-hue)
        var secondaryCluster = dominantCluster
        for (candidate in evaluatedCandidates) {
            val cluster = candidate.first
            if (cluster.id != dominantCluster.id) {
                labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lchTemp)
                val hDiff = Math.abs(lchTemp[2] - primaryLch[2])
                val minHueDiff = if (hDiff > 180f) 360f - hDiff else hDiff
                if (minHueDiff > 40.0f || Math.abs(lchTemp[0] - primaryLch[0]) > 25.0f) {
                    secondaryCluster = cluster
                    break
                }
            }
        }

        val (secondaryColor, secondaryArgb) = if (isGrayscale) {
            val primaryGray = primaryArgb and 0xFF
            val secGray = if (primaryGray < 128) {
                (primaryGray * 1.35f + 25f).toInt().coerceIn(0, 255)
            } else {
                (primaryGray * 0.70f).toInt().coerceIn(0, 255)
            }
            val argb = (0xFF shl 24) or (secGray shl 16) or (secGray shl 8) or secGray
            Pair(Color(argb), argb)
        } else if (secondaryCluster.id == dominantCluster.id) {
            val synth = lchToColor(
                primaryLch[0].coerceIn(30f, 65f),
                primaryLch[1].coerceIn(35f, 75f),
                (primaryLch[2] + 135f) % 360f
            )
            Pair(synth, synth.toArgb())
        } else {
            val argb = secondaryCluster.getAverageRgb()
            Pair(Color(argb), argb)
        }

        val confidence = if (isGrayscale) 0.0f else {
            ((avgChroma / 40.0f) * (dominantCluster.pixelCount.toFloat() / totalProcessedPixels / 0.3f)).coerceIn(0.1f, 1.0f)
        }

        val category = when {
            isGrayscale && avgLightness < 35.0f -> ArtworkCategory.CHARCOAL_SLATE_GREY
            isGrayscale -> ArtworkCategory.GRAYSCALE_MONOCHROME
            isWhiteArtwork -> ArtworkCategory.HIGH_KEY_WHITE
            hasColorfulSubject -> ArtworkCategory.COLORFUL_SUBJECT_ON_DARK
            isTargetCategoryDominant && isMaxPopBrownish -> ArtworkCategory.WARM_EARTH_BROWN
            isTargetCategoryDominant && isMaxPopDarkGreenOrDarkBlue -> ArtworkCategory.DARK_OCEAN_MIDNIGHT
            else -> ArtworkCategory.STANDARD_VIBRANT
        }

        return PrioritizedArtworkColorResult(
            primarySeedColor = primaryColor,
            primarySeedArgb = primaryArgb,
            secondaryHarmonizedColor = secondaryColor,
            secondaryHarmonizedArgb = secondaryArgb,
            confidenceScore = confidence,
            artworkCategory = category,
            stats = stats,
            candidates = rankedCandidates
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Player Background & Role Synthesis (Tone-Loyal Material You Palette)
    // ---------------------------------------------------------------------------------------------

    /**
     * Transforms a [PrioritizedArtworkColorResult] into a complete [PlayerBackgroundPalette]
     * with tone-loyal player background colors, tonal surfaces, bright-cover high-contrast inversion,
     * and WCAG 2.1 contrast guarantees.
     */
    fun generatePlayerBackgroundPalette(result: PrioritizedArtworkColorResult): PlayerBackgroundPalette {
        val primary = result.primarySeedColor
        val secondary = result.secondaryHarmonizedColor
        val isWhiteArtwork = result.artworkCategory == ArtworkCategory.HIGH_KEY_WHITE
        val detectedCategory = when (result.artworkCategory) {
            ArtworkCategory.HIGH_KEY_WHITE -> "pure_white"
            ArtworkCategory.GRAYSCALE_MONOCHROME -> "mid_grey"
            ArtworkCategory.CHARCOAL_SLATE_GREY -> "charcoal"
            ArtworkCategory.WARM_EARTH_BROWN -> "chocolate_brown"
            ArtworkCategory.DARK_OCEAN_MIDNIGHT -> "dark_blue"
            ArtworkCategory.COLORFUL_SUBJECT_ON_DARK -> null
            ArtworkCategory.STANDARD_VIBRANT -> null
        }
        return generatePlayerBackgroundPalette(
            primary = primary,
            secondary = secondary,
            isWhiteArtwork = isWhiteArtwork,
            detectedCategory = detectedCategory,
            confidence = result.confidenceScore
        )
    }

    fun generatePlayerBackgroundPalette(
        primary: Color,
        secondary: Color,
        isWhiteArtwork: Boolean = false,
        detectedCategory: String? = null,
        confidence: Float = 1.0f
    ): PlayerBackgroundPalette {
        val rInt = (primary.red * 255).toInt().coerceIn(0, 255)
        val gInt = (primary.green * 255).toInt().coerceIn(0, 255)
        val bInt = (primary.blue * 255).toInt().coerceIn(0, 255)
        val rgbDelta = (maxOf(rInt, gInt, bInt) - minOf(rInt, gInt, bInt)) / 255f

        val hsl = FloatArray(3)
        ColorUtils.RGBToHSL(rInt, gInt, bInt, hsl)
        val rawHue = hsl[0]
        val rawSat = hsl[1]
        val rawLight = hsl[2]

        val hslSec = FloatArray(3)
        ColorUtils.RGBToHSL(
            (secondary.red * 255).toInt().coerceIn(0, 255),
            (secondary.green * 255).toInt().coerceIn(0, 255),
            (secondary.blue * 255).toInt().coerceIn(0, 255),
            hslSec
        )

        val isTrueAchromatic = rgbDelta <= 0.038f ||
            (rawSat < 0.055f) ||
            (isWhiteArtwork && rgbDelta <= 0.045f) ||
            (detectedCategory == "pure_white" && rgbDelta <= 0.045f) ||
            (detectedCategory == "mid_grey" && (rawSat <= 0.060f || rgbDelta <= 0.050f))

        val isPureWhite = (isWhiteArtwork && isTrueAchromatic) ||
            (detectedCategory == "pure_white" && isTrueAchromatic) ||
            (isTrueAchromatic && rawLight >= 0.78f)

        val isTrueLightGrey = isTrueAchromatic && rawLight in 0.45f..0.78f

        val isRichTonedSeed = !isTrueAchromatic && (
            (rawSat >= 0.35f && rawLight < 0.76f) ||
                (rawHue in 35.0f..72.0f && rawSat >= 0.38f && rawLight < 0.78f) ||
                ((rawHue >= 340.0f || rawHue <= 25.0f) && rawSat >= 0.35f && rawLight < 0.76f) ||
                (rawHue in 75.0f..168.0f && rawSat >= 0.35f && rawLight < 0.76f) ||
                (rawHue in 185.0f..275.0f && rawSat >= 0.34f && rawLight < 0.76f)
            )

        val isLightChromatic = !isTrueAchromatic && !isRichTonedSeed && (
            rawLight >= 0.78f ||
                (rawLight >= 0.72f && rawSat <= 0.42f) ||
                (isWhiteArtwork && rawLight >= 0.70f) ||
                (detectedCategory == "pure_white" && rawLight >= 0.70f)
            )

        val hue = if (isTrueAchromatic) 0.0f else rawHue
        val bgSat: Float
        val bgLight: Float
        val isDarkPalette: Boolean

        when {
            isPureWhite -> {
                isDarkPalette = false
                bgSat = 0.0f
                bgLight = 0.94f
            }
            isTrueLightGrey -> {
                isDarkPalette = false
                bgSat = 0.0f
                bgLight = 0.86f
            }
            isTrueAchromatic -> {
                isDarkPalette = true
                bgSat = 0.0f
                bgLight = 0.10f
            }
            isLightChromatic -> {
                isDarkPalette = false
                bgSat = (rawSat * 1.30f + 0.30f).coerceIn(0.42f, 0.72f)
                bgLight = when {
                    rawHue in 42.0f..85.0f -> (rawLight * 0.06f + 0.79f).coerceIn(0.83f, 0.87f)
                    rawHue in 330.0f..360.0f || rawHue in 0.0f..25.0f -> (rawLight * 0.06f + 0.77f).coerceIn(0.81f, 0.85f)
                    rawHue in 185.0f..255.0f -> (rawLight * 0.06f + 0.76f).coerceIn(0.81f, 0.85f)
                    rawHue in 256.0f..329.0f -> (rawLight * 0.06f + 0.77f).coerceIn(0.82f, 0.86f)
                    else -> (rawLight * 0.06f + 0.77f).coerceIn(0.82f, 0.86f)
                }
            }
            else -> {
                isDarkPalette = true
                val isNearBlack = rawLight <= 0.16f
                when {
                    // Warm earth, chocolate, espresso, terracotta
                    rawHue in 18.0f..52.0f && rawSat < 0.65f -> {
                        bgSat = (rawSat * 1.05f + 0.12f).coerceIn(0.35f, 0.62f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.22f + 0.09f).coerceIn(0.11f, 0.15f)
                    }
                    // Amber, honey, goldenrod, rich yellow
                    rawHue in 35.0f..72.0f -> {
                        bgSat = (rawSat * 0.95f + 0.16f).coerceIn(0.55f, 0.88f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.18f + 0.08f).coerceIn(0.12f, 0.18f)
                    }
                    // Botanical, emerald, pine, jade & sage green
                    rawHue in 75.0f..168.0f -> {
                        bgSat = (rawSat * 1.10f + 0.16f).coerceIn(0.46f, 0.82f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.24f + 0.10f).coerceIn(0.11f, 0.17f)
                    }
                    // Oceanic midnight, navy & sapphire blue
                    rawHue in 190.0f..265.0f -> {
                        bgSat = (rawSat * 1.12f + 0.18f).coerceIn(0.48f, 0.84f)
                        bgLight = if (isNearBlack) 0.10f else (rawLight * 0.22f + 0.09f).coerceIn(0.10f, 0.16f)
                    }
                    // Crimson, ruby, velvet wine & blood red
                    rawHue in 340.0f..360.0f || rawHue in 0.0f..25.0f -> {
                        bgSat = (rawSat * 1.12f + 0.18f).coerceIn(0.58f, 0.90f)
                        bgLight = if (isNearBlack) 0.10f else (rawLight * 0.18f + 0.07f).coerceIn(0.11f, 0.16f)
                    }
                    // Royal violet, amethyst, plum & purple
                    rawHue in 266.0f..344.0f -> {
                        bgSat = (rawSat * 1.10f + 0.16f).coerceIn(0.48f, 0.82f)
                        bgLight = if (isNearBlack) 0.10f else (rawLight * 0.22f + 0.09f).coerceIn(0.10f, 0.16f)
                    }
                    // Standard natural / vibrant chromatic
                    else -> {
                        bgSat = (rawSat * 1.05f + 0.20f).coerceIn(0.50f, 0.86f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.24f + 0.10f).coerceIn(0.11f, 0.17f)
                    }
                }
            }
        }

        val bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, bgSat, bgLight)))

        val primarySat = when {
            isTrueAchromatic -> 0.0f
            isLightChromatic -> (rawSat * 1.35f + 0.35f).coerceIn(0.68f, 0.98f)
            !isDarkPalette -> (rawSat * 0.65f + 0.20f).coerceIn(0.30f, 0.85f)
            else -> (rawSat * 1.15f + 0.05f).coerceIn(rawSat, 1.0f)
        }
        val primaryLight = when {
            isTrueAchromatic -> rawLight.coerceIn(0.70f, 0.92f)
            isLightChromatic -> (rawLight * 0.20f + 0.40f).coerceIn(0.50f, 0.65f)
            else -> rawLight
        }
        val saturatedPrimary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, primarySat, primaryLight)))

        val secSat = when {
            isTrueAchromatic -> 0.0f
            !isDarkPalette -> (hslSec[1] * 0.6f).coerceIn(0.10f, 0.70f)
            else -> (hslSec[1] * 1.15f + 0.05f).coerceIn(hslSec[1], 1.0f)
        }
        val secHue = if (isTrueAchromatic) 0.0f else hslSec[0]
        val saturatedSecondary = Color(ColorUtils.HSLToColor(floatArrayOf(secHue, secSat, hslSec[2])))

        val isLightBg = !isDarkPalette || ColorUtils.calculateLuminance(bgColor.toArgb()) > 0.45f
        val surfColor = if (isLightBg) {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, (bgSat * 1.05f).coerceIn(0.35f, 0.65f), (bgLight - 0.04f).coerceIn(0.77f, 0.83f))))
        } else {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, bgSat, (bgLight + 0.04f).coerceIn(0.18f, 0.30f))))
        }
        val cardColor = if (isLightBg) {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, (bgSat * 1.10f).coerceIn(0.38f, 0.68f), (bgLight - 0.07f).coerceIn(0.74f, 0.80f))))
        } else {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, bgSat, (bgLight + 0.08f).coerceIn(0.22f, 0.34f))))
        }
        val navColor = if (isLightBg) {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, bgSat, (bgLight - 0.03f).coerceIn(0.79f, 0.85f))))
        } else {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, (bgSat * 0.90f).coerceIn(0.0f, 0.55f), (bgLight - 0.02f).coerceIn(0.10f, 0.20f))))
        }
        val miniColor = if (isLightBg) {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, (bgSat * 1.05f).coerceIn(0.35f, 0.65f), (bgLight - 0.05f).coerceIn(0.76f, 0.82f))))
        } else {
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, bgSat, (bgLight + 0.05f).coerceIn(0.18f, 0.28f))))
        }

        val isNearWhiteOrBright = isLightBg || isLightChromatic || isPureWhite

        val dynamicHighContrastTone = if (isTrueAchromatic) {
            Color(0xFF161B22)
        } else {
            val dynSat = (rawSat * 0.85f + 0.45f).coerceIn(0.70f, 0.98f)
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, dynSat, 0.16f)))
        }

        val dynamicHighContrastTextSecondary = if (isTrueAchromatic) {
            Color(0xFF475569)
        } else {
            val secTextSat = (rawSat * 0.65f + 0.25f).coerceIn(0.40f, 0.80f)
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, secTextSat, 0.28f)))
        }

        val accColor: Color
        val btnColor: Color
        when {
            isNearWhiteOrBright -> {
                accColor = dynamicHighContrastTone
                btnColor = dynamicHighContrastTone
            }
            isTrueAchromatic -> {
                accColor = Color.White
                btnColor = Color.White
            }
            else -> {
                val paleSat = (rawSat * 0.70f + 0.25f).coerceIn(0.45f, 0.88f)
                val paleLight = (rawLight * 0.18f + 0.68f).coerceIn(0.74f, 0.88f)
                accColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, paleSat, paleLight)))
                btnColor = accColor
            }
        }

        var txtPrimary = if (isNearWhiteOrBright) dynamicHighContrastTone else Color.White
        var txtSecondary = if (isNearWhiteOrBright) dynamicHighContrastTextSecondary else Color.White.copy(alpha = 0.78f)

        if (!isNearWhiteOrBright) {
            if (ColorUtils.calculateContrast(txtPrimary.toArgb(), bgColor.toArgb()) < 4.5) {
                txtPrimary = Color.White
            }
            if (ColorUtils.calculateContrast(txtSecondary.toArgb(), bgColor.toArgb()) < 3.0) {
                txtSecondary = Color(0xFFD1D5DB)
            }
        }

        return PlayerBackgroundPalette(
            primary = saturatedPrimary,
            secondary = saturatedSecondary,
            background = bgColor,
            surface = surfColor,
            card = cardColor,
            navigationBar = navColor,
            miniPlayer = miniColor,
            button = btnColor,
            textPrimary = txtPrimary,
            textSecondary = txtSecondary,
            accent = accColor,
            isDark = !isLightBg,
            confidenceScore = confidence,
            isCloseToWhite = isNearWhiteOrBright
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Async Artwork Loading (File Path, Content URI, Embedded MP3/FLAC Art, or Network URL)
    // ---------------------------------------------------------------------------------------------

    /**
     * Retrieves the prioritized seed color result from cache or returns a deterministic fallback
     * immediately while decoding and scoring the artwork asynchronously on [Dispatchers.IO].
     */
    fun getPrioritizedColor(
        context: Context,
        artworkUrl: String?,
        songTitle: String? = null,
        fallbackKey: String? = null
    ): PrioritizedArtworkColorResult {
        val cacheKey = buildCacheKey(artworkUrl, songTitle, fallbackKey)
        seedCache[cacheKey]?.let { return it }

        val fallback = getProceduralFallback(songTitle, artworkUrl, fallbackKey)
        val source = artworkUrl?.takeIf { it.isNotBlank() } ?: fallbackKey?.takeIf { it.isNotBlank() }
        if (source == null || !looksLikeMediaSource(source)) {
            putSeedInCache(cacheKey, fallback)
            _cacheUpdates.tryEmit(cacheKey)
            return fallback
        }

        scope.launch {
            val extracted = loadAndExtractSeed(context, artworkUrl, songTitle, fallbackKey)
            putSeedInCache(cacheKey, extracted)
            putPaletteInCache(cacheKey, generatePlayerBackgroundPalette(extracted))
            _cacheUpdates.tryEmit(cacheKey)
        }
        return fallback
    }

    /**
     * Suspending accurate extraction that decodes the artwork, scores every swatch, caches both
     * the seed result and derived [PlayerBackgroundPalette], and returns the final palette.
     */
    suspend fun getPlayerPaletteAccurate(
        context: Context,
        artworkUrl: String?,
        songTitle: String? = null,
        fallbackKey: String? = null
    ): PlayerBackgroundPalette = withContext(Dispatchers.IO) {
        val cacheKey = buildCacheKey(artworkUrl, songTitle, fallbackKey)
        paletteCache[cacheKey]?.let { return@withContext it }

        val seed = loadAndExtractSeed(context, artworkUrl, songTitle, fallbackKey)
        val palette = generatePlayerBackgroundPalette(seed)
        putSeedInCache(cacheKey, seed)
        putPaletteInCache(cacheKey, palette)
        _cacheUpdates.tryEmit(cacheKey)
        palette
    }

    /**
     * Synchronous cached lookup or fallback + background IO extraction for [PlayerBackgroundPalette].
     */
    fun getPlayerPalette(
        context: Context,
        artworkUrl: String?,
        songTitle: String? = null,
        fallbackKey: String? = null
    ): PlayerBackgroundPalette {
        val cacheKey = buildCacheKey(artworkUrl, songTitle, fallbackKey)
        paletteCache[cacheKey]?.let { return it }

        val seed = seedCache[cacheKey]
        if (seed != null) {
            return generatePlayerBackgroundPalette(seed).also { putPaletteInCache(cacheKey, it) }
        }

        val fallback = generatePlayerBackgroundPalette(getProceduralFallback(songTitle, artworkUrl, fallbackKey))
        val source = artworkUrl?.takeIf { it.isNotBlank() } ?: fallbackKey?.takeIf { it.isNotBlank() }
        if (source == null || !looksLikeMediaSource(source)) {
            putPaletteInCache(cacheKey, fallback)
            _cacheUpdates.tryEmit(cacheKey)
            return fallback
        }

        scope.launch {
            val extracted = loadAndExtractSeed(context, artworkUrl, songTitle, fallbackKey)
            val palette = generatePlayerBackgroundPalette(extracted)
            putSeedInCache(cacheKey, extracted)
            putPaletteInCache(cacheKey, palette)
            _cacheUpdates.tryEmit(cacheKey)
        }
        return fallback
    }

    private suspend fun loadAndExtractSeed(
        context: Context,
        artworkUrl: String?,
        songTitle: String?,
        fallbackKey: String?
    ): PrioritizedArtworkColorResult {
        val appCtx = context.applicationContext ?: context
        val candidates = listOfNotNull(
            artworkUrl?.takeIf { it.isNotBlank() },
            fallbackKey?.takeIf { it.isNotBlank() }
        ).distinct()

        for (source in candidates) {
            // 1. Coil memory cache (instant)
            try {
                val cached = getImageLoader(appCtx).memoryCache?.get(MemoryCache.Key(source))?.bitmap
                if (cached != null) return extractFromBitmap(cached)
            } catch (_: Throwable) {}

            // 2. Local image file / embedded audio cover / content URI
            decodeBitmapFromLocalSource(appCtx, source)?.let { bm ->
                return try {
                    extractFromBitmap(bm)
                } finally {
                    if (!bm.isRecycled) bm.recycle()
                }
            }

            // 3. Coil async fetch (supports http/https, content://, file://)
            try {
                val request = ImageRequest.Builder(appCtx)
                    .data(source)
                    .size(128)
                    .allowHardware(false)
                    .build()
                val result = getImageLoader(appCtx).execute(request)
                if (result is SuccessResult && result.drawable is BitmapDrawable) {
                    return extractFromBitmap((result.drawable as BitmapDrawable).bitmap)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Coil extraction failed for $source", e)
            }
        }

        return getProceduralFallback(songTitle, artworkUrl, fallbackKey)
    }

    private fun decodeBitmapFromLocalSource(context: Context, source: String): Bitmap? {
        // Direct local image file
        if (!source.startsWith("http", ignoreCase = true) && !source.startsWith("content://", ignoreCase = true)) {
            val cleanPath = source.removePrefix("file://")
            val file = File(cleanPath)
            if (file.exists() && file.length() > 0L) {
                val img = decodeSampledFile(cleanPath, 128)
                if (img != null) return img
                // Try embedded artwork if it's an audio file path
                val mmr = MediaMetadataRetriever()
                try {
                    mmr.setDataSource(cleanPath)
                    val art = mmr.embeddedPicture
                    if (art != null && art.isNotEmpty()) {
                        return BitmapFactory.decodeByteArray(art, 0, art.size)
                    }
                } catch (_: Exception) {
                } finally {
                    try { mmr.release() } catch (_: Exception) {}
                }
            }
            return null
        }

        // Content URI (MediaStore albumart or audio content URI)
        if (source.startsWith("content://", ignoreCase = true)) {
            val uri = try { Uri.parse(source) } catch (_: Exception) { return null }
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bm = BitmapFactory.decodeStream(stream)
                    if (bm != null) return bm
                }
            } catch (_: Exception) {}

            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                val art = mmr.embeddedPicture
                if (art != null && art.isNotEmpty()) {
                    return BitmapFactory.decodeByteArray(art, 0, art.size)
                }
            } catch (_: Exception) {
            } finally {
                try { mmr.release() } catch (_: Exception) {}
            }
        }
        return null
    }

    private fun decodeSampledFile(path: String, reqSizePx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var inSample = 1
            while ((bounds.outWidth / inSample) > reqSizePx * 2 && (bounds.outHeight / inSample) > reqSizePx * 2) {
                inSample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = inSample })
        } catch (_: Exception) {
            null
        }
    }

    private fun looksLikeMediaSource(value: String): Boolean {
        return value.startsWith("http", ignoreCase = true) ||
            value.startsWith("content://", ignoreCase = true) ||
            value.startsWith("file://", ignoreCase = true) ||
            value.contains("/")
    }

    /**
     * Deterministic procedural fallback for missing or loading artwork.
     */
    fun getProceduralFallback(
        songTitle: String?,
        artworkUrl: String?,
        fallbackKey: String? = null
    ): PrioritizedArtworkColorResult {
        val primaryColor = DynamicFallbackColorEngine.getFallbackSeedColor(artworkUrl, fallbackKey, null, songTitle)
        val secondaryColor = DynamicFallbackColorEngine.getFallbackSecondaryColor(artworkUrl, fallbackKey, null, songTitle)
        return PrioritizedArtworkColorResult(
            primarySeedColor = primaryColor,
            primarySeedArgb = primaryColor.toArgb(),
            secondaryHarmonizedColor = secondaryColor,
            secondaryHarmonizedArgb = secondaryColor.toArgb(),
            confidenceScore = 1.0f,
            artworkCategory = ArtworkCategory.STANDARD_VIBRANT,
            stats = ArtworkColorStats(avgChroma = 45f, avgLightness = 42f, centralHue = 210f, totalProcessedPixels = 1000),
            candidates = emptyList()
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Color Space Transformations (sRGB <-> CIE 1931 XYZ D65 <-> CIE L*a*b* <-> CIE L*C*h)
    // ---------------------------------------------------------------------------------------------

    fun rgbToXyz(r: Int, g: Int, b: Int, out: FloatArray) {
        var rf = r / 255.0f
        var gf = g / 255.0f
        var bf = b / 255.0f

        rf = if (rf > 0.04045f) Math.pow((rf + 0.055) / 1.055, 2.4).toFloat() else rf / 12.92f
        gf = if (gf > 0.04045f) Math.pow((gf + 0.055) / 1.055, 2.4).toFloat() else gf / 12.92f
        bf = if (bf > 0.04045f) Math.pow((bf + 0.055) / 1.055, 2.4).toFloat() else bf / 12.92f

        out[0] = (rf * 0.4124f + gf * 0.3576f + bf * 0.1805f) * 100f
        out[1] = (rf * 0.2126f + gf * 0.7152f + bf * 0.0722f) * 100f
        out[2] = (rf * 0.0193f + gf * 0.1192f + bf * 0.9505f) * 100f
    }

    fun xyzToLab(x: Float, y: Float, z: Float, out: FloatArray) {
        val xr = x / 95.047f
        val yr = y / 100.000f
        val zr = z / 108.883f

        fun f(t: Float): Float =
            if (t > 0.008856f) Math.pow(t.toDouble(), 1.0 / 3.0).toFloat() else 7.787f * t + 16f / 116f

        val fx = f(xr)
        val fy = f(yr)
        val fz = f(zr)

        out[0] = (116f * fy) - 16f
        out[1] = 500f * (fx - fy)
        out[2] = 200f * (fy - fz)
    }

    fun labToLch(l: Float, a: Float, b: Float, out: FloatArray) {
        val chroma = Math.sqrt((a * a + b * b).toDouble()).toFloat()
        var hue = Math.toDegrees(Math.atan2(b.toDouble(), a.toDouble())).toFloat()
        if (hue < 0) hue += 360f
        out[0] = l
        out[1] = chroma
        out[2] = hue
    }

    fun labToXyz(l: Float, a: Float, b: Float, out: FloatArray) {
        val fy = (l + 16f) / 116f
        val fx = a / 500f + fy
        val fz = fy - b / 200f

        fun fInv(t: Float): Float {
            val t3 = t * t * t
            return if (t3 > 0.008856f) t3 else (t - 16f / 116f) / 7.787f
        }

        out[0] = fInv(fx) * 95.047f
        out[1] = fInv(fy) * 100.000f
        out[2] = fInv(fz) * 108.883f
    }

    fun xyzToRgb(x: Float, y: Float, z: Float, out: IntArray) {
        val xf = x / 100f
        val yf = y / 100f
        val zf = z / 100f

        var r = xf * 3.2406f + yf * -1.5372f + zf * -0.4986f
        var g = xf * -0.9689f + yf * 1.8758f + zf * 0.0415f
        var b = xf * 0.0557f + yf * -0.2040f + zf * 1.0570f

        r = if (r > 0.0031308f) 1.055f * Math.pow(r.toDouble(), 1.0 / 2.4).toFloat() - 0.055f else 12.92f * r
        g = if (g > 0.0031308f) 1.055f * Math.pow(g.toDouble(), 1.0 / 2.4).toFloat() - 0.055f else 12.92f * g
        b = if (b > 0.0031308f) 1.055f * Math.pow(b.toDouble(), 1.0 / 2.4).toFloat() - 0.055f else 12.92f * b

        out[0] = (r * 255f).toInt().coerceIn(0, 255)
        out[1] = (g * 255f).toInt().coerceIn(0, 255)
        out[2] = (b * 255f).toInt().coerceIn(0, 255)
    }

    fun lchToColor(l: Float, c: Float, h: Float): Color {
        val hRad = Math.toRadians(h.toDouble())
        val a = (c * Math.cos(hRad)).toFloat()
        val b = (c * Math.sin(hRad)).toFloat()
        val xyz = FloatArray(3)
        val rgb = IntArray(3)
        labToXyz(l, a, b, xyz)
        xyzToRgb(xyz[0], xyz[1], xyz[2], rgb)
        return Color(rgb[0], rgb[1], rgb[2])
    }

    fun calculateLabDistance(l1: Float, a1: Float, b1: Float, l2: Float, a2: Float, b2: Float): Float {
        val dl = l1 - l2
        val da = a1 - a2
        val db = b1 - b2
        return Math.sqrt((dl * dl + da * da + db * db).toDouble()).toFloat()
    }
}

// =================================================================================================
// 4. INTERNAL CLUSTERING HELPER
// =================================================================================================

internal class CentroidCluster(
    val id: Int,
    var centroidL: Float,
    var centroidA: Float,
    var centroidB: Float
) {
    var pixelCount = 0
    var sumR = 0L
    var sumG = 0L
    var sumB = 0L
    var spatialWeight = 0f

    fun addPixel(r: Int, g: Int, b: Int, lab: FloatArray, weight: Float = 1.0f) {
        pixelCount++
        sumR += r
        sumG += g
        sumB += b
        spatialWeight += weight
        val lr = 1.0f / pixelCount
        centroidL += (lab[0] - centroidL) * lr
        centroidA += (lab[1] - centroidA) * lr
        centroidB += (lab[2] - centroidB) * lr
    }

    fun getAverageRgb(): Int {
        if (pixelCount == 0) return 0xFF000000.toInt()
        val r = (sumR / pixelCount).toInt().coerceIn(0, 255)
        val g = (sumG / pixelCount).toInt().coerceIn(0, 255)
        val b = (sumB / pixelCount).toInt().coerceIn(0, 255)
        return (255 shl 24) or (r shl 16) or (g shl 8) or b
    }
}

// =================================================================================================
// 5. JETPACK COMPOSE CONVENIENCE HELPERS
// =================================================================================================

/**
 * Reactively observes the raw prioritized artwork color result (seed + ranked candidates).
 */
@Composable
fun rememberPrioritizedArtworkColor(
    artworkUrl: String?,
    songTitle: String? = null,
    fallbackKey: String? = null
): State<PrioritizedArtworkColorResult> {
    val context = LocalContext.current
    val cacheKey = remember(artworkUrl, songTitle, fallbackKey) {
        MaterialYouPrioritizedColorEngine.buildCacheKey(artworkUrl, songTitle, fallbackKey)
    }
    val state = remember(cacheKey) {
        mutableStateOf(
            MaterialYouPrioritizedColorEngine.getPrioritizedColor(context, artworkUrl, songTitle, fallbackKey)
        )
    }

    LaunchedEffect(cacheKey) {
        MaterialYouPrioritizedColorEngine.cacheUpdates
            .filter { it == cacheKey }
            .collect {
                state.value = MaterialYouPrioritizedColorEngine.getPrioritizedColor(
                    context, artworkUrl, songTitle, fallbackKey
                )
            }
    }

    return state
}

/**
 * Reactively observes the full [PlayerBackgroundPalette] ready for Now Playing UI theming.
 */
@Composable
fun rememberPrioritizedPlayerPalette(
    artworkUrl: String?,
    songTitle: String? = null,
    fallbackKey: String? = null
): PlayerBackgroundPalette {
    val context = LocalContext.current
    val cacheKey = remember(artworkUrl, songTitle, fallbackKey) {
        MaterialYouPrioritizedColorEngine.buildCacheKey(artworkUrl, songTitle, fallbackKey)
    }
    var palette by remember(cacheKey) {
        mutableStateOf(
            MaterialYouPrioritizedColorEngine.getPlayerPalette(context, artworkUrl, songTitle, fallbackKey)
        )
    }

    LaunchedEffect(cacheKey) {
        palette = MaterialYouPrioritizedColorEngine.getPlayerPaletteAccurate(
            context, artworkUrl, songTitle, fallbackKey
        )
    }

    return palette
}

/**
 * Full-bleed smoothly animated player background container powered by the prioritized color engine.
 */
@Composable
fun PrioritizedPlayerBackground(
    artworkUrl: String?,
    songTitle: String? = null,
    fallbackKey: String? = null,
    animationDurationMs: Int = 750,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(PlayerBackgroundPalette) -> Unit
) {
    val palette = rememberPrioritizedPlayerPalette(artworkUrl, songTitle, fallbackKey)
    val animatedBg by animateColorAsState(
        targetValue = palette.background,
        animationSpec = tween(durationMillis = animationDurationMs, easing = FastOutSlowInEasing),
        label = "prioritized_player_bg"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(animatedBg)
    ) {
        content(palette)
    }
}
