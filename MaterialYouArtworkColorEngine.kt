package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * =================================================================================================
 * MATERIAL YOU SONG ARTWORK COLOR EXTRACTION & DYNAMIC THEMING ENGINE
 * =================================================================================================
 *
 * A self-contained, high-performance, drop-in engine for Android & Jetpack Compose.
 *
 * Features:
 * 1. CIE 1931 XYZ, CIE L*a*b*, and CIE L*C*h color space mathematical pipeline.
 * 2. 2-Pass Hybrid Quantization: Leader-based seeding + WSMeans centroid clustering.
 * 3. Saliency & Scoring Algorithm:
 *    - Balanced circular mean centralized hue alignment (Gaussian distribution).
 *    - Chroma saturation filtering & warm earth-tone boost.
 *    - Population rarity & subject detection without dark-tone distortion.
 *    - Specialized tone synthesis for Brown/Chocolate, Charcoal/Slate, Forest Green & Midnight Blue.
 * 4. WCAG 2.1 Contrast Safeguards (minimum 4.5:1 for primary text, 3.0:1 for secondary).
 * 5. SharedPreferences & thread-safe in-memory cache with eviction management.
 * 6. Jetpack Compose UI bindings: `rememberExtractedColors`, `MaterialYouPlayerBackground`,
 *    and dynamic `ColorScheme` converters.
 * =================================================================================================
 */

// =================================================================================================
// 1. DATA MODELS
// =================================================================================================

/**
 * Immutable palette containing all UI role assignments derived from artwork analysis.
 */
