package com.syvra.music.online

import com.syvra.music.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateCheckResult(
    val hasUpdate: Boolean,
    val latestVersion: String,
    val message: String,
    val releaseUrl: String? = null
)

object UpdateChecker {

    suspend fun checkForUpdates(repoSlug: String = ""): UpdateCheckResult = withContext(Dispatchers.IO) {
        val current = BuildConfig.VERSION_NAME
        if (repoSlug.isBlank()) {
            return@withContext UpdateCheckResult(
                hasUpdate = false,
                latestVersion = current,
                message = "MUSE v$current is up to date."
            )
        }
        try {
            val url = "https://api.github.com/repos/$repoSlug/releases/latest"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (conn.responseCode !in 200..299) {
                return@withContext UpdateCheckResult(false, current, "Unable to check updates (HTTP ${conn.responseCode}).")
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name", current).removePrefix("v")
            val htmlUrl = json.optString("html_url").takeIf { it.isNotBlank() }
            val newer = tag != current && tag.isNotBlank()
            UpdateCheckResult(
                hasUpdate = newer,
                latestVersion = tag,
                message = if (newer) "New version v$tag available!" else "You are on the latest version (v$current).",
                releaseUrl = htmlUrl
            )
        } catch (_: Exception) {
            UpdateCheckResult(false, current, "No internet connection to check updates.")
        }
    }
}
