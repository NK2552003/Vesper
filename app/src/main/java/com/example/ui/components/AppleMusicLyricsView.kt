package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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

/**
 * Apple Music-style synced lyrics view:
 * - Highlights active line with smooth spring scale & full crisp luminance
 * - Dims past and upcoming lines gently so focus stays on the current lyric
 * - Automatically scrolls smoothly to keep the active lyric centered
 * - Tap any synced line to seek directly to that lyric timestamp
 * - Offers one-tap `.lrc` import when no embedded or sidecar lyrics were auto-detected
 */
@Composable
fun AppleMusicLyricsView(
    lyrics: SongLyrics?,
    progressFlow: StateFlow<PlaybackProgress>,
    onSeekToMs: (Long) -> Unit,
    onImportLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val progress by progressFlow.collectAsStateWithLifecycle()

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
            Spacer(modifier = Modifier.height(20.dp))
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
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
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
        }
        return
    }

    val activeIndex = if (lyrics.isSynced) {
        LyricsEngine.findActiveLineIndex(lyrics.lines, progress.positionMs)
    } else {
        -1
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (lyrics.isSynced && activeIndex >= 0) {
            val targetIdx = (activeIndex - 1).coerceAtLeast(0)
            runCatching {
                listState.animateScrollToItem(index = targetIdx)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("lyrics_synced_view")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = colors.panelElevated.copy(alpha = 0.65f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (lyrics.isSynced) {
                        "${lyrics.sourceLabel} • ${stringResource(R.string.lyrics_synced_badge)}"
                    } else {
                        lyrics.sourceLabel
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Surface(
                onClick = onImportLyrics,
                color = Color.Transparent,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lyrics_replace_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.lyrics_import_short),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 36.dp, bottom = 72.dp, start = 6.dp, end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            itemsIndexed(
                items = lyrics.lines,
                key = { idx, line -> "${idx}_${line.timeMs}" }
            ) { idx, line ->
                val isActive = lyrics.isSynced && idx == activeIndex
                val isPast = lyrics.isSynced && activeIndex >= 0 && idx < activeIndex

                val targetAlpha = when {
                    !lyrics.isSynced -> 0.88f
                    isActive -> 1f
                    isPast -> 0.34f
                    else -> 0.46f
                }
                val targetScale = if (isActive) 1.045f else 0.97f

                val animatedAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "lyric_alpha"
                )
                val animatedScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "lyric_scale"
                )

                Text(
                    text = line.text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = if (isActive) 24.sp else 21.sp,
                        lineHeight = 32.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isActive) colors.textPrimary else colors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = lyrics.isSynced) {
                            onSeekToMs(line.timeMs)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .alpha(animatedAlpha)
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                )
            }
        }
    }
}
