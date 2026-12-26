package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Album
import com.example.data.Artist
import com.example.data.Genre
import com.example.data.LibraryFolderEntity
import com.example.data.Playlist
import com.example.data.RecentMediaEntity
import com.example.data.Track
import com.example.ui.MusicDetailDestination
import com.example.ui.PlayerViewModel
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.ConfirmDeleteTrackDialog
import com.example.ui.components.CreateEditPlaylistDialog
import com.example.ui.components.RingtoneTrimmerDialog
import com.example.ui.components.SongActionSheet
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.TagEditorDialog

@Stable
class SongActionModalState {
    var actionTrack by mutableStateOf<Track?>(null)
    var actionPlaylistId by mutableStateOf<String?>(null)
    var addToPlaylistTrack by mutableStateOf<Track?>(null)
    var batchAddToPlaylistUris by mutableStateOf<List<String>?>(null)
    var createPlaylistSeedUris by mutableStateOf<List<String>?>(null)
    var infoTrack by mutableStateOf<Track?>(null)
    var deleteTrack by mutableStateOf<Track?>(null)
    var editTagsTrack by mutableStateOf<Track?>(null)
    var trimRingtoneTrack by mutableStateOf<Track?>(null)

    fun openForTrack(track: Track, playlistId: String? = null) {
        actionTrack = track
        actionPlaylistId = playlistId
    }
}

@Composable
fun rememberSongActionModalState(): SongActionModalState = remember { SongActionModalState() }

/**
 * Renders the top Music detail overlay (Library Section, Album, Artist, Playlist, Genre)
 * above the 4-tab shell so tab scroll positions stay completely intact when navigating back.
 */
