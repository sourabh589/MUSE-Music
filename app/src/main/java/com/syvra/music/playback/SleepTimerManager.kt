package com.syvra.music.playback

import com.syvra.music.data.model.SleepTimerOption
import com.syvra.music.data.model.SleepTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SleepTimerManager(
    private val scope: CoroutineScope,
    private val onSetVolume: (Float) -> Unit,
    private val onTimerExpired: () -> Unit
) {
    private var timerJob: Job? = null

    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    fun selectOption(option: SleepTimerOption) {
        timerJob?.cancel()
        onSetVolume(1f)

        when (option) {
            SleepTimerOption.OFF -> _state.value = SleepTimerState()
            SleepTimerOption.END_OF_TRACK -> {
                _state.value = SleepTimerState(activeOption = option, remainingMs = 0L, stopAtEndOfTrack = true)
            }
            else -> {
                val totalMs = (option.minutes ?: 0) * 60_000L
                _state.value = SleepTimerState(activeOption = option, remainingMs = totalMs, stopAtEndOfTrack = false)
                startCountdown(totalMs)
            }
        }
    }

    fun startCustomMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 240)
        timerJob?.cancel()
        onSetVolume(1f)
        val totalMs = safeMinutes * 60_000L
        _state.value = SleepTimerState(
            activeOption = SleepTimerOption.MIN_30,
            remainingMs = totalMs,
            stopAtEndOfTrack = false
        )
        startCountdown(totalMs)
    }

    fun onTrackEnded() {
        if (_state.value.stopAtEndOfTrack) {
            onTimerExpired()
            _state.value = SleepTimerState()
        }
    }

    private fun startCountdown(totalMs: Long) {
        timerJob = scope.launch {
            var remaining = totalMs
            val tickMs = 500L
            while (remaining > 0L) {
                delay(tickMs)
                remaining = (remaining - tickMs).coerceAtLeast(0L)
                _state.value = _state.value.copy(remainingMs = remaining)
                if (remaining in 1L..5000L) {
                    onSetVolume((remaining / 5000f).coerceIn(0.05f, 1f))
                }
            }
            onTimerExpired()
            delay(250L)
            onSetVolume(1f)
            _state.value = SleepTimerState()
        }
    }

    fun cancel() {
        timerJob?.cancel()
        onSetVolume(1f)
        _state.value = SleepTimerState()
    }
}
