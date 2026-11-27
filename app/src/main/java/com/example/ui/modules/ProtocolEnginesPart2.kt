package com.example.ui.modules

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConfigFormat
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.UriParser
import com.example.viewmodel.VpnViewModel
import kotlin.math.roundToInt

// === ENGINE D: SHADOWSOCKS / AEAD-2022 ===

@Composable
fun ShadowsocksEnginePanel(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val cfg = state.protocolConfigs.shadowsocks
    val clipboard = LocalClipboardManager.current
    var pasteSs by remember { mutableStateOf("") }
    val generatedUri = remember(cfg) { UriParser.buildShadowsocksUri(cfg) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioSectionCard(title = "Paste SIP002 ss:// URI", accent = OmniCyan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioTextField(
                    label = "ss:// Share URI",
                    value = pasteSs,
                    onValueChange = { pasteSs = it },
                    placeholder = "ss://base64@host:8388#tag",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        UriParser.parseShadowsocksUri(pasteSs, cfg)
                            .onSuccess { parsed ->
                                viewModel.updateProtocolConfigs { it.copy(shadowsocks = parsed) }
                                viewModel.notifyMessage("Parsed Shadowsocks URI (${parsed.server}:${parsed.port})")
                                pasteSs = ""
                            }
                            .onFailure { err ->
                                viewModel.notifyMessage(err.message ?: "Invalid ss:// URI")
                            }
                    },
                    modifier = Modifier.testTag("parse_ss_uri_btn")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Parse", fontSize = 11.sp)
                }
            }
        }

        StudioSectionCard(title = "Shadowsocks & AEAD-2022 Cipher Engine", accent = OmniGold) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTextField(
                    label = "Server Host",
                    value = cfg.server,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(shadowsocks = cfg.copy(server = v)) } },
                    modifier = Modifier.weight(2f)
                )
                StudioTextField(
                    label = "Port",
                    value = cfg.port,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(shadowsocks = cfg.copy(port = v)) } },
                    modifier = Modifier.weight(1f)
                )
            }
            StudioChipRow(
                label = "Cipher Method",
                options = listOf(
                    "2022-blake3-aes-256-gcm",
                    "2022-blake3-chacha20-poly1305",
                    "aes-256-gcm",
                    "chacha20-ietf-poly1305"
                ),
                selected = cfg.method,
                accent = OmniGold,
                onSelect = { m -> viewModel.updateProtocolConfigs { it.copy(shadowsocks = cfg.copy(method = m)) } }
            )
            StudioTextField(
                label = "Password / 32-Byte Base64 PSK",
                value = cfg.passwordPsk,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(shadowsocks = cfg.copy(passwordPsk = v)) } },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val key = UriParser.generate32ByteBase64Key()
                            viewModel.updateProtocolConfigs { it.copy(shadowsocks = cfg.copy(passwordPsk = key)) }
                            viewModel.notifyMessage("Generated 32-Byte Base64 PSK")
                        },
                        modifier = Modifier.testTag("generate_ss_psk_btn")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = "Generate 32-Byte Key", tint = OmniGold)
                    }
                }
            )
            StudioChipRow(
                label = "SIP003 Plugin",
                options = listOf("none", "v2ray-plugin", "obfs-local"),
                selected = cfg.plugin,
                accent = OmniCyan,
                onSelect = { p -> viewModel.updateProtocolConfigs { it.copy(shadowsocks = cfg.copy(plugin = p)) } }
            )
            if (cfg.plugin != "none") {
                StudioTextField(
                    label = "Plugin Options",
                    value = cfg.pluginOpts,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(shadowsocks = cfg.copy(pluginOpts = v)) } }
                )
            }
        }

        StudioUriPreviewCard(
            label = "LIVE SIP002 SHADOWSOCKS URI",
            uri = generatedUri,
            accent = OmniGold,
            onCopy = {
                clipboard.setText(AnnotatedString(generatedUri))
                viewModel.notifyMessage("Copied ss:// URI to clipboard")
            }
        )

        Button(
            onClick = {
                viewModel.activateStudioEngine(
                    protocol = TunnelProtocol.SHADOWSOCKS,
                    remoteProxy = "${cfg.server}:${cfg.port}",
                    summary = "${cfg.method} -> ${cfg.server}:${cfg.port}"
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activate_ss_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Activate Shadowsocks Engine")
        }
    }
}

