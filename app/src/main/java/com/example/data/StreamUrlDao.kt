package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StreamUrlDao {

    @Query("SELECT * FROM stream_urls ORDER BY lastPlayedAtMs DESC LIMIT 25")
    fun observeStreamHistory(): Flow<List<StreamUrlEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StreamUrlEntity)

    @Query("DELETE FROM stream_urls WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM stream_urls")
    suspend fun clearAll()
}
