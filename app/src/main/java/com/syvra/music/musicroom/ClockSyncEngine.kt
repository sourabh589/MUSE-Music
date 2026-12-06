package com.syvra.music.musicroom

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

data class ClockSyncSample(
    val offsetMs: Long,
    val rttMs: Long
)

/**
 * Lightweight NTP-style 4-timestamp UDP clock synchronization engine.
 *
 * Formula:
 *   offset = ((t2 - t1) + (t3 - t4)) / 2
 *   rtt    = (t4 - t1) - (t3 - t2)
 *
 * Guest computes hostTime = localTime + offsetMs so all 6 devices trigger playback
 * at the exact same scheduled host timestamp.
 */
class ClockSyncEngine {

    private var serverSocket: DatagramSocket? = null
    private var serverJob: Job? = null

    @Volatile
    var currentOffsetMs: Long = 0L
        private set

    @Volatile
    var currentRttMs: Long = 0L
        private set

    fun startHostClockResponder(scope: CoroutineScope, port: Int = RoomConstants.DEFAULT_CLOCK_UDP_PORT) {
        stop()
        serverJob = scope.launch(Dispatchers.IO) {
            try {
                val socket = DatagramSocket(port)
                serverSocket = socket
                val buffer = ByteArray(32)
                while (isActive && !socket.isClosed) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val t2 = System.currentTimeMillis()
                    if (packet.length >= 8) {
                        val t1 = ByteBuffer.wrap(packet.data, 0, 8).long
                        val t3 = System.currentTimeMillis()
                        val resp = ByteBuffer.allocate(24)
                            .putLong(t1)
                            .putLong(t2)
                            .putLong(t3)
                            .array()
                        val reply = DatagramPacket(resp, resp.size, packet.address, packet.port)
                        socket.send(reply)
                    }
                }
            } catch (_: Exception) {
                // Socket closed cleanly on room exit
            }
        }
    }

    suspend fun synchronizeWithHost(
        hostIp: String,
        port: Int = RoomConstants.DEFAULT_CLOCK_UDP_PORT,
        rounds: Int = 5
    ): ClockSyncSample = withContext(Dispatchers.IO) {
        val samples = mutableListOf<ClockSyncSample>()
        DatagramSocket().use { socket ->
            socket.soTimeout = 1200
            val address = InetAddress.getByName(hostIp)
            repeat(rounds) {
                try {
                    val t1 = System.currentTimeMillis()
                    val reqBytes = ByteBuffer.allocate(8).putLong(t1).array()
                    socket.send(DatagramPacket(reqBytes, reqBytes.size, address, port))

                    val respBuf = ByteArray(24)
                    val respPacket = DatagramPacket(respBuf, respBuf.size)
                    socket.receive(respPacket)
                    val t4 = System.currentTimeMillis()

                    if (respPacket.length >= 24) {
                        val bb = ByteBuffer.wrap(respPacket.data, 0, 24)
                        val echoT1 = bb.long
                        val t2 = bb.long
                        val t3 = bb.long
                        if (echoT1 == t1) {
                            samples += computeSample(t1, t2, t3, t4)
                        }
                    }
                } catch (_: Exception) {
                    // Skip dropped UDP packet
                }
                delay(60L)
            }
        }

        // Pick the sample with lowest RTT (least Wi-Fi jitter)
        val best = selectBestSample(samples)
        currentOffsetMs = best.offsetMs
        currentRttMs = best.rttMs
        best
    }

    fun hostNowMs(): Long = System.currentTimeMillis() + currentOffsetMs

    fun stop() {
        serverJob?.cancel()
        serverJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        currentOffsetMs = 0L
        currentRttMs = 0L
    }

    companion object {
        fun computeSample(t1: Long, t2: Long, t3: Long, t4: Long): ClockSyncSample {
            val offset = ((t2 - t1) + (t3 - t4)) / 2L
            val rtt = ((t4 - t1) - (t3 - t2)).coerceAtLeast(0L)
            return ClockSyncSample(offsetMs = offset, rttMs = rtt)
        }

        fun selectBestSample(samples: List<ClockSyncSample>): ClockSyncSample {
            if (samples.isEmpty()) return ClockSyncSample(0L, 0L)
            return samples.minBy { it.rttMs }
        }
    }
}
