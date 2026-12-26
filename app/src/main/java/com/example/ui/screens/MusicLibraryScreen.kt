package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Album
import com.example.data.Artist
import com.example.data.Genre
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryLogic
import com.example.data.LibrarySortOrder
import com.example.data.Playlist
import com.example.data.RecentMediaEntity
import com.example.data.Track
import com.example.ui.MusicLibrarySection
import com.example.ui.components.AlbumArtworkTile
import com.example.ui.components.ArtistAvatarBox
import com.example.ui.components.AudioQualityPill
import com.example.ui.components.CreateEditPlaylistDialog
import com.example.ui.components.LibrarySortSheet
import com.example.ui.components.MusicActionPillRow
import com.example.ui.components.MusicArtworkBox
import com.example.ui.components.MusicTrackRow
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.VesperFloatingGlassHeader
import com.example.ui.components.VesperEmptyStateView
import com.example.ui.components.VesperShimmerPlaceholder
import com.example.ui.components.formatTrackTime
import com.example.ui.components.genreAccentColor
import com.example.ui.theme.VesperTheme
import java.util.Locale

private data class LibraryCategoryRowSpec(
    val section: MusicLibrarySection,
    val titleRes: Int,
    val icon: ImageVector,
    val count: Int
)

/**
 * Apple Music-inspired Library hub keeping Vesper's exact solid/elevated surface aesthetic:
 * category list with live counts + Recently Added artwork grid below.
 */
