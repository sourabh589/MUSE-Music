package com.syvra.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.syvra.music.online.DriveAudioTrack
import com.syvra.music.online.RadioCategory
import com.syvra.music.online.RadioStation
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass

private enum class OnlineTab(val label: String) {
    RADIO("Live Radio"),
    DRIVE_CLOUD("Drive Cloud"),
    TAG_FIXER("Fix Art & Tags")
}

@Composable
fun OnlineDiscoverSheetContent(
    selectedCategory: RadioCategory,
    stations: List<RadioStation>,
    isLoadingRadio: Boolean,
    driveTracks: List<DriveAudioTrack>,
    isLoadingDrive: Boolean,
    driveEmail: String?,
    isFixingMetadata: Boolean,
    onSelectCategory: (RadioCategory) -> Unit,
    onPlayRadioStation: (RadioStation) -> Unit,
    onLoadDriveTracks: () -> Unit,
    onPlayDriveTrack: (DriveAudioTrack) -> Unit,
    onFixAllMissingMetadata: () -> Unit
) {
    val glass = LocalSyvraGlass.current
    var activeTab by remember { mutableStateOf(OnlineTab.RADIO) }

    LaunchedEffect(activeTab) {
        if (activeTab == OnlineTab.RADIO && stations.isEmpty()) {
            onSelectCategory(selectedCategory)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Online Features (Optional)", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OnlineTab.entries.forEach { tab ->
                val selected = activeTab == tab
                LiquidGlassPill(selected = selected, onClick = { activeTab = tab }, modifier = Modifier.weight(1f)) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) glass.accent else glass.textPrimary,
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
            }
        }

        when (activeTab) {
            OnlineTab.RADIO -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RadioCategory.entries) { cat ->
                        val selected = cat == selectedCategory
                        LiquidGlassPill(selected = selected, onClick = { onSelectCategory(cat) }) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.accent else glass.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                if (isLoadingRadio) {
                    Row(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(color = glass.accent)
                    }
                } else if (stations.isEmpty()) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Text(
                            text = "No radio stations loaded. Check your internet connection and tap a category.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(stations, key = { it.id }) { station ->
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, onClick = { onPlayRadioStation(station) }) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Radio, null, tint = glass.accent, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(station.name, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${station.genre} • ${station.country}", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                                    }
                                    Icon(Icons.Rounded.PlayArrow, "Stream", tint = glass.accent)
                                }
                            }
                        }
                    }
                }
            }

            OnlineTab.DRIVE_CLOUD -> {
                if (driveEmail.isNullOrBlank()) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Text(
                            text = "Connect your Google account in Settings -> More Settings & Tools -> Backup & Restore first to stream your personal Google Drive audio files.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LiquidGlassPill(selected = true, onClick = onLoadDriveTracks) {
                        Text("Load Audio from $driveEmail", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                    }
                    if (isLoadingDrive) {
                        Row(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(color = glass.accent)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(driveTracks, key = { it.fileId }) { track ->
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, onClick = { onPlayDriveTrack(track) }) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CloudQueue, null, tint = glass.accent, modifier = Modifier.size(24.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(track.title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Google Drive Stream", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                                        }
                                        Icon(Icons.Rounded.PlayArrow, "Play", tint = glass.accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OnlineTab.TAG_FIXER -> {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoFixHigh, null, tint = glass.accent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Missing Album Art & Tag Fixer", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        }
                        Text(
                            text = "Fetches missing high-resolution cover art, artist names, and genres for your offline tracks and saves them locally for permanent offline use.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        if (isFixingMetadata) {
                            CircularProgressIndicator(color = glass.accent)
                        } else {
                            LiquidGlassPill(selected = true, onClick = onFixAllMissingMetadata) {
                                Text("Scan & Fix Missing Art / Tags", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
