package com.syvra.music.data.recommendation

import android.net.Uri
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.formatTimeMs

data class MoodPlaylist(
    val id: String,
    val title: String,
    val subtitle: String,
    val songs: List<Song>,
    val artworkUri: Uri?,
    val totalDurationFormatted: String
)

/**
 * Generates offline mood-based playlists by inspecting local track metadata
 * (title, artist, album, genre, folder, duration). Never fabricates fake mood tags.
 */
object MoodPlaylistGenerator {

    private data class MoodRule(
        val id: String,
        val title: String,
        val subtitle: String,
        val keywords: List<String>,
        val minDurationMs: Long = 0L,
        val maxDurationMs: Long = Long.MAX_VALUE
    )

    private val RULES = listOf(
        MoodRule("happy", "Happy Vibes", "Upbeat & feel-good tracks", listOf("happy", "joy", "party", "dance", "sun", "smile", "celebrate", "fun", "khushi", "nach", "dhol")),
        MoodRule("sad", "Sad & Emotional", "Deep, soulful & emotional songs", listOf("sad", "broken", "tears", "alone", "miss", "dard", "tanhai", "judai", "alvida", "bewafa", "cry")),
        MoodRule("romantic", "Romantic Moments", "Love ballads & acoustic warmth", listOf("love", "romantic", "heart", "ishq", "pyar", "mohabbat", "dil", "sanam", "jaan", "tera", "tum")),
        MoodRule("relaxing", "Relaxing Music", "Calm, chill & ambient listening", listOf("chill", "relax", "calm", "ambient", "acoustic", "lofi", "lo-fi", "peace", "breeze", "rain", "sukun")),
        MoodRule("energetic", "Energetic Beats", "High-tempo & bass-driven", listOf("beat", "bass", "edm", "remix", "trap", "rock", "power", "fire", "thunder", "club", "dj")),
        MoodRule("focus", "Focus & Study", "Instrumental & steady flow", listOf("instrumental", "piano", "study", "focus", "classical", "flute", "guitar", "theme", "bgm", "ost")),
        MoodRule("travel", "Travel Mood", "Road trips & highway anthems", listOf("road", "drive", "travel", "journey", "safar", "highway", "sky", "fly", "wind", "ride")),
        MoodRule("devotional", "Devotional", "Bhajans, aarti & spiritual peace", listOf("bhajan", "aarti", "mantra", "chalisa", "shiv", "krishna", "ram", "hanuman", "allah", "waheguru", "prayer", "devotional")),
        MoodRule("workout", "Workout", "Pump-up tracks for training", listOf("workout", "gym", "run", "fitness", "hype", "grind", "beast", "energy", "sprint"), minDurationMs = 90_000L),
        MoodRule("late_night", "Late Night Listening", "Slow, mellow midnight tracks", listOf("night", "midnight", "moon", "dream", "sleep", "raat", "chand", "slow", "reverb"))
    )

    fun generate(songs: List<Song>): List<MoodPlaylist> {
        if (songs.isEmpty()) return emptyList()

        return RULES.mapNotNull { rule ->
            val matched = songs.filter { song ->
                if (song.durationMs !in rule.minDurationMs..rule.maxDurationMs) return@filter false
                val haystack = "${song.title} ${song.artist} ${song.album} ${song.genre} ${song.folderName}".lowercase()
                rule.keywords.any { kw -> haystack.contains(kw) }
            }.distinctBy { it.id }

            if (matched.isEmpty()) null
            else {
                val totalMs = matched.sumOf { it.durationMs }
                MoodPlaylist(
                    id = rule.id,
                    title = rule.title,
                    subtitle = rule.subtitle,
                    songs = matched,
                    artworkUri = matched.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                    totalDurationFormatted = formatTimeMs(totalMs)
                )
            }
        }
    }
}
