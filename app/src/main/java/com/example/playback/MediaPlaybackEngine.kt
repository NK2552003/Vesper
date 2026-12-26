package com.example.playback

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.LibraryRepository
import com.example.widget.VesperMediaWidgetProvider
import androidx.annotation.OptIn
import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Isolated playback engine wrapping shared Media3 ExoPlayer & MediaSessionService.
 * Hardened against race conditions, decoder leaks, audio focus interruptions (calls),
 * noisy output (headphones unplugged), network drops, huge folders, and background battery drain.
 */
@OptIn(UnstableApi::class)
class MediaPlaybackEngine(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val getSavedResumePositionMs: suspend (Uri) -> Long,
    private val isResumeEnabled: () -> Boolean,
    private val getDefaultSpeed: () -> Float,
    private val isBackgroundAudioEnabled: () -> Boolean,
    private val onSaveProgress: (uri: Uri, title: String, kind: MediaKind, positionMs: Long, durationMs: Long) -> Unit,
    private val onMediaOpened: (uri: Uri, title: String, kind: MediaKind, positionMs: Long, durationMs: Long) -> Unit,
    private val onStreamOpened: (url: String, title: String, protocol: String) -> Unit,
    private val onMediaMissing: (uri: Uri) -> Unit,
    private val onRequestAutoplayNext: ((currentUri: Uri) -> List<PlaylistItem>)? = null
) {
    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    /**
     * High-frequency timeline progress isolated from [state] so 250ms ticks only recompose
     * progress bar & timecode composables rather than the entire screen tree.
     */
    private val _progress = MutableStateFlow(PlaybackProgress())
    val progress: StateFlow<PlaybackProgress> = _progress.asStateFlow()

    private var positionPollingJob: Job? = null
    private var activeLoadJob: Job? = null
    private var activeSubtitleLoadJob: Job? = null
    private var activeLyricsJob: Job? = null
    private var delayedSubtitleJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var reconnectJob: Job? = null
    private var seekCommitJob: Job? = null
    private var audioFadeJob: Job? = null

    @Volatile
    private var loadGeneration: Long = 0L

    private var pendingSeekTargetMs: Long? = null
    private var pendingSeekExpiresAtMs: Long = 0L
    private var reconnectAttemptCount: Int = 0
    private var lastNonZeroVolume: Float = 1f
    private var userStopped: Boolean = false
    private var isAppInForeground: Boolean = true
    private var lastPersistedTimeMs: Long = 0L
    private var smoothAudioFadesEnabled: Boolean = true
    private var shuffleHistory: MutableList<Int> = mutableListOf()

    private val audioEqualizer = VesperAudioEqualizer()

    private val connectivityManager: ConnectivityManager? =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    val player: ExoPlayer = VesperPlayerHolder.getOrCreatePlayer(appContext)

    fun currentPositionMs(): Long {
        val now = System.currentTimeMillis()
        return PlaylistQueueLogic.resolveEffectivePositionMs(
            playerPositionMs = player.currentPosition.coerceAtLeast(0L),
            pendingSeekTargetMs = pendingSeekTargetMs,
            pendingSeekExpiresAtMs = pendingSeekExpiresAtMs,
            nowMs = now
        )
    }

    fun currentDurationMs(): Long {
        return player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _progress.value.durationMs.takeIf { it > 0L }
            ?: _state.value.durationMs
    }

    private fun emitProgress(positionMs: Long, bufferedPositionMs: Long, durationMs: Long) {
        val next = PlaybackProgress(
            positionMs = positionMs.coerceAtLeast(0L),
            bufferedPositionMs = bufferedPositionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L)
        )
        if (_progress.value != next) {
            _progress.value = next
        }
    }

    private fun clearPendingSeek() {
        seekCommitJob?.cancel()
        seekCommitJob = null
        pendingSeekTargetMs = null
        pendingSeekExpiresAtMs = 0L
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            syncPlaybackState(playbackState)
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (!_state.value.hasMedia) return
            val isLive = player.isCurrentMediaItemLive
            val isSeekable = player.isCurrentMediaItemSeekable
            val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: _state.value.durationMs
            emitProgress(currentPositionMs(), player.bufferedPosition.coerceAtLeast(0L), dur)
            _state.update { current ->
                if (current.isLiveStream == isLive && current.isSeekable == isSeekable && current.durationMs == dur) {
                    current
                } else {
                    current.copy(
                        isLiveStream = isLive,
                        isSeekable = isSeekable,
                        durationMs = dur
                    )
                }
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            val target = pendingSeekTargetMs ?: return
            val landed = newPosition.positionMs.coerceAtLeast(0L)
            if (kotlin.math.abs(landed - target) <= 1_200L) {
                pendingSeekTargetMs = null
                pendingSeekExpiresAtMs = 0L
                emitProgress(landed, player.bufferedPosition.coerceAtLeast(0L), currentDurationMs())
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady && (
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY
                )
            ) {
                // Incoming call, audio focus loss, or headphones unplugged: sync & save immediately
                stopPositionPolling()
                persistCurrentProgress(force = true)
                _state.update { it.copy(isPlaying = false) }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val pos = currentPositionMs()
            val buf = player.bufferedPosition.coerceAtLeast(0L)
            val dur = currentDurationMs()
            emitProgress(pos, buf, dur)
            _state.update { current ->
                current.copy(
                    isPlaying = isPlaying,
                    positionMs = pos,
                    bufferedPositionMs = buf,
                    durationMs = dur
                )
            }
            if (isPlaying) {
                if (isAppInForeground) startPositionPolling()
                ensurePlaybackServiceRunning()
            } else {
                VesperPlayerHolder.spectrumProcessor.resetBands()
                stopPositionPolling()
                persistCurrentProgress(force = true)
            }
            publishWidgetSnapshot()
        }

        override fun onTracksChanged(tracks: Tracks) {
            refreshTracksSnapshot(tracks)
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _state.update {
                    it.copy(
                        videoWidth = videoSize.width,
                        videoHeight = videoSize.height,
                        mediaKind = MediaKind.VIDEO
                    )
                }
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            audioEqualizer.attachAudioSession(audioSessionId)
        }

        override fun onCues(cueGroup: CueGroup) {
            val snap = _state.value
            val texts = if (snap.subtitlesEnabled) {
                cueGroup.cues.mapNotNull { cue ->
                    cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                }
            } else {
                emptyList()
            }
            val delayMs = snap.subtitleDelayMs
            delayedSubtitleJob?.cancel()
            if (delayMs > 0L && texts.isNotEmpty()) {
                delayedSubtitleJob = scope.launch {
                    delay(delayMs)
                    if (_state.value.subtitlesEnabled) {
                        _state.update { it.copy(activeCueTexts = texts) }
                    }
                }
            } else {
                _state.update { it.copy(activeCueTexts = texts) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopPositionPolling()
            val snap = _state.value
            val mappedError = mapPlaybackError(error, snap.isNetworkStream)
            val currentUri = snap.mediaUri
            if (mappedError == PlaybackErrorType.FILE_ACCESS && currentUri != null && !snap.isNetworkStream) {
                markItemMissing(currentUri)
                onMediaMissing(currentUri)
            }

            // Background Activity #9: Automatically reconnect dropped network streams with exponential backoff
            if (snap.isNetworkStream &&
                mappedError == PlaybackErrorType.NETWORK_ERROR &&
                !userStopped &&
                reconnectAttemptCount < MAX_AUTO_RECONNECT_ATTEMPTS
            ) {
                scheduleNetworkReconnect()
                return
            }

            cancelReconnect()
            _state.update { current ->
                current.copy(
                    status = PlaybackStatus.ERROR,
                    isPlaying = false,
                    isReconnecting = false,
                    reconnectAttempt = 0,
                    errorType = mappedError,
                    errorDetail = error.errorCodeName
                )
            }
        }
    }

    init {
        VesperPlayerHolder.onUiAttached()
        player.addListener(playerListener)
        val existingVol = player.volume.coerceIn(0f, 1f)
        if (existingVol > 0.01f) lastNonZeroVolume = existingVol
        audioEqualizer.attachAudioSession(player.audioSessionId)
        _state.update {
            it.copy(
                volume = if (existingVol <= 0.001f) lastNonZeroVolume else existingVol,
                isMuted = existingVol <= 0.001f,
                audioDelayMs = VesperPlayerHolder.audioDelayProcessor.getDelayMs(),
                isOffline = !isNetworkCurrentlyAvailable()
            )
        }
        registerNetworkCallback()
    }

    fun openFiles(uris: List<Uri>, append: Boolean = false) {
        if (uris.isEmpty()) return
        val generation = ++loadGeneration
        activeLoadJob?.cancel()
        activeLoadJob = scope.launch {
            val newItems = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    val network = isNetworkUri(uri)
                    PlaylistItem(
                        uri = uri,
                        title = if (network) resolveStreamTitle(uri.toString()) else resolveDisplayName(uri),
                        mediaKind = inferInitialMediaKind(uri),
                        isNetworkStream = network
                    )
                }
            }
            if (generation != loadGeneration) return@launch
            applyNewItems(newItems, append = append)
        }
    }

    fun openFolder(treeUri: Uri, append: Boolean = false) {
        val generation = ++loadGeneration
        activeLoadJob?.cancel()
        activeLoadJob = scope.launch {
            val folderItems = withContext(Dispatchers.IO) {
                scanDocumentTree(treeUri)
            }
            if (generation != loadGeneration) return@launch
            if (folderItems.isNotEmpty()) {
                applyNewItems(folderItems, append = append)
            }
        }
    }

    fun openSingleMedia(
        uri: Uri,
        startPositionOverrideMs: Long? = null,
        autoPlay: Boolean = true
    ) {
        if (isNetworkUri(uri)) {
            openStreamUrl(uri.toString(), startPositionOverrideMs = startPositionOverrideMs, autoPlay = autoPlay)
            return
        }
        val generation = ++loadGeneration
        activeLoadJob?.cancel()
        activeLoadJob = scope.launch {
            val item = withContext(Dispatchers.IO) {
                PlaylistItem(
                    uri = uri,
                    title = resolveDisplayName(uri),
                    mediaKind = inferInitialMediaKind(uri),
                    isNetworkStream = false
                )
            }
            if (generation != loadGeneration) return@launch
            persistCurrentProgress(force = true)
            shuffleHistory.clear()
            _state.update { it.copy(playlist = listOf(item), currentIndex = 0) }
            loadPlaylistIndex(0, resumeOverrideMs = startPositionOverrideMs, autoPlay = autoPlay)
        }
    }

    fun openStreamUrl(
        rawUrl: String,
        startPositionOverrideMs: Long? = null,
        autoPlay: Boolean = true
    ) {
        val trimmed = rawUrl.trim()
        if (!PlaylistQueueLogic.isValidNetworkStreamUrl(trimmed)) return
        val uri = Uri.parse(trimmed)

        val title = resolveStreamTitle(trimmed)
        val protocol = PlaylistQueueLogic.detectStreamProtocol(trimmed)
        val kind = inferInitialMediaKind(uri)
        val item = PlaylistItem(
            uri = uri,
            title = title,
            mediaKind = kind,
            isNetworkStream = true
        )

        persistCurrentProgress(force = true)
        shuffleHistory.clear()
        onStreamOpened(trimmed, title, protocol)

        _state.update { it.copy(playlist = listOf(item), currentIndex = 0) }
        loadPlaylistIndex(0, resumeOverrideMs = startPositionOverrideMs ?: 0L, autoPlay = autoPlay)
    }

    /**
     * Opens a pre-built queue (such as a Home folder) starting at [startIndex].
     */
    fun openPlaylistItems(items: List<PlaylistItem>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        val safeIdx = startIndex.coerceIn(items.indices)
        activeLoadJob?.cancel()
        persistCurrentProgress(force = true)
        shuffleHistory.clear()
        _state.update { it.copy(playlist = items, currentIndex = safeIdx) }
        loadPlaylistIndex(safeIdx)
    }

    /**
     * Apple Music-style "Play Next": inserts [items] immediately after the currently playing track.
     */
    fun playNext(items: List<PlaylistItem>) {
        if (items.isEmpty()) return
        val current = _state.value
        if (current.playlist.isEmpty() || current.currentIndex !in current.playlist.indices) {
            openPlaylistItems(items, startIndex = 0)
            return
        }
        val insertAt = (current.currentIndex + 1).coerceAtMost(current.playlist.size)
        val updated = current.playlist.toMutableList().apply {
            addAll(insertAt, items)
        }
        _state.update { it.copy(playlist = updated) }
    }

    /**
     * Apple Music-style "Add to Queue": appends [items] to the end of the active queue.
     */
    fun addToQueue(items: List<PlaylistItem>) {
        if (items.isEmpty()) return
        val current = _state.value
        if (current.playlist.isEmpty()) {
            openPlaylistItems(items, startIndex = 0)
            return
        }
        _state.update { it.copy(playlist = it.playlist + items) }
    }

    private fun applyNewItems(newItems: List<PlaylistItem>, append: Boolean) {
        val current = _state.value
        if (append && current.playlist.isNotEmpty()) {
            _state.update { it.copy(playlist = it.playlist + newItems) }
        } else {
            persistCurrentProgress(force = true)
            shuffleHistory.clear()
            _state.update { it.copy(playlist = newItems, currentIndex = 0) }
            loadPlaylistIndex(0)
        }
    }

    fun playAtIndex(index: Int) {
        val list = _state.value.playlist
        if (index !in list.indices) return
        persistCurrentProgress(force = true)
        loadPlaylistIndex(index)
    }

    fun reorderPlaylistItem(fromIndex: Int, toIndex: Int) {
        val snapshot = _state.value
        val result = PlaylistQueueLogic.reorder(snapshot.playlist, snapshot.currentIndex, fromIndex, toIndex)
            ?: return
        _state.update { it.copy(playlist = result.playlist, currentIndex = result.currentIndex) }
    }

    fun removePlaylistItem(index: Int) {
        val snapshot = _state.value
        if (index == snapshot.currentIndex) persistCurrentProgress(force = true)
        val result = PlaylistQueueLogic.removeAt(snapshot.playlist, snapshot.currentIndex, index) ?: return
        if (result.becameEmpty) {
            closeMedia()
            return
        }
        _state.update { it.copy(playlist = result.playlist, currentIndex = result.currentIndex) }
        if (result.shouldReloadCurrent) loadPlaylistIndex(result.currentIndex)
    }

    fun next() {
        val snapshot = _state.value
        val nextIndex = PlaylistQueueLogic.computeNextIndex(
            playlistSize = snapshot.playlist.size,
            currentIndex = snapshot.currentIndex,
            isShuffleEnabled = snapshot.isShuffleEnabled,
            repeatMode = snapshot.repeatMode,
            manualTrigger = true
        ) ?: return
        persistCurrentProgress(force = true)
        if (snapshot.isShuffleEnabled && snapshot.currentIndex in snapshot.playlist.indices) {
            shuffleHistory.add(snapshot.currentIndex)
        }
        loadPlaylistIndex(nextIndex)
    }

    fun previous() {
        val snapshot = _state.value
        if (snapshot.playlist.isEmpty()) return

        if (player.currentPosition > PlaylistQueueLogic.PREVIOUS_RESTART_THRESHOLD_MS &&
            snapshot.status != PlaybackStatus.ERROR
        ) {
            seekTo(0L)
            return
        }

        val prevIndex = PlaylistQueueLogic.computePreviousIndex(
            playlistSize = snapshot.playlist.size,
            currentIndex = snapshot.currentIndex,
            isShuffleEnabled = snapshot.isShuffleEnabled,
            repeatMode = snapshot.repeatMode,
            shuffleHistory = shuffleHistory
        )
        if (prevIndex == null) {
            seekTo(0L)
            return
        }
        persistCurrentProgress(force = true)
        loadPlaylistIndex(prevIndex)
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update { current ->
            current.copy(repeatMode = PlaylistQueueLogic.nextRepeatMode(current.repeatMode))
        }
    }

    fun play() {
        val current = _state.value
        if (!current.hasMedia) return

        if (current.status == PlaybackStatus.ERROR) {
            retry()
            return
        }

        if (userStopped || player.playbackState == Player.STATE_IDLE) {
            userStopped = false
            loadPlaylistIndex(current.currentIndex.coerceAtLeast(0), resumeOverrideMs = 0L)
            return
        }

        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
        }
        audioFadeJob?.cancel()
        val targetVol = current.effectiveVolume
        if (smoothAudioFadesEnabled && !current.isMuted && targetVol > 0.05f && current.mediaKind == MediaKind.AUDIO) {
            player.volume = (targetVol * 0.15f).coerceIn(0f, 1f)
            player.play()
            audioFadeJob = scope.launch {
                val steps = 6
                for (step in 1..steps) {
                    delay(25L)
                    if (!player.playWhenReady) break
                    val frac = 0.15f + 0.85f * (step.toFloat() / steps.toFloat())
                    player.volume = (_state.value.effectiveVolume * frac).coerceIn(0f, 1f)
                }
                player.volume = _state.value.effectiveVolume
            }
        } else {
            player.volume = targetVol
            player.play()
        }
    }

    fun pause() {
        audioFadeJob?.cancel()
        val current = _state.value
        if (smoothAudioFadesEnabled && !current.isMuted && current.effectiveVolume > 0.05f &&
            current.mediaKind == MediaKind.AUDIO && player.isPlaying
        ) {
            val startVol = player.volume.coerceIn(0f, 1f)
            audioFadeJob = scope.launch {
                val steps = 5
                for (step in 1..steps) {
                    delay(24L)
                    val frac = 1f - (step.toFloat() / steps.toFloat())
                    player.volume = (startVol * frac).coerceIn(0f, 1f)
                }
                player.pause()
                player.volume = _state.value.effectiveVolume
                persistCurrentProgress(force = true)
            }
        } else {
            player.pause()
            persistCurrentProgress(force = true)
        }
    }

    fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    fun stopPlayback() {
        if (!_state.value.hasMedia) return
        ++loadGeneration
        persistCurrentProgress(force = true)
        cancelReconnect()
        clearPendingSeek()
        activeLoadJob?.cancel()
        userStopped = true
        stopPositionPolling()
        player.playWhenReady = false
        player.stop()
        player.seekTo(0L)
        stopPlaybackService()
        emitProgress(0L, 0L, _state.value.durationMs)
        _state.update { current ->
            current.copy(
                status = PlaybackStatus.STOPPED,
                isPlaying = false,
                isReconnecting = false,
                reconnectAttempt = 0,
                positionMs = 0L,
                bufferedPositionMs = 0L,
                activeCueTexts = emptyList()
            )
        }
    }

    fun closeMedia() {
        ++loadGeneration
        persistCurrentProgress(force = true)
        cancelReconnect()
        cancelSleepTimer()
        clearPendingSeek()
        delayedSubtitleJob?.cancel()
        activeLoadJob?.cancel()
        activeSubtitleLoadJob?.cancel()
        activeLyricsJob?.cancel()
        userStopped = false
        VesperPlayerHolder.spectrumProcessor.resetBands()
        stopPositionPolling()
        shuffleHistory.clear()
        audioFadeJob?.cancel()
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
        stopPlaybackService()
        emitProgress(0L, 0L, 0L)
        _state.update { current ->
            PlaybackSnapshot(
                isOffline = current.isOffline,
                volume = current.volume,
                isMuted = current.isMuted,
                playbackSpeed = getDefaultSpeed(),
                isShuffleEnabled = current.isShuffleEnabled,
                repeatMode = current.repeatMode,
                autoplayEnabled = current.autoplayEnabled,
                crossfadeSeconds = current.crossfadeSeconds,
                gaplessEnabled = current.gaplessEnabled,
                queueHistory = current.queueHistory,
                equalizer = current.equalizer,
                audioDelayMs = current.audioDelayMs
            )
        }
        publishWidgetSnapshot()
    }

    fun retry() {
        cancelReconnect()
        clearPendingSeek()
        val snapshot = _state.value
        val idx = snapshot.currentIndex
        if (idx in snapshot.playlist.indices) {
            val curPos = currentPositionMs()
            val curDur = currentDurationMs()
            val resumeForStream = if (snapshot.isNetworkStream && !snapshot.isLiveStream && curDur > 0L && curPos > 0L) {
                curPos
            } else {
                null
            }
            loadPlaylistIndex(idx, resumeOverrideMs = resumeForStream)
        }
    }

    fun seekTo(positionMs: Long, debounce: Boolean = false) {
        val current = _state.value
        if (!current.isSeekable || current.isLiveStream) return
        val duration = currentDurationMs()
        val clamped = PlaylistQueueLogic.clampSeekPositionMs(positionMs, duration)

        if (userStopped && current.currentIndex in current.playlist.indices) {
            clearPendingSeek()
            userStopped = false
            loadPlaylistIndex(current.currentIndex, resumeOverrideMs = clamped, autoPlay = false)
            return
        }

        val now = System.currentTimeMillis()
        pendingSeekTargetMs = clamped
        pendingSeekExpiresAtMs = now + PlaylistQueueLogic.SEEK_LOCK_WINDOW_MS
        emitProgress(clamped, player.bufferedPosition.coerceAtLeast(0L), duration)

        if (current.status == PlaybackStatus.ENDED && clamped < duration) {
            _state.update { it.copy(status = PlaybackStatus.READY, positionMs = clamped) }
        }

        seekCommitJob?.cancel()
        if (debounce) {
            seekCommitJob = scope.launch {
                delay(SEEK_DEBOUNCE_MS)
                player.seekTo(clamped)
                persistCurrentProgress(force = true)
            }
        } else {
            player.seekTo(clamped)
            persistCurrentProgress(force = true)
        }
    }

    fun skipBy(deltaMs: Long): Long {
        val current = _state.value
        if (!current.isSeekable || current.isLiveStream) return currentPositionMs()
        val duration = currentDurationMs()
        val now = System.currentTimeMillis()
        val target = PlaylistQueueLogic.accumulateSkipPosition(
            currentPlayerPositionMs = player.currentPosition.coerceAtLeast(0L),
            pendingSeekTargetMs = pendingSeekTargetMs,
            pendingSeekExpiresAtMs = pendingSeekExpiresAtMs,
            nowMs = now,
            deltaMs = deltaMs,
            durationMs = duration
        )
        // Debounce rapid consecutive double-taps so ExoPlayer performs one clean keyframe seek
        seekTo(target, debounce = true)
        return target
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (clamped > 0.01f) lastNonZeroVolume = clamped
        val muted = clamped <= 0.001f
        player.volume = if (muted) 0f else clamped
        _state.update { current ->
            current.copy(
                volume = if (muted) current.volume else clamped,
                isMuted = muted
            )
        }
    }

    fun adjustVolume(delta: Float) {
        setVolume((_state.value.effectiveVolume + delta).coerceIn(0f, 1f))
    }

    fun toggleMute() {
        val current = _state.value
        if (current.isMuted || current.effectiveVolume <= 0.001f) {
            val restored = lastNonZeroVolume.coerceIn(0.15f, 1f)
            player.volume = restored
            _state.update { it.copy(volume = restored, isMuted = false) }
        } else {
            if (current.volume > 0.01f) lastNonZeroVolume = current.volume
            player.volume = 0f
            _state.update { it.copy(isMuted = true) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = PlaylistQueueLogic.clampSpeed(speed)
        player.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    // --- Quick Settings: Delays, 5-Band Equalizer, Sleep Timer (with volume fade-out), A-B Repeat ---

    fun setSubtitleDelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(-5_000L, 5_000L)
        delayedSubtitleJob?.cancel()
        _state.update { it.copy(subtitleDelayMs = clamped) }
    }

    fun setAudioDelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(
            AudioDelayProcessor.MIN_AUDIO_DELAY_MS,
            AudioDelayProcessor.MAX_AUDIO_DELAY_MS
        )
        VesperPlayerHolder.audioDelayProcessor.setDelayMs(clamped)
        _state.update { it.copy(audioDelayMs = clamped) }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        val next = _state.value.equalizer.copy(enabled = enabled)
        audioEqualizer.attachAudioSession(player.audioSessionId)
        audioEqualizer.applyState(next)
        _state.update { it.copy(equalizer = next) }
    }

    fun selectEqualizerPreset(preset: EqualizerPreset) {
        val next = _state.value.equalizer.copy(
            enabled = true,
            preset = preset,
            bandLevelsDb = preset.bandLevelsDb
        )
        audioEqualizer.attachAudioSession(player.audioSessionId)
        audioEqualizer.applyState(next)
        _state.update { it.copy(equalizer = next) }
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelDb: Float) {
        val current = _state.value.equalizer
        if (bandIndex !in current.bandLevelsDb.indices) return
        val clamped = levelDb.coerceIn(EqualizerState.MIN_DB, EqualizerState.MAX_DB)
        val updatedBands = current.bandLevelsDb.toMutableList().apply { set(bandIndex, clamped) }
        val next = current.copy(
            enabled = true,
            preset = EqualizerPreset.CUSTOM,
            bandLevelsDb = updatedBands
        )
        audioEqualizer.attachAudioSession(player.audioSessionId)
        audioEqualizer.applyState(next)
        _state.update { it.copy(equalizer = next) }
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, EqualizerState.MAX_EFFECT_STRENGTH)
        val next = _state.value.equalizer.copy(
            enabled = true,
            bassBoostStrength = clamped
        )
        audioEqualizer.attachAudioSession(player.audioSessionId)
        audioEqualizer.applyState(next)
        _state.update { it.copy(equalizer = next) }
    }

    fun setVirtualizerStrength(strength: Int) {
        val clamped = strength.coerceIn(0, EqualizerState.MAX_EFFECT_STRENGTH)
        val next = _state.value.equalizer.copy(
            enabled = true,
            virtualizerStrength = clamped
        )
        audioEqualizer.attachAudioSession(player.audioSessionId)
        audioEqualizer.applyState(next)
        _state.update { it.copy(equalizer = next) }
    }

    fun setReverbPreset(preset: ReverbPreset) {
        val next = _state.value.equalizer.copy(reverbPreset = preset)
        audioEqualizer.attachAudioSession(player.audioSessionId)
        audioEqualizer.applyState(next)
        _state.update { it.copy(equalizer = next) }
    }

    fun setLoudnessNormalization(enabled: Boolean) {
        val next = _state.value.equalizer.copy(loudnessNormalizationEnabled = enabled)
        audioEqualizer.attachAudioSession(player.audioSessionId)
        audioEqualizer.applyState(next)
        _state.update { it.copy(equalizer = next) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 12)
        _state.update { it.copy(crossfadeSeconds = clamped) }
    }

    fun setGaplessEnabled(enabled: Boolean) {
        _state.update { it.copy(gaplessEnabled = enabled) }
    }

    fun setSmoothAudioFadesEnabled(enabled: Boolean) {
        smoothAudioFadesEnabled = enabled
    }

    fun setAutoplayEnabled(enabled: Boolean) {
        _state.update { it.copy(autoplayEnabled = enabled) }
    }

    fun setLyricsOffsetMs(offsetMs: Long) {
        val clamped = offsetMs.coerceIn(-10_000L, 10_000L)
        _state.update { it.copy(lyricsOffsetMs = clamped) }
    }

    fun adjustLyricsOffsetMs(deltaMs: Long) {
        setLyricsOffsetMs(_state.value.lyricsOffsetMs + deltaMs)
    }

    fun saveEditedLyrics(rawText: String, onSaved: ((SongLyrics?) -> Unit)? = null) {
        val targetUri = _state.value.mediaUri ?: return
        activeLyricsJob?.cancel()
        activeLyricsJob = scope.launch {
            val saved = LyricsEngine.saveCustomLyrics(appContext, targetUri, rawText)
            if (_state.value.mediaUri == targetUri) {
                _state.update { it.copy(lyrics = saved, lyricsOffsetMs = 0L) }
                onSaved?.invoke(saved)
            }
        }
    }

    fun playHistoryItem(item: PlaylistItem) {
        val current = _state.value
        val existingIdx = current.playlist.indexOfFirst { it.uri == item.uri }
        if (existingIdx >= 0) {
            playAtIndex(existingIdx)
        } else {
            val updated = listOf(item) + current.playlist
            persistCurrentProgress(force = true)
            _state.update { it.copy(playlist = updated, currentIndex = 0) }
            loadPlaylistIndex(0, resumeOverrideMs = 0L)
        }
    }

    fun toggleVideoMirror() {
        _state.update { it.copy(isVideoMirrored = !it.isVideoMirrored) }
    }

    fun switchToAudioMode() {
        if (!_state.value.hasMedia) return
        _state.update { it.copy(mediaKind = MediaKind.AUDIO) }
    }

    fun loadExternalLyrics(lrcUri: Uri) {
        val targetMediaUri = _state.value.mediaUri ?: return
        activeLyricsJob?.cancel()
        activeLyricsJob = scope.launch {
            val loaded = LyricsEngine.loadLyricsFromUri(appContext, lrcUri)
            if (_state.value.mediaUri == targetMediaUri && loaded != null) {
                _state.update { it.copy(lyrics = loaded, lyricsOffsetMs = 0L) }
            }
        }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        cancelSleepTimer()
        if (option == SleepTimerOption.OFF) {
            _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingMs = null) }
            return
        }
        if (option == SleepTimerOption.END_OF_MEDIA) {
            _state.update { it.copy(sleepTimerOption = SleepTimerOption.END_OF_MEDIA, sleepTimerRemainingMs = null) }
            return
        }
        val durationMs = (option.durationMinutes ?: return) * 60_000L
        val targetEndAt = System.currentTimeMillis() + durationMs
        val initialVolume = _state.value.effectiveVolume
        _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingMs = durationMs) }

        sleepTimerJob = scope.launch {
            while (isActive) {
                val remaining = (targetEndAt - System.currentTimeMillis()).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }

                // Smoothly fade out audio over the final 10 seconds before pausing
                if (remaining in 1L..SLEEP_FADE_WINDOW_MS && !_state.value.isMuted && initialVolume > 0f) {
                    val fadeFraction = remaining.toFloat() / SLEEP_FADE_WINDOW_MS.toFloat()
                    player.volume = (initialVolume * fadeFraction).coerceIn(0f, 1f)
                }

                if (remaining <= 0L) {
                    pause()
                    // Restore user's volume cleanly so the next session starts at expected volume
                    if (!_state.value.isMuted) {
                        player.volume = _state.value.volume.coerceIn(0f, 1f)
                    }
                    _state.update {
                        it.copy(
                            sleepTimerOption = SleepTimerOption.OFF,
                            sleepTimerRemainingMs = null
                        )
                    }
                    break
                }
                delay(500L)
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        val snap = _state.value
        if (!snap.isMuted) {
            player.volume = snap.volume.coerceIn(0f, 1f)
        }
    }

    fun setAbRepeatPointA() {
        val snap = _state.value
        if (!snap.hasMedia) return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val existingB = snap.abRepeatEndMs?.takeIf { it > pos + 250L }
        _state.update { it.copy(abRepeatStartMs = pos, abRepeatEndMs = existingB) }
    }

    fun setAbRepeatPointB() {
        val snap = _state.value
        if (!snap.hasMedia) return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val startA = snap.abRepeatStartMs ?: 0L
        if (pos > startA + 250L) {
            _state.update { it.copy(abRepeatStartMs = startA, abRepeatEndMs = pos) }
        }
    }

    fun clearAbRepeat() {
        _state.update { it.copy(abRepeatStartMs = null, abRepeatEndMs = null) }
    }

    fun loadExternalSubtitle(subtitleUri: Uri) {
        val current = _state.value
        val mediaUri = current.mediaUri ?: return

        activeSubtitleLoadJob?.cancel()
        activeSubtitleLoadJob = scope.launch {
            val subtitleMeta = withContext(Dispatchers.IO) {
                val name = resolveDisplayName(subtitleUri)
                val mime = resolveSubtitleMimeType(subtitleUri, name)
                ExternalSubtitle(uri = subtitleUri, label = name, mimeType = mime)
            }

            if (_state.value.mediaUri != mediaUri) return@launch
            val updatedSubs = _state.value.externalSubtitles.filterNot { it.uri == subtitleUri } + subtitleMeta
            val resumePos = player.currentPosition.coerceAtLeast(0L)
            val wasPlaying = player.playWhenReady

            _state.update {
                it.copy(
                    externalSubtitles = updatedSubs,
                    subtitlesEnabled = true
                )
            }

            val mediaItem = buildMediaItem(
                uri = mediaUri,
                title = _state.value.title,
                artist = _state.value.artist,
                album = _state.value.album,
                artworkBytes = null,
                isNetworkStream = _state.value.isNetworkStream,
                externalSubs = updatedSubs
            )
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .build()
            player.setMediaItem(mediaItem, resumePos)
            player.prepare()
            player.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
            player.playWhenReady = wasPlaying
        }
    }

    fun selectSubtitleTrack(option: MediaTrackOption) {
        val groups = player.currentTracks.groups
        val group = groups.getOrNull(option.groupIndex) ?: return
        if (group.type != C.TRACK_TYPE_TEXT) return

        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()

        _state.update { it.copy(subtitlesEnabled = true) }
        refreshTracksSnapshot(player.currentTracks)
    }

    fun disableSubtitles() {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()

        _state.update { it.copy(subtitlesEnabled = false, activeCueTexts = emptyList()) }
        refreshTracksSnapshot(player.currentTracks)
    }

    fun selectAudioTrack(option: MediaTrackOption) {
        val groups = player.currentTracks.groups
        val group = groups.getOrNull(option.groupIndex) ?: return
        if (group.type != C.TRACK_TYPE_AUDIO) return

        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()

        refreshTracksSnapshot(player.currentTracks)
    }

    fun onAppForegrounded() {
        isAppInForeground = true
        if (player.isPlaying) {
            startPositionPolling()
        }
        val pos = currentPositionMs()
        val buf = player.bufferedPosition.coerceAtLeast(0L)
        val dur = currentDurationMs()
        emitProgress(pos, buf, dur)
        _state.update {
            it.copy(
                isPlaying = player.isPlaying,
                positionMs = pos,
                bufferedPositionMs = buf,
                durationMs = dur
            )
        }
    }

    fun onAppBackgrounded(inPictureInPicture: Boolean) {
        isAppInForeground = false
        persistCurrentProgress(force = true)
        if (!inPictureInPicture) {
            // Stop UI polling while backgrounded to save battery
            stopPositionPolling()
        }
        if (inPictureInPicture) return
        if (isBackgroundAudioEnabled() && player.isPlaying) {
            ensurePlaybackServiceRunning()
            return
        }
        if (player.isPlaying) {
            player.pause()
        }
    }

    fun detachListener() {
        ++loadGeneration
        persistCurrentProgress(force = true)
        cancelReconnect()
        cancelSleepTimer()
        clearPendingSeek()
        delayedSubtitleJob?.cancel()
        activeLoadJob?.cancel()
        activeSubtitleLoadJob?.cancel()
        activeLyricsJob?.cancel()
        audioFadeJob?.cancel()
        stopPositionPolling()
        unregisterNetworkCallback()
        audioEqualizer.release()
        player.removeListener(playerListener)
        VesperPlayerHolder.onUiDetached()
    }

    private fun ensurePlaybackServiceRunning() {
        VesperPlayerHolder.connectPlaybackService(
            context = appContext,
            promoteForeground = player.playWhenReady || player.isPlaying
        )
    }

    private fun stopPlaybackService() {
        VesperPlayerHolder.disconnectPlaybackService(appContext)
    }

    private fun loadPlaylistIndex(
        index: Int,
        resumeOverrideMs: Long? = null,
        autoPlay: Boolean = true,
        preserveReconnectState: Boolean = false
    ) {
        val item = _state.value.playlist.getOrNull(index) ?: return
        val previousSnapshot = _state.value
        val previousItem = previousSnapshot.playlist.getOrNull(previousSnapshot.currentIndex)
            ?.takeIf { previousSnapshot.hasMedia && it.uri != item.uri }
        val updatedHistory = if (previousItem != null) {
            (listOf(previousItem) + previousSnapshot.queueHistory.filterNot { it.uri == previousItem.uri })
                .take(MAX_QUEUE_HISTORY)
        } else {
            previousSnapshot.queueHistory
        }
        val generation = ++loadGeneration
        activeLoadJob?.cancel()
        activeSubtitleLoadJob?.cancel()
        activeLyricsJob?.cancel()
        audioFadeJob?.cancel()
        clearPendingSeek()
        if (!preserveReconnectState) {
            cancelReconnect()
        }
        userStopped = false
        VesperPlayerHolder.spectrumProcessor.resetBands()
        stopPositionPolling()

        // Synchronously halt previous media so fast open/close or quick switching
        // can never overlap audio or flash stale frames from the previous item.
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
        player.volume = previousSnapshot.effectiveVolume

        val initialSpeed = PlaylistQueueLogic.clampSpeed(getDefaultSpeed())
        emitProgress(resumeOverrideMs?.coerceAtLeast(0L) ?: 0L, 0L, 0L)

        _state.update { current ->
            current.copy(
                currentIndex = index,
                queueHistory = updatedHistory,
                mediaUri = item.uri,
                title = item.title,
                artist = "",
                album = "",
                lyrics = null,
                lyricsOffsetMs = 0L,
                isVideoMirrored = false,
                mediaKind = item.mediaKind,
                videoWidth = 0,
                videoHeight = 0,
                isHdrVideo = false,
                videoCodec = null,
                videoFrameRate = 0f,
                audioCodec = null,
                audioChannels = 0,
                audioSampleRateHz = 0,
                isNetworkStream = item.isNetworkStream,
                isLiveStream = false,
                isSeekable = true,
                status = PlaybackStatus.LOADING,
                isPlaying = false,
                positionMs = resumeOverrideMs?.coerceAtLeast(0L) ?: 0L,
                bufferedPositionMs = 0L,
                durationMs = 0L,
                playbackSpeed = initialSpeed,
                audioTracks = emptyList(),
                subtitleTracks = emptyList(),
                activeCueTexts = emptyList(),
                externalSubtitles = emptyList(),
                abRepeatStartMs = null,
                abRepeatEndMs = null,
                errorType = null,
                errorDetail = null
            )
        }

        activeLoadJob = scope.launch {
            if (!item.isNetworkStream) {
                val isAccessible = withContext(Dispatchers.IO) {
                    try {
                        appContext.contentResolver.openAssetFileDescriptor(item.uri, "r")?.use { true } ?: false
                    } catch (_: Exception) {
                        false
                    }
                }
                if (generation != loadGeneration) return@launch
                if (!isAccessible) {
                    markItemMissing(item.uri)
                    onMediaMissing(item.uri)
                    _state.update { current ->
                        current.copy(
                            status = PlaybackStatus.ERROR,
                            isPlaying = false,
                            errorType = PlaybackErrorType.FILE_ACCESS,
                            errorDetail = "File moved, deleted, or permission revoked"
                        )
                    }
                    return@launch
                }
            }

            val resumeMs = when {
                resumeOverrideMs != null -> resumeOverrideMs
                item.isNetworkStream -> 0L
                !isResumeEnabled() -> 0L
                else -> getSavedResumePositionMs(item.uri)
            }
            if (generation != loadGeneration) return@launch

            val mediaInfo = withContext(Dispatchers.IO) {
                var artist = ""
                var album = ""
                if (!item.isNetworkStream) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(appContext, item.uri)
                        artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim().orEmpty()
                        album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim().orEmpty()
                    } catch (_: Exception) {
                        // Optional tag metadata
                    } finally {
                        runCatching { retriever.release() }
                    }
                }
                val artworkBytes = LibraryRepository.extractNotificationArtworkBytes(
                    context = appContext,
                    uri = item.uri,
                    kind = item.mediaKind
                )
                Triple(artist, album, artworkBytes)
            }
            if (generation != loadGeneration) return@launch
            val (artistName, albumName, artworkBytes) = mediaInfo

            _state.update { it.copy(artist = artistName, album = albumName) }

            try {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !_state.value.subtitlesEnabled)
                    .build()

                val mediaItem = buildMediaItem(
                    uri = item.uri,
                    title = item.title,
                    artist = artistName,
                    album = albumName,
                    artworkBytes = artworkBytes,
                    isNetworkStream = item.isNetworkStream,
                    externalSubs = emptyList()
                )
                if (resumeMs > 0L) {
                    player.setMediaItem(mediaItem, resumeMs)
                    emitProgress(resumeMs, 0L, 0L)
                } else {
                    player.setMediaItem(mediaItem)
                }
                player.playbackParameters = PlaybackParameters(initialSpeed)
                player.prepare()
                player.playWhenReady = autoPlay
                ensurePlaybackServiceRunning()
                publishWidgetSnapshot(artworkBytes = artworkBytes)

                if (!item.isNetworkStream) {
                    onMediaOpened(item.uri, item.title, item.mediaKind, resumeMs, 0L)
                    // Auto-detect sidecar .lrc or embedded song lyrics asynchronously
                    activeLyricsJob = scope.launch {
                        val detectedLyrics = LyricsEngine.detectLyricsForMedia(appContext, item.uri, item.title)
                        if (generation == loadGeneration && detectedLyrics != null) {
                            _state.update { it.copy(lyrics = detectedLyrics) }
                        }
                    }
                }
            } catch (t: Throwable) {
                if (generation != loadGeneration) return@launch
                _state.update { current ->
                    current.copy(
                        status = PlaybackStatus.ERROR,
                        isPlaying = false,
                        errorType = if (item.isNetworkStream) PlaybackErrorType.NETWORK_ERROR else PlaybackErrorType.FILE_ACCESS,
                        errorDetail = t.message
                    )
                }
            }
        }
    }

    private fun publishWidgetSnapshot(artworkBytes: ByteArray? = null) {
        val snap = _state.value
        val subtitle = when {
            snap.artist.isNotBlank() && snap.album.isNotBlank() -> "${snap.artist} • ${snap.album}"
            snap.artist.isNotBlank() -> snap.artist
            snap.isNetworkStream -> PlaylistQueueLogic.detectStreamProtocol(snap.mediaUri?.toString().orEmpty())
            snap.hasMedia -> if (snap.mediaKind == MediaKind.AUDIO) "Audio" else "Video"
            else -> ""
        }
        VesperMediaWidgetProvider.publishState(
            context = appContext,
            mediaUri = snap.mediaUri,
            title = snap.title,
            subtitle = subtitle,
            mediaKind = snap.mediaKind,
            isPlaying = snap.isPlaying,
            positionMs = currentPositionMs(),
            durationMs = currentDurationMs(),
            artworkBytes = artworkBytes
        )
    }

    private fun buildMediaItem(
        uri: Uri,
        title: String,
        artist: String,
        album: String,
        artworkBytes: ByteArray?,
        isNetworkStream: Boolean,
        externalSubs: List<ExternalSubtitle>
    ): MediaItem {
        val resolvedArtist = artist.ifBlank {
            if (isNetworkStream) PlaylistQueueLogic.detectStreamProtocol(uri.toString()) else "Vesper"
        }
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setDisplayTitle(title)
            .setArtist(resolvedArtist)
            .setSubtitle(resolvedArtist)
            .setIsPlayable(true)
        if (album.isNotBlank()) {
            metadataBuilder.setAlbumTitle(album)
        }
        val effectiveArtwork = artworkBytes?.takeIf { it.isNotEmpty() }
            ?: LibraryRepository.renderVinylFallbackNotificationArtwork()
        if (effectiveArtwork != null && effectiveArtwork.isNotEmpty()) {
            metadataBuilder.setArtworkData(effectiveArtwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }

        val builder = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(metadataBuilder.build())

        val lowerUrl = uri.toString().lowercase(Locale.US)
        if (lowerUrl.contains(".m3u8")) {
            builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        } else if (lowerUrl.startsWith("rtsp://") || lowerUrl.startsWith("rtmps://")) {
            builder.setMimeType(MimeTypes.APPLICATION_RTSP)
        }

        if (externalSubs.isNotEmpty()) {
            val configs = externalSubs.mapIndexed { idx, sub ->
                MediaItem.SubtitleConfiguration.Builder(sub.uri)
                    .setMimeType(sub.mimeType)
                    .setLabel(sub.label)
                    .setSelectionFlags(if (idx == externalSubs.lastIndex) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            }
            builder.setSubtitleConfigurations(configs)
        }
        return builder.build()
    }

    private fun syncPlaybackState(playbackState: Int) {
        if (userStopped) return

        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _state.value.durationMs
        val currentPos = currentPositionMs()
        val bufferedPos = player.bufferedPosition.coerceAtLeast(0L)
        val isLive = player.isCurrentMediaItemLive
        val isSeekable = player.isCurrentMediaItemSeekable

        if (playbackState == Player.STATE_ENDED) {
            handlePlaybackEnded(duration)
            return
        }

        val mappedStatus = when (playbackState) {
            Player.STATE_IDLE -> if (_state.value.status == PlaybackStatus.ERROR) {
                PlaybackStatus.ERROR
            } else if (_state.value.hasMedia) {
                PlaybackStatus.STOPPED
            } else {
                PlaybackStatus.IDLE
            }
            Player.STATE_BUFFERING -> if (_state.value.durationMs == 0L && !_state.value.isNetworkStream) {
                PlaybackStatus.LOADING
            } else {
                PlaybackStatus.BUFFERING
            }
            Player.STATE_READY -> PlaybackStatus.READY
            else -> _state.value.status
        }

        if (mappedStatus == PlaybackStatus.READY) {
            reconnectJob?.cancel()
            reconnectJob = null
            reconnectAttemptCount = 0
        }

        emitProgress(currentPos, bufferedPos, duration)

        _state.update { current ->
            current.copy(
                status = mappedStatus,
                isPlaying = player.isPlaying,
                isLiveStream = isLive,
                isSeekable = isSeekable,
                isReconnecting = if (mappedStatus == PlaybackStatus.READY) false else current.isReconnecting,
                reconnectAttempt = if (mappedStatus == PlaybackStatus.READY) 0 else current.reconnectAttempt,
                positionMs = currentPos,
                bufferedPositionMs = bufferedPos,
                durationMs = duration,
                errorType = if (mappedStatus != PlaybackStatus.ERROR) null else current.errorType,
                errorDetail = if (mappedStatus != PlaybackStatus.ERROR) null else current.errorDetail
            )
        }

        if (mappedStatus == PlaybackStatus.READY && duration > 0L) {
            persistCurrentProgress(force = true)
        }
    }

    private fun handlePlaybackEnded(duration: Long) {
        stopPositionPolling()
        val snapshot = _state.value
        val uri = snapshot.mediaUri

        if (uri != null && !snapshot.isNetworkStream) {
            onSaveProgress(uri, snapshot.title, snapshot.mediaKind, 0L, duration)
        }

        // Sleep timer "End of track" pauses cleanly without advancing playlist
        if (snapshot.sleepTimerOption == SleepTimerOption.END_OF_MEDIA) {
            stopPlaybackService()
            _state.update { current ->
                current.copy(
                    status = PlaybackStatus.ENDED,
                    isPlaying = false,
                    positionMs = duration,
                    durationMs = duration,
                    sleepTimerOption = SleepTimerOption.OFF,
                    sleepTimerRemainingMs = null
                )
            }
            return
        }

        when (snapshot.repeatMode) {
            RepeatMode.ONE -> {
                player.seekTo(0L)
                player.play()
                return
            }
            RepeatMode.ALL, RepeatMode.OFF -> {
                val nextIdx = PlaylistQueueLogic.computeNextIndex(
                    playlistSize = snapshot.playlist.size,
                    currentIndex = snapshot.currentIndex,
                    isShuffleEnabled = snapshot.isShuffleEnabled,
                    repeatMode = snapshot.repeatMode,
                    manualTrigger = false
                )
                if (nextIdx != null) {
                    if (snapshot.isShuffleEnabled && snapshot.currentIndex in snapshot.playlist.indices) {
                        shuffleHistory.add(snapshot.currentIndex)
                    }
                    loadPlaylistIndex(nextIdx, resumeOverrideMs = 0L)
                    return
                }
                if (snapshot.repeatMode == RepeatMode.OFF &&
                    snapshot.autoplayEnabled &&
                    snapshot.mediaKind == MediaKind.AUDIO &&
                    uri != null
                ) {
                    val similar = onRequestAutoplayNext?.invoke(uri)
                        .orEmpty()
                        .filterNot { candidate -> snapshot.playlist.any { it.uri == candidate.uri } }
                    if (similar.isNotEmpty()) {
                        val nextStartIndex = snapshot.playlist.size
                        _state.update { it.copy(playlist = it.playlist + similar) }
                        loadPlaylistIndex(nextStartIndex, resumeOverrideMs = 0L)
                        return
                    }
                }
            }
        }

        stopPlaybackService()
        _state.update { current ->
            current.copy(
                status = PlaybackStatus.ENDED,
                isPlaying = false,
                positionMs = duration,
                durationMs = duration
            )
        }
    }

    private fun refreshTracksSnapshot(tracks: Tracks) {
        var hasVideo = false
        var hasAudio = false
        var detectedWidth = _state.value.videoWidth
        var detectedHeight = _state.value.videoHeight
        var detectedHdr = false
        var detectedVideoCodec = _state.value.videoCodec
        var detectedVideoFps = _state.value.videoFrameRate
        var detectedAudioCodec = _state.value.audioCodec
        var detectedAudioChannels = _state.value.audioChannels
        var detectedAudioSampleRate = _state.value.audioSampleRateHz
        val audioList = mutableListOf<MediaTrackOption>()
        val subtitleList = mutableListOf<MediaTrackOption>()
        val externalLabels = _state.value.externalSubtitles.map { it.label }.toSet()

        tracks.groups.forEachIndexed { groupIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_VIDEO -> {
                    if (group.length > 0) hasVideo = true
                    for (trackIdx in 0 until group.length) {
                        if (group.isTrackSelected(trackIdx)) {
                            val fmt = group.getTrackFormat(trackIdx)
                            if (fmt.width > 0 && fmt.height > 0) {
                                detectedWidth = fmt.width
                                detectedHeight = fmt.height
                            }
                            if (ColorInfo.isTransferHdr(fmt.colorInfo)) {
                                detectedHdr = true
                            }
                            if (fmt.frameRate > 0f) {
                                detectedVideoFps = fmt.frameRate
                            }
                            formatCodecName(fmt.sampleMimeType, fmt.codecs)?.let {
                                detectedVideoCodec = it
                            }
                        }
                    }
                }
                C.TRACK_TYPE_AUDIO -> {
                    if (group.length > 0) hasAudio = true
                    for (trackIdx in 0 until group.length) {
                        if (!group.isTrackSupported(trackIdx)) continue
                        val format = group.getTrackFormat(trackIdx)
                        val isSelected = group.isTrackSelected(trackIdx)
                        if (isSelected) {
                            formatCodecName(format.sampleMimeType, format.codecs)?.let {
                                detectedAudioCodec = it
                            }
                            if (format.channelCount > 0) {
                                detectedAudioChannels = format.channelCount
                            }
                            if (format.sampleRate > 0) {
                                detectedAudioSampleRate = format.sampleRate
                            }
                        }
                        val language = format.language?.takeIf { it != C.LANGUAGE_UNDETERMINED }
                            ?.let { Locale.forLanguageTag(it).displayLanguage }
                            ?.takeIf { it.isNotBlank() }
                        val channels = if (format.channelCount > 0) "${format.channelCount}ch" else null
                        val baseLabel = format.label ?: language ?: "Track ${audioList.size + 1}"
                        val fullLabel = listOfNotNull(baseLabel, channels).distinct().joinToString(" • ")

                        audioList.add(
                            MediaTrackOption(
                                id = "a_${groupIdx}_$trackIdx",
                                groupIndex = groupIdx,
                                trackIndex = trackIdx,
                                label = fullLabel,
                                language = language,
                                isSelected = isSelected
                            )
                        )
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (trackIdx in 0 until group.length) {
                        if (!group.isTrackSupported(trackIdx)) continue
                        val format = group.getTrackFormat(trackIdx)
                        val language = format.language?.takeIf { it != C.LANGUAGE_UNDETERMINED }
                            ?.let { Locale.forLanguageTag(it).displayLanguage }
                            ?.takeIf { it.isNotBlank() }
                        val label = format.label ?: language ?: "Subtitle ${subtitleList.size + 1}"
                        val isExt = format.label != null && format.label in externalLabels

                        subtitleList.add(
                            MediaTrackOption(
                                id = "s_${groupIdx}_$trackIdx",
                                groupIndex = groupIdx,
                                trackIndex = trackIdx,
                                label = label,
                                language = language,
                                isSelected = _state.value.subtitlesEnabled && group.isTrackSelected(trackIdx),
                                isExternal = isExt
                            )
                        )
                    }
                }
            }
        }

        val detectedKind = when {
            hasVideo -> MediaKind.VIDEO
            hasAudio -> MediaKind.AUDIO
            else -> _state.value.mediaKind
        }

        _state.update { current ->
            current.copy(
                mediaKind = detectedKind,
                videoWidth = detectedWidth,
                videoHeight = detectedHeight,
                isHdrVideo = detectedHdr,
                videoCodec = detectedVideoCodec,
                videoFrameRate = detectedVideoFps,
                audioCodec = detectedAudioCodec,
                audioChannels = detectedAudioChannels,
                audioSampleRateHz = detectedAudioSampleRate,
                audioTracks = audioList,
                subtitleTracks = subtitleList
            )
        }
    }

    private fun formatCodecName(mimeType: String?, codecs: String?): String? {
        val raw = mimeType?.lowercase(Locale.US) ?: codecs?.lowercase(Locale.US) ?: return null
        return when {
            raw.contains("hevc") || raw.contains("hvc1") || raw.contains("hev1") -> "HEVC (H.265)"
            raw.contains("av01") || raw.contains("av1") -> "AV1"
            raw.contains("avc") || raw.contains("h264") -> "AVC (H.264)"
            raw.contains("vp9") -> "VP9"
            raw.contains("vp8") -> "VP8"
            raw.contains("dolby-vision") || raw.contains("dvhe") -> "Dolby Vision"
            raw.contains("eac3") || raw.contains("ec-3") -> "Dolby Digital+"
            raw.contains("ac3") || raw.contains("ac-3") -> "Dolby Digital (AC-3)"
            raw.contains("mp4a") || raw.contains("aac") -> "AAC"
            raw.contains("opus") -> "Opus"
            raw.contains("flac") -> "FLAC"
            raw.contains("vorbis") -> "Vorbis"
            raw.contains("mpeg") -> "MP3"
            else -> mimeType?.substringAfter('/')?.uppercase(Locale.US)
        }
    }

    private fun markItemMissing(uri: Uri) {
        _state.update { current ->
            current.copy(
                playlist = current.playlist.map { item ->
                    if (item.uri == uri) item.copy(isMissing = true) else item
                }
            )
        }
    }

    private fun startPositionPolling() {
        if (positionPollingJob?.isActive == true) return
        positionPollingJob = scope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                val snap = _state.value
                val rawPos = player.currentPosition.coerceAtLeast(0L)
                var effectivePos = PlaylistQueueLogic.resolveEffectivePositionMs(
                    playerPositionMs = rawPos,
                    pendingSeekTargetMs = pendingSeekTargetMs,
                    pendingSeekExpiresAtMs = pendingSeekExpiresAtMs,
                    nowMs = now
                )
                if (pendingSeekTargetMs != null &&
                    (now > pendingSeekExpiresAtMs || kotlin.math.abs(rawPos - pendingSeekTargetMs!!) <= 900L)
                ) {
                    pendingSeekTargetMs = null
                    pendingSeekExpiresAtMs = 0L
                }

                val pointA = snap.abRepeatStartMs
                val pointB = snap.abRepeatEndMs
                if (pointA != null && pointB != null && pointB > pointA && effectivePos >= pointB) {
                    player.seekTo(pointA)
                    effectivePos = pointA
                }

                val resolvedDuration = duration ?: _progress.value.durationMs.takeIf { it > 0L } ?: snap.durationMs
                // Crossfade volume ramp near end of audio tracks when Crossfade is enabled
                if (snap.mediaKind == MediaKind.AUDIO &&
                    snap.crossfadeSeconds > 0 &&
                    !snap.isMuted &&
                    snap.sleepTimerOption == SleepTimerOption.OFF &&
                    resolvedDuration > snap.crossfadeSeconds * 1_000L + 2_000L &&
                    audioFadeJob?.isActive != true
                ) {
                    val fadeMs = snap.crossfadeSeconds * 1_000L
                    val remainingMs = (resolvedDuration - effectivePos).coerceAtLeast(0L)
                    val targetVol = snap.effectiveVolume
                    when {
                        remainingMs in 1L..fadeMs && (snap.canSkipNext || snap.autoplayEnabled) -> {
                            val frac = (remainingMs.toFloat() / fadeMs.toFloat()).coerceIn(0.05f, 1f)
                            player.volume = (targetVol * frac).coerceIn(0f, 1f)
                        }
                        effectivePos in 0L..fadeMs && snap.queueHistory.isNotEmpty() -> {
                            val frac = (effectivePos.toFloat() / fadeMs.toFloat()).coerceIn(0.15f, 1f)
                            player.volume = (targetVol * frac).coerceIn(0f, 1f)
                        }
                        kotlin.math.abs(player.volume - targetVol) > 0.02f -> {
                            player.volume = targetVol
                        }
                    }
                }
                // Update ONLY the isolated progress StateFlow on ticks so only the seek bar & timecodes redraw!
                emitProgress(
                    positionMs = effectivePos,
                    bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
                    durationMs = resolvedDuration
                )
                if (duration != null && duration != snap.durationMs) {
                    _state.update { it.copy(durationMs = duration) }
                }

                persistCurrentProgress(force = false)
                delay(if (snap.isAbRepeatLoopActive) AB_REPEAT_POLLING_MS else POLLING_INTERVAL_MS)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = null
    }

    private fun persistCurrentProgress(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPersistedTimeMs < 3_000L) return
        val snapshot = _state.value
        val uri = snapshot.mediaUri ?: return
        if (snapshot.isNetworkStream) return
        if (snapshot.status == PlaybackStatus.ERROR || snapshot.status == PlaybackStatus.LOADING) return

        val pos = currentPositionMs()
        val dur = currentDurationMs()
        if (dur <= 0L && pos <= 0L) return

        lastPersistedTimeMs = now
        onSaveProgress(uri, snapshot.title, snapshot.mediaKind, pos, dur)
    }

    private fun scheduleNetworkReconnect() {
        reconnectJob?.cancel()
        reconnectAttemptCount += 1
        val attempt = reconnectAttemptCount
        val backoffMs = RECONNECT_BACKOFF_MS.getOrElse(attempt - 1) { RECONNECT_BACKOFF_MS.last() }

        _state.update { current ->
            current.copy(
                status = PlaybackStatus.BUFFERING,
                isPlaying = false,
                isReconnecting = true,
                reconnectAttempt = attempt,
                maxReconnectAttempts = MAX_AUTO_RECONNECT_ATTEMPTS,
                errorType = null,
                errorDetail = null
            )
        }

        reconnectJob = scope.launch {
            delay(backoffMs)
            val snap = _state.value
            if (!snap.hasMedia || !snap.isNetworkStream || userStopped) return@launch
            val idx = snap.currentIndex
            if (idx in snap.playlist.indices) {
                val resumePos = if (snap.durationMs > 0L && snap.positionMs > 0L) snap.positionMs else null
                loadPlaylistIndex(
                    index = idx,
                    resumeOverrideMs = resumePos,
                    autoPlay = true,
                    preserveReconnectState = true
                )
            }
        }
    }

    private fun cancelReconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttemptCount = 0
    }

    private fun registerNetworkCallback() {
        val cm = connectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _state.update { it.copy(isOffline = false) }
                scope.launch {
                    val snap = _state.value
                    val shouldAutoRecover = snap.isNetworkStream && (
                        snap.isReconnecting ||
                            (snap.status == PlaybackStatus.ERROR && snap.errorType == PlaybackErrorType.NETWORK_ERROR)
                        )
                    if (shouldAutoRecover) {
                        retry()
                    }
                }
            }

            override fun onLost(network: Network) {
                val stillConnected = isNetworkCurrentlyAvailable()
                _state.update { it.copy(isOffline = !stillConnected) }
            }
        }
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        } catch (_: Exception) {
            networkCallback = null
        }
    }

    private fun unregisterNetworkCallback() {
        val cm = connectivityManager ?: return
        val callback = networkCallback ?: return
        try {
            cm.unregisterNetworkCallback(callback)
        } catch (_: Exception) {
            // Safe no-op if already unregistered
        } finally {
            networkCallback = null
        }
    }

    private fun isNetworkCurrentlyAvailable(): Boolean {
        val cm = connectivityManager ?: return true
        return try {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    private fun scanDocumentTree(treeUri: Uri): List<PlaylistItem> {
        val root = DocumentFile.fromTreeUri(appContext, treeUri) ?: return emptyList()
        val found = mutableListOf<PlaylistItem>()

        fun traverse(dir: DocumentFile, depth: Int) {
            if (depth > MAX_FOLDER_DEPTH || found.size >= MAX_FOLDER_ITEMS) return
            val children = dir.listFiles().sortedBy { it.name?.lowercase(Locale.US) ?: "" }
            for (child in children) {
                if (found.size >= MAX_FOLDER_ITEMS) break
                if (child.isDirectory) {
                    traverse(child, depth + 1)
                } else if (child.isFile) {
                    val kind = classifyDocumentFile(child)
                    if (kind != MediaKind.UNKNOWN) {
                        found.add(
                            PlaylistItem(
                                uri = child.uri,
                                title = child.name ?: "Local Media",
                                mediaKind = kind
                            )
                        )
                    }
                }
            }
        }

        traverse(root, 0)
        return found
    }

    private fun classifyDocumentFile(file: DocumentFile): MediaKind {
        val type = file.type?.lowercase(Locale.US)
        if (type != null) {
            if (type.startsWith("video/")) return MediaKind.VIDEO
            if (type.startsWith("audio/")) return MediaKind.AUDIO
        }
        val name = file.name?.lowercase(Locale.US) ?: return MediaKind.UNKNOWN
        if (VIDEO_EXTENSIONS.any { name.endsWith(it) }) return MediaKind.VIDEO
        if (AUDIO_EXTENSIONS.any { name.endsWith(it) }) return MediaKind.AUDIO
        return MediaKind.UNKNOWN
    }

    private fun resolveSubtitleMimeType(uri: Uri, displayName: String): String {
        val lower = displayName.lowercase(Locale.US)
        return when {
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            lower.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
            else -> {
                val detected = try {
                    appContext.contentResolver.getType(uri)?.lowercase(Locale.US)
                } catch (_: Exception) {
                    null
                }
                when {
                    detected?.contains("vtt") == true -> MimeTypes.TEXT_VTT
                    detected?.contains("ssa") == true || detected?.contains("ass") == true -> MimeTypes.TEXT_SSA
                    else -> MimeTypes.APPLICATION_SUBRIP
                }
            }
        }
    }

    private fun resolveStreamTitle(url: String): String {
        val uri = Uri.parse(url)
        val segment = uri.lastPathSegment?.substringBefore('?')?.takeIf { it.isNotBlank() }
        val host = uri.host?.takeIf { it.isNotBlank() }
        return when {
            segment != null && host != null -> "$segment • $host"
            segment != null -> segment
            host != null -> host
            else -> url
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Exception) {
            // Fall back to URI segment
        }
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringAfterLast(':')
            ?.takeIf { it.isNotBlank() }
            ?: "Local Media"
    }

    private fun inferInitialMediaKind(uri: Uri): MediaKind {
        val mime = try {
            appContext.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        if (mime != null) {
            if (mime.startsWith("audio/")) return MediaKind.AUDIO
            if (mime.startsWith("video/")) return MediaKind.VIDEO
        }
        val path = uri.toString().substringBefore('?').lowercase(Locale.US)
        if (AUDIO_EXTENSIONS.any { path.endsWith(it) }) return MediaKind.AUDIO
        return MediaKind.VIDEO
    }

    private fun mapPlaybackError(error: PlaybackException, isStream: Boolean): PlaybackErrorType {
        // Detect expired or forbidden stream URLs (HTTP 401/403/404/410) explicitly so we don't spin on retries
        var cause: Throwable? = error.cause
        while (cause != null) {
            if (cause is HttpDataSource.InvalidResponseCodeException &&
                PlaylistQueueLogic.isExpiredHttpStatusCode(cause.responseCode)
            ) {
                return PlaybackErrorType.EXPIRED_URL
            }
            cause = cause.cause
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED,
            PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE -> PlaybackErrorType.NETWORK_ERROR

            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> {
                if (isStream) PlaybackErrorType.NETWORK_ERROR else PlaybackErrorType.FILE_ACCESS
            }

            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED -> PlaybackErrorType.UNSUPPORTED_FORMAT

            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED -> PlaybackErrorType.DECODER_ERROR

            else -> if (isStream) PlaybackErrorType.NETWORK_ERROR else PlaybackErrorType.GENERIC
        }
    }

    companion object {
        private const val POLLING_INTERVAL_MS = 250L
        private const val AB_REPEAT_POLLING_MS = 150L
        private const val SEEK_DEBOUNCE_MS = 90L
        private const val SLEEP_FADE_WINDOW_MS = 10_000L
        private const val MAX_FOLDER_DEPTH = 3
        private const val MAX_FOLDER_ITEMS = 500
        private const val MAX_QUEUE_HISTORY = 50
        private const val MAX_AUTO_RECONNECT_ATTEMPTS = 3
        private val RECONNECT_BACKOFF_MS = longArrayOf(1_500L, 3_000L, 5_000L)

        private val VIDEO_EXTENSIONS = listOf(
            ".mp4", ".mkv", ".webm", ".mov", ".m4v", ".avi", ".ts", ".m2ts", ".mts",
            ".3gp", ".3g2", ".flv", ".f4v", ".wmv", ".asf", ".mpg", ".mpeg", ".vob", ".ogv", ".rmvb"
        )
        private val AUDIO_EXTENSIONS = listOf(
            ".mp3", ".flac", ".wav", ".aac", ".ogg", ".oga", ".m4a", ".m4b", ".opus",
            ".wma", ".alac", ".aiff", ".aif", ".amr", ".ac3", ".eac3", ".dts", ".mid", ".midi"
        )
    }
}
