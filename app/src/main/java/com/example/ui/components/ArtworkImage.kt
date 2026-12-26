package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.collection.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.min
import com.example.ui.theme.DynamicFallbackColorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.roundToInt

internal object ArtworkLoaderCache {
    private const val MISSING_TTL_MS = 120_000L // 2 minutes so transient failures/new tags recover cleanly
    private const val DISK_CACHE_DIR_NAME = "album_art_cache"

    // Bound bitmap memory cache to 1/8th of available JVM heap (clamped between 8 MiB and 32 MiB)
    private val maxCacheKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
        .toInt()
        .coerceIn(8 * 1024, 32 * 1024)

    val bitmapMemoryCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    // Track sources confirmed to have no readable artwork (TTL-bounded) so scrolling stays fluid
    private val negativeMissCache = LruCache<String, Long>(512)

    // Cap concurrent native MediaMetadataRetriever extractions during fast flings
    private val mmrSemaphore = Semaphore(permits = 3)

    fun calculateInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        if (rawWidth <= 0 || rawHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        var inSampleSize = 1
        if (rawHeight > reqHeight || rawWidth > reqWidth) {
            val halfHeight = rawHeight / 2
            val halfWidth = rawWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun resolveTargetPixelBucket(size: Dp, density: Float): Int {
        val rawPx = if (size.isSpecified) {
            (size.value * density).roundToInt().coerceIn(48, 768)
        } else {
            420
        }
        return when {
            rawPx <= 192 -> 192
            rawPx <= 320 -> 320
            else -> 512
        }
    }

    fun buildSourceKey(
        artworkPath: String?,
        fallbackFilePath: String?,
        fallbackContentUri: String?
    ): String = buildString {
        if (!artworkPath.isNullOrBlank()) append("a:").append(artworkPath)
        if (!fallbackFilePath.isNullOrBlank()) {
            if (isNotEmpty()) append('|')
            append("f:").append(fallbackFilePath)
        }
        if (!fallbackContentUri.isNullOrBlank()) {
            if (isNotEmpty()) append('|')
            append("c:").append(fallbackContentUri)
        }
    }

    fun buildArtworkCacheKey(sourceKey: String, targetBucketPx: Int): String =
        "$sourceKey@$targetBucketPx"

    fun isUriScheme(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return path.startsWith("content://", ignoreCase = true) ||
            path.startsWith("file://", ignoreCase = true) ||
            path.startsWith("android.resource://", ignoreCase = true)
    }

    private fun resolveDiskCacheFile(
        context: Context,
        fallbackFilePath: String?,
        fallbackContentUri: String?,
        artworkPath: String?
    ): File? {
        val identity = fallbackFilePath?.takeIf { it.isNotBlank() }
            ?: fallbackContentUri?.takeIf { it.isNotBlank() }
            ?: artworkPath?.takeIf { it.isNotBlank() }
            ?: return null
        val dir = File(context.filesDir, DISK_CACHE_DIR_NAME)
        val hash = try {
            val digest = MessageDigest.getInstance("SHA-256").digest(identity.toByteArray(Charsets.UTF_8))
            buildString(24) {
                for (i in 0 until 12) {
                    val b = digest[i].toInt() and 0xFF
                    append("0123456789abcdef"[b ushr 4])
                    append("0123456789abcdef"[b and 0x0F])
                }
            }
        } catch (_: Exception) {
            identity.hashCode().toUInt().toString(16)
        }
        return File(dir, "art_$hash.img")
    }

    private fun writeDiskCacheAtomically(target: File, bytes: ByteArray) {
        if (bytes.isEmpty()) return
        try {
            val parent = target.parentFile ?: return
            if (!parent.exists()) parent.mkdirs()
            val tmp = File(parent, "${target.name}.${System.nanoTime()}.tmp")
            FileOutputStream(tmp).use { it.write(bytes) }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } catch (_: Exception) {
            // Non-fatal disk cache failure
        }
    }

    fun decodeSampledFile(path: String, reqSizePx: Int, preferCompactRgb565: Boolean): Bitmap? {
        val cleanPath = if (path.startsWith("file://", ignoreCase = true)) {
            Uri.parse(path).path ?: return null
        } else {
            path
        }
        val file = File(cleanPath)
        if (!file.exists() || file.length() <= 0L) return null

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(cleanPath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqSizePx, reqSizePx)
            inPreferredConfig = if (
                preferCompactRgb565 &&
                bounds.outMimeType?.equals("image/jpeg", ignoreCase = true) == true
            ) {
                Bitmap.Config.RGB_565
            } else {
                Bitmap.Config.ARGB_8888
            }
        }
        return BitmapFactory.decodeFile(cleanPath, decodeOpts)
    }

    fun decodeSampledBytes(bytes: ByteArray, reqSizePx: Int, preferCompactRgb565: Boolean): Bitmap? {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqSizePx, reqSizePx)
            inPreferredConfig = if (
                preferCompactRgb565 &&
                bounds.outMimeType?.equals("image/jpeg", ignoreCase = true) == true
            ) {
                Bitmap.Config.RGB_565
            } else {
                Bitmap.Config.ARGB_8888
            }
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    fun decodeSampledUri(
        context: Context,
        uriString: String,
        reqSizePx: Int,
        preferCompactRgb565: Boolean
    ): Bitmap? {
        val uri = try {
            Uri.parse(uriString)
        } catch (_: Exception) {
            return null
        }
        if (uri.scheme.equals("file", ignoreCase = true)) {
            return uri.path?.let { decodeSampledFile(it, reqSizePx, preferCompactRgb565) }
        }
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null
        } catch (_: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqSizePx, reqSizePx)
            inPreferredConfig = if (
                preferCompactRgb565 &&
                bounds.outMimeType?.equals("image/jpeg", ignoreCase = true) == true
            ) {
                Bitmap.Config.RGB_565
            } else {
                Bitmap.Config.ARGB_8888
            }
        }
        return try {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractEmbeddedPictureBytes(
        context: Context,
        fallbackFilePath: String?,
        fallbackContentUri: String?
    ): ByteArray? {
        // 1. Prefer contentUri first under Scoped Storage (Android 10-16)
        if (!fallbackContentUri.isNullOrBlank()) {
            var mmr: MediaMetadataRetriever? = null
            try {
                mmr = MediaMetadataRetriever()
                mmr.setDataSource(context, Uri.parse(fallbackContentUri))
                val art = mmr.embeddedPicture
                if (art != null && art.isNotEmpty()) return art
            } catch (_: Exception) {
                // Fall through to direct file path
            } finally {
                try {
                    mmr?.release()
                } catch (_: Exception) {
                    // ignore
                }
            }
        }
        // 2. Fallback to direct file path (imported tracks, local storage, or OEM MediaStore quirks)
        if (!fallbackFilePath.isNullOrBlank()) {
            val file = File(fallbackFilePath)
            if (file.exists() && file.length() > 0L) {
                var mmr: MediaMetadataRetriever? = null
                try {
                    mmr = MediaMetadataRetriever()
                    mmr.setDataSource(fallbackFilePath)
                    val art = mmr.embeddedPicture
                    if (art != null && art.isNotEmpty()) return art
                } catch (_: Exception) {
                    // Ignore failure
                } finally {
                    try {
                        mmr?.release()
                    } catch (_: Exception) {
                        // ignore
                    }
                }
            }
        }
        return null
    }

    private fun loadMediaStoreThumbnail(
        context: Context,
        contentUriString: String?,
        reqSizePx: Int
    ): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || contentUriString.isNullOrBlank()) {
            return null
        }
        return try {
            val uri = Uri.parse(contentUriString)
            val safeSize = reqSizePx.coerceIn(128, 512)
            context.contentResolver.loadThumbnail(uri, Size(safeSize, safeSize), null)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Full non-short-circuiting artwork decoder shared by Compose [ArtworkImage],
     * `AudioPlaybackService`, `LockScreenActivity`, and `MaterialYouArtworkColorEngine`.
     *
     * Priority:
     * 1. Explicit local file `artworkPath` (imported / user-edited artwork)
     * 2. Atomic local disk cache of previously extracted embedded artwork (<1 ms hit)
     * 3. Track-specific `MediaMetadataRetriever.embeddedPicture` (contentUri, then filePath)
     * 4. `artworkPath` as `content://` or `file://` URI via `ContentResolver`
     * 5. `ContentResolver.loadThumbnail` on Android 10+
     */
    fun decodeTrackArtworkFromSources(
        context: Context,
        artworkPath: String?,
        fallbackFilePath: String?,
        fallbackContentUri: String?,
        reqSizePx: Int,
        preferCompactRgb565: Boolean,
        allowSlowExtraction: Boolean = true
    ): Bitmap? {
        // 1. Explicit local artwork file (highest priority: user-edited or imported cover)
        if (!artworkPath.isNullOrBlank() && !isUriScheme(artworkPath)) {
            try {
                val decoded = decodeSampledFile(artworkPath, reqSizePx, preferCompactRgb565)
                if (decoded != null) return decoded
            } catch (_: OutOfMemoryError) {
                return null
            } catch (_: Exception) {
                // Fall through
            }
        }

        // 2. Fast local disk cache for previously extracted embedded artwork
        val diskCacheFile = resolveDiskCacheFile(context, fallbackFilePath, fallbackContentUri, artworkPath)
        if (diskCacheFile != null && diskCacheFile.exists() && diskCacheFile.length() > 0L) {
            try {
                val cached = decodeSampledFile(diskCacheFile.absolutePath, reqSizePx, preferCompactRgb565)
                if (cached != null) return cached
            } catch (_: OutOfMemoryError) {
                return null
            } catch (_: Exception) {
                // Corrupt disk cache entry; delete and re-extract
                try { diskCacheFile.delete() } catch (_: Exception) {}
            }
        }

        if (!allowSlowExtraction) return null

        // 3. Track-specific embedded picture (avoids shared MediaStore ALBUM_ID collisions)
        if (!fallbackContentUri.isNullOrBlank() || !fallbackFilePath.isNullOrBlank()) {
            try {
                val embeddedBytes = extractEmbeddedPictureBytes(context, fallbackFilePath, fallbackContentUri)
                if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
                    val decoded = decodeSampledBytes(embeddedBytes, reqSizePx, preferCompactRgb565)
                    if (decoded != null) {
                        if (diskCacheFile != null) {
                            writeDiskCacheAtomically(diskCacheFile, embeddedBytes)
                        }
                        return decoded
                    }
                }
            } catch (_: OutOfMemoryError) {
                return null
            } catch (_: Exception) {
                // Fall through
            }
        }

        // 4. MediaStore albumart or file:// URI via ContentResolver
        if (!artworkPath.isNullOrBlank() && isUriScheme(artworkPath)) {
            try {
                val decoded = decodeSampledUri(context, artworkPath, reqSizePx, preferCompactRgb565)
                if (decoded != null) return decoded
            } catch (_: OutOfMemoryError) {
                return null
            } catch (_: Exception) {
                // Fall through
            }
        }

        // 5. Android 10+ MediaStore loadThumbnail fallback
        val thumb = loadMediaStoreThumbnail(context, fallbackContentUri, reqSizePx)
        if (thumb != null) {
            if (diskCacheFile != null) {
                try {
                    val baos = ByteArrayOutputStream()
                    if (thumb.compress(Bitmap.CompressFormat.JPEG, 90, baos)) {
                        writeDiskCacheAtomically(diskCacheFile, baos.toByteArray())
                    }
                } catch (_: Exception) {
                    // Non-fatal
                }
            }
            return thumb
        }

        return null
    }

