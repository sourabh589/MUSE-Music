package com.syvra.music.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.syvra.music.data.model.PlaylistWithSongs
import com.syvra.music.data.model.Song
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LocalSyvraGlass

@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    isFavorite: Boolean,
    playlists: List<PlaylistWithSongs>,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit = {},
    onAddToQueue: () -> Unit = {},
    onAddToPlaylist: (playlistId: Long) -> Unit = {},
    onViewInfo: () -> Unit = {},
    onShare: () -> Unit = {},
    onSetAsRingtone: () -> Unit = {},
    onDeleteSong: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalSyvraGlass.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showPlaylistSubmenu by remember { mutableStateOf(false) }

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        elevated = isCurrent || isSelected,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = "Select song",
                    tint = if (isSelected) glass.accent else glass.textSecondary,
                    modifier = Modifier.padding(end = 8.dp).size(22.dp)
                )
            }
            AlbumArtThumbnail(uri = song.albumArtUri, size = 48.dp, cornerRadius = 12.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Now playing",
                            tint = glass.accent,
                            modifier = Modifier.size(16.dp).padding(end = 4.dp)
                        )
                    }
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrent) glass.accent else glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${song.artist} • ${song.formattedDuration}",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!selectionMode) {
                IconButton(onClick = onClick) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Quick play",
                        tint = glass.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) glass.accent else glass.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = {
                    showPlaylistSubmenu = false
                    menuExpanded = true
                }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Song options",
                        tint = glass.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (menuExpanded) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (!showPlaylistSubmenu) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                            text = { Text("Play Now") },
                            onClick = { menuExpanded = false; onClick() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, null) },
                            text = { Text("Play Next") },
                            onClick = { menuExpanded = false; onPlayNext() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Queue, null) },
                            text = { Text("Add to Queue") },
                            onClick = { menuExpanded = false; onAddToQueue() }
                        )
                        if (playlists.isNotEmpty()) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null) },
                                text = { Text("Add to Playlist") },
                                onClick = { showPlaylistSubmenu = true }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null)
                            },
                            text = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                            onClick = { menuExpanded = false; onToggleFavorite() }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Info, null) },
                            text = { Text("View Song Information") },
                            onClick = { menuExpanded = false; onViewInfo() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Share, null) },
                            text = { Text("Share") },
                            onClick = { menuExpanded = false; onShare() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.NotificationsActive, null) },
                            text = { Text("Set as Ringtone") },
                            onClick = { menuExpanded = false; onSetAsRingtone() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = glass.danger) },
                            text = { Text("Delete Song", color = glass.danger) },
                            onClick = { menuExpanded = false; onDeleteSong() }
                        )
                    } else {
                        playlists.forEach { pl ->
                            DropdownMenuItem(
                                text = { Text("Add to ${pl.name}") },
                                onClick = {
                                    menuExpanded = false
                                    showPlaylistSubmenu = false
                                    onAddToPlaylist(pl.id)
                                }
                            )
                        }
                    }
                }
                }
            }
        }
    }
}
