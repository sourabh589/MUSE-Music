package com.syvra.music.tools

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.syvra.music.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

enum class RingtoneExportTarget(val label: String, val ringtoneType: Int?) {
    RINGTONE("Save as Ringtone", RingtoneManager.TYPE_RINGTONE),
    ALARM("Save as Alarm Sound", RingtoneManager.TYPE_ALARM),
    NOTIFICATION("Save as Notification Sound", RingtoneManager.TYPE_NOTIFICATION),
    AUDIO_FILE("Export Audio File", null)
}

data class RingtoneExportResult(
    val success: Boolean,
    val outputUri: Uri? = null,
    val message: String,
    val needsWriteSettingsPermission: Boolean = false
)

/**
 * Offline ringtone trimmer & exporter using Android's native MediaExtractor + MediaCodec + MediaMuxer.
 * Supports fast-path muxing for AAC/M4A and universal transcode-trim for MP3/FLAC/OGG/WAV.
 * Never modifies or overwrites the original source audio file.
 */
object RingtoneAudioProcessor {

    suspend fun exportTrimmedClip(
        context: Context,
        song: Song,
        startMs: Long,
        endMs: Long,
        target: RingtoneExportTarget,
        setAsDefault: Boolean
    ): RingtoneExportResult = withContext(Dispatchers.IO) {
        val safeStartMs = startMs.coerceAtLeast(0L)
        val safeEndMs = endMs.coerceAtMost(song.durationMs)
        if (safeEndMs - safeStartMs < 1000L) {
            return@withContext RingtoneExportResult(false, message = "Clip must be at least 1 second long.")
        }

        val tempOutFile = File(context.cacheDir, "syvra_trim_${System.currentTimeMillis()}.m4a")
        try {
            val trimmed = trimAudioToM4a(context, song.contentUri, safeStartMs, safeEndMs, tempOutFile)
            if (!trimmed || !tempOutFile.exists() || tempOutFile.length() == 0L) {
                return@withContext RingtoneExportResult(
                    success = false,
                    message = "Could not process this audio track."
                )
            }

            val cleanTitle = song.title.replace(Regex("[^a-zA-Z0-9 _-]"), "").trim().ifBlank { "SyvraClip" }
            val fileName = "${cleanTitle}_${safeStartMs / 1000}s_${safeEndMs / 1000}s.m4a"

            val relativeDir = when (target) {
                RingtoneExportTarget.RINGTONE -> Environment.DIRECTORY_RINGTONES
                RingtoneExportTarget.ALARM -> Environment.DIRECTORY_ALARMS
                RingtoneExportTarget.NOTIFICATION -> Environment.DIRECTORY_NOTIFICATIONS
                RingtoneExportTarget.AUDIO_FILE -> Environment.DIRECTORY_MUSIC + "/SYVRA Exports"
            }

            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, "$cleanTitle (SYVRA)")
                put(MediaStore.Audio.Media.ARTIST, song.artist)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                put(MediaStore.Audio.Media.DURATION, safeEndMs - safeStartMs)
                put(MediaStore.Audio.Media.IS_RINGTONE, target == RingtoneExportTarget.RINGTONE)
                put(MediaStore.Audio.Media.IS_ALARM, target == RingtoneExportTarget.ALARM)
                put(MediaStore.Audio.Media.IS_NOTIFICATION, target == RingtoneExportTarget.NOTIFICATION)
                put(MediaStore.Audio.Media.IS_MUSIC, target == RingtoneExportTarget.AUDIO_FILE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, relativeDir)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val insertedUri = context.contentResolver.insert(collection, values)
                ?: return@withContext RingtoneExportResult(false, message = "Failed to register audio file in MediaStore.")

            context.contentResolver.openOutputStream(insertedUri)?.use { out ->
                tempOutFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                context.contentResolver.update(insertedUri, doneValues, null, null)
            }

            if (setAsDefault && target.ringtoneType != null) {
                if (!Settings.System.canWrite(context)) {
                    return@withContext RingtoneExportResult(
                        success = true,
                        outputUri = insertedUri,
                        message = "Saved to $relativeDir. Grant 'Modify system settings' to set as default.",
                        needsWriteSettingsPermission = true
                    )
                }
                RingtoneManager.setActualDefaultRingtoneUri(context, target.ringtoneType, insertedUri)
                return@withContext RingtoneExportResult(
                    success = true,
                    outputUri = insertedUri,
                    message = "${target.label} complete & set as default!"
                )
            }

            RingtoneExportResult(
                success = true,
                outputUri = insertedUri,
                message = "Saved '$fileName' to $relativeDir"
            )
        } catch (e: Exception) {
            RingtoneExportResult(false, message = "Export error: ${e.message ?: "unknown error"}")
        } finally {
            runCatching { tempOutFile.delete() }
        }
    }

    private fun trimAudioToM4a(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
        destFile: File
    ): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, sourceUri, null)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || trackFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.contains("mp4a") || mime.contains("aac")) {
                directMuxTrim(extractor, trackFormat, startMs, endMs, destFile)
            } else {
                transcodeTrimToAac(extractor, trackFormat, mime, startMs, endMs, destFile)
            }
        } catch (_: Exception) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun directMuxTrim(
        extractor: MediaExtractor,
        trackFormat: MediaFormat,
        startMs: Long,
        endMs: Long,
        destFile: File
    ): Boolean {
        var muxer: MediaMuxer? = null
        return try {
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxTrack = muxer.addTrack(trackFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var basePtsUs = -1L

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) break
                if (sampleTimeUs >= startUs) {
                    if (basePtsUs < 0L) basePtsUs = sampleTimeUs
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = (sampleTimeUs - basePtsUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxTrack, buffer, info)
                }
                extractor.advance()
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun transcodeTrimToAac(
        extractor: MediaExtractor,
        inputFormat: MediaFormat,
        inputMime: String,
        startMs: Long,
        endMs: Long,
        destFile: File
    ): Boolean {
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        return try {
            val sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L

            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            decoder = MediaCodec.createDecoderByType(inputMime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            val outFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 256 * 1024)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            encoder.configure(outFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxTrack = -1
            var muxStarted = false

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            var extractorDone = false
            var decoderDone = false
            var encoderDone = false
            var encPtsUs = 0L

            while (!encoderDone) {
                if (!extractorDone) {
                    val inIdx = decoder.dequeueInputBuffer(5000L)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)!!
                        val size = extractor.readSampleData(inBuf, 0)
                        val pts = extractor.sampleTime
                        if (size < 0 || pts > endUs) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            extractorDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, size, pts, 0)
                            extractor.advance()
                        }
                    }
                }

                if (!decoderDone) {
                    val outIdx = decoder.dequeueOutputBuffer(decInfo, 5000L)
                    if (outIdx >= 0) {
                        val pcmBuf = decoder.getOutputBuffer(outIdx)!!
                        val isEos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        if (decInfo.size > 0 && decInfo.presentationTimeUs >= startUs) {
                            val encInIdx = encoder.dequeueInputBuffer(5000L)
                            if (encInIdx >= 0) {
                                val encInBuf = encoder.getInputBuffer(encInIdx)!!
                                encInBuf.clear()
                                val bytesToCopy = minOf(decInfo.size, encInBuf.remaining())
                                val slice = pcmBuf.duplicate()
                                slice.position(decInfo.offset)
                                slice.limit(decInfo.offset + bytesToCopy)
                                encInBuf.put(slice)
                                encoder.queueInputBuffer(encInIdx, 0, bytesToCopy, encPtsUs, 0)
                                val samples = bytesToCopy / (2 * channels).coerceAtLeast(1)
                                encPtsUs += (samples * 1_000_000L) / sampleRate
                            }
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if (isEos) {
                            val encInIdx = encoder.dequeueInputBuffer(5000L)
                            if (encInIdx >= 0) {
                                encoder.queueInputBuffer(encInIdx, 0, 0, encPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            }
                            decoderDone = true
                        }
                    }
                }

                val encOutIdx = encoder.dequeueOutputBuffer(encInfo, 5000L)
                when {
                    encOutIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxStarted) {
                            muxTrack = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxStarted = true
                        }
                    }
                    encOutIdx >= 0 -> {
                        val encodedBuf = encoder.getOutputBuffer(encOutIdx)!!
                        if ((encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && encInfo.size > 0 && muxStarted) {
                            encodedBuf.position(encInfo.offset)
                            encodedBuf.limit(encInfo.offset + encInfo.size)
                            muxer.writeSampleData(muxTrack, encodedBuf, encInfo)
                        }
                        encoder.releaseOutputBuffer(encOutIdx, false)
                        if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            encoderDone = true
                        }
                    }
                }
            }
            muxStarted
        } catch (_: Exception) {
            false
        } finally {
            runCatching { decoder?.stop(); decoder?.release() }
            runCatching { encoder?.stop(); encoder?.release() }
            runCatching { muxer?.stop(); muxer?.release() }
        }
    }

    fun openWriteSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