// === ENGINE E: DNSTT / SLOWDNS ===

@Composable
fun DnsttEnginePanel(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val cfg = state.protocolConfigs.dnstt

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioSectionCard(title = "DNSTT / SlowDNS Covert Tunnel", accent = OmniCyan) {
            StudioChipRow(
                label = "Public DNS Resolver Quick-Pick",
                options = listOf("1.1.1.1", "8.8.8.8", "9.9.9.9"),
                selected = cfg.resolver,
                onSelect = { r -> viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(resolver = r)) } }
            )
            StudioTextField(
                label = "DNS Resolver IP / Endpoint",
                value = cfg.resolver,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(resolver = v)) } }
            )
            StudioChipRow(
                label = "DNS Transport Mode",
                options = listOf("UDP :53", "DoH :443", "DoT :853"),
                selected = cfg.transport,
                accent = OmniGold,
                onSelect = { t -> viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(transport = t)) } }
            )
            StudioTextField(
                label = "Nameserver Domain (NS)",
                value = cfg.nameserverDomain,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(nameserverDomain = v)) } }
            )
            StudioTextField(
                label = "Server Public Key (64-char Hex)",
                value = cfg.serverPublicKeyHex,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(serverPublicKeyHex = v)) } },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val hex = UriParser.generate64HexKey()
                            viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(serverPublicKeyHex = hex)) }
                            viewModel.notifyMessage("Generated 64-char DNSTT Noise pubkey")
                        },
                        modifier = Modifier.testTag("generate_dnstt_pubkey_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Generate PubKey", tint = OmniCyan)
                    }
                }
            )
            StudioTextField(
                label = "Underlying SSH / SOCKS Auth (user:pass)",
                value = cfg.sshAuth,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(sshAuth = v)) } }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tunnel MTU Size", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("${cfg.mtu} bytes", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = OmniCyan)
            }
            Slider(
                value = cfg.mtu.toFloat(),
                onValueChange = { v ->
                    viewModel.updateProtocolConfigs { it.copy(dnstt = cfg.copy(mtu = v.roundToInt())) }
                },
                valueRange = 512f..1232f
            )
        }

        Button(
            onClick = {
                viewModel.activateStudioEngine(
                    protocol = TunnelProtocol.DNSTT,
                    sni = cfg.nameserverDomain,
                    remoteProxy = "${cfg.resolver}:53",
                    summary = "${cfg.transport} via ${cfg.resolver} -> NS ${cfg.nameserverDomain} (MTU ${cfg.mtu})"
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activate_dnstt_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Activate DNSTT / SlowDNS")
        }
    }
}

// === ENGINE F: HYSTERIA 2 (QUIC / UDP BRUTAL) ===

