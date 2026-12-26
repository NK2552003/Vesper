package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.RemoteViews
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
 * Interactive Android Home Screen Media Widget for Vesper.
 * Displays active media artwork (or rendered 3D vinyl fallback), title, artist/status,
 * playback progress bar, Play/Pause, Previous, Next, and Favorite toggle controls.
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
                    sendBroadcastActionToApp(context, action)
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
                    sendBroadcastActionToApp(context, action)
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
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, VesperMediaWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    updateAllWidgets(context, manager, ids)
                }
            }
        }
    }

    private fun launchMainApp(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(intent) }
    }

    private fun sendBroadcastActionToApp(context: Context, action: String) {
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
        const val ACTION_REFRESH = "com.example.widget.ACTION_REFRESH"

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
                val ids = manager.getAppWidgetIds(
                    ComponentName(appContext, VesperMediaWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    updateAllWidgets(appContext, manager, ids)
                }
            }
        }

        private fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray
        ) {
            val player = VesperPlayerHolder.peekPlayer()
            val snap = latestSnapshot
            val isPlaying = player?.isPlaying ?: snap.isPlaying
            val positionMs = player?.currentPosition?.coerceAtLeast(0L) ?: snap.positionMs
            val durationMs = player?.duration?.takeIf { it > 0L } ?: snap.durationMs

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

            val artBitmap = snap.artworkBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            } ?: runCatching {
                LibraryRepository.renderVinylFallbackNotificationArtwork()?.let { fallback ->
                    BitmapFactory.decodeByteArray(fallback, 0, fallback.size)
                }
            }.getOrNull()

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            widgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_vesper_player)
                views.setTextViewText(R.id.widget_title, title)
                views.setTextViewText(R.id.widget_subtitle, subtitle)
                views.setProgressBar(R.id.widget_progress, 1000, progressPermille, false)
                views.setImageViewResource(
                    R.id.widget_btn_play_pause,
                    if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                )
                views.setImageViewResource(
                    R.id.widget_btn_favorite,
                    if (snap.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline
                )
                if (artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_artwork, artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_splash_logo)
                }

                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_artwork, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(context, ACTION_PLAY_PAUSE, 101))
                views.setOnClickPendingIntent(R.id.widget_btn_prev, actionPendingIntent(context, ACTION_PREV, 102))
                views.setOnClickPendingIntent(R.id.widget_btn_next, actionPendingIntent(context, ACTION_NEXT, 103))
                views.setOnClickPendingIntent(R.id.widget_btn_favorite, actionPendingIntent(context, ACTION_TOGGLE_FAVORITE, 104))

                manager.updateAppWidget(widgetId, views)
            }
        }

        private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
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
    }
}
