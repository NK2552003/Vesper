package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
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
import kotlin.math.abs

/**
 * Open, borderless Apple Music-style synced lyrics view:
 * - Zero box/frame feeling and zero dark top/bottom gradient overlays
 * - Pure transparent alpha-feathering at viewport edges via BlendMode.DstIn so text melts
 *   directly into the live ambient artwork canvas
 * - Active lyric line stays smoothly centered both horizontally and vertically
 * - Subtle optical depth blur and gentle luminance recession on surrounding lines
 * - Tap any synced line to seek directly to that lyric timestamp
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

    // With top contentPadding ≈ 36% of viewport height, scrolling item `activeIndex` to offset 0
    // places the active lyric cleanly in the optical vertical center for first, middle, and last lines.
    LaunchedEffect(activeIndex) {
        if (lyrics.isSynced && activeIndex >= 0) {
            runCatching {
                listState.animateScrollToItem(index = activeIndex, scrollOffset = 0)
            }
        }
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
                start = 8.dp,
                end = 8.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier
                .fillMaxSize()
                // Pure transparent edge feathering (no dark overlay bands or box borders)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.18f to Color.Black,
                            0.82f to Color.Black,
                            1.00f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            itemsIndexed(
                items = lyrics.lines,
                key = { idx, line -> "${idx}_${line.timeMs}" }
            ) { idx, line ->
                val isActive = lyrics.isSynced && idx == activeIndex
                val isPast = lyrics.isSynced && activeIndex >= 0 && idx < activeIndex
                val distance = if (lyrics.isSynced && activeIndex >= 0) abs(idx - activeIndex) else 0

                val targetAlpha = when {
                    !lyrics.isSynced -> 0.88f
                    isActive -> 1f
                    distance == 1 -> if (isPast) 0.42f else 0.56f
                    else -> if (isPast) 0.24f else 0.34f
                }
                val targetScale = if (isActive) 1.055f else 0.94f
                val targetBlurDp = when {
                    !lyrics.isSynced || isActive -> 0f
                    distance == 1 -> 0.6f
                    distance == 2 -> 1.4f
                    else -> 2.2f
                }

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
                val animatedBlur by animateFloatAsState(
                    targetValue = targetBlurDp,
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "lyric_blur"
                )

                Text(
                    text = line.text,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = if (isActive) 25.sp else 21.sp,
                        lineHeight = 33.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isActive) colors.textPrimary else colors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = lyrics.isSynced) {
                            onSeekToMs(line.timeMs)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .then(
                            if (animatedBlur > 0.1f) {
                                Modifier.blur(
                                    radius = animatedBlur.dp,
                                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                                )
                            } else {
                                Modifier
                            }
                        )
                        .alpha(animatedAlpha)
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                )
            }
        }

        // Unobtrusive borderless .lrc replace action tucked quietly at bottom-end (zero top bar/box)
        IconButton(
            onClick = onImportLyrics,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .testTag("lyrics_replace_button")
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