@Composable
fun Hysteria2EnginePanel(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val cfg = state.protocolConfigs.hysteria2
    val clipboard = LocalClipboardManager.current
    var pasteHy2 by remember { mutableStateOf("") }
    val generatedUri = remember(cfg) { UriParser.buildHysteria2Uri(cfg) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioSectionCard(title = "Paste hysteria2:// or hy2:// URI", accent = OmniAmber) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioTextField(
                    label = "Hysteria 2 URI",
                    value = pasteHy2,
                    onValueChange = { pasteHy2 = it },
                    placeholder = "hysteria2://pass@host:443?obfs=salamander...",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        UriParser.parseHysteria2Uri(pasteHy2, cfg)
                            .onSuccess { parsed ->
                                viewModel.updateProtocolConfigs { it.copy(hysteria2 = parsed) }
                                viewModel.notifyMessage("Parsed Hysteria 2 URI (${parsed.serverPort})")
                                pasteHy2 = ""
                            }
                            .onFailure { err ->
                                viewModel.notifyMessage(err.message ?: "Invalid Hysteria 2 URI")
                            }
                    },
                    modifier = Modifier.testTag("parse_hy2_uri_btn")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Parse", fontSize = 11.sp)
                }
            }
        }

        StudioSectionCard(title = "QUIC Brutal Congestion & Salamander Obfs", accent = OmniAmber) {
            StudioTextField(
                label = "Server:Port",
                value = cfg.serverPort,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(serverPort = v)) } }
            )
            StudioTextField(
                label = "Auth Password",
                value = cfg.authPassword,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(authPassword = v)) } }
            )
            StudioChipRow(
                label = "Packet Obfuscation",
                options = listOf("none", "salamander"),
                selected = cfg.obfsType,
                accent = OmniAmber,
                onSelect = { o -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(obfsType = o)) } }
            )
            if (cfg.obfsType == "salamander") {
                StudioTextField(
                    label = "Salamander Obfs Password",
                    value = cfg.salamanderKey,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(salamanderKey = v)) } }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTextField(
                    label = "SNI",
                    value = cfg.sni,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(sni = v)) } },
                    modifier = Modifier.weight(2f)
                )
                StudioTextField(
                    label = "ALPN",
                    value = cfg.alpn,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(alpn = v)) } },
                    modifier = Modifier.weight(1f)
                )
            }
            StudioTextField(
                label = "Port Hopping Range",
                value = cfg.portHoppingRange,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(portHoppingRange = v)) } }
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Brutal Upload Cap", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("${cfg.upMbps} Mbps", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = OmniAmber)
            }
            Slider(
                value = cfg.upMbps.toFloat(),
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(upMbps = v.roundToInt())) } },
                valueRange = 10f..500f
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Brutal Download Cap", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("${cfg.downMbps} Mbps", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = OmniCyan)
            }
            Slider(
                value = cfg.downMbps.toFloat(),
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(downMbps = v.roundToInt())) } },
                valueRange = 20f..1000f
            )
            StudioSwitchRow(
                title = "Insecure TLS (Self-Signed Cert)",
                checked = cfg.insecureTls,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(hysteria2 = cfg.copy(insecureTls = c)) } }
            )
        }

        StudioUriPreviewCard(
            label = "LIVE HYSTERIA 2 SHARE URI",
            uri = generatedUri,
            accent = OmniAmber,
            onCopy = {
                clipboard.setText(AnnotatedString(generatedUri))
                viewModel.notifyMessage("Copied hysteria2:// URI to clipboard")
            }
        )

        Button(
            onClick = {
                viewModel.activateStudioEngine(
                    protocol = TunnelProtocol.HYSTERIA2,
                    sni = cfg.sni,
                    remoteProxy = cfg.serverPort,
                    summary = "QUIC Brutal ${cfg.upMbps}/${cfg.downMbps} Mbps (${cfg.obfsType}) -> ${cfg.serverPort}"
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activate_hy2_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Activate Hysteria 2 Engine")
        }
    }
}

// === ENGINE G: OPENVPN (.ovpn), WIREGUARD & UDP CUSTOM ===

