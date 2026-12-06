package com.syvra.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.syvra.music.data.local.LyricsParser
import com.syvra.music.data.local.PlayerAppearanceStyle
import com.syvra.music.data.local.SongLyrics
import com.syvra.music.data.model.SleepTimerState
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.formatTimeMs
import com.syvra.music.playback.PlaybackUiState
import com.syvra.music.playback.RepeatMode
import com.syvra.music.ui.components.AlbumArtThumbnail
import com.syvra.music.ui.components.WaveformSeekBar

/**
 * Full-screen Now Playing sheet that genuinely transforms its layout, card structure,
 * artwork shape, typography hierarchy, and control styling per PlayerAppearanceStyle:
 * - AURORA_GLASS: Deep navy layered glass cards + cyan glow + floating pill transport
 * - FROSTED_SILVER: Smoky grey & silver minimal frosted cards + separated timeline card
 * - MIDNIGHT_GLOW: Near-black cinematic layout + circular vinyl artwork + cyan/violet rim
 */
@Composable
fun NowPlayingSheetContent(
    playbackState: PlaybackUiState,
    positionMs: Long,
    playerStyle: PlayerAppearanceStyle,
    showAlbumArt: Boolean,
    showLyrics: Boolean,
    lyrics: SongLyrics?,
    isFavorite: Boolean,
    sleepTimerState: SleepTimerState,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenFullLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepAndSpeed: () -> Unit,
    onOpenPlayerAppearance: () -> Unit,
    onOpenRingtoneCreator: (Song) -> Unit,
    onViewSongInfo: (Song) -> Unit
) {
    val song = playbackState.currentSong ?: return
    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val progressFraction = (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    var menuExpanded by remember { mutableStateOf(false) }

    val activeLyricIdx = LyricsParser.activeLineIndex(lyrics, positionMs)
    val previewLyric = when {
        lyrics == null -> "Lyrics unavailable • Tap to load .lrc"
        activeLyricIdx >= 0 -> lyrics.lines[activeLyricIdx].text
        else -> lyrics.lines.firstOrNull()?.text ?: "Tap to view lyrics"
    }

    // Distinct visual tokens & layout rules per PlayerAppearanceStyle
    val bgBrush = when (playerStyle) {
        PlayerAppearanceStyle.AURORA_GLASS -> Brush.verticalGradient(
            listOf(Color(0xFF061024), Color(0xFF0B1C3A), Color(0xFF060E1F))
        )
        PlayerAppearanceStyle.FROSTED_SILVER -> Brush.verticalGradient(
            listOf(Color(0xFF1A1E26), Color(0xFF252B36), Color(0xFF171B22))
        )
        PlayerAppearanceStyle.MIDNIGHT_GLOW -> Brush.verticalGradient(
            listOf(Color(0xFF040509), Color(0xFF0B0816), Color(0xFF040407))
        )
    }

    val accent = when (playerStyle) {
        PlayerAppearanceStyle.AURORA_GLASS -> Color(0xFF38BDF8)
        PlayerAppearanceStyle.FROSTED_SILVER -> Color(0xFFF1F5F9)
        PlayerAppearanceStyle.MIDNIGHT_GLOW -> Color(0xFF22D3EE)
    }

    val secondaryAccent = when (playerStyle) {
        PlayerAppearanceStyle.AURORA_GLASS -> Color(0xFF0EA5E9)
        PlayerAppearanceStyle.FROSTED_SILVER -> Color(0xFF94A3B8)
        PlayerAppearanceStyle.MIDNIGHT_GLOW -> Color(0xFFA855F7)
    }

    val textPrimary = Color(0xFFF8FAFC)
    val textSecondary = when (playerStyle) {
        PlayerAppearanceStyle.AURORA_GLASS -> Color(0xFF94B4D4)
        PlayerAppearanceStyle.FROSTED_SILVER -> Color(0xFFCBD5E1)
        PlayerAppearanceStyle.MIDNIGHT_GLOW -> Color(0xFFA1A1AA)
    }

    val cardFill = when (playerStyle) {
        PlayerAppearanceStyle.AURORA_GLASS -> Color(0x28183A6E)
        PlayerAppearanceStyle.FROSTED_SILVER -> Color(0x26E2E8F0)
        PlayerAppearanceStyle.MIDNIGHT_GLOW -> Color(0x181F1B2E)
    }

    val cardBorder = when (playerStyle) {
        PlayerAppearanceStyle.AURORA_GLASS -> Color(0x6638BDF8)
        PlayerAppearanceStyle.FROSTED_SILVER -> Color(0x55FFFFFF)
        PlayerAppearanceStyle.MIDNIGHT_GLOW -> Color(0x44A855F7)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgBrush)
            .pointerInput(Unit) {
                var dragY = 0f
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragY > 140f) onClose()
                        dragY = 0f
                    }
                ) { _, dragAmount -> dragY += dragAmount }
            }
            .padding(horizontal = 22.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Minimize", tint = textPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (song.isRemoteStream) "WI-FI MUSIC ROOM" else playerStyle.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFavorite, enabled = !song.isRemoteStream) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) accent else textPrimary
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, "More options", tint = textPrimary)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                            text = { Text("Player appearance") },
                            onClick = { menuExpanded = false; onOpenPlayerAppearance() }
                        )
                        if (!song.isRemoteStream) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.NotificationsActive, null) },
                                text = { Text("Ringtone Creator") },
                                onClick = { menuExpanded = false; onOpenRingtoneCreator(song) }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Speed, null) },
                            text = { Text("Playback speed (${String.format("%.2gx", playbackState.playbackSpeed)})") },
                            onClick = { menuExpanded = false; onOpenSleepAndSpeed() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Bedtime, null) },
                            text = { Text(if (sleepTimerState.isActive) "Sleep timer (Active)" else "Sleep timer") },
                            onClick = { menuExpanded = false; onOpenSleepAndSpeed() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Info, null) },
                            text = { Text("View Song Info") },
                            onClick = { menuExpanded = false; onViewSongInfo(song) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Distinct Artwork Presentation per Theme
        var dragX by remember { mutableFloatStateOf(0f) }
        val artSwipeModifier = Modifier.pointerInput(song.id) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (dragX < -100f && !song.isRemoteStream) onSkipNext()
                    else if (dragX > 100f && !song.isRemoteStream) onSkipPrevious()
                    dragX = 0f
                }
            ) { _, dragAmount -> dragX += dragAmount }
        }

        AnimatedContent(targetState = song.id, label = "art_transition") { _ ->
            when (playerStyle) {
                PlayerAppearanceStyle.AURORA_GLASS -> {
                    // Layered floating glass frame with cyan halo
                    Box(
                        modifier = artSwipeModifier
                            .clip(RoundedCornerShape(30.dp))
                            .background(cardFill)
                            .border(1.5.dp, Brush.linearGradient(listOf(accent, secondaryAccent.copy(alpha = 0.4f))), RoundedCornerShape(30.dp))
                            .padding(8.dp)
                    ) {
                        AlbumArtThumbnail(uri = if (showAlbumArt) song.albumArtUri else null, size = 232.dp, cornerRadius = 22.dp)
                    }
                }
                PlayerAppearanceStyle.FROSTED_SILVER -> {
                    // Minimalist crisp card with clean silver rim
                    Box(
                        modifier = artSwipeModifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(cardFill)
                            .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
                            .padding(5.dp)
                    ) {
                        AlbumArtThumbnail(uri = if (showAlbumArt) song.albumArtUri else null, size = 226.dp, cornerRadius = 18.dp)
                    }
                }
                PlayerAppearanceStyle.MIDNIGHT_GLOW -> {
                    // Cinematic large circular vinyl disc with cyan-violet gradient ring
                    Box(
                        modifier = artSwipeModifier
                            .size(246.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(secondaryAccent.copy(alpha = 0.25f), Color.Transparent)))
                            .border(2.dp, Brush.sweepGradient(listOf(accent, secondaryAccent, accent)), CircleShape)
                            .padding(7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AlbumArtThumbnail(uri = if (showAlbumArt) song.albumArtUri else null, size = 230.dp, cornerRadius = 115.dp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Typography Hierarchy per Theme
        Text(
            text = song.title,
            style = if (playerStyle == PlayerAppearanceStyle.MIDNIGHT_GLOW) {
                MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.headlineMedium
            },
            color = textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${song.artist} • ${song.album}",
            style = MaterialTheme.typography.bodyMedium,
            color = textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (showLyrics) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardFill)
                    .border(1.dp, cardBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenFullLyrics)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = previewLyric,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (lyrics != null) accent else textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Timeline Card vs Borderless Cinematic Timeline
        val timelineContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxWidth()) {
                WaveformSeekBar(
                    songId = song.id,
                    progress = progressFraction,
                    isPlaying = playbackState.isPlaying,
                    enabled = !song.isRemoteStream,
                    activeColor = accent,
                    inactiveColor = textSecondary.copy(alpha = 0.28f),
                    onSeekFraction = { frac -> onSeekTo((frac * duration).toLong()) }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTimeMs(positionMs), style = MaterialTheme.typography.labelSmall, color = textSecondary)
                    Text(formatTimeMs(playbackState.durationMs), style = MaterialTheme.typography.labelSmall, color = textSecondary)
                }
            }
        }

        if (playerStyle == PlayerAppearanceStyle.FROSTED_SILVER || playerStyle == PlayerAppearanceStyle.AURORA_GLASS) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardFill)
                    .border(1.dp, cardBorder.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                timelineContent()
            }
        } else {
            timelineContent()
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Distinct Transport Controls per Theme
        val transportRow: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle, enabled = !song.isRemoteStream) {
                    Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (playbackState.shuffleEnabled) accent else textSecondary)
                }
                IconButton(onClick = onSkipPrevious, enabled = !song.isRemoteStream) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = textPrimary, modifier = Modifier.size(32.dp))
                }
                val playShape = if (playerStyle == PlayerAppearanceStyle.FROSTED_SILVER) {
                    RoundedCornerShape(20.dp)
                } else {
                    CircleShape
                }
                val playWidth = if (playerStyle == PlayerAppearanceStyle.FROSTED_SILVER) 84.dp else 66.dp
                Box(
                    modifier = Modifier
                        .size(width = playWidth, height = 62.dp)
                        .clip(playShape)
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.5.dp, accent, playShape)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onSkipNext, enabled = !song.isRemoteStream) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = textPrimary, modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = onCycleRepeat, enabled = !song.isRemoteStream) {
                    val icon = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    Icon(icon, "Repeat", tint = if (playbackState.repeatMode != RepeatMode.OFF) accent else textSecondary)
                }
            }
        }

        if (playerStyle == PlayerAppearanceStyle.AURORA_GLASS) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardFill)
                    .border(1.dp, cardBorder.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .padding(vertical = 8.dp)
            ) {
                transportRow()
            }
        } else {
            transportRow()
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = onOpenFullLyrics) {
                Icon(Icons.Rounded.Lyrics, "Full lyrics", tint = textSecondary)
            }
            IconButton(onClick = onOpenQueue) {
                Icon(Icons.Rounded.QueueMusic, "Queue", tint = textSecondary)
            }
            IconButton(onClick = onOpenEqualizer) {
                Icon(Icons.Rounded.Equalizer, "Equalizer", tint = textSecondary)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
