package com.syvra.music.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("songId")]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val position: Int = 0,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_songs")
data class FavoriteSongEntity(
    @PrimaryKey
    val songId: Long,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "removed_songs")
data class RemovedSongEntity(
    @PrimaryKey
    val songId: Long,
    val removedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "excluded_folders")
data class ExcludedFolderEntity(
    @PrimaryKey
    val folderPath: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "song_play_stats")
data class SongPlayStatEntity(
    @PrimaryKey
    val songId: Long,
    val playCount: Int = 0,
    val lastPlayedMs: Long = System.currentTimeMillis()
)

data class PlaylistWithSongs(
    val id: Long,
    val name: String,
    val createdAtMs: Long,
    val songs: List<Song>
)
