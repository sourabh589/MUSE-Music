package com.syvra.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.syvra.music.data.model.Album
import com.syvra.music.data.model.Artist
import com.syvra.music.data.model.ListeningHistoryEntity
import com.syvra.music.data.model.PlaylistWithSongs
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.SongPlayStatEntity
import com.syvra.music.data.model.SortOrder
import com.syvra.music.ui.components.AlbumArtThumbnail
import com.syvra.music.ui.components.SongRow
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass
import com.syvra.music.ui.theme.LocalSyvraStrings

enum class MyMusicFilter(val label: String) {
    ALL_SONGS("All Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FOLDERS("Folders"),
    FAVORITES("Favorites"),
    RECENTLY_PLAYED("Recently Played"),
    RECENTLY_ADDED("Recently Added"),
    MOST_PLAYED("Most Played")
}

@Composable
fun MyMusicScreen(
    initialFilter: MyMusicFilter = MyMusicFilter.ALL_SONGS,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    favoriteIds: Set<Long>,
    playlists: List<PlaylistWithSongs>,
    listeningHistory: List<ListeningHistoryEntity>,
    playStats: List<SongPlayStatEntity>,
    currentSongId: Long?,
    showAlbumArt: Boolean,
    searchQuery: String,
    sortOrder: SortOrder,
    isScanning: Boolean,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onRefresh: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit,
    onViewSongInfo: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onSetAsRingtone: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit,
    onDeleteMultipleSongs: (List<Song>) -> Unit,
    contentBottomPadding: Dp
) {
    val glass = LocalSyvraGlass.current
    val strings = LocalSyvraStrings.current
    var selectedFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val songMap = remember(songs) { songs.associateBy { it.id } }
    val statMap = remember(playStats) { playStats.associateBy { it.songId } }

    val activeSongList = when (selectedFilter) {
        MyMusicFilter.FAVORITES -> songs.filter { it.id in favoriteIds }
        MyMusicFilter.RECENTLY_PLAYED -> listeningHistory.mapNotNull { songMap[it.songId] }.distinctBy { it.id }
        MyMusicFilter.RECENTLY_ADDED -> songs.sortedByDescending { it.dateAddedSec }
        MyMusicFilter.MOST_PLAYED -> songs.filter { (statMap[it.id]?.playCount ?: 0) > 0 }
            .sortedByDescending { statMap[it.id]?.playCount ?: 0 }
        else -> songs
    }

    val genresGrouped = remember(songs) { songs.groupBy { it.genre }.toSortedMap() }
    val foldersGrouped = remember(songs) { songs.groupBy { it.folderName }.toSortedMap() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(strings.myMusic, style = MaterialTheme.typography.headlineLarge, color = glass.textPrimary)
                Text("${songs.size} ${strings.myMusicSubtitle}", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    selectionMode = !selectionMode
                    if (!selectionMode) selectedIds = emptySet()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = "Multi-select",
                        tint = if (selectionMode) glass.accent else glass.textPrimary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, "Rescan", tint = glass.textPrimary)
                }
                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(Icons.Rounded.Sort, "Sort", tint = glass.textPrimary)
                    }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(if (order == sortOrder) "• ${order.label}" else order.label) },
                                onClick = { sortMenuExpanded = false; onSortChange(order) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!hasAudioPermission) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, elevated = true) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Allow Offline Music Access", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                    Text("Grant audio permission to browse your songs, albums, artists, genres, and folders.", style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary)
                    LiquidGlassPill(selected = true, onClick = onRequestPermission) {
                        Text("Grant Audio Permission", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
                    }
                }
            }
            return
        }

        // Search bar (title, artist, album, genre, folder)
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = glass.textSecondary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass.textPrimary),
                        cursorBrush = SolidColor(glass.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, "Clear", tint = glass.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MyMusicFilter.entries) { filter ->
                LiquidGlassPill(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter }
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedFilter == filter) glass.accent else glass.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (selectionMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${selectedIds.size} selected", style = MaterialTheme.typography.titleMedium, color = glass.accent)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPill(selected = false, onClick = { selectionMode = false; selectedIds = emptySet() }) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                    LiquidGlassPill(
                        selected = true,
                        onClick = {
                            val chosen = songs.filter { it.id in selectedIds }
                            if (chosen.isNotEmpty()) {
                                onDeleteMultipleSongs(chosen)
                                selectionMode = false
                                selectedIds = emptySet()
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = glass.danger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", style = MaterialTheme.typography.labelMedium, color = glass.danger)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (isScanning) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = glass.accent)
            }
            return
        }

        val isSongListMode = selectedFilter in setOf(
            MyMusicFilter.ALL_SONGS, MyMusicFilter.FAVORITES,
            MyMusicFilter.RECENTLY_PLAYED, MyMusicFilter.RECENTLY_ADDED, MyMusicFilter.MOST_PLAYED
        )

        if (isSongListMode && !selectionMode) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 14.dp,
                    elevated = true,
                    onClick = { if (activeSongList.isNotEmpty()) onPlaySongs(activeSongList, 0) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${strings.playAll} (${activeSongList.size})", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary)
                    }
                }
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 14.dp,
                    onClick = { onShuffleAll(activeSongList) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shuffle, null, tint = glass.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.shuffle, style = MaterialTheme.typography.labelMedium, color = glass.textPrimary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        when (selectedFilter) {
            MyMusicFilter.ALL_SONGS, MyMusicFilter.FAVORITES,
            MyMusicFilter.RECENTLY_PLAYED, MyMusicFilter.RECENTLY_ADDED, MyMusicFilter.MOST_PLAYED -> {
                if (activeSongList.isEmpty()) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Text(
                            text = "No tracks found in ${selectedFilter.label}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = contentBottomPadding)
                    ) {
                        itemsIndexed(activeSongList, key = { _, s -> s.id }) { index, song ->
                            val displaySong = if (showAlbumArt) song else song.copy(albumArtUri = null)
                            SongRow(
                                song = displaySong,
                                isCurrent = song.id == currentSongId,
                                isFavorite = song.id in favoriteIds,
                                playlists = playlists,
                                selectionMode = selectionMode,
                                isSelected = song.id in selectedIds,
                                onClick = {
                                    if (selectionMode) {
                                        selectedIds = if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
                                    } else {
                                        onPlaySongs(activeSongList, index)
                                    }
                                },
                                onToggleFavorite = { onToggleFavorite(song.id) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToQueue = { onAddToQueue(song) },
                                onAddToPlaylist = { pid -> onAddToPlaylist(pid, song.id) },
                                onViewInfo = { onViewSongInfo(song) },
                                onShare = { onShareSong(song) },
                                onSetAsRingtone = { onSetAsRingtone(song) },
                                onDeleteSong = { onDeleteSong(song) }
                            )
                        }
                    }
                }
            }

            MyMusicFilter.ALBUMS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = contentBottomPadding)
                ) {
                    items(albums, key = { "${it.id}_${it.name}" }) { album ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, onClick = { onPlaySongs(album.songs, 0) }) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AlbumArtThumbnail(uri = if (showAlbumArt) album.albumArtUri else null, size = 54.dp, cornerRadius = 14.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(album.name, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${album.artist} • ${album.songCount} songs", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary, maxLines = 1)
                                }
                                Icon(Icons.Rounded.Album, null, tint = glass.accent)
                            }
                        }
                    }
                }
            }

            MyMusicFilter.ARTISTS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = contentBottomPadding)
                ) {
                    items(artists, key = { it.name }) { artist ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, onClick = { onPlaySongs(artist.songs, 0) }) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Person, null, tint = glass.accent, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1)
                                    Text("${artist.songCount} tracks • ${artist.albumCount} albums", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            MyMusicFilter.GENRES -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = contentBottomPadding)
                ) {
                    items(genresGrouped.entries.toList(), key = { it.key }) { (genre, list) ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, onClick = { onPlaySongs(list, 0) }) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MusicNote, null, tint = glass.accent, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(genre, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                                    Text("${list.size} tracks", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
                                }
                                Icon(Icons.Rounded.PlayArrow, null, tint = glass.accent)
                            }
                        }
                    }
                }
            }

            MyMusicFilter.FOLDERS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = contentBottomPadding)
                ) {
                    items(foldersGrouped.entries.toList(), key = { it.key }) { (folder, list) ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, onClick = { onPlaySongs(list, 0) }) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Folder, null, tint = glass.accent, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                                    Text("${list.size} audio files", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
                                }
                                Icon(Icons.Rounded.PlayArrow, null, tint = glass.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}
