package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.R

/**
 * Slim 4x1 Home Screen Mini Bar Widget for Vesper.
 * Provides artwork, active track title/artist, and one-tap Previous, Play/Pause, and Next controls.
 */
class VesperCompactWidgetProvider : AppWidgetProvider() {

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
            val openAppPending = VesperMediaWidgetProvider.openAppPendingIntent(context, requestCode = 200)

            widgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_vesper_compact)
                views.setTextViewText(R.id.widget_compact_title, state.title)
                views.setTextViewText(R.id.widget_compact_subtitle, state.subtitle)
                views.setImageViewResource(
                    R.id.widget_compact_play_pause,
                    if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                )
                if (state.artBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_compact_artwork, state.artBitmap)
                } else {
                    views.setImageViewResource(R.id.widget_compact_artwork, R.drawable.ic_widget_vinyl_preview)
                }

                views.setOnClickPendingIntent(R.id.widget_compact_root, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_compact_artwork, openAppPending)
                views.setOnClickPendingIntent(
                    R.id.widget_compact_prev,
                    VesperMediaWidgetProvider.actionPendingIntent(context, VesperMediaWidgetProvider.ACTION_PREV, 201)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_compact_play_pause,
                    VesperMediaWidgetProvider.actionPendingIntent(context, VesperMediaWidgetProvider.ACTION_PLAY_PAUSE, 202)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_compact_next,
                    VesperMediaWidgetProvider.actionPendingIntent(context, VesperMediaWidgetProvider.ACTION_NEXT, 203)
                )

                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
