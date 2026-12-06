package com.syvra.music.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.syvra.music.data.model.ExcludedFolderEntity
import com.syvra.music.data.model.FavoriteSongEntity
import com.syvra.music.data.model.ListeningHistoryEntity
import com.syvra.music.data.model.PlaylistEntity
import com.syvra.music.data.model.PlaylistSongCrossRef
import com.syvra.music.data.model.RemovedSongEntity
import com.syvra.music.data.model.SongMetadataOverrideEntity
import com.syvra.music.data.model.SongPlayStatEntity

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        FavoriteSongEntity::class,
        ListeningHistoryEntity::class,
        RemovedSongEntity::class,
        ExcludedFolderEntity::class,
        SongPlayStatEntity::class,
        SongMetadataOverrideEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SyvraDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun listeningHistoryDao(): ListeningHistoryDao
    abstract fun libraryControlDao(): LibraryControlDao
    abstract fun metadataOverrideDao(): MetadataOverrideDao

    companion object {
        @Volatile
        private var INSTANCE: SyvraDatabase? = null

        fun getInstance(context: Context): SyvraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SyvraDatabase::class.java,
                    "syvra_music.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