    suspend fun loadTrackArtwork(
        context: Context,
        artworkPath: String?,
        fallbackFilePath: String?,
        fallbackContentUri: String?,
        reqSizePx: Int,
        preferCompactRgb565: Boolean,
        sourceKey: String,
        cacheKey: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        bitmapMemoryCache.get(cacheKey)?.let { return@withContext it }

        // Fast path: local file & disk cache bypass the native MMR semaphore completely
        val fastBitmap = decodeTrackArtworkFromSources(
            context = context,
            artworkPath = artworkPath,
            fallbackFilePath = fallbackFilePath,
            fallbackContentUri = fallbackContentUri,
            reqSizePx = reqSizePx,
            preferCompactRgb565 = preferCompactRgb565,
            allowSlowExtraction = false
        )
        if (fastBitmap != null) {
            clearMissing(sourceKey)
            bitmapMemoryCache.put(cacheKey, fastBitmap)
            return@withContext fastBitmap
        }

        if (isKnownMissing(sourceKey)) return@withContext null

        val extracted = mmrSemaphore.withPermit {
            bitmapMemoryCache.get(cacheKey)?.let { return@withPermit it }
            decodeTrackArtworkFromSources(
                context = context,
                artworkPath = artworkPath,
                fallbackFilePath = fallbackFilePath,
                fallbackContentUri = fallbackContentUri,
                reqSizePx = reqSizePx,
                preferCompactRgb565 = preferCompactRgb565,
                allowSlowExtraction = true
            )
        }

        if (extracted != null) {
            clearMissing(sourceKey)
            bitmapMemoryCache.put(cacheKey, extracted)
        } else {
            markMissing(sourceKey)
        }
        extracted
    }

