package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_media")
data class RecentMediaEntity(
    @PrimaryKey val uriString: String,
    val title: String,
    val mediaKind: String,
    val lastPositionMs: Long,
    val durationMs: Long,
    val lastPlayedAtMs: Long,
    val isMissing: Boolean = false
)
