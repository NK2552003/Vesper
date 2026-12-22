package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stream_urls")
data class StreamUrlEntity(
    @PrimaryKey val url: String,
    val title: String,
    val protocol: String,
    val lastPlayedAtMs: Long
)
