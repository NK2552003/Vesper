package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String = "",
    val coverPath: String? = null,
    val isSmart: Boolean = false,
    val smartRuleSpec: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackUri", "position"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["trackUri"])
    ]
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val trackUri: String,
    val position: Int,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    @PrimaryKey
    val artistId: String,
    val artistName: String,
    val followedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "listening_events",
    indices = [
        Index(value = ["playedAtMs"]),
        Index(value = ["trackUri"]),
        Index(value = ["artistId"])
    ]
)
data class ListeningEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val trackUri: String,
    val trackTitle: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumName: String,
    val genreName: String,
    val playedAtMs: Long = System.currentTimeMillis(),
    val listenedMs: Long = 0L
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey
    val query: String,
    val searchedAtMs: Long = System.currentTimeMillis()
)