@Composable
fun MusicDetailOverlayHost(
    destination: MusicDetailDestination,
    viewModel: PlayerViewModel,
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
    modalState: SongActionModalState,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            fadeIn(tween(170, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(130, easing = FastOutSlowInEasing))
        },
        label = "music_detail_overlay",
        modifier = modifier.fillMaxSize()
    ) { dest ->
        when (dest) {
            is MusicDetailDestination.LibrarySection -> {
                MusicLibrarySectionScreen(
                    section = dest.section,
                    tracks = tracks,
                    artists = artists,
                    albums = albums,
                    genres = genres,
                    playlists = playlists,
                    folders = folders,
                    hiddenFolderKeys = hiddenFolderKeys,
                    recentMedia = recentMedia,
                    currentPlayingUri = currentPlayingUri,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayTracks = viewModel::playTracks,
                    onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) },
                    onOpenArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(it)) },
                    onOpenPlaylist = { viewModel.openMusicDetail(MusicDetailDestination.Playlist(it)) },
                    onOpenGenre = { viewModel.openMusicDetail(MusicDetailDestination.Genre(it)) },
                    onTrackMoreClick = { modalState.openForTrack(it) },
                    onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                    onSetFolderHidden = viewModel::setFolderHidden,
                    onOpenRecent = viewModel::openRecentItem,
                    onClearHistory = viewModel::clearRecentHistory,
                    onBatchAddToPlaylist = { uris ->
                        if (uris.isNotEmpty()) modalState.batchAddToPlaylistUris = uris
                    },
                    onBatchMoveToVault = { uris -> viewModel.setTracksPrivate(uris, true) },
                    onBatchRemoveTracks = viewModel::removeTracksFromLibrary
                )
            }

            is MusicDetailDestination.Album -> {
                val detailFlow = remember(dest.albumId) {
                    viewModel.musicRepository.observeAlbumDetail(dest.albumId)
                }
                val detail by detailFlow.collectAsStateWithLifecycle(initialValue = null)
                AlbumDetailScreen(
                    detail = detail,
                    currentPlayingUri = currentPlayingUri,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayTracks = viewModel::playTracks,
                    onOpenArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(it)) },
                    onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) },
                    onTrackMoreClick = { modalState.openForTrack(it) }
                )
            }

            is MusicDetailDestination.Artist -> {
                val detailFlow = remember(dest.artistId) {
                    viewModel.musicRepository.observeArtistDetail(dest.artistId)
                }
                val detail by detailFlow.collectAsStateWithLifecycle(initialValue = null)
                ArtistDetailScreen(
                    detail = detail,
                    currentPlayingUri = currentPlayingUri,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayTracks = viewModel::playTracks,
                    onToggleFollow = viewModel::toggleFollowArtist,
                    onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) },
                    onOpenArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(it)) },
                    onTrackMoreClick = { modalState.openForTrack(it) }
                )
            }

            is MusicDetailDestination.Playlist -> {
                val playlist = remember(playlists, dest.playlistId) {
                    playlists.firstOrNull { it.id == dest.playlistId }
                }
                val tracksFlow = remember(dest.playlistId) {
                    viewModel.musicRepository.observePlaylistTracks(dest.playlistId)
                }
                val playlistTracks by tracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val editablePlaylistId = if (playlist != null && !playlist.isSmart) playlist.id else null

                PlaylistDetailScreen(
                    playlist = playlist,
                    tracks = playlistTracks,
                    allLibraryTracks = tracks,
                    currentPlayingUri = currentPlayingUri,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayTracks = viewModel::playTracks,
                    onAddTracks = { uris -> viewModel.addTracksToPlaylist(dest.playlistId, uris) },
                    onReorderTracks = { uris -> viewModel.reorderPlaylistTracks(dest.playlistId, uris) },
                    onRenamePlaylist = { name, desc -> viewModel.renamePlaylist(dest.playlistId, name, desc) },
                    onDeletePlaylist = {
                        viewModel.deletePlaylist(dest.playlistId)
                        viewModel.popMusicDetail()
                    },
                    onTrackMoreClick = { track ->
                        modalState.openForTrack(track, playlistId = editablePlaylistId)
                    }
                )
            }

            is MusicDetailDestination.Genre -> {
                val detailFlow = remember(dest.genreId) {
                    viewModel.musicRepository.observeGenreDetail(dest.genreId)
                }
                val detail by detailFlow.collectAsStateWithLifecycle(initialValue = null)
                GenreDetailScreen(
                    detail = detail,
                    currentPlayingUri = currentPlayingUri,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayTracks = viewModel::playTracks,
                    onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) },
                    onOpenArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(it)) },
                    onTrackMoreClick = { modalState.openForTrack(it) }
                )
            }

            is MusicDetailDestination.Podcasts -> {
                val shows by viewModel.podcastShows.collectAsStateWithLifecycle()
                val episodes by viewModel.podcastEpisodes.collectAsStateWithLifecycle()
                val downloadProgress by viewModel.podcastDownloadProgress.collectAsStateWithLifecycle()
                val isLoading by viewModel.isPodcastLoading.collectAsStateWithLifecycle()
                val statusMessage by viewModel.moreContentStatus.collectAsStateWithLifecycle()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                PodcastsHubScreen(
                    shows = shows,
                    episodes = episodes,
                    downloadProgressByGuid = downloadProgress,
                    isLoading = isLoading,
                    isOffline = uiState.playback.isOffline,
                    statusMessage = statusMessage,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onSubscribeFeed = viewModel::subscribePodcastFeed,
                    onOpenShow = { feedUrl ->
                        viewModel.openMusicDetail(MusicDetailDestination.PodcastShow(feedUrl))
                    },
                    onPlayEpisode = viewModel::playPodcastEpisode,
                    onDownloadEpisode = viewModel::downloadPodcastEpisode,
                    onRemoveDownload = viewModel::removePodcastDownload,
                    onToggleEpisodePlayed = viewModel::markPodcastEpisodePlayed,
                    onDismissStatus = viewModel::dismissMoreContentStatus
                )
            }

            is MusicDetailDestination.PodcastShow -> {
                val shows by viewModel.podcastShows.collectAsStateWithLifecycle()
                val show = remember(shows, dest.feedUrl) {
                    shows.firstOrNull { it.feedUrl == dest.feedUrl }
                }
                val episodesFlow = remember(dest.feedUrl) {
                    viewModel.moreContentRepository.observeEpisodesForShow(dest.feedUrl)
                }
                val showEpisodes by episodesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val downloadProgress by viewModel.podcastDownloadProgress.collectAsStateWithLifecycle()
                val isLoading by viewModel.isPodcastLoading.collectAsStateWithLifecycle()
                PodcastShowDetailScreen(
                    show = show,
                    episodes = showEpisodes,
                    downloadProgressByGuid = downloadProgress,
                    isLoading = isLoading,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onRefresh = { viewModel.refreshPodcastFeed(dest.feedUrl) },
                    onUnsubscribe = {
                        viewModel.unsubscribePodcast(dest.feedUrl)
                        viewModel.popMusicDetail()
                    },
                    onPlayEpisode = viewModel::playPodcastEpisode,
                    onDownloadEpisode = viewModel::downloadPodcastEpisode,
                    onRemoveDownload = viewModel::removePodcastDownload,
                    onToggleEpisodePlayed = viewModel::markPodcastEpisodePlayed
                )
            }

            is MusicDetailDestination.Radio -> {
                val stations by viewModel.radioStations.collectAsStateWithLifecycle()
                val statusMessage by viewModel.moreContentStatus.collectAsStateWithLifecycle()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                InternetRadioScreen(
                    stations = stations,
                    isOffline = uiState.playback.isOffline,
                    statusMessage = statusMessage,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayStation = viewModel::playRadioStation,
                    onToggleFavorite = viewModel::toggleRadioFavorite,
                    onAddStation = viewModel::addRadioStation,
                    onDeleteStation = viewModel::deleteRadioStation,
                    onDismissStatus = viewModel::dismissMoreContentStatus
                )
            }

            is MusicDetailDestination.Audiobooks -> {
                val bookmarks by viewModel.audiobookBookmarks.collectAsStateWithLifecycle()
                AudiobooksHubScreen(
                    tracks = tracks,
                    bookmarks = bookmarks,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onOpenAudiobook = { uri ->
                        viewModel.openMusicDetail(MusicDetailDestination.AudiobookDetail(uri))
                    },
                    onPlayAudiobook = { track -> viewModel.playAudiobookAt(track, 0L) }
                )
            }

            is MusicDetailDestination.AudiobookDetail -> {
                val book = remember(tracks, dest.trackUri) {
                    tracks.firstOrNull { it.uriString == dest.trackUri }
                }
                val bookmarksFlow = remember(dest.trackUri) {
                    viewModel.moreContentRepository.observeBookmarksForTrack(dest.trackUri)
                }
                val bookmarks by bookmarksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val playbackProgress by viewModel.playbackProgress.collectAsStateWithLifecycle()
                val isPlayingThis = currentPlayingUri == dest.trackUri
                AudiobookDetailScreen(
                    track = book,
                    bookmarks = bookmarks,
                    currentPlaybackPositionMs = if (isPlayingThis) playbackProgress.positionMs else 0L,
                    isCurrentlyPlayingThisTrack = isPlayingThis,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayAtPosition = viewModel::playAudiobookAt,
                    onAddBookmark = { posMs, label, note ->
                        viewModel.addAudiobookBookmark(dest.trackUri, posMs, label, note)
                    },
                    onDeleteBookmark = viewModel::deleteAudiobookBookmark
                )
            }

            is MusicDetailDestination.Stats -> {
                val stats by viewModel.musicStats.collectAsStateWithLifecycle()
                ListeningStatsScreen(
                    stats = stats,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onPlayTrack = { viewModel.playTracks(listOf(it), 0, false) },
                    onOpenArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(it)) },
                    onOpenAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(it)) }
                )
            }

            is MusicDetailDestination.DuplicateFinder -> {
                val duplicateGroups by viewModel.duplicateGroups.collectAsStateWithLifecycle()
                DuplicateFinderScreen(
                    duplicateGroups = duplicateGroups,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onRemoveDuplicateUris = viewModel::removeTracksFromLibrary
                )
            }

            is MusicDetailDestination.PrivateVault -> {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val isUnlocked by viewModel.isPrivateVaultUnlocked.collectAsStateWithLifecycle()
                val privateTracks by viewModel.privateMusicTracks.collectAsStateWithLifecycle()
                PrivateVaultScreen(
                    hasPinConfigured = uiState.preferences.privateVaultPinHash.isNotBlank(),
                    isUnlocked = isUnlocked,
                    privateTracks = privateTracks,
                    hasLeftSidebar = hasLeftSidebar,
                    hasMiniPlayer = hasMiniPlayer,
                    onBack = { viewModel.popMusicDetail() },
                    onCreatePin = viewModel::setPrivateVaultPin,
                    onUnlockWithPin = viewModel::unlockPrivateVault,
                    onLockVault = viewModel::lockPrivateVault,
                    onPlayTrack = { viewModel.playTracks(listOf(it), 0, false) },
                    onRestoreTrack = { viewModel.setTrackPrivate(it.uriString, false) }
                )
            }
        }
    }
}

