package com.syvra.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.syvra.music.musicroom.ConnectionMode
import com.syvra.music.musicroom.DiscoveredRoom
import com.syvra.music.musicroom.MusicRoomUiState
import com.syvra.music.musicroom.RoomRole
import com.syvra.music.musicroom.WifiDirectPeer
import com.syvra.music.ui.theme.LiquidGlassCard
import com.syvra.music.ui.theme.LiquidGlassPill
import com.syvra.music.ui.theme.LocalSyvraGlass

@Composable
fun MusicRoomScreen(
    state: MusicRoomUiState,
    hasWifiPermissions: Boolean,
    onRequestWifiPermissions: () -> Unit,
    onSelectMode: (ConnectionMode) -> Unit,
    onHostRoom: (String) -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onJoinDiscovered: (DiscoveredRoom) -> Unit,
    onJoinManual: (ip: String, code: String) -> Unit,
    onConnectPeer: (WifiDirectPeer, code: String) -> Unit,
    onLeaveRoom: () -> Unit,
    contentBottomPadding: Dp
) {
    val glass = LocalSyvraGlass.current
    var roomNameInput by remember { mutableStateOf("MUSE Party") }
    var manualIp by remember { mutableStateOf("") }
    var manualCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = contentBottomPadding)
    ) {
        item {
            Column {
                Text(
                    text = "Wi-Fi Music Room",
                    style = MaterialTheme.typography.headlineLarge,
                    color = glass.textPrimary
                )
                Text(
                    text = "Sync one offline song across up to ${state.maxDevices} devices",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.textSecondary
                )
            }
        }

        if (!hasWifiPermissions) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, elevated = true) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Nearby Wi-Fi Permission Needed",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = "Required only if you want to create or join a local Wi-Fi / Wi-Fi Direct Music Room.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        LiquidGlassPill(selected = true, onClick = onRequestWifiPermissions) {
                            Text(
                                text = "Allow Nearby Wi-Fi",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accent,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.errorMessage != null) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.danger,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (state.isActive) {
            // Active Room Status Card
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    elevated = true
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = glass.accent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.roomName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.textPrimary
                                )
                            }
                            Text(
                                text = if (state.role == RoomRole.HOST) "HOST" else "GUEST",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accent
                            )
                        }
                        Text(
                            text = "Room Code: ${state.roomCode}   •   Host IP: ${state.hostIp}",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        if (state.role == RoomRole.HOST) {
                            Text(
                                text = "Tip: Play any offline song from your Library tab—it streams automatically to all connected guests.",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LiquidGlassPill(selected = false, onClick = onLeaveRoom) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ExitToApp,
                                    contentDescription = null,
                                    tint = glass.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.role == RoomRole.HOST) "End Room" else "Leave Room",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.danger
                                )
                            }
                        }
                    }
                }
            }

            // Connected Devices List (up to 6)
            item {
                Text(
                    text = "Connected Devices (${state.participants.size}/${state.maxDevices})",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
            }
            items(state.participants, key = { it.id }) { member ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = null,
                                tint = if (member.isHost) glass.accent else glass.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                        }
                        Text(
                            text = if (member.isHost) "Host" else "Synced",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (member.isHost) glass.accent else glass.textSecondary
                        )
                    }
                }
            }
        } else {
            // Mode Switcher (Same Wi-Fi/Hotspot vs Wi-Fi Direct)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ConnectionMode.entries.forEach { mode ->
                        val selected = state.connectionMode == mode
                        LiquidGlassPill(
                            selected = selected,
                            onClick = { onSelectMode(mode) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (mode == ConnectionMode.WIFI_LAN) Icons.Rounded.Wifi else Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = if (selected) glass.accent else glass.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) glass.accent else glass.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Host Card
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, elevated = true) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Create a Room (Host)",
                            style = MaterialTheme.typography.titleLarge,
                            color = glass.textPrimary
                        )
                        Text(
                            text = "Host plays offline songs from this phone and streams them automatically to up to 5 guests.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                        OutlinedTextField(
                            value = roomNameInput,
                            onValueChange = { if (it.length <= 24) roomNameInput = it },
                            label = { Text("Room name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LiquidGlassPill(
                            selected = true,
                            onClick = { onHostRoom(roomNameInput) }
                        ) {
                            Text(
                                text = "Start Hosting (${state.connectionMode.label})",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accent,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Join Card
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Join a Room (Guest)",
                                style = MaterialTheme.typography.titleLarge,
                                color = glass.textPrimary
                            )
                            LiquidGlassPill(
                                selected = state.isScanning,
                                onClick = { if (state.isScanning) onStopScan() else onStartScan() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radar,
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (state.isScanning) "Stop" else "Scan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accent
                                    )
                                }
                            }
                        }

                        if (state.connectionMode == ConnectionMode.WIFI_LAN && state.discoveredRooms.isNotEmpty()) {
                            state.discoveredRooms.forEach { room ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 14.dp,
                                    onClick = { onJoinDiscovered(room) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                                            Text("Code ${room.roomCode} • ${room.hostIp}", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                                        }
                                        Text("Join", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                                    }
                                }
                            }
                        }

                        if (state.connectionMode == ConnectionMode.WIFI_DIRECT && state.wifiDirectPeers.isNotEmpty()) {
                            state.wifiDirectPeers.forEach { peer ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 14.dp,
                                    onClick = { onConnectPeer(peer, manualCode) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(peer.deviceName, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
                                            Text("Wi-Fi Direct Peer", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                                        }
                                        Text("Connect", style = MaterialTheme.typography.labelMedium, color = glass.accent)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = manualIp,
                            onValueChange = { manualIp = it },
                            label = { Text("Host IP (e.g., 192.168.43.1)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = manualCode,
                            onValueChange = { if (it.length <= 4) manualCode = it.filter { ch -> ch.isDigit() } },
                            label = { Text("4-digit Room Code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LiquidGlassPill(
                            selected = true,
                            onClick = { onJoinManual(manualIp, manualCode) }
                        ) {
                            Text(
                                text = "Join by IP & Code",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accent,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
