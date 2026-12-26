package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * =================================================================================================
 * MATERIAL YOU ARTWORK COLOR PRIORITIZATION & SCORING ENGINE
 * =================================================================================================
 *
 * Dedicated standalone extraction and scoring engine.
 * Contains ONLY the mathematical transformations, color spaces, two-pass quantization, circular
 * hue statistics, category detection, and multi-factor prioritization scoring algorithms.
 *
 * Excludes all NowPlaying screens, UI element layouts, sliders, and player decorations.
 * Provides pure, deterministic prioritized seed colors for use as the primary scoring Material You
 * seed in any Android / Jetpack Compose application.
 *
 * Pipeline:
 * 1. Image Scaling & Boundary Exclusion (48x48 with 8% margin crop)
 * 2. Color Space Conversion: sRGB -> CIE 1931 XYZ (D65) -> CIE L*a*b* -> CIE L*C*h
 * 3. Pass 1: Celebi Leader-Based Seeding (Delta E Lab < 15.0f, max 48 centroids)
 * 4. Pass 2: WSMeans Centroid Refinement (2 iterations of reassignment)
 * 5. Artwork Saliency & Category Detection:
 *    - Centralized Hue (Circular Mean atan2(sumSin, sumCos))
 *    - Target Categories: Warm Earth/Brown, Ash/Charcoal Slate, Midnight Dark Ocean/Forest
 *    - High-contrast Subject Rarity & Dark Background Subject Isolation
 * 6. Mathematical Scoring Equation:
 *    Score = (p*5.0*0.5 + chromaFactor*hueFactor*0.5) * sizePenalty * lightnessPenalty * blueBoost * dominanceBoost
 * 7. Harmonized Secondary Seed Selection (+135 deg chromatic offset safeguard)
 * =================================================================================================
 */

// =================================================================================================
// DATA MODELS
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
 * Global statistical metrics computed across the quantified artwork pixels.
 */
@Immutable
data class ArtworkColorStats(
    val avgChroma: Float,
    val avgLightness: Float,
    val centralHue: Float,
    val totalProcessedPixels: Int
)

/**
 * Quantized swatch cluster with its perceptual color space coordinates, population metrics,
 * and individual scoring factors.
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
 * Complete result produced by the Prioritized Color Engine for a given artwork.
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
 * Deterministic procedural fallback color engine ensuring fallback artworks and palette generation
 * share the exact same mathematical seed color and hue.
 */
object DynamicFallbackColorEngine {
    // 12 curated vibrant, distinctive music genre hues:
    // Purple (275°), Cobalt (215°), Jade Green (140°), Amber (40°), Velvet Rose (340°),
    // Emerald Teal (175°), Electric Violet (255°), Sunset Coral (18°), Aqua Cyan (195°),
    // Magenta (310°), Goldenrod (52°), Royal Blue (235°)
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
            else -> "aurum_default_fallback"
        }
    }

    fun getFallbackSeedColor(
        artworkPath: String?,
        fallbackFilePath: String? = null,
        fallbackContentUri: String? = null,
        songTitle: String? = null
    ): Color {
        val key = getFallbackKey(artworkPath, fallbackFilePath, fallbackContentUri, songTitle)
        if (key == "Default" || key == "aurum_default_fallback" || key == "default_fallback_palette") {
            return Color(0xFFDC2626)
        }
        val hash = kotlin.math.abs(key.hashCode())
        val hue = HUE_PALETTE[hash % HUE_PALETTE.size]
        val sat = 0.78f
        val light = 0.42f
        return Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hue, sat, light)))
    }

    fun getFallbackSecondaryColor(
        artworkPath: String?,
        fallbackFilePath: String? = null,
        fallbackContentUri: String? = null,
        songTitle: String? = null
    ): Color {
        val key = getFallbackKey(artworkPath, fallbackFilePath, fallbackContentUri, songTitle)
        if (key == "Default" || key == "aurum_default_fallback" || key == "default_fallback_palette") {
            return Color(0xFFEF4444)
        }
        val hash = kotlin.math.abs(key.hashCode())
        val baseHue = HUE_PALETTE[hash % HUE_PALETTE.size]
        val secondaryHue = (baseHue + 38f) % 360f
        val sat = 0.72f
        val light = 0.48f
        return Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(secondaryHue, sat, light)))
    }
}

