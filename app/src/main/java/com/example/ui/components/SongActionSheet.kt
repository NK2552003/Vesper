package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LibraryLogic
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.theme.VesperTheme

/**
 * Unified Apple Music-style song action sheet invoked via long-press or overflow button
 * from any Library, Album, Artist, Playlist, Genre, Browse, or Search screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionSheet(
    track: Track,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onShowSongInfo: () -> Unit,
    onEditTags: (() -> Unit)? = null,
    onTrimRingtone: (() -> Unit)? = null,
    onMoveToPrivateVault: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onRequestDeleteFromLibrary: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg)
                .navigationBarsPadding()
                .testTag("song_action_sheet")
        ) {
            // Track summary header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                MusicArtworkBox(
                    artworkPath = track.artworkPath,
                    contentDescription = track.title,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artistName} • ${track.albumName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AudioQualityPill(badge = track.qualityBadge)
            }

            HorizontalDivider(thickness = 0.7.dp, color = colors.divider.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(6.dp))

            SongActionRow(
                icon = Icons.Rounded.QueuePlayNext,
                label = stringResource(R.string.action_play_next),
                testTag = "song_action_play_next",
                onClick = {
                    onDismiss()
                    onPlayNext()
                }
            )
            SongActionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = stringResource(R.string.action_add_to_queue),
                testTag = "song_action_add_queue",
                onClick = {
                    onDismiss()
                    onAddToQueue()
                }
            )
            SongActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = stringResource(R.string.action_add_to_playlist),
                testTag = "song_action_add_playlist",
                onClick = {
                    onDismiss()
                    onAddToPlaylistClick()
                }
            )
            SongActionRow(
                icon = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                label = if (track.isFavorite) stringResource(R.string.action_unlove) else stringResource(R.string.action_love),
                tint = if (track.isFavorite) colors.accent else colors.textPrimary,
                testTag = "song_action_favorite",
                onClick = {
                    onDismiss()
                    onToggleFavorite()
                }
            )
            SongActionRow(
                icon = Icons.Rounded.Person,
                label = stringResource(R.string.action_go_to_artist),
                testTag = "song_action_go_artist",
                onClick = {
                    onDismiss()
                    onGoToArtist()
                }
            )
            SongActionRow(
                icon = Icons.Rounded.Album,
                label = stringResource(R.string.action_go_to_album),
                testTag = "song_action_go_album",
                onClick = {
                    onDismiss()
                    onGoToAlbum()
                }
            )
            SongActionRow(
                icon = Icons.Rounded.Info,
                label = stringResource(R.string.action_song_info),
                testTag = "song_action_info",
                onClick = {
                    onDismiss()
                    onShowSongInfo()
                }
            )
            if (onEditTags != null) {
                SongActionRow(
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.action_edit_tags),
                    testTag = "song_action_edit_tags",
                    onClick = {
                        onDismiss()
                        onEditTags()
                    }
                )
            }
            if (onTrimRingtone != null) {
                SongActionRow(
                    icon = Icons.Rounded.ContentCut,
                    label = stringResource(R.string.action_trim_ringtone),
                    testTag = "song_action_trim_ringtone",
                    onClick = {
                        onDismiss()
                        onTrimRingtone()
                    }
                )
            }
            if (onMoveToPrivateVault != null) {
                SongActionRow(
                    icon = Icons.Rounded.Lock,
                    label = stringResource(R.string.action_move_to_vault),
                    testTag = "song_action_move_vault",
                    onClick = {
                        onDismiss()
                        onMoveToPrivateVault()
                    }
                )
            }
            SongActionRow(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.action_share),
                testTag = "song_action_share",
                onClick = {
                    onDismiss()
                    runCatching {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = track.mimeType.ifBlank { "audio/*" }
                            putExtra(Intent.EXTRA_STREAM, Uri.parse(track.uriString))
                            putExtra(Intent.EXTRA_SUBJECT, track.title)
                            putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artistName}")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, track.title))
                    }
                }
            )

            if (onRemoveFromPlaylist != null) {
                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = colors.divider.copy(alpha = 0.4f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                SongActionRow(
                    icon = Icons.Rounded.RemoveCircleOutline,
                    label = stringResource(R.string.action_remove_from_playlist),
                    tint = colors.error,
                    testTag = "song_action_remove_playlist",
                    onClick = {
                        onDismiss()
                        onRemoveFromPlaylist()
                    }
                )
            }

            SongActionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = stringResource(R.string.action_remove_from_library),
                tint = colors.error,
                testTag = "song_action_delete",
                onClick = {
                    onDismiss()
                    onRequestDeleteFromLibrary()
                }
            )
        }
    }
}

@Composable
private fun SongActionRow(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    tint: Color = VesperTheme.colors.textPrimary
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val editablePlaylists = remember(playlists) { playlists.filterNot { it.isSmart } }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg)
                .navigationBarsPadding()
                .testTag("add_to_playlist_sheet")
        ) {
            Text(
                text = stringResource(R.string.action_add_to_playlist),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accentContainer)
                    .clickable {
                        onDismiss()
                        onCreateNewPlaylist()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("add_to_playlist_new_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.action_new_playlist),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent
                )
            }

            if (editablePlaylists.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                editablePlaylists.forEach { playlist ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectPlaylist(playlist)
                                onDismiss()
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("pick_playlist_${playlist.id}")
                    ) {
                        PlaylistCollageArtwork(
                            coverPath = playlist.coverPath,
                            collagePaths = playlist.collageArtworkPaths,
                            contentDescription = playlist.name,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${playlist.trackCount} songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateEditPlaylistDialog(
    dialogTitle: String,
    initialName: String = "",
    initialDescription: String = "",
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit
) {
    val colors = VesperTheme.colors
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_description_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed, description.trim())
                    }
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("playlist_dialog_confirm")
            ) {
                Text(confirmLabel, color = colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun SongInfoDialog(
    track: Track,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    val rows = listOf(
        "Title" to track.title,
        "Artist" to track.artistName,
        "Album" to track.albumName,
        "Genre" to track.genreName,
        "Year" to if (track.year > 0) track.year.toString() else "—",
        "Duration" to formatTrackTime(track.durationMs),
        "Quality" to buildString {
            append(track.qualityBadge.name.replace('_', '-'))
            if (track.bitrateKbps > 0) append(" • ${track.bitrateKbps} kbps")
            if (track.sampleRateHz > 0) append(" • ${track.sampleRateHz / 1000.0} kHz")
        },
        "Format" to track.mimeType.ifBlank { "Audio" },
        "File Size" to LibraryLogic.formatFileSize(track.sizeBytes).ifBlank { "—" },
        "Plays" to track.playCount.toString(),
        "Folder" to LibraryLogic.treeBucketDisplayName(track.folderKey)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        title = {
            Text(
                text = stringResource(R.string.action_song_info),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .testTag("song_info_dialog")
            ) {
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done), color = colors.accent)
            }
        }
    )
}

@Composable
fun ConfirmDeleteTrackDialog(
    track: Track,
    onDismiss: () -> Unit,
    onConfirmRemoveFromLibrary: () -> Unit
) {
    val colors = VesperTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        title = {
            Text(
                text = stringResource(R.string.action_remove_from_library),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = "Remove \"${track.title}\" from Vesper's Library index? The original file on your device storage will not be deleted.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirmRemoveFromLibrary()
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_remove_track_button")
            ) {
                Text("Remove", color = colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}
