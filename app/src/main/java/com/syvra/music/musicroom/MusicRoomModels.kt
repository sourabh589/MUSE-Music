package com.syvra.music.musicroom

enum class RoomRole {
    NONE,
    HOST,
    GUEST
}

enum class ConnectionMode(val label: String) {
    WIFI_LAN("Wi-Fi / Hotspot"),
    WIFI_DIRECT("Wi-Fi Direct")
}

data class RoomParticipant(
    val id: String,
    val name: String,
    val isHost: Boolean,
    val rttMs: Long = 0L
)

data class DiscoveredRoom(
    val roomName: String,
    val roomCode: String,
    val hostIp: String,
    val controlPort: Int,
    val mode: ConnectionMode
)

data class WifiDirectPeer(
    val deviceName: String,
    val deviceAddress: String,
    val status: Int
)

data class MusicRoomUiState(
    val role: RoomRole = RoomRole.NONE,
    val connectionMode: ConnectionMode = ConnectionMode.WIFI_LAN,
    val roomName: String = "",
    val roomCode: String = "",
    val hostIp: String = "",
    val controlPort: Int = RoomConstants.DEFAULT_CONTROL_PORT,
    val participants: List<RoomParticipant> = emptyList(),
    val maxDevices: Int = RoomConstants.MAX_DEVICES,
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val wifiDirectPeers: List<WifiDirectPeer> = emptyList(),
    val isScanning: Boolean = false,
    val estimatedOffsetMs: Long = 0L,
    val lastRttMs: Long = 0L,
    val statusMessage: String = "Ready to host or join a Music Room",
    val errorMessage: String? = null
) {
    val isActive: Boolean
        get() = role != RoomRole.NONE
}

object RoomConstants {
    const val MAX_DEVICES = 6 // 1 Host + up to 5 Guests
    const val DEFAULT_CONTROL_PORT = 47821
    const val DEFAULT_HTTP_PORT = 47822
    const val DEFAULT_CLOCK_UDP_PORT = 47823
    const val NSD_SERVICE_TYPE = "_syvraroom._tcp."
    const val WIFI_DIRECT_GROUP_OWNER_IP = "192.168.49.1"
    const val SYNC_SCHEDULE_LEAD_MS = 350L
}
