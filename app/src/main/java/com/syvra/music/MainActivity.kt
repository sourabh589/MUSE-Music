package com.syvra.music

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.accounts.AccountManager
import androidx.compose.runtime.CompositionLocalProvider
import com.syvra.music.ui.theme.LocalSyvraStrings
import com.syvra.music.data.model.Song
import com.syvra.music.tools.DeviceDeleteOutcome
import com.syvra.music.tools.GoogleDriveBackupManager
import com.syvra.music.ui.components.DeleteSongDialog
import com.syvra.music.ui.components.GlassNavBar
import com.syvra.music.ui.components.MiniPlayerBar
import com.syvra.music.ui.components.SongInfoDialog
import com.syvra.music.ui.components.SyvraTab
import com.syvra.music.ui.screens.EqualizerSheetContent
import com.syvra.music.ui.screens.HomeScreen
import com.syvra.music.ui.screens.LyricsSheetContent
import com.syvra.music.ui.screens.MusicRoomScreen
import com.syvra.music.ui.screens.MyMusicFilter
import com.syvra.music.ui.screens.MyMusicScreen
import com.syvra.music.ui.screens.NowPlayingSheetContent
import com.syvra.music.ui.screens.OnlineDiscoverSheetContent
import com.syvra.music.ui.screens.PlayerAppearanceSheetContent
import com.syvra.music.ui.screens.PlaylistsScreen
import com.syvra.music.ui.screens.QueueSheetContent
import com.syvra.music.ui.screens.RingtoneCreatorSheetContent
import com.syvra.music.ui.screens.SettingsScreen
import com.syvra.music.ui.screens.SleepTimerSpeedSheetContent
import com.syvra.music.ui.screens.ThemeStudioSheetContent
import com.syvra.music.ui.theme.LiquidGlassBackdrop
import com.syvra.music.ui.theme.LocalSyvraGlass
import com.syvra.music.ui.theme.SyvraTheme
import com.syvra.music.ui.theme.localizedStringsFor
import com.syvra.music.ui.viewmodel.SyvraViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: SyvraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val appTheme by viewModel.appTheme.collectAsStateWithLifecycle()
            val uiSurfaceStyle by viewModel.uiSurfaceStyle.collectAsStateWithLifecycle()
            val customAccent by viewModel.customAccentArgb.collectAsStateWithLifecycle()
            val isLightMode by viewModel.isLightMode.collectAsStateWithLifecycle()
            val dynamicTint by viewModel.dynamicAlbumTint.collectAsStateWithLifecycle()
            val accentColor by viewModel.dynamicAccent.collectAsStateWithLifecycle()
            val secondaryColor by viewModel.dynamicSecondary.collectAsStateWithLifecycle()

            LaunchedEffect(isLightMode) {
                if (!isLightMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    )
                }
            }

            val appLang by viewModel.appLanguage.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalSyvraStrings provides localizedStringsFor(appLang)) {
                SyvraTheme(
                    appTheme = appTheme,
                    uiSurfaceStyle = uiSurfaceStyle,
                    customAccentArgb = customAccent,
                    lightMode = isLightMode,
                    dynamicAccent = if (dynamicTint) accentColor else null,
                    dynamicSecondary = if (dynamicTint) secondaryColor else null
                ) {
                    SyvraRootScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SyvraRootScreen(viewModel: SyvraViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(SyvraTab.HOME) }
    var myMusicInitialFilter by remember { mutableStateOf(MyMusicFilter.ALL_SONGS) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showSleepSpeed by remember { mutableStateOf(false) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showPlayerAppearance by remember { mutableStateOf(false) }
    var showFullLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showMusicRoomSheet by remember { mutableStateOf(false) }
    var showOnlineToolsSheet by remember { mutableStateOf(false) }
    var ringtoneTargetSong by remember { mutableStateOf<Song?>(null) }
    var infoTargetSong by remember { mutableStateOf<Song?>(null) }
    var deleteTargetSongs by remember { mutableStateOf<List<Song>?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val wifiRoomPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    var hasAudioPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
    }
    var hasWifiPermissions by remember {
        mutableStateOf(wifiRoomPermissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED })
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasAudioPermission = results[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        if (hasAudioPermission) viewModel.scanOfflineLibrary()
    }

    val wifiPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasWifiPermissions = results.values.all { it }
    }

    val deleteConsentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.scanOfflineLibrary()
            viewModel.postStatusBanner("Deleted audio file(s) from device")
        } else {
            viewModel.postStatusBanner("Device deletion cancelled")
        }
    }

    val googleAccountPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (!email.isNullOrBlank()) {
            viewModel.onGoogleAccountConnected(email)
        } else {
            viewModel.postStatusBanner("No Google account selected")
        }
    }

    val driveAuthRecoveryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.postStatusBanner("Google Drive permission granted—tap Backup or Restore again")
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportLocalBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importLocalBackup(uri)
    }

    val lyricsPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.loadManualLyrics(uri)
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) viewModel.scanOfflineLibrary()
    }

    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val rawSongs by viewModel.rawSongs.collectAsStateWithLifecycle()
    val removedSongIds by viewModel.removedSongIds.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val moodPlaylists by viewModel.moodPlaylists.collectAsStateWithLifecycle()
    val smartRecommendations by viewModel.smartRecommendations.collectAsStateWithLifecycle()
    val listeningHistory by viewModel.listeningHistory.collectAsStateWithLifecycle()
    val playStats by viewModel.playStats.collectAsStateWithLifecycle()
    val excludedFolders by viewModel.excludedFolders.collectAsStateWithLifecycle()
    val folderPaths by viewModel.folderPaths.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val effectsState by viewModel.audioEffectsState.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val roomState by viewModel.roomState.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanningLibrary.collectAsStateWithLifecycle()

    val uiSurfaceStyle by viewModel.uiSurfaceStyle.collectAsStateWithLifecycle()
    val playerStyle by viewModel.playerStyle.collectAsStateWithLifecycle()
    val appTheme by viewModel.appTheme.collectAsStateWithLifecycle()
    val customAccent by viewModel.customAccentArgb.collectAsStateWithLifecycle()
    val isLightMode by viewModel.isLightMode.collectAsStateWithLifecycle()
    val dynamicAlbumTint by viewModel.dynamicAlbumTint.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val showLyrics by viewModel.showLyrics.collectAsStateWithLifecycle()
    val autoFetchLyrics by viewModel.autoFetchLyrics.collectAsStateWithLifecycle()
    val radioCategory by viewModel.radioCategory.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val isLoadingRadio by viewModel.isLoadingRadio.collectAsStateWithLifecycle()
    val driveTracks by viewModel.driveTracks.collectAsStateWithLifecycle()
    val isLoadingDrive by viewModel.isLoadingDrive.collectAsStateWithLifecycle()
    val isFixingMetadata by viewModel.isFixingMetadata.collectAsStateWithLifecycle()
    val showAlbumArt by viewModel.showAlbumArt.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val notificationControls by viewModel.notificationControls.collectAsStateWithLifecycle()
    val notificationArtwork by viewModel.notificationArtwork.collectAsStateWithLifecycle()
    val personalizedRecommendations by viewModel.personalizedRecommendations.collectAsStateWithLifecycle()
    val gaplessPlayback by viewModel.gaplessPlayback.collectAsStateWithLifecycle()
    val resumeLastSong by viewModel.resumeLastSong.collectAsStateWithLifecycle()
    val audioFocusEnabled by viewModel.audioFocusEnabled.collectAsStateWithLifecycle()
    val totalListeningMs by viewModel.totalListeningMs.collectAsStateWithLifecycle()
    val driveAccountEmail by viewModel.driveAccountEmail.collectAsStateWithLifecycle()
    val lastBackupDate by viewModel.lastBackupDate.collectAsStateWithLifecycle()
    val isDriveBusy by viewModel.isDriveBusy.collectAsStateWithLifecycle()
    val driveRecoveryIntent by viewModel.driveRecoveryIntent.collectAsStateWithLifecycle()

    LaunchedEffect(driveRecoveryIntent) {
        driveRecoveryIntent?.let { intent ->
            viewModel.clearDriveRecoveryIntent()
            driveAuthRecoveryLauncher.launch(intent)
        }
    }
    val deviceName by viewModel.deviceDisplayName.collectAsStateWithLifecycle()
    val userName by viewModel.userDisplayName.collectAsStateWithLifecycle()

    val labels = remember(appLanguage) { localizedStringsFor(appLanguage) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200L)
            viewModel.clearStatusBanner()
        }
    }

    val shareSongAction: (Song) -> Unit = { song ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, song.contentUri)
            putExtra(Intent.EXTRA_TEXT, "${song.title} — ${song.artist}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share ${song.title}"))
    }

    val requestAudioPerms: () -> Unit = {
        val perms = buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
        audioPermissionLauncher.launch(perms)
    }

    val hasMiniPlayer = playbackState.currentSong != null
    val glass = LocalSyvraGlass.current

    LiquidGlassBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .navigationBarsPadding()
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        SyvraTab.HOME -> HomeScreen(
                            userName = userName,
                            headlineText = labels.yourUniverse,
                            smartRecsTitle = labels.smartRecommendations,
                            hasAudioPermission = hasAudioPermission,
                            onRequestPermission = requestAudioPerms,
                            songs = allSongs,
                            recommendations = smartRecommendations,
                            personalizedRecommendationsEnabled = personalizedRecommendations,
                            favoriteIds = favoriteIds,
                            playlists = playlists,
                            currentSongId = playbackState.currentSong?.id,
                            showAlbumArt = showAlbumArt,
                            isRoomActive = roomState.isActive,
                            onOpenFavorites = {
                                myMusicInitialFilter = MyMusicFilter.FAVORITES
                                selectedTab = SyvraTab.MY_MUSIC
                            },
                            onOpenMusicRoom = { showMusicRoomSheet = true },
                            onOpenOnlineTools = { showOnlineToolsSheet = true },
                            onPlaySongs = viewModel::playSongList,
                            onShuffleAll = viewModel::shuffleAll,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onAddToPlaylist = viewModel::addSongToPlaylist,
                            onViewSongInfo = { infoTargetSong = it },
                            onShareSong = shareSongAction,
                            onSetAsRingtone = { ringtoneTargetSong = it },
                            onDeleteSong = { deleteTargetSongs = listOf(it) },
                            contentBottomPadding = 16.dp
                        )

                        SyvraTab.MY_MUSIC -> MyMusicScreen(
                            initialFilter = myMusicInitialFilter,
                            hasAudioPermission = hasAudioPermission,
                            onRequestPermission = requestAudioPerms,
                            songs = songs,
                            albums = albums,
                            artists = artists,
                            favoriteIds = favoriteIds,
                            playlists = playlists,
                            listeningHistory = listeningHistory,
                            playStats = playStats,
                            currentSongId = playbackState.currentSong?.id,
                            showAlbumArt = showAlbumArt,
                            searchQuery = searchQuery,
                            sortOrder = sortOrder,
                            isScanning = isScanning,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSortChange = viewModel::updateSortOrder,
                            onRefresh = viewModel::scanOfflineLibrary,
                            onPlaySongs = viewModel::playSongList,
                            onShuffleAll = viewModel::shuffleAll,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onPlayNext = viewModel::playNext,
                            onAddToQueue = viewModel::addToQueue,
                            onAddToPlaylist = viewModel::addSongToPlaylist,
                            onViewSongInfo = { infoTargetSong = it },
                            onShareSong = shareSongAction,
                            onSetAsRingtone = { ringtoneTargetSong = it },
                            onDeleteSong = { deleteTargetSongs = listOf(it) },
                            onDeleteMultipleSongs = { deleteTargetSongs = it },
                            contentBottomPadding = 16.dp
                        )

                        SyvraTab.PLAYLISTS -> PlaylistsScreen(
                            moodPlaylistsTitle = labels.moodPlaylists,
                            customPlaylistsTitle = labels.customPlaylists,
                            moodPlaylists = moodPlaylists,
                            playlists = playlists,
                            favoriteIds = favoriteIds,
                            currentSongId = playbackState.currentSong?.id,
                            showAlbumArt = showAlbumArt,
                            onCreatePlaylist = viewModel::createPlaylist,
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onPlaySongs = viewModel::playSongList,
                            onShufflePlaylist = viewModel::shuffleAll,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onRemoveFromPlaylist = viewModel::removeSongFromPlaylist,
                            onReorderPlaylist = viewModel::reorderPlaylistSongs,
                            contentBottomPadding = 16.dp
                        )

                        SyvraTab.SETTINGS -> SettingsScreen(
                            totalListeningMs = totalListeningMs,
                            playStats = playStats,
                            allSongs = allSongs,
                            rawSongs = rawSongs,
                            removedSongIds = removedSongIds,
                            listeningHistory = listeningHistory,
                            driveAccountEmail = driveAccountEmail,
                            lastBackupDate = lastBackupDate,
                            isDriveBusy = isDriveBusy,
                            uiSurfaceStyle = uiSurfaceStyle,
                            playerStyle = playerStyle,
                            appTheme = appTheme,
                            isLightMode = isLightMode,
                            dynamicAlbumTint = dynamicAlbumTint,
                            appLanguage = appLanguage,
                            showLyrics = showLyrics,
                            autoFetchLyrics = autoFetchLyrics,
                            showAlbumArt = showAlbumArt,
                            notificationsEnabled = notificationsEnabled,
                            notificationControls = notificationControls,
                            notificationArtwork = notificationArtwork,
                            personalizedRecommendations = personalizedRecommendations,
                            gaplessPlayback = gaplessPlayback,
                            resumeLastSong = resumeLastSong,
                            audioFocusEnabled = audioFocusEnabled,
                            playbackSpeed = playbackState.playbackSpeed,
                            sleepTimerState = sleepTimerState,
                            folderPaths = folderPaths,
                            excludedFolders = excludedFolders,
                            deviceName = deviceName,
                            userName = userName,
                            onConnectGoogleDrive = {
                                googleAccountPickerLauncher.launch(GoogleDriveBackupManager.buildChooseAccountIntent())
                            },
                            onDisconnectGoogleDrive = viewModel::disconnectGoogleAccount,
                            onBackupToDrive = viewModel::backupToGoogleDrive,
                            onRestoreFromDrive = viewModel::restoreFromGoogleDrive,
                            onExportLocalBackup = { exportBackupLauncher.launch("syvra_backup.json") },
                            onImportLocalBackup = { importBackupLauncher.launch(arrayOf("application/json")) },
                            onSelectUiSurfaceStyle = viewModel::setUiSurfaceStyle,
                            onOpenPlayerAppearance = { showPlayerAppearance = true },
                            onOpenThemeStudio = { showThemeStudio = true },
                            onOpenSleepTimer = { showSleepSpeed = true },
                            onOpenEqualizer = { showEqualizer = true },
                            onOpenMusicRoom = { showMusicRoomSheet = true },
                            onOpenOnlineTools = { showOnlineToolsSheet = true },
                            onCheckForUpdates = viewModel::checkForAppUpdates,
                            onOpenRingtoneCreator = {
                                val target = playbackState.currentSong ?: allSongs.firstOrNull()
                                if (target != null) ringtoneTargetSong = target
                                else viewModel.postStatusBanner("Play or scan a song first to create a ringtone")
                            },
                            onToggleLightMode = viewModel::setLightMode,
                            onToggleDynamicTint = viewModel::setDynamicAlbumTint,
                            onSelectLanguage = viewModel::setAppLanguage,
                            onToggleShowLyrics = viewModel::setShowLyrics,
                            onToggleAutoFetchLyrics = viewModel::setAutoFetchLyrics,
                            onToggleShowAlbumArt = viewModel::setShowAlbumArt,
                            onToggleNotificationsEnabled = viewModel::setNotificationsEnabled,
                            onToggleNotificationControls = viewModel::setNotificationControls,
                            onToggleNotificationArtwork = viewModel::setNotificationArtwork,
                            onTogglePersonalizedRecommendations = viewModel::setPersonalizedRecommendations,
                            onToggleGaplessPlayback = viewModel::setGaplessPlayback,
                            onToggleResumeLastSong = viewModel::setResumeLastSong,
                            onToggleAudioFocus = viewModel::setAudioFocusEnabled,
                            onClearListeningHistory = viewModel::clearListeningHistory,
                            onRescanLibrary = viewModel::scanOfflineLibrary,
                            onRestoreRemovedSong = viewModel::restoreRemovedSong,
                            onRestoreAllRemovedSongs = viewModel::restoreRemovedSongs,
                            onDeletePermanentlyFromDevice = { deleteTargetSongs = it },
                            onExcludeFolder = viewModel::excludeFolder,
                            onUnexcludeFolder = viewModel::unexcludeFolder,
                            onSaveDeviceName = viewModel::setDeviceDisplayName,
                            onSaveUserName = viewModel::setUserDisplayName,
                            contentBottomPadding = 16.dp
                        )
                    }
                }

                if (hasMiniPlayer) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val miniPosMs by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
                    MiniPlayerBar(
                        playbackState = playbackState,
                        positionMs = miniPosMs,
                        showAlbumArt = showAlbumArt,
                        onOpenNowPlaying = { showNowPlaying = true },
                        onTogglePlayPause = viewModel.playerController::togglePlayPause,
                        onSkipNext = viewModel.playerController::skipNext
                    )
                }
                GlassNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = {
                        if (it != SyvraTab.MY_MUSIC) myMusicInitialFilter = MyMusicFilter.ALL_SONGS
                        selectedTab = it
                    }
                )
            }

            statusBanner?.let { msg ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(16.dp),
                    action = { TextButton(onClick = viewModel::clearStatusBanner) { Text("OK") } }
                ) { Text(msg) }
            }
        }
    }

    infoTargetSong?.let { song -> SongInfoDialog(song = song, onDismiss = { infoTargetSong = null }) }

    deleteTargetSongs?.let { targets ->
        DeleteSongDialog(
            songs = targets,
            onDismiss = { deleteTargetSongs = null },
            onRemoveFromLibrary = { list ->
                deleteTargetSongs = null
                viewModel.removeSongsFromLibrary(list)
            },
            onDeleteFromDevice = { list ->
                deleteTargetSongs = null
                scope.launch {
                    when (val outcome = viewModel.requestDeviceDelete(list)) {
                        is DeviceDeleteOutcome.NeedsUserConsent -> {
                            deleteConsentLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender.intentSender).build())
                        }
                        is DeviceDeleteOutcome.Deleted -> {
                            viewModel.scanOfflineLibrary()
                            viewModel.postStatusBanner("Deleted ${outcome.count} file(s) from device")
                        }
                        is DeviceDeleteOutcome.Failed -> viewModel.postStatusBanner(outcome.reason)
                    }
                }
            }
        )
    }

    if (showNowPlaying && playbackState.currentSong != null) {
        ModalBottomSheet(
            onDismissRequest = { showNowPlaying = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = glass.canvas.copy(alpha = 0.98f)
        ) {
            val sheetPosMs by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
            NowPlayingSheetContent(
                playbackState = playbackState,
                positionMs = sheetPosMs,
                playerStyle = playerStyle,
                showAlbumArt = showAlbumArt,
                showLyrics = showLyrics,
                lyrics = currentLyrics,
                isFavorite = playbackState.currentSong?.id in favoriteIds,
                sleepTimerState = sleepTimerState,
                onClose = { showNowPlaying = false },
                onTogglePlayPause = viewModel.playerController::togglePlayPause,
                onSkipNext = viewModel.playerController::skipNext,
                onSkipPrevious = viewModel.playerController::skipPrevious,
                onSeekTo = viewModel.playerController::seekTo,
                onToggleShuffle = viewModel.playerController::toggleShuffle,
                onCycleRepeat = viewModel.playerController::cycleRepeatMode,
                onToggleFavorite = { playbackState.currentSong?.id?.let(viewModel::toggleFavorite) },
                onOpenFullLyrics = { showFullLyrics = true },
                onOpenQueue = { showQueue = true },
                onOpenEqualizer = { showEqualizer = true },
                onOpenSleepAndSpeed = { showSleepSpeed = true },
                onOpenPlayerAppearance = { showPlayerAppearance = true },
                onOpenRingtoneCreator = { ringtoneTargetSong = it },
                onViewSongInfo = { infoTargetSong = it }
            )
        }
    }

    if (showEqualizer) {
        ModalBottomSheet(onDismissRequest = { showEqualizer = false }, containerColor = glass.canvas.copy(alpha = 0.98f)) {
            EqualizerSheetContent(
                state = effectsState,
                onToggleEnabled = viewModel::setEqEnabled,
                onBandLevelChange = viewModel::setEqBandLevel,
                onSelectPreset = viewModel::applyEqPreset,
                onBassBoostChange = viewModel::setBassBoost,
                onVirtualizerChange = viewModel::setVirtualizer,
                onReset = viewModel::resetEq
            )
        }
    }

    if (showSleepSpeed) {
        ModalBottomSheet(onDismissRequest = { showSleepSpeed = false }, containerColor = glass.canvas.copy(alpha = 0.98f)) {
            SleepTimerSpeedSheetContent(
                sleepTimerState = sleepTimerState,
                currentSpeed = playbackState.playbackSpeed,
                onSelectSleepTimer = viewModel::selectSleepTimer,
                onStartCustomTimer = viewModel::startCustomSleepTimer,
                onSelectSpeed = viewModel::setPlaybackSpeed
            )
        }
    }

    if (showThemeStudio) {
        ModalBottomSheet(onDismissRequest = { showThemeStudio = false }, containerColor = glass.canvas.copy(alpha = 0.98f)) {
            ThemeStudioSheetContent(
                selectedTheme = appTheme,
                customAccentArgb = customAccent,
                onSelectTheme = viewModel::setAppTheme,
                onSelectCustomAccent = viewModel::setCustomAccent
            )
        }
    }

    if (showPlayerAppearance) {
        ModalBottomSheet(onDismissRequest = { showPlayerAppearance = false }, containerColor = glass.canvas.copy(alpha = 0.98f)) {
            PlayerAppearanceSheetContent(
                selectedStyle = playerStyle,
                onSelectStyle = viewModel::setPlayerStyle
            )
        }
    }

    if (showFullLyrics) {
        ModalBottomSheet(onDismissRequest = { showFullLyrics = false }, containerColor = glass.canvas.copy(alpha = 0.98f)) {
            val lyricsPosMs by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
            LyricsSheetContent(
                songTitle = playbackState.currentSong?.title ?: "No Track",
                lyrics = currentLyrics,
                positionMs = lyricsPosMs,
                onLoadManualLyrics = { lyricsPickerLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                onFetchOnlineLyrics = viewModel::fetchOnlineLyricsForCurrent
            )
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = glass.canvas.copy(alpha = 0.98f)) {
            QueueSheetContent(
                queue = playbackState.queue,
                currentIndex = playbackState.currentIndex,
                onJumpToIndex = viewModel.playerController::jumpToQueueIndex,
                onMoveItem = viewModel::moveQueueItem,
                onRemoveItem = viewModel::removeQueueItem,
                onClearQueue = viewModel::clearQueue
            )
        }
    }

    if (showMusicRoomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMusicRoomSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = glass.canvas.copy(alpha = 0.98f)
        ) {
            Box(modifier = Modifier.height(540.dp)) {
                MusicRoomScreen(
                    state = roomState,
                    hasWifiPermissions = hasWifiPermissions,
                    onRequestWifiPermissions = { wifiPermissionLauncher.launch(wifiRoomPermissions) },
                    onSelectMode = viewModel::selectRoomMode,
                    onHostRoom = viewModel::hostMusicRoom,
                    onStartScan = viewModel::startScanningRooms,
                    onStopScan = viewModel::stopScanningRooms,
                    onJoinDiscovered = viewModel::joinDiscoveredRoom,
                    onJoinManual = viewModel::joinRoomManually,
                    onConnectPeer = viewModel::connectWifiDirectPeer,
                    onLeaveRoom = viewModel::leaveRoom,
                    contentBottomPadding = 24.dp
                )
            }
        }
    }

    if (showOnlineToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOnlineToolsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = glass.canvas.copy(alpha = 0.98f)
        ) {
            OnlineDiscoverSheetContent(
                selectedCategory = radioCategory,
                stations = radioStations,
                isLoadingRadio = isLoadingRadio,
                driveTracks = driveTracks,
                isLoadingDrive = isLoadingDrive,
                driveEmail = driveAccountEmail,
                isFixingMetadata = isFixingMetadata,
                onSelectCategory = viewModel::loadRadioStations,
                onPlayRadioStation = viewModel::playRadioStation,
                onLoadDriveTracks = viewModel::loadDriveAudioTracks,
                onPlayDriveTrack = viewModel::playDriveTrack,
                onFixAllMissingMetadata = viewModel::fixAllMissingMetadata
            )
        }
    }

    ringtoneTargetSong?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { ringtoneTargetSong = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = glass.canvas.copy(alpha = 0.98f)
        ) {
            RingtoneCreatorSheetContent(
                song = target,
                onExportClip = { startMs, endMs, exportTarget, setDefault ->
                    viewModel.exportRingtone(target, startMs, endMs, exportTarget, setDefault)
                }
            )
        }
    }
}