    fun isKnownMissing(sourceKey: String): Boolean {
        val ts = negativeMissCache.get(sourceKey) ?: return false
        if (System.currentTimeMillis() - ts > MISSING_TTL_MS) {
            negativeMissCache.remove(sourceKey)
            return false
        }
        return true
    }

    fun markMissing(sourceKey: String) {
        negativeMissCache.put(sourceKey, System.currentTimeMillis())
    }

    fun clearMissing(sourceKey: String) {
        negativeMissCache.remove(sourceKey)
    }

    fun invalidateTrackArtwork(
        context: Context,
        artworkPath: String? = null,
        fallbackFilePath: String? = null,
        fallbackContentUri: String? = null
    ) {
        val diskFile = resolveDiskCacheFile(context, fallbackFilePath, fallbackContentUri, artworkPath)
        if (diskFile != null && diskFile.exists()) {
            try {
                diskFile.delete()
            } catch (_: Exception) {
                // ignore
            }
        }
        val matchTokens = listOfNotNull(
            artworkPath?.takeIf { it.isNotBlank() },
            fallbackFilePath?.takeIf { it.isNotBlank() },
            fallbackContentUri?.takeIf { it.isNotBlank() }
        )
        if (matchTokens.isNotEmpty()) {
            val snapshot = bitmapMemoryCache.snapshot().keys.toList()
            for (k in snapshot) {
                if (matchTokens.any { token -> k.contains(token) }) {
                    bitmapMemoryCache.remove(k)
                }
            }
            val missingSnapshot = negativeMissCache.snapshot().keys.toList()
            for (k in missingSnapshot) {
                if (matchTokens.any { token -> k.contains(token) }) {
                    negativeMissCache.remove(k)
                }
            }
        }
    }
}

