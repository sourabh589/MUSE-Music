package com.syvra.music.online

import android.content.Context
import com.syvra.music.data.local.LyricsParser
import com.syvra.music.data.local.SongLyrics
import com.syvra.music.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Fetches synced (.lrc) or plain lyrics from LRCLIB (free, no API key required)
 * and caches them locally in filesDir/lyrics_cache so they remain available offline.
 */
object OnlineLyricsFetcher {

    fun loadCachedLyrics(context: Context, songId: Long): SongLyrics? {
        val file = cacheFile(context, songId)
        if (!file.exists()) return null
        return runCatching {
            LyricsParser.parseRawText(file.readText(), "Cached Lyrics")
        }.getOrNull()
    }

    suspend fun fetchAndCache(context: Context, song: Song): SongLyrics? = withContext(Dispatchers.IO) {
        loadCachedLyrics(context, song.id)?.let { return@withContext it }
        if (song.isRemoteStream) return@withContext null

        try {
            val cleanTitle = song.title.replace(Regex("\\(.*?\\)|\\[.*?\\]"), "").trim()
            val artistQuery = if (song.artist == "Unknown Artist") "" else song.artist
            val q = URLEncoder.encode("$cleanTitle $artistQuery".trim(), "UTF-8")
            val url = "https://lrclib.net/api/search?q=$q"

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "SYVRAMusic/1.3.0 (Android)")
            }
            if (conn.responseCode !in 200..299) return@withContext null

            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            if (arr.length() == 0) return@withContext null

            var bestText: String? = null
            for (i in 0 until minOf(arr.length(), 5)) {
                val item: JSONObject = arr.getJSONObject(i)
                val synced = item.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                val plain = item.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                if (synced != null) {
                    bestText = synced
                    break
                } else if (bestText == null && plain != null) {
                    bestText = plain
                }
            }
            val lyricBody = bestText ?: return@withContext null
            val parsed = LyricsParser.parseRawText(lyricBody, "Online (LRCLIB)") ?: return@withContext null
            cacheFile(context, song.id).writeText(lyricBody)
            parsed
        } catch (_: Exception) {
            null
        }
    }

    private fun cacheFile(context: Context, songId: Long): File {
        val dir = File(context.filesDir, "lyrics_cache").apply { mkdirs() }
        return File(dir, "$songId.lrc")
    }
}
