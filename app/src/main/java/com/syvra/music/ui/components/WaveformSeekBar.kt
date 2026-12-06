package com.syvra.music.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Clean, standard song timeline slider without waveform bars or animations.
 */
@Composable
fun WaveformSeekBar(
    songId: Long,
    progress: Float,
    isPlaying: Boolean = false,
    enabled: Boolean = true,
    activeColor: Color = Color(0xFF38BDF8),
    inactiveColor: Color = Color(0x4DFFFFFF),
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Slider(
        value = progress.coerceIn(0f, 1f),
        onValueChange = { if (enabled) onSeekFraction(it) },
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = activeColor,
            activeTrackColor = activeColor,
            inactiveTrackColor = inactiveColor,
            disabledThumbColor = activeColor.copy(alpha = 0.5f),
            disabledActiveTrackColor = activeColor.copy(alpha = 0.5f),
            disabledInactiveTrackColor = inactiveColor
        ),
        modifier = modifier.fillMaxWidth()
    )
}