@Immutable
data class ExtractedColors(
    val primary: Color,
    val secondary: Color,
    val background: Color = secondary,
    val surface: Color = secondary,
    val card: Color = secondary,
    val navigationBar: Color = secondary,
    val miniPlayer: Color = secondary,
    val button: Color = primary,
    val textPrimary: Color = Color.White,
    val textSecondary: Color = Color.White.copy(alpha = 0.7f),
    val accent: Color = primary,
    val isDark: Boolean = true,
    val confidenceScore: Float = 1.0f
) {
    /**
     * Converts the extracted palette into a full Material 3 ColorScheme.
     */
    fun toMaterial3ColorScheme(isDarkTheme: Boolean = isDark): ColorScheme {
        return if (isDarkTheme) {
            darkColorScheme(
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
// 2. EXTRACTION ENGINE & SCORING ALGORITHM
// =================================================================================================

object MaterialYouColorExtractor {

    private const val PREFS_NAME = "imusic_app_settings"
    private const val KEY_MAX_CACHE_SIZE = "max_color_cache_size"
    private const val DEFAULT_CACHE_SIZE = 5000

    val cache = ConcurrentHashMap<String, ExtractedColors>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile
    var maxCacheSize = DEFAULT_CACHE_SIZE

    @Volatile
    private var isLoaded = false

    @Volatile
    private var imageLoaderInstance: ImageLoader? = null

    private val _cacheUpdates = MutableSharedFlow<String>(
        extraBufferCapacity = 128,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
    )
    val cacheUpdates = _cacheUpdates.asSharedFlow()

    // ---------------------------------------------------------------------------------------------
    // Cache Management & Preferences
    // ---------------------------------------------------------------------------------------------

    fun loadMaxCacheSizeIfNeeded(context: Context) {
        if (!isLoaded) {
            synchronized(this) {
                if (!isLoaded) {
                    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    maxCacheSize = prefs.getInt(KEY_MAX_CACHE_SIZE, DEFAULT_CACHE_SIZE)
                    isLoaded = true
                }
            }
        }
    }

    fun updateMaxCacheSize(context: Context, newSize: Int) {
        synchronized(this) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putInt(KEY_MAX_CACHE_SIZE, newSize).apply()
            maxCacheSize = newSize
            isLoaded = true
            trimCacheLocked()
        }
    }

    fun putInCache(key: String, value: ExtractedColors) {
        synchronized(cache) {
            cache[key] = value
            trimCacheLocked()
        }
    }

    private fun trimCacheLocked() {
        while (cache.size > maxCacheSize && cache.isNotEmpty()) {
            val oldestKey = cache.keys.firstOrNull() ?: break
            cache.remove(oldestKey)
        }
    }

    private fun getImageLoader(context: Context): ImageLoader {
        return imageLoaderInstance ?: synchronized(this) {
            imageLoaderInstance ?: ImageLoader.Builder(context.applicationContext).build().also {
                imageLoaderInstance = it
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Main Entry Points
    // ---------------------------------------------------------------------------------------------

    /**
     * Retrieves colors synchronously from cache or provides a procedural fallback while launching
     * asynchronous bitmap extraction.
     */
    fun getColors(context: Context, artworkUrl: String?, songTitle: String? = null): ExtractedColors {
        loadMaxCacheSizeIfNeeded(context)
        val cacheKey = if (!songTitle.isNullOrBlank()) "${songTitle}_${artworkUrl ?: ""}" else (artworkUrl ?: "")

        cache[cacheKey]?.let { return it }

        val computedFallback = getProceduralColors(songTitle, artworkUrl)

        val isProcedural = artworkUrl.isNullOrBlank() || (
            !artworkUrl.startsWith("http") &&
            !artworkUrl.startsWith("content://") &&
            !artworkUrl.startsWith("file://") &&
            !artworkUrl.contains("/")
        )

        if (isProcedural) {
            putInCache(cacheKey, computedFallback)
            _cacheUpdates.tryEmit(cacheKey)
            return computedFallback
        }

        // Check memory cache first
        try {
            val loader = getImageLoader(context)
            val cachedValue = loader.memoryCache?.get(coil.memory.MemoryCache.Key(artworkUrl))
            val cachedBitmap = cachedValue?.bitmap
            if (cachedBitmap != null) {
                scope.launch {
                    try {
                        val extracted = extractFromBitmap(cachedBitmap)
                        putInCache(cacheKey, extracted)
                        _cacheUpdates.tryEmit(cacheKey)
                    } catch (e: Throwable) {
                        Log.e("MaterialYouColorEngine", "Bitmap extraction failed", e)
                    }
                }
                return computedFallback
            }
        } catch (e: Throwable) {
            // Ignored
        }

        // Fetch asynchronously
        scope.launch {
            try {
                val loader = getImageLoader(context)
                val request = ImageRequest.Builder(context.applicationContext)
                    .data(artworkUrl)
                    .allowHardware(false)
                    .build()

                val result = loader.execute(request)
                if (result is SuccessResult) {
                    val drawable = result.drawable
                    if (drawable is BitmapDrawable) {
                        val colors = extractFromBitmap(drawable.bitmap)
                        putInCache(cacheKey, colors)
                        _cacheUpdates.tryEmit(cacheKey)
                    } else {
                        putInCache(cacheKey, computedFallback)
                        _cacheUpdates.tryEmit(cacheKey)
                    }
                } else {
                    putInCache(cacheKey, computedFallback)
                    _cacheUpdates.tryEmit(cacheKey)
                }
            } catch (e: Exception) {
                Log.e("MaterialYouColorEngine", "Async extraction failed for $artworkUrl", e)
                putInCache(cacheKey, computedFallback)
                _cacheUpdates.tryEmit(cacheKey)
            }
        }

        return computedFallback
    }

    /**
     * Procedural fallback colors based on title/URL hashing for instantaneous response.
     */
    fun getProceduralColors(songTitle: String?, artworkUrl: String?): ExtractedColors {
        val hashKey = (songTitle ?: "") + "_" + (artworkUrl ?: "")
        val hash = kotlin.math.abs(hashKey.hashCode())
        val designIndex = hash % 8
        val primary = when (designIndex) {
            0 -> Color(0xFF320A5C) // Sonic Purple
            1 -> Color(0xFF580C1F) // Rose Pink
            2 -> Color(0xFF1D3557) // Yale Blue
            3 -> Color(0xFF4A0E2E) // Chord Plum
            4 -> Color(0xFF0C3B2E) // Echo Teal
            5 -> Color(0xFF5E3A00) // Tempo Amber
            6 -> Color(0xFF12131C) // Obsidian Slate
            7 -> Color(0xFF00356B) // Rhythm Royal Blue
            else -> Color(0xFF4A000A)
        }
        val secondary = when (designIndex) {
            0 -> Color(0xFF120030)
            1 -> Color(0xFF22030B)
            2 -> Color(0xFF1C05B3)
            3 -> Color(0xFF1C0210)
            4 -> Color(0xFF021B15)
            5 -> Color(0xFF2B1B00)
            6 -> Color(0xFF05060A)
            7 -> Color(0xFF000851)
            else -> Color(0xFF1A0003)
        }
        return generatePremiumPalette(primary, secondary, isDark = true)
    }

    // ---------------------------------------------------------------------------------------------
    // Color Space Transformations (XYZ, Lab, LCh)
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

    private fun calculateLabDistance(l1: Float, a1: Float, b1: Float, l2: Float, a2: Float, b2: Float): Float {
        val dl = l1 - l2
        val da = a1 - a2
        val db = b1 - b2
        return Math.sqrt((dl * dl + da * da + db * db).toDouble()).toFloat()
    }

    // ---------------------------------------------------------------------------------------------
    // Quantization & Saliency Analysis
    // ---------------------------------------------------------------------------------------------

    class Cluster(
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

    private fun extractFromBitmap(bitmap: Bitmap): ExtractedColors {
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, false)
            val w = scaled.width
            val h = scaled.height
            val pixels = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            // Modern Android (API 26+) manages bitmap native allocations automatically via GC
            // Avoiding manual .recycle() prevents Ashmem pinning deprecation errors on Android Q+

            val marginX = (w * 0.08f).toInt()
            val marginY = (h * 0.08f).toInt()

            val clusters = mutableListOf<Cluster>()
            var clusterIdCounter = 0
            val clusteringThreshold = 15.0f
            var totalProcessedPixels = 0

            val xyzTemp = FloatArray(3)
            val labTemp = FloatArray(3)

            // Pass 1: Leader-based seeding
            for (y in marginY until (h - marginY)) {
                for (x in marginX until (w - marginX)) {
                    val colorInt = pixels[y * w + x]
                    val r = (colorInt shr 16) and 0xFF
                    val g = (colorInt shr 8) and 0xFF
                    val b = colorInt and 0xFF

                    rgbToXyz(r, g, b, xyzTemp)
                    xyzToLab(xyzTemp[0], xyzTemp[1], xyzTemp[2], labTemp)
                    totalProcessedPixels++

                    var closestCluster: Cluster? = null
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
                        val newCluster = Cluster(clusterIdCounter++, labTemp[0], labTemp[1], labTemp[2])
                        newCluster.addPixel(r, g, b, labTemp)
                        clusters.add(newCluster)
                    } else {
                        closestCluster?.addPixel(r, g, b, labTemp)
                    }
                }
            }

            if (clusters.isEmpty()) return getProceduralColors("Unknown", null)

            // Pass 2: WSMeans Refinement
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

            if (clusters.isEmpty()) return getProceduralColors("Unknown", null)

            // Calculate overall image statistics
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

            val maxPopCluster = clusters.maxByOrNull { it.pixelCount } ?: clusters.first()
            val maxPopLch = FloatArray(3)
            labToLch(maxPopCluster.centroidL, maxPopCluster.centroidA, maxPopCluster.centroidB, maxPopLch)
            val maxPopL = maxPopLch[0]
            val maxPopC = maxPopLch[1]
            val maxPopH = maxPopLch[2]
            val maxPopRatio = maxPopCluster.pixelCount.toFloat() / totalProcessedPixels

            // Color categories detection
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

            // Scoring
            val scoredClusters = clusters.map { cluster ->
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

                val rawScore = (populationFactor * 0.5f + chromaFactor * hueFactor * 0.5f) * sizePenalty * lightnessPenalty * blueBoost * dominanceBoost
                Triple(cluster, p, rawScore)
            }.sortedByDescending { it.third }

            val dominantCluster = if (isTargetCategoryDominant) {
                maxPopCluster
            } else if (isMostlyDarkOrBlack && bestOutstandingCandidate != null) {
                bestOutstandingCandidate
            } else {
                scoredClusters.firstOrNull()?.first ?: maxPopCluster
            }

            val primary = Color(dominantCluster.getAverageRgb())
            val primaryLch = FloatArray(3)
            labToLch(dominantCluster.centroidL, dominantCluster.centroidA, dominantCluster.centroidB, primaryLch)

            var secondaryCluster = dominantCluster
            for (scored in scoredClusters) {
                val cluster = scored.first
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

            val secondary = if (secondaryCluster.id == dominantCluster.id) {
                Color(lchToColor(
                    primaryLch[0].coerceIn(30f, 65f),
                    primaryLch[1].coerceIn(35f, 75f),
                    (primaryLch[2] + 135f) % 360f
                ).value)
            } else {
                Color(secondaryCluster.getAverageRgb())
            }

            val confidence = if (isGrayscale) 0.0f else ((avgChroma / 40.0f) * (dominantCluster.pixelCount.toFloat() / totalProcessedPixels / 0.3f)).coerceIn(0.1f, 1.0f)

            if (isGrayscale) {
                val isDark = !isWhiteArtwork
                val bgColor = if (isDark) Color(0xFF0E1013) else Color(0xFFF1F3F6)
                val surfColor = if (isDark) Color(0xFF15181E) else Color(0xFFE5E9EE)
                val cardColor = if (isDark) Color(0xFF1D222B) else Color(0xFFDAE0E8)
                val navColor = if (isDark) Color(0xFF0C0E11) else Color(0xFFF5F7F9)
                val miniColor = if (isDark) Color(0xFF191D24) else Color(0xFFE1E5EC)
                val btnColor = if (isDark) Color(0xFFECEFF4) else Color(0xFF1E242B)
                val txtPrimary = if (isDark) Color(0xFFF5F7FA) else Color(0xFF0C0E11)
                val txtSecondary = if (isDark) Color(0xFF9AA2B1) else Color(0xFF5A6372)
                val accColor = if (isDark) Color(0xFFD8DEE9) else Color(0xFF4C566A)

                val result = ExtractedColors(
                    primary = if (isDark) Color(0xFFECEFF4) else Color(0xFF1E242B),
                    secondary = Color(0xFF818C9C),
                    background = bgColor,
                    surface = surfColor,
                    card = cardColor,
                    navigationBar = navColor,
                    miniPlayer = miniColor,
                    button = btnColor,
                    textPrimary = txtPrimary,
                    textSecondary = txtSecondary,
                    accent = accColor,
                    isDark = isDark,
                    confidenceScore = 0.0f
                )
                if (isDark) adjustColorsForDark(result) else result
            } else {
                generatePremiumPalette(primary, secondary, !isWhiteArtwork, confidence)
            }
        } catch (e: Exception) {
            Log.e("MaterialYouColorEngine", "Extraction error", e)
            getProceduralColors("Error", null)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Palette Generation & Role Assignment
    // ---------------------------------------------------------------------------------------------

    fun generatePremiumPalette(
        primary: Color,
        secondary: Color,
        isDark: Boolean,
        confidence: Float = 1.0f
    ): ExtractedColors {
        val hsl = FloatArray(3)
        ColorUtils.RGBToHSL((primary.red * 255).toInt().coerceIn(0, 255), (primary.green * 255).toInt().coerceIn(0, 255), (primary.blue * 255).toInt().coerceIn(0, 255), hsl)
        val hue = hsl[0]
        val saturation = (hsl[1] * 1.5f).coerceIn(0.0f, 1.0f)
        val lightness = hsl[2]

        val hslSec = FloatArray(3)
        ColorUtils.RGBToHSL((secondary.red * 255).toInt().coerceIn(0, 255), (secondary.green * 255).toInt().coerceIn(0, 255), (secondary.blue * 255).toInt().coerceIn(0, 255), hslSec)
        hslSec[1] = (hslSec[1] * 1.5f).coerceIn(0.0f, 1.0f)

        val saturatedPrimary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness)))
        val saturatedSecondary = Color(ColorUtils.HSLToColor(hslSec))

        val bgColor: Color
        val surfColor: Color
        val cardColor: Color
        val navColor: Color
        val miniColor: Color
        val btnColor: Color
        val accColor: Color
        var txtPrimary: Color
        var txtSecondary: Color

        val isBrownish = hue in 8.0f..65.0f && saturation >= 0.04f && lightness in 0.03f..0.82f
        val isAshCharcoalGrey = saturation < 0.12f || (lightness < 0.22f && saturation < 0.16f)
        val isDarkGreenOrDarkBlue = (hue in 75.0f..285.0f) && saturation >= 0.04f && lightness in 0.03f..0.55f

        if (isDark) {
            if (isBrownish) {
                bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.35f).coerceIn(0.12f, 0.30f), (lightness * 0.28f).coerceIn(0.08f, 0.15f))))
                surfColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.38f).coerceIn(0.14f, 0.32f), (lightness * 0.36f).coerceIn(0.11f, 0.19f))))
                cardColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.42f).coerceIn(0.16f, 0.36f), (lightness * 0.45f).coerceIn(0.15f, 0.24f))))
                navColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.28f).coerceIn(0.10f, 0.22f), (lightness * 0.22f).coerceIn(0.07f, 0.12f))))
                miniColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.35f).coerceIn(0.12f, 0.28f), (lightness * 0.40f).coerceIn(0.13f, 0.21f))))
                btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation.coerceAtLeast(0.70f), 0.55f)))
                accColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 1.25f).coerceIn(0.75f, 1.0f), 0.65f)))
                txtPrimary = Color(0xFFFBF8F3)
                txtSecondary = Color(0xFFD6C8B8)
            } else if (isAshCharcoalGrey) {
                val ashHue = if (saturation < 0.10f) 215.0f else hue
                bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(ashHue, 0.04f, 0.07f)))
                surfColor = Color(ColorUtils.HSLToColor(floatArrayOf(ashHue, 0.05f, 0.11f)))
                cardColor = Color(ColorUtils.HSLToColor(floatArrayOf(ashHue, 0.06f, 0.16f)))
                navColor = Color(ColorUtils.HSLToColor(floatArrayOf(ashHue, 0.04f, 0.05f)))
                miniColor = Color(ColorUtils.HSLToColor(floatArrayOf(ashHue, 0.05f, 0.13f)))
                btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(ashHue, 0.10f, 0.90f)))
                accColor = Color(ColorUtils.HSLToColor(floatArrayOf(ashHue, 0.12f, 0.82f)))
                txtPrimary = Color(0xFFF8FAFC)
                txtSecondary = Color(0xFF94A3B8)
            } else if (isDarkGreenOrDarkBlue) {
                bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.40f).coerceIn(0.12f, 0.35f), (lightness * 0.30f).coerceIn(0.06f, 0.15f))))
                surfColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.42f).coerceIn(0.14f, 0.38f), (lightness * 0.38f).coerceIn(0.09f, 0.19f))))
                cardColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.45f).coerceIn(0.16f, 0.42f), (lightness * 0.46f).coerceIn(0.13f, 0.24f))))
                navColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.30f).coerceIn(0.10f, 0.25f), (lightness * 0.24f).coerceIn(0.05f, 0.12f))))
                miniColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.38f).coerceIn(0.12f, 0.35f), (lightness * 0.40f).coerceIn(0.11f, 0.21f))))
                btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation.coerceAtLeast(0.70f), 0.55f)))
                accColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 1.25f).coerceIn(0.75f, 1.0f), 0.65f)))
                txtPrimary = Color(0xFFF1F5F9)
                txtSecondary = Color(0xFF94A3B8)
            } else {
                val baseBgL = when {
                    lightness < 0.15f -> 0.06f
                    lightness in 0.15f..0.35f -> (lightness * 0.5f).coerceIn(0.08f, 0.14f)
                    lightness in 0.35f..0.75f -> (lightness * 0.4f).coerceIn(0.14f, 0.22f)
                    else -> 0.18f
                }
                bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.15f).coerceIn(0.04f, 0.15f), baseBgL)))
                surfColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.18f).coerceIn(0.04f, 0.18f), (baseBgL + 0.05f).coerceIn(0.09f, 0.30f))))
                cardColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.20f).coerceIn(0.05f, 0.20f), (baseBgL + 0.10f).coerceIn(0.13f, 0.35f))))
                navColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.12f).coerceIn(0.04f, 0.12f), (baseBgL - 0.02f).coerceIn(0.05f, 0.25f))))
                miniColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.15f).coerceIn(0.04f, 0.15f), (baseBgL + 0.07f).coerceIn(0.11f, 0.32f))))
                btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation.coerceAtLeast(0.70f), 0.55f)))
                accColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 1.25f).coerceIn(0.75f, 1.0f), 0.65f)))
                txtPrimary = Color(0xFFF3F4F6)
                txtSecondary = Color(0xFF9CA3AF)
            }
        } else {
            if (isBrownish) {
                bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.25f).coerceIn(0.06f, 0.14f), 0.95f)))
                surfColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.28f).coerceIn(0.08f, 0.18f), 0.90f)))
                cardColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.32f).coerceIn(0.10f, 0.22f), 0.84f)))
                navColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.22f).coerceIn(0.05f, 0.14f), 0.93f)))
                miniColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.25f).coerceIn(0.06f, 0.16f), 0.88f)))
                btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation.coerceAtLeast(0.75f), 0.35f)))
                accColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 1.25f).coerceIn(0.75f, 1.0f), 0.40f)))
                txtPrimary = Color(0xFF2C2219)
                txtSecondary = Color(0xFF6B5A4C)
            } else {
                bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.10f).coerceIn(0.03f, 0.10f), 0.97f)))
                surfColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.12f).coerceIn(0.03f, 0.12f), 0.92f)))
                cardColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.15f).coerceIn(0.04f, 0.15f), 0.86f)))
                navColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.10f).coerceIn(0.03f, 0.10f), 0.94f)))
                miniColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 0.12f).coerceIn(0.03f, 0.12f), 0.89f)))
                btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation.coerceAtLeast(0.75f), 0.35f)))
                accColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (saturation * 1.25f).coerceIn(0.75f, 1.0f), 0.40f)))
                txtPrimary = Color(0xFF111827)
                txtSecondary = Color(0xFF4B5563)
            }
        }

        // Accessibility checks
        if (ColorUtils.calculateContrast(txtPrimary.toArgb(), bgColor.toArgb()) < 4.5) {
            txtPrimary = if (isDark) Color.White else Color.Black
        }
        if (ColorUtils.calculateContrast(txtSecondary.toArgb(), bgColor.toArgb()) < 3.0) {
            txtSecondary = if (isDark) Color(0xFFB3BAC5) else Color(0xFF374151)
        }

        val result = ExtractedColors(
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
            isDark = isDark,
            confidenceScore = confidence
        )
        return if (isDark) adjustColorsForDark(result) else result
    }

    private fun adjustColorsForDark(colors: ExtractedColors): ExtractedColors {
        return colors.copy(
            background = adjustBackgroundHSB(colors.background),
            surface = adjustBackgroundHSB(colors.surface),
            card = adjustBackgroundHSB(colors.card),
            navigationBar = adjustBackgroundHSB(colors.navigationBar),
            miniPlayer = adjustBackgroundHSB(colors.miniPlayer)
        )
    }

    private fun adjustBackgroundHSB(color: Color): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (color.red * 255).toInt().coerceIn(0, 255),
            (color.green * 255).toInt().coerceIn(0, 255),
            (color.blue * 255).toInt().coerceIn(0, 255),
            hsv
        )
        val isWhiting = hsv[2] > 0.88f && hsv[1] < 0.10f
        if (isWhiting) return color

        hsv[2] = (hsv[2] * 0.90f).coerceIn(0f, 1f)
        hsv[1] = (hsv[1] * 1.05f).coerceIn(0f, 1f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
}

