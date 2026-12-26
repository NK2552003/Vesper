package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.widget.RemoteViews
import androidx.media3.common.Player
import com.example.MainActivity
import com.example.R
import com.example.data.FavoriteMediaRepository
import com.example.data.LibraryRepository
import com.example.data.VesperDatabase
import com.example.playback.MediaKind
import com.example.playback.VesperPlayerHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Interactive 4x2 Android Home Screen Media Widget for Vesper.
 * Displays active media artwork (or rendered vinyl fallback), title, artist/status,
 * playback progress bar, Shuffle, Previous, Play/Pause, Next, Repeat, and Favorite controls,
 * and keeps all 3 Vesper widget families synchronized in real time.
 */
class VesperMediaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        when (action) {
            ACTION_PLAY_PAUSE -> {
                val player = VesperPlayerHolder.peekPlayer()
                if (player != null && player.mediaItemCount > 0) {
                    if (player.isPlaying) player.pause() else player.play()
                    requestUpdate(context)
                } else {
                    launchMainApp(context)
                }
            }
            ACTION_NEXT -> {
                val player = VesperPlayerHolder.peekPlayer()
                if (player != null && player.hasNextMediaItem()) {
                    player.seekToNext()
                    requestUpdate(context)
                } else {
                    sendActionToApp(context, action)
                }
            }
            ACTION_PREV -> {
                val player = VesperPlayerHolder.peekPlayer()
                if (player != null && player.hasPreviousMediaItem()) {
                    player.seekToPrevious()
                    requestUpdate(context)
                } else if (player != null && player.mediaItemCount > 0) {
                    player.seekTo(0L)
                    requestUpdate(context)
                } else {
                    sendActionToApp(context, action)
                }
            }
            ACTION_TOGGLE_SHUFFLE -> {
                val player = VesperPlayerHolder.peekPlayer()
                if (player != null && player.mediaItemCount > 0) {
                    player.shuffleModeEnabled = !player.shuffleModeEnabled
                    requestUpdate(context)
                } else {
                    sendActionToApp(context, ACTION_WIDGET_SHUFFLE_MUSIC)
                }
            }
            ACTION_CYCLE_REPEAT -> {
                val player = VesperPlayerHolder.peekPlayer()
                if (player != null && player.mediaItemCount > 0) {
                    player.repeatMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    requestUpdate(context)
                } else {
                    launchMainApp(context)
                }
            }
            ACTION_TOGGLE_FAVORITE -> {
                val snap = latestSnapshot
                val uri = snap.mediaUri
                if (uri != null) {
                    val pendingResult = goAsync()
                    widgetScope.launch {
                        try {
                            val repo = FavoriteMediaRepository(VesperDatabase.getInstance(context).favoriteMediaDao())
                            val nowFav = repo.toggleFavorite(
                                uriString = uri.toString(),
                                title = snap.title.ifBlank { "Media" },
                                mediaKind = snap.mediaKind.name,
                                durationMs = snap.durationMs
                            )
                            latestSnapshot = latestSnapshot.copy(isFavorite = nowFav)
                            requestUpdate(context)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    launchMainApp(context)
                }
            }
            ACTION_REFRESH -> {
                requestUpdate(context)
            }
        }
    }

