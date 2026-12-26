package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {

    // --- Playlists ---

    @Query("SELECT * FROM playlists ORDER BY isSmart DESC, updatedAtMs DESC, name COLLATE NOCASE ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name, description = :description, updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun updatePlaylistMeta(playlistId: String, name: String, description: String, updatedAtMs: Long)

    @Query("UPDATE playlists SET coverPath = :coverPath, updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun updatePlaylistCover(playlistId: String, coverPath: String?, updatedAtMs: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    // --- Playlist Tracks ---

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId ASC, position ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeTracksForPlaylist(playlistId: String): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getTracksForPlaylist(playlistId: String): List<PlaylistTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTracks(entries: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearTracksForPlaylist(playlistId: String)

    @Transaction
    suspend fun replacePlaylistTracks(playlistId: String, entries: List<PlaylistTrackEntity>, updatedAtMs: Long) {
        clearTracksForPlaylist(playlistId)
        if (entries.isNotEmpty()) {
            insertPlaylistTracks(entries)
        }
        touchPlaylist(playlistId, updatedAtMs)
    }

    @Query("UPDATE playlists SET updatedAtMs = :updatedAtMs WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: String, updatedAtMs: Long)

    // --- Followed Artists ---

    @Query("SELECT artistId FROM followed_artists")
    fun observeFollowedArtistIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM followed_artists WHERE artistId = :artistId)")
    suspend fun isArtistFollowed(artistId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun followArtist(entity: FollowedArtistEntity)

    @Query("DELETE FROM followed_artists WHERE artistId = :artistId")
    suspend fun unfollowArtist(artistId: String)

    // --- Listening Events & Stats ---

    @Query("SELECT * FROM listening_events ORDER BY playedAtMs DESC LIMIT :limit")
    fun observeListeningEvents(limit: Int = 5_000): Flow<List<ListeningEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListeningEvent(event: ListeningEventEntity)

    @Query("DELETE FROM listening_events")
    suspend fun clearListeningEvents()

    // --- Track Metadata, Play Counts, Ratings, Tags & Hidden Folders ---

    @Query("UPDATE library_media SET playCount = playCount + 1, lastPlayedAtMs = :playedAtMs WHERE uriString = :uriString")
    suspend fun incrementPlayCount(uriString: String, playedAtMs: Long)

    @Query("UPDATE library_media SET rating = :rating WHERE uriString = :uriString")
    suspend fun updateTrackRating(uriString: String, rating: Int)

    @Query("UPDATE library_media SET customTags = :tags WHERE uriString = :uriString")
    suspend fun updateTrackCustomTags(uriString: String, tags: String)

    @Query("UPDATE library_media SET isPinned = :pinned WHERE uriString = :uriString")
    suspend fun updateTrackPinned(uriString: String, pinned: Boolean)

    @Query("UPDATE library_media SET isPrivate = :isPrivate WHERE uriString = :uriString")
    suspend fun updateTrackPrivate(uriString: String, isPrivate: Boolean)

    @Query(
        """
        UPDATE library_media
        SET title = :title,
            artist = :artist,
            album = :album,
            genre = :genre,
            year = :year,
            thumbnailPath = :thumbnailPath,
            hasUserTagEdits = 1
        WHERE uriString = :uriString
        """
    )
    suspend fun updateTrackTags(
        uriString: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        thumbnailPath: String?
    )

    @Query("UPDATE library_folders SET isHidden = :hidden WHERE treeUriString = :folderKey")
    suspend fun setFolderHidden(folderKey: String, hidden: Boolean)

    @Query("SELECT treeUriString FROM library_folders WHERE isHidden = 1")
    fun observeHiddenFolderKeys(): Flow<List<String>>

    // --- Recent Searches ---

    @Query("SELECT * FROM recent_searches ORDER BY searchedAtMs DESC LIMIT 20")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentSearch(entry: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteRecentSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()

    @Query("DELETE FROM playlist_tracks WHERE trackUri = :trackUri")
    suspend fun removeTrackFromAllPlaylists(trackUri: String)

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()

    @Query("DELETE FROM followed_artists")
    suspend fun clearFollowedArtists()
}
