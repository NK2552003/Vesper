package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudiobookBookmarkEntity
import com.example.data.MoreContentRepository
import com.example.data.PodcastEpisodeEntity
import com.example.data.PodcastShowEntity
import com.example.data.RadioStationEntity
import com.example.data.Track
import com.example.ui.components.MusicArtworkBox
import com.example.ui.components.SheetDragHandle
import com.example.ui.components.VesperBottomFloatingBar
import com.example.ui.components.VesperBottomSheetActionRow
import com.example.ui.components.VesperEmptyStateView
import com.example.ui.components.VesperFloatingCapsuleBar
import com.example.ui.components.VesperFloatingCapsuleIconButton
import com.example.ui.components.VesperFloatingCircleButton
import com.example.ui.components.VesperTopTitleHeader
import com.example.ui.components.formatTrackTime
import com.example.ui.components.rememberFloatingChromeVisible
import com.example.ui.components.vesperShellBottomOffset
import com.example.ui.theme.VesperTheme

// =================================================================================================
// 1. RSS PODCASTS HUB & SHOW DETAIL
// =================================================================================================

@Composable
fun PodcastsHubScreen(
    shows: List<PodcastShowEntity>,
    episodes: List<PodcastEpisodeEntity>,
    downloadProgressByGuid: Map<String, Float>,
    isLoading: Boolean,
    isOffline: Boolean,
    statusMessage: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onSubscribeFeed: (String) -> Unit,
    onOpenShow: (String) -> Unit,
    onPlayEpisode: (PodcastEpisodeEntity) -> Unit,
    onDownloadEpisode: (PodcastEpisodeEntity) -> Unit,
    onRemoveDownload: (PodcastEpisodeEntity) -> Unit,
    onToggleEpisodePlayed: (PodcastEpisodeEntity, Boolean) -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    var showSubscribeDialog by rememberSaveable { mutableStateOf(false) }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("podcasts_hub_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "podcasts_title_header") {
                VesperTopTitleHeader(
                    title = stringResource(R.string.more_content_podcasts),
                    maxWidth = 1040.dp,
                    headerTestTag = "podcasts_header"
                )
            }
            if (isOffline) {
                item(key = "podcasts_offline") {
                    OfflineNoticeBanner(
                        message = "Offline — downloaded podcast episodes remain playable.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                    )
                }
            }

            if (isLoading) {
                item(key = "podcasts_loading") {
                    LinearProgressIndicator(
                        color = colors.accent,
                        trackColor = colors.panelElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                    )
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                item(key = "podcasts_status") {
                    MoreContentStatusStrip(
                        message = statusMessage,
                        onDismiss = onDismissStatus,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                    )
                }
            }

            if (shows.isEmpty()) {
                item(key = "podcasts_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 24.dp)
                    ) {
                        VesperEmptyStateView(
                            icon = Icons.Rounded.Podcasts,
                            title = stringResource(R.string.podcasts_empty_title),
                            subtitle = stringResource(R.string.podcasts_empty_subtitle),
                            actionLabel = stringResource(R.string.podcasts_subscribe_cta),
                            onAction = { showSubscribeDialog = true }
                        )
                    }
                }
            } else {
                item(key = "shows_header") {
                    Text(
                        text = stringResource(R.string.podcasts_subscribed_shows),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                    )
                }

                items(shows, key = { "show_${it.feedUrl}" }) { show ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .heightIn(min = 68.dp)
                            .clickable { onOpenShow(show.feedUrl) }
                            .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                            .testTag("podcast_show_row_${show.title}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Podcasts,
                                contentDescription = show.title,
                                tint = colors.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = show.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (show.author.isNotBlank()) {
                                Text(
                                    text = show.author,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textMuted
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = colors.divider.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(start = 80.dp, end = spacing.screenMargin)
                    )
                }

                if (episodes.isNotEmpty()) {
                    item(key = "latest_episodes_header") {
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = stringResource(R.string.podcasts_latest_episodes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                        )
                    }
                    items(episodes.take(30), key = { "ep_${it.guid}" }) { ep ->
                        PodcastEpisodeRow(
                            episode = ep,
                            downloadProgress = downloadProgressByGuid[ep.guid],
                            onPlay = { onPlayEpisode(ep) },
                            onDownload = { onDownloadEpisode(ep) },
                            onRemoveDownload = { onRemoveDownload(ep) },
                            onTogglePlayed = { onToggleEpisodePlayed(ep, !ep.isPlayed) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                        )
                    }
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "podcasts_back_button",
            trailing = {
                VesperFloatingCircleButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.podcasts_subscribe_cta),
                    tint = colors.accent,
                    onClick = { showSubscribeDialog = true },
                    testTag = "podcasts_add_feed_button"
                )
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showSubscribeDialog) {
        SubscribeRssFeedDialog(
            onDismiss = { showSubscribeDialog = false },
            onConfirm = { url ->
                onSubscribeFeed(url)
                showSubscribeDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastShowDetailScreen(
    show: PodcastShowEntity?,
    episodes: List<PodcastEpisodeEntity>,
    downloadProgressByGuid: Map<String, Float>,
    isLoading: Boolean,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onUnsubscribe: () -> Unit,
    onPlayEpisode: (PodcastEpisodeEntity) -> Unit,
    onDownloadEpisode: (PodcastEpisodeEntity) -> Unit,
    onRemoveDownload: (PodcastEpisodeEntity) -> Unit,
    onToggleEpisodePlayed: (PodcastEpisodeEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    var showUnsubscribeConfirm by remember { mutableStateOf(false) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("podcast_show_detail_screen")
    ) {
        if (show == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenMargin)
            ) {
                VesperEmptyStateView(
                    icon = Icons.Rounded.Podcasts,
                    title = "Podcast not found",
                    subtitle = "This feed may have been unsubscribed.",
                    actionLabel = "Go Back",
                    onAction = onBack
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = statusTop + 16.dp, bottom = bottomPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                if (isLoading) {
                    item(key = "show_loading") {
                        LinearProgressIndicator(
                            color = colors.accent,
                            trackColor = colors.panelElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                        )
                    }
                }
                item(key = "show_hero") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.panel)
                            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = show.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (show.author.isNotBlank()) {
                            Text(
                                text = show.author,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.accent
                            )
                        }
                        if (show.description.isNotBlank()) {
                            Text(
                                text = show.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${episodes.size} episodes",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }

                items(episodes, key = { "show_ep_${it.guid}" }) { ep ->
                    PodcastEpisodeRow(
                        episode = ep,
                        downloadProgress = downloadProgressByGuid[ep.guid],
                        onPlay = { onPlayEpisode(ep) },
                        onDownload = { onDownloadEpisode(ep) },
                        onRemoveDownload = { onRemoveDownload(ep) },
                        onTogglePlayed = { onToggleEpisodePlayed(ep, !ep.isPlayed) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                    )
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "podcast_show_back",
            trailing = if (show != null) {
                {
                    VesperFloatingCapsuleBar {
                        VesperFloatingCapsuleIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh feed",
                            onClick = onRefresh,
                            testTag = "podcast_refresh_button"
                        )
                        VesperFloatingCapsuleIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Unsubscribe",
                            tint = colors.error,
                            onClick = { showUnsubscribeConfirm = true },
                            testTag = "podcast_unsubscribe_button"
                        )
                    }
                }
            } else {
                null
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showUnsubscribeConfirm && show != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showUnsubscribeConfirm = false },
            sheetState = sheetState,
            containerColor = colors.panel,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { SheetDragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg)
                    .padding(bottom = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Unsubscribe from Podcast",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Remove \"${show.title}\" and any offline downloaded episodes?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = { showUnsubscribeConfirm = false },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                    }
                    Button(
                        onClick = {
                            showUnsubscribeConfirm = false
                            onUnsubscribe()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_unsubscribe_podcast")
                    ) {
                        Text("Unsubscribe")
                    }
                }
            }
        }
    }
}

@Composable
private fun PodcastEpisodeRow(
    episode: PodcastEpisodeEntity,
    downloadProgress: Float?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onTogglePlayed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val isDownloaded = !episode.localFilePath.isNullOrBlank()

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable(onClick = onPlay)
                .padding(start = spacing.screenMargin, end = 6.dp, top = 10.dp, bottom = 10.dp)
                .testTag("podcast_episode_${episode.guid}")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (episode.isPlayed) colors.panelElevated else colors.accentContainer)
            ) {
                Icon(
                    imageVector = if (episode.isPlayed) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                    contentDescription = "Play episode",
                    tint = if (episode.isPlayed) colors.textMuted else colors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (episode.isPlayed) colors.textSecondary else colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val meta = buildString {
                    if (episode.durationMs > 0L) append(formatTrackTime(episode.durationMs))
                    if (episode.resumePositionMs > 1_000L && !episode.isPlayed) {
                        if (isNotEmpty()) append(" • ")
                        append("Resume ${formatTrackTime(episode.resumePositionMs)}")
                    } else if (episode.isPlayed) {
                        if (isNotEmpty()) append(" • ")
                        append("Played")
                    }
                    if (isDownloaded) {
                        if (isNotEmpty()) append(" • ")
                        append("Offline")
                    }
                }
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDownloaded) colors.accent else colors.textSecondary
                    )
                }
            }

            if (downloadProgress != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { downloadProgress },
                        strokeWidth = 2.5.dp,
                        color = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = if (isDownloaded) onRemoveDownload else onDownload,
                    modifier = Modifier.testTag("podcast_download_${episode.guid}")
                ) {
                    Icon(
                        imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        contentDescription = if (isDownloaded) "Remove download" else "Download for offline",
                        tint = if (isDownloaded) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onTogglePlayed,
                modifier = Modifier.testTag("podcast_played_${episode.guid}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = if (episode.isPlayed) "Mark unplayed" else "Mark played",
                    tint = if (episode.isPlayed) colors.accent else colors.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        HorizontalDivider(
            thickness = 0.6.dp,
            color = colors.divider.copy(alpha = 0.25f),
            modifier = Modifier.padding(start = 68.dp, end = spacing.screenMargin)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscribeRssFeedDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    var url by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.podcasts_subscribe_cta),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "Paste any public RSS or Atom podcast feed URL.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("RSS Feed URL") },
                placeholder = { Text("https://example.com/feed.xml") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rss_url_input")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Button(
                    onClick = { onConfirm(url.trim()) },
                    enabled = url.trim().startsWith("http"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("rss_subscribe_confirm")
                ) {
                    Text("Subscribe")
                }
            }
        }
    }
}

// =================================================================================================
// 2. INTERNET RADIO SCREEN
// =================================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InternetRadioScreen(
    stations: List<RadioStationEntity>,
    isOffline: Boolean,
    statusMessage: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayStation: (RadioStationEntity) -> Unit,
    onToggleFavorite: (RadioStationEntity) -> Unit,
    onAddStation: (name: String, url: String, genre: String) -> Unit,
    onDeleteStation: (RadioStationEntity) -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    val filteredStations = remember(stations, selectedFilter) {
        when (selectedFilter) {
            "All" -> stations
            "Favorites" -> stations.filter { it.isFavorite }
            else -> stations.filter { it.genre.contains(selectedFilter, ignoreCase = true) }
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("internet_radio_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "radio_title_header") {
                VesperTopTitleHeader(
                    title = stringResource(R.string.more_content_radio),
                    subtitle = if (selectedFilter == "All") null else "Filter: $selectedFilter",
                    maxWidth = 1040.dp,
                    headerTestTag = "radio_header"
                )
            }

            if (isOffline) {
                item(key = "radio_offline") {
                    OfflineNoticeBanner(
                        message = "You are offline — internet radio requires an active network connection.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                    )
                }
            }
            if (!statusMessage.isNullOrBlank()) {
                item(key = "radio_status") {
                    MoreContentStatusStrip(
                        message = statusMessage,
                        onDismiss = onDismissStatus,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                    )
                }
            }

            if (filteredStations.isEmpty()) {
                item(key = "radio_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 24.dp)
                    ) {
                        VesperEmptyStateView(
                            icon = Icons.Rounded.Radio,
                            title = "No stations in this view",
                            subtitle = "Add any custom live HLS, MP3, AAC, or OGG stream URL.",
                            actionLabel = stringResource(R.string.radio_add_station),
                            onAction = { showAddDialog = true }
                        )
                    }
                }
            } else {
                items(filteredStations, key = { it.id }) { station ->
                    val shape = RoundedCornerShape(20.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 5.dp)
                            .clip(shape)
                            .background(colors.panel)
                            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
                            .clickable { onPlayStation(station) }
                            .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                            .testTag("radio_station_${station.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accentContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(station.genre)
                                    if (station.country.isNotBlank()) {
                                        append(" • ")
                                        append(station.country)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(station) },
                            modifier = Modifier.testTag("radio_fav_${station.id}")
                        ) {
                            Icon(
                                imageVector = if (station.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (station.isFavorite) "Unfavorite station" else "Favorite station",
                                tint = if (station.isFavorite) colors.accent else colors.textSecondary
                            )
                        }
                        if (!station.isBuiltIn) {
                            IconButton(
                                onClick = { onDeleteStation(station) },
                                modifier = Modifier.testTag("radio_delete_${station.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete station",
                                    tint = colors.textMuted
                                )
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
            backTestTag = "radio_back_button",
            trailing = {
                VesperFloatingCapsuleBar {
                    VesperFloatingCapsuleIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Filter stations",
                        tint = if (selectedFilter != "All") colors.accent else colors.textPrimary,
                        onClick = { showFilterSheet = true },
                        testTag = "radio_filter_button"
                    )
                    VesperFloatingCapsuleIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.radio_add_station),
                        tint = colors.accent,
                        onClick = { showAddDialog = true },
                        testTag = "radio_add_button"
                    )
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showFilterSheet) {
        val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val filterOptions = listOf("All", "Favorites", "Ambient", "Indie", "Custom")
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = filterSheetState,
            containerColor = colors.panel,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { SheetDragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg)
                    .padding(bottom = spacing.xl)
                    .testTag("radio_filter_sheet")
            ) {
                Text(
                    text = "Filter Stations",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                filterOptions.forEach { filter ->
                    VesperBottomSheetActionRow(
                        icon = if (filter == "Favorites") Icons.Rounded.Favorite else Icons.Rounded.Radio,
                        label = filter,
                        selected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = filter
                            showFilterSheet = false
                        },
                        testTag = "radio_filter_$filter"
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddRadioStationDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, url, genre ->
                onAddStation(name, url, genre)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRadioStationDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String, genre: String) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Live Radio") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.radio_add_station),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Station Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radio_name_input")
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Stream URL") },
                placeholder = { Text("https://stream.example.com/live.mp3") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radio_url_input")
            )
            OutlinedTextField(
                value = genre,
                onValueChange = { genre = it },
                label = { Text("Genre") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radio_genre_input")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Button(
                    onClick = { onConfirm(name.trim(), url.trim(), genre.trim()) },
                    enabled = name.isNotBlank() && url.trim().startsWith("http"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("radio_add_confirm")
                ) {
                    Text("Add")
                }
            }
        }
    }
}

// =================================================================================================
// 3. AUDIOBOOKS HUB & CHAPTERS / BOOKMARKS DETAIL
// =================================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiobooksHubScreen(
    tracks: List<Track>,
    bookmarks: List<AudiobookBookmarkEntity>,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onOpenAudiobook: (String) -> Unit,
    onPlayAudiobook: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    var showAllAudio by rememberSaveable { mutableStateOf(false) }
    var showModeSheet by rememberSaveable { mutableStateOf(false) }

    val detectedBooks = remember(tracks) { MoreContentRepository.detectAudiobooks(tracks) }
    val displayed = if (showAllAudio) tracks else detectedBooks
    val bookmarkCountByUri = remember(bookmarks) { bookmarks.groupingBy { it.trackUri }.eachCount() }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("audiobooks_hub_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "audiobooks_title_header") {
                VesperTopTitleHeader(
                    title = stringResource(R.string.more_content_audiobooks),
                    subtitle = if (showAllAudio) "All Audio (${tracks.size})" else "Audiobooks (${detectedBooks.size})",
                    maxWidth = 1040.dp,
                    headerTestTag = "audiobooks_header"
                )
            }

            if (displayed.isEmpty()) {
                item(key = "audiobooks_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 24.dp)
                    ) {
                        VesperEmptyStateView(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = stringResource(R.string.audiobooks_empty_title),
                            subtitle = stringResource(R.string.audiobooks_empty_subtitle),
                            actionLabel = if (tracks.isNotEmpty() && !showAllAudio) "Browse All Audio" else null,
                            onAction = if (tracks.isNotEmpty() && !showAllAudio) {
                                { showAllAudio = true }
                            } else {
                                null
                            }
                        )
                    }
                }
            } else {
                items(displayed, key = { it.uriString }) { book ->
                    val bmCount = bookmarkCountByUri[book.uriString] ?: 0
                    val shape = RoundedCornerShape(20.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 5.dp)
                            .clip(shape)
                            .background(colors.panel)
                            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
                            .clickable { onOpenAudiobook(book.uriString) }
                            .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                            .testTag("audiobook_row_${book.id}")
                    ) {
                        MusicArtworkBox(
                            artworkPath = book.artworkPath,
                            contentDescription = book.title,
                            shape = RoundedCornerShape(10.dp),
                            fallbackIcon = Icons.AutoMirrored.Rounded.MenuBook,
                            iconSize = 22.dp,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(book.artistName)
                                    if (book.durationMs > 0L) {
                                        append(" • ")
                                        append(formatTrackTime(book.durationMs))
                                    }
                                    if (bmCount > 0) {
                                        append(" • $bmCount bookmarks")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onPlayAudiobook(book) },
                            modifier = Modifier.testTag("audiobook_play_${book.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play audiobook",
                                tint = colors.accent
                            )
                        }
                    }
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "audiobooks_back_button",
            trailing = if (tracks.isNotEmpty()) {
                {
                    VesperFloatingCircleButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Filter audiobooks",
                        tint = if (showAllAudio) colors.accent else colors.textPrimary,
                        onClick = { showModeSheet = true },
                        testTag = "audiobooks_filter_button"
                    )
                }
            } else {
                null
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showModeSheet) {
        val modeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            sheetState = modeSheetState,
            containerColor = colors.panel,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { SheetDragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg)
                    .padding(bottom = spacing.xl)
                    .testTag("audiobooks_mode_sheet")
            ) {
                Text(
                    text = "Show",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                VesperBottomSheetActionRow(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    label = "Audiobooks (${detectedBooks.size})",
                    selected = !showAllAudio,
                    onClick = {
                        showAllAudio = false
                        showModeSheet = false
                    },
                    testTag = "audiobooks_detected_option"
                )
                VesperBottomSheetActionRow(
                    icon = Icons.Rounded.PlayArrow,
                    label = "All Audio (${tracks.size})",
                    selected = showAllAudio,
                    onClick = {
                        showAllAudio = true
                        showModeSheet = false
                    },
                    testTag = "audiobooks_show_all_chip"
                )
            }
        }
    }
}

@Composable
fun AudiobookDetailScreen(
    track: Track?,
    bookmarks: List<AudiobookBookmarkEntity>,
    currentPlaybackPositionMs: Long,
    isCurrentlyPlayingThisTrack: Boolean,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayAtPosition: (Track, Long) -> Unit,
    onAddBookmark: (positionMs: Long, label: String, note: String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)
    var showBookmarkDialog by rememberSaveable { mutableStateOf(false) }

    val chapters = remember(track?.durationMs) {
        MoreContentRepository.buildAudiobookChapters(track?.durationMs ?: 0L)
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("audiobook_detail_screen")
    ) {
        if (track == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.screenMargin)
            ) {
                VesperEmptyStateView(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "Audiobook unavailable",
                    subtitle = "This audio file is no longer in your library.",
                    actionLabel = "Go Back",
                    onAction = onBack
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = statusTop + 20.dp, bottom = bottomPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("audiobook_detail_list")
            ) {
                item(key = "book_hero") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin)
                    ) {
                        MusicArtworkBox(
                            artworkPath = track.artworkPath,
                            contentDescription = track.title,
                            shape = RoundedCornerShape(18.dp),
                            fallbackIcon = Icons.AutoMirrored.Rounded.MenuBook,
                            iconSize = 44.dp,
                            modifier = Modifier.size(164.dp)
                        )
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artistName} • ${formatTrackTime(track.durationMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Button(
                            onClick = { onPlayAtPosition(track, 0L) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 360.dp)
                                .heightIn(min = 48.dp)
                                .testTag("audiobook_play_start")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_play))
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                }

                // Bookmarks section
                item(key = "bookmarks_header") {
                    Text(
                        text = "Bookmarks (${bookmarks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                    )
                }
                if (bookmarks.isEmpty()) {
                    item(key = "bookmarks_empty") {
                        Text(
                            text = "Save timestamped bookmarks to jump right back to key passages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                        )
                    }
                } else {
                    items(bookmarks, key = { "bm_${it.id}" }) { bm ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 56.dp)
                                .clickable { onPlayAtPosition(track, bm.positionMs) }
                                .padding(start = spacing.screenMargin, end = 6.dp, top = 6.dp, bottom = 6.dp)
                                .testTag("audiobook_bookmark_${bm.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bm.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = buildString {
                                        append(formatTrackTime(bm.positionMs))
                                        if (bm.note.isNotBlank()) {
                                            append(" • ")
                                            append(bm.note)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteBookmark(bm.id) },
                                modifier = Modifier.testTag("audiobook_delete_bookmark_${bm.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete bookmark",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Chapters section
                if (chapters.isNotEmpty()) {
                    item(key = "chapters_header") {
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Chapters (${chapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                        )
                    }
                    items(chapters, key = { "ch_${it.index}" }) { chapter ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 52.dp)
                                .clickable { onPlayAtPosition(track, chapter.startMs) }
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                .testTag("audiobook_chapter_${chapter.index}")
                        ) {
                            Text(
                                text = chapter.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${formatTrackTime(chapter.startMs)} – ${formatTrackTime(chapter.endMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = colors.divider.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "audiobook_detail_back",
            trailing = if (track != null) {
                {
                    VesperFloatingCircleButton(
                        icon = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Add Bookmark",
                        tint = colors.accent,
                        onClick = { showBookmarkDialog = true },
                        testTag = "audiobook_add_bookmark_button"
                    )
                }
            } else {
                null
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showBookmarkDialog && track != null) {
        val defaultPosMs = if (isCurrentlyPlayingThisTrack) currentPlaybackPositionMs else 0L
        AddAudiobookBookmarkDialog(
            initialPositionMs = defaultPosMs,
            maxDurationMs = track.durationMs,
            onDismiss = { showBookmarkDialog = false },
            onConfirm = { posMs, label, note ->
                onAddBookmark(posMs, label, note)
                showBookmarkDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAudiobookBookmarkDialog(
    initialPositionMs: Long,
    maxDurationMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (positionMs: Long, label: String, note: String) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    var label by remember { mutableStateOf("Bookmark") }
    var note by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf(((initialPositionMs / 60_000L)).toString()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg)
                .padding(bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add Bookmark",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bookmark_label_input")
            )
            OutlinedTextField(
                value = minutesText,
                onValueChange = { raw -> minutesText = raw.filter { it.isDigit() } },
                label = { Text("Minute mark") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bookmark_minute_input")
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bookmark_note_input")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Button(
                    onClick = {
                        val mins = minutesText.toLongOrNull() ?: 0L
                        val targetMs = (mins * 60_000L).coerceIn(0L, maxDurationMs.coerceAtLeast(mins * 60_000L))
                        onConfirm(targetMs, label.trim().ifBlank { "Bookmark" }, note.trim())
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bookmark_save_button")
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun OfflineNoticeBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .clip(shape)
            .background(colors.panel)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun MoreContentStatusStrip(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(colors.panelElevated)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
