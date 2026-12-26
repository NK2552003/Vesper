package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioQualityBadge
import com.example.data.LibraryRepository
import com.example.data.Track
import com.example.ui.UndoBannerState
import com.example.ui.theme.VesperTheme
import java.util.Locale

/**
 * Zero-flicker cached artwork surface using Vesper's existing panel/elevated design tokens.
 */
@Composable
fun MusicArtworkBox(
    artworkPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    iconSize: Dp = 26.dp,
    accentTint: Color? = null
) {
    val colors = VesperTheme.colors
    var bitmap by remember(artworkPath) {
        mutableStateOf<Bitmap?>(LibraryRepository.getCachedThumbnailSync(artworkPath))
    }

    LaunchedEffect(artworkPath) {
        if (bitmap == null && !artworkPath.isNullOrBlank()) {
            bitmap = LibraryRepository.loadThumbnailBitmap(artworkPath)
        }
    }

    val tint = accentTint ?: colors.accent
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(colors.panelElevated)
            .border(0.7.dp, colors.divider.copy(alpha = 0.28f), shape)
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                tint.copy(alpha = 0.20f),
                                colors.panelElevated
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = tint.copy(alpha = 0.85f),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Playlist cover that displays a custom cover if set, or automatically renders a crisp 2x2
 * artwork collage from the playlist's first 4 distinct covers.
 */
@Composable
fun PlaylistCollageArtwork(
    coverPath: String?,
    collagePaths: List<String>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    fallbackIcon: ImageVector = Icons.AutoMirrored.Rounded.QueueMusic
) {
    val colors = VesperTheme.colors
    if (!coverPath.isNullOrBlank() || collagePaths.size < 2) {
        MusicArtworkBox(
            artworkPath = coverPath ?: collagePaths.firstOrNull(),
            contentDescription = contentDescription,
            shape = shape,
            fallbackIcon = fallbackIcon,
            iconSize = 32.dp,
            modifier = modifier
        )
        return
    }

    val tiles = List(4) { idx -> collagePaths[idx % collagePaths.size] }
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.panelElevated)
            .border(0.7.dp, colors.divider.copy(alpha = 0.28f), shape)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            MusicArtworkBox(
                artworkPath = tiles[0],
                contentDescription = null,
                shape = RoundedCornerShape(0.dp),
                iconSize = 18.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            MusicArtworkBox(
                artworkPath = tiles[1],
                contentDescription = null,
                shape = RoundedCornerShape(0.dp),
                iconSize = 18.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            MusicArtworkBox(
                artworkPath = tiles[2],
                contentDescription = null,
                shape = RoundedCornerShape(0.dp),
                iconSize = 18.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            MusicArtworkBox(
                artworkPath = tiles[3],
                contentDescription = null,
                shape = RoundedCornerShape(0.dp),
                iconSize = 18.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
fun AudioQualityPill(
    badge: AudioQualityBadge,
    modifier: Modifier = Modifier
) {
    if (badge == AudioQualityBadge.STANDARD) return
    val colors = VesperTheme.colors
    val label = when (badge) {
        AudioQualityBadge.HI_RES -> "HI-RES"
        AudioQualityBadge.LOSSLESS -> "LOSSLESS"
        AudioQualityBadge.HIGH -> "HQ"
        AudioQualityBadge.STANDARD -> return
    }
    val containerColor = when (badge) {
        AudioQualityBadge.HI_RES -> colors.accentContainer
        AudioQualityBadge.LOSSLESS -> colors.accentContainer.copy(alpha = 0.72f)
        AudioQualityBadge.HIGH -> colors.panelElevated
        AudioQualityBadge.STANDARD -> colors.panelElevated
    }
    val textColor = when (badge) {
        AudioQualityBadge.HI_RES, AudioQualityBadge.LOSSLESS -> colors.accent
        AudioQualityBadge.HIGH, AudioQualityBadge.STANDARD -> colors.textSecondary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MusicTrackRow(
    track: Track,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    trackNumber: Int? = null,
    showArtwork: Boolean = true,
    isPlayingNow: Boolean = false,
    isReorderMode: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {}
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onMoreClick
            )
            .padding(start = spacing.screenMargin, end = 4.dp, top = 6.dp, bottom = 6.dp)
    ) {
        if (trackNumber != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.width(32.dp)
            ) {
                if (isPlayingNow) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = trackNumber.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        } else if (showArtwork) {
            Box(modifier = Modifier.size(48.dp)) {
                MusicArtworkBox(
                    artworkPath = track.artworkPath,
                    contentDescription = track.title,
                    shape = RoundedCornerShape(10.dp),
                    iconSize = 20.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (isPlayingNow) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.52f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isPlayingNow) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isPlayingNow) colors.accent else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = buildString {
                        append(track.artistName)
                        if (track.albumName != com.example.data.MusicIdGenerator.UNKNOWN_ALBUM && trackNumber == null) {
                            append(" • ")
                            append(track.albumName)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (track.qualityBadge != AudioQualityBadge.STANDARD) {
                    AudioQualityPill(badge = track.qualityBadge)
                }
            }
        }

        if (isReorderMode) {
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.testTag("reorder_up_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Move up",
                    tint = if (canMoveUp) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.testTag("reorder_down_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = "Move down",
                    tint = if (canMoveDown) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            if (track.durationMs > 0L) {
                Text(
                    text = formatTrackTime(track.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("track_more_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.cd_song_actions),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun MusicActionPillRow(
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    modifier: Modifier = Modifier,
    playEnabled: Boolean = true,
    extraAction: (@Composable () -> Unit)? = null
) {
    val colors = VesperTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onPlayClick,
            enabled = playEnabled,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("music_detail_play_button")
        ) {
            Text(
                text = stringResource(R.string.action_play_all),
                style = MaterialTheme.typography.labelLarge
            )
        }
        Button(
            onClick = onShuffleClick,
            enabled = playEnabled,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.panelElevated,
                contentColor = colors.accent
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("music_detail_shuffle_button")
        ) {
            Text(
                text = stringResource(R.string.action_shuffle),
                style = MaterialTheme.typography.labelLarge
            )
        }
        if (extraAction != null) {
            extraAction()
        }
    }
}

@Composable
fun VesperUndoBanner(
    banner: UndoBannerState,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.panelElevated)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag("vesper_undo_banner")
    ) {
        Text(
            text = banner.message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onUndo,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("vesper_undo_button")
        ) {
            Text(
                text = stringResource(R.string.action_undo),
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent
            )
        }
    }
}

fun formatTrackTime(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSec = durationMs / 1_000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

fun formatCollectionDuration(totalMs: Long): String {
    if (totalMs <= 0L) return "0 min"
    val totalMins = (totalMs / 60_000L).coerceAtLeast(1L)
    val hours = totalMins / 60L
    val mins = totalMins % 60L
    return when {
        hours > 0L && mins > 0L -> "$hours hr $mins min"
        hours > 0L -> "$hours hr"
        else -> "$mins min"
    }
}

fun genreAccentColor(seed: Int): Color {
    val palette = listOf(
        Color(0xFFD99B4E),
        Color(0xFF4F8FF7),
        Color(0xFF3CB98A),
        Color(0xFFE06B58),
        Color(0xFF9C72E8),
        Color(0xFFD66A9E),
        Color(0xFF3CA3B8),
        Color(0xFFC29B3E)
    )
    return palette[kotlin.math.abs(seed) % palette.size]
}

fun genreAccentColor(name: String): Color = genreAccentColor(name.hashCode())

@Composable
fun ArtistAvatarBox(
    artworkPath: String?,
    artistName: String,
    modifier: Modifier = Modifier
) {
    MusicArtworkBox(
        artworkPath = artworkPath,
        contentDescription = artistName,
        shape = CircleShape,
        fallbackIcon = Icons.Rounded.Person,
        iconSize = 30.dp,
        modifier = modifier.aspectRatio(1f)
    )
}

@Composable
fun AlbumArtworkTile(
    artworkPath: String?,
    albumTitle: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    MusicArtworkBox(
        artworkPath = artworkPath,
        contentDescription = albumTitle,
        shape = RoundedCornerShape(cornerRadius),
        fallbackIcon = Icons.Rounded.Album,
        iconSize = 34.dp,
        modifier = modifier.aspectRatio(1f)
    )
}

@Composable
fun VesperShimmerPlaceholder(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val colors = VesperTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.panelElevated.copy(alpha = 0.72f))
    )
}

@Composable
fun VesperEmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = VesperTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.accentContainer)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