@Composable
fun OpenVpnWireGuardUdpPanel(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onShowExportPreview: (ExportPreviewRequest) -> Unit
) {
    var subEngine by remember { mutableStateOf("OpenVPN .ovpn") }
    val context = LocalContext.current

    val ovpnPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) {
                    viewModel.updateProtocolConfigs { it.copy(openVpn = it.openVpn.copy(rawOvpn = text)) }
                    viewModel.notifyMessage("Imported .ovpn profile (${text.lines().size} lines)")
                }
            }.onFailure {
                viewModel.notifyMessage("Could not read selected .ovpn file")
            }
        }
    }

    val wgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) {
                    val parsed = UriParser.parseWireGuardConf(text, state.protocolConfigs.wireGuard)
                    viewModel.updateProtocolConfigs { it.copy(wireGuard = parsed) }
                    viewModel.notifyMessage("Imported WireGuard .conf (${parsed.endpoint})")
                }
            }.onFailure {
                viewModel.notifyMessage("Could not read selected .conf file")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioChipRow(
            label = "Classic & Kernel Tunnel Engine",
            options = listOf("OpenVPN .ovpn", "WireGuard", "UDP Custom"),
            selected = subEngine,
            accent = OmniCyan,
            onSelect = { subEngine = it }
        )

        when (subEngine) {
            "OpenVPN .ovpn" -> {
                val cfg = state.protocolConfigs.openVpn
                val blocks = remember(cfg.rawOvpn) { UriParser.detectOvpnInlineBlocks(cfg.rawOvpn) }

                StudioSectionCard(
                    title = "OpenVPN Profile Editor (.ovpn)",
                    accent = OmniCyan,
                    trailing = {
                        OutlinedButton(
                            onClick = { ovpnPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.testTag("import_ovpn_saf_btn")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import .ovpn", fontSize = 11.sp)
                        }
                    }
                ) {
                    StudioChipRow(
                        label = "Transport Protocol",
                        options = listOf("TCP", "UDP"),
                        selected = cfg.transport,
                        onSelect = { t -> viewModel.updateProtocolConfigs { it.copy(openVpn = cfg.copy(transport = t)) } }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioTextField(
                            label = "Auth Username",
                            value = cfg.authUsername,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(openVpn = cfg.copy(authUsername = v)) } },
                            modifier = Modifier.weight(1f)
                        )
                        StudioTextField(
                            label = "Auth Password",
                            value = cfg.authPassword,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(openVpn = cfg.copy(authPassword = v)) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Detected inline certificate blocks
                    Text("Detected Inline PEM Blocks", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        BlockBadge("<ca>", blocks.hasCa)
                        BlockBadge("<cert>", blocks.hasCert)
                        BlockBadge("<key>", blocks.hasKey)
                        BlockBadge("<tls-auth>", blocks.hasTlsAuth)
                        BlockBadge("<tls-crypt>", blocks.hasTlsCrypt)
                    }
                    StudioTextField(
                        label = "Raw .ovpn Profile",
                        value = cfg.rawOvpn,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(openVpn = cfg.copy(rawOvpn = v)) } },
                        singleLine = false,
                        minLines = 6
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onShowExportPreview(
                                ExportPreviewRequest(
                                    title = "OpenVPN Profile Export",
                                    filename = "omnitunnel_${cfg.transport.lowercase()}.ovpn",
                                    format = ConfigFormat.OVPN,
                                    protocol = TunnelProtocol.OPENVPN,
                                    content = cfg.rawOvpn,
                                    note = "OpenVPN ${cfg.transport} profile exported from Protocol Studio"
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_ovpn_btn")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export .ovpn", fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            viewModel.activateStudioEngine(
                                protocol = TunnelProtocol.OPENVPN,
                                summary = "OpenVPN ${cfg.transport} profile (${cfg.rawOvpn.lines().size} lines)"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activate_ovpn_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
                    ) {
                        Text("Activate OpenVPN", fontSize = 11.sp)
                    }
                }
            }

            "WireGuard" -> {
                val cfg = state.protocolConfigs.wireGuard
                StudioSectionCard(
                    title = "WireGuard Noise_IKpsk2 Configuration",
                    accent = OmniEmerald,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { wgPicker.launch(arrayOf("*/*")) },
                                modifier = Modifier.testTag("import_wg_saf_btn")
                            ) {
                                Text("Import .conf", fontSize = 10.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateProtocolConfigs {
                                        it.copy(
                                            wireGuard = cfg.copy(
                                                privateKey = UriParser.generate32ByteBase64Key(),
                                                publicKey = UriParser.generate32ByteBase64Key(),
                                                presharedKey = UriParser.generate32ByteBase64Key()
                                            )
                                        )
                                    }
                                    viewModel.notifyMessage("Generated new WireGuard Curve25519 keypair + PSK")
                                },
                                modifier = Modifier.testTag("generate_wg_keys_btn")
                            ) {
                                Text("Gen Keys", fontSize = 10.sp)
                            }
                        }
                    }
                ) {
                    StudioTextField(
                        label = "Interface PrivateKey",
                        value = cfg.privateKey,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(privateKey = v)) } }
                    )
                    StudioTextField(
                        label = "Peer PublicKey",
                        value = cfg.publicKey,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(publicKey = v)) } }
                    )
                    StudioTextField(
                        label = "PresharedKey (Optional)",
                        value = cfg.presharedKey,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(presharedKey = v)) } }
                    )
                    StudioTextField(
                        label = "Peer Endpoint (host:51820)",
                        value = cfg.endpoint,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(endpoint = v)) } }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioTextField(
                            label = "Interface Address",
                            value = cfg.interfaceAddress,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(interfaceAddress = v)) } },
                            modifier = Modifier.weight(1f)
                        )
                        StudioTextField(
                            label = "Allowed IPs",
                            value = cfg.allowedIps,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(allowedIps = v)) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioTextField(
                            label = "DNS",
                            value = cfg.dns,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(dns = v)) } },
                            modifier = Modifier.weight(1.4f)
                        )
                        StudioTextField(
                            label = "MTU",
                            value = cfg.mtu,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(mtu = v)) } },
                            modifier = Modifier.weight(0.8f)
                        )
                        StudioTextField(
                            label = "Keepalive",
                            value = cfg.persistentKeepalive,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(wireGuard = cfg.copy(persistentKeepalive = v)) } },
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onShowExportPreview(
                                ExportPreviewRequest(
                                    title = "WireGuard .conf Export",
                                    filename = "omnitunnel_wg0.conf",
                                    format = ConfigFormat.CONF,
                                    protocol = TunnelProtocol.WIREGUARD,
                                    content = UriParser.exportWireGuardConf(cfg),
                                    note = "WireGuard endpoint ${cfg.endpoint} exported from Protocol Studio"
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_wg_conf_btn")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export .conf", fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            viewModel.activateStudioEngine(
                                protocol = TunnelProtocol.WIREGUARD,
                                remoteProxy = cfg.endpoint,
                                summary = "WireGuard MTU ${cfg.mtu} -> ${cfg.endpoint}"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activate_wg_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
                    ) {
                        Text("Activate WireGuard", fontSize = 11.sp)
                    }
                }
            }

            else -> {
                val cfg = state.protocolConfigs.udpCustom
                StudioSectionCard(title = "UDP Custom Multiplexed Datagram Engine", accent = OmniGold) {
                    StudioTextField(
                        label = "Server Host / IP",
                        value = cfg.serverHost,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(udpCustom = cfg.copy(serverHost = v)) } }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioTextField(
                            label = "Port Range",
                            value = cfg.portRange,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(udpCustom = cfg.copy(portRange = v)) } },
                            modifier = Modifier.weight(1f)
                        )
                        StudioTextField(
                            label = "Exclude Ports",
                            value = cfg.excludePorts,
                            onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(udpCustom = cfg.copy(excludePorts = v)) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StudioTextField(
                        label = "Auth Credentials (user:pass)",
                        value = cfg.auth,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(udpCustom = cfg.copy(auth = v)) } }
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("UDP Socket Buffer Size", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${cfg.bufferSizeKb} KB", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = OmniGold)
                    }
                    Slider(
                        value = cfg.bufferSizeKb.toFloat(),
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(udpCustom = cfg.copy(bufferSizeKb = v.roundToInt())) } },
                        valueRange = 32f..512f
                    )
                }
                Button(
                    onClick = {
                        viewModel.activateStudioEngine(
                            protocol = TunnelProtocol.UDP_CUSTOM,
                            remoteProxy = "${cfg.serverHost}:${cfg.portRange}",
                            summary = "UDP Custom ${cfg.serverHost} (${cfg.portRange}, buf ${cfg.bufferSizeKb}KB)"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activate_udp_custom_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Activate UDP Custom")
                }
            }
        }
    }
}

@Composable
private fun BlockBadge(label: String, detected: Boolean) {
    val color = if (detected) OmniEmerald else Color(0xFF64748B)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = if (detected) 0.20f else 0.10f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
