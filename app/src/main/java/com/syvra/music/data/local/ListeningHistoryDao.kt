package com.syvra.music.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.syvra.music.data.model.ListeningHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ListeningHistoryDao {
    @Query("SELECT * FROM listening_history ORDER BY playedAtMs DESC LIMIT 50")
    fun observeHistory(): Flow<List<ListeningHistoryEntity>>

    @Insert
    suspend fun insertEntry(entry: ListeningHistoryEntity)

    @Query("DELETE FROM listening_history")
    suspend fun clearAll()
}
