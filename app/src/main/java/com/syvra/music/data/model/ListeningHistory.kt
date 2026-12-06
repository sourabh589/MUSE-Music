package com.syvra.music.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "listening_history")
data class ListeningHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val songId: Long,
    val title: String,
    val artist: String,
    val playedAtMs: Long = System.currentTimeMillis()
)
