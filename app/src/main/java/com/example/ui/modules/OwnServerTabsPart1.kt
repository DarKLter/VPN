package com.example.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.OwnServerEngines
import com.example.utils.SoftEtherRpcResult
import com.example.viewmodel.VpnViewModel
import kotlinx.coroutines.launch

@Composable
fun RemoteJsonSyncTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val scope = rememberCoroutineScope()
    var appDetailsUrl by remember { mutableStateOf("https://panel.omnitunnel.net/api/appdetails.json") }
    var fileDetailsUrl by remember { mutableStateOf("https://panel.omnitunnel.net/api/filedetails.json") }
    var appDetailsJson by remember { mutableStateOf(OwnServerEngines.sampleAppDetailsJson) }
    var fileDetailsJson by remember { mutableStateOf(OwnServerEngines.sampleFileDetailsJson) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncStatus by remember { mutableStateOf("Ready — edit JSON or enter your web server URLs to sync.") }
    var syncWasLive by remember { mutableStateOf<Boolean?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Update Available Preview Banner when synced version != 1.0.0
        state.remoteUpdateInfo?.let { upd ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OmniGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = OmniGold.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = OmniGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "${upd.title} (v${upd.version})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = OmniGold
                            )
                            Text(
                                "Size: ${upd.size} • Ads: ${if (upd.adsEnabled) "ON" else "OFF"}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(onClick = { viewModel.openRemoteUpdateModal() }) {
                        Text("Preview", fontSize = 11.sp)
                    }
                }
            }
        }

        // URL Inputs Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("REMOTE JSON PANEL (ICS-OPENVPN STD)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                    OutlinedButton(
                        onClick = {
                            appDetailsJson = OwnServerEngines.sampleAppDetailsJson
                            fileDetailsJson = OwnServerEngines.sampleFileDetailsJson
                            syncStatus = "Loaded sample appdetails.json & filedetails.json"
                            viewModel.notifyMessage("Sample Remote Panel loaded")
                        },
                        modifier = Modifier.testTag("load_sample_remote_panel_btn")
                    ) {
                        Text("Load Sample", fontSize = 10.sp)
                    }
                }

                OutlinedTextField(
                    value = appDetailsUrl,
                    onValueChange = { appDetailsUrl = it },
                    label = { Text("appdetails.json URL") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fileDetailsUrl,
                    onValueChange = { fileDetailsUrl = it },
                    label = { Text("filedetails.json URL") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (isSyncing) return@Button
                            isSyncing = true
                            scope.launch {
                                val appRes = OwnServerEngines.fetchRemoteTextOrFallback(appDetailsUrl, appDetailsJson)
                                val fileRes = OwnServerEngines.fetchRemoteTextOrFallback(fileDetailsUrl, fileDetailsJson)
                                appDetailsJson = appRes.content
                                fileDetailsJson = fileRes.content
                                syncWasLive = appRes.usedLiveHttp && fileRes.usedLiveHttp
                                syncStatus = appRes.statusMessage
                                OwnServerEngines.parseRemotePanel(appDetailsJson, fileDetailsJson)
                                    .onSuccess { parsed ->
                                        viewModel.applyRemotePanelSync(
                                            parsed,
                                            if (syncWasLive == true) "LIVE HTTP" else "Local Simulator"
                                        )
                                    }
                                    .onFailure { err ->
                                        syncStatus = "JSON Parse Error: ${err.message}"
                                        viewModel.notifyMessage("Invalid JSON: ${err.message}")
                                    }
                                isSyncing = false
                            }
                        },
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remote_json_sync_btn")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Syncing...", fontSize = 11.sp)
                        } else {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync From Server", fontSize = 11.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            OwnServerEngines.parseRemotePanel(appDetailsJson, fileDetailsJson)
                                .onSuccess { parsed ->
                                    syncWasLive = false
                                    syncStatus = "Pushed local JSON edits -> ${parsed.servers.size} nodes & ${parsed.blockedPackages.size} blocked apps"
                                    viewModel.applyRemotePanelSync(parsed, "Local Push")
                                }
                                .onFailure { err ->
                                    syncStatus = "JSON Error: ${err.message}"
                                    viewModel.notifyMessage("Fix JSON syntax before pushing")
                                }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remote_json_push_btn")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Push Local Edits", fontSize = 11.sp)
                    }
                }

                val statusTint = when (syncWasLive) {
                    true -> OmniEmerald
                    false -> OmniAmber
                    null -> OmniCyan
                }
                Text(
                    syncStatus,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = statusTint
                )
            }
        }

        // Interactive JSON Editors
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("appdetails.json (ads, update, blocked, free)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)
                OutlinedTextField(
                    value = appDetailsJson,
                    onValueChange = { appDetailsJson = it },
                    minLines = 6,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appdetails_json_editor")
                )
                Text("filedetails.json (indexed .ovpn profiles)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                OutlinedTextField(
                    value = fileDetailsJson,
                    onValueChange = { fileDetailsJson = it },
                    minLines = 5,
                    maxLines = 10,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SoftEtherRpcTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var endpoint by remember { mutableStateOf("https://your-vps.omnitunnel.net:5555/api") }
    var virtualHub by remember { mutableStateOf(state.protocolConfigs.softEther.virtualHub.ifBlank { "DEFAULT" }) }
    var adminPassword by remember { mutableStateOf("SoftEtherAdmin2026") }

    val methods = remember {
        listOf(
            "GetServerInfo",
            "EnumHub",
            "CreateHub",
            "EnumUser",
            "CreateUser",
            "EnumSession",
            "DisconnectSession",
            "EnableSecureNAT",
            "SetDDnsClient"
        )
    }
    var selectedMethod by remember { mutableStateOf("GetServerInfo") }
    var param1 by remember { mutableStateOf("omni_rpc_user") }
    var param2 by remember { mutableStateOf("SoftEther#2026") }
    var isRunning by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<SoftEtherRpcResult?>(null) }

    fun runRpc(methodToRun: String) {
        if (isRunning) return
        isRunning = true
        scope.launch {
            val res = OwnServerEngines.executeSoftEtherRpc(
                endpoint = endpoint,
                hubName = virtualHub,
                adminPassword = adminPassword,
                method = methodToRun,
                param1 = param1,
                param2 = param2
            )
            lastResult = res
            isRunning = false
            viewModel.notifyMessage(
                "${res.method} complete (${if (res.usedLiveHttp) "LIVE HTTP" else "LOCAL SIMULATOR"})"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Connection Panel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SOFTETHER HTML5 WEB ADMIN & JSON-RPC 2.0", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("Server JSON-RPC Endpoint") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = virtualHub,
                        onValueChange = { virtualHub = it },
                        label = { Text("Virtual Hub") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                    OutlinedTextField(
                        value = adminPassword,
                        onValueChange = { adminPassword = it },
                        label = { Text("Admin Password") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                }
                Button(
                    onClick = { runRpc("GetServerInfo") },
                    enabled = !isRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("softether_rpc_test_btn")
                ) {
                    Text(if (isRunning) "Executing JSON-RPC..." else "Test JSON-RPC Connection (GetServerInfo)", fontSize = 12.sp)
                }
            }
        }

        // Command Deck
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("JSON-RPC 2.0 COMMAND DECK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    methods.forEach { m ->
                        FilterChip(
                            selected = selectedMethod == m,
                            onClick = {
                                selectedMethod = m
                                param1 = when (m) {
                                    "CreateHub" -> "HUB_ULTRA"
                                    "CreateUser" -> "se_client_01"
                                    "DisconnectSession" -> "SID-OMNI-1001"
                                    "SetDDnsClient" -> "omnitunnel-hub.softether.net"
                                    else -> param1
                                }
                            },
                            label = { Text(m, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp) }
                        )
                    }
                }

                when (selectedMethod) {
                    "CreateHub", "DisconnectSession", "SetDDnsClient" -> {
                        val lbl = when (selectedMethod) {
                            "CreateHub" -> "New Virtual Hub Name"
                            "DisconnectSession" -> "Session ID (e.g. SID-OMNI-1001)"
                            else -> "Dynamic DNS Hostname"
                        }
                        OutlinedTextField(
                            value = param1,
                            onValueChange = { param1 = it },
                            label = { Text(lbl) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "CreateUser" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = param1,
                                onValueChange = { param1 = it },
                                label = { Text("Username") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = param2,
                                onValueChange = { param2 = it },
                                label = { Text("Password") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Button(
                    onClick = { runRpc(selectedMethod) },
                    enabled = !isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("softether_rpc_execute_btn")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Execute $selectedMethod", fontSize = 12.sp)
                }
            }
        }

        // Request & Response Console
        lastResult?.let { res ->
            val modeTint = if (res.usedLiveHttp) OmniEmerald else OmniAmber
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, modeTint.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(modeTint.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                if (res.usedLiveHttp) "LIVE HTTP" else "LOCAL SIMULATOR",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = modeTint
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(res.responseJson))
                                viewModel.notifyMessage("Copied JSON-RPC response")
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy JSON", fontSize = 11.sp)
                        }
                    }

                    Text(res.statusNote, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (res.createdUsername != null) {
                        Button(
                            onClick = {
                                viewModel.createFullVpnAccount(
                                    username = res.createdUsername,
                                    secret = param2.ifBlank { "SoftEther#2026" },
                                    serverId = state.selectedServerId,
                                    protocol = TunnelProtocol.SOFTETHER,
                                    validityDays = 30,
                                    quotaGb = 200,
                                    maxDevices = 3
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("softether_sync_user_to_portal_btn")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync '${res.createdUsername}' into Account Portal", fontSize = 12.sp)
                        }
                    }

                    Text("RAW JSON-RPC 2.0 REQUEST", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF05080F)
                    ) {
                        Text(
                            res.requestJson,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = Color(0xFF38BDF8),
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Text("FORMATTED JSON-RPC RESPONSE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniEmerald)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF05080F)
                    ) {
                        Text(
                            res.responseJson,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = OmniEmerald,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