// =================================================================================================
// 3. JETPACK COMPOSE BINDINGS & PLAYER THEME BACKGROUNDS
// =================================================================================================

/**
 * Remembers the extracted colors for a given artwork URL and song title with reactive updates.
 */
@Composable
fun rememberMaterialYouArtworkColors(
    artworkUrl: String?,
    songTitle: String? = null
): ExtractedColors {
    val context = LocalContext.current
    val cacheKey = remember(artworkUrl, songTitle) {
        if (!songTitle.isNullOrBlank()) "${songTitle}_${artworkUrl ?: ""}" else (artworkUrl ?: "")
    }

    var colorsState by remember(cacheKey) {
        mutableStateOf(MaterialYouColorExtractor.cache[cacheKey] ?: MaterialYouColorExtractor.getColors(context, artworkUrl, songTitle))
    }

    LaunchedEffect(cacheKey) {
        val cached = MaterialYouColorExtractor.cache[cacheKey]
        if (cached != null) {
            colorsState = cached
        } else {
            val immediateResult = MaterialYouColorExtractor.getColors(context, artworkUrl, songTitle)
            val isProcedural = artworkUrl.isNullOrBlank() || (
                !artworkUrl.startsWith("http") &&
                !artworkUrl.startsWith("content://") &&
                !artworkUrl.startsWith("file://") &&
                !artworkUrl.contains("/")
            )
            if (isProcedural) {
                colorsState = immediateResult
            }
        }

        MaterialYouColorExtractor.cacheUpdates
            .filter { it == cacheKey }
            .collect {
                MaterialYouColorExtractor.cache[cacheKey]?.let {
                    colorsState = it
                }
            }
    }

    return colorsState
}

