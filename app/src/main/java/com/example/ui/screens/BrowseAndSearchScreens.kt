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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Album
import com.example.data.Artist
import com.example.data.GeneratedMix
import com.example.data.Genre
import com.example.data.LibraryMediaEntity
import com.example.data.MoreContentRepository
import com.example.data.Playlist
import com.example.data.PodcastEpisodeEntity
import com.example.data.RadioStationEntity
import com.example.data.RecentSearchEntity
import com.example.data.SmartPlaylistEngine
import com.example.data.StreamUrlEntity
import com.example.data.Track
import com.example.data.TrackLyricsCacheEntity
import com.example.playback.MediaKind
import com.example.ui.components.AlbumArtworkTile
import com.example.ui.components.ArtistAvatarBox
import com.example.ui.components.MusicArtworkBox
import com.example.ui.components.MusicTrackRow
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.VesperEmptyStateView
import com.example.ui.components.VesperFloatingGlassHeader
import com.example.ui.components.VesperShimmerPlaceholder
import com.example.ui.components.formatTrackTime
import com.example.ui.components.genreAccentColor
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Browse tab: discovery hub powered by the user's real local library (Daily Mix, Surprise Me,
 * Made From Your Library mixes, Top Played, New Additions, Genres & Moods) plus direct access
 * to Network Streams. Keeps Vesper's exact solid/elevated surfaces (no extra glass chrome).
 */
