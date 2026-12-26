package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MoreContentDao {
    // --- Podcasts ---
    @Query("SELECT * FROM podcast_shows ORDER BY subscribedAtMs DESC")
    fun observePodcastShows(): Flow<List<PodcastShowEntity>>

    @Query("SELECT * FROM podcast_shows WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getPodcastShow(feedUrl: String): PodcastShowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPodcastShow(show: PodcastShowEntity)

    @Query("DELETE FROM podcast_shows WHERE feedUrl = :feedUrl")
    suspend fun deletePodcastShow(feedUrl: String)

    @Query("SELECT * FROM podcast_episodes WHERE feedUrl = :feedUrl ORDER BY publishedAtMs DESC")
    fun observeEpisodesForShow(feedUrl: String): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes ORDER BY publishedAtMs DESC LIMIT 200")
    fun observeAllEpisodes(): Flow<List<PodcastEpisodeEntity>>

    @Query("SELECT * FROM podcast_episodes WHERE guid = :guid LIMIT 1")
    suspend fun getEpisode(guid: String): PodcastEpisodeEntity?

    @Query("SELECT * FROM podcast_episodes WHERE audioUrl = :audioUrl OR localFilePath = :audioUrl LIMIT 1")
    suspend fun findEpisodeBySource(audioUrl: String): PodcastEpisodeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEpisodesIgnore(episodes: List<PodcastEpisodeEntity>)

    @Query(
        """
        UPDATE podcast_episodes
        SET title = :title, description = :description, audioUrl = :audioUrl,
            publishedAtMs = :publishedAtMs, durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END
        WHERE guid = :guid
        """
    )
    suspend fun updateEpisodeMetadata(
        guid: String,
        title: String,
        description: String,
        audioUrl: String,
        publishedAtMs: Long,
        durationMs: Long
    )

    @Query("UPDATE podcast_episodes SET resumePositionMs = :positionMs, isPlayed = :isPlayed WHERE guid = :guid")
    suspend fun updateEpisodeProgress(guid: String, positionMs: Long, isPlayed: Boolean)

    @Query("UPDATE podcast_episodes SET localFilePath = :localPath, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes WHERE guid = :guid")
    suspend fun updateEpisodeDownload(guid: String, localPath: String?, downloadedBytes: Long, totalBytes: Long)

    // --- Internet Radio ---
    @Query("SELECT * FROM radio_stations ORDER BY isFavorite DESC, lastPlayedAtMs DESC, addedAtMs DESC")
    fun observeRadioStations(): Flow<List<RadioStationEntity>>

    @Query("SELECT COUNT(*) FROM radio_stations")
    suspend fun radioStationCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRadioStation(station: RadioStationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRadioStationsIgnore(stations: List<RadioStationEntity>)

    @Query("UPDATE radio_stations SET isFavorite = :favorite WHERE id = :id")
    suspend fun setRadioFavorite(id: String, favorite: Boolean)

    @Query("UPDATE radio_stations SET lastPlayedAtMs = :playedAtMs WHERE id = :id")
    suspend fun markRadioPlayed(id: String, playedAtMs: Long)

    @Query("DELETE FROM radio_stations WHERE id = :id")
    suspend fun deleteRadioStation(id: String)

    // --- Audiobook Bookmarks ---
    @Query("SELECT * FROM audiobook_bookmarks WHERE trackUri = :trackUri ORDER BY positionMs ASC")
    fun observeBookmarksForTrack(trackUri: String): Flow<List<AudiobookBookmarkEntity>>

    @Query("SELECT * FROM audiobook_bookmarks ORDER BY createdAtMs DESC")
    fun observeAllBookmarks(): Flow<List<AudiobookBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: AudiobookBookmarkEntity): Long

    @Query("DELETE FROM audiobook_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    // --- Searchable Lyrics Cache ---
    @Query("SELECT * FROM track_lyrics_cache")
    fun observeLyricsCache(): Flow<List<TrackLyricsCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyricsCache(entry: TrackLyricsCacheEntity)
}
