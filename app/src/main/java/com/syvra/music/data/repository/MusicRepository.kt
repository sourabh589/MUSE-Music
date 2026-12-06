package com.syvra.music.data.repository

import com.syvra.music.data.local.FavoriteDao
import com.syvra.music.data.local.LibraryControlDao
import com.syvra.music.data.local.ListeningHistoryDao
import com.syvra.music.data.local.LocalAudioScanner
import android.net.Uri
import com.syvra.music.data.local.MetadataOverrideDao
import com.syvra.music.data.local.PlaylistDao
import com.syvra.music.data.model.SongMetadataOverrideEntity
import java.io.File
import com.syvra.music.data.model.Album
import com.syvra.music.data.model.Artist
import com.syvra.music.data.model.ExcludedFolderEntity
import com.syvra.music.data.model.FavoriteSongEntity
import com.syvra.music.data.model.ListeningHistoryEntity
import com.syvra.music.data.model.PlaylistEntity
import com.syvra.music.data.model.PlaylistSongCrossRef
import com.syvra.music.data.model.PlaylistWithSongs
import com.syvra.music.data.model.RemovedSongEntity
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.SongPlayStatEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class MusicRepository(
    private val scanner: LocalAudioScanner,
    private val playlistDao: PlaylistDao,
    private val favoriteDao: FavoriteDao,
    private val historyDao: ListeningHistoryDao,
    private val controlDao: LibraryControlDao,
    private val metadataDao: MetadataOverrideDao
) {
    private val _rawSongs = MutableStateFlow<List<Song>>(emptyList())
    val rawSongs: StateFlow<List<Song>> = _rawSongs.asStateFlow()

    val removedSongIds: Flow<Set<Long>> = controlDao.observeRemovedSongIds().map { it.toSet() }
    val excludedFolders: Flow<List<ExcludedFolderEntity>> = controlDao.observeExcludedFolders()
    val playStats: Flow<List<SongPlayStatEntity>> = controlDao.observePlayStats()

    val metadataOverrides: Flow<Map<Long, SongMetadataOverrideEntity>> =
        metadataDao.observeOverrides().map { list -> list.associateBy { it.songId } }

    val songs: Flow<List<Song>> = combine(
        _rawSongs,
        removedSongIds,
        excludedFolders,
        metadataOverrides
    ) { raw, removed, excluded, overrides ->
        val excludedSet = excluded.map { it.folderPath }.toSet()
        raw.filter { song ->
            song.id !in removed && (song.folderPath.isBlank() || song.folderPath !in excludedSet)
        }.map { song ->
            val ov = overrides[song.id] ?: return@map song
            val artUri = ov.cachedArtPath?.let { p ->
                val f = File(p)
                if (f.exists()) Uri.fromFile(f) else song.albumArtUri
            } ?: song.albumArtUri
            song.copy(
                artist = ov.artist?.takeIf { song.artist == "Unknown Artist" } ?: song.artist,
                album = ov.album?.takeIf { song.album == "Unknown Album" } ?: song.album,
                genre = ov.genre ?: song.genre,
                albumArtUri = artUri
            )
        }
    }

    val allScannedFolders: StateFlow<List<String>> = MutableStateFlow<List<String>>(emptyList()).also { flow ->
        // Updated on refreshLibrary
    }
    private val _folderPaths = MutableStateFlow<List<String>>(emptyList())
    val folderPaths: StateFlow<List<String>> = _folderPaths.asStateFlow()

    val favoriteIds: Flow<Set<Long>> = favoriteDao.observeFavoriteIds().map { it.toSet() }
    val listeningHistory: Flow<List<ListeningHistoryEntity>> = historyDao.observeHistory()

    val playlistsWithSongs: Flow<List<PlaylistWithSongs>> = combine(
        playlistDao.observePlaylists(),
        playlistDao.observeAllPlaylistRefs(),
        songs
    ) { playlists, refs, activeSongs ->
        val songMap = activeSongs.associateBy { it.id }
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlists.map { pl ->
            val tracks = refsByPlaylist[pl.id].orEmpty().mapNotNull { songMap[it.songId] }
            PlaylistWithSongs(
                id = pl.id,
                name = pl.name,
                createdAtMs = pl.createdAtMs,
                songs = tracks
            )
        }
    }

    suspend fun refreshLibrary(): List<Song> {
        val scanned = scanner.scanOfflineSongs()
        _rawSongs.value = scanned
        _folderPaths.value = scanned.mapNotNull { it.folderPath.takeIf(String::isNotBlank) }.distinct().sorted()
        return scanned
    }

    suspend fun recordPlay(song: Song) {
        if (song.isRemoteStream) return
        historyDao.insertEntry(
            ListeningHistoryEntity(
                songId = song.id,
                title = song.title,
                artist = song.artist
            )
        )
        val existing = controlDao.getStat(song.id)
        controlDao.upsertStat(
            SongPlayStatEntity(
                songId = song.id,
                playCount = (existing?.playCount ?: 0) + 1,
                lastPlayedMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearListeningHistory() = historyDao.clearAll()

    suspend fun removeSongFromLibrary(songId: Long) {
        controlDao.markSongRemoved(RemovedSongEntity(songId = songId))
    }

    suspend fun restoreRemovedSong(songId: Long) {
        controlDao.restoreRemovedSong(songId)
    }

    suspend fun saveMetadataOverride(entity: SongMetadataOverrideEntity) { metadataDao.upsert(entity) }

    suspend fun restoreRemovedSongs() {
        controlDao.restoreAllRemovedSongs()
    }

    suspend fun excludeFolder(path: String) {
        if (path.isNotBlank()) controlDao.excludeFolder(ExcludedFolderEntity(folderPath = path))
    }

    suspend fun unexcludeFolder(path: String) {
        controlDao.unexcludeFolder(path)
    }

    fun groupAlbums(songList: List<Song>): List<Album> {
        return songList.groupBy { it.albumId to it.album }
            .map { (key, albumSongs) ->
                Album(
                    id = key.first,
                    name = key.second,
                    artist = albumSongs.firstOrNull()?.artist ?: "Unknown Artist",
                    albumArtUri = albumSongs.firstOrNull()?.albumArtUri,
                    songCount = albumSongs.size,
                    songs = albumSongs
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun groupArtists(songList: List<Song>): List<Artist> {
        return songList.groupBy { it.artist }
            .map { (artistName, artistSongs) ->
                Artist(
                    name = artistName,
                    songCount = artistSongs.size,
                    albumCount = artistSongs.map { it.album }.distinct().size,
                    songs = artistSongs
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun toggleFavorite(songId: Long) {
        if (favoriteDao.isFavorite(songId)) {
            favoriteDao.removeFavorite(songId)
        } else {
            favoriteDao.addFavorite(FavoriteSongEntity(songId = songId))
        }
    }

    suspend fun createPlaylist(name: String): Long {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Playlist name cannot be empty" }
        return playlistDao.insertPlaylist(PlaylistEntity(name = clean))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) playlistDao.renamePlaylist(playlistId, clean)
    }

    suspend fun deletePlaylist(playlistId: Long) = playlistDao.deletePlaylist(playlistId)

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val nextPos = playlistDao.nextPosition(playlistId)
        playlistDao.addSongToPlaylist(
            PlaylistSongCrossRef(playlistId = playlistId, songId = songId, position = nextPos)
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        playlistDao.removeSongFromPlaylist(playlistId, songId)

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        orderedSongIds.forEachIndexed { idx, sid ->
            playlistDao.updateSongPosition(playlistId, sid, idx)
        }
    }
}
