package com.example.ui.skins

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModule
import com.example.model.ConnectionState
import com.example.model.NordSpecialty
import com.example.model.SecureCoreHub
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.components.WorldMapCanvas
import com.example.ui.components.WorldMapTheme
import com.example.ui.components.formatDuration
import com.example.ui.modules.ToolsHubView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NordPalette
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel

@Composable
fun NordVpnSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) NordPalette.MidnightNavy else NordPalette.LightCanvas
    val sheetColor = if (isDark) NordPalette.SheetSurface else NordPalette.LightSheet
    val textPrimary = if (isDark) Color.White else Color(0xFF0A1026)
    val textMuted = if (isDark) NordPalette.Muted else Color(0xFF475569)

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val bottomTabs = listOf("Connect", "Threat", "Meshnet", "Tools", "Profile")
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // === TOP BAR: LIVE SEARCH + PROFILE AVATAR & NOTIFICATION BELL ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDark) Color(0xFF0E1633) else Color.White)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search countries, cities, VPN Gate, custom...",
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = NordPalette.ArcticBlue, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = textPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NordPalette.ArcticBlue,
                    unfocusedBorderColor = NordPalette.BorderBlue
                ),
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("nord_search_input")
            )
            IconButton(onClick = { viewModel.navigateModule(ActiveModule.SPEED_AND_LOGS) }) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = "Log Tabs",
                    tint = if (state.connectionState == ConnectionState.CONNECTED) NordPalette.ConnectedEmerald else textMuted
                )
            }
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = "Profile Menu",
                    tint = NordPalette.ArcticBlue
                )
            }
        }

        // === TAB HOST ===
        Box(modifier = Modifier.weight(1f)) {
            when (selectedBottomTab) {
                0 -> NordConnectTab(
                    state = state,
                    viewModel = viewModel,
                    searchQuery = searchQuery,
                    sheetColor = sheetColor,
                    textPrimary = textPrimary,
                    textMuted = textMuted,
                    isDark = isDark
                )
                1 -> NordThreatProtectionTab(state, viewModel, sheetColor, textPrimary, textMuted)
                2 -> NordMeshnetTab(state, viewModel, sheetColor, textPrimary, textMuted)
                3 -> ToolsHubView(state, viewModel, embedded = true)
                4 -> NordProfileSettingsTab(state, viewModel, sheetColor, textPrimary, textMuted)
            }
        }

        // === BOTTOM 5-TAB BAR ===
        NavigationBar(
            containerColor = if (isDark) Color(0xFF0C132D) else Color.White,
            modifier = Modifier.navigationBarsPadding()
        ) {
            bottomTabs.forEachIndexed { idx, label ->
                NavigationBarItem(
                    selected = selectedBottomTab == idx,
                    onClick = { selectedBottomTab = idx },
                    icon = {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (selectedBottomTab == idx) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedBottomTab == idx) NordPalette.ArcticBlue else textMuted,
                            maxLines = 1
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun NordConnectTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    searchQuery: String,
    sheetColor: Color,
    textPrimary: Color,
    textMuted: Color,
    isDark: Boolean
) {
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING

    val filteredServers = remember(state.servers, searchQuery) {
        if (searchQuery.isBlank()) {
            state.servers
        } else {
            state.servers.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.country.contains(searchQuery, ignoreCase = true) ||
                    it.city.contains(searchQuery, ignoreCase = true) ||
                    it.category.label.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // === NORD WORLD MAP ===
        WorldMapCanvas(
            servers = filteredServers,
            activeServer = state.activeServer,
            originServer = state.originServer,
            connectionState = state.connectionState,
            secureCoreEnabled = state.settings.secureCoreEnabled,
            secureCoreHub = state.settings.secureCoreHub,
            theme = WorldMapTheme.NORD,
            isDark = isDark,
            onConnectServer = { node -> viewModel.connectToServer(node.id) },
            userOrigin = state.smartConnect.origin,
            smartConnectState = state.smartConnect,
            onSmartConnect = { viewModel.runSmartConnect() },
            onProbeServer = { node -> viewModel.probeSingleServerOnMap(node.id) },
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )

        // === ELEVATED SLIDE-UP SERVER SHEET ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .border(1.dp, NordPalette.BorderBlue, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = sheetColor,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isConnected) "PROTECTED • ${state.activeServer?.name}" else "NOT PROTECTED",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isConnected) NordPalette.ConnectedEmerald else textMuted
                        )
                        Text(
                            text = "IP: ${state.maskedIp}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatDuration(state.sessionDurationSec),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isConnected) NordPalette.ConnectedEmerald else textMuted
                    )
                }

                Button(
                    onClick = { viewModel.toggleConnection() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("nord_quick_connect_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isConnected -> OmniCrimson
                            isConnecting -> OmniGold
                            else -> NordPalette.ArcticBlue
                        }
                    )
                ) {
                    Text(
                        text = when {
                            isConnected -> "Disconnect"
                            isConnecting -> "Connecting..."
                            else -> "Quick Connect"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                // Recent Connections Horizontal Chips
                Column {
                    Text("RECENT CONNECTIONS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.recentServerIds.mapNotNull { id -> state.servers.find { it.id == id } }.forEach { srv ->
                            val isSelected = srv.id == state.selectedServerId
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (isSelected) NordPalette.ArcticBlue.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, if (isSelected) NordPalette.ArcticBlue else NordPalette.BorderBlue, RoundedCornerShape(99.dp))
                                    .clickable { viewModel.connectToServer(srv.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(srv.flag, fontSize = 14.sp)
                                Spacer(Modifier.width(5.dp))
                                Text(srv.city, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            }
                        }
                    }
                }

                // Specialty Servers Carousel
                Column {
                    Text("SPECIALTY SERVERS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NordSpecialty.entries.forEach { spec ->
                            val active = state.activeSpecialty == spec
                            Surface(
                                modifier = Modifier
                                    .width(154.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.dp,
                                        if (active) NordPalette.ConnectedEmerald else NordPalette.BorderBlue,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.selectSpecialty(spec) },
                                color = if (active) NordPalette.ArcticBlue.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = spec.label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (active) NordPalette.ConnectedEmerald else textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = spec.subtitle,
                                        fontSize = 10.sp,
                                        color = textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Double VPN Relay Hub Selector (CH / IS / SE)
                if (state.settings.secureCoreEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DOUBLE VPN HUB:", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = NordPalette.ConnectedEmerald)
                        SecureCoreHub.entries.forEach { hub ->
                            FilterChip(
                                selected = state.settings.secureCoreHub == hub,
                                onClick = { viewModel.selectSecureCoreHub(hub) },
                                label = { Text("${hub.flag} ${hub.code}", fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NordThreatProtectionTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = NordPalette.ConnectedEmerald, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text("Threat Protection Pro", style = MaterialTheme.typography.titleLarge, color = textPrimary)
        }
        Text(
            "Real-time DNS & payload filtering synced across all 8 OmniTunnel skins.",
            fontSize = 12.sp,
            color = textMuted
        )

        NordThreatCard(
            title = "Malware Blocker",
            counter = "${state.blockedMalwareCount} threats quarantined",
            checked = state.settings.threatManagerEnabled,
            cardColor = cardColor,
            textPrimary = textPrimary,
            textMuted = textMuted
        ) { viewModel.updateSettings { it.copy(threatManagerEnabled = !it.threatManagerEnabled) } }

        NordThreatCard(
            title = "Web Tracker Blocker",
            counter = "${state.blockedTrackersCount} telemetry trackers stopped",
            checked = state.settings.netShieldLevel.name != "OFF",
            cardColor = cardColor,
            textPrimary = textPrimary,
            textMuted = textMuted
        ) { viewModel.cycleNetShieldLevel() }

        NordThreatCard(
            title = "Ad Blocker",
            counter = "${state.blockedAdsCount} intrusive banners filtered",
            checked = state.settings.adBlockerEnabled,
            cardColor = cardColor,
            textPrimary = textPrimary,
            textMuted = textMuted
        ) { viewModel.updateSettings { it.copy(adBlockerEnabled = !it.adBlockerEnabled) } }

        NordThreatCard(
            title = "Malicious Link Guard",
            counter = "${state.blockedLinksCount} phishing URLs blocked",
            checked = state.settings.maliciousLinkGuardEnabled,
            cardColor = cardColor,
            textPrimary = textPrimary,
            textMuted = textMuted
        ) { viewModel.updateSettings { it.copy(maliciousLinkGuardEnabled = !it.maliciousLinkGuardEnabled) } }
    }
}

@Composable
private fun NordThreatCard(
    title: String,
    counter: String,
    checked: Boolean,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, NordPalette.BorderBlue, RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = cardColor
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textPrimary)
                Text(counter, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = NordPalette.ConnectedEmerald)
                Text(if (checked) "Active Protection" else "Paused", fontSize = 10.sp, color = textMuted)
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedTrackColor = NordPalette.ArcticBlue)
            )
        }
    }
}

@Composable
private fun NordMeshnetTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Meshnet Encrypted LAN", style = MaterialTheme.typography.titleLarge, color = textPrimary)

        // Route Traffic Through My VPS Toggle Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NordPalette.ConnectedEmerald.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = cardColor
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Route Traffic Through My VPS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = NordPalette.ConnectedEmerald
                    )
                    Text(
                        "Exit via Self-Hosted-VPS-01.omni (100.88.14.100)",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = textMuted
                    )
                }
                Switch(
                    checked = state.settings.meshnetRouteThroughVps,
                    onCheckedChange = { viewModel.toggleMeshnetRouteThroughVps() },
                    modifier = Modifier.testTag("nord_meshnet_vps_switch"),
                    colors = SwitchDefaults.colors(checkedTrackColor = NordPalette.ConnectedEmerald)
                )
            }
        }

        Text("LINKED PERSONAL DEVICES (${state.meshnetDevices.size})", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textMuted)

        state.meshnetDevices.forEach { dev ->
            val icon = when {
                dev.isVps -> Icons.Default.Dns
                dev.deviceType.contains("Phone", true) -> Icons.Default.PhoneAndroid
                dev.deviceType.contains("Laptop", true) -> Icons.Default.Laptop
                else -> Icons.Default.Computer
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NordPalette.BorderBlue, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = cardColor
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NordPalette.ArcticBlue.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = if (dev.isVps) NordPalette.ConnectedEmerald else NordPalette.ArcticBlue)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dev.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textPrimary)
                        Text(dev.deviceType, fontSize = 11.sp, color = textMuted)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            dev.meshIp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NordPalette.ArcticBlue
                        )
                        Text(
                            if (dev.online) "● ONLINE" else "○ OFFLINE",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = NordPalette.ConnectedEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NordProfileSettingsTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Nord Profile & Protocol", style = MaterialTheme.typography.titleLarge, color = textPrimary)
        Surface(shape = RoundedCornerShape(14.dp), color = cardColor, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PROTOCOL ENGINE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NordPalette.ArcticBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TunnelProtocol.WIREGUARD to "NordLynx",
                        TunnelProtocol.OPENVPN to "OpenVPN",
                        TunnelProtocol.VLESS to "Xray VLESS"
                    ).forEach { (proto, label) ->
                        FilterChip(
                            selected = state.activeProtocol == proto,
                            onClick = { viewModel.setProtocol(proto) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kill Switch", color = textPrimary, fontSize = 13.sp)
                    Switch(
                        checked = state.settings.killSwitch,
                        onCheckedChange = { viewModel.updateSettings { it.copy(killSwitch = !it.killSwitch) } }
                    )
                }
                Text("Split Tunneling: ${state.settings.splitTunnelMode.label}", fontSize = 12.sp, color = textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.syncOnlineConfigs() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = NordPalette.ArcticBlue)
                    ) { Text("Remote JSON Sync", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { viewModel.navigateModule(ActiveModule.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    ) { Text("All Settings", fontSize = 11.sp) }
                }
            }
        }
    }
}
