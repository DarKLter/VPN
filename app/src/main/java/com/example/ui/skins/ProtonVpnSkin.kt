package com.example.ui.skins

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ConnectionState
import com.example.model.NetShieldLevel
import com.example.model.SecureCoreHub
import com.example.model.VpnAppState
import com.example.ui.components.BandwidthSparklineCanvas
import com.example.ui.components.WorldMapCanvas
import com.example.ui.components.WorldMapTheme
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.modules.ServersDirectoryView
import com.example.ui.modules.SettingsWorkspaceView
import com.example.ui.modules.ToolsHubView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniGold
import com.example.ui.theme.ProtonPalette
import com.example.viewmodel.VpnViewModel

@Composable
fun ProtonVpnSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) ProtonPalette.Obsidian else ProtonPalette.LightCanvas
    val cardColor = if (isDark) ProtonPalette.SurfaceCard else ProtonPalette.LightCard
    val textPrimary = if (isDark) Color.White else Color(0xFF1A142E)
    val textMuted = if (isDark) ProtonPalette.Muted else Color(0xFF5A5278)

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val bottomTabs = listOf("Home", "Countries", "Profiles", "Tools", "Settings")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Slim Proton Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDark) Color(0xFF191528) else Color(0xFFE7E0FA))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Nebula Core",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (state.settings.vpnAcceleratorEnabled) {
                Text(
                    text = "+400% ACCEL",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProtonPalette.CyberMint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ProtonPalette.CyberMint.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedBottomTab) {
                0 -> ProtonHomeTab(state, viewModel, cardColor, textPrimary, textMuted, isDark)
                1 -> ServersDirectoryView(state, viewModel, embedded = true)
                2 -> ProtonProfilesTab(state, viewModel, cardColor, textPrimary, textMuted)
                3 -> ToolsHubView(state, viewModel, embedded = true)
                4 -> SettingsWorkspaceView(state, viewModel, embedded = true)
            }
        }

        NavigationBar(
            containerColor = if (isDark) Color(0xFF181426) else Color.White,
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
                            color = if (selectedBottomTab == idx) ProtonPalette.RoyalViolet else textMuted,
                            maxLines = 1
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun ProtonHomeTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    isDark: Boolean
) {
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING
    val server = state.activeServer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // === TOP CANVAS (~46% HEIGHT): INTERACTIVE PROTON WORLD MAP ===
        WorldMapCanvas(
            servers = state.servers,
            activeServer = state.activeServer,
            originServer = state.originServer,
            connectionState = state.connectionState,
            secureCoreEnabled = state.settings.secureCoreEnabled,
            secureCoreHub = state.settings.secureCoreHub,
            theme = WorldMapTheme.PROTON,
            isDark = isDark,
            onConnectServer = { node -> viewModel.connectToServer(node.id) },
            userOrigin = state.smartConnect.origin,
            smartConnectState = state.smartConnect,
            onSmartConnect = { viewModel.runSmartConnect() },
            onProbeServer = { node -> viewModel.probeSingleServerOnMap(node.id) },
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )

        // === FLOATING QUICK-ACTION CARD (OVERLAPPING LOWER EDGE OF MAP) ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-18).dp)
                .padding(horizontal = 12.dp)
                .border(1.dp, ProtonPalette.BorderViolet, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = cardColor,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(server?.flag ?: "🌐", fontSize = 26.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = server?.name ?: "Select Server",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = textPrimary
                        )
                        Text(
                            text = "IP: ${state.maskedIp}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (isConnected) ProtonPalette.CyberMint else textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatDuration(state.sessionDurationSec),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isConnected) ProtonPalette.CyberMint else textMuted
                    )
                }

                // Load % Progress Bar + Live Speed
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Load ${server?.loadPercent ?: 0}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = textMuted
                    )
                    Spacer(Modifier.width(8.dp))
                    LinearProgressIndicator(
                        progress = { (server?.loadPercent ?: 0) / 100f },
                        color = ProtonPalette.CyberMint,
                        trackColor = ProtonPalette.RoyalViolet.copy(alpha = 0.22f),
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "↓${formatSpeed(state.downloadKbps)} ↑${formatSpeed(state.uploadKbps)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = ProtonPalette.CyberMint
                    )
                }

                // Real-Time Dual-Color Sparkline
                BandwidthSparklineCanvas(
                    samples = state.bandwidthHistory,
                    downloadColor = ProtonPalette.CyberMint,
                    uploadColor = ProtonPalette.RoyalViolet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )

                // Full-Width Violet Quick Connect / Disconnect Pill
                Button(
                    onClick = { viewModel.toggleConnection() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("proton_quick_connect_btn"),
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isConnected -> OmniCrimson
                            isConnecting -> OmniGold
                            else -> ProtonPalette.RoyalViolet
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

                // === FAST PROTECTION CONTROLS ROW (4 INTERACTIVE CARDS) ===
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProtonControlTile(
                        title = "NetShield",
                        status = when (state.settings.netShieldLevel) {
                            NetShieldLevel.OFF -> "Off"
                            NetShieldLevel.MALWARE_ONLY -> "Malware (${state.blockedMalwareCount})"
                            NetShieldLevel.FULL_BLOCK -> "Full (${state.blockedTrackersCount})"
                        },
                        active = state.settings.netShieldLevel != NetShieldLevel.OFF,
                        icon = Icons.Default.Shield,
                        textPrimary = textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("proton_netshield_tile"),
                        onClick = { viewModel.cycleNetShieldLevel() }
                    )
                    ProtonControlTile(
                        title = "Secure Core",
                        status = if (state.settings.secureCoreEnabled) {
                            "${state.settings.secureCoreHub.flag} ${state.settings.secureCoreHub.code} Multi-Hop"
                        } else {
                            "Off"
                        },
                        active = state.settings.secureCoreEnabled,
                        icon = Icons.Default.Security,
                        textPrimary = textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("proton_secure_core_tile"),
                        onClick = { viewModel.toggleSecureCore() }
                    )
                }

                // Tappable Secure Core Hub Selector (CH / IS / SE) — Confirmed User Choice!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RELAY HUB:",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = textMuted
                    )
                    SecureCoreHub.entries.forEach { hub ->
                        val selected = state.settings.secureCoreEnabled && state.settings.secureCoreHub == hub
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) ProtonPalette.RoyalViolet else ProtonPalette.RoyalViolet.copy(alpha = 0.14f)
                                )
                                .clickable { viewModel.selectSecureCoreHub(hub) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("proton_hub_${hub.code.lowercase()}")
                        ) {
                            Text(
                                text = "${hub.flag} ${hub.code}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else textPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProtonControlTile(
                        title = "Kill Switch",
                        status = if (state.settings.killSwitch) "Strict Lock" else "Off",
                        active = state.settings.killSwitch,
                        icon = Icons.Default.Lock,
                        textPrimary = textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("proton_killswitch_tile"),
                        onClick = { viewModel.updateSettings { it.copy(killSwitch = !it.killSwitch) } }
                    )
                    ProtonControlTile(
                        title = "VPN Accelerator",
                        status = if (state.settings.vpnAcceleratorEnabled) "+400% Boost" else "Standard",
                        active = state.settings.vpnAcceleratorEnabled,
                        icon = Icons.Default.Bolt,
                        textPrimary = textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("proton_accelerator_tile"),
                        onClick = { viewModel.toggleVpnAccelerator() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtonControlTile(
    title: String,
    status: String,
    active: Boolean,
    icon: ImageVector,
    textPrimary: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = if (active) ProtonPalette.CyberMint else ProtonPalette.Muted
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) ProtonPalette.RoyalViolet.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
            .border(1.dp, accent.copy(alpha = if (active) 0.55f else 0.2f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textPrimary, maxLines = 1)
            Text(status, fontSize = 10.sp, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ProtonProfilesTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color
) {
    var profileName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Custom Profiles (1-Tap Activate)", style = MaterialTheme.typography.titleLarge, color = textPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = profileName,
                onValueChange = { profileName = it },
                placeholder = { Text("Save current combo as profile...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    viewModel.createQuickProfile(profileName)
                    profileName = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = ProtonPalette.RoyalViolet)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.profiles, key = { it.id }) { prof ->
                val srv = state.servers.find { it.id == prof.serverId }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, ProtonPalette.BorderViolet, RoundedCornerShape(14.dp))
                        .clickable { viewModel.applyProfile(prof, connectNow = true) },
                    color = cardColor
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(srv?.flag ?: "🌐", fontSize = 22.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prof.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textPrimary)
                            Text(
                                "${srv?.name ?: prof.serverId} • ${prof.protocol.shortTag} • DNS ${prof.dnsPreset}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = textMuted
                            )
                        }
                        Icon(Icons.Default.PlayArrow, contentDescription = "Activate Profile", tint = ProtonPalette.CyberMint)
                    }
                }
            }
        }
    }
}
