package com.syvra.music.tools

import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.syvra.music.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class DeviceDeleteOutcome {
    data class Deleted(val count: Int) : DeviceDeleteOutcome()
    data class NeedsUserConsent(val intentSender: PendingIntent) : DeviceDeleteOutcome()
    data class Failed(val reason: String) : DeviceDeleteOutcome()
}

object SongDeletionHelper {

    suspend fun requestDeviceDelete(context: Context, songs: List<Song>): DeviceDeleteOutcome =
        withContext(Dispatchers.IO) {
            if (songs.isEmpty()) return@withContext DeviceDeleteOutcome.Failed("No songs selected.")
            val uris = songs.map { it.contentUri }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return@withContext try {
                    val pi = MediaStore.createDeleteRequest(context.contentResolver, uris)
                    DeviceDeleteOutcome.NeedsUserConsent(pi)
                } catch (e: Exception) {
                    DeviceDeleteOutcome.Failed(e.message ?: "Unable to request file deletion.")
                }
            }

            return@withContext try {
                var deleted = 0
                uris.forEach { uri ->
                    deleted += context.contentResolver.delete(uri, null, null)
                }
                if (deleted > 0) {
                    DeviceDeleteOutcome.Deleted(deleted)
                } else {
                    DeviceDeleteOutcome.Failed("Permission denied or file already removed.")
                }
            } catch (e: SecurityException) {
                DeviceDeleteOutcome.Failed("Storage permission required to delete files.")
            } catch (e: Exception) {
                DeviceDeleteOutcome.Failed(e.message ?: "Delete failed.")
            }
        }
}
