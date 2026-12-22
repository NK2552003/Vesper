package com.example.playback

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Media3 MediaSessionService powering background audio playback, lock screen controls,
 * and system media notifications with leak-free session & player teardown.
 */
class VesperPlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        session = VesperPlayerHolder.getOrCreateSession(this)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return session ?: VesperPlayerHolder.getOrCreateSession(this).also { session = it }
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
}
