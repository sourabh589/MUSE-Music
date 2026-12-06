package com.syvra.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.syvra.music.BuildConfig
import com.syvra.music.R
import com.syvra.music.data.local.AppLanguage
import com.syvra.music.data.local.PlayerAppearanceStyle
import com.syvra.music.data.local.SyvraAppTheme
import com.syvra.music.data.local.UiSurfaceStyle
import com.syvra.music.data.model.ExcludedFolderEntity
import com.syvra.music.data.model.ListeningHistoryEntity
import com.syvra.music.data.model.SleepTimerState
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.SongPlayStatEntity
import com.syvra.music.data.model.formatTimeMs
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass
import com.syvra.music.ui.theme.LocalSyvraStrings

@Composable
fun SettingsScreen(
    totalListeningMs: Long,
    playStats: List<SongPlayStatEntity>,
    allSongs: List<Song>,
    rawSongs: List<Song>,
    removedSongIds: Set<Long>,
    listeningHistory: List<ListeningHistoryEntity>,
    driveAccountEmail: String?,
    lastBackupDate: String?,
    isDriveBusy: Boolean,
    uiSurfaceStyle: UiSurfaceStyle,
    playerStyle: PlayerAppearanceStyle,
    appTheme: SyvraAppTheme,
    isLightMode: Boolean,
    dynamicAlbumTint: Boolean,
    appLanguage: AppLanguage,
    showLyrics: Boolean,
    autoFetchLyrics: Boolean,
    showAlbumArt: Boolean,
    notificationsEnabled: Boolean,
    notificationControls: Boolean,
    notificationArtwork: Boolean,
    personalizedRecommendations: Boolean,
    gaplessPlayback: Boolean,
    resumeLastSong: Boolean,
    audioFocusEnabled: Boolean,
    playbackSpeed: Float,
    sleepTimerState: SleepTimerState,
    folderPaths: List<String>,
    excludedFolders: List<ExcludedFolderEntity>,
    deviceName: String,
    userName: String,
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onBackupToDrive: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onExportLocalBackup: () -> Unit,
    onImportLocalBackup: () -> Unit,
    onSelectUiSurfaceStyle: (UiSurfaceStyle) -> Unit,
    onOpenPlayerAppearance: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenMusicRoom: () -> Unit,
    onOpenRingtoneCreator: () -> Unit,
    onOpenOnlineTools: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onToggleLightMode: (Boolean) -> Unit,
    onToggleDynamicTint: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleShowLyrics: (Boolean) -> Unit,
    onToggleAutoFetchLyrics: (Boolean) -> Unit,
    onToggleShowAlbumArt: (Boolean) -> Unit,
    onToggleNotificationsEnabled: (Boolean) -> Unit,
    onToggleNotificationControls: (Boolean) -> Unit,
    onToggleNotificationArtwork: (Boolean) -> Unit,
    onTogglePersonalizedRecommendations: (Boolean) -> Unit,
    onToggleGaplessPlayback: (Boolean) -> Unit,
    onToggleResumeLastSong: (Boolean) -> Unit,
    onToggleAudioFocus: (Boolean) -> Unit,
    onClearListeningHistory: () -> Unit,
    onRescanLibrary: () -> Unit,
    onRestoreRemovedSong: (Long) -> Unit,
    onRestoreAllRemovedSongs: () -> Unit,
    onDeletePermanentlyFromDevice: (List<Song>) -> Unit,
    onExcludeFolder: (String) -> Unit,
    onUnexcludeFolder: (String) -> Unit,
    onSaveDeviceName: (String) -> Unit,
    onSaveUserName: (String) -> Unit,
    contentBottomPadding: Dp
) {
    val glass = LocalSyvraGlass.current
    val strings = LocalSyvraStrings.current
    val context = LocalContext.current
    var nameInput by remember(deviceName) { mutableStateOf(deviceName) }
    var userInput by remember(userName) { mutableStateOf(userName) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showHiddenDialog by remember { mutableStateOf(false) }
    var showDeletedDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(false) }

    val totalMinutes = (totalListeningMs / 60_000L)
    val totalPlays = playStats.sumOf { it.playCount }
    val songMap = remember(allSongs) { allSongs.associateBy { it.id } }
    val topSong = playStats.maxByOrNull { it.playCount }?.let { songMap[it.songId] }
    val topArtist = allSongs
        .groupBy { it.artist }
        .maxByOrNull { (_, list) -> list.sumOf { s -> playStats.find { it.songId == s.id }?.playCount ?: 0 } }
        ?.key ?: "—"

    val removedSongsList = remember(rawSongs, removedSongIds) {
        rawSongs.filter { it.id in removedSongIds }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Listening History (${listeningHistory.size})") },
            text = {
                if (listeningHistory.isEmpty()) Text("No offline tracks played yet.")
                else LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listeningHistory, key = { it.id }) { item ->
                        Column {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.artist, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistoryDialog = false }) { Text("Close") } },
            dismissButton = {
                if (listeningHistory.isNotEmpty()) {
                    TextButton(onClick = { onClearListeningHistory(); showHistoryDialog = false }) { Text("Clear History") }
                }
            }
        )
    }

    if (showHiddenDialog) {
        val excludedSet = excludedFolders.map { it.folderPath }.toSet()
        val allPaths = (folderPaths + excludedSet).distinct().sorted()
        AlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            title = { Text("Hidden Files & Excluded Folders") },
            text = {
                if (allPaths.isEmpty()) Text("No audio folders found yet.")
                else LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allPaths) { path ->
                        val isExcluded = path in excludedSet
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(path, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { if (isExcluded) onUnexcludeFolder(path) else onExcludeFolder(path) }) {
                                Text(if (isExcluded) "Restore" else "Hide")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHiddenDialog = false }) { Text("Done") } }
        )
    }

    if (showDeletedDialog) {
        AlertDialog(
            onDismissRequest = { showDeletedDialog = false },
            title = { Text("Recently Deleted (${removedSongsList.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Songs removed from SYVRA library stay on your device until you permanently delete them.",
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (removedSongsList.isEmpty()) {
                        Text("No recently removed library songs.")
                    } else {
                        LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(removedSongsList, key = { it.id }) { s ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                        Text(s.artist, style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onRestoreRemovedSong(s.id) }) { Text("Restore") }
                                    TextButton(onClick = {
                                        showDeletedDialog = false
                                        onDeletePermanentlyFromDevice(listOf(s))
                                    }) { Text("Erase", color = glass.danger) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDeletedDialog = false }) { Text("Close") } },
            dismissButton = {
                if (removedSongsList.isNotEmpty()) {
                    TextButton(onClick = { onRestoreAllRemovedSongs(); showDeletedDialog = false }) { Text("Restore All") }
                }
            }
        )
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            title = { Text("MUSE Privacy Policy") },
            text = {
                Text(
                    "MUSE is 100% offline-first. Your audio files, listening history, playlists, and recommendations are stored locally on your device. " +
                        "Optional Google Drive backup only stores app metadata (playlists, favorites, preferences) in your private Google Drive AppData folder and never uploads your audio files."
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacyPolicyDialog = false }) { Text("OK") } }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licences") },
            text = {
                Text("• Jetpack Compose & Material 3 (Apache 2.0)\n• AndroidX Media3 / ExoPlayer (Apache 2.0)\n• AndroidX Room & DataStore (Apache 2.0)\n• Coil Image Loading (Apache 2.0)")
            },
            confirmButton = { TextButton(onClick = { showLicensesDialog = false }) { Text("Close") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding)
    ) {
        item {
            Column {
                Text(strings.settingsTitle, style = MaterialTheme.typography.headlineLarge, color = glass.textPrimary)
                Text("MUSE • Music, Made Yours.", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
            }
        }

        // A. PLAYTIME
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, elevated = true) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.playtimeSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    Text("Total Listening Time: $totalMinutes min ($totalPlays plays)", style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                    Text("Monthly Summary: $totalPlays offline tracks played", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                    Text("Top Song: ${topSong?.title ?: "Play songs to see stats"}", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                    Text("Top Artist: $topArtist", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                }
            }
        }

        // MINIMAL TOGGLE FOR ALL EXTRA/ADVANCED SETTINGS
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                onClick = { showAdvancedOptions = !showAdvancedOptions }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "More Settings & Tools",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = if (showAdvancedOptions) "Backup, Playback, Notifications, Language, Privacy" else "Tap to show Backup, Playback, Language & Privacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary
                        )
                    }
                    Switch(checked = showAdvancedOptions, onCheckedChange = { showAdvancedOptions = it })
                }
            }
        }

        // B. BACKUP & RESTORE — GOOGLE DRIVE
        item {
            AnimatedVisibility(visible = showAdvancedOptions) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.backupSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    Text(
                        text = if (driveAccountEmail != null) "Connected: $driveAccountEmail" else "Not connected to Google Drive",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "Last backup: ${lastBackupDate ?: "Never"} • Saves playlists, favorites, and preferences only (audio files stay local).",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary
                    )
                    if (isDriveBusy) {
                        CircularProgressIndicator(color = glass.accent, modifier = Modifier.size(28.dp))
                    } else if (driveAccountEmail == null) {
                        LiquidGlassPill(selected = true, onClick = onConnectGoogleDrive) {
                            Text(strings.connectGoogle, style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPill(selected = true, onClick = onBackupToDrive, modifier = Modifier.weight(1f)) {
                                Text(strings.backupNow, style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(vertical = 9.dp))
                            }
                            LiquidGlassPill(selected = false, onClick = onRestoreFromDrive, modifier = Modifier.weight(1f)) {
                                Text(strings.restore, style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 9.dp))
                            }
                        }
                        LiquidGlassPill(selected = false, onClick = onDisconnectGoogleDrive) {
                            Text("Disconnect Account", style = MaterialTheme.typography.labelMedium, color = glass.danger, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassPill(selected = false, onClick = onExportLocalBackup, modifier = Modifier.weight(1f)) {
                            Text("Export File", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        LiquidGlassPill(selected = false, onClick = onImportLocalBackup, modifier = Modifier.weight(1f)) {
                            Text("Import File", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
            }
            }
        }

        // C. THEME & PLAYER APPEARANCE
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.themeSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    Text("UI Surface Finish (Whole App)", style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiSurfaceStyle.entries.forEach { surface ->
                            val selected = uiSurfaceStyle == surface
                            LiquidGlassPill(
                                selected = selected,
                                onClick = { onSelectUiSurfaceStyle(surface) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = surface.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) glass.accent else glass.textPrimary,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Player Style", style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                            Text(playerStyle.title, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                        }
                        LiquidGlassPill(selected = true, onClick = onOpenPlayerAppearance) {
                            Text("Choose Style", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App Color Theme", style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                            Text(appTheme.title, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                        }
                        LiquidGlassPill(selected = false, onClick = onOpenThemeStudio) {
                            Text("Theme Studio", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                        }
                    }
                }
            }
        }

        // D. SLEEP TIMER
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.sleepTimerSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                        Text(
                            text = if (sleepTimerState.isActive) {
                                if (sleepTimerState.stopAtEndOfTrack) "Stops at end of song" else "${formatTimeMs(sleepTimerState.remainingMs)} remaining"
                            } else "Off • Set preset, custom minutes, or end of song",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary
                        )
                    }
                    LiquidGlassPill(selected = true, onClick = onOpenSleepTimer) {
                        Text("Configure", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }
            }
        }

        // E. HIDDEN FILES & F. RECENTLY DELETED
        item {
            AnimatedVisibility(visible = showAdvancedOptions) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.hiddenDeletedSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassPill(selected = false, onClick = { showHiddenDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Hidden (${excludedFolders.size})", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 9.dp))
                        }
                        LiquidGlassPill(selected = false, onClick = { showDeletedDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Deleted (${removedSongsList.size})", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 9.dp))
                        }
                    }
                    LiquidGlassPill(selected = true, onClick = onRescanLibrary) {
                        Text("Rescan Offline Library", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
            }
        }

        // G. PLAYBACK SETTINGS
        item {
            AnimatedVisibility(visible = showAdvancedOptions) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.playbackSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    SettingSwitchRow("Gapless Playback", "Smooth transitions between tracks", gaplessPlayback, onToggleGaplessPlayback)
                    SettingSwitchRow("Resume Last Played Song", "Restore last track when reopening app", resumeLastSong, onToggleResumeLastSong)
                    SettingSwitchRow("Audio Focus", "Pause automatically for calls & other media", audioFocusEnabled, onToggleAudioFocus)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassPill(selected = true, onClick = onOpenEqualizer, modifier = Modifier.weight(1f)) {
                            Text("Equalizer", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(vertical = 9.dp))
                        }
                        LiquidGlassPill(selected = false, onClick = onOpenSleepTimer, modifier = Modifier.weight(1f)) {
                            Text("Speed (${String.format("%.2gx", playbackSpeed)})", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 9.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassPill(selected = false, onClick = onOpenMusicRoom, modifier = Modifier.weight(1f)) {
                            Text("Wi-Fi Music Room", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 9.dp))
                        }
                        LiquidGlassPill(selected = false, onClick = onOpenRingtoneCreator, modifier = Modifier.weight(1f)) {
                            Text("Ringtone Creator", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 9.dp))
                        }
                    }
                    LiquidGlassPill(selected = true, onClick = onOpenOnlineTools) {
                        Text("Online Radio, Drive Cloud & Tag Fixer", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                    }
                }
            }
            }
        }

        // H. NOTIFICATION SETTINGS
        item {
            AnimatedVisibility(visible = showAdvancedOptions) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.notificationSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    SettingSwitchRow("Playback Notifications", "Show active song notification", notificationsEnabled, onToggleNotificationsEnabled)
                    SettingSwitchRow("Notification Controls", "Play, pause & skip buttons in shade", notificationControls, onToggleNotificationControls)
                    SettingSwitchRow("Artwork in Notifications", "Display album art on media notification", notificationArtwork, onToggleNotificationArtwork)
                }
            }
            }
        }

        // I. LANGUAGE & J. DISPLAY & PRIVACY
        item {
            AnimatedVisibility(visible = showAdvancedOptions) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.languagePrivacySection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.languageLabel, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                            Text(appLanguage.label, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                        }
                        Box {
                            LiquidGlassPill(selected = true, onClick = { languageMenuExpanded = true }) {
                                Text(strings.changeBtn, style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                            }
                            DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                                AppLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(text = { Text(lang.label) }, onClick = { languageMenuExpanded = false; onSelectLanguage(lang) })
                                }
                            }
                        }
                    }
                    SettingSwitchRow("Light Mode", "Switch between dark and light app theme", isLightMode, onToggleLightMode)
                    SettingSwitchRow("Dynamic Background Tint", "Tint backdrop from album artwork", dynamicAlbumTint, onToggleDynamicTint)
                    SettingSwitchRow("Show Album Artwork", "Display cover art in lists and player", showAlbumArt, onToggleShowAlbumArt)
                    SettingSwitchRow("Show Lyrics", "Display lyrics preview & full lyrics", showLyrics, onToggleShowLyrics)
                    SettingSwitchRow("Auto-Fetch Online Lyrics", "Download synced .lrc when offline lyrics are missing", autoFetchLyrics, onToggleAutoFetchLyrics)
                    SettingSwitchRow("Personalized Recommendations", "Generate local Home mixes from listening", personalizedRecommendations, onTogglePersonalizedRecommendations)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassPill(selected = true, onClick = { showHistoryDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("History (${listeningHistory.size})", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(vertical = 9.dp))
                        }
                        LiquidGlassPill(selected = false, onClick = onClearListeningHistory, modifier = Modifier.weight(1f)) {
                            Text("Clear History", style = MaterialTheme.typography.labelMedium, color = glass.danger, modifier = Modifier.padding(vertical = 9.dp))
                        }
                    }
                }
            }
            }
        }

        // K. FEEDBACK
        item {
            AnimatedVisibility(visible = showAdvancedOptions) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.feedbackSection, style = MaterialTheme.typography.titleMedium, color = glass.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassPill(
                            selected = true,
                            onClick = {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:")
                                    putExtra(Intent.EXTRA_SUBJECT, "MUSE v${BuildConfig.VERSION_NAME} Feedback")
                                }
                                runCatching { context.startActivity(Intent.createChooser(emailIntent, "Send Feedback")) }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Send Feedback", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(vertical = 9.dp))
                        }
                        LiquidGlassPill(
                            selected = false,
                            onClick = {
                                val bugIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:")
                                    putExtra(Intent.EXTRA_SUBJECT, "Bug Report — MUSE v${BuildConfig.VERSION_NAME}")
                                    putExtra(Intent.EXTRA_TEXT, "Device: ${android.os.Build.MODEL}\nAndroid: ${android.os.Build.VERSION.RELEASE}\nIssue:\n")
                                }
                                runCatching { context.startActivity(Intent.createChooser(bugIntent, "Report a Problem")) }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Report Problem", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary, modifier = Modifier.padding(vertical = 9.dp))
                        }
                    }
                }
            }
            }
        }

        // PROFILE (Inside More Settings & Tools)
        item {
            AnimatedVisibility(visible = showAdvancedOptions) {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Profile & Room Name", style = MaterialTheme.typography.titleMedium, color = glass.accent)
                        OutlinedTextField(value = userInput, onValueChange = { if (it.length <= 24) userInput = it }, singleLine = true, label = { Text("Your greeting name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nameInput, onValueChange = { if (it.length <= 24) nameInput = it }, singleLine = true, label = { Text("Device name in Wi-Fi Rooms") }, modifier = Modifier.fillMaxWidth())
                        LiquidGlassPill(selected = true, onClick = { onSaveUserName(userInput); onSaveDeviceName(nameInput) }) {
                            Text("Save Profile", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                        }
                    }
                }
            }
        }

        // UPDATES (Separate Section)
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("App Updates", style = MaterialTheme.typography.titleMedium, color = glass.accent)
                        Text("Current: v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                    }
                    LiquidGlassPill(selected = true, onClick = onCheckForUpdates) {
                        Text("Check Updates", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
        }

        // COMPACT ABOUT SECTION
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.mipmap.ic_launcher),
                        contentDescription = "SYVRA Logo",
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("MUSE", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Text("v${BuildConfig.VERSION_NAME} • Music, Made Yours.", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                    }
                }
            }
        }

        // PRIVACY POLICY & OPEN-SOURCE LICENCES AT VERY BOTTOM
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPill(selected = false, onClick = { showPrivacyPolicyDialog = true }, modifier = Modifier.weight(1f)) {
                    Text("Privacy Policy", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary, modifier = Modifier.padding(vertical = 10.dp))
                }
                LiquidGlassPill(selected = false, onClick = { showLicensesDialog = true }, modifier = Modifier.weight(1f)) {
                    Text("Open-Source Licences", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary, modifier = Modifier.padding(vertical = 10.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val glass = LocalSyvraGlass.current
    val strings = LocalSyvraStrings.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
