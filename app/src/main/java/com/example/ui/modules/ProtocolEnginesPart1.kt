package com.example.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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

// === ENGINE A: V2RAY / XRAY-CORE (VLESS / VMESS / TROJAN) ===

@Composable
fun V2RayEnginePanel(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onShowExportPreview: (ExportPreviewRequest) -> Unit
) {
    val cfg = state.protocolConfigs.v2ray
    val clipboard = LocalClipboardManager.current
    var pasteUri by remember { mutableStateOf("") }
    val generatedUri = remember(cfg) { UriParser.buildV2RayUri(cfg) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Quick URI Importer
        StudioSectionCard(title = "Paste URI to Auto-Fill (vmess:// vless:// trojan://)", accent = OmniCyan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioTextField(
                    label = "Share URI",
                    value = pasteUri,
                    onValueChange = { pasteUri = it },
                    placeholder = "vless://uuid@host:443?security=reality...",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        UriParser.parseV2RayUri(pasteUri, cfg)
                            .onSuccess { parsed ->
                                viewModel.updateProtocolConfigs { it.copy(v2ray = parsed) }
                                viewModel.notifyMessage("Parsed ${parsed.subProtocol} URI (${parsed.address}:${parsed.port})")
                                pasteUri = ""
                            }
                            .onFailure { err ->
                                viewModel.notifyMessage(err.message ?: "Invalid V2Ray URI")
                            }
                    },
                    modifier = Modifier.testTag("parse_v2ray_uri_btn")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Parse", fontSize = 11.sp)
                }
            }
        }

        // Core Sub-Protocol & Auth
        StudioSectionCard(title = "Xray-Core Outbound Settings", accent = OmniCyan) {
            StudioChipRow(
                label = "Sub-Protocol",
                options = listOf("VLESS", "VMess", "Trojan"),
                selected = cfg.subProtocol,
                onSelect = { p ->
                    viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(subProtocol = p)) }
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTextField(
                    label = "Address / Host",
                    value = cfg.address,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(address = v)) } },
                    modifier = Modifier.weight(2f)
                )
                StudioTextField(
                    label = "Port",
                    value = cfg.port,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(port = v)) } },
                    modifier = Modifier.weight(1f)
                )
            }
            StudioTextField(
                label = if (cfg.subProtocol == "Trojan") "Trojan Password" else "UUID",
                value = cfg.uuidOrPassword,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(uuidOrPassword = v)) } },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val newUuid = UriParser.generateUuidV4()
                            viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(uuidOrPassword = newUuid)) }
                            viewModel.notifyMessage("Generated new UUID v4")
                        },
                        modifier = Modifier.testTag("generate_uuid_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Generate UUID v4", tint = OmniCyan)
                    }
                }
            )
            if (cfg.subProtocol == "VMess") {
                StudioTextField(
                    label = "AlterID",
                    value = cfg.alterId,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(alterId = v)) } }
                )
            }
            StudioChipRow(
                label = "Security / Encryption",
                options = listOf("auto", "none", "aes-128-gcm", "chacha20-poly1305"),
                selected = cfg.encryption,
                onSelect = { enc -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(encryption = enc)) } }
            )
            if (cfg.subProtocol == "VLESS") {
                StudioChipRow(
                    label = "XTLS Flow",
                    options = listOf("none", "xtls-rprx-vision", "xtls-rprx-vision-udp443"),
                    selected = cfg.flow,
                    onSelect = { f -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(flow = f)) } }
                )
            }
        }

        // Transport & TLS / REALITY
        StudioSectionCard(title = "Transport, TLS & REALITY", accent = OmniGold) {
            StudioChipRow(
                label = "Network Transport",
                options = listOf("raw/tcp", "ws", "grpc", "httpupgrade", "xhttp", "mkcp"),
                selected = cfg.network,
                accent = OmniGold,
                onSelect = { n -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(network = n)) } }
            )
            if (cfg.network in listOf("ws", "httpupgrade", "xhttp")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTextField(
                        label = "WS / XHTTP Path",
                        value = cfg.wsPath,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(wsPath = v)) } },
                        modifier = Modifier.weight(1f)
                    )
                    StudioTextField(
                        label = "Host Header",
                        value = cfg.hostHeader,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(hostHeader = v)) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (cfg.network == "grpc") {
                StudioTextField(
                    label = "gRPC ServiceName",
                    value = cfg.grpcServiceName,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(grpcServiceName = v)) } }
                )
            }

            StudioChipRow(
                label = "TLS / REALITY Mode",
                options = listOf("none", "tls", "reality"),
                selected = cfg.security,
                accent = OmniGold,
                onSelect = { sec -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(security = sec)) } }
            )

            if (cfg.security != "none") {
                StudioTextField(
                    label = "SNI / Server Name",
                    value = cfg.sni,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(sni = v)) } }
                )
                StudioChipRow(
                    label = "uTLS Fingerprint",
                    options = listOf("chrome", "firefox", "safari", "ios", "android", "edge", "randomized"),
                    selected = cfg.utlsFingerprint,
                    accent = OmniGold,
                    onSelect = { fp -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(utlsFingerprint = fp)) } }
                )
                StudioChipRow(
                    label = "ALPN",
                    options = listOf("h2,http/1.1", "h2", "http/1.1", "h3"),
                    selected = cfg.alpn,
                    accent = OmniGold,
                    onSelect = { a -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(alpn = a)) } }
                )
                StudioSwitchRow(
                    title = "Allow Insecure TLS",
                    subtitle = "Skip leaf certificate chain verification (testing only)",
                    checked = cfg.allowInsecure,
                    onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(allowInsecure = c)) } }
                )
            }

            if (cfg.security == "reality") {
                StudioTextField(
                    label = "REALITY Public Key (pbk)",
                    value = cfg.realityPublicKey,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(realityPublicKey = v)) } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTextField(
                        label = "Short ID (sid)",
                        value = cfg.realityShortId,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(realityShortId = v)) } },
                        modifier = Modifier.weight(1f)
                    )
                    StudioTextField(
                        label = "SpiderX",
                        value = cfg.realitySpiderX,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(realitySpiderX = v)) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Mux & Anti-DPI TLS Fragment
        StudioSectionCard(title = "Mux & Anti-DPI TLS Fragment", accent = OmniEmerald) {
            StudioSwitchRow(
                title = "Enable Mux Multiplexing",
                subtitle = "Concurrency: ${cfg.muxConcurrency} parallel streams",
                checked = cfg.enableMux,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(enableMux = c)) } }
            )
            if (cfg.enableMux) {
                Slider(
                    value = cfg.muxConcurrency.toFloat(),
                    onValueChange = { v ->
                        viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(muxConcurrency = v.roundToInt())) }
                    },
                    valueRange = 1f..32f
                )
            }
            StudioSwitchRow(
                title = "TLS ClientHello Fragmentation",
                subtitle = "Splits handshake packets to bypass deep packet inspection",
                checked = cfg.tlsFragmentEnabled,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(tlsFragmentEnabled = c)) } }
            )
            if (cfg.tlsFragmentEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioTextField(
                        label = "Packets",
                        value = cfg.tlsFragmentPackets,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(tlsFragmentPackets = v)) } },
                        modifier = Modifier.weight(1f)
                    )
                    StudioTextField(
                        label = "Length",
                        value = cfg.tlsFragmentLength,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(tlsFragmentLength = v)) } },
                        modifier = Modifier.weight(1f)
                    )
                    StudioTextField(
                        label = "Interval",
                        value = cfg.tlsFragmentInterval,
                        onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(v2ray = cfg.copy(tlsFragmentInterval = v)) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        StudioUriPreviewCard(
            label = "LIVE GENERATED ${cfg.subProtocol.uppercase()} SHARE URI",
            uri = generatedUri,
            onCopy = {
                clipboard.setText(AnnotatedString(generatedUri))
                viewModel.notifyMessage("Copied ${cfg.subProtocol} URI to clipboard")
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val proto = when (cfg.subProtocol) {
                        "VMess" -> TunnelProtocol.VMESS
                        "Trojan" -> TunnelProtocol.TROJAN
                        else -> TunnelProtocol.VLESS
                    }
                    onShowExportPreview(
                        ExportPreviewRequest(
                            title = "Xray-Core JSON Export",
                            filename = "xray_${cfg.subProtocol.lowercase()}_config.json",
                            format = ConfigFormat.JSON,
                            protocol = proto,
                            content = UriParser.exportXrayConfigJson(cfg),
                            note = "Xray ${cfg.subProtocol} (${cfg.network}/${cfg.security}) exported from Protocol Studio"
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_xray_json_btn")
            ) {
                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export config.json", fontSize = 11.sp)
            }
            Button(
                onClick = {
                    val proto = when (cfg.subProtocol) {
                        "VMess" -> TunnelProtocol.VMESS
                        "Trojan" -> TunnelProtocol.TROJAN
                        else -> TunnelProtocol.VLESS
                    }
                    viewModel.activateStudioEngine(
                        protocol = proto,
                        sni = cfg.sni,
                        remoteProxy = "${cfg.address}:${cfg.port}",
                        summary = "${cfg.subProtocol} ${cfg.network}+${cfg.security} -> ${cfg.address}:${cfg.port}"
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("activate_v2ray_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Activate ${cfg.subProtocol}", fontSize = 11.sp)
            }
        }
    }
}

// === ENGINE B: SSH + RESPITE HTTP-INJECTOR ===

@Composable
fun SshRespiteEnginePanel(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val cfg = state.protocolConfigs.ssh
    var showPass by remember { mutableStateOf(false) }
    var handshakeTranscript by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioSectionCard(title = "SSH & Dropbear Credentials", accent = OmniCyan) {
            StudioTextField(
                label = "SSH Host / IP",
                value = cfg.host,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(host = v)) } }
            )
            StudioChipRow(
                label = "SSH Port Quick-Select",
                options = listOf("22", "80", "443", "2222"),
                selected = cfg.port,
                onSelect = { p -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(port = p)) } }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTextField(
                    label = "SSH Port",
                    value = cfg.port,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(port = v)) } },
                    modifier = Modifier.weight(1f)
                )
                StudioTextField(
                    label = "Dropbear Port",
                    value = cfg.dropbearPort,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(dropbearPort = v)) } },
                    modifier = Modifier.weight(1f)
                )
            }
            StudioTextField(
                label = "Username",
                value = cfg.username,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(username = v)) } }
            )
            StudioSwitchRow(
                title = "Authenticate with SSH Private Key (PEM)",
                checked = cfg.usePrivateKey,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(usePrivateKey = c)) } }
            )
            if (cfg.usePrivateKey) {
                StudioTextField(
                    label = "Private Key (PEM)",
                    value = cfg.privateKeyPem,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(privateKeyPem = v)) } },
                    placeholder = "-----BEGIN OPENSSH PRIVATE KEY-----",
                    singleLine = false,
                    minLines = 3
                )
            } else {
                StudioTextField(
                    label = "Password",
                    value = cfg.password,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(password = v)) } },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    }
                )
            }
        }

        StudioSectionCard(title = "Tunnel Mode & Respite HTTP-Injector Patcher", accent = OmniAmber) {
            StudioChipRow(
                label = "Tunnel Connection Mode",
                options = listOf(
                    "Direct (No Proxy)",
                    "HTTP Proxy",
                    "TLS / SSL Proxy",
                    "TLS / SSL (Stunnel)",
                    "SSL + Custom Payload",
                    "SSH WebSocket (WS / WSS)"
                ),
                selected = cfg.tunnelMode,
                accent = OmniAmber,
                onSelect = { m -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(tunnelMode = m)) } }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTextField(
                    label = "Remote Proxy (IP:Port)",
                    value = cfg.remoteProxy,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(remoteProxy = v)) } },
                    modifier = Modifier.weight(1f)
                )
                StudioTextField(
                    label = "Proxy Auth (User:Pass)",
                    value = cfg.proxyAuth,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(proxyAuth = v)) } },
                    modifier = Modifier.weight(1f)
                )
            }
            StudioTextField(
                label = "SNI / Server Name",
                value = cfg.sni,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(sni = v)) } }
            )
            StudioSwitchRow(
                title = "Auto-Replace HTTP Response Status",
                subtitle = "Respite response patcher rewrites carrier 302/403 status lines",
                checked = cfg.autoReplaceResponse,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(autoReplaceResponse = c)) } }
            )
            if (cfg.autoReplaceResponse) {
                StudioChipRow(
                    label = "Replacement Status Line",
                    options = listOf("HTTP/1.1 200 Connection Established", "HTTP/1.1 101 Switching Protocols"),
                    selected = cfg.replaceStatusLine,
                    accent = OmniAmber,
                    onSelect = { r -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(replaceStatusLine = r)) } }
                )
            }
            StudioSwitchRow(
                title = "Data Compression (zlib)",
                subtitle = "Keep-Alive: ${cfg.keepAliveSec}s • UDPGW Forward :${cfg.udpgwPort}",
                checked = cfg.zlibCompression,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(zlibCompression = c)) } }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTextField(
                    label = "Keep-Alive (sec)",
                    value = cfg.keepAliveSec.toString(),
                    onValueChange = { v ->
                        val parsed = v.toIntOrNull() ?: cfg.keepAliveSec
                        viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(keepAliveSec = parsed.coerceIn(5, 300))) }
                    },
                    modifier = Modifier.weight(1f)
                )
                StudioTextField(
                    label = "UDPGW Port",
                    value = cfg.udpgwPort.toString(),
                    onValueChange = { v ->
                        val parsed = v.toIntOrNull() ?: cfg.udpgwPort
                        viewModel.updateProtocolConfigs { it.copy(ssh = cfg.copy(udpgwPort = parsed.coerceIn(1, 65535))) }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    handshakeTranscript = UriParser.simulateHttpConnectHandshake(cfg, state.customPayload)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("simulate_ssh_handshake_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Simulate CONNECT", fontSize = 11.sp)
            }
            Button(
                onClick = {
                    viewModel.activateStudioEngine(
                        protocol = TunnelProtocol.SSH,
                        sni = cfg.sni,
                        remoteProxy = cfg.remoteProxy,
                        credentialBar = "${cfg.host}:${cfg.port}@${cfg.username}:${cfg.password}",
                        summary = "${cfg.tunnelMode} -> ${cfg.host}:${cfg.port}"
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("activate_ssh_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Activate SSH", fontSize = 11.sp)
            }
        }

        if (handshakeTranscript != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OmniEmerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF070B12)
            ) {
                Text(
                    text = handshakeTranscript ?: "",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = Color(0xFF86EFAC),
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

// === ENGINE C: SOFTETHER MULTI-PROTOCOL SUITE ===

@Composable
fun SoftEtherEnginePanel(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val cfg = state.protocolConfigs.softEther

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioSectionCard(
            title = "SoftEther VPN Server & Virtual Hub",
            accent = OmniCyan,
            trailing = {
                Text(
                    text = if (cfg.aesNiAccel) "AES-NI HW ACCEL" else "SW CIPHER",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniEmerald,
                    modifier = Modifier
                        .background(OmniEmerald.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        ) {
            StudioTextField(
                label = "Hostname / IP (*.softether.net)",
                value = cfg.hostname,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(hostname = v)) } }
            )
            StudioChipRow(
                label = "Listener Port",
                options = listOf("443", "992", "1194", "5555"),
                selected = cfg.port,
                onSelect = { p -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(port = p)) } }
            )
            StudioTextField(
                label = "Virtual Hub Name",
                value = cfg.virtualHub,
                onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(virtualHub = v)) } }
            )
        }

        StudioSectionCard(title = "All 8 Supported SoftEther Protocols", accent = OmniGold) {
            StudioChipRow(
                label = "Transport Protocol",
                options = listOf(
                    "SSL-VPN over HTTPS (Firewall Resistant)",
                    "WireGuard (SoftEther DE)",
                    "OpenVPN Clone (L2/L3 AEAD)",
                    "IPsec / L2TP",
                    "MS-SSTP",
                    "L2TPv3 / EtherIP",
                    "VPN over ICMP",
                    "VPN over DNS"
                ),
                selected = cfg.protocolMode,
                accent = OmniGold,
                onSelect = { m -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(protocolMode = m)) } }
            )
            StudioChipRow(
                label = "Tunnel Architecture",
                options = listOf("L2 Ethernet-Bridging", "L3 IP-Routing"),
                selected = cfg.tunnelArch,
                accent = OmniGold,
                onSelect = { a -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(tunnelArch = a)) } }
            )
            StudioChipRow(
                label = "Authentication Method",
                options = listOf("Password", "RADIUS / NT Domain", "X.509 Client Certificate"),
                selected = cfg.authMethod,
                accent = OmniGold,
                onSelect = { a -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(authMethod = a)) } }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTextField(
                    label = "Hub Username",
                    value = cfg.username,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(username = v)) } },
                    modifier = Modifier.weight(1f)
                )
                StudioTextField(
                    label = "Hub Password",
                    value = cfg.password,
                    onValueChange = { v -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(password = v)) } },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "Cipher Suite: ${cfg.cipher}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = OmniCyan
            )
            StudioSwitchRow(
                title = "IPv4 / IPv6 Dual-Stack",
                checked = cfg.dualStackIpv6,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(dualStackIpv6 = c)) } }
            )
            StudioSwitchRow(
                title = "NAT-Traversal (NAT-T)",
                subtitle = "UDP hole-punching behind carrier-grade NAT firewalls",
                checked = cfg.natTraversal,
                onCheckedChange = { c -> viewModel.updateProtocolConfigs { it.copy(softEther = cfg.copy(natTraversal = c)) } }
            )
        }

        Button(
            onClick = {
                viewModel.activateStudioEngine(
                    protocol = TunnelProtocol.SOFTETHER,
                    sni = cfg.hostname,
                    remoteProxy = "${cfg.hostname}:${cfg.port}",
                    summary = "${cfg.protocolMode} | Hub ${cfg.virtualHub} (${cfg.tunnelArch})"
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("activate_softether_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Activate SoftEther Engine")
        }
    }
}
