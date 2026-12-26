package com.example.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.R

/**
 * Media3 MediaSessionService powering background audio playback, public lock-screen media cards,
 * and system notification shade controls with artwork, scrubber, and clean lifecycle teardown.
 */
@OptIn(UnstableApi::class)
class VesperPlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensurePublicMediaNotificationChannel()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(NOTIFICATION_CHANNEL_ID)
            .setChannelName(R.string.notification_channel_playback)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_vesper)
            }
        setMediaNotificationProvider(notificationProvider)

        val mediaSession = VesperPlayerHolder.getOrCreateSession(this)
        session = mediaSession
        addSession(mediaSession)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        val mediaSession = session ?: VesperPlayerHolder.getOrCreateSession(this).also {
            session = it
            addSession(it)
        }
        val player = mediaSession.player
        if (player.mediaItemCount > 0 && player.playbackState != Player.STATE_IDLE) {
            runCatching {
                onUpdateNotification(mediaSession, /* startInForegroundRequired = */ player.playWhenReady)
            }
        }
        return result
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val mediaSession = session ?: VesperPlayerHolder.getOrCreateSession(this).also {
            session = it
            addSession(it)
        }
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (
            player == null ||
            !player.playWhenReady ||
            player.playbackState == Player.STATE_ENDED ||
            player.playbackState == Player.STATE_IDLE
        ) {
            player?.stop()
            player?.clearMediaItems()
            stopSelf()
        }
    }

    override fun onDestroy() {
        session = null
        VesperPlayerHolder.releaseSessionAndPlayerIfDetached()
        super.onDestroy()
    }

    private fun ensurePublicMediaNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(NOTIFICATION_CHANNEL_ID)
        if (existing != null && existing.lockscreenVisibility == Notification.VISIBILITY_PUBLIC) return

        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.notification_channel_playback),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_playback)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "vesper_playback_channel"
    }
}