    private fun launchMainApp(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(intent) }
    }

    private fun sendActionToApp(context: Context, action: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(intent) }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.example.widget.ACTION_PREV"
        const val ACTION_TOGGLE_FAVORITE = "com.example.widget.ACTION_TOGGLE_FAVORITE"
        const val ACTION_TOGGLE_SHUFFLE = "com.example.widget.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT = "com.example.widget.ACTION_CYCLE_REPEAT"
        const val ACTION_REFRESH = "com.example.widget.ACTION_REFRESH"

        // Quick Hub deep-link intents handled by MainActivity
        const val ACTION_WIDGET_SHUFFLE_MUSIC = "com.example.widget.ACTION_WIDGET_SHUFFLE_MUSIC"
        const val ACTION_WIDGET_OPEN_LOVED = "com.example.widget.ACTION_WIDGET_OPEN_LOVED"
        const val ACTION_WIDGET_OPEN_VIDEOS = "com.example.widget.ACTION_WIDGET_OPEN_VIDEOS"

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        data class WidgetPlaybackSnapshot(
            val mediaUri: Uri? = null,
            val title: String = "",
            val subtitle: String = "",
            val mediaKind: MediaKind = MediaKind.UNKNOWN,
            val isPlaying: Boolean = false,
            val positionMs: Long = 0L,
            val durationMs: Long = 0L,
            val isFavorite: Boolean = false,
            val artworkBytes: ByteArray? = null
        )

        internal data class ResolvedWidgetRenderState(
            val title: String,
            val subtitle: String,
            val isPlaying: Boolean,
            val progressPermille: Int,
            val isFavorite: Boolean,
            val shuffleEnabled: Boolean,
            val repeatActive: Boolean,
            val artBitmap: Bitmap?
        )

        @Volatile
        private var latestSnapshot: WidgetPlaybackSnapshot = WidgetPlaybackSnapshot()

        fun publishState(
            context: Context,
            mediaUri: Uri?,
            title: String,
            subtitle: String,
            mediaKind: MediaKind,
            isPlaying: Boolean,
            positionMs: Long,
            durationMs: Long,
            isFavorite: Boolean? = null,
            artworkBytes: ByteArray? = null
        ) {
            val prev = latestSnapshot
            val resolvedArtwork = artworkBytes ?: if (prev.mediaUri == mediaUri) prev.artworkBytes else null
            val resolvedFav = isFavorite ?: if (prev.mediaUri == mediaUri) prev.isFavorite else false
            latestSnapshot = WidgetPlaybackSnapshot(
                mediaUri = mediaUri,
                title = title,
                subtitle = subtitle,
                mediaKind = mediaKind,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                isFavorite = resolvedFav,
                artworkBytes = resolvedArtwork
            )
            requestUpdate(context)
        }

        fun requestUpdate(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val fullIds = manager.getAppWidgetIds(
                    ComponentName(appContext, VesperMediaWidgetProvider::class.java)
                )
                if (fullIds.isNotEmpty()) {
                    updateAllWidgets(appContext, manager, fullIds)
                }
                val compactIds = manager.getAppWidgetIds(
                    ComponentName(appContext, VesperCompactWidgetProvider::class.java)
                )
                if (compactIds.isNotEmpty()) {
                    VesperCompactWidgetProvider.updateAllWidgets(appContext, manager, compactIds)
                }
                val hubIds = manager.getAppWidgetIds(
                    ComponentName(appContext, VesperQuickHubWidgetProvider::class.java)
                )
                if (hubIds.isNotEmpty()) {
                    VesperQuickHubWidgetProvider.updateAllWidgets(appContext, manager, hubIds)
                }
            }
        }

        internal fun resolveRenderState(context: Context): ResolvedWidgetRenderState {
            val player = VesperPlayerHolder.peekPlayer()
            val snap = latestSnapshot
            val isPlaying = player?.isPlaying ?: snap.isPlaying
            val positionMs = player?.currentPosition?.coerceAtLeast(0L) ?: snap.positionMs
            val durationMs = player?.duration?.takeIf { it > 0L } ?: snap.durationMs
            val shuffleEnabled = player?.shuffleModeEnabled ?: false
            val repeatActive = (player?.repeatMode ?: Player.REPEAT_MODE_OFF) != Player.REPEAT_MODE_OFF

            val title = snap.title.ifBlank {
                player?.currentMediaItem?.mediaMetadata?.title?.toString()
                    ?: context.getString(R.string.app_name)
            }
            val subtitle = snap.subtitle.ifBlank {
                player?.currentMediaItem?.mediaMetadata?.artist?.toString()
                    ?: context.getString(R.string.widget_ready_subtitle)
            }
            val progressPermille = if (durationMs > 0L) {
                ((positionMs.toFloat() / durationMs.toFloat()) * 1000f).toInt().coerceIn(0, 1000)
            } else {
                0
            }

            val rawArt = snap.artworkBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            } ?: runCatching {
                LibraryRepository.renderVinylFallbackNotificationArtwork()?.let { fallback ->
                    BitmapFactory.decodeByteArray(fallback, 0, fallback.size)
                }
            }.getOrNull()
            val artBitmap = rawArt?.let { roundWidgetArtwork(it) }

            return ResolvedWidgetRenderState(
                title = title,
                subtitle = subtitle,
                isPlaying = isPlaying,
                progressPermille = progressPermille,
                isFavorite = snap.isFavorite,
                shuffleEnabled = shuffleEnabled,
                repeatActive = repeatActive,
                artBitmap = artBitmap
            )
        }

        internal fun roundWidgetArtwork(source: Bitmap, targetSizePx: Int = 224): Bitmap {
            return runCatching {
                val out = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val radius = targetSizePx * 0.18f
                val clipPath = Path().apply {
                    addRoundRect(
                        RectF(0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat()),
                        radius,
                        radius,
                        Path.Direction.CW
                    )
                }
                canvas.clipPath(clipPath)

                // Center-crop source into target square
                val minSide = minOf(source.width, source.height).coerceAtLeast(1)
                val left = (source.width - minSide) / 2
                val top = (source.height - minSide) / 2
                val srcRect = Rect(left, top, left + minSide, top + minSide)
                val dstRect = Rect(0, 0, targetSizePx, targetSizePx)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(source, srcRect, dstRect, paint)
                out
            }.getOrDefault(source)
        }

        internal fun openAppPendingIntent(
            context: Context,
            requestCode: Int,
            action: String? = null
        ): PendingIntent {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                if (action != null) this.action = action
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, VesperMediaWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray
        ) {
            val state = resolveRenderState(context)
            val openAppPending = openAppPendingIntent(context, requestCode = 100)

            widgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_vesper_player)
                views.setTextViewText(R.id.widget_title, state.title)
                views.setTextViewText(R.id.widget_subtitle, state.subtitle)
                views.setProgressBar(R.id.widget_progress, 1000, state.progressPermille, false)
                views.setImageViewResource(
                    R.id.widget_btn_play_pause,
                    if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                )
                views.setImageViewResource(
                    R.id.widget_btn_favorite,
                    if (state.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline
                )
                views.setImageViewResource(
                    R.id.widget_btn_shuffle,
                    if (state.shuffleEnabled) R.drawable.ic_widget_shuffle_active else R.drawable.ic_widget_shuffle
                )
                views.setImageViewResource(
                    R.id.widget_btn_repeat,
                    if (state.repeatActive) R.drawable.ic_widget_repeat_active else R.drawable.ic_widget_repeat
                )
                if (state.artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_artwork, state.artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_widget_vinyl_preview)
                }

                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_artwork, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(context, ACTION_PLAY_PAUSE, 101))
                views.setOnClickPendingIntent(R.id.widget_btn_prev, actionPendingIntent(context, ACTION_PREV, 102))
                views.setOnClickPendingIntent(R.id.widget_btn_next, actionPendingIntent(context, ACTION_NEXT, 103))
                views.setOnClickPendingIntent(R.id.widget_btn_favorite, actionPendingIntent(context, ACTION_TOGGLE_FAVORITE, 104))
                views.setOnClickPendingIntent(R.id.widget_btn_shuffle, actionPendingIntent(context, ACTION_TOGGLE_SHUFFLE, 105))
                views.setOnClickPendingIntent(R.id.widget_btn_repeat, actionPendingIntent(context, ACTION_CYCLE_REPEAT, 106))

                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
