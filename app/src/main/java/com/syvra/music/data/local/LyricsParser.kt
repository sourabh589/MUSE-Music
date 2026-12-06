package com.syvra.music.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

data class SongLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val sourceLabel: String
)

object LyricsParser {

    private val TIME_TAG_REGEX = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?\\]")

    suspend fun loadForSong(context: Context, songFilePath: String): SongLyrics? = withContext(Dispatchers.IO) {
        if (songFilePath.isBlank()) return@withContext null
        try {
            val audioFile = File(songFilePath)
            val baseName = audioFile.nameWithoutExtension
            val parent = audioFile.parentFile ?: return@withContext null
            val lrcFile = File(parent, "$baseName.lrc")
            val txtFile = File(parent, "$baseName.txt")
            val target = when {
                lrcFile.exists() && lrcFile.canRead() -> lrcFile
                txtFile.exists() && txtFile.canRead() -> txtFile
                else -> null
            } ?: return@withContext null

            parseRawText(target.readText(), target.name)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadFromUri(context: Context, uri: Uri): SongLyrics? = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext null
            parseRawText(raw, "Loaded file")
        } catch (_: Exception) {
            null
        }
    }

    fun parseRawText(raw: String, sourceLabel: String): SongLyrics? {
        val parsed = mutableListOf<LyricLine>()
        var hasTimestamps = false

        raw.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val matches = TIME_TAG_REGEX.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                hasTimestamps = true
                val lyricText = TIME_TAG_REGEX.replace(trimmed, "").trim()
                if (lyricText.isNotEmpty()) {
                    matches.forEach { m ->
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracRaw = m.groupValues[3]
                        val ms = when (fracRaw.length) {
                            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                            3 -> fracRaw.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        parsed += LyricLine(
                            timestampMs = min * 60_000L + sec * 1_000L + ms,
                            text = lyricText
                        )
                    }
                }
            } else if (!trimmed.startsWith("[")) {
                parsed += LyricLine(timestampMs = null, text = trimmed)
            }
        }

        if (parsed.isEmpty()) return null
        val sorted = if (hasTimestamps) parsed.sortedBy { it.timestampMs ?: Long.MAX_VALUE } else parsed
        return SongLyrics(lines = sorted, isSynced = hasTimestamps, sourceLabel = sourceLabel)
    }

    fun activeLineIndex(lyrics: SongLyrics?, positionMs: Long): Int {
        if (lyrics == null || !lyrics.isSynced) return -1
        var active = -1
        lyrics.lines.forEachIndexed { idx, line ->
            val ts = line.timestampMs
            if (ts != null && ts <= positionMs) active = idx
        }
        return active
    }
}
