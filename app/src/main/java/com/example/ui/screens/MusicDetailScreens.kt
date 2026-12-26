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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlbumDetail
import com.example.data.ArtistDetail
import com.example.data.GenreDetail
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.components.AlbumArtworkTile
import com.example.ui.components.ArtistAvatarBox
import com.example.ui.components.AudioQualityPill
import com.example.ui.components.CreateEditPlaylistDialog
import com.example.ui.components.MusicActionPillRow
import com.example.ui.components.MusicTrackRow
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SheetDragHandle
import com.example.ui.components.VesperBottomFloatingBar
import com.example.ui.components.VesperEmptyStateView
import com.example.ui.components.VesperFloatingCapsuleBar
import com.example.ui.components.VesperFloatingCapsuleIconButton
import com.example.ui.components.formatCollectionDuration
import com.example.ui.components.genreAccentColor
import com.example.ui.components.rememberFloatingChromeVisible
import com.example.ui.components.vesperMediaCardShape
import com.example.ui.components.vesperShellBottomOffset
import com.example.ui.theme.VesperTheme

/**
 * Apple Music-inspired Album detail page keeping Vesper's exact solid/elevated surfaces:
 * large centered artwork, title, tappable artist name, genre/year/quality badge, Play & Shuffle,
 * numbered disc-grouped track list, total duration footer, and "More by Artist" carousel.
 */
