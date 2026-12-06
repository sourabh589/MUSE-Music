package com.syvra.music.musicroom

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Looper

/**
 * Manages Android Wi-Fi Direct (P2P) group creation for Hosts and peer discovery/connection
 * for Guests when no shared Wi-Fi router or hotspot is available.
 */
class WifiDirectManager(private val context: Context) {

    private val p2pManager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null
    private var receiverRegistered: Boolean = false

    private var onPeersUpdated: ((List<WifiDirectPeer>) -> Unit)? = null
    private var onGroupOwnerReady: ((hostIp: String, isGroupOwner: Boolean) -> Unit)? = null
    private var onStatus: ((String) -> Unit)? = null

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val mgr = p2pManager ?: return
            val ch = channel ?: return
            when (intent?.action) {
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    try {
                        mgr.requestPeers(ch) { peerList ->
                            val peers = peerList.deviceList.map { device ->
                                WifiDirectPeer(
                                    deviceName = device.deviceName.ifBlank { "Android Device" },
                                    deviceAddress = device.deviceAddress,
                                    status = device.status
                                )
                            }
                            onPeersUpdated?.invoke(peers)
                        }
                    } catch (_: SecurityException) {
                        onStatus?.invoke("Nearby Wi-Fi permission required for Wi-Fi Direct.")
                    }
                }
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    mgr.requestConnectionInfo(ch) { info ->
                        if (info != null && info.groupFormed) {
                            val ip = info.groupOwnerAddress?.hostAddress
                                ?: RoomConstants.WIFI_DIRECT_GROUP_OWNER_IP
                            onGroupOwnerReady?.invoke(ip, info.isGroupOwner)
                        }
                    }
                }
            }
        }
    }

    fun initialize(
        onPeers: (List<WifiDirectPeer>) -> Unit,
        onConnected: (hostIp: String, isGroupOwner: Boolean) -> Unit,
        onStatusMessage: (String) -> Unit
    ) {
        onPeersUpdated = onPeers
        onGroupOwnerReady = onConnected
        onStatus = onStatusMessage

        val mgr = p2pManager ?: run {
            onStatusMessage("Wi-Fi Direct is not supported on this device.")
            return
        }
        if (channel == null) {
            channel = mgr.initialize(context, Looper.getMainLooper(), null)
        }
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
            receiverRegistered = true
        }
    }

    @SuppressLint("MissingPermission")
    fun createHostGroup(onResult: (Boolean, String) -> Unit) {
        val mgr = p2pManager
        val ch = channel
        if (mgr == null || ch == null) {
            onResult(false, "Wi-Fi Direct unavailable")
            return
        }
        try {
            mgr.createGroup(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    onResult(true, "Wi-Fi Direct group active (${RoomConstants.WIFI_DIRECT_GROUP_OWNER_IP})")
                }
                override fun onFailure(reason: Int) {
                    onResult(false, "Wi-Fi Direct group error (code $reason). Ensure Wi-Fi is on.")
                }
            })
        } catch (_: SecurityException) {
            onResult(false, "Nearby Wi-Fi permission required.")
        }
    }

    @SuppressLint("MissingPermission")
    fun discoverPeers(onResult: (Boolean, String) -> Unit) {
        val mgr = p2pManager
        val ch = channel
        if (mgr == null || ch == null) {
            onResult(false, "Wi-Fi Direct unavailable")
            return
        }
        try {
            mgr.discoverPeers(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    onResult(true, "Scanning for Wi-Fi Direct devices...")
                }
                override fun onFailure(reason: Int) {
                    onResult(false, "Peer scan failed (code $reason). Check Wi-Fi & location settings.")
                }
            })
        } catch (_: SecurityException) {
            onResult(false, "Nearby Wi-Fi permission required.")
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(deviceAddress: String, onResult: (Boolean, String) -> Unit) {
        val mgr = p2pManager
        val ch = channel
        if (mgr == null || ch == null) {
            onResult(false, "Wi-Fi Direct unavailable")
            return
        }
        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
            wps.setup = WpsInfo.PBC
            groupOwnerIntent = 0 // Prefer Guest role so Host stays Group Owner
        }
        try {
            mgr.connect(ch, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    onResult(true, "Connecting via Wi-Fi Direct...")
                }
                override fun onFailure(reason: Int) {
                    onResult(false, "Could not connect to peer (code $reason)")
                }
            })
        } catch (_: SecurityException) {
            onResult(false, "Nearby Wi-Fi permission required.")
        }
    }

    fun release() {
        val mgr = p2pManager
        val ch = channel
        if (mgr != null && ch != null) {
            try {
                mgr.removeGroup(ch, null)
            } catch (_: Exception) {
            }
        }
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
    }
}
