package com.remotepad.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.SavedHost
import com.remotepad.core.network.ConnectionPhase
import com.remotepad.core.network.ConnectionStatus
import com.remotepad.core.network.DiscoveredHost
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton
import com.remotepad.ui.components.RpStatusPill

@Composable
fun HomeScreen(
    status: ConnectionStatus,
    discoveredHosts: List<DiscoveredHost>,
    recentHosts: List<SavedHost>,
    isScanning: Boolean,
    activeLayout: Layout,
    onScanWifi: () -> Unit,
    onSelectWifiHost: (name: String, ip: String, tcpPort: Int) -> Unit,
    onOpenManualConnect: () -> Unit,
    onOpenUsbConnect: () -> Unit,
    onOpenPlay: () -> Unit,
    onOpenLayouts: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.Bg)
            .padding(RemotePadSpace.Space4)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("RemotePad", color = RemotePadColors.Text, fontSize = RemotePadType.XlSize, fontWeight = FontWeight.Bold)
                Text("Active layout: ${activeLayout.name}", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
            }
            RpStatusPill(status)
        }

        Spacer(Modifier.height(RemotePadSpace.Space3))

        if (status.phase == ConnectionPhase.CONNECTED) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(RemotePadRadius.Md))
                    .background(RemotePadColors.SurfaceElevated)
                    .border(1.dp, RemotePadColors.Success, RoundedCornerShape(RemotePadRadius.Md))
                    .padding(RemotePadSpace.Space3)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Connected to ${status.hostName}", color = RemotePadColors.Success, fontWeight = FontWeight.SemiBold)
                        Text("Player ${status.playerSlot} · ${status.hostIp}", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize, fontFamily = FontFamily.Monospace)
                    }
                    RpPrimaryButton("Resume Play", onClick = onOpenPlay)
                }
            }
            Spacer(Modifier.height(RemotePadSpace.Space3))
        }

        if (status.phase == ConnectionPhase.ERROR && !status.errorMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(RemotePadRadius.Md))
                    .background(RemotePadColors.SurfaceElevated)
                    .border(1.dp, RemotePadColors.Danger, RoundedCornerShape(RemotePadRadius.Md))
                    .padding(RemotePadSpace.Space3)
            ) {
                Text(status.errorMessage, color = RemotePadColors.Danger, fontSize = RemotePadType.SmSize)
            }
            Spacer(Modifier.height(RemotePadSpace.Space3))
        }

        // Wi-Fi / USB Transport Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = RemotePadColors.Surface,
            contentColor = RemotePadColors.Accent
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Wi-Fi LAN") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("USB Wired") })
        }

        Spacer(Modifier.height(RemotePadSpace.Space3))

        if (selectedTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
            ) {
                RpPrimaryButton(
                    text = if (isScanning) "Scanning..." else "Scan Wi-Fi",
                    onClick = onScanWifi,
                    enabled = !isScanning,
                    modifier = Modifier.weight(1f)
                )
                RpSecondaryButton(
                    text = "QR / Manual IP",
                    onClick = onOpenManualConnect,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(RemotePadSpace.Space3))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
            ) {
                if (isScanning && discoveredHosts.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(RemotePadSpace.Space4),
                            horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = RemotePadColors.Accent, modifier = Modifier.height(20.dp))
                            Text("Searching local Wi-Fi for RemotePad Windows hosts...", color = RemotePadColors.TextMuted)
                        }
                    }
                } else if (discoveredHosts.isEmpty() && recentHosts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(RemotePadRadius.Md))
                                .background(RemotePadColors.Surface)
                                .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Md))
                                .padding(RemotePadSpace.Space4)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)) {
                                Text("No Windows PCs found on Wi-Fi yet", color = RemotePadColors.Text, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Start RemotePad PC Receiver on your Windows PC on the same Wi-Fi network, or tap QR / Manual IP.",
                                    color = RemotePadColors.TextMuted,
                                    fontSize = RemotePadType.SmSize
                                )
                            }
                        }
                    }
                }

                items(discoveredHosts, key = { it.hostId }) { host ->
                    HostCard(
                        name = host.name,
                        subtitle = "${host.ip}:${host.tcpPort} · ${host.freeSlots}/4 slots free",
                        badge = "ONLINE",
                        onClick = { onSelectWifiHost(host.name, host.ip, host.tcpPort) }
                    )
                }

                if (recentHosts.isNotEmpty()) {
                    item {
                        Text("Recent PCs", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize, modifier = Modifier.padding(top = RemotePadSpace.Space2))
                    }
                    items(recentHosts, key = { it.id }) { host ->
                        HostCard(
                            name = host.name,
                            subtitle = "${host.lanIp}:${host.tcpPort}",
                            badge = "RECENT",
                            onClick = { onSelectWifiHost(host.name, host.lanIp, host.tcpPort) }
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(RemotePadRadius.Lg))
                    .background(RemotePadColors.Surface)
                    .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Lg))
                    .padding(RemotePadSpace.Space4)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3)) {
                    Text("USB Wired Play (ADB Reverse)", color = RemotePadColors.Text, fontSize = RemotePadType.LgSize, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Connect your Android phone to Windows with a data USB cable and enable USB debugging. RemotePad Receiver automatically forwards port 47901.",
                        color = RemotePadColors.TextMuted,
                        fontSize = RemotePadType.SmSize
                    )
                    RpPrimaryButton("Open USB Setup & Connect", onClick = onOpenUsbConnect, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Spacer(Modifier.height(RemotePadSpace.Space3))

        // Bottom Navigation Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
        ) {
            RpSecondaryButton("Layouts (S07)", onClick = onOpenLayouts, modifier = Modifier.weight(1f))
            RpSecondaryButton("Settings (S10)", onClick = onOpenSettings, modifier = Modifier.weight(1f))
            RpPrimaryButton("Preview Pad", onClick = onOpenPlay, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun HostCard(name: String, subtitle: String, badge: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RemotePadRadius.Md))
            .background(RemotePadColors.Surface)
            .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Md))
            .clickable(onClick = onClick)
            .padding(RemotePadSpace.Space4),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, color = RemotePadColors.Text, fontWeight = FontWeight.SemiBold, fontSize = RemotePadType.BaseSize)
            Text(subtitle, color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize, fontFamily = FontFamily.Monospace)
        }
        Text(badge, color = RemotePadColors.Accent, fontSize = RemotePadType.XsSize, fontWeight = FontWeight.Bold)
    }
}
