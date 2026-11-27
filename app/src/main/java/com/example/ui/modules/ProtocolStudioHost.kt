package com.example.ui.modules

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModal
import com.example.model.ActiveModule
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel

private enum class StudioEngineTab(
    val label: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color
) {
    V2RAY("V2Ray / Xray", "VLESS/VMess/Trojan", Icons.Default.Hub, OmniCyan),
    SSH_RESPITE("SSH / Respite", "HTTP-Injector", Icons.Default.Terminal, OmniAmber),
    SOFTETHER("SoftEther", "8 Protocols", Icons.Default.Security, OmniGold),
    SHADOWSOCKS("Shadowsocks", "AEAD-2022", Icons.Default.VpnKey, OmniGold),
    DNSTT("DNSTT", "SlowDNS", Icons.Default.Dns, OmniCyan),
    HYSTERIA2("Hysteria 2", "QUIC Brutal", Icons.Default.Speed, OmniAmber),
    OVPN_WG_UDP("OVPN / WG / UDP", "Classic + Kernel", Icons.Default.Tune, OmniEmerald)
}

private fun initialEngineForProtocol(protocol: TunnelProtocol): StudioEngineTab = when (protocol) {
    TunnelProtocol.VLESS, TunnelProtocol.VMESS, TunnelProtocol.TROJAN -> StudioEngineTab.V2RAY
    TunnelProtocol.SSH, TunnelProtocol.DIRECT -> StudioEngineTab.SSH_RESPITE
    TunnelProtocol.SOFTETHER -> StudioEngineTab.SOFTETHER
    TunnelProtocol.SHADOWSOCKS -> StudioEngineTab.SHADOWSOCKS
    TunnelProtocol.DNSTT -> StudioEngineTab.DNSTT
    TunnelProtocol.HYSTERIA2 -> StudioEngineTab.HYSTERIA2
    TunnelProtocol.OPENVPN, TunnelProtocol.WIREGUARD, TunnelProtocol.IKEV2, TunnelProtocol.UDP_CUSTOM -> StudioEngineTab.OVPN_WG_UDP
}

@Composable
fun ProtocolStudioHost(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    var topTabIndex by remember { mutableIntStateOf(0) } // 0 = Protocol Studio, 1 = Payload Generator
    var selectedEngine by remember { mutableStateOf(initialEngineForProtocol(state.activeProtocol)) }
    var exportPreview by remember { mutableStateOf<ExportPreviewRequest?>(null) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.navigationBarsPadding() else Modifier)
    ) {
        if (!embedded) {
            ModuleHeaderBar(
                title = "Protocol Studio & Payload Compiler",
                subtitle = "Active: ${state.activeProtocol.displayName} • 7 Multi-Protocol Engines",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }

        // Confirmed 2-Tab Organization: Protocol Studio | Payload Generator
        TabRow(
            selectedTabIndex = topTabIndex,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = topTabIndex == 0,
                onClick = { topTabIndex = 0 },
                modifier = Modifier.testTag("studio_tab_protocols"),
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Protocol Studio", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
            Tab(
                selected = topTabIndex == 1,
                onClick = { topTabIndex = 1 },
                modifier = Modifier.testTag("studio_tab_payload"),
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Payload Generator", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
        }

        if (topTabIndex == 0) {
            // 7-Engine Horizontal Ribbon
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioEngineTab.entries.forEach { engine ->
                        val active = engine == selectedEngine
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) engine.accent.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) engine.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedEngine = engine }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("engine_tab_${engine.name.lowercase()}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = engine.icon,
                                    contentDescription = null,
                                    tint = if (active) engine.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = engine.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) engine.accent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = engine.badge,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (topTabIndex == 0) {
                // Quick Tunnel Matrix / Preset bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.openModal(ActiveModal.TunnelTypeMatrix) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_open_matrix_btn")
                    ) { Text("Tunnel Matrix", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { viewModel.openModal(ActiveModal.TweakPresetPicker) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_open_presets_btn")
                    ) { Text("Tweak Presets", fontSize = 11.sp) }
                }

                when (selectedEngine) {
                    StudioEngineTab.V2RAY -> V2RayEnginePanel(
                        state = state,
                        viewModel = viewModel,
                        onShowExportPreview = { exportPreview = it }
                    )
                    StudioEngineTab.SSH_RESPITE -> SshRespiteEnginePanel(
                        state = state,
                        viewModel = viewModel
                    )
                    StudioEngineTab.SOFTETHER -> SoftEtherEnginePanel(
                        state = state,
                        viewModel = viewModel
                    )
                    StudioEngineTab.SHADOWSOCKS -> ShadowsocksEnginePanel(
                        state = state,
                        viewModel = viewModel
                    )
                    StudioEngineTab.DNSTT -> DnsttEnginePanel(
                        state = state,
                        viewModel = viewModel
                    )
                    StudioEngineTab.HYSTERIA2 -> Hysteria2EnginePanel(
                        state = state,
                        viewModel = viewModel
                    )
                    StudioEngineTab.OVPN_WG_UDP -> OpenVpnWireGuardUdpPanel(
                        state = state,
                        viewModel = viewModel,
                        onShowExportPreview = { exportPreview = it }
                    )
                }
            } else {
                PayloadGeneratorView(state = state, viewModel = viewModel)
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    exportPreview?.let { req ->
        ConfigExportPreviewDialog(
            request = req,
            onCopy = { text ->
                clipboard.setText(AnnotatedString(text))
                viewModel.notifyMessage("Copied ${req.filename} to clipboard")
            },
            onSaveToVault = {
                viewModel.saveExportedConfigToVault(
                    name = req.filename,
                    format = req.format,
                    rawContent = req.content,
                    protocol = req.protocol,
                    note = req.note
                )
            },
            onDismiss = { exportPreview = null }
        )
    }
}