@Composable
fun MusicLibraryHubScreen(
    tracks: List<Track>,
    artists: List<Artist>,
    albums: List<Album>,
    genres: List<Genre>,
    playlists: List<Playlist>,
    folders: List<LibraryFolderEntity>,
    recentMedia: List<RecentMediaEntity>,
    isLibraryLoaded: Boolean,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onOpenSection: (MusicLibrarySection) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onCreatePlaylist: (name: String, description: String) -> Unit,
    onAutoScanStorage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit = {},
    onOpenDuplicateFinder: () -> Unit = {},
    onOpenPrivateVault: () -> Unit = {},
    onOpenWifiTransfer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12 }
    }
    var showCreatePlaylist by rememberSaveable { mutableStateOf(false) }

    val favoritesCount = remember(tracks) { tracks.count { it.isFavorite } }
    val recentAlbums = remember(tracks, albums) {
        val newestByAlbum = tracks.groupBy { it.albumId }
            .mapValues { (_, list) -> list.maxOf { maxOf(it.dateAddedMs, it.dateModifiedMs) } }
        albums.sortedByDescending { newestByAlbum[it.id] ?: 0L }.take(12)
    }

    val categories = remember(playlists.size, artists.size, albums.size, tracks.size, genres.size, folders.size, favoritesCount, recentMedia.size) {
        listOf(
            LibraryCategoryRowSpec(MusicLibrarySection.PLAYLISTS, R.string.library_section_playlists, Icons.AutoMirrored.Rounded.QueueMusic, playlists.size),
            LibraryCategoryRowSpec(MusicLibrarySection.ARTISTS, R.string.library_section_artists, Icons.Rounded.Person, artists.size),
            LibraryCategoryRowSpec(MusicLibrarySection.ALBUMS, R.string.library_section_albums, Icons.Rounded.Album, albums.size),
            LibraryCategoryRowSpec(MusicLibrarySection.SONGS, R.string.library_section_songs, Icons.Rounded.MusicNote, tracks.size),
            LibraryCategoryRowSpec(MusicLibrarySection.GENRES, R.string.library_section_genres, Icons.Rounded.Style, genres.size),
            LibraryCategoryRowSpec(MusicLibrarySection.FOLDERS, R.string.library_section_folders, Icons.Rounded.Folder, folders.size),
            LibraryCategoryRowSpec(MusicLibrarySection.FAVORITES, R.string.library_section_favorites, Icons.Rounded.Favorite, favoritesCount),
            LibraryCategoryRowSpec(MusicLibrarySection.HISTORY, R.string.library_section_history, Icons.Rounded.History, recentMedia.size)
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("music_library_hub")
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomPad = when {
            hasLeftSidebar && hasMiniPlayer -> 112.dp + navBottom
            hasLeftSidebar -> spacing.xl + navBottom
            hasMiniPlayer -> 184.dp + navBottom
            else -> 108.dp + navBottom
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = statusTop + 76.dp,
                bottom = bottomPad
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            // Crisp category rows
            itemsIndexed(categories, key = { _, cat -> cat.section.name }) { idx, cat ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1080.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clickable { onOpenSection(cat.section) }
                                .padding(horizontal = spacing.screenMargin, vertical = 10.dp)
                                .testTag("library_cat_${cat.section.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(cat.titleRes),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (cat.count > 0) {
                                Text(
                                    text = cat.count.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (idx < categories.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = colors.divider.copy(alpha = 0.4f),
                                modifier = Modifier.padding(start = spacing.screenMargin + 36.dp, end = spacing.screenMargin)
                            )
                        }
                    }
                }
            }

            item(key = "tools_section_spacer") {
                Spacer(modifier = Modifier.height(spacing.lg))
            }

            item(key = "tools_and_insights") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1080.dp)
                            .padding(horizontal = spacing.screenMargin)
                            .testTag("library_tools_section")
                    ) {
                        Text(
                            text = stringResource(R.string.library_tools_section),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_stats),
                                icon = Icons.Rounded.BarChart,
                                onClick = onOpenStats,
                                testTag = "library_tool_stats",
                                modifier = Modifier.weight(1f)
                            )
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_duplicates),
                                icon = Icons.Rounded.FilterNone,
                                onClick = onOpenDuplicateFinder,
                                testTag = "library_tool_duplicates",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_vault),
                                icon = Icons.Rounded.Lock,
                                onClick = onOpenPrivateVault,
                                testTag = "library_tool_vault",
                                modifier = Modifier.weight(1f)
                            )
                            LibraryToolTile(
                                title = stringResource(R.string.library_tool_wifi),
                                icon = Icons.Rounded.Wifi,
                                onClick = onOpenWifiTransfer,
                                testTag = "library_tool_wifi",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(spacing.xl))
            }

            // Loading skeleton or empty state or Recently Added artwork grid
            if (!isLibraryLoaded) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin)
                    ) {
                        repeat(2) {
                            VesperShimmerPlaceholder(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            } else if (recentAlbums.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenMargin),
                        contentAlignment = Alignment.Center
                    ) {
                        VesperEmptyStateView(
                            icon = Icons.Rounded.LibraryMusic,
                            title = "Your Music Library is Ready",
                            subtitle = "Scan your device storage to organize your songs into albums, artists, playlists, and genres.",
                            actionLabel = "Scan Music Storage",
                            onAction = onAutoScanStorage,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.library_section_recently_added),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1080.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                        )
                    }
                }

                val chunked = recentAlbums.chunked(columns)
                items(chunked) { rowAlbums ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1080.dp)
                                .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                        ) {
                            rowAlbums.forEach { album ->
                                AlbumGridCard(
                                    album = album,
                                    onClick = { onOpenAlbum(album.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowAlbums.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        VesperFloatingGlassHeader(
            title = stringResource(R.string.dock_library),
            isScrolled = isScrolled,
            actions = {
                IconButton(
                    onClick = { showCreatePlaylist = true },
                    modifier = Modifier.testTag("library_new_playlist_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_new_playlist),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("header_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            headerTestTag = "library_hub_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showCreatePlaylist) {
        CreateEditPlaylistDialog(
            dialogTitle = stringResource(R.string.action_new_playlist),
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreatePlaylist = false
            }
        )
    }
}

/**
 * Full-featured Library sub-page screen for Playlists, Artists, Albums, Songs, Genres,
 * Folders, Downloads, Recently Added, Favorites, and Listening History.
 */
@Composable
fun MusicLibrarySectionScreen(
    section: MusicLibrarySection,
    tracks: List<Track>,
    artists: List<Artist>,
    albums: List<Album>,
    genres: List<Genre>,
    playlists: List<Playlist>,
    folders: List<LibraryFolderEntity>,
    hiddenFolderKeys: Set<String>,
    recentMedia: List<RecentMediaEntity>,
    currentPlayingUri: String?,
    hasLeftSidebar: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onSetFolderHidden: (String, Boolean) -> Unit,
    onOpenRecent: (RecentMediaEntity) -> Unit,
    onClearHistory: () -> Unit,
    onBatchAddToPlaylist: (List<String>) -> Unit = {},
    onBatchMoveToVault: (List<String>) -> Unit = {},
    onBatchRemoveTracks: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current

    var query by rememberSaveable(section) { mutableStateOf("") }
    var searchOpen by rememberSaveable(section) { mutableStateOf(false) }
    var sortOrder by rememberSaveable(section) { mutableStateOf(LibrarySortOrder.NAME_ASC) }
    var isGridView by rememberSaveable(section) {
        mutableStateOf(
            section == MusicLibrarySection.ALBUMS ||
                section == MusicLibrarySection.GENRES ||
                section == MusicLibrarySection.PLAYLISTS
        )
    }
    var showSortSheet by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var isSelectionMode by remember(section) { mutableStateOf(false) }
    var selectedUris by remember(section) { mutableStateOf(emptySet<String>()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedUris = emptySet()
        } else {
            onBack()
        }
    })

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12 }
    }

    val titleRes = when (section) {
        MusicLibrarySection.PLAYLISTS -> R.string.library_section_playlists
        MusicLibrarySection.ARTISTS -> R.string.library_section_artists
        MusicLibrarySection.ALBUMS -> R.string.library_section_albums
        MusicLibrarySection.SONGS -> R.string.library_section_songs
        MusicLibrarySection.GENRES -> R.string.library_section_genres
        MusicLibrarySection.FOLDERS -> R.string.library_section_folders
        MusicLibrarySection.FAVORITES -> R.string.library_section_favorites
        MusicLibrarySection.HISTORY -> R.string.library_section_history
    }

    val supportsGridToggle = section in setOf(
        MusicLibrarySection.PLAYLISTS,
        MusicLibrarySection.ARTISTS,
        MusicLibrarySection.ALBUMS,
        MusicLibrarySection.GENRES
    )
    val supportsSort = section in setOf(
        MusicLibrarySection.SONGS,
        MusicLibrarySection.ALBUMS,
        MusicLibrarySection.ARTISTS,
        MusicLibrarySection.FAVORITES
    )
    val supportsMultiSelect = section == MusicLibrarySection.SONGS || section == MusicLibrarySection.FAVORITES

    val q = query.trim().lowercase(Locale.US)
    val filteredTracks = remember(tracks, section, q, sortOrder) {
        val base = when (section) {
            MusicLibrarySection.FAVORITES -> tracks.filter { it.isFavorite }
            else -> tracks
        }
        val matching = if (q.isEmpty()) base else base.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.artistName.lowercase(Locale.US).contains(q) ||
                it.albumName.lowercase(Locale.US).contains(q)
        }
        sortTrackList(matching, sortOrder)
    }

    val filteredAlbums = remember(albums, q, sortOrder) {
        val base = if (q.isEmpty()) albums else albums.filter {
            it.title.lowercase(Locale.US).contains(q) || it.artistName.lowercase(Locale.US).contains(q)
        }
        when (sortOrder) {
            LibrarySortOrder.NAME_ASC -> base.sortedBy { it.title.lowercase(Locale.US) }
            LibrarySortOrder.NAME_DESC -> base.sortedByDescending { it.title.lowercase(Locale.US) }
            LibrarySortOrder.DATE_NEWEST -> base.sortedByDescending { it.year }
            LibrarySortOrder.DURATION_DESC -> base.sortedByDescending { it.totalDurationMs }
            LibrarySortOrder.SIZE_DESC, LibrarySortOrder.PLAY_COUNT_DESC -> base.sortedByDescending { it.trackCount }
        }
    }

    val filteredArtists = remember(artists, q, sortOrder) {
        val base = if (q.isEmpty()) artists else artists.filter { it.name.lowercase(Locale.US).contains(q) }
        when (sortOrder) {
            LibrarySortOrder.NAME_DESC -> base.sortedByDescending { it.name.lowercase(Locale.US) }
            LibrarySortOrder.PLAY_COUNT_DESC -> base.sortedByDescending { it.totalPlayCount }
            else -> base.sortedBy { it.name.lowercase(Locale.US) }
        }
    }

    val filteredPlaylists = remember(playlists, q) {
        if (q.isEmpty()) playlists else playlists.filter { it.name.lowercase(Locale.US).contains(q) }
    }

    val filteredGenres = remember(genres, q) {
        if (q.isEmpty()) genres else genres.filter { it.name.lowercase(Locale.US).contains(q) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("library_section_${section.name.lowercase()}")
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val topPad = statusTop + if (searchOpen) 136.dp else 76.dp
        val bottomPad = when {
            hasLeftSidebar && hasMiniPlayer -> 112.dp + navBottom
            hasLeftSidebar -> spacing.xl + navBottom
            hasMiniPlayer -> 184.dp + navBottom
            else -> 108.dp + navBottom
        }

        when (section) {
            MusicLibrarySection.PLAYLISTS -> {
                if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = topPad, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            CreatePlaylistGridTile(onClick = { showCreatePlaylist = true })
                        }
                        items(filteredPlaylists, key = { it.id }) { pl ->
                            PlaylistGridCard(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable { showCreatePlaylist = true }
                                    .padding(horizontal = spacing.screenMargin, vertical = 10.dp)
                                    .testTag("create_playlist_row")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.accentContainer)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = stringResource(R.string.action_new_playlist),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.accent
                                )
                            }
                        }
                        items(filteredPlaylists, key = { it.id }) { pl ->
                            PlaylistListRow(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                        }
                    }
                }
            }

            MusicLibrarySection.ARTISTS -> {
                if (filteredArtists.isEmpty()) {
                    CenteredEmptySection(Icons.Rounded.Person, "No Artists Found", "Indexed music with artist metadata will appear here.", topPad, bottomPad)
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = topPad, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredArtists, key = { it.id }) { artist ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenArtist(artist.id) }
                                    .padding(4.dp)
                                    .testTag("artist_card_${artist.id}")
                            ) {
                                ArtistAvatarBox(
                                    artworkPath = artist.primaryArtworkPath,
                                    artistName = artist.name,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${artist.trackCount} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredArtists, key = { it.id }) { artist ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 66.dp)
                                    .clickable { onOpenArtist(artist.id) }
                                    .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                    .testTag("artist_row_${artist.id}")
                            ) {
                                ArtistAvatarBox(
                                    artworkPath = artist.primaryArtworkPath,
                                    artistName = artist.name,
                                    modifier = Modifier.size(50.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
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
                                if (artist.isFollowed) {
                                    Text(
                                        text = stringResource(R.string.action_following),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textMuted)
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.ALBUMS -> {
                if (filteredAlbums.isEmpty()) {
                    CenteredEmptySection(Icons.Rounded.Album, "No Albums Found", "Scan local audio folders to browse your albums.", topPad, bottomPad)
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = topPad, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredAlbums, key = { it.id }) { album ->
                            AlbumGridCard(album = album, onClick = { onOpenAlbum(album.id) })
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredAlbums, key = { it.id }) { album ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 68.dp)
                                    .clickable { onOpenAlbum(album.id) }
                                    .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                                    .testTag("album_row_${album.id}")
                            ) {
                                AlbumArtworkTile(
                                    artworkPath = album.artworkPath,
                                    albumTitle = album.title,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = album.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(album.artistName)
                                            if (album.year > 0) append(" • ${album.year}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                AudioQualityPill(badge = album.qualityBadge)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textMuted)
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.GENRES -> {
                if (filteredGenres.isEmpty()) {
                    CenteredEmptySection(Icons.Rounded.Style, "No Genres Yet", "Audio files with genre tags will be organized here.", topPad, bottomPad)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (isGridView) columns else 1),
                        contentPadding = PaddingValues(start = spacing.screenMargin, end = spacing.screenMargin, top = topPad, bottom = bottomPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredGenres, key = { it.id }) { genre ->
                            val tint = genreAccentColor(genre.accentSeed)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isGridView) 96.dp else 68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(tint.copy(alpha = 0.24f), colors.panelElevated)
                                        )
                                    )
                                    .border(0.7.dp, colors.divider.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .clickable { onOpenGenre(genre.id) }
                                    .padding(14.dp)
                                    .testTag("genre_card_${genre.id}")
                            ) {
                                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                    Text(
                                        text = genre.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${genre.trackCount} songs • ${genre.albumCount} albums",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.FOLDERS -> {
                val tracksByFolder = remember(tracks) { tracks.groupBy { it.folderKey } }
                val visibleFolders = remember(folders, hiddenFolderKeys) {
                    folders.filterNot { it.treeUriString in hiddenFolderKeys }
                }
                val hiddenFolders = remember(folders, hiddenFolderKeys) {
                    folders.filter { it.treeUriString in hiddenFolderKeys }
                }
                if (folders.isEmpty()) {
                    CenteredEmptySection(Icons.Rounded.Folder, "No Audio Folders", "Scan storage to browse, play, shuffle, or hide folders.", topPad, bottomPad)
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(visibleFolders, key = { it.treeUriString }) { folder ->
                            val folderTracks = tracksByFolder[folder.treeUriString].orEmpty()
                            LibraryFolderManageRow(
                                folder = folder,
                                audioCount = folderTracks.size,
                                isHidden = false,
                                onPlay = { if (folderTracks.isNotEmpty()) onPlayTracks(folderTracks, 0, false) },
                                onShuffle = { if (folderTracks.isNotEmpty()) onPlayTracks(folderTracks, 0, true) },
                                onToggleHidden = { onSetFolderHidden(folder.treeUriString, true) }
                            )
                        }
                        if (hiddenFolders.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Hidden Folders",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = spacing.screenMargin, vertical = 12.dp)
                                )
                            }
                            items(hiddenFolders, key = { "hidden_${it.treeUriString}" }) { folder ->
                                LibraryFolderManageRow(
                                    folder = folder,
                                    audioCount = folder.itemCount,
                                    isHidden = true,
                                    onPlay = {},
                                    onShuffle = {},
                                    onToggleHidden = { onSetFolderHidden(folder.treeUriString, false) }
                                )
                            }
                        }
                    }
                }
            }

            MusicLibrarySection.HISTORY -> {
                if (recentMedia.isEmpty()) {
                    CenteredEmptySection(Icons.Rounded.History, "No Listening History", "Tracks and videos you play will appear here unless Private Session is active.", topPad, bottomPad)
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.screenMargin, vertical = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { showClearHistoryConfirm = true }) {
                                    Text("Clear History", color = colors.accent)
                                }
                            }
                        }
                        items(recentMedia, key = { it.uriString }) { recent ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable { onOpenRecent(recent) }
                                    .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.History, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recent.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${recent.mediaKind} • ${formatTrackTime(recent.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SONGS, FAVORITES
            else -> {
                if (filteredTracks.isEmpty()) {
                    val emptyMsg = when (section) {
                        MusicLibrarySection.FAVORITES -> "Tap the heart on any song to build your Favorites."
                        else -> "No matching songs found in your library."
                    }
                    CenteredEmptySection(Icons.Rounded.MusicNote, "No Songs Yet", emptyMsg, topPad, bottomPad)
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            top = topPad,
                            bottom = bottomPad + if (isSelectionMode) 88.dp else 0.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (!isSelectionMode) {
                            item {
                                MusicActionPillRow(
                                    onPlayClick = { onPlayTracks(filteredTracks, 0, false) },
                                    onShuffleClick = { onPlayTracks(filteredTracks, 0, true) },
                                    modifier = Modifier.padding(horizontal = spacing.screenMargin, vertical = 10.dp)
                                )
                            }
                        }
                        itemsIndexed(filteredTracks, key = { _, t -> t.uriString }) { idx, track ->
                            if (isSelectionMode) {
                                val isChecked = track.uriString in selectedUris
                                val toggleTrack = {
                                    selectedUris = if (isChecked) {
                                        selectedUris - track.uriString
                                    } else {
                                        selectedUris + track.uriString
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = toggleTrack)
                                        .padding(start = 8.dp)
                                        .testTag("section_track_select_$idx")
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { toggleTrack() },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = colors.accent,
                                            checkmarkColor = colors.onAccent,
                                            uncheckedColor = colors.textSecondary
                                        )
                                    )
                                    MusicTrackRow(
                                        track = track,
                                        isPlayingNow = track.uriString == currentPlayingUri,
                                        onClick = toggleTrack,
                                        onMoreClick = { onTrackMoreClick(track) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                MusicTrackRow(
                                    track = track,
                                    isPlayingNow = track.uriString == currentPlayingUri,
                                    onClick = { onPlayTracks(filteredTracks, idx, false) },
                                    onMoreClick = { onTrackMoreClick(track) },
                                    modifier = Modifier.testTag("section_track_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isSelectionMode && supportsMultiSelect) {
            val selectedTracks = remember(filteredTracks, selectedUris) {
                filteredTracks.filter { it.uriString in selectedUris }
            }
            val selectedList = remember(selectedTracks) { selectedTracks.map { it.uriString } }
            Surface(
                color = colors.panel,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = spacing.screenMargin,
                        end = spacing.screenMargin,
                        bottom = navBottom + if (hasMiniPlayer) 82.dp else 16.dp
                    )
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .border(0.8.dp, colors.divider.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .testTag("library_multiselect_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        enabled = selectedTracks.isNotEmpty(),
                        onClick = {
                            onPlayTracks(selectedTracks, 0, false)
                            isSelectionMode = false
                            selectedUris = emptySet()
                        },
                        modifier = Modifier.testTag("batch_action_play")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play selected",
                            tint = if (selectedTracks.isNotEmpty()) colors.accent else colors.textMuted
                        )
                    }
                    IconButton(
                        enabled = selectedList.isNotEmpty(),
                        onClick = {
                            onBatchAddToPlaylist(selectedList)
                            isSelectionMode = false
                            selectedUris = emptySet()
                        },
                        modifier = Modifier.testTag("batch_action_playlist")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Add selected to playlist",
                            tint = if (selectedList.isNotEmpty()) colors.textPrimary else colors.textMuted
                        )
                    }
                    IconButton(
                        enabled = selectedTracks.isNotEmpty(),
                        onClick = {
                            val summary = selectedTracks.joinToString("\n") { "${it.title} — ${it.artistName}" }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share tracks"))
                            }
                        },
                        modifier = Modifier.testTag("batch_action_share")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share selected",
                            tint = if (selectedTracks.isNotEmpty()) colors.textPrimary else colors.textMuted
                        )
                    }
                    IconButton(
                        enabled = selectedList.isNotEmpty(),
                        onClick = {
                            onBatchMoveToVault(selectedList)
                            isSelectionMode = false
                            selectedUris = emptySet()
                        },
                        modifier = Modifier.testTag("batch_action_vault")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.action_move_to_vault),
                            tint = if (selectedList.isNotEmpty()) colors.textPrimary else colors.textMuted
                        )
                    }
                    IconButton(
                        enabled = selectedList.isNotEmpty(),
                        onClick = { showBatchDeleteConfirm = true },
                        modifier = Modifier.testTag("batch_action_delete")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove selected",
                            tint = if (selectedList.isNotEmpty()) colors.error else colors.textMuted
                        )
                    }
                }
            }
        }

        VesperFloatingGlassHeader(
            title = if (isSelectionMode) {
                stringResource(R.string.library_multiselect_selected_format, selectedUris.size)
            } else {
                stringResource(titleRes)
            },
            isScrolled = isScrolled,
            leadingIsIconButton = true,
            leading = {
                IconButton(
                    onClick = {
                        if (isSelectionMode) {
                            isSelectionMode = false
                            selectedUris = emptySet()
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier.testTag("library_section_back")
                ) {
                    Icon(
                        imageVector = if (isSelectionMode) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.textPrimary
                    )
                }
            },
            actions = {
                if (isSelectionMode) {
                    IconButton(
                        onClick = {
                            selectedUris = if (selectedUris.size == filteredTracks.size) {
                                emptySet()
                            } else {
                                filteredTracks.map { it.uriString }.toSet()
                            }
                        },
                        modifier = Modifier.testTag("library_multiselect_select_all")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelectAll,
                            contentDescription = stringResource(R.string.library_multiselect_select_all),
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    if (supportsMultiSelect && filteredTracks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                isSelectionMode = true
                                selectedUris = emptySet()
                            },
                            modifier = Modifier.testTag("library_songs_multiselect_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = "Select tracks",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                        },
                        modifier = Modifier.testTag("section_search_button")
                    ) {
                        Icon(
                            imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search_library),
                            tint = if (searchOpen) colors.accent else colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (supportsSort) {
                        IconButton(
                            onClick = { showSortSheet = true },
                            modifier = Modifier.testTag("section_sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort",
                                tint = if (sortOrder != LibrarySortOrder.NAME_ASC) colors.accent else colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (supportsGridToggle) {
                        IconButton(
                            onClick = { isGridView = !isGridView },
                            modifier = Modifier.testTag("section_view_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                contentDescription = if (isGridView) "List view" else "Grid view",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            },
            isExpanded = searchOpen && !isSelectionMode,
            expandedContent = {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter ${stringResource(titleRes).lowercase(Locale.US)}…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_search_input")
                )
            },
            headerTestTag = "library_section_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showSortSheet) {
        LibrarySortSheet(
            currentSort = sortOrder,
            onSelectSort = {
                sortOrder = it
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showCreatePlaylist) {
        CreateEditPlaylistDialog(
            dialogTitle = stringResource(R.string.action_new_playlist),
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreatePlaylist = false
            }
        )
    }

    if (showBatchDeleteConfirm) {
        val urisToDelete = selectedUris.toList()
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = colors.panel,
            modifier = Modifier.testTag("library_multiselect_delete_dialog"),
            title = { Text(stringResource(R.string.library_multiselect_delete_title), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.library_multiselect_delete_body, urisToDelete.size), color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onBatchRemoveTracks(urisToDelete)
                        showBatchDeleteConfirm = false
                        isSelectionMode = false
                        selectedUris = emptySet()
                    },
                    modifier = Modifier.testTag("library_multiselect_delete_confirm")
                ) {
                    Text(stringResource(R.string.action_remove), color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            containerColor = colors.panel,
            title = { Text("Clear Listening History?", color = colors.textPrimary) },
            text = { Text("This clears your recently played history inside Vesper.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearHistoryConfirm = false
                }) {
                    Text("Clear", color = colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun LibraryToolTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun AlbumGridCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("album_card_${album.id}")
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
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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
private fun CreatePlaylistGridTile(onClick: () -> Unit) {
    val colors = VesperTheme.colors
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("create_playlist_card")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.panelElevated)
                .border(0.7.dp, colors.divider.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_new_playlist),
                tint = colors.accent,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.action_new_playlist),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.accent,
            maxLines = 1
        )
        Text(
            text = "Custom collection",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
internal fun PlaylistGridCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("playlist_card_${playlist.id}")
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            PlaylistCollageArtwork(
                coverPath = playlist.coverPath,
                collagePaths = playlist.collageArtworkPaths,
                contentDescription = playlist.name,
                modifier = Modifier.fillMaxSize()
            )
            if (playlist.isSmart) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.panel.copy(alpha = 0.88f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Smart playlist",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${playlist.trackCount} songs",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun PlaylistListRow(
    playlist: Playlist,
    onClick: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.screenMargin, vertical = 8.dp)
            .testTag("playlist_row_${playlist.id}")
    ) {
        PlaylistCollageArtwork(
            coverPath = playlist.coverPath,
            collagePaths = playlist.collageArtworkPaths,
            contentDescription = playlist.name,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playlist.isSmart) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                }
            }
            Text(
                text = "${playlist.trackCount} songs",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textMuted)
    }
}

@Composable
private fun LibraryFolderManageRow(
    folder: LibraryFolderEntity,
    audioCount: Int,
    isHidden: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleHidden: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = spacing.screenMargin, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag("library_folder_row_${folder.displayName}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.panelElevated)
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = if (isHidden) colors.textMuted else colors.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.displayName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (isHidden) colors.textSecondary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isHidden) "Hidden from music views" else "$audioCount audio tracks",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        if (!isHidden && audioCount > 0) {
            IconButton(onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play folder", tint = colors.accent)
            }
            IconButton(onClick = onShuffle) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle folder", tint = colors.textSecondary)
            }
        }
        IconButton(
            onClick = onToggleHidden,
            modifier = Modifier.testTag("toggle_hide_folder_${folder.displayName}")
        ) {
            Icon(
                imageVector = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = stringResource(if (isHidden) R.string.action_show_folder else R.string.action_hide_folder),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CenteredEmptySection(
    icon: ImageVector,
    title: String,
    subtitle: String,
    topPad: androidx.compose.ui.unit.Dp,
    bottomPad: androidx.compose.ui.unit.Dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPad, bottom = bottomPad, start = 20.dp, end = 20.dp)
    ) {
        VesperEmptyStateView(
            icon = icon,
            title = title,
            subtitle = subtitle
        )
    }
}

private fun sortTrackList(tracks: List<Track>, sortOrder: LibrarySortOrder): List<Track> {
    return when (sortOrder) {
        LibrarySortOrder.NAME_ASC -> tracks.sortedBy { it.title.lowercase(Locale.US) }
        LibrarySortOrder.NAME_DESC -> tracks.sortedByDescending { it.title.lowercase(Locale.US) }
        LibrarySortOrder.DATE_NEWEST -> tracks.sortedByDescending { maxOf(it.dateAddedMs, it.dateModifiedMs) }
        LibrarySortOrder.DURATION_DESC -> tracks.sortedByDescending { it.durationMs }
        LibrarySortOrder.SIZE_DESC -> tracks.sortedByDescending { it.sizeBytes }
        LibrarySortOrder.PLAY_COUNT_DESC -> tracks.sortedByDescending { it.playCount }
    }
}
