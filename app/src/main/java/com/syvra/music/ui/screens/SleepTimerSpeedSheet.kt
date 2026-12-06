package com.syvra.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.syvra.music.data.model.SleepTimerOption
import com.syvra.music.data.model.SleepTimerState
import com.syvra.music.data.model.formatTimeMs
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass

private val SPEED_PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepTimerSpeedSheetContent(
    sleepTimerState: SleepTimerState,
    currentSpeed: Float,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onStartCustomTimer: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit
) {
    val glass = LocalSyvraGlass.current
    var customMinutesText by remember { mutableStateOf("20") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Sleep Timer & Speed", style = MaterialTheme.typography.titleLarge, color = glass.textPrimary)

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sleep Timer", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                    if (sleepTimerState.isActive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (sleepTimerState.stopAtEndOfTrack) "End of track" else "${formatTimeMs(sleepTimerState.remainingMs)} left",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accent
                            )
                            TextButton(onClick = { onSelectSleepTimer(SleepTimerOption.OFF) }) {
                                Text("Cancel", color = glass.danger)
                            }
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleepTimerOption.entries.forEach { option ->
                        val selected = sleepTimerState.activeOption == option
                        LiquidGlassPill(selected = selected, onClick = { onSelectSleepTimer(option) }) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.accent else glass.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { if (it.length <= 3) customMinutesText = it.filter(Char::isDigit) },
                        label = { Text("Custom minutes") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassPill(
                        selected = true,
                        onClick = {
                            val mins = customMinutesText.toIntOrNull()?.coerceIn(1, 240)
                            if (mins != null) onStartCustomTimer(mins)
                        }
                    ) {
                        Text("Set", style = MaterialTheme.typography.labelMedium, color = glass.accent, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
                    }
                }
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SPEED_PRESETS.forEach { speed ->
                        val selected = kotlin.math.abs(currentSpeed - speed) < 0.02f
                        LiquidGlassPill(selected = selected, onClick = { onSelectSpeed(speed) }) {
                            Text(
                                text = "${speed}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.accent else glass.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}
