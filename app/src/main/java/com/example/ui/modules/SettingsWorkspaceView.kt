package com.example.ui.modules

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.model.ActiveModule
import com.example.model.GeoIpAction
import com.example.model.NetShieldLevel
import com.example.model.SplitTunnelMode
import com.example.model.VpnAppState
import com.example.ui.components.rememberKillSwitchToggleAction
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel

@Composable
fun SettingsWorkspaceView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    val s = state.settings
    val tabs = listOf(
        "1. UI & Skins",
        "2. Profiles",
        "3. Tunnel",
        "4. Anti-DPI",
        "5. DNS & GeoIP",
        "6. Security",
        "7. Split Apps",
        "8. Backup"
    )
    var selectedTab by rememberSaveable { mutableIntStateOf(state.settingsInitialTab) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var backupText by remember { mutableStateOf("") }
    var showFactoryResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.settingsInitialTab) {
        selectedTab = state.settingsInitialTab.coerceIn(0, tabs.lastIndex)
    }

    // SAF Save Backup (.json)
    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val payload = viewModel.exportBackupJson()
            backupText = payload
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.notifyMessage("Saved OmniTunnel backup (.json)")
            }.onFailure {
                viewModel.notifyMessage("Export failed: ${it.message}")
            }
        }
    }

    // SAF Open Backup (.json)
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            }.onSuccess { raw ->
                if (raw.isNotBlank()) {
                    backupText = raw
                    viewModel.importBackupJson(raw)
                }
            }.onFailure {
                viewModel.notifyMessage("Could not read backup file: ${it.message}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.navigationBarsPadding() else Modifier)
    ) {
        if (!embedded) {
            ModuleHeaderBar(
                title = "OmniTunnel 8-Tab Settings",
                subtitle = "Persisted offline under omnitunnel_ultra_v1",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("settings_tab_$idx"),
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> SettingsTab1UiAndTheme(state = state, viewModel = viewModel)
                1 -> SettingsTab2Profiles(state = state, viewModel = viewModel)
                2 -> SettingsTab3TunnelPerformance(state = state, viewModel = viewModel)
                3 -> SettingsTab4AntiDpi(state = state, viewModel = viewModel)
                4 -> SettingsTab5DnsAndGeoIp(state = state, viewModel = viewModel)
                5 -> {
                    val onToggleKillSwitch = rememberKillSwitchToggleAction(state = state, viewModel = viewModel)
                    SettingsSwitchRowShared("System Kill Switch", s.killSwitch) {
                        onToggleKillSwitch(!s.killSwitch)
                    }
                    SettingsSwitchRowShared("DNS Leak Protection", s.dnsLeakProtection) {
                        viewModel.updateSettings { it.copy(dnsLeakProtection = !it.dnsLeakProtection) }
                    }
                    SettingsSwitchRowShared("WebRTC IP Leak Lock", s.webRtcLock) {
                        viewModel.updateSettings { it.copy(webRtcLock = !it.webRtcLock) }
                    }
                    SettingsSwitchRowShared("Auto-Connect on Untrusted Wi-Fi", s.autoConnectUntrustedWifi) {
                        viewModel.setAutoConnectUntrustedWifi(!s.autoConnectUntrustedWifi)
                    }
                    Text("NETSHIELD / THREAT PROTECTION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NetShieldLevel.entries.forEach { lvl ->
                            FilterChip(
                                selected = s.netShieldLevel == lvl,
                                onClick = { viewModel.updateSettings { it.copy(netShieldLevel = lvl) } },
                                label = { Text(lvl.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                6 -> {
                    Text("SPLIT TUNNELING MODE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SplitTunnelMode.entries.forEach { mode ->
                            FilterChip(
                                selected = s.splitTunnelMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(splitTunnelMode = mode) } },
                                label = { Text(mode.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    SettingsReadoutCard("Selected Tunnel Apps (${s.selectedApps.size})", s.selectedApps.joinToString("\n").ifBlank { "None" })
                    SettingsReadoutCard("Blocked Packages (Synced with appdetails.json)", s.blockedPackages.joinToString("\n").ifBlank { "None" })
                    Button(
                        onClick = { viewModel.navigateModule(ActiveModule.SNI_FINDER) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Full 16-App Per-App Filter & IP Privacy Suite", fontSize = 12.sp)
                    }
                }
                else -> {
                    var portInput by remember(s.hotsharePort) { mutableStateOf(s.hotsharePort.toString()) }
                    SettingsSwitchRowShared("Hotshare Local Proxy (LAN Tethering)", s.hotshareEnabled) {
                        viewModel.updateSettings { it.copy(hotshareEnabled = !it.hotshareEnabled) }
                    }
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { txt ->
                            portInput = txt.filter(Char::isDigit).take(5)
                            portInput.toIntOrNull()?.takeIf { it in 1024..65535 }?.let { p ->
                                viewModel.updateSettings { it.copy(hotsharePort = p) }
                            }
                        },
                        label = { Text("Hotshare Proxy Port (0.0.0.0:${s.hotsharePort})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))
                    Text("FULL APP JSON BACKUP & RESTORE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { saveBackupLauncher.launch("omnitunnel-backup.json") },
                            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                            modifier = Modifier.testTag("settings_save_backup_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save .json", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.testTag("settings_open_backup_btn")
                        ) {
                            Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import File", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                backupText = viewModel.exportBackupJson()
                                clipboard.setText(AnnotatedString(backupText))
                                viewModel.notifyMessage("Full JSON backup copied")
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val data = viewModel.exportBackupJson()
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "omnitunnel-backup.json")
                                    putExtra(Intent.EXTRA_TEXT, data)
                                }
                                context.startActivity(Intent.createChooser(share, "Share OmniTunnel Backup"))
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", fontSize = 11.sp)
                        }
                    }

                    OutlinedTextField(
                        value = backupText,
                        onValueChange = { backupText = it },
                        label = { Text("Paste JSON Backup Payload to Restore") },
                        minLines = 3,
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { if (backupText.isNotBlank()) viewModel.importBackupJson(backupText) },
                        enabled = backupText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Restore Pasted JSON Backup", fontSize = 12.sp) }

                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { viewModel.navigateModule(ActiveModule.BUILD_DEPLOY) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_build_deploy_btn")
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = OmniCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Signed APK Build & Deploy Guide", fontSize = 12.sp)
                    }

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { showFactoryResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = OmniCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_factory_reset_btn")
                    ) { Text("Factory Reset OmniTunnel Ultra", fontWeight = FontWeight.Bold) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showFactoryResetConfirm) {
        AlertDialog(
            onDismissRequest = { showFactoryResetConfirm = false },
            title = { Text("Confirm Factory Reset", fontWeight = FontWeight.Bold, color = OmniCrimson) },
            text = {
                Text("This will reset all 8-tab settings, custom profiles, custom servers, and accounts back to factory defaults. Continue?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreDefaults()
                        showFactoryResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OmniCrimson)
                ) { Text("Reset All") }
            },
            dismissButton = {
                TextButton(onClick = { showFactoryResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsTab5DnsAndGeoIp(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val s = state.settings
    var newMatchType by remember { mutableStateOf("GeoIP") }
    var newPattern by remember { mutableStateOf("") }
    var newAction by remember { mutableStateOf(GeoIpAction.PROXY) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("IPv4 / IPv6 DNS & DoH", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("Cloudflare", "1.1.1.1", "2606:4700:4700::1111"),
                Triple("Google", "8.8.8.8", "2001:4860:4860::8888"),
                Triple("Quad9", "9.9.9.9", "2620:fe::fe"),
                Triple("AdGuard", "94.140.14.14", "2a10:50c0::ad1:ff")
            ).forEach { (name, v4, v6) ->
                FilterChip(
                    selected = s.dnsPrimary == v4,
                    onClick = { viewModel.updateSettings { it.copy(dnsPrimary = v4, dnsIpv6 = v6) } },
                    label = { Text("$name ($v4)", fontSize = 11.sp) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = s.dnsPrimary,
                onValueChange = { v -> viewModel.updateSettings { it.copy(dnsPrimary = v) } },
                label = { Text("Primary IPv4 DNS") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = s.dnsSecondary,
                onValueChange = { v -> viewModel.updateSettings { it.copy(dnsSecondary = v) } },
                label = { Text("Secondary DNS") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = s.dnsIpv6,
            onValueChange = { v -> viewModel.updateSettings { it.copy(dnsIpv6 = v) } },
            label = { Text("IPv6 DNS Resolver") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = s.dohUrl,
            onValueChange = { v -> viewModel.updateSettings { it.copy(dohUrl = v) } },
            label = { Text("Custom DNS-over-HTTPS (DoH) URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        SettingsSwitchRowShared("Bypass Local LAN & Private Subnets", s.bypassLan) {
            viewModel.updateSettings { it.copy(bypassLan = !it.bypassLan) }
        }

        // Editable GeoIP Routing Rules Table
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GEOIP & DOMAIN ROUTING RULES (${s.geoIpRules.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("GeoIP", "Domain", "IP-CIDR").forEach { t ->
                        FilterChip(selected = newMatchType == t, onClick = { newMatchType = t }, label = { Text(t, fontSize = 10.sp) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeoIpAction.entries.forEach { act ->
                        FilterChip(selected = newAction == act, onClick = { newAction = act }, label = { Text(act.label, fontSize = 10.sp) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newPattern,
                        onValueChange = { newPattern = it },
                        placeholder = { Text("e.g. ph,sg or geosite:openai") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            viewModel.addGeoIpRule(newMatchType, newPattern, newAction)
                            newPattern = ""
                        },
                        modifier = Modifier.testTag("geoip_add_rule_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                s.geoIpRules.forEach { rule ->
                    val actColor = when (rule.action) {
                        GeoIpAction.DIRECT -> OmniEmerald
                        GeoIpAction.PROXY -> OmniCyan
                        GeoIpAction.BLOCK -> OmniCrimson
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, actColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${rule.matchType}: ${rule.pattern}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Action: ${rule.action.label.uppercase()}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = actColor
                            )
                        }
                        Switch(checked = rule.enabled, onCheckedChange = { viewModel.toggleGeoIpRule(rule.id) })
                        IconButton(onClick = { viewModel.deleteGeoIpRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = OmniAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsReadoutCard(label: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
