package com.syvra.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.syvra.music.data.model.PlaylistWithSongs
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.formatTimeMs
import com.syvra.music.data.recommendation.MoodPlaylist
import com.syvra.music.ui.components.AlbumArtThumbnail
import com.syvra.music.ui.components.CreatePlaylistDialog
import com.syvra.music.ui.components.SongRow
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass

@Composable
fun PlaylistsScreen(
    moodPlaylistsTitle: String,
    customPlaylistsTitle: String,
    moodPlaylists: List<MoodPlaylist>,
    playlists: List<PlaylistWithSongs>,
    favoriteIds: Set<Long>,
    currentSongId: Long?,
    showAlbumArt: Boolean,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onShufflePlaylist: (List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, Long) -> Unit,
    onReorderPlaylist: (Long, List<Long>) -> Unit,
    contentBottomPadding: Dp
) {
    val glass = LocalSyvraGlass.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistWithSongs?>(null) }
    var openedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var openedMoodId by remember { mutableStateOf<String?>(null) }

    val openedPlaylist = playlists.firstOrNull { it.id == openedPlaylistId }
    val openedMood = moodPlaylists.firstOrNull { it.id == openedMoodId }

    if (showCreateDialog) {
        CreatePlaylistDialog(onDismiss = { showCreateDialog = false }, onCreate = onCreatePlaylist)
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { if (it.length <= 40) newName = it }, label = { Text("Playlist name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = { onRenamePlaylist(target.id, newName); renameTarget = null }, enabled = newName.trim().isNotEmpty()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(modifier = Modifier.height(12.dp))

        // Opened Mood Playlist Detail
        if (openedMood != null) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { openedMoodId = null }) { Icon(Icons.Rounded.ArrowBack, "Back", tint = glass.textPrimary) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(openedMood.title, style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                    Text("${openedMood.songs.size} songs • ${openedMood.totalDurationFormatted}", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
                }
                IconButton(onClick = { onShufflePlaylist(openedMood.songs) }) { Icon(Icons.Rounded.Shuffle, "Shuffle", tint = glass.textPrimary) }
                LiquidGlassPill(selected = true, onClick = { onPlaySongs(openedMood.songs, 0) }) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Text("Play", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = contentBottomPadding)) {
                itemsIndexed(openedMood.songs, key = { _, s -> s.id }) { idx, song ->
                    SongRow(
                        song = if (showAlbumArt) song else song.copy(albumArtUri = null),
                        isCurrent = song.id == currentSongId,
                        isFavorite = song.id in favoriteIds,
                        playlists = playlists,
                        onClick = { onPlaySongs(openedMood.songs, idx) },
                        onToggleFavorite = { onToggleFavorite(song.id) }
                    )
                }
            }
            return
        }

        // Opened Custom Playlist Detail
        if (openedPlaylist != null) {
            val totalMs = openedPlaylist.songs.sumOf { it.durationMs }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { openedPlaylistId = null }) { Icon(Icons.Rounded.ArrowBack, "Back", tint = glass.textPrimary) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(openedPlaylist.name, style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${openedPlaylist.songs.size} songs • ${formatTimeMs(totalMs)}", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
                }
                IconButton(onClick = { renameTarget = openedPlaylist }) { Icon(Icons.Rounded.Edit, "Rename", tint = glass.textPrimary) }
                if (openedPlaylist.songs.isNotEmpty()) {
                    IconButton(onClick = { onShufflePlaylist(openedPlaylist.songs) }) { Icon(Icons.Rounded.Shuffle, "Shuffle", tint = glass.textPrimary) }
                    LiquidGlassPill(selected = true, onClick = { onPlaySongs(openedPlaylist.songs, 0) }) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                            Text("Play", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (openedPlaylist.songs.isEmpty()) {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Text("This playlist is empty. Add songs from the three-dot menu in My Music.", style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary, modifier = Modifier.padding(18.dp))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = contentBottomPadding)) {
                    itemsIndexed(openedPlaylist.songs, key = { _, s -> s.id }) { index, song ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SongRow(
                                song = if (showAlbumArt) song else song.copy(albumArtUri = null),
                                isCurrent = song.id == currentSongId,
                                isFavorite = song.id in favoriteIds,
                                playlists = emptyList(),
                                onClick = { onPlaySongs(openedPlaylist.songs, index) },
                                onToggleFavorite = { onToggleFavorite(song.id) },
                                modifier = Modifier.weight(1f)
                            )
                            Column {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val ids = openedPlaylist.songs.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(index)
                                            ids.add(index - 1, moved)
                                            onReorderPlaylist(openedPlaylist.id, ids)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(30.dp)
                                ) { Icon(Icons.Rounded.ArrowUpward, "Up", tint = glass.textSecondary, modifier = Modifier.size(16.dp)) }
                                IconButton(
                                    onClick = {
                                        if (index < openedPlaylist.songs.lastIndex) {
                                            val ids = openedPlaylist.songs.map { it.id }.toMutableList()
                                            val moved = ids.removeAt(index)
                                            ids.add(index + 1, moved)
                                            onReorderPlaylist(openedPlaylist.id, ids)
                                        }
                                    },
                                    enabled = index < openedPlaylist.songs.lastIndex,
                                    modifier = Modifier.size(30.dp)
                                ) { Icon(Icons.Rounded.ArrowDownward, "Down", tint = glass.textSecondary, modifier = Modifier.size(16.dp)) }
                            }
                            IconButton(onClick = { onRemoveFromPlaylist(openedPlaylist.id, song.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove", tint = glass.textSecondary)
                            }
                        }
                    }
                }
            }
            return
        }

        // Main Playlists Overview
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Playlists", style = MaterialTheme.typography.headlineLarge, color = glass.textPrimary)
                Text("Smart moods & offline collections", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
            }
            LiquidGlassPill(selected = true, onClick = { showCreateDialog = true }) {
                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = contentBottomPadding)) {
            if (moodPlaylists.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(moodPlaylistsTitle, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(moodPlaylists, key = { it.id }) { mood ->
                            LiquidGlassCard(
                                modifier = Modifier.width(184.dp),
                                cornerRadius = 20.dp,
                                elevated = true,
                                onClick = { openedMoodId = mood.id }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    AlbumArtThumbnail(uri = if (showAlbumArt) mood.artworkUri else null, size = 160.dp, cornerRadius = 14.dp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(mood.title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${mood.songs.size} songs • ${mood.totalDurationFormatted}", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(customPlaylistsTitle, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            }

            if (playlists.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Text(
                            text = "No custom playlists yet. Tap 'New' to create one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    val coverArt = if (showAlbumArt) playlist.songs.firstOrNull { it.albumArtUri != null }?.albumArtUri else null
                    val totalMs = playlist.songs.sumOf { it.durationMs }
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, onClick = { openedPlaylistId = playlist.id }) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (coverArt != null) {
                                AlbumArtThumbnail(uri = coverArt, size = 50.dp, cornerRadius = 12.dp)
                            } else {
                                Icon(Icons.Rounded.QueueMusic, null, tint = glass.accent, modifier = Modifier.size(34.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${playlist.songs.size} songs • ${formatTimeMs(totalMs)}", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
                            }
                            IconButton(onClick = { renameTarget = playlist }) { Icon(Icons.Rounded.Edit, "Rename", tint = glass.textSecondary) }
                            IconButton(onClick = { onDeletePlaylist(playlist.id) }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = glass.textSecondary) }
                        }
                    }
                }
            }
        }
    }
}