/**
 * Shared modal host for SongActionSheet, AddToPlaylistSheet, Create Playlist, Song Info,
 * and Remove-from-Library confirmation so every music surface shares identical behavior.
 */
@Composable
fun SongActionModalHost(
    state: SongActionModalState,
    playlists: List<Playlist>,
    viewModel: PlayerViewModel
) {
    state.actionTrack?.let { track ->
        val playlistId = state.actionPlaylistId
        SongActionSheet(
            track = track,
            onDismiss = {
                state.actionTrack = null
                state.actionPlaylistId = null
            },
            onPlayNext = { viewModel.playNextTrack(track) },
            onAddToQueue = { viewModel.addTrackToQueue(track) },
            onAddToPlaylistClick = { state.addToPlaylistTrack = track },
            onToggleFavorite = { viewModel.toggleFavoriteForTrack(track) },
            onGoToArtist = { viewModel.openMusicDetail(MusicDetailDestination.Artist(track.artistId)) },
            onGoToAlbum = { viewModel.openMusicDetail(MusicDetailDestination.Album(track.albumId)) },
            onShowSongInfo = { state.infoTrack = track },
            onEditTags = { state.editTagsTrack = track },
            onTrimRingtone = { state.trimRingtoneTrack = track },
            onMoveToPrivateVault = { viewModel.setTrackPrivate(track.uriString, true) },
            onRemoveFromPlaylist = playlistId?.let { pid ->
                { viewModel.removeTrackFromPlaylist(pid, track.uriString) }
            },
            onRequestDeleteFromLibrary = { state.deleteTrack = track }
        )
    }

    val pendingPlaylistUris = state.addToPlaylistTrack?.let { listOf(it.uriString) }
        ?: state.batchAddToPlaylistUris
    pendingPlaylistUris?.let { urisToAdd ->
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = {
                state.addToPlaylistTrack = null
                state.batchAddToPlaylistUris = null
            },
            onSelectPlaylist = { playlist ->
                viewModel.addTracksToPlaylist(playlist.id, urisToAdd)
                state.addToPlaylistTrack = null
                state.batchAddToPlaylistUris = null
            },
            onCreateNewPlaylist = {
                state.createPlaylistSeedUris = urisToAdd
                state.addToPlaylistTrack = null
                state.batchAddToPlaylistUris = null
            }
        )
    }

    state.createPlaylistSeedUris?.let { seedUris ->
        CreateEditPlaylistDialog(
            dialogTitle = stringResource(R.string.action_new_playlist),
            confirmLabel = "Create",
            onDismiss = { state.createPlaylistSeedUris = null },
            onConfirm = { name, desc ->
                viewModel.createPlaylist(
                    name = name,
                    description = desc,
                    initialTrackUris = seedUris
                )
                state.createPlaylistSeedUris = null
            }
        )
    }

    state.infoTrack?.let { track ->
        SongInfoDialog(
            track = track,
            onDismiss = { state.infoTrack = null }
        )
    }

    state.editTagsTrack?.let { track ->
        TagEditorDialog(
            track = track,
            onPickArtworkUri = viewModel::copyPickedArtworkToLocalCache,
            onSave = { title, artist, album, genre, year, rating, customTags, isPinned, artworkPath ->
                viewModel.updateFullTrackTags(
                    trackUri = track.uriString,
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    year = year,
                    rating = rating,
                    customTags = customTags,
                    isPinned = isPinned,
                    artworkPath = artworkPath
                )
                state.editTagsTrack = null
            },
            onDismiss = { state.editTagsTrack = null }
        )
    }

    state.trimRingtoneTrack?.let { track ->
        RingtoneTrimmerDialog(
            track = track,
            onDismiss = { state.trimRingtoneTrack = null }
        )
    }

    state.deleteTrack?.let { track ->
        ConfirmDeleteTrackDialog(
            track = track,
            onDismiss = { state.deleteTrack = null },
            onConfirmRemoveFromLibrary = {
                viewModel.deleteTrackFromLibrary(track, deleteUnderlyingFile = false)
                state.deleteTrack = null
            }
        )
    }
}
