package com.syvra.music.online

import android.accounts.Account
import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class DriveAudioTrack(
    val fileId: String,
    val title: String,
    val mimeType: String,
    val sizeBytes: Long,
    val streamUrl: String,
    val authToken: String
)

object GoogleDriveAudioStreamer {

    private const val DRIVE_READONLY_SCOPE = "https://www.googleapis.com/auth/drive.readonly"

    suspend fun listAudioTracks(context: Context, email: String): Result<List<DriveAudioTrack>> =
        withContext(Dispatchers.IO) {
            try {
                val token = GoogleAuthUtil.getToken(
                    context,
                    Account(email, "com.google"),
                    "oauth2:$DRIVE_READONLY_SCOPE"
                )
                val query = "mimeType contains 'audio/' and trashed = false"
                val encodedQ = java.net.URLEncoder.encode(query, "UTF-8")
                val url = "https://www.googleapis.com/drive/v3/files?q=$encodedQ&pageSize=30&fields=files(id,name,mimeType,size)"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Drive returned HTTP ${conn.responseCode}"))
                }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                val files = JSONObject(raw).optJSONArray("files")
                val tracks = mutableListOf<DriveAudioTrack>()
                if (files != null) {
                    for (i in 0 until files.length()) {
                        val obj = files.getJSONObject(i)
                        val id = obj.getString("id")
                        tracks += DriveAudioTrack(
                            fileId = id,
                            title = obj.optString("name", "Drive Audio"),
                            mimeType = obj.optString("mimeType", "audio/mpeg"),
                            sizeBytes = obj.optLong("size", 0L),
                            streamUrl = "https://www.googleapis.com/drive/v3/files/$id?alt=media",
                            authToken = token
                        )
                    }
                }
                Result.success(tracks)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
