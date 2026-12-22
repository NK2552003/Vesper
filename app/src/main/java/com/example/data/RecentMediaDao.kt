package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentMediaDao {

    @Query("SELECT * FROM recent_media ORDER BY lastPlayedAtMs DESC LIMIT 30")
    fun observeRecentMedia(): Flow<List<RecentMediaEntity>>

    @Query("SELECT * FROM recent_media WHERE uriString = :uriString LIMIT 1")
    suspend fun getByUri(uriString: String): RecentMediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentMediaEntity)

    @Query(
        """
        UPDATE recent_media
        SET lastPositionMs = :positionMs,
            durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END,
            lastPlayedAtMs = :playedAtMs,
            isMissing = 0
        WHERE uriString = :uriString
        """
    )
    suspend fun updateProgress(
        uriString: String,
        positionMs: Long,
        durationMs: Long,
        playedAtMs: Long
    )

    @Query("UPDATE recent_media SET isMissing = :isMissing WHERE uriString = :uriString")
    suspend fun setMissingStatus(uriString: String, isMissing: Boolean)

    @Query("DELETE FROM recent_media WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)

    @Query("DELETE FROM recent_media")
    suspend fun clearAll()
}
