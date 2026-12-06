package com.syvra.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.syvra.music.data.model.AudioEffectsState
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass

@Composable
fun EqualizerSheetContent(
    state: AudioEffectsState,
    onToggleEnabled: (Boolean) -> Unit,
    onBandLevelChange: (Short, Short) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBassBoostChange: (Short) -> Unit,
    onVirtualizerChange: (Short) -> Unit,
    onReset: () -> Unit
) {
    val glass = LocalSyvraGlass.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Equalizer & Audio FX", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)
                Text("Hardware audio tuning", style = MaterialTheme.typography.labelMedium, color = glass.textSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onReset, enabled = state.isSupported) {
                    Text("Reset", color = glass.accent)
                }
                Switch(checked = state.isEnabled, onCheckedChange = onToggleEnabled, enabled = state.isSupported)
            }
        }

        if (!state.isSupported || state.bands.isEmpty()) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Text(
                    text = state.errorMessage ?: "Start playing an offline song first to attach the hardware equalizer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            return
        }

        if (state.presets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(state.presets) { idx, presetName ->
                    LiquidGlassPill(selected = state.selectedPresetIndex == idx, onClick = { onSelectPreset(idx) }) {
                        Text(
                            text = presetName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.selectedPresetIndex == idx) glass.accent else glass.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.bands.forEach { band ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(band.label, style = MaterialTheme.typography.labelMedium, color = glass.textSecondary, modifier = Modifier.padding(end = 10.dp))
                        Slider(
                            value = band.levelMb.toFloat(),
                            onValueChange = { onBandLevelChange(band.index, it.toInt().toShort()) },
                            valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                            enabled = state.isEnabled,
                            colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent),
                            modifier = Modifier.weight(1f)
                        )
                        Text("${band.levelMb / 100} dB", style = MaterialTheme.typography.labelSmall, color = glass.textPrimary)
                    }
                }
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bass Boost", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    Text("${state.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                }
                Slider(
                    value = state.bassBoostStrength.toFloat(),
                    onValueChange = { onBassBoostChange(it.toInt().toShort()) },
                    valueRange = 0f..1000f,
                    enabled = state.isEnabled,
                    colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
                )

                if (state.virtualizerSupported) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("3D Virtualizer", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                        Text("${state.virtualizerStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                    }
                    Slider(
                        value = state.virtualizerStrength.toFloat(),
                        onValueChange = { onVirtualizerChange(it.toInt().toShort()) },
                        valueRange = 0f..1000f,
                        enabled = state.isEnabled,
                        colors = SliderDefaults.colors(thumbColor = glass.accent, activeTrackColor = glass.accent)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
