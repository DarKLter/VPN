package com.example.ui.modules

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.OwnServerEngines
import com.example.utils.VpsStackOptions
import com.example.viewmodel.VpnViewModel
import kotlinx.coroutines.launch

@Composable
fun XraySubscriptionTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val scope = rememberCoroutineScope()
    var subUrl by remember { mutableStateOf("https://panel.omnitunnel.net/sub/ultra-token-2026") }
    var apiToken by remember { mutableStateOf("") }
    var syncInterval by remember { mutableStateOf("24h") }
    var rawSubPayload by remember { mutableStateOf("") }
    var isFetching by remember { mutableStateOf(false) }
    var subStatus by remember { mutableStateOf("Paste a Base64/URI subscription or tap Test Sync Demo Panel to pull 5 fresh nodes.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("V2RAY / XRAY SUBSCRIPTION SYNC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                OutlinedTextField(
                    value = subUrl,
                    onValueChange = { subUrl = it },
                    label = { Text("Remote Subscription URL") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiToken,
                    onValueChange = { apiToken = it },
                    label = { Text("Optional Bearer API Token") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("AUTO-SYNC INTERVAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Manual", "6h", "24h").forEach { interval ->
                        FilterChip(
                            selected = syncInterval == interval,
                            onClick = { syncInterval = interval },
                            label = { Text(interval, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = rawSubPayload,
                    onValueChange = { rawSubPayload = it },
                    label = { Text("Or Paste Raw Base64 / Multi-Line URIs (vless://, vmess://, trojan://, ss://, hy2://)") },
                    minLines = 3,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("xray_sub_paste_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (isFetching) return@Button
                            if (rawSubPayload.isNotBlank()) {
                                val decoded = OwnServerEngines.decodeSubscriptionText(rawSubPayload)
                                subStatus = "Decoded ${decoded.size} node(s) from pasted subscription"
                                viewModel.importSubscriptionNodes(decoded, "Base64 Paste")
                            } else {
                                isFetching = true
                                scope.launch {
                                    val fetched = OwnServerEngines.fetchRemoteTextOrFallback(subUrl, "")
                                    val nodes = if (fetched.usedLiveHttp && fetched.content.isNotBlank()) {
                                        OwnServerEngines.decodeSubscriptionText(fetched.content)
                                    } else {
                                        OwnServerEngines.buildDemoSubscriptionNodes()
                                    }
                                    subStatus = if (fetched.usedLiveHttp) {
                                        "LIVE HTTP synced ${nodes.size} nodes from $subUrl"
                                    } else {
                                        "URL unreachable — synced ${nodes.size} built-in demo subscription nodes"
                                    }
                                    viewModel.importSubscriptionNodes(nodes, if (fetched.usedLiveHttp) "Live Sub" else "Demo Sub")
                                    isFetching = false
                                }
                            }
                        },
                        enabled = !isFetching,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("xray_sub_sync_btn")
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isFetching) "Syncing..." else "Sync / Decode", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            val demo = OwnServerEngines.buildDemoSubscriptionNodes()
                            subStatus = "Pulled 5 fresh high-speed nodes (VLESS, VMess, Trojan, Hy2, SS-2022) into Own Servers & Accounts!"
                            viewModel.importSubscriptionNodes(demo, "Demo Panel")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("xray_sub_demo_btn")
                    ) {
                        Text("Test Sync Demo Panel", fontSize = 11.sp)
                    }
                }

                Text(
                    subStatus,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = OmniEmerald
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun VpsScriptGeneratorTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var opts by remember { mutableStateOf(VpsStackOptions()) }

    val compiledScript = remember(opts) { OwnServerEngines.compileVpsInstallerScript(opts) }
    val matchingBundle = remember(opts) { OwnServerEngines.compileMatchingClientBundle(opts) }

    val saveScriptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-shellscript")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(compiledScript.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.notifyMessage("Saved install-omnitunnel-vps.sh")
            }.onFailure {
                viewModel.notifyMessage("Save failed: ${it.message}")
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
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1-CLICK LINUX VPS DEPLOYMENT GENERATOR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)

                // OS Target Chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Ubuntu 24.04 LTS", "Ubuntu 22.04 LTS", "Debian 12").forEach { os ->
                        FilterChip(
                            selected = opts.osTarget == os,
                            onClick = { opts = opts.copy(osTarget = os) },
                            label = { Text(os, fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = opts.domainOrIp,
                        onValueChange = { opts = opts.copy(domainOrIp = it) },
                        label = { Text("VPS Domain / Public IP") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = opts.adminEmail,
                        onValueChange = { opts = opts.copy(adminEmail = it) },
                        label = { Text("Let's Encrypt Email") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = opts.sshStunnelPort,
                        onValueChange = { opts = opts.copy(sshStunnelPort = it.filter(Char::isDigit).take(5)) },
                        label = { Text("SSH/TLS") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = opts.xrayTlsPort,
                        onValueChange = { opts = opts.copy(xrayTlsPort = it.filter(Char::isDigit).take(5)) },
                        label = { Text("Xray TLS") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = opts.softEtherRpcPort,
                        onValueChange = { opts = opts.copy(softEtherRpcPort = it.filter(Char::isDigit).take(5)) },
                        label = { Text("SE RPC") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = opts.hysteria2UdpPort,
                        onValueChange = { opts = opts.copy(hysteria2UdpPort = it.filter(Char::isDigit).take(5)) },
                        label = { Text("Hy2 UDP") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = opts.dnsttNsDomain,
                    onValueChange = { opts = opts.copy(dnsttNsDomain = it) },
                    label = { Text("DNSTT Nameserver Domain") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("STACK COMPONENTS (9 MODULES)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                StackCheckRow("Xray-Core (VLESS XTLS-Vision + REALITY + VMess WS)", opts.includeXray) {
                    opts = opts.copy(includeXray = it)
                }
                StackCheckRow("OpenSSH + Dropbear + Stunnel4 + WebSocket Proxy", opts.includeSshStunnelWs) {
                    opts = opts.copy(includeSshStunnelWs = it)
                }
                StackCheckRow("SoftEther VPN Server (SSL-VPN + WireGuard + JSON-RPC)", opts.includeSoftEther) {
                    opts = opts.copy(includeSoftEther = it)
                }
                StackCheckRow("OpenVPN Multi-User Server (TCP/UDP AES-256-GCM)", opts.includeOpenVpn) {
                    opts = opts.copy(includeOpenVpn = it)
                }
                StackCheckRow("Shadowsocks-2022 (AEAD-Blake3)", opts.includeShadowsocks) {
                    opts = opts.copy(includeShadowsocks = it)
                }
                StackCheckRow("Hysteria 2 (QUIC + Salamander Obfuscation)", opts.includeHysteria2) {
                    opts = opts.copy(includeHysteria2 = it)
                }
                StackCheckRow("DNSTT SlowDNS Server (UDP/53)", opts.includeDnstt) {
                    opts = opts.copy(includeDnstt = it)
                }
                StackCheckRow("3x-ui Web Admin Panel", opts.include3xUi) {
                    opts = opts.copy(include3xUi = it)
                }
                StackCheckRow("TCP BBR Congestion Control & UFW Firewall Rules", opts.includeBbrUfw) {
                    opts = opts.copy(includeBbrUfw = it)
                }
            }
        }

        // Export & Client Bundle Actions
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = OmniEmerald, modifier = Modifier.size(16.dp))
                    Text("COMPILED BASH INSTALLER (install-omnitunnel-vps.sh)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniEmerald)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { saveScriptLauncher.launch("install-omnitunnel-vps.sh") },
                        colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                        modifier = Modifier.testTag("vps_save_script_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save .sh", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(compiledScript))
                            viewModel.notifyMessage("Copied VPS installer script")
                        },
                        modifier = Modifier.testTag("vps_copy_script_btn")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Script", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "install-omnitunnel-vps.sh")
                                putExtra(Intent.EXTRA_TEXT, compiledScript)
                            }
                            context.startActivity(Intent.createChooser(share, "Share VPS Installer Script"))
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", fontSize = 11.sp)
                    }
                }

                Button(
                    onClick = { viewModel.importVpsClientBundle(opts, matchingBundle) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vps_import_client_bundle_btn")
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Matching Client Config & VPS Node", fontSize = 12.sp)
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF05080F)
                ) {
                    Text(
                        text = compiledScript,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = OmniEmerald,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StackCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, fontSize = 11.sp, modifier = Modifier.weight(1f))
    }
}