@Composable
fun AlbumDetailScreen(
    detail: AlbumDetail?,
    currentPlayingUri: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("album_detail_screen")
    ) {
        if (detail == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                VesperEmptyStateView(
                    icon = Icons.Rounded.Album,
                    title = "Album Not Found",
                    subtitle = "This album may have been removed or hidden."
                )
            }
        } else {
            val album = detail.album
            val allTracks = remember(detail) { detail.tracksByDisc.values.flatten() }
            val multiDisc = detail.tracksByDisc.size > 1

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = statusTop + 20.dp, bottom = bottomPad),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin)
                    ) {
                        AlbumArtworkTile(
                            artworkPath = album.artworkPath,
                            albumTitle = album.title,
                            cornerRadius = 18.dp,
                            modifier = Modifier.size(230.dp)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = album.artistName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.accent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenArtist(album.artistId) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("album_detail_artist_link")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = buildString {
                                    append(album.genreName.uppercase())
                                    if (album.year > 0) append(" • ${album.year}")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            AudioQualityPill(badge = album.qualityBadge)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        MusicActionPillRow(
                            onPlayClick = { onPlayTracks(allTracks, 0, false) },
                            onShuffleClick = { onPlayTracks(allTracks, 0, true) },
                            playEnabled = allTracks.isNotEmpty(),
                            modifier = Modifier.widthIn(max = 540.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(thickness = 0.7.dp, color = colors.divider.copy(alpha = 0.45f))
                    }
                }

                detail.tracksByDisc.forEach { (discNum, discTracks) ->
                    if (multiDisc) {
                        item(key = "disc_header_$discNum") {
                            Text(
                                text = "Disc $discNum",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenMargin, vertical = 10.dp)
                                    .testTag("album_disc_header_$discNum")
                            )
                        }
                    }
                    itemsIndexed(discTracks, key = { _, t -> t.uriString }) { idx, track ->
                        val flatIndex = allTracks.indexOfFirst { it.uriString == track.uriString }.coerceAtLeast(0)
                        MusicTrackRow(
                            track = track,
                            trackNumber = if (track.trackNumber > 0) track.trackNumber else idx + 1,
                            showArtwork = false,
                            isPlayingNow = track.uriString == currentPlayingUri,
                            onClick = { onPlayTracks(allTracks, flatIndex, false) },
                            onMoreClick = { onTrackMoreClick(track) },
                            modifier = Modifier.testTag("album_track_$flatIndex")
                        )
                    }
                }

                // Album duration summary footer
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin, vertical = 16.dp)
                    ) {
                        HorizontalDivider(thickness = 0.7.dp, color = colors.divider.copy(alpha = 0.35f))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${album.trackCount} songs, ${formatCollectionDuration(album.totalDurationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // More by Artist carousel
                if (detail.moreByArtist.isNotEmpty()) {
                    item {
                        SectionCarouselHeader(title = "More by ${album.artistName}")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(detail.moreByArtist, key = { it.id }) { moreAlbum ->
                                AlbumGridCard(
                                    album = moreAlbum,
                                    onClick = { onOpenAlbum(moreAlbum.id) },
                                    modifier = Modifier.width(152.dp)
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
            backTestTag = "album_detail_back",
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Artist detail page: large circular artist hero, Play/Shuffle/Follow actions, Top Songs,
 * Latest Release, Albums, Singles & EPs, Appears On, and Similar Artists.
 */
@Composable
fun ArtistDetailScreen(
    detail: ArtistDetail?,
    currentPlayingUri: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onToggleFollow: (artistId: String, artistName: String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("artist_detail_screen")
    ) {
        if (detail == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                VesperEmptyStateView(
                    icon = Icons.Rounded.MusicNote,
                    title = "Artist Not Found",
                    subtitle = "No indexed audio tracks currently match this artist."
                )
            }
        } else {
            val artist = detail.artist
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = statusTop + 20.dp, bottom = bottomPad),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin)
                    ) {
                        ArtistAvatarBox(
                            artworkPath = artist.primaryArtworkPath,
                            artistName = artist.name,
                            modifier = Modifier.size(164.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${artist.albumCount} albums • ${artist.trackCount} songs • ${formatCollectionDuration(detail.totalDurationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        MusicActionPillRow(
                            onPlayClick = { onPlayTracks(detail.topTracks, 0, false) },
                            onShuffleClick = { onPlayTracks(detail.topTracks, 0, true) },
                            playEnabled = detail.topTracks.isNotEmpty(),
                            extraAction = {
                                Button(
                                    onClick = { onToggleFollow(artist.id, artist.name) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (artist.isFollowed) colors.accentContainer else colors.panelElevated,
                                        contentColor = if (artist.isFollowed) colors.accent else colors.textPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("artist_follow_button")
                                ) {
                                    Icon(
                                        imageVector = if (artist.isFollowed) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(if (artist.isFollowed) R.string.action_following else R.string.action_follow),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            },
                            modifier = Modifier.widthIn(max = 560.dp)
                        )
                    }
                }

                if (detail.latestAlbum != null) {
                    val latest = detail.latestAlbum
                    item {
                        SectionCarouselHeader(title = "Latest Release")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenMargin)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.panel)
                                .border(0.7.dp, colors.divider.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
                                .clickable { onOpenAlbum(latest.id) }
                                .padding(10.dp)
                                .testTag("artist_latest_release_card")
                        ) {
                            AlbumArtworkTile(
                                artworkPath = latest.artworkPath,
                                albumTitle = latest.title,
                                cornerRadius = 10.dp,
                                modifier = Modifier.size(74.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (latest.year > 0) {
                                    Text(
                                        text = latest.year.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent
                                    )
                                }
                                Text(
                                    text = latest.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${latest.trackCount} songs • ${formatCollectionDuration(latest.totalDurationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (detail.topTracks.isNotEmpty()) {
                    item { SectionCarouselHeader(title = "Top Songs") }
                    itemsIndexed(detail.topTracks.take(10), key = { _, t -> t.uriString }) { idx, track ->
                        MusicTrackRow(
                            track = track,
                            isPlayingNow = track.uriString == currentPlayingUri,
                            onClick = { onPlayTracks(detail.topTracks, idx, false) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                }

                if (detail.albums.isNotEmpty()) {
                    item {
                        SectionCarouselHeader(title = "Albums")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(detail.albums, key = { it.id }) { album ->
                                AlbumGridCard(album = album, onClick = { onOpenAlbum(album.id) }, modifier = Modifier.width(152.dp))
                            }
                        }
                    }
                }

                if (detail.singlesAndEps.isNotEmpty()) {
                    item {
                        SectionCarouselHeader(title = "Singles & EPs")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(detail.singlesAndEps, key = { it.id }) { ep ->
                                AlbumGridCard(album = ep, onClick = { onOpenAlbum(ep.id) }, modifier = Modifier.width(152.dp))
                            }
                        }
                    }
                }

                if (detail.appearsOn.isNotEmpty()) {
                    item {
                        SectionCarouselHeader(title = "Appears On")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(detail.appearsOn, key = { it.id }) { comp ->
                                AlbumGridCard(album = comp, onClick = { onOpenAlbum(comp.id) }, modifier = Modifier.width(152.dp))
                            }
                        }
                    }
                }

                if (detail.similarArtists.isNotEmpty()) {
                    item {
                        SectionCarouselHeader(title = "Similar in Your Library")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(detail.similarArtists, key = { it.id }) { similar ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(108.dp)
                                        .clip(vesperMediaCardShape(14.dp))
                                        .clickable { onOpenArtist(similar.id) }
                                        .padding(4.dp)
                                ) {
                                    ArtistAvatarBox(
                                        artworkPath = similar.primaryArtworkPath,
                                        artistName = similar.name,
                                        modifier = Modifier.size(96.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = similar.name,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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
            backTestTag = "artist_detail_back",
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Playlist detail screen with automatic 2x2 collage cover, Play/Shuffle, Add Tracks picker,
 * Rename/Edit, Reorder mode, Remove with Undo, and Delete confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlist: Playlist?,
    tracks: List<Track>,
    allLibraryTracks: List<Track>,
    currentPlayingUri: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onAddTracks: (List<String>) -> Unit,
    onReorderTracks: (List<String>) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: () -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)

    var isReorderMode by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddTracksSheet by remember { mutableStateOf(false) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("playlist_detail_screen")
    ) {
        if (playlist == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                VesperEmptyStateView(
                    icon = Icons.Rounded.MusicNote,
                    title = "Playlist Not Found",
                    subtitle = "This playlist may have been deleted."
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = statusTop + 20.dp, bottom = bottomPad),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin)
                    ) {
                        PlaylistCollageArtwork(
                            coverPath = playlist.coverPath,
                            collagePaths = playlist.collageArtworkPaths,
                            contentDescription = playlist.name,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.size(216.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (playlist.isSmart) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (playlist.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = playlist.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${tracks.size} songs • ${formatCollectionDuration(playlist.totalDurationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        MusicActionPillRow(
                            onPlayClick = { onPlayTracks(tracks, 0, false) },
                            onShuffleClick = { onPlayTracks(tracks, 0, true) },
                            playEnabled = tracks.isNotEmpty(),
                            modifier = Modifier.widthIn(max = 540.dp)
                        )
                        if (!playlist.isSmart) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { showAddTracksSheet = true },
                                    modifier = Modifier.testTag("playlist_add_tracks_button")
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Songs", color = colors.accent)
                                }
                                if (tracks.size >= 2) {
                                    TextButton(
                                        onClick = { isReorderMode = !isReorderMode },
                                        modifier = Modifier.testTag("playlist_reorder_toggle")
                                    ) {
                                        Icon(
                                            if (isReorderMode) Icons.Rounded.Check else Icons.Rounded.Reorder,
                                            null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            stringResource(if (isReorderMode) R.string.action_done else R.string.action_reorder),
                                            color = colors.accent
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.7.dp, color = colors.divider.copy(alpha = 0.45f))
                    }
                }

                if (tracks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenMargin, vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VesperEmptyStateView(
                                icon = Icons.Rounded.MusicNote,
                                title = "No Songs in This Playlist",
                                subtitle = if (playlist.isSmart) "Play and rate tracks to automatically populate this smart playlist." else "Tap Add Songs above to curate your playlist.",
                                actionLabel = if (playlist.isSmart) null else "Add Songs",
                                onAction = if (playlist.isSmart) null else ({ showAddTracksSheet = true })
                            )
                        }
                    }
                } else {
                    itemsIndexed(tracks, key = { idx, t -> "${t.uriString}_$idx" }) { idx, track ->
                        MusicTrackRow(
                            track = track,
                            isPlayingNow = track.uriString == currentPlayingUri,
                            isReorderMode = isReorderMode && !playlist.isSmart,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < tracks.lastIndex,
                            onMoveUp = {
                                if (idx > 0) {
                                    val reordered = tracks.map { it.uriString }.toMutableList()
                                    val moved = reordered.removeAt(idx)
                                    reordered.add(idx - 1, moved)
                                    onReorderTracks(reordered)
                                }
                            },
                            onMoveDown = {
                                if (idx < tracks.lastIndex) {
                                    val reordered = tracks.map { it.uriString }.toMutableList()
                                    val moved = reordered.removeAt(idx)
                                    reordered.add(idx + 1, moved)
                                    onReorderTracks(reordered)
                                }
                            },
                            onClick = { onPlayTracks(tracks, idx, false) },
                            onMoreClick = { onTrackMoreClick(track) },
                            modifier = Modifier.testTag("playlist_track_$idx")
                        )
                    }
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "playlist_detail_back",
            trailing = if (playlist != null && !playlist.isSmart) {
                {
                    VesperFloatingCapsuleBar {
                        VesperFloatingCapsuleIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.action_rename_playlist),
                            onClick = { showEditDialog = true },
                            testTag = "playlist_edit_button"
                        )
                        VesperFloatingCapsuleIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete_playlist),
                            tint = colors.error,
                            onClick = { showDeleteConfirm = true },
                            testTag = "playlist_delete_button"
                        )
                    }
                }
            } else {
                null
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showEditDialog && playlist != null) {
        CreateEditPlaylistDialog(
            dialogTitle = stringResource(R.string.action_rename_playlist),
            initialName = playlist.name,
            initialDescription = playlist.description,
            confirmLabel = "Save",
            onDismiss = { showEditDialog = false },
            onConfirm = { newName, newDesc ->
                onRenamePlaylist(newName, newDesc)
                showEditDialog = false
            }
        )
    }

    if (showDeleteConfirm && playlist != null) {
        val deleteSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDeleteConfirm = false },
            sheetState = deleteSheetState,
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
                    text = "Delete \"${playlist.name}\"?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Your audio files remain safe on device storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = { showDeleteConfirm = false },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                    }
                    Button(
                        onClick = {
                            showDeleteConfirm = false
                            onDeletePlaylist()
                            onBack()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("confirm_delete_playlist_button")
                    ) {
                        Text("Delete")
                    }
                }
            }
        }
    }

    if (showAddTracksSheet && playlist != null) {
        val existingSet = remember(tracks) { tracks.map { it.uriString }.toSet() }
        val candidates = remember(allLibraryTracks, existingSet) {
            allLibraryTracks.filterNot { it.uriString in existingSet }
        }
        var selectedUris by remember(showAddTracksSheet) { mutableStateOf(setOf<String>()) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showAddTracksSheet = false },
            sheetState = sheetState,
            containerColor = colors.panel,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = { SheetDragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .padding(horizontal = spacing.lg)
                    .padding(bottom = spacing.lg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Songs", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    TextButton(
                        enabled = selectedUris.isNotEmpty(),
                        onClick = {
                            onAddTracks(selectedUris.toList())
                            showAddTracksSheet = false
                        },
                        modifier = Modifier.testTag("confirm_add_tracks_button")
                    ) {
                        Text("Add (${selectedUris.size})", color = colors.accent)
                    }
                }
                if (candidates.isEmpty()) {
                    Text(
                        text = "All indexed songs are already in this playlist.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                        items(candidates, key = { it.uriString }) { candidate ->
                            val checked = candidate.uriString in selectedUris
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clickable {
                                        selectedUris = if (checked) selectedUris - candidate.uriString else selectedUris + candidate.uriString
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedUris = if (checked) selectedUris - candidate.uriString else selectedUris + candidate.uriString
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(candidate.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(candidate.artistName, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Genre / Mood detail screen showing related Albums, Artists, and Songs.
 */
@Composable
fun GenreDetailScreen(
    detail: GenreDetail?,
    currentPlayingUri: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val chromeVisible = rememberFloatingChromeVisible(listState)

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shellOffset = vesperShellBottomOffset(hasLeftSidebar = hasLeftSidebar, hasMiniPlayer = hasMiniPlayer)
    val bottomPad = navBottom + shellOffset + 84.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("genre_detail_screen")
    ) {
        if (detail == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                VesperEmptyStateView(
                    icon = Icons.Rounded.MusicNote,
                    title = "Genre Not Found",
                    subtitle = "No indexed tracks currently match this genre."
                )
            }
        } else {
            val genre = detail.genre
            val accent = genreAccentColor(genre.accentSeed)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = statusTop + 20.dp, bottom = bottomPad),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), colors.panel))
                            )
                            .border(0.7.dp, colors.divider.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = genre.name,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${genre.trackCount} songs • ${genre.albumCount} albums • ${detail.artists.size} artists",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        MusicActionPillRow(
                            onPlayClick = { onPlayTracks(detail.tracks, 0, false) },
                            onShuffleClick = { onPlayTracks(detail.tracks, 0, true) },
                            playEnabled = detail.tracks.isNotEmpty()
                        )
                    }
                }

                if (detail.albums.isNotEmpty()) {
                    item {
                        SectionCarouselHeader(title = "Albums")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(detail.albums, key = { it.id }) { album ->
                                AlbumGridCard(album = album, onClick = { onOpenAlbum(album.id) }, modifier = Modifier.width(152.dp))
                            }
                        }
                    }
                }

                if (detail.artists.isNotEmpty()) {
                    item {
                        SectionCarouselHeader(title = "Artists")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screenMargin),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(detail.artists, key = { it.id }) { artist ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(104.dp)
                                        .clip(vesperMediaCardShape(14.dp))
                                        .clickable { onOpenArtist(artist.id) }
                                        .padding(4.dp)
                                ) {
                                    ArtistAvatarBox(artist.primaryArtworkPath, artist.name, Modifier.size(92.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (detail.tracks.isNotEmpty()) {
                    item { SectionCarouselHeader(title = "Songs") }
                    itemsIndexed(detail.tracks, key = { _, t -> t.uriString }) { idx, track ->
                        MusicTrackRow(
                            track = track,
                            isPlayingNow = track.uriString == currentPlayingUri,
                            onClick = { onPlayTracks(detail.tracks, idx, false) },
                            onMoreClick = { onTrackMoreClick(track) }
                        )
                    }
                }
            }
        }

        VesperBottomFloatingBar(
            visible = chromeVisible,
            bottomExtraPadding = shellOffset,
            onBack = onBack,
            backTestTag = "genre_detail_back",
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
internal fun SectionCarouselHeader(title: String) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = spacing.screenMargin, end = spacing.screenMargin, top = 22.dp, bottom = 10.dp)
    )
}
