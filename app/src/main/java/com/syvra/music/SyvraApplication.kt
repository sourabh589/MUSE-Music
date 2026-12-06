package com.syvra.music

import android.app.Application
import com.syvra.music.data.local.LocalAudioScanner
import com.syvra.music.data.local.SyvraDatabase
import com.syvra.music.data.local.ThemePreferences
import com.syvra.music.data.repository.MusicRepository

class SyvraApplication : Application() {

    lateinit var database: SyvraDatabase
        private set

    lateinit var repository: MusicRepository
        private set

    lateinit var themePreferences: ThemePreferences
        private set

    override fun onCreate() {
        super.onCreate()
        database = SyvraDatabase.getInstance(this)
        repository = MusicRepository(
            scanner = LocalAudioScanner(this),
            playlistDao = database.playlistDao(),
            favoriteDao = database.favoriteDao(),
            historyDao = database.listeningHistoryDao(),
            controlDao = database.libraryControlDao(),
            metadataDao = database.metadataOverrideDao()
        )
        themePreferences = ThemePreferences(this)
    }
}
