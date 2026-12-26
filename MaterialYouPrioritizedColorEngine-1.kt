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
        // Pass 1: Celebi Leader-Based Seeding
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

                var closestCluster: CentroidCluster? = null
                var minDistance = Float.MAX_VALUE

                for (cluster in clusters) {
                    val dist = calculateLabDistance(
                        labTemp[0], labTemp[1], labTemp[2],
                        cluster.centroidL, cluster.centroidA, cluster.centroidB
                    )
                    if (dist < minDistance) {
                        minDistance = dist
                        closestCluster = cluster
                    }
                }

                if (closestCluster != null && minDistance < clusteringThreshold) {
                    closestCluster.addPixel(r, g, b, labTemp)
                } else if (clusters.size < 48) {
                    val newCluster = CentroidCluster(clusterIdCounter++, labTemp[0], labTemp[1], labTemp[2])
                    newCluster.addPixel(r, g, b, labTemp)
                    clusters.add(newCluster)
                } else {
                    closestCluster?.addPixel(r, g, b, labTemp)
                }
            }
        }

        if (clusters.isEmpty()) return getProceduralFallback("Unknown", null)

        // -----------------------------------------------------------------------------------------
        // Pass 2: WSMeans Centroid Refinement (2 Iterations)
        // -----------------------------------------------------------------------------------------
        for (iteration in 1..2) {
            val prevCentroids = clusters.map { Triple(it.centroidL, it.centroidA, it.centroidB) }
            for (c in clusters) {
                c.pixelCount = 0; c.sumR = 0L; c.sumG = 0L; c.sumB = 0L
                c.centroidL = 0f; c.centroidA = 0f; c.centroidB = 0f
            }

            for (y in marginY until (h - marginY)) {
                for (x in marginX until (w - marginX)) {
                    val colorInt = pixels[y * w + x]
                    val r = (colorInt shr 16) and 0xFF
                    val g = (colorInt shr 8) and 0xFF
                    val b = colorInt and 0xFF

                    rgbToXyz(r, g, b, xyzTemp)
                    xyzToLab(xyzTemp[0], xyzTemp[1], xyzTemp[2], labTemp)

                    var closestIndex = -1
                    var minDistance = Float.MAX_VALUE
                    for (i in prevCentroids.indices) {
                        val prev = prevCentroids[i]
                        val dist = calculateLabDistance(
                            labTemp[0], labTemp[1], labTemp[2],
                            prev.first, prev.second, prev.third
                        )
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
        // Global Artwork Statistics & Circular Hue Mean
        // -----------------------------------------------------------------------------------------
        var totalChroma = 0f
        var totalL = 0f
        var weightSum = 0f
        var sumSin = 0f
        var sumCos = 0f

        clusters.forEach { cluster ->
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels
            if (p >= 0.01f) {
                val lch = FloatArray(3)
                labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
                totalChroma += lch[1] * p
                totalL += lch[0] * p
                weightSum += p
                val hRad = Math.toRadians(lch[2].toDouble()).toFloat()
                sumSin += Math.sin(hRad.toDouble()).toFloat() * p
                sumCos += Math.cos(hRad.toDouble()).toFloat() * p
            }
        }

        val avgChroma = if (weightSum > 0f) totalChroma / weightSum else 0f
        val avgLightness = if (weightSum > 0f) totalL / weightSum else 50f
        val centralHue = if (weightSum > 0f && (Math.abs(sumSin) > 1e-4 || Math.abs(sumCos) > 1e-4)) {
            var h = Math.toDegrees(Math.atan2(sumSin.toDouble(), sumCos.toDouble())).toFloat()
            if (h < 0) h += 360f
            h
        } else 0f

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

        val isMaxPopBrownish = (maxPopH in 10.0f..65.0f) && (maxPopL in 8.0f..65.0f) && (maxPopC in 4.0f..50.0f)
        val isMaxPopGreyAsh = (maxPopC < 14.0f) && (maxPopL in 10.0f..85.0f)
        val isMaxPopDarkGreenOrDarkBlue = (maxPopH in 75.0f..285.0f) && (maxPopL in 5.0f..55.0f) && (maxPopC >= 4.0f)
        val isTargetCategoryDominant = (isMaxPopBrownish || isMaxPopGreyAsh || isMaxPopDarkGreenOrDarkBlue) && maxPopRatio >= 0.10f

        val isMaxPopDarkBlue = (maxPopH in 195.0f..285.0f) && (maxPopL in 5.0f..48.0f) && (maxPopC >= 8.0f)
        val isMostlyDarkOrBlack = (maxPopL < 22.0f || (maxPopL < 30.0f && maxPopC < 12.0f)) && !isMaxPopDarkBlue && !isTargetCategoryDominant

        val outstandingCandidates = clusters.filter { cluster ->
            if (cluster.id == maxPopCluster.id) return@filter false
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val cl = lch[0]; val cc = lch[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            cp >= 0.006f && cc >= 13.0f && cl >= 14.0f
        }

        val bestOutstandingCandidate = outstandingCandidates.maxByOrNull { cluster ->
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val cl = lch[0]; val cc = lch[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            val lightnessSuitability = 1.0f - Math.abs(cl - 50.0f) / 100.0f
            val sizeWeight = Math.sqrt(cp.toDouble()).toFloat()
            cc * lightnessSuitability * sizeWeight
        }

        val isGrayscale = (avgChroma < 10.0f) && !(isMostlyDarkOrBlack && bestOutstandingCandidate != null) && !isTargetCategoryDominant
        val isWhiteArtwork = avgLightness > 88.0f && avgChroma < 8.0f

        val hasColorfulSubject = !isGrayscale && !isTargetCategoryDominant && clusters.any { cluster ->
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val cl = lch[0]; val cc = lch[1]
            val cp = cluster.pixelCount.toFloat() / totalProcessedPixels
            cp >= 0.018f && cc >= 14.0f && cl >= 25.0f
        }

        // -----------------------------------------------------------------------------------------
        // Mathematical Prioritization Scoring Formula
        // -----------------------------------------------------------------------------------------
        val evaluatedCandidates = clusters.map { cluster ->
            val lch = FloatArray(3)
            labToLch(cluster.centroidL, cluster.centroidA, cluster.centroidB, lch)
            val l = lch[0]; val c = lch[1]; val h = lch[2]
            val p = cluster.pixelCount.toFloat() / totalProcessedPixels

            val hDiff = Math.abs(h - centralHue)
            val circularHueDiff = if (hDiff > 180f) 360f - hDiff else hDiff
            val hueFactor = Math.exp(-Math.pow(circularHueDiff.toDouble(), 2.0) / (2.0 * Math.pow(45.0, 2.0))).toFloat()

            val isWarmEarthTone = h in 32.0f..78.0f && c >= 10.0f && l in 15.0f..65.0f
            val chromaFactor = if (isWarmEarthTone) {
                (c / 25.0f).coerceIn(0.6f, 2.0f)
            } else if (c < 12.0f) {
                0.05f
            } else {
                (c / 40.0f).coerceIn(0.2f, 2.5f)
            }

            val populationFactor = p * 5.0f
            val sizePenalty = if (p < 0.015f) (p / 0.015f).coerceIn(0.01f, 1.0f) else 1.0f
            val lightnessPenalty = if (hasColorfulSubject && l < 32.0f) (l / 32.0f).coerceIn(0.15f, 1.0f) else 1.0f
            val isDarkBlue = (h in 195.0f..285.0f) && (l in 5.0f..48.0f) && (c >= 8.0f)
            val blueBoost = if (isDarkBlue && (p >= 0.12f || cluster.id == maxPopCluster.id)) 3.0f else 1.0f
            val dominanceBoost = if (isTargetCategoryDominant && cluster.id == maxPopCluster.id) 10.0f else 1.0f

            val rawScore = (populationFactor * 0.5f + chromaFactor * hueFactor * 0.5f) *
                    sizePenalty * lightnessPenalty * blueBoost * dominanceBoost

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
        // Prioritized Seed Selection Decision Tree
        // -----------------------------------------------------------------------------------------
        val dominantCluster: CentroidCluster = when {
            isTargetCategoryDominant -> maxPopCluster
            isMostlyDarkOrBlack && bestOutstandingCandidate != null -> bestOutstandingCandidate
            else -> evaluatedCandidates.firstOrNull()?.first ?: maxPopCluster
        }

        val primaryArgb = dominantCluster.getAverageRgb()
        val primaryColor = Color(primaryArgb)
        val primaryLch = FloatArray(3)
        labToLch(dominantCluster.centroidL, dominantCluster.centroidA, dominantCluster.centroidB, primaryLch)

        // -----------------------------------------------------------------------------------------
        // Secondary Harmonized Color Search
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

        val (secondaryColor, secondaryArgb) = if (secondaryCluster.id == dominantCluster.id) {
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
            isGrayscale -> ArtworkCategory.GRAYSCALE_MONOCHROME
            isWhiteArtwork -> ArtworkCategory.HIGH_KEY_WHITE
            isTargetCategoryDominant && isMaxPopBrownish -> ArtworkCategory.WARM_EARTH_BROWN
            isTargetCategoryDominant && isMaxPopGreyAsh -> ArtworkCategory.CHARCOAL_SLATE_GREY
            isTargetCategoryDominant && isMaxPopDarkGreenOrDarkBlue -> ArtworkCategory.DARK_OCEAN_MIDNIGHT
            hasColorfulSubject -> ArtworkCategory.COLORFUL_SUBJECT_ON_DARK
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
     */
    fun getProceduralFallback(songTitle: String?, artworkUrl: String?): PrioritizedArtworkColorResult {
        val hashKey = (songTitle ?: "") + "_" + (artworkUrl ?: "")
        val hash = kotlin.math.abs(hashKey.hashCode())
        val designIndex = hash % 8
        val primaryArgb = when (designIndex) {
            0 -> 0xFF320A5C.toInt() // Sonic Purple
            1 -> 0xFF580C1F.toInt() // Rose Pink
            2 -> 0xFF1D3557.toInt() // Yale Blue
            3 -> 0xFF4A0E2E.toInt() // Chord Plum
            4 -> 0xFF0C3B2E.toInt() // Echo Teal
            5 -> 0xFF5E3A00.toInt() // Tempo Amber
            6 -> 0xFF12131C.toInt() // Obsidian Slate
            7 -> 0xFF00356B.toInt() // Rhythm Royal Blue
            else -> 0xFF4A000A.toInt()
        }
        val secondaryArgb = when (designIndex) {
            0 -> 0xFF120030.toInt()
            1 -> 0xFF22030B.toInt()
            2 -> 0xFF1C05B3.toInt()
            3 -> 0xFF1C0210.toInt()
            4 -> 0xFF021B15.toInt()
            5 -> 0xFF2B1B00.toInt()
            6 -> 0xFF05060A.toInt()
            7 -> 0xFF000851.toInt()
            else -> 0xFF1A0003.toInt()
        }

        val primaryColor = Color(primaryArgb)
        val secondaryColor = Color(secondaryArgb)

        return PrioritizedArtworkColorResult(
            primarySeedColor = primaryColor,
            primarySeedArgb = primaryArgb,
            secondaryHarmonizedColor = secondaryColor,
            secondaryHarmonizedArgb = secondaryArgb,
            confidenceScore = 1.0f,
            artworkCategory = ArtworkCategory.STANDARD_VIBRANT,
            stats = ArtworkColorStats(avgChroma = 35f, avgLightness = 40f, centralHue = 210f, totalProcessedPixels = 1000),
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

    fun addPixel(r: Int, g: Int, b: Int, lab: FloatArray) {
        pixelCount++
        sumR += r
        sumG += g
        sumB += b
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
