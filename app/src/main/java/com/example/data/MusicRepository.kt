package com.example.data

import com.example.playback.MediaKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.UUID

/**
 * Unified data abstraction behind all Music screens (Home, Browse, Library, Search, Artist,
 * Album, Playlist, Genre, Stats) so the local Room/MediaStore implementation can later be
 * swapped or composed with a remote API source without touching UI code.
 */
interface MusicRepository {
    val tracks: Flow<List<Track>>
    val privateTracks: Flow<List<Track>>
    val artists: Flow<List<Artist>>
    val albums: Flow<List<Album>>
    val genres: Flow<List<Genre>>
    val playlists: Flow<List<Playlist>>
    val stats: Flow<MusicStatsSummary>
    val recentSearches: Flow<List<RecentSearchEntity>>
    val hiddenFolderKeys: Flow<Set<String>>

    fun observeArtistDetail(artistId: String): Flow<ArtistDetail?>
    fun observeAlbumDetail(albumId: String): Flow<AlbumDetail?>
    fun observeGenreDetail(genreId: String): Flow<GenreDetail?>
    fun observePlaylistTracks(playlistId: String): Flow<List<Track>>

    suspend fun createPlaylist(
        name: String,
        description: String = "",
        initialTrackUris: List<String> = emptyList(),
        smartRule: SmartPlaylistRule? = null
    ): String

    suspend fun renamePlaylist(playlistId: String, name: String, description: String)
    suspend fun updatePlaylistCover(playlistId: String, coverPath: String?)
    suspend fun deletePlaylist(playlistId: String)
    suspend fun addTracksToPlaylist(playlistId: String, trackUris: List<String>)
    suspend fun removeTrackFromPlaylist(playlistId: String, trackUri: String)
    suspend fun reorderPlaylistTracks(playlistId: String, orderedTrackUris: List<String>)

    suspend fun toggleFollowArtist(artistId: String, artistName: String): Boolean
    suspend fun recordTrackPlay(
        trackUri: String,
        title: String,
        artistName: String,
        albumName: String,
        genreName: String,
        durationPlayedMs: Long
    )

    suspend fun setTrackRating(trackUri: String, rating: Int)
    suspend fun setTrackCustomTags(trackUri: String, tags: List<String>)
    suspend fun setTrackPinned(trackUri: String, pinned: Boolean)
    suspend fun setTrackPrivate(trackUri: String, isPrivate: Boolean)
    suspend fun updateTrackMetadata(
        trackUri: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        artworkPath: String?
    )

    suspend fun setFolderHidden(folderKey: String, hidden: Boolean)
    suspend fun recordRecentSearch(query: String)
    suspend fun deleteRecentSearch(query: String)
    suspend fun clearRecentSearches()
    suspend fun clearListeningHistory()

    suspend fun exportPlaylistAsM3u(playlistId: String): String?
    suspend fun importPlaylistFromM3u(rawText: String, fallbackName: String): Pair<String, ParsedM3uPlaylist>
    suspend fun removeTracksFromLibrary(trackUris: List<String>)
    suspend fun clearAllMusicData()
}