@Composable
fun MusicBrowseScreen(
    tracks: List<Track>,
    albums: List<Album>,
    genres: List<Genre>,
    currentPlayingUri: String?,
    streamHistory: List<StreamUrlEntity>,
    isOffline: Boolean,
    isLibraryLoaded: Boolean,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onAutoScanStorage: () -> Unit,
    onPlayStreamUrl: (String) -> Unit,
    onRemoveStreamUrl: (String) -> Unit,
    onClearStreamHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    podcastShowCount: Int = 0,
    radioStationCount: Int = 0,
    audiobookCount: Int = 0,
    onOpenPodcasts: () -> Unit = {},
    onOpenRadio: () -> Unit = {},
    onOpenAudiobooks: () -> Unit = {}
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12 }
    }
    var showNetworkStreams by rememberSaveable { mutableStateOf(false) }

    if (showNetworkStreams) {
        BackHandler { showNetworkStreams = false }
        NetworkScreen(
            streamHistory = streamHistory,
            onPlayUrl = onPlayStreamUrl,
            onRemoveUrl = onRemoveStreamUrl,
            onClearHistory = onClearStreamHistory,
            isOffline = isOffline,
            hasLeftSidebar = hasLeftSidebar,
            hasMiniPlayer = hasMiniPlayer,
            onBack = { showNetworkStreams = false },
            modifier = modifier.testTag("browse_network_streams_overlay")
        )
        return
    }

    val dailyMix = remember(tracks) { SmartPlaylistEngine.buildDailyMix(tracks) }
    val moodMixes = remember(tracks) { SmartPlaylistEngine.buildMoodMixes(tracks) }
    val topPlayed = remember(tracks) {
        tracks.sortedWith(
            compareByDescending<Track> { it.playCount }
                .thenByDescending { if (it.isFavorite) 1 else 0 }
                .thenByDescending { maxOf(it.dateAddedMs, it.dateModifiedMs) }
        ).take(8)
    }
    val newestAlbums = remember(tracks, albums) {
        val newestByAlbum = tracks.groupBy { it.albumId }
            .mapValues { (_, list) -> list.maxOf { maxOf(it.dateAddedMs, it.dateModifiedMs) } }
        albums.sortedByDescending { newestByAlbum[it.id] ?: 0L }.take(12)
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = when {
        hasLeftSidebar && hasMiniPlayer -> 112.dp + navBottom
        hasLeftSidebar -> spacing.xl + navBottom
        hasMiniPlayer -> 184.dp + navBottom
        else -> 108.dp + navBottom
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("music_browse_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = statusTop + 76.dp,
                bottom = bottomPad
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .testTag("browse_list")
        ) {
            if (!isLibraryLoaded) {
                item(key = "browse_loading") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin)
                    ) {
                        VesperShimmerPlaceholder(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp),
                            cornerRadius = 18.dp
                        )
                        repeat(4) {
                            VesperShimmerPlaceholder(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                cornerRadius = 12.dp
                            )
                        }
                    }
                }
            } else if (tracks.isEmpty()) {
                item(key = "browse_empty") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 20.dp)
                    ) {
                        VesperEmptyStateView(
                            icon = Icons.Rounded.Explore,
                            title = stringResource(R.string.browse_empty_title),
                            subtitle = stringResource(R.string.browse_empty_subtitle),
                            actionLabel = stringResource(R.string.action_auto_scan_storage),
                            onAction = onAutoScanStorage
                        )
                        MoreContentBrowseSection(
                            podcastShowCount = podcastShowCount,
                            radioStationCount = radioStationCount,
                            audiobookCount = audiobookCount,
                            onOpenPodcasts = onOpenPodcasts,
                            onOpenRadio = onOpenRadio,
                            onOpenAudiobooks = onOpenAudiobooks
                        )
                        NetworkStreamsBrowseCard(
                            streamCount = streamHistory.size,
                            onClick = { showNetworkStreams = true }
                        )
                    }
                }
            } else {
                // 1. Featured Daily Mix + Surprise Me Hero Card
                if (dailyMix != null) {
                    item(key = "browse_daily_mix") {
                        FeaturedDailyMixCard(
                            mix = dailyMix,
                            onPlayMix = { onPlayTracks(dailyMix.tracks, 0, false) },
                            onSurpriseMe = {
                                val surprise = SmartPlaylistEngine.surpriseMeQueue(tracks)
                                if (surprise.isNotEmpty()) onPlayTracks(surprise, 0, false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                // 2. Made From Your Library Mixes Carousel
                if (moodMixes.isNotEmpty()) {
                    item(key = "browse_mixes_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.browse_made_for_you),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    item(key = "browse_mixes_carousel") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .testTag("browse_mixes_carousel")
                        ) {
                            items(moodMixes, key = { it.id }) { mix ->
                                MixCarouselCard(
                                    mix = mix,
                                    onClick = { onPlayTracks(mix.tracks, 0, false) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(26.dp))
                    }
                }

                // 3. Top Played / Charts
                if (topPlayed.isNotEmpty()) {
                    item(key = "browse_top_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.browse_top_played),
                            actionLabel = stringResource(R.string.action_play),
                            onAction = { onPlayTracks(topPlayed, 0, false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    itemsIndexed(topPlayed, key = { _, t -> "chart_${t.uriString}" }) { index, track ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                        ) {
                            MusicTrackRow(
                                track = track,
                                isPlayingNow = track.uriString == currentPlayingUri,
                                onClick = { onPlayTracks(topPlayed, index, false) },
                                onMoreClick = { onTrackMoreClick(track) },
                                showArtwork = true,
                                trackNumber = index + 1,
                                modifier = Modifier.testTag("browse_top_track_$index")
                            )
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = colors.divider.copy(alpha = 0.25f),
                                modifier = Modifier.padding(start = 74.dp, end = spacing.screenMargin)
                            )
                        }
                    }
                    item(key = "browse_top_spacer") {
                        Spacer(modifier = Modifier.height(26.dp))
                    }
                }

                // 4. New Additions Carousel
                if (newestAlbums.isNotEmpty()) {
                    item(key = "browse_new_albums_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.browse_new_additions),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    item(key = "browse_new_albums_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                        ) {
                            items(newestAlbums, key = { it.id }) { album ->
                                BrowseAlbumCard(
                                    album = album,
                                    onClick = { onOpenAlbum(album.id) },
                                    width = 152.dp,
                                    testTag = "browse_album_${album.id}"
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(26.dp))
                    }
                }

                // 5. Genres & Moods Grid
                if (genres.isNotEmpty()) {
                    item(key = "browse_genres_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.browse_genres_moods),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    val genrePairs = genres.chunked(2)
                    items(genrePairs, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                        ) {
                            pair.forEach { genre ->
                                GenreCategoryCard(
                                    genre = genre,
                                    onClick = { onOpenGenre(genre.id) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "browse_genre_${genre.id}"
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    item(key = "browse_genres_spacer") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                // 6. More Content (RSS Podcasts, Internet Radio, Audiobooks)
                item(key = "browse_more_content") {
                    MoreContentBrowseSection(
                        podcastShowCount = podcastShowCount,
                        radioStationCount = radioStationCount,
                        audiobookCount = audiobookCount,
                        onOpenPodcasts = onOpenPodcasts,
                        onOpenRadio = onOpenRadio,
                        onOpenAudiobooks = onOpenAudiobooks,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 7. Network Streams Entry Card
                item(key = "browse_network_streams") {
                    NetworkStreamsBrowseCard(
                        streamCount = streamHistory.size,
                        onClick = { showNetworkStreams = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .padding(horizontal = spacing.screenMargin)
                    )
                }
            }
        }

        VesperFloatingGlassHeader(
            title = stringResource(R.string.dock_browse),
            isScrolled = isScrolled,
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("browse_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            headerTestTag = "browse_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun BrowseAlbumCard(
    album: Album,
    onClick: () -> Unit,
    width: androidx.compose.ui.unit.Dp,
    testTag: String
) {
    val colors = VesperTheme.colors
    Column(
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        AlbumArtworkTile(
            artworkPath = album.artworkPath,
            albumTitle = album.title,
            cornerRadius = 14.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = album.artistName,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FeaturedDailyMixCard(
    mix: GeneratedMix,
    onPlayMix: () -> Unit,
    onSurpriseMe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.panel)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
            .padding(12.dp)
            .testTag("browse_daily_mix_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlaylistCollageArtwork(
                coverPath = null,
                collagePaths = mix.artworkPaths,
                contentDescription = mix.title,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(80.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.browse_daily_mix).uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = mix.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = mix.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onPlayMix,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("browse_play_daily_mix")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_play),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Button(
                onClick = onSurpriseMe,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.panelElevated,
                    contentColor = colors.textPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("browse_surprise_me")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.browse_surprise_me),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MixCarouselCard(
    mix: GeneratedMix,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Column(
        modifier = modifier
            .width(156.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("browse_mix_${mix.id}")
    ) {
        PlaylistCollageArtwork(
            coverPath = null,
            collagePaths = mix.artworkPaths,
            contentDescription = mix.title,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(156.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = mix.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = mix.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GenreCategoryCard(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val colors = VesperTheme.colors
    val tint = genreAccentColor(genre.accentSeed)
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = 0.30f),
                        colors.panel
                    )
                )
            )
            .border(0.7.dp, tint.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
                text = genre.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${genre.trackCount} songs",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun NetworkStreamsBrowseCard(
    streamCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .heightIn(min = 62.dp)
            .clip(shape)
            .background(colors.panel)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 12.dp)
            .testTag("browse_network_streams_card")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.accentContainer)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.browse_network_streams),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
            Text(
                text = if (streamCount > 0) {
                    "$streamCount recent URLs • HLS, DASH, HTTP & audio streams"
                } else {
                    stringResource(R.string.browse_network_streams_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun MoreContentBrowseSection(
    podcastShowCount: Int,
    radioStationCount: Int,
    audiobookCount: Int,
    onOpenPodcasts: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenAudiobooks: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.testTag("browse_more_content_section")
    ) {
        BrowseSectionHeader(title = stringResource(R.string.more_content_title))
        MoreContentEntryCard(
            icon = Icons.Rounded.Podcasts,
            title = stringResource(R.string.more_content_podcasts),
            subtitle = if (podcastShowCount > 0) {
                "$podcastShowCount subscribed shows • RSS feeds & offline episodes"
            } else {
                stringResource(R.string.more_content_podcasts_subtitle)
            },
            onClick = onOpenPodcasts,
            testTag = "browse_open_podcasts"
        )
        MoreContentEntryCard(
            icon = Icons.Rounded.Radio,
            title = stringResource(R.string.more_content_radio),
            subtitle = if (radioStationCount > 0) {
                "$radioStationCount live stations • open-access & custom streams"
            } else {
                stringResource(R.string.more_content_radio_subtitle)
            },
            onClick = onOpenRadio,
            testTag = "browse_open_radio"
        )
        MoreContentEntryCard(
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            title = stringResource(R.string.more_content_audiobooks),
            subtitle = if (audiobookCount > 0) {
                "$audiobookCount audiobooks • chapters & saved bookmarks"
            } else {
                stringResource(R.string.more_content_audiobooks_subtitle)
            },
            onClick = onOpenAudiobooks,
            testTag = "browse_open_audiobooks"
        )
    }
}

@Composable
private fun MoreContentEntryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clip(shape)
            .background(colors.panel)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 12.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.accentContainer)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun BrowseSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(text = actionLabel, color = colors.accent)
            }
        }
    }
}

/**
 * Search tab: instant, debounced, typo-tolerant fuzzy search across Songs, Artists, Albums,
 * Playlists, Genres, and Videos, with Recent Searches and Genre category cards when idle.
 */
@Composable
fun MusicSearchScreen(
    tracks: List<Track>,
    artists: List<Artist>,
    albums: List<Album>,
    playlists: List<Playlist>,
    genres: List<Genre>,
    libraryMedia: List<LibraryMediaEntity>,
    recentSearches: List<RecentSearchEntity>,
    currentPlayingUri: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onPlayLibraryVideo: (List<LibraryMediaEntity>, Int) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onRecordSearch: (String) -> Unit,
    onDeleteRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    lyricsCache: List<TrackLyricsCacheEntity> = emptyList(),
    podcastEpisodes: List<PodcastEpisodeEntity> = emptyList(),
    radioStations: List<RadioStationEntity> = emptyList(),
    onPlayPodcastEpisode: (PodcastEpisodeEntity) -> Unit = {},
    onPlayRadioStation: (RadioStationEntity) -> Unit = {}
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12 }
    }

    var rawQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(rawQuery) {
        if (rawQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(110L)
            debouncedQuery = rawQuery.trim()
        }
    }

    val results = remember(debouncedQuery, tracks, artists, albums, playlists, genres) {
        SmartPlaylistEngine.search(
            query = debouncedQuery,
            tracks = tracks,
            artists = artists,
            albums = albums,
            playlists = playlists,
            genres = genres
        )
    }

    val matchingVideos = remember(debouncedQuery, libraryMedia) {
        if (debouncedQuery.isBlank()) {
            emptyList()
        } else {
            val q = debouncedQuery.lowercase(Locale.US)
            libraryMedia.filter {
                it.mediaKind == MediaKind.VIDEO.name &&
                    it.title.lowercase(Locale.US).contains(q)
            }.take(8)
        }
    }

    val matchingLyrics = remember(debouncedQuery, tracks, lyricsCache) {
        MoreContentRepository.searchCachedLyrics(debouncedQuery, tracks, lyricsCache)
    }

    val matchingPodcastEpisodes = remember(debouncedQuery, podcastEpisodes) {
        if (debouncedQuery.isBlank()) {
            emptyList()
        } else {
            val q = debouncedQuery.lowercase(Locale.US)
            podcastEpisodes.filter { ep ->
                ep.title.lowercase(Locale.US).contains(q) ||
                    ep.description.lowercase(Locale.US).contains(q)
            }.take(8)
        }
    }

    val matchingRadioStations = remember(debouncedQuery, radioStations) {
        if (debouncedQuery.isBlank()) {
            emptyList()
        } else {
            val q = debouncedQuery.lowercase(Locale.US)
            radioStations.filter { st ->
                st.name.lowercase(Locale.US).contains(q) ||
                    st.genre.lowercase(Locale.US).contains(q)
            }.take(6)
        }
    }

    val hasAnyResult = results.tracks.isNotEmpty() ||
        results.artists.isNotEmpty() ||
        results.albums.isNotEmpty() ||
        results.playlists.isNotEmpty() ||
        results.genres.isNotEmpty() ||
        matchingLyrics.isNotEmpty() ||
        matchingPodcastEpisodes.isNotEmpty() ||
        matchingRadioStations.isNotEmpty() ||
        matchingVideos.isNotEmpty()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = when {
        hasLeftSidebar && hasMiniPlayer -> 112.dp + navBottom
        hasLeftSidebar -> spacing.xl + navBottom
        hasMiniPlayer -> 184.dp + navBottom
        else -> 108.dp + navBottom
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("music_search_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = statusTop + 76.dp,
                bottom = bottomPad
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .testTag("search_results_list")
        ) {
            item(key = "search_input_bar") {
                OutlinedTextField(
                    value = rawQuery,
                    onValueChange = { rawQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.accent
                        )
                    },
                    trailingIcon = {
                        if (rawQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { rawQuery = "" },
                                modifier = Modifier.testTag("music_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = colors.textSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val trimmed = rawQuery.trim()
                            if (trimmed.isNotEmpty()) {
                                debouncedQuery = trimmed
                                onRecordSearch(trimmed)
                            }
                            keyboardController?.hide()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.panel,
                        unfocusedContainerColor = colors.panel,
                        focusedBorderColor = colors.accent.copy(alpha = 0.7f),
                        unfocusedBorderColor = colors.divider.copy(alpha = 0.4f),
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .padding(horizontal = spacing.screenMargin)
                        .testTag("music_search_input")
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (debouncedQuery.isBlank()) {
                if (recentSearches.isNotEmpty()) {
                    item(key = "recent_searches_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.search_recent),
                            actionLabel = "Clear",
                            onAction = onClearRecentSearches,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    items(recentSearches, key = { "recent_${it.query}" }) { entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    rawQuery = entry.query
                                    debouncedQuery = entry.query
                                }
                                .padding(start = spacing.screenMargin, end = 6.dp)
                                .testTag("recent_search_${entry.query}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = entry.query,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteRecentSearch(entry.query) },
                                modifier = Modifier.testTag("delete_recent_search_${entry.query}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove search",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    item(key = "recent_searches_spacer") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                if (genres.isNotEmpty()) {
                    item(key = "search_categories_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.search_categories),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    val pairs = genres.chunked(2)
                    items(pairs, key = { p -> "cat_" + p.joinToString("_") { it.id } }) { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 6.dp)
                        ) {
                            pair.forEach { genre ->
                                GenreCategoryCard(
                                    genre = genre,
                                    onClick = { onOpenGenre(genre.id) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "search_genre_${genre.id}"
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    item(key = "search_idle_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 24.dp)
                        ) {
                            VesperEmptyStateView(
                                icon = Icons.Rounded.Search,
                                title = "Search your library",
                                subtitle = "Find songs, artists, albums, playlists, genres, or videos — even with typos."
                            )
                        }
                    }
                }
            } else if (!hasAnyResult) {
                item(key = "search_no_results") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = spacing.screenMargin, vertical = 28.dp)
                            .testTag("search_no_results")
                    ) {
                        VesperEmptyStateView(
                            icon = Icons.Rounded.Search,
                            title = stringResource(R.string.search_no_results_title),
                            subtitle = stringResource(R.string.search_no_results_subtitle)
                        )
                    }
                }
            } else {
                val topArtist = results.topArtist
                val topAlbum = results.topAlbum
                val topTrack = results.topTrack
                if (topArtist != null || topAlbum != null || topTrack != null) {
                    item(key = "search_top_result") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        ) {
                            BrowseSectionHeader(title = stringResource(R.string.search_top_result))
                            Spacer(modifier = Modifier.height(8.dp))
                            when {
                                topArtist != null -> {
                                    TopResultCard(
                                        title = topArtist.name,
                                        subtitle = "Artist • ${topArtist.albumCount} albums • ${topArtist.trackCount} songs",
                                        artwork = {
                                            ArtistAvatarBox(
                                                artworkPath = topArtist.primaryArtworkPath,
                                                artistName = topArtist.name,
                                                modifier = Modifier.size(54.dp)
                                            )
                                        },
                                        onClick = {
                                            onRecordSearch(debouncedQuery)
                                            onOpenArtist(topArtist.id)
                                        },
                                        testTag = "search_top_result_card"
                                    )
                                }
                                topAlbum != null -> {
                                    TopResultCard(
                                        title = topAlbum.title,
                                        subtitle = "Album • ${topAlbum.artistName}",
                                        artwork = {
                                            MusicArtworkBox(
                                                artworkPath = topAlbum.artworkPath,
                                                contentDescription = topAlbum.title,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.size(54.dp)
                                            )
                                        },
                                        onClick = {
                                            onRecordSearch(debouncedQuery)
                                            onOpenAlbum(topAlbum.id)
                                        },
                                        testTag = "search_top_result_card"
                                    )
                                }
                                topTrack != null -> {
                                    TopResultCard(
                                        title = topTrack.title,
                                        subtitle = "Song • ${topTrack.artistName}",
                                        artwork = {
                                            MusicArtworkBox(
                                                artworkPath = topTrack.artworkPath,
                                                contentDescription = topTrack.title,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.size(54.dp)
                                            )
                                        },
                                        onClick = {
                                            onRecordSearch(debouncedQuery)
                                            onPlayTracks(results.tracks, 0, false)
                                        },
                                        testTag = "search_top_result_card"
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }

                if (results.tracks.isNotEmpty()) {
                    item(key = "search_songs_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.library_section_songs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    val shownTracks = results.tracks.take(15)
                    itemsIndexed(shownTracks, key = { _, t -> "sr_song_${t.uriString}" }) { idx, track ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                        ) {
                            MusicTrackRow(
                                track = track,
                                isPlayingNow = track.uriString == currentPlayingUri,
                                onClick = {
                                    onRecordSearch(debouncedQuery)
                                    onPlayTracks(results.tracks, idx, false)
                                },
                                onMoreClick = { onTrackMoreClick(track) },
                                modifier = Modifier.testTag("search_song_row_$idx")
                            )
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = colors.divider.copy(alpha = 0.25f),
                                modifier = Modifier.padding(start = 74.dp, end = spacing.screenMargin)
                            )
                        }
                    }
                    item(key = "search_songs_spacer") { Spacer(modifier = Modifier.height(20.dp)) }
                }

                if (results.artists.isNotEmpty()) {
                    item(key = "search_artists_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.library_section_artists),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    items(results.artists.take(8), key = { "sr_artist_${it.id}" }) { artist ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 60.dp)
                                .clickable {
                                    onRecordSearch(debouncedQuery)
                                    onOpenArtist(artist.id)
                                }
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                .testTag("search_artist_${artist.id}")
                        ) {
                            ArtistAvatarBox(
                                artworkPath = artist.primaryArtworkPath,
                                artistName = artist.name,
                                modifier = Modifier.size(46.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${artist.albumCount} albums • ${artist.trackCount} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textMuted
                            )
                        }
                    }
                    item(key = "search_artists_spacer") { Spacer(modifier = Modifier.height(20.dp)) }
                }

                if (results.albums.isNotEmpty()) {
                    item(key = "search_albums_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.library_section_albums),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    item(key = "search_albums_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                        ) {
                            items(results.albums.take(10), key = { "sr_album_${it.id}" }) { album ->
                                BrowseAlbumCard(
                                    album = album,
                                    onClick = {
                                        onRecordSearch(debouncedQuery)
                                        onOpenAlbum(album.id)
                                    },
                                    width = 142.dp,
                                    testTag = "search_album_${album.id}"
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                if (results.playlists.isNotEmpty()) {
                    item(key = "search_playlists_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.library_section_playlists),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    items(results.playlists.take(8), key = { "sr_pl_${it.id}" }) { playlist ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 60.dp)
                                .clickable {
                                    onRecordSearch(debouncedQuery)
                                    onOpenPlaylist(playlist.id)
                                }
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                .testTag("search_playlist_${playlist.id}")
                        ) {
                            PlaylistCollageArtwork(
                                coverPath = playlist.coverPath,
                                collagePaths = playlist.collageArtworkPaths,
                                contentDescription = playlist.name,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(48.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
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
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textMuted
                            )
                        }
                    }
                    item(key = "search_playlists_spacer") { Spacer(modifier = Modifier.height(20.dp)) }
                }

                if (results.genres.isNotEmpty()) {
                    item(key = "search_genres_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.library_section_genres),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    item(key = "search_genres_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                        ) {
                            items(results.genres.take(8), key = { "sr_genre_${it.id}" }) { genre ->
                                GenreCategoryCard(
                                    genre = genre,
                                    onClick = {
                                        onRecordSearch(debouncedQuery)
                                        onOpenGenre(genre.id)
                                    },
                                    modifier = Modifier.width(150.dp),
                                    testTag = "search_result_genre_${genre.id}"
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                if (matchingLyrics.isNotEmpty()) {
                    item(key = "search_lyrics_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.search_lyrics_section),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    itemsIndexed(matchingLyrics, key = { _, m -> "sr_lyric_${m.track.uriString}" }) { idx, match ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 60.dp)
                                .clickable {
                                    onRecordSearch(debouncedQuery)
                                    onPlayTracks(listOf(match.track), 0, false)
                                }
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                .testTag("search_lyrics_row_$idx")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lyrics,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "\"${match.matchedLine}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${match.track.title} • ${match.track.artistName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    item(key = "search_lyrics_spacer") { Spacer(modifier = Modifier.height(20.dp)) }
                }

                if (matchingPodcastEpisodes.isNotEmpty()) {
                    item(key = "search_podcasts_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.more_content_podcasts),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    itemsIndexed(matchingPodcastEpisodes, key = { _, ep -> "sr_pod_${ep.guid}" }) { idx, ep ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 58.dp)
                                .clickable {
                                    onRecordSearch(debouncedQuery)
                                    onPlayPodcastEpisode(ep)
                                }
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                .testTag("search_podcast_ep_$idx")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Podcasts,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ep.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ep.durationMs > 0L) {
                                    Text(
                                        text = formatTrackTime(ep.durationMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    item(key = "search_podcasts_spacer") { Spacer(modifier = Modifier.height(20.dp)) }
                }

                if (matchingRadioStations.isNotEmpty()) {
                    item(key = "search_radio_header") {
                        BrowseSectionHeader(
                            title = stringResource(R.string.more_content_radio),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    itemsIndexed(matchingRadioStations, key = { _, st -> "sr_radio_${st.id}" }) { idx, station ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 58.dp)
                                .clickable {
                                    onRecordSearch(debouncedQuery)
                                    onPlayRadioStation(station)
                                }
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                .testTag("search_radio_$idx")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = station.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = station.genre,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    item(key = "search_radio_spacer") { Spacer(modifier = Modifier.height(20.dp)) }
                }

                if (matchingVideos.isNotEmpty()) {
                    item(key = "search_videos_header") {
                        BrowseSectionHeader(
                            title = "Videos",
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(horizontal = spacing.screenMargin)
                        )
                    }
                    itemsIndexed(matchingVideos, key = { _, v -> "sr_vid_${v.uriString}" }) { idx, video ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .heightIn(min = 58.dp)
                                .clickable {
                                    onRecordSearch(debouncedQuery)
                                    onPlayLibraryVideo(matchingVideos, idx)
                                }
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                .testTag("search_video_$idx")
                        ) {
                            MusicArtworkBox(
                                artworkPath = video.thumbnailPath,
                                contentDescription = video.title,
                                shape = RoundedCornerShape(8.dp),
                                fallbackIcon = Icons.Rounded.Movie,
                                iconSize = 22.dp,
                                modifier = Modifier.size(48.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (video.durationMs > 0L) {
                                    Text(
                                        text = formatTrackTime(video.durationMs),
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

        VesperFloatingGlassHeader(
            title = stringResource(R.string.dock_search),
            isScrolled = isScrolled,
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("search_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            headerTestTag = "search_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun TopResultCard(
    title: String,
    subtitle: String,
    artwork: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 74.dp)
            .clip(shape)
            .background(colors.panel)
            .border(0.7.dp, colors.divider.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag(testTag)
    ) {
        artwork()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted
        )
    }
}
