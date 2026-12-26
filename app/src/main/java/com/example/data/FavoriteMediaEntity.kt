package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_media")
data class FavoriteMediaEntity(
    @PrimaryKey
    val uriString: String,
    val title: String,
    val mediaKind: String,
    val durationMs: Long = 0L,
    val thumbnailPath: String? = null,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface FavoriteMediaDao {
    @Query("SELECT * FROM favorite_media ORDER BY addedAtMs DESC")
    fun observeFavorites(): Flow<List<FavoriteMediaEntity>>

    @Query("SELECT uriString FROM favorite_media")
    fun observeFavoriteUris(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_media WHERE uriString = :uriString)")
    suspend fun isFavorite(uriString: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteMediaEntity)

    @Query("DELETE FROM favorite_media WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)

    @Query("DELETE FROM favorite_media")
    suspend fun clearAll()
}

class FavoriteMediaRepository(
    private val dao: FavoriteMediaDao
) {
    val favorites: Flow<List<FavoriteMediaEntity>> = dao.observeFavorites()
    val favoriteUris: Flow<List<String>> = dao.observeFavoriteUris()

    suspend fun toggleFavorite(
        uriString: String,
        title: String,
        mediaKind: String,
        durationMs: Long = 0L,
        thumbnailPath: String? = null
    ): Boolean {
        val currentlyFav = dao.isFavorite(uriString)
        return if (currentlyFav) {
            dao.deleteByUri(uriString)
            false
        } else {
            dao.upsert(
                FavoriteMediaEntity(
                    uriString = uriString,
                    title = title,
                    mediaKind = mediaKind,
                    durationMs = durationMs,
                    thumbnailPath = thumbnailPath,
                    addedAtMs = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun isFavorite(uriString: String): Boolean = dao.isFavorite(uriString)

    suspend fun setFavorite(
        uriString: String,
        title: String,
        mediaKind: String,
        durationMs: Long = 0L,
        thumbnailPath: String? = null
    ) {
        dao.upsert(
            FavoriteMediaEntity(
                uriString = uriString,
                title = title,
                mediaKind = mediaKind,
                durationMs = durationMs,
                thumbnailPath = thumbnailPath,
                addedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeFavorite(uriString: String) = dao.deleteByUri(uriString)

    suspend fun clearAll() = dao.clearAll()
}
