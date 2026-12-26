package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MusicStatsSummary
import com.example.data.PrivateVaultSecurity
import com.example.data.Track
import com.example.data.TrackDuplicateGroup
import com.example.playback.VesperShareCardGenerator
import com.example.ui.components.SheetDragHandle
import com.example.ui.components.VesperBottomFloatingBar
import com.example.ui.components.VesperFilterPill
import com.example.ui.components.VesperFloatingCapsuleBar
import com.example.ui.components.VesperFloatingCircleButton
import com.example.ui.components.VesperTopTitleHeader
import com.example.ui.components.rememberFloatingChromeVisible
import com.example.ui.components.vesperShellBottomOffset
import com.example.ui.theme.VesperTheme
import java.util.Calendar
import java.util.Locale

private enum class StatsPeriod {
    TODAY,
    WEEK,
    MONTH,
    ALL
}

/**
 * Phase 5 — Listening Stats & Shareable Yearly Recap screen (100% private on-device).
 */
@Composable
fun ListeningStatsScreen(
    stats: MusicStatsSummary,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current
    var period by remember { mutableStateOf(StatsPeriod.MONTH) }
    val yearLabel = remember { Calendar.getInstance().get(Calendar.YEAR).toString() }

    BackHandler(onBack = onBack)

    val displayedDurationMs = when (period) {
        StatsPeriod.TODAY -> stats.todayListenedMs
        StatsPeriod.WEEK -> stats.weekListenedMs
        StatsPeriod.MONTH -> stats.monthListenedMs
        StatsPeriod.ALL -> stats.totalListenedMs
    }

    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("listening_stats_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(
                start = spacing.screenMargin,
                end = spacing.screenMargin,
                top = 0.dp,
                bottom = navBottom + shellOffset + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                VesperTopTitleHeader(
                    title = stringResource(R.string.stats_title),
                    subtitle = stringResource(R.string.stats_subtitle),
                    maxWidth = 820.dp,
                    horizontalPadding = 0.dp
                )
            }

            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatsMetricCard(
                            label = stringResource(R.string.stats_total_time_label),
                            value = formatListeningHours(displayedDurationMs),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_metric_time")
                        )
                        StatsMetricCard(
                            label = stringResource(R.string.stats_plays_label),
                            value = stats.totalPlays.toString(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_metric_plays")
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatsMetricCard(
                            label = stringResource(R.string.stats_streak_label),
                            value = "${stats.currentStreakDays}d",
                            highlight = stats.currentStreakDays > 0,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_metric_streak")
                        )
                        StatsMetricCard(
                            label = stringResource(R.string.stats_best_streak_label),
                            value = "${stats.longestStreakDays}d",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stats_metric_best_streak")
                        )
                    }

                    Button(
                        onClick = {
                            VesperShareCardGenerator.shareYearlyRecapCard(
                                context = context,
                                stats = stats,
                                yearLabel = yearLabel,
                                accentArgb = colors.accent.toArgb(),
                                backgroundArgb = colors.background.toArgb()
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("stats_share_recap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.stats_share_recap)} ($yearLabel)",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (stats.totalPlays == 0 && stats.topTracks.isEmpty()) {
                item(key = "empty") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                            .testTag("stats_empty_state")
                    ) {
                        Text(
                            text = stringResource(R.string.stats_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.stats_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            if (stats.topTracks.isNotEmpty()) {
                item(key = "top_songs_title") {
                    Text(
                        text = stringResource(R.string.stats_top_songs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                val maxTrackPlays = (stats.topTracks.firstOrNull()?.second ?: 1).coerceAtLeast(1)
                itemsIndexed(stats.topTracks.take(8), key = { idx, p -> "ts_${p.first.id}_$idx" }) { idx, (track, plays) ->
                    StatsRankedRow(
                        rank = idx + 1,
                        title = track.title,
                        subtitle = track.artistName,
                        countLabel = "$plays plays",
                        fraction = plays.toFloat() / maxTrackPlays.toFloat(),
                        onClick = { onPlayTrack(track) },
                        testTag = "stats_top_track_$idx"
                    )
                }
            }

            if (stats.topArtists.isNotEmpty()) {
                item(key = "top_artists_title") {
                    Text(
                        text = stringResource(R.string.stats_top_artists),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                val maxArtistPlays = (stats.topArtists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
                itemsIndexed(stats.topArtists.take(6), key = { idx, p -> "ta_${p.first.id}_$idx" }) { idx, (artist, plays) ->
                    StatsRankedRow(
                        rank = idx + 1,
                        title = artist.name,
                        subtitle = "${artist.trackCount} tracks",
                        countLabel = "$plays plays",
                        fraction = plays.toFloat() / maxArtistPlays.toFloat(),
                        onClick = { onOpenArtist(artist.id) },
                        testTag = "stats_top_artist_$idx"
                    )
                }
            }

            if (stats.topAlbums.isNotEmpty()) {
                item(key = "top_albums_title") {
                    Text(
                        text = stringResource(R.string.stats_top_albums),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                val maxAlbumPlays = (stats.topAlbums.firstOrNull()?.second ?: 1).coerceAtLeast(1)
                itemsIndexed(stats.topAlbums.take(6), key = { idx, p -> "tal_${p.first.id}_$idx" }) { idx, (album, plays) ->
                    StatsRankedRow(
                        rank = idx + 1,
                        title = album.title,
                        subtitle = album.artistName,
                        countLabel = "$plays plays",
                        fraction = plays.toFloat() / maxAlbumPlays.toFloat(),
                        onClick = { onOpenAlbum(album.id) },
                        testTag = "stats_top_album_$idx"
                    )
                }
            }

            if (stats.topGenres.isNotEmpty()) {
                item(key = "top_genres_title") {
                    Text(
                        text = stringResource(R.string.stats_top_genres),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                val maxGenrePlays = (stats.topGenres.firstOrNull()?.second ?: 1).coerceAtLeast(1)
                itemsIndexed(stats.topGenres.take(6), key = { idx, p -> "tg_${p.first}_$idx" }) { idx, (genre, plays) ->
                    StatsRankedRow(
                        rank = idx + 1,
                        title = genre,
                        subtitle = "",
                        countLabel = "$plays plays",
                        fraction = plays.toFloat() / maxGenrePlays.toFloat(),
                        onClick = null,
                        testTag = "stats_top_genre_$idx"
                    )
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "stats_back_button",
            trailing = {
                VesperFloatingCapsuleBar {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp)
                            .testTag("stats_period_row")
                    ) {
                        val options = listOf(
                            StatsPeriod.TODAY to stringResource(R.string.stats_period_today),
                            StatsPeriod.WEEK to stringResource(R.string.stats_period_week),
                            StatsPeriod.MONTH to stringResource(R.string.stats_period_month),
                            StatsPeriod.ALL to stringResource(R.string.stats_period_all)
                        )
                        options.forEach { (tab, label) ->
                            VesperFilterPill(
                                label = label,
                                selected = period == tab,
                                onClick = { period = tab },
                                testTag = "stats_period_${tab.name.lowercase()}",
                                unselectedContainerColor = colors.panelElevated.copy(alpha = 0.5f),
                                showUnselectedBorder = false
                            )
                        }
                    }
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun StatsMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val colors = VesperTheme.colors
    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (highlight) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) colors.accent else colors.textPrimary
            )
        }
    }
}

@Composable
private fun StatsRankedRow(
    rank: Int,
    title: String,
    subtitle: String,
    countLabel: String,
    fraction: Float,
    onClick: (() -> Unit)?,
    testTag: String
) {
    val colors = VesperTheme.colors
    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0.05f, 1f) },
                color = colors.accent,
                trackColor = colors.panelElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

private fun formatListeningHours(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalMinutes = safe / 60_000L
    val hours = totalMinutes / 60L
    val remMins = totalMinutes % 60L
    return when {
        hours >= 1L -> String.format(Locale.US, "%dh %dm", hours, remMins)
        totalMinutes >= 1L -> "${totalMinutes}m"
        else -> "${safe / 1_000L}s"
    }
}

/**
 * Phase 5 — Duplicate Audio Finder screen with explicit confirmation before removing duplicates.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicateFinderScreen(
    duplicateGroups: List<TrackDuplicateGroup>,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onRemoveDuplicateUris: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    var pendingRemovalUris by remember { mutableStateOf<List<String>?>(null) }
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)

    BackHandler(onBack = onBack)

    val allDuplicateUris = remember(duplicateGroups) {
        duplicateGroups.flatMap { it.tracks.drop(1) }.map { it.uriString }
    }
    val totalReclaimable = remember(duplicateGroups) {
        duplicateGroups.sumOf { it.reclaimableBytes }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("duplicate_finder_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(
                start = spacing.screenMargin,
                end = spacing.screenMargin,
                top = 0.dp,
                bottom = navBottom + shellOffset + 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                VesperTopTitleHeader(
                    title = stringResource(R.string.duplicates_title),
                    subtitle = stringResource(R.string.duplicates_subtitle),
                    maxWidth = 820.dp,
                    horizontalPadding = 0.dp
                )
            }

            if (duplicateGroups.isEmpty()) {
                item(key = "empty") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                            .testTag("duplicates_empty_state")
                    ) {
                        Text(
                            text = stringResource(R.string.duplicates_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.duplicates_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                item(key = "summary") {
                    Surface(
                        color = colors.panel,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${duplicateGroups.size} group(s) • ${allDuplicateUris.size} extra copy(s)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Reclaimable: ${formatStorageSize(totalReclaimable)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accent
                                )
                            }
                            Button(
                                onClick = { pendingRemovalUris = allDuplicateUris },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                ),
                                modifier = Modifier.testTag("duplicates_clean_all_button")
                            ) {
                                Text(stringResource(R.string.duplicates_remove_action))
                            }
                        }
                    }
                }

                items(duplicateGroups, key = { it.signature }) { group ->
                    Surface(
                        color = colors.panel,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("duplicate_group_${group.signature}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = group.displayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        pendingRemovalUris = group.tracks.drop(1).map { it.uriString }
                                    },
                                    modifier = Modifier.testTag("duplicate_group_clean_${group.signature}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.duplicates_keep_best), color = colors.accent)
                                }
                            }
                            group.tracks.forEachIndexed { idx, track ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (idx == 0) "KEEP • ${track.folderKey.substringAfterLast('/')}" else "EXTRA • ${track.folderKey.substringAfterLast('/')}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (idx == 0) colors.accent else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${track.bitrateKbps} kbps • ${formatStorageSize(track.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "duplicates_back_button",
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        pendingRemovalUris?.let { urisToRemove ->
            val confirmSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { pendingRemovalUris = null },
                sheetState = confirmSheetState,
                containerColor = colors.panel,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                dragHandle = { SheetDragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg)
                        .padding(bottom = spacing.xl)
                        .testTag("duplicates_confirm_dialog"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.duplicates_confirm_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.duplicates_confirm_body, urisToRemove.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = { pendingRemovalUris = null },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                        }
                        Button(
                            onClick = {
                                onRemoveDuplicateUris(urisToRemove)
                                pendingRemovalUris = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("duplicates_confirm_remove")
                        ) {
                            Text(stringResource(R.string.duplicates_remove_action))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Phase 5 — PIN-protected Private Vault screen hiding sensitive tracks from main Library, Home, and Search.
 */
@Composable
fun PrivateVaultScreen(
    hasPinConfigured: Boolean,
    isUnlocked: Boolean,
    privateTracks: List<Track>,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onCreatePin: (String) -> Boolean,
    onUnlockWithPin: (String) -> Boolean,
    onLockVault: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRestoreTrack: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val isImeVisible = imeBottom > navBottom + 24.dp
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val floatingBarExtra = if (isImeVisible) {
        (imeBottom - navBottom).coerceAtLeast(0.dp)
    } else {
        shellOffset
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("private_vault_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = spacing.screenMargin)
        ) {
            VesperTopTitleHeader(
                title = stringResource(R.string.vault_title),
                subtitle = stringResource(R.string.vault_subtitle),
                maxWidth = 760.dp,
                horizontalPadding = 0.dp
            )

            if (!isUnlocked) {
                Surface(
                    color = colors.panel,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .testTag("vault_pin_gate")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (hasPinConfigured) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (hasPinConfigured) {
                                stringResource(R.string.vault_enter_pin_title)
                            } else {
                                stringResource(R.string.vault_create_pin_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { next ->
                                if (next.length <= 6 && next.all { it.isDigit() }) {
                                    pinInput = next
                                    errorMessage = null
                                }
                            },
                            label = { Text(stringResource(R.string.vault_pin_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_pin_input")
                        )
                        errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("vault_pin_error")
                            )
                        }
                        val invalidPinMsg = stringResource(R.string.vault_invalid_pin)
                        val formatErrorMsg = stringResource(R.string.vault_pin_format_error)
                        Button(
                            onClick = {
                                if (!PrivateVaultSecurity.isValidPinFormat(pinInput)) {
                                    errorMessage = formatErrorMsg
                                } else if (!hasPinConfigured) {
                                    if (onCreatePin(pinInput)) {
                                        pinInput = ""
                                    } else {
                                        errorMessage = formatErrorMsg
                                    }
                                } else {
                                    if (onUnlockWithPin(pinInput)) {
                                        pinInput = ""
                                    } else {
                                        errorMessage = invalidPinMsg
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("vault_pin_submit")
                        ) {
                            Text(
                                text = if (hasPinConfigured) {
                                    stringResource(R.string.vault_unlock_button)
                                } else {
                                    stringResource(R.string.vault_save_pin_button)
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else if (privateTracks.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp)
                        .testTag("vault_empty_state")
                ) {
                    Text(
                        text = stringResource(R.string.vault_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.vault_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = navBottom + shellOffset + 88.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_track_list")
                ) {
                    items(privateTracks, key = { it.id }) { track ->
                        Surface(
                            color = colors.panel,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onPlayTrack(track) }
                                .testTag("vault_track_${track.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artistName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRestoreTrack(track) },
                                    modifier = Modifier.testTag("vault_restore_${track.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restore,
                                        contentDescription = stringResource(R.string.vault_restore_track),
                                        tint = colors.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        VesperBottomFloatingBar(
            visible = if (isUnlocked) chromeVisible else true,
            bottomExtraPadding = floatingBarExtra,
            onBack = onBack,
            backTestTag = "vault_back_button",
            trailing = if (isUnlocked && hasPinConfigured) {
                {
                    VesperFloatingCircleButton(
                        icon = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.vault_lock_button),
                        tint = colors.accent,
                        onClick = onLockVault,
                        testTag = "vault_lock_button"
                    )
                }
            } else {
                null
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
