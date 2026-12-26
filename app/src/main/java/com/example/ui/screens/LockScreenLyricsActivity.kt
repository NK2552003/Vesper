package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.R
import com.example.data.LibraryRepository
import com.example.playback.LockScreenLyricsState
import com.example.playback.PlaybackProgress
import com.example.playback.VesperLockScreenLyricsBridge
import com.example.playback.VesperPlayerHolder
import com.example.playback.formatTimecode
import com.example.ui.components.AppleMusicLyricsView
import com.example.ui.components.MiniVinylDiscThumb
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated Play-Policy-compliant Lock Screen Lyrics experience using official
 * `showWhenLocked="true"` (zero `SYSTEM_ALERT_WINDOW` or special overlay permissions).
 *
 * Displays live lock-screen clock/date, ambient diffused artwork (or Pure OLED Black),
 * full open borderless synced lyrics with tap-to-seek, optional transport controls,
 * and one-tap / swipe-up dismissal.
 */
class LockScreenLyricsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            val state by VesperLockScreenLyricsBridge.state.collectAsStateWithLifecycle()
            val liveProgressFlow = remember {
                MutableStateFlow(
                    PlaybackProgress(
                        positionMs = VesperPlayerHolder.peekPlayer()?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                        bufferedPositionMs = VesperPlayerHolder.peekPlayer()?.bufferedPosition?.coerceAtLeast(0L) ?: 0L,
                        durationMs = state.durationMs
                    )
                )
            }

            // Smooth 120ms position polling directly from VesperPlayerHolder so lyrics sync even when MainActivity is stopped
            LaunchedEffect(state.mediaUri, state.isPlaying) {
                while (true) {
                    val p = VesperPlayerHolder.peekPlayer()
                    if (p != null) {
                        val dur = p.duration.takeIf { it > 0L } ?: state.durationMs
                        val pos = p.currentPosition.coerceAtLeast(0L)
                        val buf = p.bufferedPosition.coerceAtLeast(pos)
                        liveProgressFlow.value = PlaybackProgress(pos, buf, dur)
                        if (p.isPlaying != state.isPlaying) {
                            VesperLockScreenLyricsBridge.update { it.copy(isPlaying = p.isPlaying) }
                        }
                    }
                    delay(120L)
                }
            }

            VesperTheme(
                themeMode = ThemeMode.DARK,
                accentOption = state.accentOption
            ) {
                LockScreenLyricsContent(
                    state = state,
                    progressFlow = liveProgressFlow,
                    onSeekToMs = { targetMs ->
                        VesperPlayerHolder.peekPlayer()?.seekTo(targetMs.coerceAtLeast(0L))
                        liveProgressFlow.value = liveProgressFlow.value.copy(positionMs = targetMs.coerceAtLeast(0L))
                    },
                    onPlayPause = {
                        val p = VesperPlayerHolder.peekPlayer() ?: return@LockScreenLyricsContent
                        if (p.isPlaying) p.pause() else p.play()
                        VesperLockScreenLyricsBridge.update { it.copy(isPlaying = p.playWhenReady) }
                    },
                    onPrevious = {
                        val p = VesperPlayerHolder.peekPlayer() ?: return@LockScreenLyricsContent
                        if (p.hasPreviousMediaItem()) p.seekToPreviousMediaItem() else p.seekTo(0L)
                    },
                    onNext = {
                        val p = VesperPlayerHolder.peekPlayer() ?: return@LockScreenLyricsContent
                        if (p.hasNextMediaItem()) p.seekToNextMediaItem()
                    },
                    onOpenVesper = {
                        val openIntent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        startActivity(openIntent)
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    companion object {
        fun launch(context: Context, fromBackground: Boolean = false) {
            val intent = Intent(context, LockScreenLyricsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    (if (fromBackground) Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION else 0)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}

@Composable
fun LockScreenLyricsContent(
    state: LockScreenLyricsState,
    progressFlow: StateFlow<PlaybackProgress>,
    onSeekToMs: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenVesper: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val context = LocalContext.current

    // Live formatted lock-screen clock & date (ticks cleanly every 15s)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timeText = remember(nowMs, is24Hour) {
        SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
    }

    val initialArt = remember(state.mediaUri, state.cachedThumbnailPath) {
        LibraryRepository.getCachedArtworkSync(state.mediaUri, state.cachedThumbnailPath)
    }
    val artworkBitmap by produceState<Bitmap?>(
        initialValue = initialArt,
        key1 = state.mediaUri,
        key2 = state.cachedThumbnailPath
    ) {
        value = LibraryRepository.loadArtworkForUri(
            context = context,
            uri = state.mediaUri,
            cachedPath = state.cachedThumbnailPath
        )
    }
    val ambientBitmap = remember(artworkBitmap, state.lockScreenOledBlack) {
        if (state.lockScreenOledBlack) null
        else artworkBitmap?.let { bmp ->
            runCatching { Bitmap.createScaledBitmap(bmp, 24, 24, true) }.getOrNull()
        }
    }

    val progress by progressFlow.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (state.lockScreenOledBlack) Color.Black else colors.background)
            .testTag("lock_screen_lyrics_root")
    ) {
        // Optional diffused ambient backdrop when not in Pure OLED Black mode
        if (!state.lockScreenOledBlack) {
            val bmp = ambientBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.32f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.background.copy(alpha = 0.76f),
                                colors.background.copy(alpha = 0.88f),
                                Color.Black.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Row: Centered Lock Screen Clock + Date, with discreet Close button pinned right
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-1).sp
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.testTag("lock_screen_lyrics_clock")
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("lock_screen_lyrics_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_dismiss),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact Centered Now-Playing Pill (Artwork / Mini Vinyl + Title + Artist)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = if (state.lockScreenOledBlack) 0.06f else 0.09f))
                    .border(
                        width = 0.5.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                if (artworkBitmap != null) {
                    Image(
                        bitmap = artworkBitmap!!.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                    )
                } else {
                    MiniVinylDiscThumb(
                        isPlaying = state.isPlaying,
                        accentColor = colors.accent,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = state.title.ifBlank { stringResource(R.string.now_playing_header) },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("lock_screen_lyrics_track_title")
                    )
                    val subtitle = state.artist?.takeIf { it.isNotBlank() } ?: state.album.takeIf { it.isNotBlank() }
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Centerpiece: Open Borderless Centered Synced Lyrics
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                AppleMusicLyricsView(
                    lyrics = state.lyrics,
                    progressFlow = progressFlow,
                    onSeekToMs = onSeekToMs,
                    onImportLyrics = onOpenVesper,
                    fontSizeSp = state.lyricsFontSizeSp,
                    showBottomActions = false,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Optional Compact Transport Controls + Progress Bar
            if (state.lockScreenShowControls) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 400.dp)
                        .padding(top = 6.dp, bottom = 6.dp)
                        .testTag("lock_screen_lyrics_controls")
                ) {
                    val fraction = if (progress.durationMs > 0L) {
                        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatTimecode(progress.positionMs),
                            style = VesperTheme.timecodeStyle,
                            color = colors.textMuted
                        )
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = colors.accent,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = formatTimecode(progress.durationMs),
                            style = VesperTheme.timecodeStyle,
                            color = colors.textMuted
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier.testTag("lock_screen_lyrics_prev")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous_track),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Surface(
                            onClick = onPlayPause,
                            shape = CircleShape,
                            color = colors.accent,
                            contentColor = colors.onAccent,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("lock_screen_lyrics_play_pause")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (state.isPlaying) R.string.cd_pause else R.string.cd_play
                                    ),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.testTag("lock_screen_lyrics_next")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next_track),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Swipe-Up / Tap Dismiss Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .pointerInput(Unit) {
                        var dragUp = 0f
                        detectVerticalDragGestures(
                            onDragEnd = { dragUp = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragUp += dragAmount
                                if (dragUp < -72f) {
                                    dragUp = 0f
                                    onDismiss()
                                }
                            }
                        )
                    }
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("lock_screen_lyrics_dismiss_bar")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.lock_screen_lyrics_swipe_dismiss),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