// =================================================================================================
// CORE SCORING & EXTRACTION ENGINE
// =================================================================================================

object MaterialYouPrioritizedColorEngine {

    private val cache = ConcurrentHashMap<String, PrioritizedArtworkColorResult>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _cacheUpdates = MutableSharedFlow<String>(
        extraBufferCapacity = 128,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
    )
    val cacheUpdates = _cacheUpdates.asSharedFlow()

    @Volatile
    private var imageLoaderInstance: ImageLoader? = null

    private fun getImageLoader(context: Context): ImageLoader {
        return imageLoaderInstance ?: synchronized(this) {
            imageLoaderInstance ?: ImageLoader.Builder(context.applicationContext).build().also {
                imageLoaderInstance = it
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Public API Methods
    // ---------------------------------------------------------------------------------------------

    /**
     * Synchronously extracts the prioritized color result directly from an in-memory Android Bitmap.
     * This is the pure mathematical core of the engine.
     */
    fun extractFromBitmap(bitmap: Bitmap): PrioritizedArtworkColorResult {
        val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, false)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        // 8% margin exclusion (removes outer border artifacts, vinyl jacket rings, letterboxing)
        val marginX = (w * 0.08f).toInt()
        val marginY = (h * 0.08f).toInt()

        val clusters = mutableListOf<CentroidCluster>()
        var clusterIdCounter = 0
        val clusteringThreshold = 15.0f // Delta E Lab distance threshold
        var totalProcessedPixels = 0

        val xyzTemp = FloatArray(3)
        val labTemp = FloatArray(3)

        // -----------------------------------------------------------------------------------------
        // Pass 1: Celebi Leader-Based Seeding with Spatial Saliency
        // -----------------------------------------------------------------------------------------
        for (y in marginY until (h - marginY)) {
            for (x in marginX until (w - marginX)) {
                val colorInt = pixels[y * w + x]
                val r = (colorInt shr 16) and 0xFF
                val g = (colorInt shr 8) and 0xFF
                val b = colorInt and 0xFF

                rgbToXyz(r, g, b, xyzTemp)
                xyzToLab(xyzTemp[0], xyzTemp[1], xyzTemp[2], labTemp)
                totalProcessedPixels++

                // Spatial center proximity calculation (focal subjects receive higher saliency weight)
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

                // In high-lightness regions, tighter threshold ensures distinct pastel hues remain separate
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

        // -----------------------------------------------------------------------------------------
        // Pass 2: WSMeans Centroid Refinement (2 Iterations) with Spatial Saliency Tracking
        // -----------------------------------------------------------------------------------------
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

        // -----------------------------------------------------------------------------------------
        // Global Artwork Statistics, Multimodal Hue Distribution & Circular Hue Mean
        // -----------------------------------------------------------------------------------------
        var totalChroma = 0f
        var totalL = 0f
        var weightSum = 0f
        var sumSin = 0f
        var sumCos = 0f
        var chromaticWeightSum = 0f
        val hueHistogram = FloatArray(12) // 12 bins of 30 degrees each

        clusters.forEach { cluster ->
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels
            if (p >= 0.005f) {
                val lch = FloatArray(3)
                labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
                totalChroma += lch[1] * p
                totalL += lch[0] * p
                weightSum += p
                
                // Only clusters with authentic chromaticity contribute to circular hue mean & histogram
                if (lch[1] >= 2.6f) {
                    val chromaWeight = p * (lch[1] - 1.5f).coerceAtLeast(0.5f)
                    val hRad = Math.toRadians(lch[2].toDouble()).toFloat()
                    sumSin += Math.sin(hRad.toDouble()).toFloat() * chromaWeight
                    sumCos += Math.cos(hRad.toDouble()).toFloat() * chromaWeight
                    chromaticWeightSum += chromaWeight

                    val bin = ((lch[2] % 360f + 360f) % 360f / 30.0f).toInt().coerceIn(0, 11)
                    hueHistogram[bin] += chromaWeight
                }
            }
        }

        val avgChroma = if (weightSum > 0f) totalChroma / weightSum else 0f
        val avgLightness = if (weightSum > 0f) totalL / weightSum else 50f
        val centralHue = if (chromaticWeightSum > 0f && (Math.abs(sumSin) > 1e-4 || Math.abs(sumCos) > 1e-4)) {
            var h = Math.toDegrees(Math.atan2(sumSin.toDouble(), sumCos.toDouble())).toFloat()
            if (h < 0) h += 360f
            h
        } else 0f

        val maxBinWeight = hueHistogram.maxOrNull() ?: 0f

        val stats = ArtworkColorStats(avgChroma, avgLightness, centralHue, totalProcessedPixels)

        // -----------------------------------------------------------------------------------------
        // Category Saliency & Target Dominance Detection
        // -----------------------------------------------------------------------------------------
        val maxPopCluster = clusters.maxByOrNull { it.pixelCount } ?: clusters.first()
        val maxPopLch = FloatArray(3)
        labToLch(maxPopCluster.centroidL, maxPopCluster.centroidA, maxPopCluster.centroidB, maxPopLch)
        val maxPopL = maxPopLch[0]
        val maxPopC = maxPopLch[1]
        val maxPopH = maxPopLch[2]
        val maxPopRatio = maxPopCluster.pixelCount.toFloat() / totalProcessedPixels

        val isOverallLightArtwork = (avgLightness >= 58.0f || maxPopL >= 62.0f)
        val hasAnyChromaticPresence = clusters.any { cluster ->
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val c = lch[1]
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels
            p >= 0.003f && c >= 2.6f
        }

        val isMaxPopBrownish = (maxPopH in 18.0f..65.0f) && (maxPopL in 8.0f..65.0f) && (maxPopC in 4.0f..50.0f)
        val isMaxPopDarkGreenOrDarkBlue = (maxPopH in 75.0f..285.0f) && (maxPopL in 5.0f..55.0f) && (maxPopC >= 4.0f)

        val outstandingCandidates = clusters.filter { cluster ->
            if (cluster.id == maxPopCluster.id) return@filter false
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val cl = lch[0]; val cc = lch[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            // Filter out tiny text, parental advisory tags, and logo artifacts (minimum 2% population)
            cp >= 0.020f && cc >= 12.0f && cl in 12.0f..85.0f
        }

        val bestOutstandingCandidate = outstandingCandidates.maxByOrNull { cluster ->
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val cl = lch[0]; val cc = lch[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            val lightnessSuitability = 1.0f - Math.abs(cl - 50.0f) / 100.0f
            val sizeWeight = Math.sqrt(cp.toDouble()).toFloat()
            val spatialBonus = (cluster.spatialWeight / cluster.pixelCount.coerceAtLeast(1)).coerceIn(0.8f, 1.25f)
            cc * lightnessSuitability * sizeWeight * spatialBonus
        }

        val hasColorfulSubject = clusters.any { cluster ->
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val cl = lch[0]; val cc = lch[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            // Substantial subject presence, not tiny text or logos
            cp >= 0.024f && cc >= 14.0f && cl >= 16.0f
        }

        // True target categories require authentic chromatic character - never grey ash
        val isTargetCategoryDominant = (isMaxPopBrownish || isMaxPopDarkGreenOrDarkBlue) && maxPopRatio >= 0.25f && !hasColorfulSubject

        val isMaxPopDarkBlue = (maxPopH in 190.0f..285.0f) && (maxPopL in 5.0f..50.0f) && (maxPopC >= 7.0f)
        val isMostlyDarkOrBlack = (maxPopL < 22.0f || (maxPopL < 30.0f && maxPopC < 12.0f)) && !isMaxPopDarkBlue && !isTargetCategoryDominant

        val isGrayscale = (!hasAnyChromaticPresence && avgChroma < 2.8f && maxPopC < 3.2f) && !(isMostlyDarkOrBlack && bestOutstandingCandidate != null) && !hasColorfulSubject
        // True white artworks are strictly achromatic (near-zero chroma across all metrics and NO chromatic presence)
        val isWhiteArtwork = (avgLightness >= 78.0f && avgChroma < 2.8f && maxPopC < 3.2f && !hasAnyChromaticPresence)

        // -----------------------------------------------------------------------------------------
        // Mathematical Prioritization Scoring Formula (High Visual Intelligence & Tone Loyalty)
        // -----------------------------------------------------------------------------------------
        val evaluatedCandidates = clusters.map { cluster ->
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val l = lch[0]; val c = lch[1]; val h = lch[2]
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels

            // Multimodal hue resonance + circular Gaussian distribution
            val bin = ((h % 360f + 360f) % 360f / 30.0f).toInt().coerceIn(0, 11)
            val binWeight = hueHistogram[bin] + 0.45f * (hueHistogram[(bin + 11) % 12] + hueHistogram[(bin + 1) % 12])
            val multimodalFactor = if (maxBinWeight > 0.001f) (binWeight / maxBinWeight).coerceIn(0.30f, 1.0f) else 1.0f

            val hDiff = Math.abs(h - centralHue)
            val circularHueDiff = if (hDiff > 180f) 360f - hDiff else hDiff
            val gaussianHueFactor = if (c < 2.6f) 0.1f else Math.exp(-Math.pow(circularHueDiff.toDouble(), 2.0) / (2.0 * Math.pow(55.0, 2.0))).toFloat()
            val hueFactor = if (c < 2.6f) 0.1f else maxOf(multimodalFactor, gaussianHueFactor)

            // Tone Loyalty Classifications Across All Color Groups:
            val isWarmEarthTone = (h in 18.0f..56.0f) && (l in 14.0f..60.0f) && (c in 6.0f..38.0f)
            val isLushGreen = (h in 75.0f..168.0f) && (l in 15.0f..65.0f) && (c >= 8.0f)
            val isOceanicBlue = (h in 190.0f..275.0f) && (l in 8.0f..58.0f) && (c >= 7.0f)
            val isVelvetRed = ((h in 342.0f..360.0f) || (h in 0.0f..24.0f)) && (l in 14.0f..60.0f) && (c >= 9.0f)
            val isRoyalPurple = (h in 275.0f..342.0f) && (l in 14.0f..60.0f) && (c >= 9.0f)
            val isAmberGold = (h in 38.0f..70.0f) && (l in 28.0f..75.0f) && (c >= 12.0f)
            val isRichYellowGold = (h in 36.0f..70.0f) && (l in 25.0f..74.0f) && (c >= 12.0f)
            val isPaleChromaticCluster = isOverallLightArtwork && (c >= 2.6f)

            // Perceptually calibrated Chroma Factor preserving natural saturation of each hue group:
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

            // Population weighting with prominence rewards:
            val populationFactor = if (isPaleChromaticCluster) {
                Math.sqrt(p.toDouble()).toFloat() * 3.5f
            } else {
                (p * 4.5f).coerceIn(0.1f, 4.0f)
            }

            // Multi-Factor Small Text & Logo Suppression:
            // Prevents tiny typography, parental advisory boxes, record label marks and pixel noise from hijacking the palette
            val sizePenalty = when {
                p < 0.008f -> 0.02f // Sub-0.8% clusters (~18 px): tiny letters, dots, artifacts
                p < 0.016f -> (p / 0.016f) * (p / 0.016f) * 0.22f // 0.8%..1.6% clusters: small text, fine logos
                p < 0.028f -> (p / 0.028f).coerceIn(0.22f, 1.0f) // 1.6%..2.8% clusters: moderate badges
                else -> 1.0f // 2.8%+ clusters: genuine subjects, backdrops, and atmospheric fields
            }

            // Spatial Saliency & Prominence Balance:
            // Center focal subjects receive a modest focal weight, but prominent, consistent, outstandingly rich colors
            // outside the focal center (backdrops, atmosphere, expansive visual tone) are affirmatively prioritized!
            val isProminentAndRich = p >= 0.055f && c >= 14.0f
            val isOutstandinglyRichOuter = p >= 0.080f && c >= 18.0f
            val avgSpatialWeight = if (cluster.pixelCount > 0) cluster.spatialWeight / cluster.pixelCount else 1.0f
            val spatialSaliency = when {
                isOutstandinglyRichOuter -> 1.15f // Outstandingly rich outer color with strong prominence & consistency
                isProminentAndRich -> 1.02f // Consistent rich field outside or across subject
                else -> avgSpatialWeight.coerceIn(0.75f, 1.25f)
            }

            // Balanced Multi-Factor Outer Richness & Prominence Boost:
            val prominentRichBoost = if (isProminentAndRich) {
                1.0f + (p * 3.8f).coerceAtMost(1.9f) * (c / 26.0f).coerceIn(0.7f, 2.0f)
            } else 1.0f

            // Refined Lightness Penalty: respects naturally deep blues, reds, and earth tones without muddying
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
                    sizePenalty * lightnessPenalty * spatialSaliency * blueBoost * earthBoost * greenBoost * yellowBoost * redBoost * dominanceBoost * paleSeedBoost * prominentRichBoost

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

        // -----------------------------------------------------------------------------------------
        // Prioritized Seed Selection Decision Tree (Balanced Multi-Factor Logic)
        // -----------------------------------------------------------------------------------------
        val topScored = evaluatedCandidates.firstOrNull()?.first
        val topCandidateRatio = topScored?.let { it.pixelCount.toFloat() / totalProcessedPixels } ?: 0f

        val dominantCluster: CentroidCluster = when {
            isOverallLightArtwork && hasAnyChromaticPresence -> {
                // In almost white / close to white colored artworks with authentic seed color:
                // Pick the top chromatic candidate, never falling back to achromatic white
                evaluatedCandidates.firstOrNull { candidate ->
                    val lch = FloatArray(3)
                    labToLch(candidate.first.centroidL, candidate.first.centroidA, candidate.first.centroidB, lch)
                    val pRatio = candidate.first.pixelCount.toFloat() / totalProcessedPixels
                    lch[1] >= 2.6f && pRatio >= 0.015f
                }?.first ?: evaluatedCandidates.first().first
            }
            // If top candidate has strong prominence and richness (even if outside center), respect the balanced multi-factor score!
            topScored != null && topCandidateRatio >= 0.025f -> topScored
            isMostlyDarkOrBlack && bestOutstandingCandidate != null && (bestOutstandingCandidate.pixelCount.toFloat() / totalProcessedPixels) >= 0.018f -> bestOutstandingCandidate
            hasColorfulSubject && bestOutstandingCandidate != null && (bestOutstandingCandidate.pixelCount.toFloat() / totalProcessedPixels) >= 0.022f -> bestOutstandingCandidate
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

        // -----------------------------------------------------------------------------------------
        // Secondary Harmonized Color Search (Greyscale Strictly Neutral)
        // -----------------------------------------------------------------------------------------
        var secondaryCluster = dominantCluster
        for (candidate in evaluatedCandidates) {
            val cluster = candidate.first
            if (cluster.id != dominantCluster.id) {
                val clLch = FloatArray(3)
                labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, clLch)
                val hDiff = Math.abs(clLch[2] - primaryLch[2])
                val minHueDiff = if (hDiff > 180f) 360f - hDiff else hDiff
                if (minHueDiff > 40.0f || Math.abs(clLch[0] - primaryLch[0]) > 25.0f) {
                    secondaryCluster = cluster
                    break
                }
            }
        }

        val (secondaryColor, secondaryArgb) = if (isGrayscale) {
            val primaryGray = (primaryArgb and 0xFF)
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
            Pair(synth, synth.value.toInt())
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

    /**
     * Retrieves the prioritized color for a given artwork URL / song title asynchronously.
     * Uses memory cache or returns instantaneous procedural fallback until extraction completes.
     */
    fun getPrioritizedColor(context: Context, artworkUrl: String?, songTitle: String? = null): PrioritizedArtworkColorResult {
        val cacheKey = if (!songTitle.isNullOrBlank()) "${songTitle}_${artworkUrl ?: ""}" else (artworkUrl ?: "")
        cache[cacheKey]?.let { return it }

        val fallback = getProceduralFallback(songTitle, artworkUrl)

        val isProcedural = artworkUrl.isNullOrBlank() || (
                !artworkUrl.startsWith("http") &&
                        !artworkUrl.startsWith("content://") &&
                        !artworkUrl.startsWith("file://") &&
                        !artworkUrl.contains("/")
                )

        if (isProcedural) {
            cache[cacheKey] = fallback
            _cacheUpdates.tryEmit(cacheKey)
            return fallback
        }

        // Memory cache check
        try {
            val loader = getImageLoader(context)
            val cachedValue = loader.memoryCache?.get(coil.memory.MemoryCache.Key(artworkUrl))
            val cachedBitmap = cachedValue?.bitmap
            if (cachedBitmap != null) {
                scope.launch {
                    try {
                        val extracted = extractFromBitmap(cachedBitmap)
                        cache[cacheKey] = extracted
                        _cacheUpdates.tryEmit(cacheKey)
                    } catch (e: Throwable) {
                        Log.e("PrioritizedColorEngine", "Bitmap extraction failed", e)
                    }
                }
                return fallback
            }
        } catch (_: Throwable) {}

        // Network / Asynchronous fetch
        scope.launch {
            try {
                val loader = getImageLoader(context)
                val request = ImageRequest.Builder(context.applicationContext)
                    .data(artworkUrl)
                    .allowHardware(false)
                    .build()

                val result = loader.execute(request)
                if (result is SuccessResult && result.drawable is BitmapDrawable) {
                    val extracted = extractFromBitmap((result.drawable as BitmapDrawable).bitmap)
                    cache[cacheKey] = extracted
                    _cacheUpdates.tryEmit(cacheKey)
                } else {
                    cache[cacheKey] = fallback
                    _cacheUpdates.tryEmit(cacheKey)
                }
            } catch (e: Exception) {
                Log.e("PrioritizedColorEngine", "Async extraction failed for $artworkUrl", e)
                cache[cacheKey] = fallback
                _cacheUpdates.tryEmit(cacheKey)
            }
        }

        return fallback
    }

    /**
     * Deterministic procedural fallback for missing or loading artwork.
     * Uses DynamicFallbackColorEngine to perfectly synchronize fallback artworks with backgrounds.
     */
    fun getProceduralFallback(songTitle: String?, artworkUrl: String?, fallbackKey: String? = null): PrioritizedArtworkColorResult {
        val primaryColor = DynamicFallbackColorEngine.getFallbackSeedColor(artworkUrl, fallbackKey, null, songTitle)
        val secondaryColor = DynamicFallbackColorEngine.getFallbackSecondaryColor(artworkUrl, fallbackKey, null, songTitle)
        val primaryArgb = primaryColor.toArgb()
        val secondaryArgb = secondaryColor.toArgb()

        return PrioritizedArtworkColorResult(
            primarySeedColor = primaryColor,
            primarySeedArgb = primaryArgb,
            secondaryHarmonizedColor = secondaryColor,
            secondaryHarmonizedArgb = secondaryArgb,
            confidenceScore = 1.0f,
            artworkCategory = ArtworkCategory.STANDARD_VIBRANT,
            stats = ArtworkColorStats(avgChroma = 45f, avgLightness = 42f, centralHue = 210f, totalProcessedPixels = 1000),
            candidates = emptyList()
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Color Space Transformations (sRGB <-> XYZ <-> Lab <-> LCh)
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

        fun f(t: Float): Float {
            return if (t > 0.008856f) Math.pow(t.toDouble(), 1.0 / 3.0).toFloat() else 7.787f * t + 16f / 116f
        }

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

// -------------------------------------------------------------------------------------------------
// QUANTIZATION CLUSTERING HELPER
// -------------------------------------------------------------------------------------------------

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
// JETPACK COMPOSE STATE CONVENIENCE EXTENSION
// =================================================================================================

/**
 * Clean Composable helper to observe the Prioritized Color Result for any artwork.
 */
@Composable
fun rememberPrioritizedArtworkColor(
    artworkUrl: String?,
    songTitle: String? = null
): State<PrioritizedArtworkColorResult> {
    val context = LocalContext.current
    val state = remember(artworkUrl, songTitle) {
        mutableStateOf(MaterialYouPrioritizedColorEngine.getPrioritizedColor(context, artworkUrl, songTitle))
    }

    LaunchedEffect(artworkUrl, songTitle) {
        val cacheKey = if (!songTitle.isNullOrBlank()) "${songTitle}_${artworkUrl ?: ""}" else (artworkUrl ?: "")
        MaterialYouPrioritizedColorEngine.cacheUpdates.collect { updatedKey ->
            if (updatedKey == cacheKey) {
                state.value = MaterialYouPrioritizedColorEngine.getPrioritizedColor(context, artworkUrl, songTitle)
            }
        }
    }

    return state
}
