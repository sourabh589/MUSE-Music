package com.syvra.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Clean, minimal waveform progress timeline.
 * Supports tap and drag seeking, with a lightweight pulse on the active bar that
 * pauses completely when playback is paused to avoid unnecessary CPU usage.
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
    val barCount = 36
    val amplitudes = remember(songId) {
        List(barCount) { index ->
            val seed = (songId * 19L + index * 13L).toDouble()
            val wave = abs(sin(seed * 0.27)) * 0.58 + abs(sin(index * 0.42)) * 0.42
            wave.toFloat().coerceIn(0.24f, 0.95f)
        }
    }
    val clampedProgress = progress.coerceIn(0f, 1f)

    // Lightweight animation only when actively playing
    val pulseScale = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "wave_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        anim
    } else {
        1.0f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(fraction)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(fraction)
                }
            }
    ) {
        val totalWidth = size.width
        val totalHeight = size.height
        val slotWidth = totalWidth / barCount
        val barWidth = (slotWidth * 0.52f).coerceAtLeast(3f)
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val activeBarIdx = (clampedProgress * barCount).toInt().coerceIn(0, barCount - 1)

        amplitudes.forEachIndexed { idx, amp ->
            val barFraction = (idx + 0.5f) / barCount
            val isPlayed = barFraction <= clampedProgress
            val scale = if (idx == activeBarIdx && isPlaying) pulseScale else 1.0f
            val barHeight = (totalHeight * amp * scale).coerceIn(6f, totalHeight)
            val top = (totalHeight - barHeight) / 2f
            val left = idx * slotWidth + (slotWidth - barWidth) / 2f

            drawRoundRect(
                color = if (isPlayed) activeColor else inactiveColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = radius
            )
        }

        // Subtle cyan progress indicator dot
        val indicatorX = (clampedProgress * totalWidth).coerceIn(6f, totalWidth - 6f)
        drawCircle(
            color = activeColor,
            radius = 5.dp.toPx(),
            center = Offset(indicatorX, totalHeight / 2f)
        )
    }
}
