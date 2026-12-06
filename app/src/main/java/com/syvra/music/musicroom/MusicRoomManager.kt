package com.syvra.music.musicroom

import android.content.Context
import com.syvra.music.data.model.Song
import com.syvra.music.playback.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.random.Random

/**
 * Coordinates SYVRA Music Rooms (up to 6 devices: 1 Host + 5 Guests) across
 * Same Wi-Fi / Hotspot and Wi-Fi Direct, keeping playback synchronized.
 */
class MusicRoomManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val playerController: PlayerController
) {
    private val httpServer = LocalAudioHttpServer(context)
    private val clockSync = ClockSyncEngine()
    private val lanDiscovery = LanDiscoveryManager(context)
    private val wifiDirect = WifiDirectManager(context)

    private val _state = MutableStateFlow(MusicRoomUiState())
    val state: StateFlow<MusicRoomUiState> = _state.asStateFlow()

    private var controlServerSocket: ServerSocket? = null
    private var acceptClientsJob: Job? = null
    private var heartbeatJob: Job? = null
    private var guestSocket: Socket? = null
    private var guestReadJob: Job? = null

    private data class ConnectedGuest(
        val participant: RoomParticipant,
        val socket: Socket,
        val writer: BufferedWriter
    )

    private val connectedGuests = CopyOnWriteArrayList<ConnectedGuest>()
    private var hostParticipant: RoomParticipant? = null
    private var activeHostedSongId: Long? = null
    private var pendingWifiDirectCode: String = ""
    private var pendingGuestName: String = ""

    init {
        wifiDirect.initialize(
            onPeers = { peers ->
                _state.value = _state.value.copy(wifiDirectPeers = peers)
            },
            onConnected = { hostIp, isGroupOwner ->
                if (isGroupOwner && _state.value.role == RoomRole.HOST) {
                    _state.value = _state.value.copy(
                        hostIp = hostIp,
                        statusMessage = "Wi-Fi Direct room live at $hostIp"
                    )
                } else if (!isGroupOwner && _state.value.role == RoomRole.NONE && pendingWifiDirectCode.isNotBlank()) {
                    joinRoomByIp(
                        hostIp = hostIp,
                        roomCode = pendingWifiDirectCode,
                        guestName = pendingGuestName.ifBlank { "Guest" },
                        controlPort = RoomConstants.DEFAULT_CONTROL_PORT,
                        mode = ConnectionMode.WIFI_DIRECT
                    )
                }
            },
            onStatusMessage = { msg ->
                _state.value = _state.value.copy(statusMessage = msg)
            }
        )
    }

    fun selectConnectionMode(mode: ConnectionMode) {
        if (_state.value.isActive) return
        _state.value = _state.value.copy(connectionMode = mode, errorMessage = null)
    }

    fun startHosting(roomName: String, hostName: String, mode: ConnectionMode) {
        leaveRoom()
        val cleanRoomName = roomName.trim().ifBlank { "SYVRA Room" }.take(24)
        val cleanHostName = hostName.trim().ifBlank { "Host" }.take(20)
        val roomCode = Random.nextInt(1000, 9999).toString()

        scope.launch(Dispatchers.IO) {
            try {
                val httpPort = httpServer.start(scope)
                clockSync.startHostClockResponder(scope, RoomConstants.DEFAULT_CLOCK_UDP_PORT)

                val server = try {
                    ServerSocket(RoomConstants.DEFAULT_CONTROL_PORT)
                } catch (_: Exception) {
                    ServerSocket(0)
                }
                controlServerSocket = server
                val actualControlPort = server.localPort
                val localIp = if (mode == ConnectionMode.WIFI_DIRECT) {
                    RoomConstants.WIFI_DIRECT_GROUP_OWNER_IP
                } else {
                    resolveLocalIpv4Address() ?: "192.168.43.1"
                }

                val host = RoomParticipant(
                    id = "host-${UUID.randomUUID().toString().take(6)}",
                    name = cleanHostName,
                    isHost = true
                )
                hostParticipant = host

                if (mode == ConnectionMode.WIFI_LAN) {
                    lanDiscovery.registerRoomService(cleanRoomName, roomCode, actualControlPort)
                } else {
                    wifiDirect.createHostGroup { ok, msg ->
                        _state.value = _state.value.copy(
                            statusMessage = msg,
                            errorMessage = if (ok) null else msg
                        )
                    }
                }

                _state.value = _state.value.copy(
                    role = RoomRole.HOST,
                    connectionMode = mode,
                    roomName = cleanRoomName,
                    roomCode = roomCode,
                    hostIp = localIp,
                    controlPort = actualControlPort,
                    participants = listOf(host),
                    statusMessage = "Room $roomCode live (1/${RoomConstants.MAX_DEVICES} devices)",
                    errorMessage = null
                )

                // Immediately publish currently playing track if one exists
                val currentPlayback = playerController.state.value
                currentPlayback.currentSong?.let { song ->
                    if (!song.isRemoteStream) {
                        httpServer.setActiveTrack(song.contentUri, song.mimeType)
                        activeHostedSongId = song.id
                    }
                }

                startAcceptingGuests(server, roomCode, cleanRoomName, httpPort)
                startHostHeartbeat()
            } catch (e: Exception) {
                leaveRoom()
                _state.value = _state.value.copy(
                    errorMessage = "Could not start room: ${e.message ?: "network error"}"
                )
            }
        }
    }

    private fun startAcceptingGuests(
        server: ServerSocket,
        roomCode: String,
        roomName: String,
        httpPort: Int
    ) {
        acceptClientsJob = scope.launch(Dispatchers.IO) {
            while (isActive && !server.isClosed) {
                try {
                    val socket = server.accept()
                    launch(Dispatchers.IO) {
                        handleGuestConnection(socket, roomCode, roomName, httpPort)
                    }
                } catch (_: Exception) {
                    // Server closed
                }
            }
        }
    }

    private suspend fun handleGuestConnection(
        socket: Socket,
        expectedCode: String,
        roomName: String,
        httpPort: Int
    ) {
        var addedGuest: ConnectedGuest? = null
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))

            val firstLine = reader.readLine() ?: return
            val joinReq = RoomProtocolCodec.decode(firstLine) as? RoomMessage.JoinRequest ?: return

            if (joinReq.roomCode.trim() != expectedCode) {
                sendLine(writer, RoomMessage.JoinResponse(accepted = false, reason = "Incorrect room code"))
                socket.close()
                return
            }

            // Enforce 6-device cap (1 host + 5 guests)
            if (connectedGuests.size + 1 >= RoomConstants.MAX_DEVICES) {
                sendLine(writer, RoomMessage.JoinResponse(accepted = false, reason = "Room is full (max ${RoomConstants.MAX_DEVICES} devices)"))
                socket.close()
                return
            }

            val guest = ConnectedGuest(
                participant = RoomParticipant(
                    id = joinReq.guestId,
                    name = joinReq.guestName.trim().ifBlank { "Guest" }.take(20),
                    isHost = false
                ),
                socket = socket,
                writer = writer
            )
            connectedGuests += guest
            addedGuest = guest

            sendLine(
                writer,
                RoomMessage.JoinResponse(
                    accepted = true,
                    roomName = roomName,
                    httpPort = httpPort,
                    clockUdpPort = RoomConstants.DEFAULT_CLOCK_UDP_PORT
                )
            )

            broadcastParticipants()

            // Push current song immediately to the newly joined guest
            val playback = playerController.state.value
            val song = playback.currentSong
            if (song != null && !song.isRemoteStream) {
                if (activeHostedSongId != song.id) {
                    httpServer.setActiveTrack(song.contentUri, song.mimeType)
                    activeHostedSongId = song.id
                }
                val loadMsg = RoomMessage.TrackLoad(
                    streamUrl = httpServer.buildStreamUrl(_state.value.hostIp),
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationMs = song.durationMs,
                    positionMs = playback.positionMs,
                    isPlaying = playback.isPlaying,
                    speed = playback.playbackSpeed,
                    playAtHostTimeMs = System.currentTimeMillis() + RoomConstants.SYNC_SCHEDULE_LEAD_MS
                )
                sendLine(writer, loadMsg)
            }

            // Keep socket open until guest disconnects
            while (reader.readLine() != null) {
                // Guests are passive listeners in v1.0.0
            }
        } catch (_: Exception) {
            // Guest disconnected
        } finally {
            if (addedGuest != null) {
                connectedGuests.remove(addedGuest)
                broadcastParticipants()
            }
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Called by PlayerController whenever the Host switches song, plays, pauses, seeks, or changes speed.
     */
    fun onHostPlaybackChanged(song: Song?, isPlaying: Boolean, positionMs: Long, speed: Float) {
        if (_state.value.role != RoomRole.HOST || song == null || song.isRemoteStream) return
        scope.launch(Dispatchers.IO) {
            val isNewTrack = activeHostedSongId != song.id
            if (isNewTrack) {
                httpServer.setActiveTrack(song.contentUri, song.mimeType)
                activeHostedSongId = song.id
                val loadMsg = RoomMessage.TrackLoad(
                    streamUrl = httpServer.buildStreamUrl(_state.value.hostIp),
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationMs = song.durationMs,
                    positionMs = positionMs,
                    isPlaying = isPlaying,
                    speed = speed,
                    playAtHostTimeMs = System.currentTimeMillis() + RoomConstants.SYNC_SCHEDULE_LEAD_MS
                )
                broadcastMessage(loadMsg)
            } else {
                val syncMsg = RoomMessage.PlaybackSync(
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    speed = speed,
                    hostTimestampMs = System.currentTimeMillis(),
                    forceSeek = true
                )
                broadcastMessage(syncMsg)
            }
        }
    }

    private fun startHostHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch(Dispatchers.IO) {
            while (isActive && _state.value.role == RoomRole.HOST) {
                delay(2500L)
                if (connectedGuests.isNotEmpty()) {
                    val s = playerController.state.value
                    if (s.currentSong != null && !s.currentSong.isRemoteStream) {
                        broadcastMessage(
                            RoomMessage.PlaybackSync(
                                isPlaying = s.isPlaying,
                                positionMs = s.positionMs,
                                speed = s.playbackSpeed,
                                hostTimestampMs = System.currentTimeMillis(),
                                forceSeek = false
                            )
                        )
                    }
                }
            }
        }
    }

    fun startScanningRooms() {
        _state.value = _state.value.copy(
            isScanning = true,
            discoveredRooms = emptyList(),
            wifiDirectPeers = emptyList(),
            errorMessage = null
        )
        if (_state.value.connectionMode == ConnectionMode.WIFI_LAN) {
            lanDiscovery.startDiscovery(
                onRoomFound = { room ->
                    val current = _state.value.discoveredRooms.filterNot { it.roomCode == room.roomCode }
                    _state.value = _state.value.copy(discoveredRooms = current + room)
                },
                onRoomLost = { code ->
                    _state.value = _state.value.copy(
                        discoveredRooms = _state.value.discoveredRooms.filterNot { it.roomCode == code }
                    )
                }
            )
        } else {
            wifiDirect.discoverPeers { ok, msg ->
                _state.value = _state.value.copy(
                    statusMessage = msg,
                    errorMessage = if (ok) null else msg
                )
            }
        }
    }

    fun stopScanningRooms() {
        lanDiscovery.stopDiscovery()
        _state.value = _state.value.copy(isScanning = false)
    }

    fun connectWifiDirectPeer(peer: WifiDirectPeer, roomCode: String, guestName: String) {
        if (roomCode.trim().length != 4) {
            _state.value = _state.value.copy(errorMessage = "Enter the 4-digit room code from the Host.")
            return
        }
        pendingWifiDirectCode = roomCode.trim()
        pendingGuestName = guestName.trim()
        wifiDirect.connectToPeer(peer.deviceAddress) { ok, msg ->
            _state.value = _state.value.copy(
                statusMessage = msg,
                errorMessage = if (ok) null else msg
            )
        }
    }

    fun joinRoomByIp(
        hostIp: String,
        roomCode: String,
        guestName: String,
        controlPort: Int = RoomConstants.DEFAULT_CONTROL_PORT,
        mode: ConnectionMode = _state.value.connectionMode
    ) {
        val cleanIp = hostIp.trim()
        val cleanCode = roomCode.trim()
        if (cleanIp.isEmpty() || cleanCode.length != 4) {
            _state.value = _state.value.copy(errorMessage = "Enter a valid Host IP and 4-digit Room Code.")
            return
        }

        leaveRoom()
        _state.value = _state.value.copy(
            statusMessage = "Connecting to $cleanIp...",
            errorMessage = null
        )

        guestReadJob = scope.launch(Dispatchers.IO) {
            try {
                val socket = Socket(cleanIp, controlPort)
                guestSocket = socket
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream()))

                val req = RoomMessage.JoinRequest(
                    guestId = "guest-${UUID.randomUUID().toString().take(6)}",
                    guestName = guestName.trim().ifBlank { "Guest" }.take(20),
                    roomCode = cleanCode
                )
                sendLine(writer, req)

                val respLine = reader.readLine()
                val joinRes = respLine?.let { RoomProtocolCodec.decode(it) } as? RoomMessage.JoinResponse
                if (joinRes == null || !joinRes.accepted) {
                    val reason = joinRes?.reason?.ifBlank { "Connection rejected" } ?: "No response from host"
                    leaveRoom()
                    _state.value = _state.value.copy(errorMessage = reason, statusMessage = "Disconnected")
                    return@launch
                }

                // Calibrate clock offset via UDP before playback starts
                val syncSample = clockSync.synchronizeWithHost(cleanIp, joinRes.clockUdpPort)

                _state.value = _state.value.copy(
                    role = RoomRole.GUEST,
                    connectionMode = mode,
                    roomName = joinRes.roomName,
                    roomCode = cleanCode,
                    hostIp = cleanIp,
                    controlPort = controlPort,
                    estimatedOffsetMs = syncSample.offsetMs,
                    lastRttMs = syncSample.rttMs,
                    statusMessage = "Connected to ${joinRes.roomName} (sync ±${syncSample.rttMs} ms)",
                    errorMessage = null
                )

                // Listen for Host sync commands
                while (isActive && !socket.isClosed) {
                    val line = reader.readLine() ?: break
                    val msg = RoomProtocolCodec.decode(line) ?: continue
                    handleGuestMessage(msg)
                }
            } catch (e: Exception) {
                if (_state.value.role == RoomRole.GUEST || _state.value.statusMessage.startsWith("Connecting")) {
                    _state.value = _state.value.copy(
                        errorMessage = "Room connection lost: ${e.message ?: "unreachable"}",
                        statusMessage = "Disconnected"
                    )
                }
            } finally {
                if (_state.value.role == RoomRole.GUEST) {
                    leaveRoom()
                }
            }
        }
    }

    private fun handleGuestMessage(msg: RoomMessage) {
        when (msg) {
            is RoomMessage.ParticipantsUpdate -> {
                _state.value = _state.value.copy(
                    participants = msg.participants,
                    statusMessage = "${_state.value.roomName} • ${msg.participants.size}/${RoomConstants.MAX_DEVICES} devices"
                )
            }
            is RoomMessage.TrackLoad -> {
                scope.launch(Dispatchers.Main) {
                    val hostNow = clockSync.hostNowMs()
                    val waitMs = (msg.playAtHostTimeMs - hostNow).coerceIn(0L, 1200L)
                    val adjustedStartPos = if (msg.isPlaying && hostNow > msg.playAtHostTimeMs) {
                        msg.positionMs + ((hostNow - msg.playAtHostTimeMs) * msg.speed).toLong()
                    } else {
                        msg.positionMs
                    }
                    playerController.playRemoteRoomStream(
                        streamUrl = msg.streamUrl,
                        title = msg.title,
                        artist = msg.artist,
                        album = msg.album,
                        durationMs = msg.durationMs,
                        startPositionMs = adjustedStartPos,
                        playImmediately = false,
                        speed = msg.speed
                    )
                    if (waitMs > 0L) delay(waitMs)
                    if (msg.isPlaying) {
                        playerController.applyRemoteSyncState(
                            isPlaying = true,
                            targetPositionMs = adjustedStartPos,
                            speed = msg.speed,
                            forceSeek = false
                        )
                    }
                }
            }
            is RoomMessage.PlaybackSync -> {
                scope.launch(Dispatchers.Main) {
                    val hostNow = clockSync.hostNowMs()
                    val elapsedSinceSend = (hostNow - msg.hostTimestampMs).coerceAtLeast(0L)
                    val targetPos = if (msg.isPlaying) {
                        msg.positionMs + (elapsedSinceSend * msg.speed).toLong()
                    } else {
                        msg.positionMs
                    }
                    playerController.applyRemoteSyncState(
                        isPlaying = msg.isPlaying,
                        targetPositionMs = targetPos,
                        speed = msg.speed,
                        forceSeek = msg.forceSeek
                    )
                }
            }
            RoomMessage.RoomClosed -> {
                scope.launch(Dispatchers.Main) {
                    playerController.pause()
                    leaveRoom()
                    _state.value = _state.value.copy(statusMessage = "Host ended the Music Room.")
                }
            }
            else -> Unit
        }
    }

    private fun broadcastParticipants() {
        val list = buildList {
            hostParticipant?.let { add(it) }
            connectedGuests.forEach { add(it.participant) }
        }
        _state.value = _state.value.copy(
            participants = list,
            statusMessage = "Room ${_state.value.roomCode} live (${list.size}/${RoomConstants.MAX_DEVICES} devices)"
        )
        broadcastMessage(RoomMessage.ParticipantsUpdate(list))
    }

    private fun broadcastMessage(message: RoomMessage) {
        val dead = mutableListOf<ConnectedGuest>()
        connectedGuests.forEach { guest ->
            try {
                sendLine(guest.writer, message)
            } catch (_: Exception) {
                dead += guest
            }
        }
        if (dead.isNotEmpty()) {
            connectedGuests.removeAll(dead.toSet())
        }
    }

    private fun sendLine(writer: BufferedWriter, message: RoomMessage) {
        synchronized(writer) {
            writer.write(RoomProtocolCodec.encode(message))
            writer.newLine()
            writer.flush()
        }
    }

    fun leaveRoom() {
        val wasHost = _state.value.role == RoomRole.HOST
        if (wasHost) {
            broadcastMessage(RoomMessage.RoomClosed)
        }
        acceptClientsJob?.cancel()
        acceptClientsJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
        guestReadJob?.cancel()
        guestReadJob = null

        connectedGuests.forEach {
            try {
                it.socket.close()
            } catch (_: Exception) {
            }
        }
        connectedGuests.clear()

        try {
            controlServerSocket?.close()
        } catch (_: Exception) {
        }
        controlServerSocket = null

        try {
            guestSocket?.close()
        } catch (_: Exception) {
        }
        guestSocket = null

        httpServer.stop()
        clockSync.stop()
        lanDiscovery.unregisterRoomService()
        lanDiscovery.stopDiscovery()
        activeHostedSongId = null
        hostParticipant = null
        pendingWifiDirectCode = ""

        _state.value = MusicRoomUiState(connectionMode = _state.value.connectionMode)
    }

    fun release() {
        leaveRoom()
        wifiDirect.release()
    }

    private fun resolveLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress
                        if (!ip.isNullOrBlank()) return ip
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
