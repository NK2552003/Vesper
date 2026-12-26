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
    val itemCount: Int = 0,
    val isHidden: Boolean = false
)

@Entity(
    tableName = "library_media",
    indices = [
        Index(value = ["folderTreeUri"]),
        Index(value = ["title"]),
        Index(value = ["dateModifiedMs"]),
        Index(value = ["artist"]),
        Index(value = ["album"]),
        Index(value = ["genre"]),
        Index(value = ["playCount"])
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
    val thumbnailPath: String? = null,
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: Int = 0,
    val trackNumber: Int = 0,
    val discNumber: Int = 1,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val mimeType: String = "",
    val playCount: Int = 0,
    val lastPlayedAtMs: Long = 0L,
    val dateAddedMs: Long = 0L,
    val rating: Int = 0,
    val customTags: String = "",
    val isPinned: Boolean = false,
    val isPrivate: Boolean = false,
    val hasUserTagEdits: Boolean = false
)