/**
 * Animated sample color for smooth UI transitions (e.g. mini-player or widget cards).
 */
@Composable
fun rememberAnimatedPrimaryColor(
    artworkUrl: String?,
    songTitle: String? = null,
    durationMs: Int = 1200
): State<Color> {
    val colors = rememberMaterialYouArtworkColors(artworkUrl, songTitle)
    return animateColorAsState(
        targetValue = colors.primary,
        animationSpec = tween(durationMillis = durationMs, easing = LinearOutSlowInEasing),
        label = "mat_you_primary_color"
    )
}

/**
 * Full-bleed Material Default Player Theme Background.
 * Renders a smooth, glare-free vertical dynamic gradient with eye-safe brightness caps.
 */
@Composable
fun MaterialYouPlayerBackground(
    artworkUrl: String?,
    songTitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(ExtractedColors) -> Unit
) {
    val colors = rememberMaterialYouArtworkColors(artworkUrl, songTitle)

    val animatedPrimary by animateColorAsState(
        targetValue = colors.primary,
        animationSpec = tween(durationMillis = 1500, easing = LinearOutSlowInEasing),
        label = "bg_primary_anim"
    )

    val gradientBrush = remember(animatedPrimary) {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (animatedPrimary.red * 255).toInt().coerceIn(0, 255),
            (animatedPrimary.green * 255).toInt().coerceIn(0, 255),
            (animatedPrimary.blue * 255).toInt().coerceIn(0, 255),
            hsv
        )
        val topHue = hsv[0]
        val topSaturation = (hsv[1] * 0.92f).coerceIn(0.15f, 0.85f)
        val topValue = (hsv[2] * 0.85f).coerceIn(0.12f, 0.78f)
        val topColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(topHue, topSaturation, topValue)))

        val bottomSaturation = (topSaturation * 1.12f).coerceIn(0.18f, 0.90f)
        val bottomValue = (topValue * 0.82f).coerceIn(0.10f, 0.75f)
        val bottomColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(topHue, bottomSaturation, bottomValue)))

        Brush.verticalGradient(listOf(topColor, bottomColor))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = gradientBrush)
    ) {
        content(colors)
    }
}
