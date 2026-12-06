package com.syvra.music.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.syvra.music.data.model.ExcludedFolderEntity
import com.syvra.music.data.model.RemovedSongEntity
import com.syvra.music.data.model.SongPlayStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryControlDao {
    @Query("SELECT songId FROM removed_songs")
    fun observeRemovedSongIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markSongRemoved(entity: RemovedSongEntity)

    @Query("DELETE FROM removed_songs WHERE songId = :songId")
    suspend fun restoreRemovedSong(songId: Long)

    @Query("DELETE FROM removed_songs")
    suspend fun restoreAllRemovedSongs()

    @Query("SELECT * FROM excluded_folders ORDER BY folderPath ASC")
    fun observeExcludedFolders(): Flow<List<ExcludedFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun excludeFolder(entity: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE folderPath = :folderPath")
    suspend fun unexcludeFolder(folderPath: String)

    @Query("SELECT * FROM song_play_stats ORDER BY playCount DESC, lastPlayedMs DESC")
    fun observePlayStats(): Flow<List<SongPlayStatEntity>>

    @Query("SELECT * FROM song_play_stats WHERE songId = :songId LIMIT 1")
    suspend fun getStat(songId: Long): SongPlayStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStat(stat: SongPlayStatEntity)
}
