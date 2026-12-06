package com.syvra.music.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.syvra.music.data.model.SongMetadataOverrideEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MetadataOverrideDao {
    @Query("SELECT * FROM song_metadata_overrides")
    fun observeOverrides(): Flow<List<SongMetadataOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SongMetadataOverrideEntity)
}
