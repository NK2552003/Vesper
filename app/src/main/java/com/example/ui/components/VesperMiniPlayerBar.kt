package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.LibraryRepository
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.formatTimecode
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Floating Translucent Glass Mini Player Card:
 * Displays a crisp frosted background card with artwork (or rotating mini vinyl disc),
 * live progress bar, Heart favorite toggle, Play/Pause, Next, and Close controls.
 */
@Composable
fun VesperMiniPlayerBar(
    playback: PlaybackSnapshot,
    cachedThumbnailPath: String?,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    progressFlow: StateFlow<PlaybackProgress>? = null,
    backdropState: VesperBackdropState? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current
    val shape = RoundedCornerShape(spacing.cardRadius + spacing.xxs)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effectiveProgressFlow = progressFlow ?: remember(playback.positionMs, playback.bufferedPositionMs, playback.durationMs) {
        MutableStateFlow(PlaybackProgress(playback.positionMs, playback.bufferedPositionMs, playback.durationMs))
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "mini_player_scale"
    )

    val initialArt = remember(playback.mediaUri, cachedThumbnailPath) {
        LibraryRepository.getCachedArtworkSync(playback.mediaUri, cachedThumbnailPath)
    }
    val artworkBitmap by produceState<Bitmap?>(
        initialValue = initialArt,
        key1 = playback.mediaUri,
        key2 = cachedThumbnailPath
    ) {
        value = LibraryRepository.loadArtworkForUri(
            context = context,
            uri = playback.mediaUri,
            cachedPath = cachedThumbnailPath
        )
    }

    val expandDescription = stringResource(R.string.cd_expand_mini_player)
    val statusLabel = if (playback.isPlaying) {
        stringResource(R.string.mini_player_playing)
    } else {
        stringResource(R.string.mini_player_paused)
    }

    Box(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .scale(pressScale)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.40f)
            )
            .clip(shape)
            .border(
                width = 0.75.dp,
                color = colors.divider.copy(alpha = 0.36f),
                shape = shape
            )
            .testTag("mini_player_bar")
    ) {
        // Rich frosted glass card background so the mini player always has a distinct surface
        VesperBackdropBlurBackground(
            backdropState = backdropState,
            shape = shape,
            tintColor = colors.panelElevated.copy(alpha = 0.86f),
            fallbackTintColor = colors.panelElevated.copy(alpha = 0.95f),
            blurRadius = 22.dp,
            modifier = Modifier.matchParentSize()
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            MiniPlayerProgressHairline(
                progressFlow = effectiveProgressFlow,
                isLiveStream = playback.isLiveStream
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mini_player_expand_area")
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = colors.accent),
                            role = Role.Button,
                            onClickLabel = expandDescription,
                            onClick = onExpand
                        )
                        .padding(start = spacing.sm, end = spacing.xs, top = spacing.xs, bottom = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(spacing.itemRadius))
                            .background(colors.panel),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = artworkBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            MiniVinylDiscThumb(
                                isPlaying = playback.isPlaying,
                                accentColor = colors.accent,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(spacing.sm))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = playback.title.ifBlank { stringResource(R.string.untitled_media) },
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("mini_player_title")
                        )
                        MiniPlayerTimeSubtitle(
                            progressFlow = effectiveProgressFlow,
                            isLiveStream = playback.isLiveStream,
                            statusLabel = playback.artist.ifBlank { statusLabel }
                        )
                    }
                }

                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("mini_player_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite_toggle),
                            tint = if (isFavorite) Color(0xFFE5486A) else colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (playback.isPlaying) R.string.cd_pause else R.string.cd_play
                        ),
                        tint = colors.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(
                    onClick = onNextTrack,
                    enabled = playback.canSkipNext,
                    modifier = Modifier.testTag("mini_player_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = if (playback.canSkipNext) colors.textPrimary else colors.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mini_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_mini_player),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressHairline(
    progressFlow: StateFlow<PlaybackProgress>,
    isLiveStream: Boolean
) {
    val colors = VesperTheme.colors
    val progressState by progressFlow.collectAsStateWithLifecycle()
    val progress = when {
        isLiveStream -> 1f
        progressState.durationMs > 0L -> (progressState.positionMs.toFloat() / progressState.durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    LinearProgressIndicator(
        progress = { progress },
        color = colors.accent,
        trackColor = colors.divider.copy(alpha = 0.25f),
        drawStopIndicator = {},
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
    )
}

@Composable
private fun MiniPlayerTimeSubtitle(
    progressFlow: StateFlow<PlaybackProgress>,
    isLiveStream: Boolean,
    statusLabel: String
) {
    val colors = VesperTheme.colors
    val progressState by progressFlow.collectAsStateWithLifecycle()
    val subtitleText = when {
        isLiveStream -> stringResource(R.string.live_badge)
        progressState.durationMs > 0L -> "${formatTimecode(progressState.positionMs)} / ${formatTimecode(progressState.durationMs)}"
        else -> statusLabel
    }
    Text(
        text = subtitleText,
        style = VesperTheme.timecodeStyle,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
