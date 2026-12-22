package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.playback.MediaKind
import com.example.playback.PlaylistItem
import com.example.playback.RepeatMode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

/**
 * Screen 8 — Queue / Playlist Panel:
 * - Adaptive: side panel on tablets & desktops (>= 720.dp), modal bottom sheet on phones
 * - Drag handle to reorder items live with smooth elevation & animated item swaps
 * - Swipe left to remove via Material 3 SwipeToDismissBox (+ single clean remove icon for mouse/a11y)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistBottomSheet(
    playlist: List<PlaylistItem>,
    currentIndex: Int,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onDismiss: () -> Unit,
    onPlayItem: (Int) -> Unit,
    onReorderItem: (from: Int, to: Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val colors = VesperTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.textMuted.copy(alpha = 0.4f))
            )
        }
    ) {
        PlaylistContent(
            playlist = playlist,
            currentIndex = currentIndex,
            isShuffleEnabled = isShuffleEnabled,
            repeatMode = repeatMode,
            showCloseButton = false,
            onClose = onDismiss,
            onPlayItem = { index ->
                onPlayItem(index)
                onDismiss()
            },
            onReorderItem = onReorderItem,
            onRemoveItem = onRemoveItem,
            onAddFiles = onAddFiles,
            onAddFolder = onAddFolder,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .navigationBarsPadding()
        )
    }
}

@Composable
fun PlaylistSidePanel(
    playlist: List<PlaylistItem>,
    currentIndex: Int,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isFullscreen: Boolean,
    onClose: () -> Unit,
    onPlayItem: (Int) -> Unit,
    onReorderItem: (from: Int, to: Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Surface(
        color = colors.panel,
        contentColor = colors.textPrimary,
        modifier = modifier
            .width(364.dp)
            .fillMaxHeight()
            .testTag("playlist_side_panel")
    ) {
        PlaylistContent(
            playlist = playlist,
            currentIndex = currentIndex,
            isShuffleEnabled = isShuffleEnabled,
            repeatMode = repeatMode,
            showCloseButton = true,
            onClose = onClose,
            onPlayItem = onPlayItem,
            onReorderItem = onReorderItem,
            onRemoveItem = onRemoveItem,
            onAddFiles = onAddFiles,
            onAddFolder = onAddFolder,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistContent(
    playlist: List<PlaylistItem>,
    currentIndex: Int,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onPlayItem: (Int) -> Unit,
    onReorderItem: (from: Int, to: Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val estimatedRowHeightPx = with(density) { 64.dp.toPx() }

    var draggedItemId by remember { mutableStateOf<String?>(null) }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val latestPlaylist by rememberUpdatedState(playlist)
    val latestOnReorder by rememberUpdatedState(onReorderItem)

    Column(
        modifier = modifier
            .padding(horizontal = spacing.lg, vertical = spacing.md)
            .testTag("playlist_content")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.playlist_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.playlist_count_format, playlist.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("playlist_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.shuffle_label),
                        tint = if (isShuffleEnabled) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("playlist_repeat_button")
                ) {
                    val repeatIcon = if (repeatMode == RepeatMode.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    val repeatCd = when (repeatMode) {
                        RepeatMode.OFF -> stringResource(R.string.repeat_off_label)
                        RepeatMode.ONE -> stringResource(R.string.repeat_one_label)
                        RepeatMode.ALL -> stringResource(R.string.repeat_all_label)
                    }
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = repeatCd,
                        tint = if (repeatMode != RepeatMode.OFF) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (showCloseButton) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("playlist_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_done),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.md))

        // Add files / Add folder tonal actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            FilledTonalButton(
                onClick = onAddFiles,
                shape = RoundedCornerShape(spacing.itemRadius),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.panelElevated,
                    contentColor = colors.textPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("playlist_add_files_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.playlist_add_files),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onAddFolder,
                shape = RoundedCornerShape(spacing.itemRadius),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.panelElevated,
                    contentColor = colors.textPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("playlist_add_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.playlist_add_folder),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (playlist.size > 1) {
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = stringResource(R.string.playlist_gesture_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }

        Spacer(modifier = Modifier.height(spacing.sm))

        // Queue list with drag-to-reorder & swipe-to-remove
        if (playlist.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.playlist_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                contentPadding = PaddingValues(bottom = spacing.md)
            ) {
                itemsIndexed(playlist, key = { _, item -> item.id }) { index, item ->
                    val isActive = index == currentIndex
                    val isDragging = draggedItemId == item.id
                    val dragScale by animateFloatAsState(
                        targetValue = if (isDragging) 1.02f else 1f,
                        animationSpec = tween(VesperMotion.FastDurationMs),
                        label = "playlist_drag_scale"
                    )
                    val dragElevation by animateDpAsState(
                        targetValue = if (isDragging) 12.dp else 0.dp,
                        animationSpec = tween(VesperMotion.FastDurationMs),
                        label = "playlist_drag_elevation"
                    )

                    val dismissState = rememberSwipeToDismissBoxState()
                    LaunchedEffect(dismissState.currentValue) {
                        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                            val currentIdx = latestPlaylist.indexOfFirst { it.id == item.id }
                            if (currentIdx >= 0) onRemoveItem(currentIdx)
                        }
                    }

                    val moveUpLabel = stringResource(R.string.cd_move_up)
                    val moveDownLabel = stringResource(R.string.cd_move_down)

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = !isDragging,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                scaleX = dragScale
                                scaleY = dragScale
                            }
                            .shadow(
                                elevation = dragElevation,
                                shape = RoundedCornerShape(spacing.itemRadius),
                                ambientColor = colors.glassShadow,
                                spotColor = colors.glassShadow
                            )
                            .semantics {
                                customActions = buildList {
                                    if (index > 0) {
                                        add(CustomAccessibilityAction(moveUpLabel) {
                                            latestOnReorder(index, index - 1)
                                            true
                                        })
                                    }
                                    if (index < playlist.lastIndex) {
                                        add(CustomAccessibilityAction(moveDownLabel) {
                                            latestOnReorder(index, index + 1)
                                            true
                                        })
                                    }
                                }
                            },
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(spacing.itemRadius))
                                    .background(colors.errorContainer)
                                    .padding(horizontal = spacing.lg),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = colors.error,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    ) {
                        PlaylistQueueRow(
                            item = item,
                            isActive = isActive,
                            isDragging = isDragging,
                            showDragHandle = playlist.size > 1,
                            onPlay = { onPlayItem(index) },
                            onRemove = {
                                val currentIdx = latestPlaylist.indexOfFirst { it.id == item.id }
                                if (currentIdx >= 0) onRemoveItem(currentIdx)
                            },
                            onDragStart = {
                                val currentIdx = latestPlaylist.indexOfFirst { it.id == item.id }
                                if (currentIdx >= 0) {
                                    draggedItemId = item.id
                                    draggedIndex = currentIdx
                                    dragOffsetY = 0f
                                }
                            },
                            onDragDelta = { deltaY ->
                                dragOffsetY += deltaY
                                val currentIdx = draggedIndex
                                if (currentIdx >= 0) {
                                    val visibleItems = listState.layoutInfo.visibleItemsInfo
                                    val rowH = visibleItems
                                        .firstOrNull { it.key == item.id }
                                        ?.size
                                        ?.toFloat()
                                        ?.coerceAtLeast(48f)
                                        ?: estimatedRowHeightPx
                                    val threshold = rowH * 0.65f
                                    if (dragOffsetY > threshold && currentIdx < latestPlaylist.lastIndex) {
                                        val nextIdx = currentIdx + 1
                                        latestOnReorder(currentIdx, nextIdx)
                                        draggedIndex = nextIdx
                                        dragOffsetY -= rowH
                                    } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                        val prevIdx = currentIdx - 1
                                        latestOnReorder(currentIdx, prevIdx)
                                        draggedIndex = prevIdx
                                        dragOffsetY += rowH
                                    }
                                }
                            },
                            onDragEnd = {
                                draggedItemId = null
                                draggedIndex = -1
                                dragOffsetY = 0f
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistQueueRow(
    item: PlaylistItem,
    isActive: Boolean,
    isDragging: Boolean,
    showDragHandle: Boolean,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    val rowBackground = when {
        item.isMissing -> colors.errorContainer
        isDragging -> colors.accentContainer
        isActive -> colors.accentContainer
        else -> colors.panelElevated
    }
    val dragCd = stringResource(R.string.cd_drag_to_reorder)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spacing.itemRadius))
            .background(rowBackground)
            .clickable(onClick = onPlay)
            .padding(start = if (showDragHandle) spacing.xs else spacing.md, end = spacing.xs, top = spacing.xs, bottom = spacing.xs)
            .testTag("playlist_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDragHandle) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .semantics(mergeDescendants = true) { contentDescription = dragCd }
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.y)
                            }
                        )
                    }
                    .testTag("playlist_drag_handle_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = null,
                    tint = if (isDragging) colors.accent else colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Icon(
            imageVector = when {
                item.isMissing -> Icons.Rounded.ErrorOutline
                isActive -> Icons.Rounded.PlayArrow
                item.mediaKind == MediaKind.AUDIO -> Icons.Rounded.MusicNote
                else -> Icons.Rounded.Movie
            },
            contentDescription = null,
            tint = when {
                item.isMissing -> colors.error
                isActive -> colors.accent
                else -> colors.textSecondary
            },
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(spacing.sm))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isActive) colors.onAccentContainer else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.isMissing) {
                Text(
                    text = stringResource(R.string.file_unavailable_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.error
                )
            } else if (isActive) {
                Text(
                    text = stringResource(R.string.playlist_now_playing),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent
                )
            }
        }

        IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag("playlist_remove_${item.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_remove_item),
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
