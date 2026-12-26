package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "podcast_shows")
data class PodcastShowEntity(
    @PrimaryKey val feedUrl: String,
    val title: String,
    val author: String = "",
    val description: String = "",
    val artworkUrl: String? = null,
    val lastRefreshedAtMs: Long = 0L,
    val subscribedAtMs: Long = 0L
)

@Entity(
    tableName = "podcast_episodes",
    foreignKeys = [
        ForeignKey(
            entity = PodcastShowEntity::class,
            parentColumns = ["feedUrl"],
            childColumns = ["feedUrl"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["feedUrl"]),
        Index(value = ["publishedAtMs"])
    ]
)
data class PodcastEpisodeEntity(
    @PrimaryKey val guid: String,
    val feedUrl: String,
    val title: String,
    val description: String = "",
    val audioUrl: String,
    val publishedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val resumePositionMs: Long = 0L,
    val isPlayed: Boolean = false,
    val localFilePath: String? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L
)

@Entity(tableName = "radio_stations")
data class RadioStationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val streamUrl: String,
    val genre: String = "Live Radio",
    val country: String = "",
    val isFavorite: Boolean = false,
    val isBuiltIn: Boolean = false,
    val addedAtMs: Long = 0L,
    val lastPlayedAtMs: Long = 0L
)

@Entity(
    tableName = "audiobook_bookmarks",
    indices = [Index(value = ["trackUri"])]
)
data class AudiobookBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackUri: String,
    val positionMs: Long,
    val label: String,
    val note: String = "",
    val createdAtMs: Long = 0L
)

@Entity(tableName = "track_lyrics_cache")
data class TrackLyricsCacheEntity(
    @PrimaryKey val trackUri: String,
    val plainText: String,
    val updatedAtMs: Long = 0L
)
