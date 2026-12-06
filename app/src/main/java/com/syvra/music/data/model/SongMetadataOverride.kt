package com.syvra.music.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "song_metadata_overrides")
data class SongMetadataOverrideEntity(
    @PrimaryKey
    val songId: Long,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val cachedArtPath: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)