class LocalMusicRepository(
    private val libraryDao: LibraryDao,
    private val favoriteDao: FavoriteMediaDao,
    private val musicDao: MusicDao,
    private val preferencesFlow: Flow<UserPreferences>
) : MusicRepository {

    override val hiddenFolderKeys: Flow<Set<String>> = musicDao.observeHiddenFolderKeys()
        .map { it.toSet() }

    private val favoriteUrisFlow: Flow<Set<String>> = favoriteDao.observeFavorites()
        .map { list -> list.map { it.uriString }.toSet() }

    override val tracks: Flow<List<Track>> = combine(
        libraryDao.observeAllMedia(),
        favoriteUrisFlow,
        hiddenFolderKeys,
        preferencesFlow
    ) { media, favUris, hiddenFolders, prefs ->
        val minDurationMs = prefs.minAudioDurationSec.coerceAtLeast(0) * 1_000L
        val minSizeBytes = prefs.minAudioSizeKb.coerceAtLeast(0) * 1_024L

        media.asSequence()
            .filter { it.mediaKind == MediaKind.AUDIO.name }
            .filterNot { it.isPrivate }
            .filterNot { it.folderTreeUri in hiddenFolders }
            .filter { minDurationMs == 0L || it.durationMs == 0L || it.durationMs >= minDurationMs }
            .filter { minSizeBytes == 0L || it.sizeBytes == 0L || it.sizeBytes >= minSizeBytes }
            .map { entity -> entity.toDomainTrack(isFavorite = entity.uriString in favUris) }
            .sortedBy { it.title.lowercase(Locale.US) }
            .toList()
    }

    override val privateTracks: Flow<List<Track>> = combine(
        libraryDao.observeAllMedia(),
        favoriteUrisFlow
    ) { media, favUris ->
        media.asSequence()
            .filter { it.mediaKind == MediaKind.AUDIO.name && it.isPrivate }
            .map { entity -> entity.toDomainTrack(isFavorite = entity.uriString in favUris) }
            .sortedBy { it.title.lowercase(Locale.US) }
            .toList()
    }

    override val artists: Flow<List<Artist>> = combine(
        tracks,
        musicDao.observeFollowedArtistIds()
    ) { trackList, followedIds ->
        val followedSet = followedIds.toSet()
        buildArtists(trackList, followedSet)
    }

    override val albums: Flow<List<Album>> = tracks.map { buildAlbums(it) }

    override val genres: Flow<List<Genre>> = tracks.map { buildGenres(it) }

    override val playlists: Flow<List<Playlist>> = combine(
        musicDao.observePlaylists(),
        musicDao.observeAllPlaylistTracks(),
        tracks
    ) { entities, allEntries, trackList ->
        val trackByUri = trackList.associateBy { it.uriString }
        val entriesByPlaylist = allEntries.groupBy { it.playlistId }

        val builtInSmart = SmartPlaylistEngine.builtInSmartPlaylists().map { spec ->
            val matched = SmartPlaylistEngine.evaluateRule(spec.rule, trackList)
            Playlist(
                id = spec.id,
                name = spec.name,
                description = spec.description,
                coverPath = null,
                collageArtworkPaths = matched.mapNotNull { it.artworkPath }.distinct().take(4),
                isSmart = true,
                smartRule = spec.rule,
                trackCount = matched.size,
                totalDurationMs = matched.sumOf { it.durationMs.coerceAtLeast(0L) },
                createdAtMs = 0L,
                updatedAtMs = 0L
            )
        }

        val custom = entities.map { entity ->
            val rule = if (entity.isSmart) SmartPlaylistRule.decode(entity.smartRuleSpec) else null
            val resolvedTracks = if (rule != null) {
                SmartPlaylistEngine.evaluateRule(rule, trackList)
            } else {
                entriesByPlaylist[entity.id].orEmpty()
                    .sortedBy { it.position }
                    .mapNotNull { trackByUri[it.trackUri] }
            }
            Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                coverPath = entity.coverPath,
                collageArtworkPaths = resolvedTracks.mapNotNull { it.artworkPath }.distinct().take(4),
                isSmart = entity.isSmart,
                smartRule = rule,
                trackCount = resolvedTracks.size,
                totalDurationMs = resolvedTracks.sumOf { it.durationMs.coerceAtLeast(0L) },
                createdAtMs = entity.createdAtMs,
                updatedAtMs = entity.updatedAtMs
            )
        }

        custom + builtInSmart
    }

    override val stats: Flow<MusicStatsSummary> = combine(
        musicDao.observeListeningEvents(),
        tracks,
        artists,
        albums
    ) { events, trackList, artistList, albumList ->
        SmartPlaylistEngine.computeStats(
            events = events,
            tracks = trackList,
            artists = artistList,
            albums = albumList
        )
    }

    override val recentSearches: Flow<List<RecentSearchEntity>> = musicDao.observeRecentSearches()

    override fun observeArtistDetail(artistId: String): Flow<ArtistDetail?> = combine(
        artists,
        albums,
        tracks
    ) { artistList, albumList, trackList ->
        val artist = artistList.firstOrNull { it.id == artistId } ?: return@combine null
        val artistTracks = trackList.filter { it.artistId == artistId }
        val topTracks = artistTracks.sortedWith(
            compareByDescending<Track> { it.playCount }
                .thenByDescending { if (it.isFavorite) 1 else 0 }
                .thenByDescending { it.rating }
                .thenBy { it.title.lowercase(Locale.US) }
        )
        val primaryAlbums = albumList.filter { it.artistId == artistId }
            .sortedWith(compareByDescending<Album> { it.year }.thenBy { it.title.lowercase(Locale.US) })
        val fullAlbums = primaryAlbums.filter { it.trackCount >= 4 }
        val singlesAndEps = primaryAlbums.filter { it.trackCount < 4 }
        val primaryAlbumIds = primaryAlbums.map { it.id }.toSet()
        val appearsOnIds = artistTracks.map { it.albumId }.toSet() - primaryAlbumIds
        val appearsOn = albumList.filter { it.id in appearsOnIds }
        val artistGenres = artistTracks.map { it.genreId }.toSet()
        val similarArtists = artistList.filter { other ->
            other.id != artistId &&
                other.name != MusicIdGenerator.UNKNOWN_ARTIST &&
                trackList.any { it.artistId == other.id && it.genreId in artistGenres }
        }.sortedByDescending { it.totalPlayCount }.take(8)

        ArtistDetail(
            artist = artist,
            topTracks = topTracks,
            latestAlbum = primaryAlbums.firstOrNull(),
            albums = fullAlbums,
            singlesAndEps = singlesAndEps,
            appearsOn = appearsOn,
            similarArtists = similarArtists,
            totalDurationMs = artistTracks.sumOf { it.durationMs.coerceAtLeast(0L) }
        )
    }

    override fun observeAlbumDetail(albumId: String): Flow<AlbumDetail?> = combine(
        albums,
        tracks
    ) { albumList, trackList ->
        val album = albumList.firstOrNull { it.id == albumId } ?: return@combine null
        val albumTracks = trackList.filter { it.albumId == albumId }
            .sortedWith(
                compareBy<Track> { it.discNumber }
                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy { it.title.lowercase(Locale.US) }
            )
        val byDisc = albumTracks.groupBy { it.discNumber.coerceAtLeast(1) }.toSortedMap()
        val moreByArtist = albumList.filter { it.artistId == album.artistId && it.id != album.id }
            .sortedByDescending { it.year }
        AlbumDetail(
            album = album,
            tracksByDisc = byDisc,
            moreByArtist = moreByArtist
        )
    }

    override fun observeGenreDetail(genreId: String): Flow<GenreDetail?> = combine(
        genres,
        tracks,
        albums,
        artists
    ) { genreList, trackList, albumList, artistList ->
        val genre = genreList.firstOrNull { it.id == genreId } ?: return@combine null
        val genreTracks = trackList.filter { it.genreId == genreId }
            .sortedWith(compareByDescending<Track> { it.playCount }.thenBy { it.title.lowercase(Locale.US) })
        val albumIds = genreTracks.map { it.albumId }.toSet()
        val artistIds = genreTracks.map { it.artistId }.toSet()
        GenreDetail(
            genre = genre,
            tracks = genreTracks,
            albums = albumList.filter { it.id in albumIds },
            artists = artistList.filter { it.id in artistIds }
        )
    }

    override fun observePlaylistTracks(playlistId: String): Flow<List<Track>> {
        val builtIn = SmartPlaylistEngine.builtInSmartPlaylists().firstOrNull { it.id == playlistId }
        if (builtIn != null) {
            return tracks.map { trackList -> SmartPlaylistEngine.evaluateRule(builtIn.rule, trackList) }
        }
        return combine(
            musicDao.observePlaylists(),
            musicDao.observeTracksForPlaylist(playlistId),
            tracks
        ) { allPlaylists, entries, trackList ->
            val entity = allPlaylists.firstOrNull { it.id == playlistId }
            val smartRule = entity?.takeIf { it.isSmart }?.let { SmartPlaylistRule.decode(it.smartRuleSpec) }
            if (smartRule != null) {
                SmartPlaylistEngine.evaluateRule(smartRule, trackList)
            } else {
                val trackByUri = trackList.associateBy { it.uriString }
                entries.sortedBy { it.position }.mapNotNull { trackByUri[it.trackUri] }
            }
        }
    }

    override suspend fun createPlaylist(
        name: String,
        description: String,
        initialTrackUris: List<String>,
        smartRule: SmartPlaylistRule?
    ): String {
        val now = System.currentTimeMillis()
        val id = "pl::${UUID.randomUUID()}"
        val cleanedName = name.trim().ifBlank { "Untitled Playlist" }
        musicDao.upsertPlaylist(
            PlaylistEntity(
                id = id,
                name = cleanedName,
                description = description.trim(),
                coverPath = null,
                isSmart = smartRule != null,
                smartRuleSpec = smartRule?.encode().orEmpty(),
                createdAtMs = now,
                updatedAtMs = now
            )
        )
        if (smartRule == null && initialTrackUris.isNotEmpty()) {
            val entries = initialTrackUris.distinct().mapIndexed { idx, uri ->
                PlaylistTrackEntity(
                    playlistId = id,
                    trackUri = uri,
                    position = idx,
                    addedAtMs = now
                )
            }
            musicDao.replacePlaylistTracks(id, entries, now)
        }
        return id
    }

    override suspend fun renamePlaylist(playlistId: String, name: String, description: String) {
        val cleaned = name.trim().ifBlank { return }
        musicDao.updatePlaylistMeta(playlistId, cleaned, description.trim(), System.currentTimeMillis())
    }

    override suspend fun updatePlaylistCover(playlistId: String, coverPath: String?) {
        musicDao.updatePlaylistCover(playlistId, coverPath, System.currentTimeMillis())
    }

    override suspend fun deletePlaylist(playlistId: String) {
        musicDao.deletePlaylist(playlistId)
    }

    override suspend fun addTracksToPlaylist(playlistId: String, trackUris: List<String>) {
        if (trackUris.isEmpty()) return
        val existing = musicDao.getTracksForPlaylist(playlistId)
        val existingSet = existing.map { it.trackUri }.toHashSet()
        val now = System.currentTimeMillis()
        val merged = existing.toMutableList()
        for (uri in trackUris) {
            if (existingSet.add(uri)) {
                merged.add(
                    PlaylistTrackEntity(
                        playlistId = playlistId,
                        trackUri = uri,
                        position = merged.size,
                        addedAtMs = now
                    )
                )
            }
        }
        val normalized = merged.mapIndexed { idx, entry -> entry.copy(position = idx) }
        musicDao.replacePlaylistTracks(playlistId, normalized, now)
    }

    override suspend fun removeTrackFromPlaylist(playlistId: String, trackUri: String) {
        val existing = musicDao.getTracksForPlaylist(playlistId)
        val remaining = existing.filterNot { it.trackUri == trackUri }
            .mapIndexed { idx, entry -> entry.copy(position = idx) }
        musicDao.replacePlaylistTracks(playlistId, remaining, System.currentTimeMillis())
    }

    override suspend fun reorderPlaylistTracks(playlistId: String, orderedTrackUris: List<String>) {
        val now = System.currentTimeMillis()
        val existingByUri = musicDao.getTracksForPlaylist(playlistId).associateBy { it.trackUri }
        val entries = orderedTrackUris.distinct().mapIndexed { idx, uri ->
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackUri = uri,
                position = idx,
                addedAtMs = existingByUri[uri]?.addedAtMs ?: now
            )
        }
        musicDao.replacePlaylistTracks(playlistId, entries, now)
    }

    override suspend fun toggleFollowArtist(artistId: String, artistName: String): Boolean {
        val currentlyFollowed = musicDao.isArtistFollowed(artistId)
        if (currentlyFollowed) {
            musicDao.unfollowArtist(artistId)
            return false
        } else {
            musicDao.followArtist(
                FollowedArtistEntity(
                    artistId = artistId,
                    artistName = artistName,
                    followedAtMs = System.currentTimeMillis()
                )
            )
            return true
        }
    }

    override suspend fun recordTrackPlay(
        trackUri: String,
        title: String,
        artistName: String,
        albumName: String,
        genreName: String,
        durationPlayedMs: Long
    ) {
        val now = System.currentTimeMillis()
        musicDao.incrementPlayCount(trackUri, now)
        val cleanArtist = MusicIdGenerator.normalizeName(artistName, MusicIdGenerator.UNKNOWN_ARTIST)
        val cleanAlbum = MusicIdGenerator.normalizeName(albumName, MusicIdGenerator.UNKNOWN_ALBUM)
        musicDao.insertListeningEvent(
            ListeningEventEntity(
                trackUri = trackUri,
                trackTitle = title,
                artistId = MusicIdGenerator.artistId(cleanArtist),
                artistName = cleanArtist,
                albumId = MusicIdGenerator.albumId(cleanAlbum, cleanArtist),
                albumName = cleanAlbum,
                genreName = genreName,
                playedAtMs = now,
                listenedMs = durationPlayedMs.coerceAtLeast(0L)
            )
        )
    }

    override suspend fun setTrackRating(trackUri: String, rating: Int) {
        musicDao.updateTrackRating(trackUri, rating.coerceIn(0, 5))
    }

    override suspend fun setTrackCustomTags(trackUri: String, tags: List<String>) {
        val encoded = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(",")
        musicDao.updateTrackCustomTags(trackUri, encoded)
    }

    override suspend fun setTrackPinned(trackUri: String, pinned: Boolean) {
        musicDao.updateTrackPinned(trackUri, pinned)
    }

    override suspend fun setTrackPrivate(trackUri: String, isPrivate: Boolean) {
        musicDao.updateTrackPrivate(trackUri, isPrivate)
    }

    override suspend fun updateTrackMetadata(
        trackUri: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        artworkPath: String?
    ) {
        musicDao.updateTrackTags(
            uriString = trackUri,
            title = title.trim(),
            artist = artist.trim(),
            album = album.trim(),
            genre = genre.trim(),
            year = year.coerceAtLeast(0),
            thumbnailPath = artworkPath
        )
    }

    override suspend fun setFolderHidden(folderKey: String, hidden: Boolean) {
        musicDao.setFolderHidden(folderKey, hidden)
    }

    override suspend fun recordRecentSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return
        musicDao.upsertRecentSearch(
            RecentSearchEntity(
                query = cleaned,
                searchedAtMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteRecentSearch(query: String) {
        musicDao.deleteRecentSearch(query)
    }

    override suspend fun clearRecentSearches() {
        musicDao.clearRecentSearches()
    }

    override suspend fun clearListeningHistory() {
        musicDao.clearListeningEvents()
    }

    override suspend fun exportPlaylistAsM3u(playlistId: String): String? {
        val allPlaylists = playlists.first()
        val playlist = allPlaylists.firstOrNull { it.id == playlistId } ?: return null
        val playlistTracks = observePlaylistTracks(playlistId).first()
        return M3uPlaylistCodec.exportToM3u(playlist.name, playlistTracks)
    }

    override suspend fun importPlaylistFromM3u(
        rawText: String,
        fallbackName: String
    ): Pair<String, ParsedM3uPlaylist> {
        val indexedTracks = tracks.first()
        val parsed = M3uPlaylistCodec.parseM3u(rawText, indexedTracks)
        val playlistName = parsed.name?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "Imported Playlist" }
        val id = createPlaylist(
            name = playlistName,
            description = "Imported M3U (${parsed.matchedTrackUris.size} tracks)",
            initialTrackUris = parsed.matchedTrackUris
        )
        return id to parsed
    }

    override suspend fun removeTracksFromLibrary(trackUris: List<String>) {
        trackUris.distinct().forEach { uri ->
            libraryDao.deleteMediaByUri(uri)
            musicDao.removeTrackFromAllPlaylists(uri)
            favoriteDao.deleteByUri(uri)
        }
    }

    override suspend fun clearAllMusicData() {
        musicDao.clearAllPlaylists()
        musicDao.clearFollowedArtists()
        musicDao.clearListeningEvents()
        musicDao.clearRecentSearches()
        libraryDao.clearAllMedia()
        libraryDao.clearAllFolders()
    }

    companion object {
        fun LibraryMediaEntity.toDomainTrack(isFavorite: Boolean): Track {
            val cleanArtist = MusicIdGenerator.normalizeName(artist, MusicIdGenerator.UNKNOWN_ARTIST)
            val cleanAlbumArtist = MusicIdGenerator.normalizeName(albumArtist.ifBlank { cleanArtist }, cleanArtist)
            val cleanAlbum = MusicIdGenerator.normalizeName(album, MusicIdGenerator.UNKNOWN_ALBUM)
            val cleanGenre = MusicIdGenerator.normalizeName(genre, MusicIdGenerator.UNKNOWN_GENRE)
            val artistId = MusicIdGenerator.artistId(cleanArtist)
            val albumId = MusicIdGenerator.albumId(cleanAlbum, cleanAlbumArtist)
            val genreId = MusicIdGenerator.genreId(cleanGenre)
            val parsedTags = customTags.split(',').map { it.trim() }.filter { it.isNotBlank() }

            return Track(
                id = uriString,
                uriString = uriString,
                title = title,
                artistId = artistId,
                artistName = cleanArtist,
                albumId = albumId,
                albumName = cleanAlbum,
                albumArtistName = cleanAlbumArtist,
                genreId = genreId,
                genreName = cleanGenre,
                year = year,
                trackNumber = trackNumber,
                discNumber = discNumber.coerceAtLeast(1),
                durationMs = durationMs,
                sizeBytes = sizeBytes,
                bitrateKbps = bitrateKbps,
                sampleRateHz = sampleRateHz,
                mimeType = mimeType,
                folderKey = folderTreeUri,
                artworkPath = thumbnailPath,
                playCount = playCount,
                lastPlayedAtMs = lastPlayedAtMs,
                dateAddedMs = dateAddedMs.takeIf { it > 0L } ?: dateModifiedMs,
                dateModifiedMs = dateModifiedMs,
                rating = rating,
                customTags = parsedTags,
                isPinned = isPinned,
                isFavorite = isFavorite,
                isPrivate = isPrivate,
                qualityBadge = MusicIdGenerator.classifyAudioQuality(
                    mimeType = mimeType,
                    title = title,
                    bitrateKbps = bitrateKbps,
                    sampleRateHz = sampleRateHz
                )
            )
        }

        fun buildArtists(tracks: List<Track>, followedIds: Set<String>): List<Artist> {
            return tracks.groupBy { it.artistId }
                .map { (artistId, items) ->
                    val name = items.first().artistName
                    val albumCount = items.map { it.albumId }.distinct().size
                    val artwork = items.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath
                    Artist(
                        id = artistId,
                        name = name,
                        trackCount = items.size,
                        albumCount = albumCount,
                        primaryArtworkPath = artwork,
                        isFollowed = artistId in followedIds,
                        totalPlayCount = items.sumOf { it.playCount }
                    )
                }
                .sortedWith(
                    compareByDescending<Artist> { it.isFollowed }
                        .thenBy { it.name == MusicIdGenerator.UNKNOWN_ARTIST }
                        .thenBy { it.name.lowercase(Locale.US) }
                )
        }

        fun buildAlbums(tracks: List<Track>): List<Album> {
            return tracks.groupBy { it.albumId }
                .map { (albumId, items) ->
                    val first = items.first()
                    val bestQuality = items.minBy { it.qualityBadge.ordinal }.qualityBadge
                    val year = items.map { it.year }.filter { it > 0 }.maxOrNull() ?: 0
                    val primaryGenre = items
                        .map { it.genreName }
                        .filter { it != MusicIdGenerator.UNKNOWN_GENRE }
                        .groupingBy { it }
                        .eachCount()
                        .maxByOrNull { it.value }?.key ?: MusicIdGenerator.UNKNOWN_GENRE
                    val artistId = MusicIdGenerator.artistId(first.albumArtistName)
                    Album(
                        id = albumId,
                        title = first.albumName,
                        artistId = artistId,
                        artistName = first.albumArtistName,
                        genreName = primaryGenre,
                        year = year,
                        trackCount = items.size,
                        totalDurationMs = items.sumOf { it.durationMs.coerceAtLeast(0L) },
                        discCount = items.maxOf { it.discNumber.coerceAtLeast(1) },
                        qualityBadge = bestQuality,
                        artworkPath = items.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath
                    )
                }
                .sortedWith(
                    compareBy<Album> { it.title == MusicIdGenerator.UNKNOWN_ALBUM }
                        .thenBy { it.title.lowercase(Locale.US) }
                )
        }

        fun buildGenres(tracks: List<Track>): List<Genre> {
            return tracks.groupBy { it.genreId }
                .map { (genreId, items) ->
                    val name = items.first().genreName
                    Genre(
                        id = genreId,
                        name = name,
                        trackCount = items.size,
                        albumCount = items.map { it.albumId }.distinct().size,
                        primaryArtworkPath = items.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                        accentSeed = (name.lowercase(Locale.US).hashCode() and 0x7FFFFFFF)
                    )
                }
                .sortedWith(
                    compareBy<Genre> { it.name == MusicIdGenerator.UNKNOWN_GENRE }
                        .thenByDescending { it.trackCount }
                        .thenBy { it.name.lowercase(Locale.US) }
                )
        }
    }
}
