package com.syvra.music.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WifiTethering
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.syvra.music.R
import com.syvra.music.data.model.PlaylistWithSongs
import com.syvra.music.data.model.Song
import com.syvra.music.data.recommendation.RecommendationSection
import com.syvra.music.ui.components.AlbumArtThumbnail
import com.syvra.music.ui.components.SongRow
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass
import java.util.Calendar

@Composable
fun HomeScreen(
    userName: String,
    headlineText: String,
    smartRecsTitle: String,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    songs: List<Song>,
    recommendations: List<RecommendationSection>,
    personalizedRecommendationsEnabled: Boolean,
    favoriteIds: Set<Long>,
    playlists: List<PlaylistWithSongs>,
    currentSongId: Long?,
    showAlbumArt: Boolean,
    isRoomActive: Boolean,
    onOpenFavorites: () -> Unit,
    onOpenMusicRoom: () -> Unit,
    onOpenOnlineTools: () -> Unit,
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
    contentBottomPadding: Dp
) {
    val glass = LocalSyvraGlass.current
    var selectedSectionId by remember { mutableStateOf("made_for_you") }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val activeSection = recommendations.firstOrNull { it.id == selectedSectionId } ?: recommendations.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding)
    ) {
        // Top Header with Official SYVRA App Logo at top-left
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.mipmap.ic_launcher),
                        contentDescription = "MUSE Logo",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("MUSE", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                        Text("Music, Made Yours. • $greeting, $userName", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenOnlineTools) {
                        Icon(Icons.Rounded.Radio, "Online Radio & Cloud", tint = glass.textPrimary)
                    }
                    IconButton(onClick = onOpenMusicRoom) {
                        Icon(
                            imageVector = Icons.Rounded.WifiTethering,
                            contentDescription = "Wi-Fi Music Room",
                            tint = if (isRoomActive) glass.accent else glass.textPrimary
                        )
                    }
                    IconButton(onClick = onOpenFavorites) {
                        Icon(Icons.Rounded.Favorite, "Favorites", tint = glass.accent)
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(glass.glassFillElevated)
                            .border(1.dp, glass.borderTopLeft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, "Profile", tint = glass.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item {
            Column {
                Text(
                    text = headlineText,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary
                )
                Text(
                    text = "${songs.size} offline tracks ready",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
            }
        }

        if (!hasAudioPermission) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, elevated = true) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Allow Offline Music Access", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                        Text("Grant audio permission to scan your local songs and build smart offline recommendations.", style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary)
                        LiquidGlassPill(selected = true, onClick = onRequestPermission) {
                            Text("Grant Audio Permission", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
                        }
                    }
                }
            }
        } else if (songs.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Your offline library is empty", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Text("Add MP3, M4A, or FLAC songs to your device Music or Downloads folder to unlock smart recommendations.", style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary)
                    }
                }
            }
        } else {
            if (personalizedRecommendationsEnabled && recommendations.isNotEmpty()) {
                item {
                    Text(smartRecsTitle, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                }

                // Horizontal Recommendation Collection Cards
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recommendations, key = { it.id }) { section ->
                            val artUri = if (showAlbumArt) section.songs.firstOrNull { it.albumArtUri != null }?.albumArtUri else null
                            LiquidGlassCard(
                                modifier = Modifier.width(190.dp),
                                cornerRadius = 20.dp,
                                elevated = section.id == activeSection?.id,
                                onClick = {
                                    selectedSectionId = section.id
                                    if (section.songs.isNotEmpty()) onPlaySongs(section.songs, 0)
                                }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    AlbumArtThumbnail(uri = artUri, size = 166.dp, cornerRadius = 14.dp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(section.title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = if (section.songs.isEmpty()) "New user mix" else "${section.songs.size} tracks",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.textSecondary
                                            )
                                        }
                                        LiquidGlassPill(
                                            selected = true,
                                            onClick = { if (section.songs.isNotEmpty()) onPlaySongs(section.songs, 0) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, "Play", tint = glass.accent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Recommendation Category Filter Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recommendations, key = { "chip_${it.id}" }) { section ->
                            val selected = section.id == activeSection?.id
                            LiquidGlassPill(selected = selected, onClick = { selectedSectionId = section.id }) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) glass.accent else glass.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            val displayList = if (personalizedRecommendationsEnabled && activeSection != null) {
                activeSection.songs
            } else {
                songs
            }

            if (displayList.isEmpty() && activeSection != null) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Text(
                            text = activeSection.emptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (personalizedRecommendationsEnabled && activeSection != null) activeSection.subtitle else "All Offline Tracks",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.textSecondary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { onShuffleAll(displayList) }) {
                            Icon(Icons.Rounded.Shuffle, "Shuffle", tint = glass.accent)
                        }
                    }
                }
                itemsIndexed(displayList.take(25), key = { _, s -> "home_${activeSection?.id}_${s.id}" }) { index, song ->
                    val displaySong = if (showAlbumArt) song else song.copy(albumArtUri = null)
                    SongRow(
                        song = displaySong,
                        isCurrent = song.id == currentSongId,
                        isFavorite = song.id in favoriteIds,
                        playlists = playlists,
                        onClick = { onPlaySongs(displayList, index) },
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
}
