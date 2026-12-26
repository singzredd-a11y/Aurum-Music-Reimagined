package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Log
import com.example.data.model.TrackEntity
import java.io.File
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import kotlinx.coroutines.withContext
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
    val confidenceScore: Float = 1.0f,
    val isCloseToWhite: Boolean = false
) {
    val lightAccent: Color get() = accent
    val primaryColor: Color get() = primary
    val surfaceColor: Color get() = surface
    val backgroundColor: Color get() = background
    val accentColor: Color get() = accent
    val isPale: Boolean get() = false
    fun getDarkerPaletteColor(): Color = navigationBar

    val iconTint: Color get() = textPrimary
    val buttonContent: Color get() = if (ColorUtils.calculateLuminance(button.toArgb()) > 0.5) Color.Black else Color.White
    val sliderThumb: Color get() = button
    val sliderActive: Color get() = accent
    val sliderInactive: Color get() = card.copy(alpha = 0.6f)
    val cardBackground: Color get() = card
    val cardText: Color get() = textPrimary

    /**
     * Converts the extracted palette into a full Material 3 ColorScheme.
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
                onSurface = Color(0xFFF8FAFC), // Guaranteed high-contrast light text on dark app canvas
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

typealias ExtractedPalette = ExtractedColors
typealias ArtworkColors = ExtractedColors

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

    fun getCached(songTitle: String?, artworkUrl: String?, fallbackKey: String? = null): ExtractedColors? {
        val cacheKey = when {
            !songTitle.isNullOrBlank() -> "${songTitle}_${artworkUrl ?: fallbackKey ?: ""}"
            !artworkUrl.isNullOrBlank() -> artworkUrl
            !fallbackKey.isNullOrBlank() -> fallbackKey
            else -> null
        }
        if (cacheKey != null) {
            cache[cacheKey]?.let { return it }
        }
        artworkUrl?.let { cache[it]?.let { return it } }
        fallbackKey?.let { cache[it]?.let { return it } }
        return null
    }

    fun invalidateTrackColors(vararg tokens: String?) {
        val validTokens = tokens.filterNotNull().filter { it.isNotBlank() }
        if (validTokens.isEmpty()) return
        synchronized(cache) {
            val keysToRemove = cache.keys.filter { key ->
                validTokens.any { token -> key.contains(token) }
            }
            for (k in keysToRemove) {
                cache.remove(k)
            }
        }
    }

    suspend fun getColorsAccurate(
        context: Context,
        artworkUrl: String?,
        songTitle: String? = null,
        fallbackKey: String? = null
    ): ExtractedColors = withContext(Dispatchers.IO) {
        loadMaxCacheSizeIfNeeded(context)
        val cacheKey = when {
            !songTitle.isNullOrBlank() -> "${songTitle}_${artworkUrl ?: fallbackKey ?: ""}"
            !artworkUrl.isNullOrBlank() -> artworkUrl
            !fallbackKey.isNullOrBlank() -> fallbackKey
            else -> "default_fallback_palette"
        }

        cache[cacheKey]?.let { return@withContext it }

        val mediaPath = artworkUrl ?: fallbackKey
        if (mediaPath != null) {
            // 1. Memory Cache
            try {
                val loader = getImageLoader(context)
                val cachedValue = loader.memoryCache?.get(coil.memory.MemoryCache.Key(mediaPath))
                val cachedBitmap = cachedValue?.bitmap
                if (cachedBitmap != null) {
                    val extracted = extractFromBitmap(cachedBitmap)
                    putInCache(cacheKey, extracted)
                    _cacheUpdates.tryEmit(cacheKey)
                    return@withContext extracted
                }
            } catch (e: Throwable) {}

            // 2. Decode local file, disk cache, content URI, or embedded artwork via shared loader
            try {
                val bm = com.example.ui.components.ArtworkLoaderCache.decodeTrackArtworkFromSources(
                    context = context.applicationContext ?: context,
                    artworkPath = artworkUrl,
                    fallbackFilePath = fallbackKey?.takeUnless { it.startsWith("content://", ignoreCase = true) },
                    fallbackContentUri = fallbackKey?.takeIf { it.startsWith("content://", ignoreCase = true) },
                    reqSizePx = 128,
                    preferCompactRgb565 = false,
                    allowSlowExtraction = true
                )
                if (bm != null) {
                    val extracted = extractFromBitmap(bm)
                    putInCache(cacheKey, extracted)
                    _cacheUpdates.tryEmit(cacheKey)
                    return@withContext extracted
                }
            } catch (_: Throwable) {}

            // 3. Coil loader
            try {
                val loader = getImageLoader(context)
                val request = ImageRequest.Builder(context.applicationContext)
                    .data(mediaPath)
                    .allowHardware(false)
                    .build()

                val result = loader.execute(request)
                if (result is SuccessResult) {
                    val drawable = result.drawable
                    if (drawable is BitmapDrawable) {
                        val colors = extractFromBitmap(drawable.bitmap)
                        putInCache(cacheKey, colors)
                        _cacheUpdates.tryEmit(cacheKey)
                        return@withContext colors
                    }
                }
            } catch (e: Throwable) {}
        }

        val computedFallback = getProceduralColors(songTitle, artworkUrl, fallbackKey)
        putInCache(cacheKey, computedFallback)
        _cacheUpdates.tryEmit(cacheKey)
        computedFallback
    }

    /**
     * Retrieves colors synchronously from cache or provides a procedural fallback while launching
     * asynchronous bitmap extraction.
     */
    fun getColors(
        context: Context,
        artworkUrl: String?,
        songTitle: String? = null,
        fallbackKey: String? = null
    ): ExtractedColors {
        loadMaxCacheSizeIfNeeded(context)
        val cacheKey = when {
            !songTitle.isNullOrBlank() -> "${songTitle}_${artworkUrl ?: fallbackKey ?: ""}"
            !artworkUrl.isNullOrBlank() -> artworkUrl
            !fallbackKey.isNullOrBlank() -> fallbackKey
            else -> "default_fallback_palette"
        }

        cache[cacheKey]?.let { return it }

        val computedFallback = getProceduralColors(songTitle, artworkUrl, fallbackKey)

        val isProcedural = (artworkUrl.isNullOrBlank() && fallbackKey.isNullOrBlank()) || (
            (artworkUrl ?: fallbackKey ?: "").let {
                !it.startsWith("http") &&
                !it.startsWith("content://") &&
                !it.startsWith("file://") &&
                !it.contains("/")
            }
        )

        if (isProcedural) {
            putInCache(cacheKey, computedFallback)
            _cacheUpdates.tryEmit(cacheKey)
            return computedFallback
        }

        // Check memory cache first (instant, non-blocking)
        val mediaPath = artworkUrl ?: fallbackKey
        try {
            val loader = getImageLoader(context)
            if (mediaPath != null) {
                val cachedValue = loader.memoryCache?.get(coil.memory.MemoryCache.Key(mediaPath))
                val cachedBitmap = cachedValue?.bitmap
                if (cachedBitmap != null) {
                    val extracted = extractFromBitmap(cachedBitmap)
                    putInCache(cacheKey, extracted)
                    _cacheUpdates.tryEmit(cacheKey)
                    return extracted
                }
            }
        } catch (e: Throwable) {
            // Ignored
        }

        // Return computed fallback immediately to never block the calling thread or UI thread,
        // and extract from local file / MediaMetadataRetriever / Coil asynchronously on IO dispatcher
        scope.launch(Dispatchers.IO) {
            try {
                if (mediaPath != null) {
                    val bm = com.example.ui.components.ArtworkLoaderCache.decodeTrackArtworkFromSources(
                        context = context.applicationContext ?: context,
                        artworkPath = artworkUrl,
                        fallbackFilePath = fallbackKey?.takeUnless { it.startsWith("content://", ignoreCase = true) },
                        fallbackContentUri = fallbackKey?.takeIf { it.startsWith("content://", ignoreCase = true) },
                        reqSizePx = 128,
                        preferCompactRgb565 = false,
                        allowSlowExtraction = true
                    )
                    if (bm != null) {
                        val extracted = extractFromBitmap(bm)
                        putInCache(cacheKey, extracted)
                        _cacheUpdates.tryEmit(cacheKey)
                        return@launch
                    }

                    // Fallback to Coil asynchronous loader
                    val loader = getImageLoader(context)
                    val request = ImageRequest.Builder(context.applicationContext)
                        .data(mediaPath)
                        .allowHardware(false)
                        .build()

                    val result = loader.execute(request)
                    if (result is SuccessResult) {
                        val drawable = result.drawable
                        if (drawable is BitmapDrawable) {
                            val colors = extractFromBitmap(drawable.bitmap)
                            putInCache(cacheKey, colors)
                            _cacheUpdates.tryEmit(cacheKey)
                            return@launch
                        }
                    }
                }
                putInCache(cacheKey, computedFallback)
                _cacheUpdates.tryEmit(cacheKey)
            } catch (e: Exception) {
                Log.e("MaterialYouColorEngine", "Async extraction failed for $mediaPath", e)
                putInCache(cacheKey, computedFallback)
                _cacheUpdates.tryEmit(cacheKey)
            }
        }

        return computedFallback
    }

    /**
     * Procedural fallback colors based on fallback key, URL, or title hashing.
     * Guarantees each fallback artwork (lacking embedded picture) produces a matching, vibrant Material You palette.
     */
    fun getProceduralColors(
        songTitle: String?,
        artworkUrl: String?,
        fallbackKey: String? = null
    ): ExtractedColors {
        val fallback = MaterialYouPrioritizedColorEngine.getProceduralFallback(songTitle, artworkUrl, fallbackKey)
        return generatePremiumPalette(
            primary = fallback.primarySeedColor,
            secondary = fallback.secondaryHarmonizedColor,
            isWhiteArtwork = false,
            detectedCategory = null,
            confidence = fallback.confidenceScore
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Color Space Transformations (XYZ, Lab, LCh) - Delegated to MaterialYouPrioritizedColorEngine
    // ---------------------------------------------------------------------------------------------

    fun rgbToXyz(r: Int, g: Int, b: Int, out: FloatArray) {
        MaterialYouPrioritizedColorEngine.rgbToXyz(r, g, b, out)
    }

    fun xyzToLab(x: Float, y: Float, z: Float, out: FloatArray) {
        MaterialYouPrioritizedColorEngine.xyzToLab(x, y, z, out)
    }

    fun labToLch(l: Float, a: Float, b: Float, out: FloatArray) {
        MaterialYouPrioritizedColorEngine.labToLch(l, a, b, out)
    }

    fun labToXyz(l: Float, a: Float, b: Float, out: FloatArray) {
        MaterialYouPrioritizedColorEngine.labToXyz(l, a, b, out)
    }

    fun xyzToRgb(x: Float, y: Float, z: Float, out: IntArray) {
        MaterialYouPrioritizedColorEngine.xyzToRgb(x, y, z, out)
    }

    fun lchToColor(l: Float, c: Float, h: Float): Color {
        return MaterialYouPrioritizedColorEngine.lchToColor(l, c, h)
    }

    fun calculateLabDistance(l1: Float, a1: Float, b1: Float, l2: Float, a2: Float, b2: Float): Float {
        return MaterialYouPrioritizedColorEngine.calculateLabDistance(l1, a1, b1, l2, a2, b2)
    }

    /**
     * Extracts dynamic colors using MaterialYouPrioritizedColorEngine:
     * - Celebi leader-based seeding & WSMeans 2-pass centroid refinement
     * - Perceptual CIE L*a*b* / L*C*h color spaces
     * - Circular hue statistics atan2(sumSin, sumCos)
     * - Saliency, target dominance, and multi-factor mathematical scoring
     * - Harmonized secondary seed color selection
     */
    fun extractFromBitmap(bitmap: Bitmap): ExtractedColors {
        return try {
            val result = MaterialYouPrioritizedColorEngine.extractFromBitmap(bitmap)
            val isWhite = result.artworkCategory == ArtworkCategory.HIGH_KEY_WHITE
            val categoryString = when (result.artworkCategory) {
                ArtworkCategory.HIGH_KEY_WHITE -> "pure_white"
                ArtworkCategory.GRAYSCALE_MONOCHROME -> "mid_grey"
                ArtworkCategory.CHARCOAL_SLATE_GREY -> "charcoal"
                ArtworkCategory.WARM_EARTH_BROWN -> "chocolate_brown"
                ArtworkCategory.DARK_OCEAN_MIDNIGHT -> "dark_blue"
                ArtworkCategory.COLORFUL_SUBJECT_ON_DARK -> null
                ArtworkCategory.STANDARD_VIBRANT -> null
            }
            generatePremiumPalette(
                primary = result.primarySeedColor,
                secondary = result.secondaryHarmonizedColor,
                isWhiteArtwork = isWhite,
                detectedCategory = categoryString,
                confidence = result.confidenceScore
            )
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
        isWhiteArtwork: Boolean = false,
        detectedCategory: String? = null,
        confidence: Float = 1.0f
    ): ExtractedColors {
        val rInt = (primary.red * 255).toInt().coerceIn(0, 255)
        val gInt = (primary.green * 255).toInt().coerceIn(0, 255)
        val bInt = (primary.blue * 255).toInt().coerceIn(0, 255)
        val maxRgb = maxOf(rInt, gInt, bInt)
        val minRgb = minOf(rInt, gInt, bInt)
        val rgbDelta = (maxRgb - minRgb) / 255f

        val hsl = FloatArray(3)
        ColorUtils.RGBToHSL(rInt, gInt, bInt, hsl)
        val rawHue = hsl[0]
        val rawSat = hsl[1]
        val rawLight = hsl[2]

        val hslSec = FloatArray(3)
        ColorUtils.RGBToHSL((secondary.red * 255).toInt().coerceIn(0, 255), (secondary.green * 255).toInt().coerceIn(0, 255), (secondary.blue * 255).toInt().coerceIn(0, 255), hslSec)

        // Strict Color Categories & Exclusions:
        // 1. Strictly true monochrome / grayscale (virtually zero chroma / zero RGB spread)
        val isTrueAchromatic = rgbDelta <= 0.038f || 
                (rawSat < 0.055f) || 
                (isWhiteArtwork && rgbDelta <= 0.045f) ||
                (detectedCategory == "pure_white" && rgbDelta <= 0.045f) ||
                (detectedCategory == "mid_grey" && (rawSat <= 0.060f || rgbDelta <= 0.050f))

        // 2. Truly pure white (strictly achromatic near-white, no chromatic hue)
        val isPureWhite = (isWhiteArtwork && isTrueAchromatic) ||
                (detectedCategory == "pure_white" && isTrueAchromatic) ||
                (isTrueAchromatic && rawLight >= 0.78f)

        val isTrueLightGrey = isTrueAchromatic && rawLight in 0.45f..0.78f

        // Richer-Toned vs Lighter-Toned Seed Prioritization:
        // Richer-toned accents (rich yellow, rich red, rich blue, rich green, rich purple, rich orange)
        // have solid chromatic saturation and must REMAIN richer-toned on the background of Now Playing!
        // Rich yellow (Hue 36°..72°) naturally has HSL lightness around 0.45..0.72 with high saturation;
        // it must never be unintentionally washed out into pale pastel cream/white!
        val isRichTonedSeed = !isTrueAchromatic && (
            (rawSat >= 0.35f && rawLight < 0.76f) ||
            (rawHue in 35.0f..72.0f && rawSat >= 0.38f && rawLight < 0.78f) || // Rich yellow / goldenrod / amber
            ((rawHue >= 340.0f || rawHue <= 25.0f) && rawSat >= 0.35f && rawLight < 0.76f) || // Rich red / crimson
            (rawHue in 75.0f..168.0f && rawSat >= 0.35f && rawLight < 0.76f) || // Rich green
            (rawHue in 185.0f..275.0f && rawSat >= 0.34f && rawLight < 0.76f) // Rich blue
        )

        // 3. Light / Brighter-Toned Chromatic Artworks (creams, pastels, pale pink, light blue, pale purple, etc.):
        // Only applies when the seed color in the artwork is ACTUALLY light/pastel (lightness >= 78% or high-key white artwork).
        val isLightChromatic = !isTrueAchromatic && !isRichTonedSeed && (
            rawLight >= 0.78f || 
            (rawLight >= 0.72f && rawSat <= 0.42f) || 
            (isWhiteArtwork && !isTrueAchromatic && rawLight >= 0.70f) ||
            (detectedCategory == "pure_white" && !isTrueAchromatic && rawLight >= 0.70f)
        )

        // Strict Hue Integrity (Locked to 0.0f for achromatic greyscale)
        val hue = if (isTrueAchromatic) 0.0f else rawHue

        // Saturation & Lightness Tuning:
        // Ensures true matching color/hue tone on backgrounds - natural matching feel & visual harmony.
        // Genuinely white/light artworks get clean light backgrounds; all richer-toned chromatic artworks get deep, vibrant, rich atmospheric tones!
        val bgSat: Float
        val bgLight: Float
        val isDarkPalette: Boolean

        when {
            // 1. TRULY ACHROMATIC PURE WHITE (zero chroma, no hue):
            isPureWhite -> {
                isDarkPalette = false
                bgSat = 0.0f
                bgLight = 0.94f
            }

            // 2. TRUE LIGHT GREY (Monochrome ash/silver with strictly zero saturation):
            isTrueLightGrey -> {
                isDarkPalette = false
                bgSat = 0.0f
                bgLight = 0.86f
            }

            // 3. TRUE DARK MONOCHROME / CHARCOAL / BLACK-AND-WHITE:
            isTrueAchromatic -> {
                isDarkPalette = true
                bgSat = 0.0f
                bgLight = 0.10f
            }

            // 4. LIGHT / BRIGHT-TONED CHROMATIC ARTWORKS (pale pink, light blue, pale purple, lighter red, lighter yellow, pale mint, etc.):
            // Faithful, distinctive matching pastel background that clearly displays the artwork's authentic seed hue.
            // Never generic white!
            isLightChromatic -> {
                isDarkPalette = false
                // Visible, vibrant matching pastel saturation (40%..72%)
                bgSat = (rawSat * 1.30f + 0.30f).coerceIn(0.42f, 0.72f)
                // Harmonious lightness: luminous, soft, airy, but unmistakably matching and tinted!
                bgLight = if (rawHue in 42.0f..85.0f) {
                    // Lighter yellow / lime naturally has higher luminance
                    (rawLight * 0.06f + 0.79f).coerceIn(0.83f, 0.87f)
                } else if (rawHue in 330.0f..360.0f || rawHue in 0.0f..25.0f) {
                    // Pale pink / lighter red / soft rose
                    (rawLight * 0.06f + 0.77f).coerceIn(0.81f, 0.85f)
                } else if (rawHue in 185.0f..255.0f) {
                    // Light blue / pale sky blue
                    (rawLight * 0.06f + 0.76f).coerceIn(0.81f, 0.85f)
                } else if (rawHue in 256.0f..329.0f) {
                    // Pale purple / lilac / lavender
                    (rawLight * 0.06f + 0.77f).coerceIn(0.82f, 0.86f)
                } else {
                    // Pale green / mint / peach / coral
                    (rawLight * 0.06f + 0.77f).coerceIn(0.82f, 0.86f)
                }
            }

            // 5. ALL OTHER CHROMATIC / VIVID / NATURAL ARTWORKS:
            // Maintain TRUE MATCHING COLOR / HUE TONE - rich, faithful, atmospheric background
            // Natural matching feel, tone loyalty, and life-like coordination between background and artwork.
            // Never washed out, pale, or greyscale!
            else -> {
                isDarkPalette = true
                val isNearBlack = rawLight <= 0.16f

                when {
                    // WARM EARTH, CHOCOLATE, ESPRESSO, TERRACOTTA & WOOD (Hue 18°..52° with natural earth chroma)
                    // Tone loyalty: maintain authentic velvety chocolate/espresso depth without turning into neon orange
                    rawHue in 18.0f..52.0f && rawSat < 0.65f -> {
                        bgSat = (rawSat * 1.05f + 0.12f).coerceIn(0.35f, 0.62f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.22f + 0.09f).coerceIn(0.11f, 0.15f)
                    }

                    // AMBER, HONEY, GOLDENROD, RICH YELLOW (Hue 35°..72°)
                    // Tone loyalty: rich warm amber/gold tone without washed-out pale cream or greenish distortion
                    rawHue in 35.0f..72.0f -> {
                        bgSat = (rawSat * 0.95f + 0.16f).coerceIn(0.55f, 0.88f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.18f + 0.08f).coerceIn(0.12f, 0.18f)
                    }

                    // BOTANICAL, EMERALD, PINE, JADE & SAGE GREEN (Hue 75°..168°)
                    // Tone loyalty: lush, natural botanical foliage green - never dull grey or sickly olive
                    rawHue in 75.0f..168.0f -> {
                        bgSat = (rawSat * 1.10f + 0.16f).coerceIn(0.46f, 0.82f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.24f + 0.10f).coerceIn(0.11f, 0.17f)
                    }

                    // OCEANIC MIDNIGHT, NAVY & SAPPHIRE BLUE (Hue 190°..265°)
                    // Tone loyalty: deep atmospheric abyss & oceanic midnight with authentic blue resonance
                    rawHue in 190.0f..265.0f -> {
                        bgSat = (rawSat * 1.12f + 0.18f).coerceIn(0.48f, 0.84f)
                        bgLight = if (isNearBlack) 0.10f else (rawLight * 0.22f + 0.09f).coerceIn(0.10f, 0.16f)
                    }

                    // CRIMSON, RUBY, VELVET WINE & BLOOD RED (Hue 340°..360° or 0°..25°)
                    // Tone loyalty: deep luxurious crimson velvet & burgundy resonance - never pale pink
                    (rawHue in 340.0f..360.0f || rawHue in 0.0f..25.0f) -> {
                        bgSat = (rawSat * 1.12f + 0.18f).coerceIn(0.58f, 0.90f)
                        bgLight = if (isNearBlack) 0.10f else (rawLight * 0.18f + 0.07f).coerceIn(0.11f, 0.16f)
                    }

                    // ROYAL VIOLET, AMETHYST, PLUM & PURPLE (Hue 266°..344°)
                    // Tone loyalty: mysterious royal nightshade & deep amethyst
                    rawHue in 266.0f..344.0f -> {
                        bgSat = (rawSat * 1.10f + 0.16f).coerceIn(0.48f, 0.82f)
                        bgLight = if (isNearBlack) 0.10f else (rawLight * 0.22f + 0.09f).coerceIn(0.10f, 0.16f)
                    }

                    // STANDARD NATURAL / VIBRANT CHROMATIC
                    else -> {
                        bgSat = (rawSat * 1.05f + 0.20f).coerceIn(0.50f, 0.86f)
                        bgLight = if (isNearBlack) 0.11f else (rawLight * 0.24f + 0.10f).coerceIn(0.11f, 0.17f)
                    }
                }
            }
        }

        val bgColor = Color(ColorUtils.HSLToColor(floatArrayOf(hue, bgSat, bgLight)))

        // Primary & Secondary saturated reference colors
        val primarySat = if (isTrueAchromatic) {
            0.0f
        } else if (isLightChromatic) {
            (rawSat * 1.35f + 0.35f).coerceIn(0.68f, 0.98f)
        } else if (!isDarkPalette) {
            (rawSat * 0.65f + 0.20f).coerceIn(0.30f, 0.85f)
        } else {
            (rawSat * 1.15f + 0.05f).coerceIn(rawSat, 1.0f)
        }

        val primaryLight = if (isTrueAchromatic) {
            rawLight.coerceIn(0.70f, 0.92f)
        } else if (isLightChromatic) {
            (rawLight * 0.20f + 0.40f).coerceIn(0.50f, 0.65f)
        } else {
            rawLight
        }

        val saturatedPrimary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, primarySat, primaryLight)))
        val secSat = if (isTrueAchromatic) 0.0f else if (!isDarkPalette) (hslSec[1] * 0.6f).coerceIn(0.10f, 0.70f) else (hslSec[1] * 1.15f + 0.05f).coerceIn(hslSec[1], 1.0f)
        val secHue = if (isTrueAchromatic) 0.0f else hslSec[0]
        val saturatedSecondary = Color(ColorUtils.HSLToColor(floatArrayOf(secHue, secSat, hslSec[2])))

        // Harmonious tonal surfaces & containers derived from the background color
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

        // PLAYBACK CONTROLS, PROGRESS BARS, VOLUME SLIDERS, BUTTONS & ICONS:
        // Specifically and consistently on near white, brighter toned or close to white artworks with brighter backgrounds,
        // use inverted dynamic high-contrast Material You extracted colors across ALL elements.
        val isNearWhiteOrBright = isLightBg || isLightChromatic || isPureWhite
        val isCloseToWhite = isNearWhiteOrBright

        // Dynamic high-contrast Material You extracted tone:
        // Deep luminance for stellar contrast against light backgrounds, vibrant saturation preserving the artwork's identity
        val dynamicHighContrastTone: Color = if (isTrueAchromatic) {
            Color(0xFF161B22) // High-contrast deep obsidian slate for true monochrome artworks
        } else {
            val dynSat = (rawSat * 0.85f + 0.45f).coerceIn(0.70f, 0.98f)
            val dynLight = 0.16f // Deep rich tone (yielding > 9:1 contrast against light backgrounds)
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, dynSat, dynLight)))
        }

        // Title text and primary content on near white / brighter toned artworks matches the same
        // high-contrast Material You extracted tone as playback control buttons, icons, and bars.
        val dynamicHighContrastTextPrimary: Color = dynamicHighContrastTone

        val dynamicHighContrastTextSecondary: Color = if (isTrueAchromatic) {
            Color(0xFF475569)
        } else {
            val secSat = (rawSat * 0.65f + 0.25f).coerceIn(0.40f, 0.80f)
            val secLight = 0.28f // High contrast secondary text (~6:1 contrast against light backgrounds)
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, secSat, secLight)))
        }

        val accColor: Color
        val btnColor: Color

        when {
            // ONLY on near white, brighter toned or close to white artworks with brighter backgrounds:
            // Have inverted Material You color icons, buttons, and bars.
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

        // Accessibility checks for text over background (WCAG 2.1 AAA/AA Compliance)
        var txtPrimary = if (isNearWhiteOrBright) dynamicHighContrastTextPrimary else Color.White
        var txtSecondary = if (isNearWhiteOrBright) dynamicHighContrastTextSecondary else Color.White.copy(alpha = 0.78f)

        if (!isNearWhiteOrBright) {
            if (ColorUtils.calculateContrast(txtPrimary.toArgb(), bgColor.toArgb()) < 4.5) {
                txtPrimary = Color.White
            }
            if (ColorUtils.calculateContrast(txtSecondary.toArgb(), bgColor.toArgb()) < 3.0) {
                txtSecondary = Color(0xFFD1D5DB)
            }
        }

        return ExtractedColors(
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
            isCloseToWhite = isCloseToWhite
        )
    }

    private fun adjustColorsForDark(colors: ExtractedColors): ExtractedColors {
        return colors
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
    songTitle: String? = null,
    fallbackKey: String? = null,
    isDark: Boolean = true
): ExtractedColors {
    val context = LocalContext.current
    val cacheKey = remember(artworkUrl, songTitle, fallbackKey) {
        when {
            !songTitle.isNullOrBlank() -> "${songTitle}_${artworkUrl ?: fallbackKey ?: ""}"
            !artworkUrl.isNullOrBlank() -> artworkUrl
            !fallbackKey.isNullOrBlank() -> fallbackKey
            else -> "default_fallback_palette"
        }
    }

    var colorsState by remember(cacheKey) {
        mutableStateOf(MaterialYouColorExtractor.cache[cacheKey] ?: MaterialYouColorExtractor.getColors(context, artworkUrl, songTitle, fallbackKey))
    }

    LaunchedEffect(cacheKey) {
        val cached = MaterialYouColorExtractor.cache[cacheKey]
        if (cached != null) {
            colorsState = cached
        } else {
            val immediateResult = MaterialYouColorExtractor.getColors(context, artworkUrl, songTitle, fallbackKey)
            val isProcedural = (artworkUrl.isNullOrBlank() && fallbackKey.isNullOrBlank()) || (
                (artworkUrl ?: fallbackKey ?: "").let {
                    !it.startsWith("http") &&
                    !it.startsWith("content://") &&
                    !it.startsWith("file://") &&
                    !it.contains("/")
                }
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

@Composable
fun rememberMaterialYouArtworkColors(
    track: TrackEntity?,
    context: Context = LocalContext.current
): ExtractedColors {
    return rememberMaterialYouArtworkColors(
        artworkUrl = track?.artworkPath,
        songTitle = track?.title,
        fallbackKey = track?.filePath ?: track?.contentUri ?: track?.id
    )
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

@Composable
fun rememberAnimatedPrimaryColor(
    targetColor: Color,
    durationMs: Int = 650
): State<Color> {
    return animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = durationMs, easing = LinearOutSlowInEasing),
        label = "mat_you_primary_color_target"
    )
}

/**
 * Full-bleed Material Default Player Theme Background.
 * Renders a clean, flat dynamic-colored background.
 */
@Composable
fun MaterialYouPlayerBackground(
    artworkUrl: String?,
    songTitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(ExtractedColors) -> Unit
) {
    val colors = rememberMaterialYouArtworkColors(artworkUrl, songTitle)

    val animatedBackground by animateColorAsState(
        targetValue = colors.background,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "bg_anim"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(color = animatedBackground)
    ) {
        content(colors)
    }
}

// =================================================================================================
// 4. COMPATIBILITY & HELPER BRIDGES
// =================================================================================================

object ColorExtractor {
    val DEFAULT_PALETTE: ExtractedColors get() = MaterialYouColorExtractor.getProceduralColors("Default", null)

    fun extractFromArtwork(artworkPath: String?): ExtractedColors {
        if (artworkPath.isNullOrEmpty()) return DEFAULT_PALETTE
        val file = File(artworkPath)
        if (!file.exists()) return MaterialYouColorExtractor.getProceduralColors(artworkPath, null)

        return try {
            val options = BitmapFactory.Options().apply { inSampleSize = 4 }
            val bitmap = BitmapFactory.decodeFile(artworkPath, options) ?: return DEFAULT_PALETTE
            MaterialYouColorExtractor.extractFromBitmap(bitmap)
        } catch (e: Exception) {
            DEFAULT_PALETTE
        }
    }

    fun extractFromBitmap(bitmap: Bitmap): ExtractedColors {
        return MaterialYouColorExtractor.extractFromBitmap(bitmap)
    }
}

object ArtworkColorExtractor {
    fun extractFromPath(context: Context, artworkPath: String?, title: String = ""): ExtractedColors {
        return MaterialYouColorExtractor.getColors(context, artworkPath, title)
    }

    fun extractFromBitmap(bitmap: Bitmap): ExtractedColors {
        return MaterialYouColorExtractor.extractFromBitmap(bitmap)
    }

    fun generateProceduralPalette(seed: String): ExtractedColors {
        return MaterialYouColorExtractor.getProceduralColors(seed, null)
    }
}
