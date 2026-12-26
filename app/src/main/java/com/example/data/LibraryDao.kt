package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    @Query("SELECT * FROM library_folders ORDER BY addedAtMs DESC")
    fun observeFolders(): Flow<List<LibraryFolderEntity>>

    @Query("SELECT * FROM library_folders ORDER BY addedAtMs DESC")
    suspend fun getAllFolders(): List<LibraryFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: LibraryFolderEntity)

    @Query("DELETE FROM library_folders WHERE treeUriString = :treeUri")
    suspend fun deleteFolder(treeUri: String)

    @Query("SELECT * FROM library_media ORDER BY title COLLATE NOCASE ASC")
    fun observeAllMedia(): Flow<List<LibraryMediaEntity>>

    @Query("SELECT * FROM library_media WHERE folderTreeUri = :folderTreeUri")
    suspend fun getMediaForFolder(folderTreeUri: String): List<LibraryMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaItems(items: List<LibraryMediaEntity>)

    @Query("DELETE FROM library_media WHERE folderTreeUri = :folderTreeUri")
    suspend fun deleteMediaForFolder(folderTreeUri: String)

    @Query("DELETE FROM library_media WHERE uriString = :uriString")
    suspend fun deleteMediaByUri(uriString: String)

    @Query("DELETE FROM library_media")
    suspend fun clearAllMedia()

    @Query("DELETE FROM library_folders")
    suspend fun clearAllFolders()
}
