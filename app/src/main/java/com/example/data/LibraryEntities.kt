package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "library_folders")
data class LibraryFolderEntity(
    @PrimaryKey
    val treeUriString: String,
    val displayName: String,
    val addedAtMs: Long,
    val lastScannedAtMs: Long,
    val itemCount: Int = 0
)

@Entity(
    tableName = "library_media",
    indices = [
        Index(value = ["folderTreeUri"]),
        Index(value = ["title"]),
        Index(value = ["dateModifiedMs"])
    ]
)
data class LibraryMediaEntity(
    @PrimaryKey
    val uriString: String,
    val folderTreeUri: String,
    val title: String,
    val mediaKind: String,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val dateModifiedMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val thumbnailPath: String? = null
)
