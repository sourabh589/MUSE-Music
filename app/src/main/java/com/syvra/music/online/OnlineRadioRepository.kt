package com.syvra.music.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val genre: String,
    val country: String
)

enum class RadioCategory(val label: String, val queryTag: String) {
    HINDI("Hindi", "hindi"),
    BOLLYWOOD("Bollywood", "bollywood"),
    LOFI("Lo-Fi", "lofi"),
    CHILL("Chill", "chillout"),
    DEVOTIONAL("Devotional", "bhajan"),
    POP("Pop Hits", "pop")
}

object OnlineRadioRepository {

    suspend fun fetchStations(category: RadioCategory): List<RadioStation> = withContext(Dispatchers.IO) {
        try {
            val tag = URLEncoder.encode(category.queryTag, "UTF-8")
            val url = "https://de1.api.radio-browser.info/json/stations/bytag/$tag?limit=20&hidebroken=true&order=votes&reverse=true"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "SYVRAMusic/1.3.0")
            }
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            val list = mutableListOf<RadioStation>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val stream = obj.optString("url_resolved").ifBlank { obj.optString("url") }
                val name = obj.optString("name").trim()
                if (stream.startsWith("http") && name.isNotBlank()) {
                    list += RadioStation(
                        id = obj.optString("stationuuid", "$i"),
                        name = name,
                        streamUrl = stream,
                        genre = category.label,
                        country = obj.optString("country", "Global").ifBlank { "Global" }
                    )
                }
            }
            list.distinctBy { it.streamUrl }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
