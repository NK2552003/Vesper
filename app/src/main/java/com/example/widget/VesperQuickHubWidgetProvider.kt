package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.R

/**
 * 4x2 Quick Hub Home Screen Widget for Vesper.
 * Pairs Now Playing status + Play/Pause/Next with instant one-tap shortcuts for
 * Shuffle Music, Loved Songs, Videos filter, and Library Home.
 */
class VesperQuickHubWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        internal fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray
        ) {
            val state = VesperMediaWidgetProvider.resolveRenderState(context)
            val openAppPending = VesperMediaWidgetProvider.openAppPendingIntent(context, requestCode = 300)
            val shuffleMusicPending = VesperMediaWidgetProvider.openAppPendingIntent(
                context,
                requestCode = 301,
                action = VesperMediaWidgetProvider.ACTION_WIDGET_SHUFFLE_MUSIC
            )
            val lovedPending = VesperMediaWidgetProvider.openAppPendingIntent(
                context,
                requestCode = 302,
                action = VesperMediaWidgetProvider.ACTION_WIDGET_OPEN_LOVED
            )
            val videosPending = VesperMediaWidgetProvider.openAppPendingIntent(
                context,
                requestCode = 303,
                action = VesperMediaWidgetProvider.ACTION_WIDGET_OPEN_VIDEOS
            )

            widgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_vesper_hub)
                views.setTextViewText(R.id.widget_hub_title, state.title)
                views.setTextViewText(R.id.widget_hub_subtitle, state.subtitle)
                views.setProgressBar(R.id.widget_hub_progress, 1000, state.progressPermille, false)
                views.setImageViewResource(
                    R.id.widget_hub_play_pause,
                    if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                )
                if (state.artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_hub_artwork, state.artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_hub_artwork, R.drawable.ic_widget_vinyl_preview)
                }

                views.setOnClickPendingIntent(R.id.widget_hub_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_hub_artwork, openAppPending)
                views.setOnClickPendingIntent(
                    R.id.widget_hub_play_pause,
                    VesperMediaWidgetProvider.actionPendingIntent(context, VesperMediaWidgetProvider.ACTION_PLAY_PAUSE, 310)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_hub_next,
                    VesperMediaWidgetProvider.actionPendingIntent(context, VesperMediaWidgetProvider.ACTION_NEXT, 311)
                )
                views.setOnClickPendingIntent(R.id.widget_hub_action_shuffle, shuffleMusicPending)
                views.setOnClickPendingIntent(R.id.widget_hub_action_loved, lovedPending)
                views.setOnClickPendingIntent(R.id.widget_hub_action_videos, videosPending)
                views.setOnClickPendingIntent(R.id.widget_hub_action_library, openAppPending)

                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
