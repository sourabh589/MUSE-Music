package com.syvra.music.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import com.syvra.music.SyvraApplication
import com.syvra.music.data.local.AppLanguage
import com.syvra.music.data.local.LyricsParser
import com.syvra.music.data.local.PlayerAppearanceStyle
import com.syvra.music.data.local.SongLyrics
import com.syvra.music.data.local.SyvraAppTheme
import com.syvra.music.data.local.UiSurfaceStyle
import com.syvra.music.data.model.Album
import com.syvra.music.data.model.Artist
import com.syvra.music.data.model.AudioEffectsState
import com.syvra.music.data.model.ExcludedFolderEntity
import com.syvra.music.data.model.ListeningHistoryEntity
import com.syvra.music.data.model.PlaylistWithSongs
import com.syvra.music.data.model.SleepTimerOption
import com.syvra.music.data.model.SleepTimerState
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.SongPlayStatEntity
import com.syvra.music.data.model.SortOrder
import com.syvra.music.data.recommendation.MoodPlaylist
import com.syvra.music.data.recommendation.MoodPlaylistGenerator
import com.syvra.music.data.recommendation.RecommendationSection
import com.syvra.music.data.recommendation.SmartRecommendationEngine
import com.syvra.music.musicroom.ConnectionMode
import com.syvra.music.musicroom.DiscoveredRoom
import com.syvra.music.musicroom.MusicRoomManager
import com.syvra.music.musicroom.MusicRoomUiState
import com.syvra.music.musicroom.WifiDirectPeer
import com.syvra.music.playback.AudioEffectController
import com.syvra.music.playback.PlaybackUiState
import com.syvra.music.playback.PlayerController
import com.syvra.music.playback.SleepTimerManager
import com.syvra.music.online.DriveAudioTrack
import com.syvra.music.online.GoogleDriveAudioStreamer
import com.syvra.music.online.OnlineLyricsFetcher
import com.syvra.music.online.OnlineMetadataFixer
import com.syvra.music.online.OnlineRadioRepository
import com.syvra.music.online.RadioCategory
import com.syvra.music.online.RadioStation
import com.syvra.music.online.UpdateChecker
import com.syvra.music.tools.DeviceDeleteOutcome
import com.syvra.music.tools.GoogleDriveBackupManager
import com.syvra.music.tools.RingtoneAudioProcessor
import com.syvra.music.tools.RingtoneExportResult
import com.syvra.music.tools.RingtoneExportTarget
import com.syvra.music.tools.SongDeletionHelper
import com.syvra.music.ui.theme.AlbumPaletteExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class SyvraViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SyvraApplication
    private val repository = app.repository
    private val prefs = app.themePreferences

    val audioEffectController = AudioEffectController()
    val playerController = PlayerController(application, viewModelScope, audioEffectController)
    val sleepTimerManager = SleepTimerManager(
        scope = viewModelScope,
        onSetVolume = { playerController.setVolume(it) },
        onTimerExpired = { playerController.pause() }
    )
    val musicRoomManager = MusicRoomManager(application, viewModelScope, playerController)

    // Appearance & Settings Flows
    val uiSurfaceStyle: StateFlow<UiSurfaceStyle> = prefs.uiSurfaceStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiSurfaceStyle.LIQUID_GLASS)
    val playerStyle: StateFlow<PlayerAppearanceStyle> = prefs.playerStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerAppearanceStyle.AURORA_GLASS)
    val appTheme: StateFlow<SyvraAppTheme> = prefs.appTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyvraAppTheme.MIDNIGHT_VIOLET)
    val customAccentArgb: StateFlow<Long?> = prefs.customAccentArgb
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val isLightMode: StateFlow<Boolean> = prefs.isLightMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val dynamicAlbumTint: StateFlow<Boolean> = prefs.dynamicAlbumTint
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val appLanguage: StateFlow<AppLanguage> = prefs.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH)
    val showLyrics: StateFlow<Boolean> = prefs.showLyrics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val showAlbumArt: StateFlow<Boolean> = prefs.showAlbumArt
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val notificationsEnabled: StateFlow<Boolean> = prefs.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val notificationControls: StateFlow<Boolean> = prefs.notificationControls
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val notificationArtwork: StateFlow<Boolean> = prefs.notificationArtwork
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val personalizedRecommendations: StateFlow<Boolean> = prefs.personalizedRecommendations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val gaplessPlayback: StateFlow<Boolean> = prefs.gaplessPlayback
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val resumeLastSong: StateFlow<Boolean> = prefs.resumeLastSong
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val audioFocusEnabled: StateFlow<Boolean> = prefs.audioFocusEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val totalListeningMs: StateFlow<Long> = prefs.totalListeningMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val driveAccountEmail: StateFlow<String?> = prefs.driveAccountEmail
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val lastBackupDate: StateFlow<String?> = prefs.lastBackupDate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val deviceDisplayName: StateFlow<String> = prefs.deviceDisplayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "SYVRA Listener")
    val autoFetchLyrics: StateFlow<Boolean> = prefs.autoFetchLyrics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val userDisplayName: StateFlow<String> = prefs.userDisplayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Listener")

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.TITLE)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _isScanningLibrary = MutableStateFlow(false)
    val isScanningLibrary: StateFlow<Boolean> = _isScanningLibrary.asStateFlow()

    private val _dynamicAccent = MutableStateFlow<Color?>(null)
    val dynamicAccent: StateFlow<Color?> = _dynamicAccent.asStateFlow()

    private val _dynamicSecondary = MutableStateFlow<Color?>(null)
    val dynamicSecondary: StateFlow<Color?> = _dynamicSecondary.asStateFlow()

    private val _currentLyrics = MutableStateFlow<SongLyrics?>(null)
    val currentLyrics: StateFlow<SongLyrics?> = _currentLyrics.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isDriveBusy = MutableStateFlow(false)
    val isDriveBusy: StateFlow<Boolean> = _isDriveBusy.asStateFlow()

    private val _driveRecoveryIntent = MutableStateFlow<Intent?>(null)
    val driveRecoveryIntent: StateFlow<Intent?> = _driveRecoveryIntent.asStateFlow()

    private val _radioCategory = MutableStateFlow(RadioCategory.HINDI)
    val radioCategory: StateFlow<RadioCategory> = _radioCategory.asStateFlow()

    private val _radioStations = MutableStateFlow<List<RadioStation>>(emptyList())
    val radioStations: StateFlow<List<RadioStation>> = _radioStations.asStateFlow()

    private val _isLoadingRadio = MutableStateFlow(false)
    val isLoadingRadio: StateFlow<Boolean> = _isLoadingRadio.asStateFlow()

    private val _driveTracks = MutableStateFlow<List<DriveAudioTrack>>(emptyList())
    val driveTracks: StateFlow<List<DriveAudioTrack>> = _driveTracks.asStateFlow()

    private val _isLoadingDrive = MutableStateFlow(false)
    val isLoadingDrive: StateFlow<Boolean> = _isLoadingDrive.asStateFlow()

    private val _isFixingMetadata = MutableStateFlow(false)
    val isFixingMetadata: StateFlow<Boolean> = _isFixingMetadata.asStateFlow()

    val allSongs: StateFlow<List<Song>> = repository.songs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawSongs: StateFlow<List<Song>> = repository.rawSongs

    val removedSongIds: StateFlow<Set<Long>> = repository.removedSongIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val songs: StateFlow<List<Song>> = combine(repository.songs, _searchQuery, _sortOrder) { all, query, sort ->
        val filtered = if (query.isBlank()) all else {
            val q = query.trim().lowercase()
            all.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.genre.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }
        when (sort) {
            SortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SortOrder.DATE_ADDED -> filtered.sortedByDescending { it.dateAddedSec }
            SortOrder.DURATION -> filtered.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = repository.songs
        .map { repository.groupAlbums(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = repository.songs
        .map { repository.groupArtists(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val playlists: StateFlow<List<PlaylistWithSongs>> = repository.playlistsWithSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listeningHistory: StateFlow<List<ListeningHistoryEntity>> = repository.listeningHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playStats: StateFlow<List<SongPlayStatEntity>> = repository.playStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val excludedFolders: StateFlow<List<ExcludedFolderEntity>> = repository.excludedFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folderPaths: StateFlow<List<String>> = repository.folderPaths

    val smartRecommendations: StateFlow<List<RecommendationSection>> = combine(
        allSongs,
        favoriteIds,
        listeningHistory,
        playStats
    ) { songList, favs, hist, stats ->
        SmartRecommendationEngine.generate(songList, favs, hist, stats)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val moodPlaylists: StateFlow<List<MoodPlaylist>> = allSongs
        .map { MoodPlaylistGenerator.generate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playerController.state
    val playbackPositionMs: StateFlow<Long> = playerController.positionMs
    val audioEffectsState: StateFlow<AudioEffectsState> = audioEffectController.state
    val sleepTimerState: StateFlow<SleepTimerState> = sleepTimerManager.state
    val roomState: StateFlow<MusicRoomUiState> = musicRoomManager.state

    init {
        playerController.connect()
        playerController.onTrackTransitionCompleted = { sleepTimerManager.onTrackEnded() }
        playerController.onPlaybackError = { msg -> _statusBanner.value = msg }
        playerController.onHostPlaybackChanged = { song, isPlaying, positionMs, speed ->
            musicRoomManager.onHostPlaybackChanged(song, isPlaying, positionMs, speed)
        }

        // Track song transitions without hitting DataStore on every tick
        viewModelScope.launch {
            var lastSongId: Long? = null
            playbackState.collect { state ->
                val song = state.currentSong
                if (song != null && song.id != lastSongId) {
                    lastSongId = song.id
                    if (!song.isRemoteStream) prefs.saveLastPlayback(song.id, 0L)
                    repository.recordPlay(song)
                    val localLrc = LyricsParser.loadForSong(getApplication(), song.filePath)
                        ?: OnlineLyricsFetcher.loadCachedLyrics(getApplication(), song.id)
                    _currentLyrics.value = localLrc
                    if (localLrc == null && autoFetchLyrics.value && !song.isRemoteStream) {
                        viewModelScope.launch {
                            val fetched = OnlineLyricsFetcher.fetchAndCache(getApplication(), song)
                            if (fetched != null && playbackState.value.currentSong?.id == song.id) {
                                _currentLyrics.value = fetched
                            }
                        }
                    }
                    val extracted = AlbumPaletteExtractor.extract(getApplication(), song.albumArtUri)
                    _dynamicAccent.value = extracted.primary
                    _dynamicSecondary.value = extracted.secondary
                }
            }
        }
        // Lightweight 5-second playtime accumulator
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(5000L)
                if (playbackState.value.isPlaying) {
                    prefs.addListeningMs(5000L)
                }
            }
        }
    }

    fun clearStatusBanner() { _statusBanner.value = null }
    fun postStatusBanner(msg: String) { _statusBanner.value = msg }

    fun scanOfflineLibrary() {
        viewModelScope.launch {
            _isScanningLibrary.value = true
            val scanned = repository.refreshLibrary()
            _isScanningLibrary.value = false

            // Restore last played track paused if Resume Last Song is enabled and nothing is playing
            if (resumeLastSong.value && playbackState.value.currentSong == null && scanned.isNotEmpty()) {
                val lastId = prefs.lastSongId.first()
                val idx = scanned.indexOfFirst { it.id == lastId }
                if (idx >= 0) {
                    playerController.playQueue(scanned, idx, playImmediately = false)
                }
            }
        }
    }

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun updateSortOrder(order: SortOrder) { _sortOrder.value = order }

    fun playSongList(list: List<Song>, startIndex: Int) = playerController.playQueue(list, startIndex, playImmediately = true)
    fun shuffleAll(list: List<Song>) { if (list.isNotEmpty()) playerController.playQueue(list.shuffled(), 0, playImmediately = true) }
    fun playNext(song: Song) { playerController.playNext(song); _statusBanner.value = "Playing '${song.title}' next" }
    fun addToQueue(song: Song) { playerController.addToQueue(song); _statusBanner.value = "Added '${song.title}' to queue" }
    fun moveQueueItem(from: Int, to: Int) = playerController.moveQueueItem(from, to)
    fun removeQueueItem(index: Int) = playerController.removeQueueItem(index)
    fun clearQueue() = playerController.clearQueue()

    fun toggleFavorite(songId: Long) { viewModelScope.launch { repository.toggleFavorite(songId) } }
    fun createPlaylist(name: String) { viewModelScope.launch { runCatching { repository.createPlaylist(name) } } }
    fun renamePlaylist(id: Long, newName: String) { viewModelScope.launch { repository.renamePlaylist(id, newName) } }
    fun deletePlaylist(id: Long) { viewModelScope.launch { repository.deletePlaylist(id) } }
    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repository.addSongToPlaylist(playlistId, songId); _statusBanner.value = "Added to playlist" }
    }
    fun removeSongFromPlaylist(playlistId: Long, songId: Long) { viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) } }
    fun reorderPlaylistSongs(playlistId: Long, orderedIds: List<Long>) { viewModelScope.launch { repository.reorderPlaylistSongs(playlistId, orderedIds) } }

    fun loadManualLyrics(uri: Uri) {
        viewModelScope.launch {
            val loaded = LyricsParser.loadFromUri(getApplication(), uri)
            _currentLyrics.value = loaded
            _statusBanner.value = if (loaded != null) "Lyrics loaded" else "Could not parse lyrics file"
        }
    }

    fun removeSongsFromLibrary(songsToRemove: List<Song>) {
        viewModelScope.launch {
            songsToRemove.forEach { repository.removeSongFromLibrary(it.id) }
            _statusBanner.value = "Removed ${songsToRemove.size} track(s) from library (files kept on device)"
        }
    }

    fun restoreRemovedSong(songId: Long) {
        viewModelScope.launch {
            repository.restoreRemovedSong(songId)
            _statusBanner.value = "Restored song to library"
        }
    }

    fun restoreRemovedSongs() {
        viewModelScope.launch {
            repository.restoreRemovedSongs()
            repository.refreshLibrary()
            _statusBanner.value = "Restored all hidden/removed songs"
        }
    }

    suspend fun requestDeviceDelete(songsToDelete: List<Song>): DeviceDeleteOutcome {
        return SongDeletionHelper.requestDeviceDelete(getApplication(), songsToDelete)
    }

    fun excludeFolder(path: String) { viewModelScope.launch { repository.excludeFolder(path) } }
    fun unexcludeFolder(path: String) { viewModelScope.launch { repository.unexcludeFolder(path) } }

    suspend fun exportRingtone(
        song: Song,
        startMs: Long,
        endMs: Long,
        target: RingtoneExportTarget,
        setAsDefault: Boolean
    ): RingtoneExportResult {
        return RingtoneAudioProcessor.exportTrimmedClip(getApplication(), song, startMs, endMs, target, setAsDefault)
    }

    // Google Drive & Local Backup / Restore
    fun clearDriveRecoveryIntent() { _driveRecoveryIntent.value = null }

    fun onGoogleAccountConnected(email: String) {
        viewModelScope.launch {
            prefs.setDriveBackupMeta(email, null)
            _statusBanner.value = "Connected Google account: $email"
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch {
            prefs.setDriveBackupMeta(null, null)
            _statusBanner.value = "Google account disconnected"
        }
    }

    private fun buildBackupPayload(): JSONObject {
        return JSONObject().apply {
            put("version", 1)
            put("appTheme", appTheme.value.id)
            put("playerStyle", playerStyle.value.id)
            put("isLightMode", isLightMode.value)
            put("language", appLanguage.value.code)
            put("favorites", JSONArray(favoriteIds.value.toList()))
            val plArr = JSONArray()
            playlists.value.forEach { pl ->
                plArr.put(JSONObject().apply {
                    put("name", pl.name)
                    put("songIds", JSONArray(pl.songs.map { it.id }))
                })
            }
            put("playlists", plArr)
        }
    }

    private suspend fun applyBackupPayload(json: JSONObject) {
        prefs.setAppTheme(SyvraAppTheme.fromId(json.optString("appTheme")))
        prefs.setPlayerStyle(PlayerAppearanceStyle.fromId(json.optString("playerStyle")))
        prefs.setLightMode(json.optBoolean("isLightMode", false))
        prefs.setAppLanguage(AppLanguage.fromCode(json.optString("language")))

        val favArr = json.optJSONArray("favorites") ?: JSONArray()
        for (i in 0 until favArr.length()) {
            val sid = favArr.optLong(i, -1L)
            if (sid > 0L && sid !in favoriteIds.value) repository.toggleFavorite(sid)
        }
        val plArr = json.optJSONArray("playlists") ?: JSONArray()
        val existingNames = playlists.value.map { it.name }.toSet()
        for (i in 0 until plArr.length()) {
            val obj = plArr.getJSONObject(i)
            val name = obj.optString("name")
            if (name.isNotBlank() && name !in existingNames) {
                val pid = repository.createPlaylist(name)
                val sids = obj.optJSONArray("songIds") ?: JSONArray()
                for (j in 0 until sids.length()) {
                    val sid = sids.optLong(j, -1L)
                    if (sid > 0L) repository.addSongToPlaylist(pid, sid)
                }
            }
        }
    }

    fun backupToGoogleDrive() {
        viewModelScope.launch {
            val email = driveAccountEmail.value
            if (email.isNullOrBlank()) {
                _statusBanner.value = "Connect a Google account first"
                return@launch
            }
            _isDriveBusy.value = true
            val res = GoogleDriveBackupManager.uploadBackup(getApplication(), email, buildBackupPayload())
            if (res.recoveryIntent != null) _driveRecoveryIntent.value = res.recoveryIntent
            if (res.success && res.backupDate != null) prefs.setDriveBackupMeta(email, res.backupDate)
            _isDriveBusy.value = false
            _statusBanner.value = res.message
        }
    }

    fun restoreFromGoogleDrive() {
        viewModelScope.launch {
            val email = driveAccountEmail.value
            if (email.isNullOrBlank()) {
                _statusBanner.value = "Connect a Google account first"
                return@launch
            }
            _isDriveBusy.value = true
            val res = GoogleDriveBackupManager.downloadBackup(getApplication(), email)
            if (res.recoveryIntent != null) _driveRecoveryIntent.value = res.recoveryIntent
            if (res.success && res.restoredJson != null) applyBackupPayload(res.restoredJson)
            _isDriveBusy.value = false
            _statusBanner.value = res.message
        }
    }

    fun exportLocalBackup(uri: Uri) {
        viewModelScope.launch {
            _isDriveBusy.value = true
            val res = GoogleDriveBackupManager.exportLocalBackup(getApplication(), uri, buildBackupPayload())
            if (res.success && res.backupDate != null) prefs.setDriveBackupMeta(driveAccountEmail.value, res.backupDate)
            _isDriveBusy.value = false
            _statusBanner.value = res.message
        }
    }

    fun importLocalBackup(uri: Uri) {
        viewModelScope.launch {
            _isDriveBusy.value = true
            val res = GoogleDriveBackupManager.importLocalBackup(getApplication(), uri)
            if (res.success && res.restoredJson != null) applyBackupPayload(res.restoredJson)
            _isDriveBusy.value = false
            _statusBanner.value = res.message
        }
    }

    fun clearListeningHistory() { viewModelScope.launch { repository.clearListeningHistory() } }

    // Settings Setters
    fun setUiSurfaceStyle(style: UiSurfaceStyle) { viewModelScope.launch { prefs.setUiSurfaceStyle(style) } }
    fun setPlayerStyle(style: PlayerAppearanceStyle) { viewModelScope.launch { prefs.setPlayerStyle(style) } }
    fun setAppTheme(theme: SyvraAppTheme) { viewModelScope.launch { prefs.setAppTheme(theme) } }
    fun setCustomAccent(argb: Long?) { viewModelScope.launch { prefs.setCustomAccent(argb) } }
    fun setLightMode(enabled: Boolean) { viewModelScope.launch { prefs.setLightMode(enabled) } }
    fun setDynamicAlbumTint(enabled: Boolean) { viewModelScope.launch { prefs.setDynamicAlbumTint(enabled) } }
    fun setAppLanguage(lang: AppLanguage) { viewModelScope.launch { prefs.setAppLanguage(lang) } }
    fun setShowLyrics(enabled: Boolean) { viewModelScope.launch { prefs.setShowLyrics(enabled) } }
    fun setShowAlbumArt(enabled: Boolean) { viewModelScope.launch { prefs.setShowAlbumArt(enabled) } }
    fun setNotificationsEnabled(enabled: Boolean) { viewModelScope.launch { prefs.setNotificationsEnabled(enabled) } }
    fun setNotificationControls(enabled: Boolean) { viewModelScope.launch { prefs.setNotificationControls(enabled) } }
    fun setNotificationArtwork(enabled: Boolean) { viewModelScope.launch { prefs.setNotificationArtwork(enabled) } }
    fun setPersonalizedRecommendations(enabled: Boolean) { viewModelScope.launch { prefs.setPersonalizedRecommendations(enabled) } }
    fun setGaplessPlayback(enabled: Boolean) { viewModelScope.launch { prefs.setGaplessPlayback(enabled) } }
    fun setResumeLastSong(enabled: Boolean) { viewModelScope.launch { prefs.setResumeLastSong(enabled) } }
    fun setAudioFocusEnabled(enabled: Boolean) { viewModelScope.launch { prefs.setAudioFocusEnabled(enabled) } }
    fun setDeviceDisplayName(name: String) { viewModelScope.launch { prefs.setDeviceDisplayName(name) } }
    fun setAutoFetchLyrics(enabled: Boolean) { viewModelScope.launch { prefs.setAutoFetchLyrics(enabled) } }
    fun setUserDisplayName(name: String) { viewModelScope.launch { prefs.setUserDisplayName(name) } }

    // Online Features
    fun fetchOnlineLyricsForCurrent() {
        val song = playbackState.value.currentSong ?: return
        viewModelScope.launch {
            _statusBanner.value = "Searching online lyrics..."
            val fetched = OnlineLyricsFetcher.fetchAndCache(getApplication(), song)
            if (fetched != null) {
                _currentLyrics.value = fetched
                _statusBanner.value = "Synced lyrics saved offline!"
            } else {
                _statusBanner.value = "No online lyrics found for this track"
            }
        }
    }

    fun loadRadioStations(category: RadioCategory) {
        _radioCategory.value = category
        viewModelScope.launch {
            _isLoadingRadio.value = true
            _radioStations.value = OnlineRadioRepository.fetchStations(category)
            _isLoadingRadio.value = false
        }
    }

    fun playRadioStation(station: RadioStation) {
        playerController.playRemoteRoomStream(
            streamUrl = station.streamUrl,
            title = station.name,
            artist = "${station.genre} • Live Radio",
            album = station.country,
            durationMs = 0L,
            startPositionMs = 0L,
            playImmediately = true,
            speed = 1.0f
        )
        _statusBanner.value = "Streaming ${station.name}"
    }

    fun loadDriveAudioTracks() {
        val email = driveAccountEmail.value ?: return
        viewModelScope.launch {
            _isLoadingDrive.value = true
            val res = GoogleDriveAudioStreamer.listAudioTracks(getApplication(), email)
            _isLoadingDrive.value = false
            res.onSuccess { _driveTracks.value = it }
                .onFailure { _statusBanner.value = "Could not load Drive audio (${it.javaClass.simpleName})" }
        }
    }

    fun playDriveTrack(track: DriveAudioTrack) {
        playerController.playRemoteRoomStream(
            streamUrl = "${track.streamUrl}&access_token=${track.authToken}",
            title = track.title,
            artist = "Google Drive Cloud",
            album = "My Drive",
            durationMs = 0L,
            startPositionMs = 0L,
            playImmediately = true,
            speed = 1.0f
        )
        _statusBanner.value = "Streaming ${track.title}"
    }

    fun fixAllMissingMetadata() {
        viewModelScope.launch {
            _isFixingMetadata.value = true
            val targets = allSongs.value.filter { it.albumArtUri == null || it.artist == "Unknown Artist" }.take(25)
            var fixedCount = 0
            targets.forEach { song ->
                val ov = OnlineMetadataFixer.fetchMetadataAndArt(getApplication(), song)
                if (ov != null) {
                    repository.saveMetadataOverride(ov)
                    fixedCount++
                }
            }
            _isFixingMetadata.value = false
            _statusBanner.value = if (fixedCount > 0) "Updated art & tags for $fixedCount song(s)" else "No missing tags found or offline"
        }
    }

    fun checkForAppUpdates() {
        viewModelScope.launch {
            val res = UpdateChecker.checkForUpdates("sourabh589/MUSE-Music")
            _statusBanner.value = res.message
        }
    }

    // Equalizer & Sleep Timer
    fun setEqEnabled(enabled: Boolean) = audioEffectController.setEnabled(enabled)
    fun setEqBandLevel(bandIndex: Short, levelMb: Short) = audioEffectController.setBandLevel(bandIndex, levelMb)
    fun applyEqPreset(index: Int) = audioEffectController.applyPreset(index)
    fun setBassBoost(strength: Short) = audioEffectController.setBassBoost(strength)
    fun setVirtualizer(strength: Short) = audioEffectController.setVirtualizer(strength)
    fun resetEq() = audioEffectController.resetFlat()
    fun selectSleepTimer(option: SleepTimerOption) = sleepTimerManager.selectOption(option)
    fun startCustomSleepTimer(minutes: Int) = sleepTimerManager.startCustomMinutes(minutes)
    fun setPlaybackSpeed(speed: Float) = playerController.setPlaybackSpeed(speed)

    // Music Room
    fun selectRoomMode(mode: ConnectionMode) = musicRoomManager.selectConnectionMode(mode)
    fun hostMusicRoom(roomName: String) = musicRoomManager.startHosting(roomName, deviceDisplayName.value, roomState.value.connectionMode)
    fun startScanningRooms() = musicRoomManager.startScanningRooms()
    fun stopScanningRooms() = musicRoomManager.stopScanningRooms()
    fun joinDiscoveredRoom(room: DiscoveredRoom) = musicRoomManager.joinRoomByIp(room.hostIp, room.roomCode, deviceDisplayName.value, room.controlPort, room.mode)
    fun joinRoomManually(ip: String, code: String) = musicRoomManager.joinRoomByIp(ip, code, deviceDisplayName.value)
    fun connectWifiDirectPeer(peer: WifiDirectPeer, code: String) = musicRoomManager.connectWifiDirectPeer(peer, code, deviceDisplayName.value)
    fun leaveRoom() = musicRoomManager.leaveRoom()

    override fun onCleared() {
        sleepTimerManager.cancel()
        musicRoomManager.release()
        audioEffectController.release()
        playerController.release()
        super.onCleared()
    }
}
