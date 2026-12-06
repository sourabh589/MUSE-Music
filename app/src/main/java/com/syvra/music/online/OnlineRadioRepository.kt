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
    INDIAN_FM("Indian FM", "india"),
    LOFI("Lo-Fi", "lofi"),
    CHILL("Chill", "chillout"),
    DEVOTIONAL("Devotional", "bhajan"),
    POP("Pop Hits", "pop")
}

object OnlineRadioRepository {

    private val MIRRORS = listOf(
        "https://de1.api.radio-browser.info",
        "https://fi1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    suspend fun fetchStations(category: RadioCategory): List<RadioStation> = withContext(Dispatchers.IO) {
        val isIndianCat = category in setOf(
            RadioCategory.HINDI,
            RadioCategory.BOLLYWOOD,
            RadioCategory.INDIAN_FM,
            RadioCategory.DEVOTIONAL
        )

        val queries = buildList {
            val tag = URLEncoder.encode(category.queryTag, "UTF-8")
            if (isIndianCat) {
                // First try Indian stations matching the tag, then all verified Indian stations if needed
                add("/json/stations/search?tag=$tag&countrycode=IN&lastcheckok=1&hidebroken=true&limit=25&order=clickcount&reverse=true")
                add("/json/stations/search?name=$tag&lastcheckok=1&hidebroken=true&limit=20&order=clickcount&reverse=true")
            } else {
                add("/json/stations/search?tag=$tag&lastcheckok=1&hidebroken=true&limit=25&order=clickcount&reverse=true")
            }
        }

        val collected = mutableListOf<RadioStation>()
        for (mirror in MIRRORS) {
            if (collected.size >= 10) break
            for (path in queries) {
                try {
                    val conn = (URL("$mirror$path").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 7_000
                        readTimeout = 7_000
                        setRequestProperty("User-Agent", "MUSE/1.3.2 (Android)")
                    }
                    if (conn.responseCode in 200..299) {
                        val raw = conn.inputStream.bufferedReader().use { it.readText() }
                        val arr = JSONArray(raw)
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val stream = obj.optString("url_resolved").ifBlank { obj.optString("url") }.trim()
                            val name = obj.optString("name").trim()
                            val lastOk = obj.optInt("lastcheckok", 0)
                            if (lastOk == 1 && stream.startsWith("http") && name.isNotBlank()) {
                                collected += RadioStation(
                                    id = obj.optString("stationuuid", "${mirror.hashCode()}_$i"),
                                    name = name,
                                    streamUrl = stream,
                                    genre = category.label,
                                    country = obj.optString("country", if (isIndianCat) "India" else "Global").ifBlank { "India" }
                                )
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }
            if (collected.isNotEmpty()) break
        }

        collected.distinctBy { it.streamUrl }.take(25)
    }
}
