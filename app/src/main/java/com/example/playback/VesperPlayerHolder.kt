package com.example.playback

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import com.example.MainActivity
import com.google.common.util.concurrent.ListenableFuture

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

    @Volatile
    private var controllerFuture: ListenableFuture<MediaController>? = null

    val audioDelayProcessor: AudioDelayProcessor = AudioDelayProcessor()
    val spectrumProcessor: RealTimeSpectrumAudioProcessor = RealTimeSpectrumAudioProcessor()

    @Synchronized
    fun peekPlayer(): ExoPlayer? = exoPlayer

    private var activeUiClients: Int = 0

    @OptIn(UnstableApi::class)
    @Synchronized
    fun getOrCreatePlayer(context: Context): ExoPlayer {
        exoPlayer?.let { return it }
        val appContext = context.applicationContext

        // Hardware MediaCodec decoders prioritized first for smooth 60fps/4K playback & low power,
        // with automatic software decoder fallback when hardware cannot decode a profile.
        val renderersFactory = object : DefaultRenderersFactory(appContext) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(audioDelayProcessor, spectrumProcessor))
                    .build()
            }
        }
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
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

        // Tuned buffering for fast startup (1.0s), quick rebuffer recovery (2.0s), steady cache (15s-50s),
        // and 5s keyframe back-buffer for instant rewind without re-fetching.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 2_000
            )
            .setBackBuffer(/* backBufferDurationMs = */ 5_000, /* retainBackBufferFromKeyframe = */ true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        // Network DataSource configured with sensible connect/read timeouts and cross-protocol redirects
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(12_000)
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("VesperMediaPlayer/1.0 (Android)")
        val dataSourceFactory = DefaultDataSource.Factory(appContext, httpDataSourceFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(appContext)
            .setDataSourceFactory(dataSourceFactory)

        return ExoPlayer.Builder(appContext, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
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
    fun connectPlaybackService(context: Context, promoteForeground: Boolean = true) {
        val appContext = context.applicationContext
        getOrCreateSession(appContext)
        // Bind Media3 MediaController to VesperPlaybackService so Android SystemUI
        // registers the session and posts both the notification panel & lock-screen media card.
        if (controllerFuture == null) {
            runCatching {
                val token = SessionToken(
                    appContext,
                    ComponentName(appContext, VesperPlaybackService::class.java)
                )
                controllerFuture = MediaController.Builder(appContext, token).buildAsync()
            }
        }
        val serviceIntent = Intent(appContext, VesperPlaybackService::class.java)
        runCatching {
            if (promoteForeground) {
                ContextCompat.startForegroundService(appContext, serviceIntent)
            } else {
                appContext.startService(serviceIntent)
            }
        }.onFailure {
            runCatching { appContext.startService(serviceIntent) }
        }
    }

    @Synchronized
    fun disconnectPlaybackService(context: Context? = null) {
        controllerFuture?.let { future ->
            runCatching { MediaController.releaseFuture(future) }
        }
        controllerFuture = null
        context?.applicationContext?.let { appContext ->
            runCatching {
                appContext.stopService(Intent(appContext, VesperPlaybackService::class.java))
            }
        }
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
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        controllerFuture = null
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
            controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
            controllerFuture = null
            mediaSession?.release()
            mediaSession = null
            player.release()
            exoPlayer = null
        }
    }

    @Synchronized
    fun forceReleaseAll() {
        controllerFuture?.let { runCatching { MediaController.releaseFuture(it) } }
        controllerFuture = null
        mediaSession?.release()
        mediaSession = null
        exoPlayer?.release()
        exoPlayer = null
        activeUiClients = 0
    }
}
