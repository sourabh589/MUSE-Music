package com.syvra.music.data.model

data class EqBand(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
    val minLevelMb: Short,
    val maxLevelMb: Short
) {
    val label: String
        get() = if (centerFreqHz >= 1000) {
            val khz = centerFreqHz / 1000f
            if (khz == khz.toInt().toFloat()) "${khz.toInt()}k" else String.format("%.1fk", khz)
        } else {
            "${centerFreqHz}Hz"
        }
}

data class AudioEffectsState(
    val isSupported: Boolean = true,
    val isEnabled: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int = -1,
    val bassBoostStrength: Short = 0, // 0..1000
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Short = 0, // 0..1000
    val errorMessage: String? = null
)

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_10("10 min", 10),
    MIN_15("15 min", 15),
    MIN_30("30 min", 30),
    MIN_45("45 min", 45),
    MIN_60("60 min", 60),
    END_OF_TRACK("End of track", -1)
}

data class SleepTimerState(
    val activeOption: SleepTimerOption = SleepTimerOption.OFF,
    val remainingMs: Long = 0L,
    val stopAtEndOfTrack: Boolean = false
) {
    val isActive: Boolean
        get() = activeOption != SleepTimerOption.OFF && (remainingMs > 0L || stopAtEndOfTrack)
}

enum class SortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DATE_ADDED("Recently Added"),
    DURATION("Duration")
}
