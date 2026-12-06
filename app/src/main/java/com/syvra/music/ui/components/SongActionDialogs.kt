package com.syvra.music.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.syvra.music.data.model.Song
import com.syvra.music.ui.theme.LocalSyvraGlass

@Composable
fun SongInfoDialog(
    song: Song,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Song Information") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Title: ${song.title}", style = MaterialTheme.typography.bodyMedium)
                Text("Artist: ${song.artist}", style = MaterialTheme.typography.bodyMedium)
                Text("Album: ${song.album}", style = MaterialTheme.typography.bodyMedium)
                Text("Genre: ${song.genre}", style = MaterialTheme.typography.bodyMedium)
                Text("Duration: ${song.formattedDuration}", style = MaterialTheme.typography.bodyMedium)
                Text("Size: ${song.formattedSize}", style = MaterialTheme.typography.bodyMedium)
                Text("Format: ${song.mimeType}", style = MaterialTheme.typography.bodyMedium)
                if (song.filePath.isNotBlank()) {
                    Text("Path: ${song.filePath}", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun DeleteSongDialog(
    songs: List<Song>,
    onDismiss: () -> Unit,
    onRemoveFromLibrary: (List<Song>) -> Unit,
    onDeleteFromDevice: (List<Song>) -> Unit
) {
    val glass = LocalSyvraGlass.current
    val isSingle = songs.size == 1
    val first = songs.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isSingle) "Delete Song?" else "Delete ${songs.size} Songs?")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isSingle && first != null) {
                    Text(first.title, style = MaterialTheme.typography.titleMedium)
                    Text("${first.artist} • ${first.formattedSize}", style = MaterialTheme.typography.labelMedium)
                    if (first.filePath.isNotBlank()) {
                        Text(first.filePath, style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Text("Review: ${songs.size} selected tracks.", style = MaterialTheme.typography.titleMedium)
                    songs.take(4).forEach { s ->
                        Text("• ${s.title} (${s.formattedSize})", style = MaterialTheme.typography.labelSmall)
                    }
                    if (songs.size > 4) {
                        Text("...and ${songs.size - 4} more", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• Remove from Library: Hides from MUSE only (keeps file).\n• Delete from Device: Permanently erases audio file(s).",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onDeleteFromDevice(songs) }) {
                Text("Delete from Device", color = glass.danger)
            }
        },
        dismissButton = {
            TextButton(onClick = { onRemoveFromLibrary(songs) }) {
                Text("Remove from Library")
            }
        }
    )
}
