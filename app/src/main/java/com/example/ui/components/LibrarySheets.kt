package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibrarySortOrder
import com.example.playback.MediaKind
import com.example.playback.formatTimecode
import com.example.ui.theme.VesperTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySortSheet(
    currentSort: LibrarySortOrder,
    onSelectSort: (LibrarySortOrder) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Text(
                text = stringResource(R.string.library_sort_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(spacing.xs))

            val options = listOf(
                LibrarySortOrder.NAME_ASC to stringResource(R.string.sort_name_asc),
                LibrarySortOrder.NAME_DESC to stringResource(R.string.sort_name_desc),
                LibrarySortOrder.DATE_NEWEST to stringResource(R.string.sort_date_newest),
                LibrarySortOrder.DURATION_DESC to stringResource(R.string.sort_duration_desc),
                LibrarySortOrder.SIZE_DESC to stringResource(R.string.sort_size_desc),
                LibrarySortOrder.PLAY_COUNT_DESC to stringResource(R.string.sort_play_count_desc)
            )

            options.forEach { (order, label) ->
                val selected = currentSort == order
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(spacing.itemRadius))
                        .background(if (selected) colors.accentContainer else colors.panelElevated)
                        .clickable(role = Role.RadioButton) { onSelectSort(order) }
                        .padding(horizontal = spacing.md, vertical = 14.dp)
                        .testTag("library_sort_${order.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selected) colors.onAccentContainer else colors.textPrimary
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryFoldersSheet(
    folders: List<LibraryFolderEntity>,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = stringResource(R.string.library_folders_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )

            Button(
                onClick = onAddFolder,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("library_sheet_add_folder")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.library_add_folder),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (folders.isEmpty()) {
                Text(
                    text = stringResource(R.string.library_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = spacing.sm)
                )
            } else {
                folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(spacing.itemRadius))
                            .background(colors.panelElevated)
                            .padding(start = spacing.md, end = spacing.xs, top = spacing.sm, bottom = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(spacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.playlist_count_format, folder.itemCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(onClick = { onRemoveFolder(folder.treeUriString) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_remove_item),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryItemActionSheet(
    item: LibraryMediaEntity,
    onPlay: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowDetails: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(spacing.xs))

            ActionSheetRow(
                icon = Icons.Rounded.PlayArrow,
                label = stringResource(R.string.library_action_play),
                tint = colors.accent,
                testTag = "library_context_play",
                onClick = onPlay
            )
            if (onPlayNext != null) {
                ActionSheetRow(
                    icon = Icons.Rounded.QueuePlayNext,
                    label = stringResource(R.string.library_action_play_next),
                    tint = colors.textPrimary,
                    testTag = "library_context_play_next",
                    onClick = onPlayNext
                )
            }
            ActionSheetRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = stringResource(R.string.library_action_add_playlist),
                tint = colors.textPrimary,
                testTag = "library_context_add_playlist",
                onClick = onAddToPlaylist
            )
            if (onToggleFavorite != null) {
                ActionSheetRow(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = stringResource(if (isFavorite) R.string.action_unlove else R.string.action_love),
                    tint = if (isFavorite) Color(0xFFE5486A) else colors.textPrimary,
                    testTag = "library_context_favorite",
                    onClick = onToggleFavorite
                )
            }
            if (onShare != null) {
                ActionSheetRow(
                    icon = Icons.Rounded.Share,
                    label = stringResource(R.string.library_action_share),
                    tint = colors.textPrimary,
                    testTag = "library_context_share",
                    onClick = onShare
                )
            }
            ActionSheetRow(
                icon = Icons.Rounded.Info,
                label = stringResource(R.string.library_action_details),
                tint = colors.textPrimary,
                testTag = "library_context_details",
                onClick = onShowDetails
            )
            ActionSheetRow(
                icon = Icons.Rounded.DeleteOutline,
                label = stringResource(R.string.library_action_delete),
                tint = colors.error,
                testTag = "library_context_delete",
                onClick = onRequestDelete
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryMediaDetailsSheet(
    item: LibraryMediaEntity,
    folderName: String?,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isAudio = item.mediaKind == MediaKind.AUDIO.name
    val resolutionTier = LibraryLogic.classifyVideoResolution(item.width, item.height)
    val resolutionText = if (item.width > 0 && item.height > 0) {
        val tierSuffix = resolutionTier?.let { " ($it)" } ?: ""
        "${item.width} × ${item.height}$tierSuffix"
    } else {
        "—"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.lg)
                .navigationBarsPadding()
                .testTag("library_details_sheet"),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = stringResource(R.string.library_details_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(spacing.itemRadius))
                    .background(colors.panelElevated)
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailRow(
                    label = stringResource(R.string.library_details_type),
                    value = stringResource(if (isAudio) R.string.library_filter_audio else R.string.library_filter_video)
                )
                if (!isAudio) {
                    DetailRow(
                        label = stringResource(R.string.library_details_resolution),
                        value = resolutionText
                    )
                }
                DetailRow(
                    label = stringResource(R.string.library_details_duration),
                    value = if (item.durationMs > 0L) formatTimecode(item.durationMs) else "—"
                )
                DetailRow(
                    label = stringResource(R.string.library_details_size),
                    value = LibraryLogic.formatFileSize(item.sizeBytes).ifBlank { "—" }
                )
                DetailRow(
                    label = stringResource(R.string.library_details_modified),
                    value = LibraryLogic.formatModifiedDate(item.dateModifiedMs)
                )
                if (!folderName.isNullOrBlank()) {
                    DetailRow(
                        label = stringResource(R.string.library_details_folder),
                        value = folderName
                    )
                }
            }
        }
    }
}

@Composable
fun LibraryDeleteDialog(
    item: LibraryMediaEntity,
    onRemoveFromIndex: () -> Unit,
    onDeleteFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.panel,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(text = stringResource(R.string.library_delete_title)) },
        text = { Text(text = stringResource(R.string.library_delete_body, item.title)) },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onRemoveFromIndex,
                    modifier = Modifier.testTag("library_delete_index_confirm")
                ) {
                    Text(
                        text = stringResource(R.string.library_delete_index_only),
                        color = colors.accent
                    )
                }
                TextButton(
                    onClick = onDeleteFile,
                    modifier = Modifier.testTag("library_delete_file_confirm")
                ) {
                    Text(
                        text = stringResource(R.string.library_delete_from_device),
                        color = colors.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = colors.textSecondary
                )
            }
        }
    )
}

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(spacing.itemRadius))
            .background(colors.panelElevated)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = spacing.md, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (tint == colors.error) colors.error else colors.textPrimary
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    val colors = VesperTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SheetDragHandle() {
    val colors = VesperTheme.colors
    Box(
        modifier = Modifier
            .padding(vertical = 12.dp)
            .size(width = 36.dp, height = 4.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(colors.textMuted.copy(alpha = 0.4f))
    )
}
