package com.syvra.music.tools

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DriveBackupResult(
    val success: Boolean,
    val message: String,
    val backupDate: String? = null,
    val restoredJson: JSONObject? = null,
    val recoveryIntent: Intent? = null
)

/**
 * Uses Android's system Google Account Picker (`AccountManager`) + `GoogleAuthUtil`
 * for Google Drive AppData (`drive.appdata` scope), plus local JSON backup/restore fallback.
 * Never stores passwords and never uploads user audio files.
 */
object GoogleDriveBackupManager {

    private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val BACKUP_FILE_NAME = "syvra_music_backup_v1.json"

    @Suppress("DEPRECATION")
    fun buildChooseAccountIntent(): Intent {
        return AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null
        )
    }

    suspend fun uploadBackup(
        context: Context,
        email: String,
        payload: JSONObject
    ): DriveBackupResult = withContext(Dispatchers.IO) {
        try {
            val token = getAccessToken(context, email)
            val existingFileId = findBackupFileId(token)
            val boundary = "syvra_boundary_${System.currentTimeMillis()}"
            val metadata = JSONObject().apply {
                put("name", BACKUP_FILE_NAME)
                if (existingFileId == null) {
                    put("parents", JSONArray().put("appDataFolder"))
                }
            }

            val endpoint = if (existingFileId != null) {
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=multipart"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
            }

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = if (existingFileId != null) "PATCH" else "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }

            val body = buildString {
                append("--$boundary\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadata.toString())
                append("\r\n--$boundary\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(payload.toString())
                append("\r\n--$boundary--\r\n")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            if (code in 200..299) {
                val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                DriveBackupResult(true, "Backup saved to Google Drive.", backupDate = stamp)
            } else {
                DriveBackupResult(false, "Google Drive returned HTTP $code. Check network or Drive permissions.")
            }
        } catch (recoverable: UserRecoverableAuthException) {
            DriveBackupResult(
                success = false,
                message = "Grant Google Drive permission to continue.",
                recoveryIntent = recoverable.intent
            )
        } catch (e: Exception) {
            DriveBackupResult(
                success = false,
                message = "Drive backup unavailable (${e.javaClass.simpleName}). You can use Local File Backup below."
            )
        }
    }

    suspend fun downloadBackup(
        context: Context,
        email: String
    ): DriveBackupResult = withContext(Dispatchers.IO) {
        try {
            val token = getAccessToken(context, email)
            val fileId = findBackupFileId(token)
                ?: return@withContext DriveBackupResult(false, "No SYVRA Music backup found in Google Drive.")

            val conn = (URL("https://www.googleapis.com/drive/v3/files/$fileId?alt=media").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (conn.responseCode !in 200..299) {
                return@withContext DriveBackupResult(false, "Restore failed with HTTP ${conn.responseCode}.")
            }
            val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val json = JSONObject(raw)
            DriveBackupResult(true, "Backup restored from Google Drive.", restoredJson = json)
        } catch (recoverable: UserRecoverableAuthException) {
            DriveBackupResult(
                success = false,
                message = "Grant Google Drive permission to continue.",
                recoveryIntent = recoverable.intent
            )
        } catch (e: Exception) {
            DriveBackupResult(
                success = false,
                message = "Drive restore failed (${e.javaClass.simpleName})."
            )
        }
    }

    suspend fun exportLocalBackup(context: Context, uri: Uri, payload: JSONObject): DriveBackupResult =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toString(2).toByteArray(Charsets.UTF_8))
                } ?: return@withContext DriveBackupResult(false, "Could not open file for writing.")
                val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                DriveBackupResult(true, "Backup file exported successfully.", backupDate = stamp)
            } catch (e: Exception) {
                DriveBackupResult(false, "Export failed: ${e.message ?: "error"}")
            }
        }

    suspend fun importLocalBackup(context: Context, uri: Uri): DriveBackupResult =
        withContext(Dispatchers.IO) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@withContext DriveBackupResult(false, "Could not read backup file.")
                val json = JSONObject(raw)
                DriveBackupResult(true, "Local backup restored.", restoredJson = json)
            } catch (e: Exception) {
                DriveBackupResult(false, "Invalid backup file: ${e.message ?: "error"}")
            }
        }

    private fun getAccessToken(context: Context, email: String): String {
        val account = Account(email, "com.google")
        return GoogleAuthUtil.getToken(context, account, "oauth2:$DRIVE_APPDATA_SCOPE")
    }

    private fun findBackupFileId(token: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name='$BACKUP_FILE_NAME'&fields=files(id,name)"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Authorization", "Bearer $token")
        }
        if (conn.responseCode !in 200..299) return null
        val raw = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        val files = JSONObject(raw).optJSONArray("files") ?: return null
        return if (files.length() > 0) files.getJSONObject(0).optString("id") else null
    }
}
