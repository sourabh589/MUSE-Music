package com.syvra.music.online

import android.content.Context
import com.syvra.music.data.model.Song
import com.syvra.music.data.model.SongMetadataOverrideEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object OnlineMetadataFixer {

    suspend fun fetchMetadataAndArt(context: Context, song: Song): SongMetadataOverrideEntity? =
        withContext(Dispatchers.IO) {
            try {
                val cleanTitle = song.title
                    .replace("_", " ")
                    .replace(Regex("\\(.*?\\)|\\[.*?\\]"), "")
                    .trim()
                val artistPart = if (song.artist == "Unknown Artist") "" else song.artist
                val term = URLEncoder.encode("$cleanTitle $artistPart".trim(), "UTF-8")
                val url = "https://itunes.apple.com/search?term=$term&entity=song&limit=1"

                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                }
                if (conn.responseCode !in 200..299) return@withContext null

                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val results = JSONObject(raw).optJSONArray("results") ?: return@withContext null
                if (results.length() == 0) return@withContext null

                val item = results.getJSONObject(0)
                val artist = item.optString("artistName").takeIf { it.isNotBlank() }
                val album = item.optString("collectionName").takeIf { it.isNotBlank() }
                val genre = item.optString("primaryGenreName").takeIf { it.isNotBlank() }
                val art100 = item.optString("artworkUrl100").takeIf { it.isNotBlank() }
                val art600 = art100?.replace("100x100bb", "600x600bb")

                var cachedArtPath: String? = null
                if (art600 != null) {
                    val artDir = File(context.filesDir, "art_cache").apply { mkdirs() }
                    val dest = File(artDir, "${song.id}.jpg")
                    val imgConn = (URL(art600).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8_000
                        readTimeout = 8_000
                    }
                    if (imgConn.responseCode in 200..299) {
                        imgConn.inputStream.use { input ->
                            dest.outputStream().use { out -> input.copyTo(out) }
                        }
                        if (dest.exists() && dest.length() > 0L) {
                            cachedArtPath = dest.absolutePath
                        }
                    }
                }

                SongMetadataOverrideEntity(
                    songId = song.id,
                    artist = artist,
                    album = album,
                    genre = genre,
                    cachedArtPath = cachedArtPath
                )
            } catch (_: Exception) {
                null
            }
        }
}
