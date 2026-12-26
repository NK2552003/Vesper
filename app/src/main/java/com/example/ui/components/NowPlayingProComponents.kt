package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.NowPlayingLayoutStyle
import com.example.data.VisualizerStyle
import com.example.playback.LyricsEngine
import com.example.playback.PlaybackProgress
import com.example.playback.SongLyrics
import com.example.playback.VesperShareCardGenerator
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/**
 * Opens Android's native Media Output Switcher when available, falling back cleanly
 * to Android's Volume Settings panel or system Music volume HUD.
 */
fun launchAudioOutputPicker(context: Context) {
    val outputIntent = Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").apply {
        putExtra("package_name", context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launchedOutput = runCatching {
        if (outputIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(outputIntent)
            true
        } else {
            false
        }
    }.getOrDefault(false)
    if (launchedOutput) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val launchedPanel = runCatching {
            val panel = Intent(Settings.Panel.ACTION_VOLUME).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (panel.resolveActivity(context.packageManager) != null) {
                context.startActivity(panel)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (launchedPanel) return
    }

    runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_SAME,
            AudioManager.FLAG_SHOW_UI
        )
    }
}

/**
 * Compact Volume + Audio Output Picker row for Now Playing, using solid Vesper surfaces.
 */
@Composable
fun NowPlayingOutputAndVolumeBar(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = VesperTheme.colors
    val audioManager = remember(context) {
        runCatching { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    }
    val maxVol = remember(audioManager) {
        runCatching { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15 }
            .getOrDefault(15)
            .coerceAtLeast(1)
    }
    var volumeFraction by remember(audioManager, maxVol) {
        val cur = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2) }
            .getOrDefault(maxVol / 2)
        mutableFloatStateOf((cur.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("now_playing_volume_output_bar")
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = stringResource(R.string.cd_media_volume),
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
        Slider(
            value = volumeFraction,
            onValueChange = { frac ->
                volumeFraction = frac.coerceIn(0f, 1f)
                val targetIndex = (volumeFraction * maxVol).roundToInt().coerceIn(0, maxVol)
                runCatching {
                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
                }
            },
            colors = SliderDefaults.colors(
                thumbColor = colors.textPrimary,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.divider
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("now_playing_volume_slider")
        )
        IconButton(
            onClick = { launchAudioOutputPicker(context) },
            modifier = Modifier.testTag("now_playing_output_picker")
        ) {
            Icon(
                imageVector = Icons.Rounded.SpeakerGroup,
                contentDescription = stringResource(R.string.cd_audio_output_picker),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Full-screen, high-contrast Driving Mode overlay with extra-large touch targets (>= 72dp)
 * designed for safe glanceable control while on the road.
 */
@Composable
fun DrivingModeOverlay(
    title: String,
    artist: String,
    isPlaying: Boolean,
    isFavorite: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onExitDrivingMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val progress by progressFlow.collectAsStateWithLifecycle()
    val progressFraction = if (progress.durationMs > 0L) {
        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    BackHandler(onBack = onExitDrivingMode)

    Surface(
        color = colors.background,
        modifier = modifier
            .fillMaxSize()
            .testTag("driving_mode_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.driving_mode_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }

                Surface(
                    onClick = onExitDrivingMode,
                    shape = RoundedCornerShape(999.dp),
                    color = colors.panelElevated,
                    contentColor = colors.textPrimary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("driving_mode_exit_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.driving_mode_exit),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Center Track Metadata
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = title.ifBlank { stringResource(R.string.music_unknown_track) },
                    style = MaterialTheme.typography.headlineLarge,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = artist.ifBlank { stringResource(R.string.app_name) },
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.accent,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(26.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = colors.accent,
                    trackColor = colors.panelElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatTrackTime(progress.positionMs),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Text(
                        text = formatTrackTime(progress.durationMs),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                }
            }

            // Extra-large Driving Transport Buttons
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = onPrevious,
                        enabled = canSkipPrevious,
                        shape = CircleShape,
                        color = colors.panelElevated,
                        contentColor = if (canSkipPrevious) colors.textPrimary else colors.textMuted,
                        modifier = Modifier
                            .size(84.dp)
                            .testTag("driving_mode_prev")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous),
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = colors.accent,
                        contentColor = colors.onAccent,
                        modifier = Modifier
                            .size(112.dp)
                            .testTag("driving_mode_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.cd_pause else R.string.cd_play
                                ),
                                modifier = Modifier.size(58.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onNext,
                        enabled = canSkipNext,
                        shape = CircleShape,
                        color = colors.panelElevated,
                        contentColor = if (canSkipNext) colors.textPrimary else colors.textMuted,
                        modifier = Modifier
                            .size(84.dp)
                            .testTag("driving_mode_next")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next),
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(999.dp),
                    color = if (isFavorite) colors.accentContainer else colors.panel,
                    contentColor = if (isFavorite) colors.onAccentContainer else colors.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .testTag("driving_mode_favorite")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) colors.accent else colors.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                if (isFavorite) R.string.driving_mode_loved else R.string.driving_mode_love_track
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Inline LRC / plain lyrics editor with current playback timestamp insertion.
 */
@Composable
fun LyricsEditorDialog(
    initialLyrics: SongLyrics?,
    currentPositionMs: Long,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = VesperTheme.colors
    var rawText by remember(initialLyrics) {
        mutableStateOf(initialLyrics?.let { LyricsEngine.serializeToLrc(it) }.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        modifier = Modifier.testTag("lyrics_editor_dialog"),
        title = {
            Text(
                text = stringResource(R.string.lyrics_editor_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.lyrics_editor_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Surface(
                    onClick = {
                        val stamp = LyricsEngine.formatTimestamp(currentPositionMs)
                        rawText = if (rawText.isEmpty() || rawText.endsWith("\n")) {
                            "$rawText$stamp "
                        } else {
                            "$rawText\n$stamp "
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accentContainer,
                    contentColor = colors.onAccentContainer,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lyrics_editor_insert_timestamp")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.lyrics_editor_insert_stamp_format,
                                LyricsEngine.formatTimestamp(currentPositionMs)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = {
                        Text(text = "[00:12.50] First lyric line...")
                    },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lyrics_editor_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(rawText) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_editor_save")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_editor_cancel")
            ) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}

/**
 * Song & Lyric Image Card preview and native Android Share dialog.
 */
@Composable
fun ShareCardPreviewDialog(
    title: String,
    artist: String,
    album: String,
    lyrics: SongLyrics?,
    initialSelectedLine: String? = null,
    artworkBitmap: Bitmap? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = VesperTheme.colors
    val hasLyrics = lyrics != null && lyrics.lines.isNotEmpty()
    var lyricMode by remember(hasLyrics, initialSelectedLine) {
        mutableStateOf(hasLyrics && !initialSelectedLine.isNullOrBlank())
    }
    val selectedLines = remember(lyrics, initialSelectedLine) {
        mutableStateListOf<String>().apply {
            val preselected = initialSelectedLine?.takeIf { it.isNotBlank() }
                ?: lyrics?.lines?.firstOrNull()?.text
            if (preselected != null) add(preselected)
        }
    }

    val activeLines = if (lyricMode) selectedLines.toList() else emptyList()
    val accentArgb = colors.accent.toArgb()
    val bgArgb = colors.background.toArgb()

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(title, artist, album, activeLines, artworkBitmap, accentArgb, bgArgb) {
        val old = previewBitmap
        previewBitmap = VesperShareCardGenerator.renderShareCardBitmap(
            title = title,
            artist = artist,
            album = album,
            lyricLines = activeLines,
            artworkBitmap = artworkBitmap,
            accentArgb = accentArgb,
            backgroundArgb = bgArgb
        )
        if (old != null && !old.isRecycled) {
            old.recycle()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        modifier = Modifier.testTag("share_card_dialog"),
        title = {
            Text(
                text = stringResource(R.string.share_card_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (hasLyrics) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            onClick = { lyricMode = false },
                            shape = RoundedCornerShape(12.dp),
                            color = if (!lyricMode) colors.accent else colors.panelElevated,
                            contentColor = if (!lyricMode) colors.onAccent else colors.textPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_card_mode_song")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.share_card_mode_song),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Surface(
                            onClick = { lyricMode = true },
                            shape = RoundedCornerShape(12.dp),
                            color = if (lyricMode) colors.accent else colors.panelElevated,
                            contentColor = if (lyricMode) colors.onAccent else colors.textPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_card_mode_lyric")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.share_card_mode_lyric),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                previewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.share_card_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1080f / 1350f)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                if (lyricMode && lyrics != null) {
                    Text(
                        text = stringResource(R.string.share_card_pick_lines),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        itemsIndexed(lyrics.lines.take(40)) { idx, line ->
                            val isSelected = line.text in selectedLines
                            Surface(
                                onClick = {
                                    if (isSelected) {
                                        if (selectedLines.size > 1) selectedLines.remove(line.text)
                                    } else if (selectedLines.size < 4) {
                                        selectedLines.add(line.text)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.accentContainer else colors.panelElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("share_card_line_$idx")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = line.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) colors.onAccentContainer else colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    VesperShareCardGenerator.shareSongOrLyricCard(
                        context = context,
                        title = title,
                        artist = artist,
                        album = album,
                        lyricLines = activeLines,
                        artworkBitmap = artworkBitmap,
                        accentArgb = accentArgb,
                        backgroundArgb = bgArgb
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("share_card_share_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_share_card))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}

/**
 * Dialog for picking Now Playing layout style and audio visualizer style live.
 */
@Composable
fun NowPlayingAppearanceDialog(
    currentLayout: NowPlayingLayoutStyle,
    currentVisualizer: VisualizerStyle,
    onSelectLayout: (NowPlayingLayoutStyle) -> Unit,
    onSelectVisualizer: (VisualizerStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        modifier = Modifier.testTag("now_playing_appearance_dialog"),
        title = {
            Text(
                text = stringResource(R.string.now_playing_appearance_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.now_playing_layout_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NowPlayingLayoutStyle.entries.forEach { style ->
                        val selected = style == currentLayout
                        Surface(
                            onClick = { onSelectLayout(style) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.accentContainer else colors.panelElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.accent else colors.divider
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("np_layout_${style.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) colors.onAccentContainer else colors.textPrimary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.divider)

                Text(
                    text = stringResource(R.string.now_playing_visualizer_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VisualizerStyle.entries.forEach { viz ->
                        val selected = viz == currentVisualizer
                        Surface(
                            onClick = { onSelectVisualizer(viz) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.accentContainer else colors.panelElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.accent else colors.divider
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("np_visualizer_${viz.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = viz.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) colors.onAccentContainer else colors.textPrimary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_done), color = colors.textPrimary)
            }
        }
    )
}
