package com.example.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.session.MediaSession
import com.example.MainActivity

/**
 * Shared process-scoped holder for ExoPlayer and MediaSession with explicit UI reference counting.
 * Configured for VLC-grade 4K/8K display-adaptive video playback (hardware + software decoder
 * fallback, physical display viewport adaptation, seamless refresh-rate matching, and high-bitrate
 * buffering) while releasing decoders cleanly when idle and detached.
 */
object VesperPlayerHolder {

    @Volatile
    private var exoPlayer: ExoPlayer? = null

    @Volatile
    private var mediaSession: MediaSession? = null

    val audioDelayProcessor: AudioDelayProcessor = AudioDelayProcessor()

    private var activeUiClients: Int = 0

    @OptIn(UnstableApi::class)
    @Synchronized
    fun getOrCreatePlayer(context: Context): ExoPlayer {
        exoPlayer?.let { return it }
        val appContext = context.applicationContext

        // Hardware-first decoders with automatic software fallback for 4K/8K, HEVC, AV1, VP9 & HDR,
        // plus live PCM AudioDelayProcessor in the AudioSink pipeline.
        val renderersFactory = object : DefaultRenderersFactory(appContext) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(audioDelayProcessor))
                    .build()
            }
        }
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        // Display-adaptive track selection: matches physical display viewport while permitting 4K/8K streams
        val trackSelector = DefaultTrackSelector(appContext).apply {
            parameters = buildUponParameters()
                .setViewportSizeToPhysicalDisplaySize(appContext, /* viewportOrientationMayChange = */ true)
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
                .setExceedAudioConstraintsIfNecessary(true)
                .build()
        }

        // High-bitrate friendly buffering with 5s back-buffer for instant rewind & smooth 4K/8K scrubbing
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 1_200,
                /* bufferForPlaybackAfterRebufferMs = */ 2_500
            )
            .setBackBuffer(/* backBufferDurationMs = */ 5_000, /* retainBackBufferFromKeyframe = */ true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        return ExoPlayer.Builder(appContext, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekParameters(SeekParameters.CLOSEST_SYNC)
            .setVideoScalingMode(C.VIDEO_SCALING_MODE_SCALE_TO_FIT)
            .setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS)
            .build()
            .also { exoPlayer = it }
    }

    @Synchronized
    fun getOrCreateSession(context: Context): MediaSession {
        mediaSession?.let { return it }
        val appContext = context.applicationContext
        val player = getOrCreatePlayer(appContext)

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            appContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return MediaSession.Builder(appContext, player)
            .setId("vesper_media_session")
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
            .also { mediaSession = it }
    }

    @Synchronized
    fun onUiAttached() {
        activeUiClients += 1
    }

    @Synchronized
    fun onUiDetached() {
        activeUiClients = (activeUiClients - 1).coerceAtLeast(0)
        releaseIfIdleAndDetached()
    }

    @Synchronized
    fun isUiAttached(): Boolean = activeUiClients > 0

    @Synchronized
    fun releaseSessionAndPlayerIfDetached() {
        mediaSession?.release()
        mediaSession = null
        if (activeUiClients == 0) {
            exoPlayer?.release()
            exoPlayer = null
        }
    }

    @Synchronized
    fun releaseIfIdleAndDetached() {
        if (activeUiClients > 0) return
        val player = exoPlayer ?: return
        val isActivelyPlaying = player.playWhenReady &&
            player.playbackState != Player.STATE_IDLE &&
            player.playbackState != Player.STATE_ENDED
        if (!isActivelyPlaying) {
            mediaSession?.release()
            mediaSession = null
            player.release()
            exoPlayer = null
        }
    }

    @Synchronized
    fun forceReleaseAll() {
        mediaSession?.release()
        mediaSession = null
        exoPlayer?.release()
        exoPlayer = null
        activeUiClients = 0
    }
}
