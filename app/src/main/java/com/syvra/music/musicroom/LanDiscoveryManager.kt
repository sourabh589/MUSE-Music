package com.syvra.music.musicroom

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo

/**
 * Broadcasts and discovers SYVRA Music Rooms over the local Wi-Fi network or hotspot
 * using Android Network Service Discovery (mDNS / NSD).
 */
class LanDiscoveryManager(context: Context) {

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    fun registerRoomService(roomName: String, roomCode: String, controlPort: Int) {
        unregisterRoomService()
        val manager = nsdManager ?: return
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = "SYVRA_${roomCode}_${roomName.take(12).replace(" ", "")}"
            serviceType = RoomConstants.NSD_SERVICE_TYPE
            port = controlPort
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        try {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
            registrationListener = null
        }
    }

    fun unregisterRoomService() {
        val manager = nsdManager ?: return
        val listener = registrationListener ?: return
        registrationListener = null
        try {
            manager.unregisterService(listener)
        } catch (_: Exception) {
        }
    }

    fun startDiscovery(
        onRoomFound: (DiscoveredRoom) -> Unit,
        onRoomLost: (String) -> Unit
    ) {
        stopDiscovery()
        val manager = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceName.startsWith("SYVRA_")) return
                try {
                    @Suppress("DEPRECATION")
                    manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val hostIp = resolved.host?.hostAddress ?: return
                            val parts = resolved.serviceName.split("_")
                            val code = parts.getOrNull(1) ?: "0000"
                            val name = parts.drop(2).joinToString(" ").ifBlank { "SYVRA Room" }
                            onRoomFound(
                                DiscoveredRoom(
                                    roomName = name,
                                    roomCode = code,
                                    hostIp = hostIp,
                                    controlPort = resolved.port,
                                    mode = ConnectionMode.WIFI_LAN
                                )
                            )
                        }
                    })
                } catch (_: Exception) {
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                val code = serviceInfo.serviceName.split("_").getOrNull(1) ?: return
                onRoomLost(code)
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = stopDiscovery()
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }

        discoveryListener = listener
        try {
            manager.discoverServices(RoomConstants.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
            discoveryListener = null
        }
    }

    fun stopDiscovery() {
        val manager = nsdManager ?: return
        val listener = discoveryListener ?: return
        discoveryListener = null
        try {
            manager.stopServiceDiscovery(listener)
        } catch (_: Exception) {
        }
    }
}
