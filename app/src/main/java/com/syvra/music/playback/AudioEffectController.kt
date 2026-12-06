package com.syvra.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.syvra.music.data.model.AudioEffectsState
import com.syvra.music.data.model.EqBand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioEffectController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId

        try {
            val eq = Equalizer(0, audioSessionId)
            val bass = BassBoost(0, audioSessionId)
            val virt = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()

            equalizer = eq
            bassBoost = bass
            virtualizer = virt

            val wasEnabled = _state.value.isEnabled
            eq.enabled = wasEnabled
            bass.enabled = wasEnabled
            virt?.enabled = wasEnabled

            refreshStateFromHardware(error = null)
        } catch (_: Exception) {
            release()
            _state.value = AudioEffectsState(
                isSupported = false,
                isEnabled = false,
                errorMessage = "Equalizer is not available on this audio output."
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        val eq = equalizer ?: return
        try {
            eq.enabled = enabled
            bassBoost?.enabled = enabled
            virtualizer?.enabled = enabled
            _state.value = _state.value.copy(isEnabled = enabled, errorMessage = null)
        } catch (_: Exception) {
            _state.value = _state.value.copy(errorMessage = "Could not toggle equalizer.")
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val eq = equalizer ?: return
        try {
            val range = eq.bandLevelRange
            val clamped = levelMb.coerceIn(range[0], range[1])
            eq.setBandLevel(bandIndex, clamped)
            refreshStateFromHardware(selectedPreset = -1)
        } catch (_: Exception) {
        }
    }

    fun applyPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        try {
            if (presetIndex in 0 until eq.numberOfPresets) {
                eq.usePreset(presetIndex.toShort())
                refreshStateFromHardware(selectedPreset = presetIndex)
            }
        } catch (_: Exception) {
        }
    }

    fun setBassBoost(strength: Short) {
        val bass = bassBoost ?: return
        try {
            val clamped = strength.coerceIn(0, 1000)
            if (bass.strengthSupported) bass.setStrength(clamped)
            _state.value = _state.value.copy(bassBoostStrength = clamped)
        } catch (_: Exception) {
        }
    }

    fun setVirtualizer(strength: Short) {
        val virt = virtualizer ?: return
        try {
            val clamped = strength.coerceIn(0, 1000)
            if (virt.strengthSupported) virt.setStrength(clamped)
            _state.value = _state.value.copy(virtualizerStrength = clamped)
        } catch (_: Exception) {
        }
    }

    fun resetFlat() {
        val eq = equalizer ?: return
        try {
            for (i in 0 until eq.numberOfBands) {
                eq.setBandLevel(i.toShort(), 0)
            }
            bassBoost?.let { if (it.strengthSupported) it.setStrength(0) }
            virtualizer?.let { if (it.strengthSupported) it.setStrength(0) }
            refreshStateFromHardware(selectedPreset = -1)
            _state.value = _state.value.copy(bassBoostStrength = 0, virtualizerStrength = 0)
        } catch (_: Exception) {
        }
    }

    private fun refreshStateFromHardware(
        selectedPreset: Int = _state.value.selectedPresetIndex,
        error: String? = null
    ) {
        val eq = equalizer ?: return
        val range = eq.bandLevelRange
        val bands = (0 until eq.numberOfBands).map { i ->
            val idx = i.toShort()
            EqBand(
                index = idx,
                centerFreqHz = eq.getCenterFreq(idx) / 1000,
                levelMb = eq.getBandLevel(idx),
                minLevelMb = range[0],
                maxLevelMb = range[1]
            )
        }
        val presets = (0 until eq.numberOfPresets).map { i -> eq.getPresetName(i.toShort()) }
        val bassStrength = runCatching { bassBoost?.roundedStrength ?: 0 }.getOrDefault(0.toShort())
        val virtSupported = virtualizer?.strengthSupported == true
        val virtStrength = runCatching { virtualizer?.roundedStrength ?: 0 }.getOrDefault(0.toShort())

        _state.value = AudioEffectsState(
            isSupported = true,
            isEnabled = eq.enabled,
            bands = bands,
            presets = presets,
            selectedPresetIndex = selectedPreset,
            bassBoostStrength = bassStrength,
            virtualizerSupported = virtSupported,
            virtualizerStrength = virtStrength,
            errorMessage = error
        )
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedSessionId = 0
    }
}
