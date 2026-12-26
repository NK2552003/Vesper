package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.playback.LyricsEngine
import com.example.playback.PlaybackProgress
import com.example.playback.SongLyrics
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs

/**
 * Silky 60/120fps open, borderless synced lyrics view:
 * - Only recomposes when `activeIndex` actually changes (`distinctUntilChanged` over progressFlow)
 * - Constant text metrics (`fontSize` & `fontWeight` never mutate) so line switches cause ZERO
 *   text re-measurement or LazyColumn height jitter
 * - All active/inactive scale & opacity transitions run strictly on the GPU RenderThread inside
 *   `graphicsLayer { ... }` (zero per-frame recompositions and zero animated RenderEffect blur lag)
 * - Pixel-accurate smooth `animateScrollBy` glides the active lyric dead-center with easing
 * - Pure transparent `BlendMode.DstIn` edge feathering with zero dark overlay boxes
 */
@Composable
fun AppleMusicLyricsView(
    lyrics: SongLyrics?,
    progressFlow: StateFlow<PlaybackProgress>,
    onSeekToMs: (Long) -> Unit,
    onImportLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 23f,
    lyricsOffsetMs: Long = 0L,
    onAdjustLyricsOffset: ((Long) -> Unit)? = null,
    onResetLyricsOffset: (() -> Unit)? = null,
    onEditLyricsClick: (() -> Unit)? = null,
    onShareLyricCardClick: ((String?) -> Unit)? = null,
    isLockScreenLyricsEnabled: Boolean = false,
    onToggleLockScreenLyrics: (() -> Unit)? = null,
    onPreviewLockScreenLyrics: (() -> Unit)? = null,
    showBottomActions: Boolean = true
) {
    val colors = VesperTheme.colors

    if (lyrics == null || lyrics.lines.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .testTag("lyrics_empty_state"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.lyrics_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.lyrics_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (showBottomActions) {
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onImportLyrics,
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accentContainer,
                        contentColor = colors.onAccentContainer,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_import_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.lyrics_import_action),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    if (onEditLyricsClick != null) {
                        Surface(
                            onClick = onEditLyricsClick,
                            shape = RoundedCornerShape(999.dp),
                            color = colors.panelElevated,
                            contentColor = colors.textPrimary,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lyrics_write_empty_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.lyrics_edit_action),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Recompose ONLY when activeIndex changes — zero churn on 100ms progress ticks!
    val activeIndexFlow = remember(lyrics, progressFlow, lyricsOffsetMs) {
        progressFlow
            .map { progress ->
                if (lyrics.isSynced) {
                    LyricsEngine.findActiveLineIndex(
                        lyrics.lines,
                        (progress.positionMs + lyricsOffsetMs).coerceAtLeast(0L)
                    )
                } else {
                    -1
                }
            }
            .distinctUntilChanged()
    }
    val initialActiveIndex = remember(lyrics, lyricsOffsetMs) {
        if (lyrics.isSynced) {
            LyricsEngine.findActiveLineIndex(
                lyrics.lines,
                (progressFlow.value.positionMs + lyricsOffsetMs).coerceAtLeast(0L)
            )
        } else {
            -1
        }
    }
    val activeIndex by activeIndexFlow.collectAsStateWithLifecycle(initialValue = initialActiveIndex)

    val listState = rememberLazyListState()
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    var lastUserDragEndMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isUserDragging) {
        if (!isUserDragging) {
            lastUserDragEndMs = System.currentTimeMillis()
        }
    }

    // Smooth pixel-accurate glide to center the active lyric without fighting user manual scroll
    LaunchedEffect(activeIndex) {
        if (!lyrics.isSynced || activeIndex < 0) return@LaunchedEffect
        if (isUserDragging) return@LaunchedEffect
        if (System.currentTimeMillis() - lastUserDragEndMs < 1_800L && listState.isScrollInProgress) {
            return@LaunchedEffect
        }
        runCatching {
            val layoutInfo = listState.layoutInfo
            val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == activeIndex }
            if (targetItem != null && layoutInfo.viewportEndOffset > layoutInfo.viewportStartOffset) {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                val itemCenter = targetItem.offset + (targetItem.size / 2f)
                val delta = itemCenter - viewportCenter
                if (abs(delta) > 2f) {
                    listState.animateScrollBy(
                        value = delta,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
            } else {
                listState.animateScrollToItem(index = activeIndex, scrollOffset = 0)
            }
        }
    }

    val clampedFontSize = fontSizeSp.coerceIn(18f, 30f)
    val baseLyricStyle = MaterialTheme.typography.headlineSmall
    val constantLyricStyle = remember(baseLyricStyle, clampedFontSize) {
        baseLyricStyle.copy(
            fontSize = clampedFontSize.sp,
            lineHeight = (clampedFontSize * 1.35f).sp,
            fontWeight = FontWeight.Bold
        )
    }
    val edgeFadeBrush = remember {
        Brush.verticalGradient(
            0.00f to Color.Transparent,
            0.18f to Color.Black,
            0.82f to Color.Black,
            1.00f to Color.Transparent
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("lyrics_synced_view")
    ) {
        val centerTopPadding = (maxHeight * 0.36f).coerceIn(56.dp, 220.dp)
        val centerBottomPadding = (maxHeight * 0.42f).coerceIn(72.dp, 260.dp)

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = centerTopPadding,
                bottom = centerBottomPadding,
                start = 10.dp,
                end = 10.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                // Pure transparent edge feathering (zero dark bands or box borders)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = edgeFadeBrush,
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            itemsIndexed(
                items = lyrics.lines,
                key = { idx, line -> "${idx}_${line.timeMs}" },
                contentType = { _, _ -> "lyric_line" }
            ) { idx, line ->
                val isActive = lyrics.isSynced && idx == activeIndex
                val isPast = lyrics.isSynced && activeIndex >= 0 && idx < activeIndex
                val distance = if (lyrics.isSynced && activeIndex >= 0) abs(idx - activeIndex) else 0

                LyricLineRow(
                    text = line.text,
                    textColor = colors.textPrimary,
                    textStyle = constantLyricStyle,
                    isSynced = lyrics.isSynced,
                    isActive = isActive,
                    isPast = isPast,
                    distance = distance,
                    onClick = {
                        lastUserDragEndMs = 0L
                        onSeekToMs(line.timeMs)
                    }
                )
            }
        }

        // Unobtrusive borderless utility controls tucked quietly along the bottom edge
        if (showBottomActions) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                if (lyrics.isSynced && onAdjustLyricsOffset != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onAdjustLyricsOffset(-250L) },
                            modifier = Modifier.testTag("lyrics_offset_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_lyrics_offset_earlier),
                                tint = colors.textMuted.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (lyricsOffsetMs != 0L && onResetLyricsOffset != null) {
                            Surface(
                                onClick = onResetLyricsOffset,
                                shape = RoundedCornerShape(999.dp),
                                color = colors.panelElevated,
                                contentColor = colors.accent,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lyrics_offset_reset")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    val sign = if (lyricsOffsetMs > 0L) "+" else ""
                                    Text(
                                        text = "${sign}${String.format(java.util.Locale.US, "%.2fs", lyricsOffsetMs / 1000f)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onAdjustLyricsOffset(250L) },
                            modifier = Modifier.testTag("lyrics_offset_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_lyrics_offset_later),
                                tint = colors.textMuted.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onShareLyricCardClick != null) {
                        IconButton(
                            onClick = {
                                val currentLine = lyrics.lines.getOrNull(activeIndex)?.text
                                onShareLyricCardClick(currentLine)
                            },
                            modifier = Modifier.testTag("lyrics_share_card_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = stringResource(R.string.cd_share_lyric_card),
                                tint = colors.textMuted.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onEditLyricsClick != null) {
                        IconButton(
                            onClick = onEditLyricsClick,
                            modifier = Modifier.testTag("lyrics_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_lyrics),
                                tint = colors.textMuted.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onToggleLockScreenLyrics != null) {
                        IconButton(
                            onClick = onToggleLockScreenLyrics,
                            modifier = Modifier.testTag("lyrics_lock_screen_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isLockScreenLyricsEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = stringResource(R.string.cd_toggle_lock_screen_lyrics),
                                tint = if (isLockScreenLyricsEnabled) colors.accent else colors.textMuted.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onPreviewLockScreenLyrics != null) {
                        IconButton(
                            onClick = onPreviewLockScreenLyrics,
                            modifier = Modifier.testTag("lyrics_lock_screen_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = stringResource(R.string.cd_preview_lock_screen_lyrics),
                                tint = colors.textMuted.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onImportLyrics,
                        modifier = Modifier.testTag("lyrics_replace_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = stringResource(R.string.lyrics_import_short),
                            tint = colors.textMuted.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricLineRow(
    text: String,
    textColor: Color,
    textStyle: TextStyle,
    isSynced: Boolean,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    onClick: () -> Unit
) {
    val targetAlpha = when {
        !isSynced -> 0.88f
        isActive -> 1.0f
        distance == 1 -> if (isPast) 0.34f else 0.50f
        distance == 2 -> if (isPast) 0.22f else 0.32f
        else -> if (isPast) 0.15f else 0.22f
    }
    val targetScale = when {
        !isSynced -> 1.0f
        isActive -> 1.06f
        distance == 1 -> 0.93f
        else -> 0.89f
    }

    // Keep State objects unread during composition; read strictly in graphicsLayer (GPU phase = 0 recompositions!)
    val animatedAlpha: State<Float> = animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "lyric_alpha"
    )
    val animatedScale: State<Float> = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "lyric_scale"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = textStyle,
        color = textColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                enabled = isSynced,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .graphicsLayer {
                val scale = animatedScale.value
                alpha = animatedAlpha.value
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
    )
}
