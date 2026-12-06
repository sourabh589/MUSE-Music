package com.syvra.music.musicroom

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID

/**
 * Lightweight embedded HTTP/1.1 audio server that streams the Host's active offline
 * audio file to up to 5 Guest devices with full HTTP Byte-Range support (206 Partial Content),
 * allowing ExoPlayer on guest phones to buffer and seek seamlessly.
 */
class LocalAudioHttpServer(private val context: Context) {

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    private var currentTrackUri: Uri? = null

    @Volatile
    private var currentMimeType: String = "audio/mpeg"

    @Volatile
    private var currentToken: String = UUID.randomUUID().toString().take(12)

    val port: Int
        get() = serverSocket?.localPort ?: RoomConstants.DEFAULT_HTTP_PORT

    fun start(scope: CoroutineScope, preferredPort: Int = RoomConstants.DEFAULT_HTTP_PORT): Int {
        stop()
        val socket = try {
            ServerSocket(preferredPort)
        } catch (_: Exception) {
            ServerSocket(0) // OS-assigned fallback port if default is busy
        }
        serverSocket = socket

        acceptJob = scope.launch(Dispatchers.IO) {
            while (isActive && !socket.isClosed) {
                try {
                    val client = socket.accept()
                    launch(Dispatchers.IO) {
                        handleClient(client)
                    }
                } catch (_: Exception) {
                    // Server closed
                }
            }
        }
        return socket.localPort
    }

    fun setActiveTrack(uri: Uri, mimeType: String): String {
        currentTrackUri = uri
        currentMimeType = mimeType.ifBlank { "audio/mpeg" }
        currentToken = UUID.randomUUID().toString().replace("-", "").take(12)
        return currentToken
    }

    fun buildStreamUrl(hostIp: String): String {
        return "http://$hostIp:$port/track/$currentToken"
    }

    private fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 15_000
            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val path = parts[1]

            var rangeHeader: String? = null
            var line = reader.readLine()
            while (!line.isNullOrEmpty()) {
                if (line.startsWith("Range:", ignoreCase = true)) {
                    rangeHeader = line.substringAfter(":").trim()
                }
                line = reader.readLine()
            }

            val expectedPath = "/track/$currentToken"
            val trackUri = currentTrackUri
            val out = client.getOutputStream()

            if (path != expectedPath || trackUri == null) {
                writeSimpleResponse(out, "404 Not Found", "Track not available")
                return
            }

            try {
                val pfd = context.contentResolver.openFileDescriptor(trackUri, "r")
                val totalLength = pfd?.statSize ?: -1L
                pfd?.close()

                val input = context.contentResolver.openInputStream(trackUri)
                if (input == null || totalLength <= 0L) {
                    writeSimpleResponse(out, "500 Internal Server Error", "Unable to open audio file")
                    return
                }

                input.use { stream ->
                    val (startByte, endByte, isPartial) = parseRange(rangeHeader, totalLength)
                    val contentLength = (endByte - startByte + 1L).coerceAtLeast(0L)

                    val headers = StringBuilder().apply {
                        if (isPartial) {
                            append("HTTP/1.1 206 Partial Content\r\n")
                            append("Content-Range: bytes $startByte-$endByte/$totalLength\r\n")
                        } else {
                            append("HTTP/1.1 200 OK\r\n")
                        }
                        append("Content-Type: $currentMimeType\r\n")
                        append("Accept-Ranges: bytes\r\n")
                        append("Content-Length: $contentLength\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(headers.toString().toByteArray(Charsets.UTF_8))

                    if (startByte > 0L) {
                        var toSkip = startByte
                        while (toSkip > 0L) {
                            val skipped = stream.skip(toSkip)
                            if (skipped <= 0L) break
                            toSkip -= skipped
                        }
                    }

                    val buffer = ByteArray(16 * 1024)
                    var remaining = contentLength
                    while (remaining > 0L) {
                        val read = stream.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        remaining -= read
                    }
                    out.flush()
                }
            } catch (_: Exception) {
                // Client disconnected or seeked to a new range
            }
        }
    }

    private fun parseRange(rangeHeader: String?, totalLength: Long): Triple<Long, Long, Boolean> {
        if (rangeHeader.isNullOrBlank() || !rangeHeader.startsWith("bytes=")) {
            return Triple(0L, totalLength - 1L, false)
        }
        val rangeSpec = rangeHeader.removePrefix("bytes=").substringBefore(",").trim()
        val pieces = rangeSpec.split("-")
        val start = pieces.getOrNull(0)?.toLongOrNull()?.coerceIn(0L, totalLength - 1L) ?: 0L
        val end = pieces.getOrNull(1)?.toLongOrNull()?.coerceIn(start, totalLength - 1L) ?: (totalLength - 1L)
        return Triple(start, end, true)
    }

    private fun writeSimpleResponse(out: OutputStream, status: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 $status\r\nContent-Type: text/plain\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        currentTrackUri = null
    }
}
