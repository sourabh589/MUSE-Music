package com.syvra.music.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.formatTimeMs
import com.syvra.music.tools.RingtoneAudioProcessor
import com.syvra.music.tools.RingtoneExportResult
import com.syvra.music.tools.RingtoneExportTarget
import com.syvra.music.ui.components.AlbumArtThumbnail
import com.syvra.music.ui.components.WaveformSeekBar
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RingtoneCreatorSheetContent(
    song: Song,
    onExportClip: suspend (startMs: Long, endMs: Long, target: RingtoneExportTarget, setAsDefault: Boolean) -> RingtoneExportResult
) {
    val glass = LocalSyvraGlass.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val totalMs = song.durationMs.coerceAtLeast(5000L)
    val defaultEnd = minOf(totalMs, 30_000L)
    var startMs by remember(song.id) { mutableStateOf(0L) }
    var endMs by remember(song.id) { mutableStateOf(defaultEnd) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var previewPosMs by remember { mutableStateOf(0L) }
    var setAsDefault by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var showWriteSettingsBtn by remember { mutableStateOf(false) }

    val previewPlayer = remember(song.id) {
        MediaPlayer().apply {
            runCatching {
                setDataSource(context, song.contentUri)
                prepare()
            }
        }
    }

    DisposableEffect(song.id) {
        onDispose {
            runCatching {
                if (previewPlayer.isPlaying) previewPlayer.stop()
                previewPlayer.release()
            }
        }
    }

    LaunchedEffect(isPreviewPlaying, startMs, endMs) {
        while (isPreviewPlaying) {
            val pos = runCatching { previewPlayer.currentPosition.toLong() }.getOrDefault(startMs)
            previewPosMs = pos
            if (pos >= endMs) {
                runCatching { previewPlayer.seekTo(startMs.toInt()) }
            }
            delay(120L)
        }
    }

    val clipDurationMs = (endMs - startMs).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Ringtone Creator", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)

        Row(verticalAlignment = Alignment.CenterVertically) {
            AlbumArtThumbnail(uri = song.albumArtUri, size = 54.dp, cornerRadius = 14.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, maxLines = 1)
                Text(song.artist, style = MaterialTheme.typography.labelMedium, color = glass.textSecondary, maxLines = 1)
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WaveformSeekBar(
                    songId = song.id,
                    progress = if (isPreviewPlaying) {
                        (previewPosMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        (endMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                    },
                    enabled = false,
                    activeColor = glass.accent,
                    inactiveColor = glass.textSecondary.copy(alpha = 0.25f),
                    onSeekFraction = {}
                )

                RangeSlider(
                    value = startMs.toFloat()..endMs.toFloat(),
                    onValueChange = { range ->
                        val s = range.start.toLong().coerceIn(0L, totalMs - 1000L)
                        val e = range.endInclusive.toLong().coerceIn(s + 1000L, totalMs)
                        startMs = s
                        endMs = e
                    },
                    valueRange = 0f..totalMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accent,
                        activeTrackColor = glass.accent
                    )
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Start: ${formatTimeMs(startMs)}", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                    Text("Clip: ${formatTimeMs(clipDurationMs)}", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                    Text("End: ${formatTimeMs(endMs)}", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                }

                if (clipDurationMs > 40_000L) {
                    Text(
                        text = "Tip: Ringtones work best between 15s and 35s.",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.danger
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassPill(
                        selected = true,
                        onClick = {
                            if (isPreviewPlaying) {
                                runCatching { previewPlayer.pause() }
                                isPreviewPlaying = false
                            } else {
                                runCatching {
                                    previewPlayer.seekTo(startMs.toInt())
                                    previewPlayer.start()
                                    isPreviewPlaying = true
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(modifier = Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = glass.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPreviewPlaying) "Pause Preview" else "Preview Clip", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                        }
                    }
                    LiquidGlassPill(
                        selected = false,
                        onClick = {
                            startMs = 0L
                            endMs = minOf(totalMs, 30_000L)
                        }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Refresh, null, tint = glass.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary)
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = setAsDefault, onCheckedChange = { setAsDefault = it })
            Text("Set as default sound after saving (when supported)", style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
        }

        if (isExporting) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = glass.accent)
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RingtoneExportTarget.entries.forEach { target ->
                    LiquidGlassPill(
                        selected = target == RingtoneExportTarget.RINGTONE,
                        onClick = {
                            isExporting = true
                            resultMessage = null
                            scope.launch {
                                val res = onExportClip(startMs, endMs, target, setAsDefault)
                                isExporting = false
                                resultMessage = res.message
                                showWriteSettingsBtn = res.needsWriteSettingsPermission
                            }
                        }
                    ) {
                        Text(
                            text = target.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (target == RingtoneExportTarget.RINGTONE) glass.accent else glass.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        resultMessage?.let { msg ->
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                    if (showWriteSettingsBtn) {
                        LiquidGlassPill(
                            selected = true,
                            onClick = {
                                context.startActivity(RingtoneAudioProcessor.openWriteSettingsIntent(context))
                            }
                        ) {
                            Text("Open Modify System Settings", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
