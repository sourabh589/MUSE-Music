package com.syvra.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.syvra.music.data.local.LyricsParser
import com.syvra.music.data.local.SongLyrics
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass

@Composable
fun LyricsSheetContent(
    songTitle: String,
    lyrics: SongLyrics?,
    positionMs: Long,
    onLoadManualLyrics: () -> Unit,
    onFetchOnlineLyrics: () -> Unit
) {
    val glass = LocalSyvraGlass.current
    val activeIdx = LyricsParser.activeLineIndex(lyrics, positionMs)
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Lyrics", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                Text(songTitle, style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassPill(selected = true, onClick = onFetchOnlineLyrics) {
                    Text("Fetch Online", style = MaterialTheme.typography.labelSmall, color = glass.accent, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                }
                LiquidGlassPill(selected = false, onClick = onLoadManualLyrics) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.UploadFile, null, tint = glass.textPrimary)
                        Text(" .LRC", style = MaterialTheme.typography.labelSmall, color = glass.textPrimary)
                    }
                }
            }
        }

        if (lyrics == null) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lyrics unavailable offline", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Text(
                        text = "Place a matching .lrc or .txt file next to your song, or tap 'Load .LRC' above to import lyrics manually.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(lyrics.lines) { idx, line ->
                    val isActive = idx == activeIdx
                    Text(
                        text = line.text,
                        style = if (isActive) {
                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = if (isActive) glass.accent else glass.textSecondary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
