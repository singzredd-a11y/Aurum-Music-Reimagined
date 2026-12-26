package com.example.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.model.TrackEntity
import com.example.player.AudioPlaybackService
import java.io.File

object WidgetUpdater {

    fun updateAllWidgets(
        context: Context,
        track: TrackEntity?,
        isPlaying: Boolean,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
        playbackMode: String = "Normal",
        isFavorite: Boolean = false
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return

        updateSmallWidgets(context, appWidgetManager, track, isPlaying)
        updateMediumWidgets(context, appWidgetManager, track, isPlaying, positionMs, durationMs, playbackMode)
        updateLargeWidgets(context, appWidgetManager, track, isPlaying, positionMs, durationMs, playbackMode, isFavorite)
    }

    private fun getPendingSelfServiceIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, AudioPlaybackService::class.java).apply {
            this.action = action
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, flags)
        } else {
            PendingIntent.getService(context, requestCode, intent, flags)
        }
    }

    private fun getPendingActionBroadcast(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            this.action = action
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun getPendingActivityIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getActivity(context, 100, intent, flags)
    }

    // 1. SMALL CAPSULE WIDGET
    fun updateSmallWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        track: TrackEntity?,
        isPlaying: Boolean,
        specificIds: IntArray? = null
    ) {
        try {
            val componentName = ComponentName(context, SmallAppWidgetProvider::class.java)
            val queriedIds = appWidgetManager.getAppWidgetIds(componentName)
            val widgetIds = if (specificIds != null && specificIds.isNotEmpty()) {
                (queriedIds + specificIds).distinct().toIntArray()
            } else {
                queriedIds
            }
            if (widgetIds.isEmpty()) return

            val views = RemoteViews(context.packageName, R.layout.widget_small)

            val clickAppIntent = getPendingActivityIntent(context)
            views.setOnClickPendingIntent(R.id.widget_small_root, clickAppIntent)
            views.setOnClickPendingIntent(R.id.widget_small_art, clickAppIntent)
            views.setOnClickPendingIntent(R.id.widget_small_text_container, clickAppIntent)

            views.setOnClickPendingIntent(
                R.id.widget_small_btn_prev,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_PREVIOUS, 101)
            )
            views.setOnClickPendingIntent(
                R.id.widget_small_btn_play_pause,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_TOGGLE, 102)
            )
            views.setOnClickPendingIntent(
                R.id.widget_small_btn_next,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_NEXT, 103)
            )

            views.setImageViewResource(
                R.id.widget_small_btn_play_pause,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            if (track != null) {
                views.setTextViewText(R.id.widget_small_title, track.title)
                views.setTextViewText(R.id.widget_small_artist, track.artist)
                val artBitmap = getCachedArtwork(track, 120, 120, cornerRadiusPx = 60f, widgetType = 1)
                if (artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_small_art, artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_small_art, R.drawable.widget_art_placeholder)
                }
            } else {
                views.setTextViewText(R.id.widget_small_title, "No track playing")
                views.setTextViewText(R.id.widget_small_artist, "Parky Player")
                views.setImageViewResource(R.id.widget_small_art, R.drawable.widget_art_placeholder)
            }

            for (id in widgetIds) {
                appWidgetManager.updateAppWidget(id, views)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 2. MEDIUM RECTANGLE WIDGET
    fun updateMediumWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        track: TrackEntity?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        playbackMode: String,
        specificIds: IntArray? = null
    ) {
        try {
            val componentName = ComponentName(context, MediumAppWidgetProvider::class.java)
            val queriedIds = appWidgetManager.getAppWidgetIds(componentName)
            val widgetIds = if (specificIds != null && specificIds.isNotEmpty()) {
                (queriedIds + specificIds).distinct().toIntArray()
            } else {
                queriedIds
            }
            if (widgetIds.isEmpty()) return

            val views = RemoteViews(context.packageName, R.layout.widget_medium)

            val clickAppIntent = getPendingActivityIntent(context)
            views.setOnClickPendingIntent(R.id.widget_medium_root, clickAppIntent)
            views.setOnClickPendingIntent(R.id.widget_medium_art, clickAppIntent)

            views.setOnClickPendingIntent(
                R.id.widget_medium_btn_shuffle,
                getPendingActionBroadcast(context, WidgetActionReceiver.ACTION_TOGGLE_SHUFFLE, 201)
            )
            views.setOnClickPendingIntent(
                R.id.widget_medium_btn_prev,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_PREVIOUS, 202)
            )
            views.setOnClickPendingIntent(
                R.id.widget_medium_btn_play_pause,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_TOGGLE, 203)
            )
            views.setOnClickPendingIntent(
                R.id.widget_medium_btn_next,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_NEXT, 204)
            )
            views.setOnClickPendingIntent(
                R.id.widget_medium_btn_repeat,
                getPendingActionBroadcast(context, WidgetActionReceiver.ACTION_TOGGLE_REPEAT, 205)
            )

            views.setImageViewResource(
                R.id.widget_medium_btn_play_pause,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val isShuffle = playbackMode == "Shuffle" || playbackMode == "Shuffle & Repeat"
            val isRepeatAll = playbackMode == "Repeat All" || playbackMode == "Shuffle & Repeat"
            val isRepeatOne = playbackMode == "Repeat One"
            val isRepeat = isRepeatAll || isRepeatOne

            views.setImageViewResource(
                R.id.widget_medium_btn_shuffle,
                if (isShuffle) R.drawable.ic_widget_shuffle_active else R.drawable.ic_widget_shuffle
            )
            views.setInt(
                R.id.widget_medium_btn_shuffle,
                "setBackgroundResource",
                if (isShuffle) R.drawable.widget_btn_active_bg else 0
            )

            val repeatRes = when {
                isRepeatOne -> R.drawable.ic_widget_repeat_one_active
                isRepeatAll -> R.drawable.ic_widget_repeat_active
                else -> R.drawable.ic_widget_repeat
            }
            views.setImageViewResource(R.id.widget_medium_btn_repeat, repeatRes)
            views.setInt(
                R.id.widget_medium_btn_repeat,
                "setBackgroundResource",
                if (isRepeat) R.drawable.widget_btn_active_bg else 0
            )

            val progressPercent = if (durationMs > 0) ((positionMs * 1000) / durationMs).toInt().coerceIn(0, 1000) else 0
            views.setProgressBar(R.id.widget_medium_progress, 1000, progressPercent, false)

            if (track != null) {
                views.setTextViewText(R.id.widget_medium_title, track.title)
                views.setTextViewText(R.id.widget_medium_artist, track.artist)
                val artBitmap = getCachedArtwork(track, 180, 180, cornerRadiusPx = 28f, widgetType = 2)
                if (artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_medium_art, artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_medium_art, R.drawable.widget_art_placeholder)
                }
            } else {
                views.setTextViewText(R.id.widget_medium_title, "No track playing")
                views.setTextViewText(R.id.widget_medium_artist, "Parky Player")
                views.setImageViewResource(R.id.widget_medium_art, R.drawable.widget_art_placeholder)
            }

            for (id in widgetIds) {
                appWidgetManager.updateAppWidget(id, views)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 3. LARGE SQUARE WIDGET
    fun updateLargeWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        track: TrackEntity?,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        playbackMode: String,
        isFavorite: Boolean,
        specificIds: IntArray? = null
    ) {
        try {
            val componentName = ComponentName(context, LargeAppWidgetProvider::class.java)
            val queriedIds = appWidgetManager.getAppWidgetIds(componentName)
            val widgetIds = if (specificIds != null && specificIds.isNotEmpty()) {
                (queriedIds + specificIds).distinct().toIntArray()
            } else {
                queriedIds
            }
            if (widgetIds.isEmpty()) return

            val views = RemoteViews(context.packageName, R.layout.widget_large)

            val clickAppIntent = getPendingActivityIntent(context)
            views.setOnClickPendingIntent(R.id.widget_large_root, clickAppIntent)
            views.setOnClickPendingIntent(R.id.widget_large_art, clickAppIntent)

            views.setOnClickPendingIntent(
                R.id.widget_large_btn_fav,
                getPendingActionBroadcast(context, WidgetActionReceiver.ACTION_TOGGLE_FAVORITE, 301)
            )
            views.setOnClickPendingIntent(
                R.id.widget_large_btn_shuffle,
                getPendingActionBroadcast(context, WidgetActionReceiver.ACTION_TOGGLE_SHUFFLE, 302)
            )
            views.setOnClickPendingIntent(
                R.id.widget_large_btn_prev,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_PREVIOUS, 303)
            )
            views.setOnClickPendingIntent(
                R.id.widget_large_btn_play_pause,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_TOGGLE, 304)
            )
            views.setOnClickPendingIntent(
                R.id.widget_large_btn_next,
                getPendingSelfServiceIntent(context, AudioPlaybackService.ACTION_NEXT, 305)
            )
            views.setOnClickPendingIntent(
                R.id.widget_large_btn_repeat,
                getPendingActionBroadcast(context, WidgetActionReceiver.ACTION_TOGGLE_REPEAT, 306)
            )

            views.setImageViewResource(
                R.id.widget_large_btn_play_pause,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val isShuffle = playbackMode == "Shuffle" || playbackMode == "Shuffle & Repeat"
            val isRepeatAll = playbackMode == "Repeat All" || playbackMode == "Shuffle & Repeat"
            val isRepeatOne = playbackMode == "Repeat One"
            val isRepeat = isRepeatAll || isRepeatOne

            views.setImageViewResource(
                R.id.widget_large_btn_shuffle,
                if (isShuffle) R.drawable.ic_widget_shuffle_active else R.drawable.ic_widget_shuffle
            )
            views.setInt(
                R.id.widget_large_btn_shuffle,
                "setBackgroundResource",
                if (isShuffle) R.drawable.widget_btn_active_bg else 0
            )

            val repeatRes = when {
                isRepeatOne -> R.drawable.ic_widget_repeat_one_active
                isRepeatAll -> R.drawable.ic_widget_repeat_active
                else -> R.drawable.ic_widget_repeat
            }
            views.setImageViewResource(R.id.widget_large_btn_repeat, repeatRes)
            views.setInt(
                R.id.widget_large_btn_repeat,
                "setBackgroundResource",
                if (isRepeat) R.drawable.widget_btn_active_bg else 0
            )

            val isFav = track?.isFavorite ?: isFavorite
            views.setImageViewResource(
                R.id.widget_large_btn_fav,
                if (isFav) R.drawable.ic_widget_fav_fill else R.drawable.ic_widget_fav
            )

            val progressPercent = if (durationMs > 0) ((positionMs * 1000) / durationMs).toInt().coerceIn(0, 1000) else 0
            views.setProgressBar(R.id.widget_large_progress, 1000, progressPercent, false)

            val curTimeStr = formatTime(positionMs)
            val durTimeStr = formatTime(if (durationMs > 0) durationMs else track?.durationMs ?: 0L)
            views.setTextViewText(R.id.widget_large_time_cur, curTimeStr)
            views.setTextViewText(R.id.widget_large_time_total, durTimeStr)

            if (track != null) {
                views.setTextViewText(R.id.widget_large_title, track.title)
                val subText = if (!track.album.isNullOrBlank() && track.album != "Unknown Album") {
                    "${track.artist} • ${track.album}"
                } else {
                    "${track.artist} • Parky Player"
                }
                views.setTextViewText(R.id.widget_large_artist, subText)
                val artBitmap = getCachedArtwork(track, 360, 360, cornerRadiusPx = 36f, widgetType = 3)
                if (artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_large_art, artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_large_art, R.drawable.widget_art_placeholder)
                }
            } else {
                views.setTextViewText(R.id.widget_large_title, "No track playing")
                views.setTextViewText(R.id.widget_large_artist, "Parky Player • Offline Audio")
                views.setImageViewResource(R.id.widget_large_art, R.drawable.widget_art_placeholder)
            }

            for (id in widgetIds) {
                appWidgetManager.updateAppWidget(id, views)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private var cachedTrackId: String? = null
    private var cachedSmallArt: Bitmap? = null
    private var cachedMediumArt: Bitmap? = null
    private var cachedLargeArt: Bitmap? = null

    private fun getCachedArtwork(track: TrackEntity, reqWidth: Int, reqHeight: Int, cornerRadiusPx: Float, widgetType: Int): Bitmap? {
        synchronized(this) {
            if (track.id != cachedTrackId) {
                cachedTrackId = track.id
                cachedSmallArt?.let { if (!it.isRecycled) it.recycle() }
                cachedMediumArt?.let { if (!it.isRecycled) it.recycle() }
                cachedLargeArt?.let { if (!it.isRecycled) it.recycle() }
                cachedSmallArt = null
                cachedMediumArt = null
                cachedLargeArt = null
            }
            return when (widgetType) {
                1 -> {
                    if (cachedSmallArt != null && !cachedSmallArt!!.isRecycled) cachedSmallArt
                    else loadRoundedArtwork(track, reqWidth, reqHeight, cornerRadiusPx).also { cachedSmallArt = it }
                }
                2 -> {
                    if (cachedMediumArt != null && !cachedMediumArt!!.isRecycled) cachedMediumArt
                    else loadRoundedArtwork(track, reqWidth, reqHeight, cornerRadiusPx).also { cachedMediumArt = it }
                }
                3 -> {
                    if (cachedLargeArt != null && !cachedLargeArt!!.isRecycled) cachedLargeArt
                    else loadRoundedArtwork(track, reqWidth, reqHeight, cornerRadiusPx).also { cachedLargeArt = it }
                }
                else -> loadRoundedArtwork(track, reqWidth, reqHeight, cornerRadiusPx)
            }
        }
    }

    private fun loadRoundedArtwork(track: TrackEntity, reqWidth: Int, reqHeight: Int, cornerRadiusPx: Float): Bitmap? {
        val path = track.artworkPath
        if (path.isNullOrEmpty() || !File(path).exists()) return null

        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, options)

            var inSampleSize = 1
            while (options.outWidth / (inSampleSize * 2) >= reqWidth && options.outHeight / (inSampleSize * 2) >= reqHeight) {
                inSampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val rawBitmap = BitmapFactory.decodeFile(path, decodeOpts) ?: return null

            val output = Bitmap.createBitmap(rawBitmap.width, rawBitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = Rect(0, 0, rawBitmap.width, rawBitmap.height)
            val rectF = RectF(rect)

            canvas.drawRoundRect(rectF, cornerRadiusPx, cornerRadiusPx, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(rawBitmap, rect, rect, paint)

            if (rawBitmap != output) {
                rawBitmap.recycle()
            }
            output
        } catch (e: Exception) {
            null
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        val minutes = totalSec / 60
        val seconds = totalSec % 60
        return "%d:%02d".format(minutes, seconds)
    }
}
