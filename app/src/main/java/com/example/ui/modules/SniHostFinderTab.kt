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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.GlobalServersCatalog
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.DohProvider
import com.example.utils.HostProbeStatus
import com.example.utils.NetworkProbeEngine
import com.example.utils.SniProbeResult
import com.example.viewmodel.VpnViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun SniHostFinderTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val scope = rememberCoroutineScope()
    var hostInput by remember {
        mutableStateOf("cloudflare.com\nwww.gstatic.com\nfastly.com\ncdn.jsdelivr.net")
    }
    var dohProvider by remember { mutableStateOf(DohProvider.CLOUDFLARE) }
    var isScanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableIntStateOf(0) }
    var scanTotal by remember { mutableIntStateOf(0) }
    var sortByLatency by remember { mutableStateOf(true) }
    var results by remember { mutableStateOf<List<SniProbeResult>>(emptyList()) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var autoConfigTarget by remember { mutableStateOf<SniProbeResult?>(null) }

    val sortedResults = remember(results, sortByLatency) {
        if (sortByLatency) {
            results.sortedWith(compareBy<SniProbeResult> { it.latencyMs ?: Int.MAX_VALUE }.thenBy { it.status.ordinal })
        } else {
            results.sortedWith(compareBy<SniProbeResult> { it.status.ordinal }.thenBy { it.latencyMs ?: Int.MAX_VALUE })
        }
    }

    val allOfflineOrFailed = results.isNotEmpty() && !isScanning && results.all { it.status == HostProbeStatus.UNREACHABLE }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Input + Presets + Resolver Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "ONLINE SNI & BUG HOST PROBE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniCyan
                            )
                            Text(
                                "Live DoH A/CNAME resolution + 4s HTTPS reachability timing",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 5 Curated CDN Preset Lists
                    Text(
                        "CURATED CDN PRESET LISTS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlobalServersCatalog.cdnDiagnosticPresets.forEach { preset ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    hostInput = preset.hosts.joinToString("\n")
                                    viewModel.notifyMessage("Loaded ${preset.name} (${preset.hosts.size} hosts)")
                                },
                                label = { Text("${preset.badge} · ${preset.name}", fontSize = 11.sp) }
                            )
                        }
                    }

                    // Multi-line Domain Input
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("Domains / SNI Hosts (one per line or comma-separated)") },
                        placeholder = { Text("cloudflare.com\nfastly.com\nwww.gstatic.com") },
                        minLines = 3,
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sni_host_batch_input")
                    )

                    // DoH Provider Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Resolver:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        DohProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = dohProvider == provider,
                                onClick = { dohProvider = provider },
                                label = { Text(provider.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Scan & Stop Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val hosts = hostInput
                                    .split("\n", ",", ";")
                                    .map { NetworkProbeEngine.sanitizeHost(it) }
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                if (hosts.isEmpty()) {
                                    viewModel.notifyMessage("Enter at least one valid domain")
                                    return@Button
                                }
                                scanJob?.cancel()
                                results = emptyList()
                                scanProgress = 0
                                scanTotal = hosts.size
                                isScanning = true
                                scanJob = scope.launch {
                                    for (h in hosts) {
                                        val res = NetworkProbeEngine.probeHost(h, dohProvider)
                                        results = results + res
                                        scanProgress++
                                    }
                                    isScanning = false
                                }
                            },
                            enabled = !isScanning,
                            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sni_run_live_scan_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isScanning) "Scanning $scanProgress/$scanTotal..." else "Run Live Scan", fontSize = 12.sp)
                        }

                        if (isScanning) {
                            OutlinedButton(
                                onClick = {
                                    scanJob?.cancel()
                                    isScanning = false
                                    viewModel.notifyMessage("Scan stopped ($scanProgress/$scanTotal)")
                                },
                                modifier = Modifier.testTag("sni_stop_scan_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop", fontSize = 12.sp)
                            }
                        } else if (results.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { sortByLatency = !sortByLatency },
                                modifier = Modifier.testTag("sni_sort_toggle_button")
                            ) {
                                Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (sortByLatency) "Sort: Ping" else "Sort: Status", fontSize = 11.sp)
                            }
                        }
                    }

                    if (isScanning && scanTotal > 0) {
                        LinearProgressIndicator(
                            progress = { scanProgress.toFloat() / scanTotal.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = OmniCyan
                        )
                    }
                }
            }
        }

        // Honest Offline Banner if all probes failed
        if (allOfflineOrFailed) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OmniAmber.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = OmniAmber.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.CloudOff, contentDescription = "Offline network", tint = OmniAmber)
                        Column {
                            Text(
                                "Offline / Network Unreachable",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = OmniAmber
                            )
                            Text(
                                "All live DoH & HTTPS probes returned network errors or timeouts. Verify internet connectivity and tap Run Live Scan again — OmniTunnel never fabricates fake latencies.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Active Tunnel Target Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Active SNI: ${state.sniHost.ifBlank { "None" }}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = OmniCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${results.size} probed",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Results Table Cards
        items(sortedResults, key = { it.hostname }) { item ->
            SniProbeResultCard(
                result = item,
                onAutoConfig = { autoConfigTarget = item }
            )
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    // 1-Click Auto-Config Dialog
    autoConfigTarget?.let { target ->
        SniAutoConfigDialog(
            result = target,
            onDismiss = { autoConfigTarget = null },
            onApplyStunnel = { connectNow ->
                viewModel.applyDiscoveredHostAsStunnelSni(target.hostname, connectNow)
                autoConfigTarget = null
            },
            onApplyWsPayload = { connectNow ->
                viewModel.applyDiscoveredHostAsWsPayload(target.hostname, connectNow)
                autoConfigTarget = null
            },
            onApplyXray = { connectNow ->
                viewModel.applyDiscoveredHostToXray(target.hostname, connectNow)
                autoConfigTarget = null
            }
        )
    }
}

@Composable
private fun SniProbeResultCard(
    result: SniProbeResult,
    onAutoConfig: () -> Unit
) {
    val badgeColor = when (result.status) {
        HostProbeStatus.ALIVE_CDN -> OmniEmerald
        HostProbeStatus.TLS_OK -> OmniCyan
        HostProbeStatus.UNREACHABLE -> OmniCrimson
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, badgeColor.copy(alpha = 0.38f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        result.hostname,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "CDN: ${result.cdnDetected} • TLS: ${if (result.tlsReachable) "Reachable" else "Failed"}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        result.status.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            Text(
                text = "IPs: ${result.resolvedIps.ifEmpty { listOf("No A record") }.take(3).joinToString(", ")}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (result.cnames.isNotEmpty()) {
                Text(
                    text = "CNAME: ${result.cnames.take(2).joinToString(" -> ")}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = OmniGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            result.errorNote?.let { err ->
                Text(
                    text = err,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = OmniCrimson
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = result.latencyMs?.let { "HTTPS Latency: ${it} ms" } ?: "Latency: Timeout / Offline",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (result.latencyMs != null) OmniEmerald else OmniCrimson
                )
                OutlinedButton(
                    onClick = onAutoConfig,
                    modifier = Modifier.testTag("sni_autoconfig_${result.hostname}")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Auto-Config", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SniAutoConfigDialog(
    result: SniProbeResult,
    onDismiss: () -> Unit,
    onApplyStunnel: (Boolean) -> Unit,
    onApplyWsPayload: (Boolean) -> Unit,
    onApplyXray: (Boolean) -> Unit
) {
    var connectImmediately by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("1-Click Auto-Config", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Target Host: ${result.hostname} (${result.cdnDetected})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = OmniCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Connect immediately after apply", fontSize = 12.sp)
                    Switch(
                        checked = connectImmediately,
                        onCheckedChange = { connectImmediately = it }
                    )
                }
                Button(
                    onClick = { onApplyStunnel(connectImmediately) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autoconfig_apply_stunnel")
                ) {
                    Text("Apply as Stunnel SNI Host", fontSize = 12.sp)
                }
                Button(
                    onClick = { onApplyWsPayload(connectImmediately) },
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autoconfig_apply_ws_payload")
                ) {
                    Text("Apply into WebSocket Payload", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { onApplyXray(connectImmediately) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autoconfig_apply_xray")
                ) {
                    Text("Apply to V2Ray/Xray SNI & Host", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