@Composable
fun ArtworkImage(
    artworkPath: String?,
    modifier: Modifier = Modifier,
    size: Dp = Dp.Unspecified,
    cornerRadius: Dp = 16.dp,
    fallbackFilePath: String? = null,
    fallbackContentUri: String? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val targetBucketPx = remember(size, density) {
        ArtworkLoaderCache.resolveTargetPixelBucket(size, density)
    }
    val preferCompactRgb565 = size.isSpecified && size <= 140.dp
    val sourceKey = remember(artworkPath, fallbackFilePath, fallbackContentUri) {
        ArtworkLoaderCache.buildSourceKey(artworkPath, fallbackFilePath, fallbackContentUri)
    }
    val cacheKey = remember(sourceKey, targetBucketPx) {
        if (sourceKey.isNotEmpty()) ArtworkLoaderCache.buildArtworkCacheKey(sourceKey, targetBucketPx) else ""
    }

    var bitmap by remember(cacheKey) {
        mutableStateOf(
            if (cacheKey.isNotEmpty()) ArtworkLoaderCache.bitmapMemoryCache.get(cacheKey) else null
        )
    }

    // Stable, deterministic fallback background unique to this track matching Material You engine
    val fallbackBackgroundColor = remember(artworkPath, fallbackFilePath, fallbackContentUri) {
        DynamicFallbackColorEngine.getFallbackSeedColor(artworkPath, fallbackFilePath, fallbackContentUri)
    }
    val fallbackSecondaryColor = remember(artworkPath, fallbackFilePath, fallbackContentUri) {
        DynamicFallbackColorEngine.getFallbackSecondaryColor(artworkPath, fallbackFilePath, fallbackContentUri)
    }
    val fallbackBrush = remember(fallbackBackgroundColor, fallbackSecondaryColor) {
        Brush.linearGradient(
            listOf(
                fallbackBackgroundColor,
                fallbackSecondaryColor
            )
        )
    }

    LaunchedEffect(cacheKey) {
        if (cacheKey.isEmpty()) return@LaunchedEffect
        val cached = ArtworkLoaderCache.bitmapMemoryCache.get(cacheKey)
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }

        val loadedBitmap = ArtworkLoaderCache.loadTrackArtwork(
            context = context,
            artworkPath = artworkPath,
            fallbackFilePath = fallbackFilePath,
            fallbackContentUri = fallbackContentUri,
            reqSizePx = targetBucketPx,
            preferCompactRgb565 = preferCompactRgb565,
            sourceKey = sourceKey,
            cacheKey = cacheKey
        )

        if (loadedBitmap != null) {
            bitmap = loadedBitmap
        }
    }

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val sizeMod = if (size.isSpecified) Modifier.size(size) else Modifier
    Box(
        modifier = modifier
            .then(sizeMod)
            .clip(shape)
            .background(fallbackBrush),
        contentAlignment = Alignment.Center
    ) {
        val currentBm = bitmap
        if (currentBm != null) {
            Image(
                bitmap = currentBm.asImageBitmap(),
                contentDescription = "Album Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            if (size.isSpecified) {
                val iconDimension = (size * 0.72f).coerceAtLeast(24.dp)
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(iconDimension)
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val containerMin = min(maxWidth, maxHeight)
                    val iconDimension = if (containerMin.isSpecified && containerMin > 0.dp) {
                        (containerMin * 0.72f).coerceAtLeast(32.dp)
                    } else {
                        52.dp
                    }
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(iconDimension)
                    )
                }
            }
        }
    }
}

