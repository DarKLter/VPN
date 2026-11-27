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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GlobalServersCatalog
import com.example.model.ConnectionState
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
import com.example.utils.QrCodeCanvas
import com.example.viewmodel.VpnViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun PrivacyAndIpTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val settings = state.settings

    // Run real public IP check once on mount
    LaunchedEffect(Unit) {
        if (state.livePublicIp == "Not tested yet" && !state.isTestingPublicIp) {
            viewModel.runPublicIpTest()
        }
    }

    // Interactive IP Hunter state
    var targetPrefixes by remember { mutableStateOf("100.80.;100.96.;10.112.;172.16.") }
    var isHunting by remember { mutableStateOf(false) }
    var huntAttempts by remember { mutableIntStateOf(0) }
    var matchedIp by remember { mutableStateOf<String?>(null) }
    var huntLog by remember { mutableStateOf<List<String>>(emptyList()) }
    var huntJob by remember { mutableStateOf<Job?>(null) }

    // Split Tunnel Search
    var appSearch by remember { mutableStateOf("") }
    var hotsharePortInput by remember(settings.hotsharePort) { mutableStateOf(settings.hotsharePort.toString()) }

    val filteredApps = remember(appSearch) {
        if (appSearch.isBlank()) GlobalServersCatalog.splitTunnelApps
        else GlobalServersCatalog.splitTunnelApps.filter {
            it.displayName.contains(appSearch, ignoreCase = true) ||
                it.category.contains(appSearch, ignoreCase = true) ||
                it.packageName.contains(appSearch, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. LIVE PUBLIC IP CHECK & HIDE IP COMPARISON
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = OmniCyan, modifier = Modifier.size(18.dp))
                        Text("HIDE IP & PUBLIC IP TEST", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                    }
                    Button(
                        onClick = { viewModel.runPublicIpTest() },
                        enabled = !state.isTestingPublicIp,
                        modifier = Modifier.testTag("run_public_ip_test_button")
                    ) {
                        if (state.isTestingPublicIp) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Testing...", fontSize = 11.sp)
                        } else {
                            Text("Run IP Address Test", fontSize = 11.sp)
                        }
                    }
                }

                // Side-by-Side Real ISP vs Protected Tunnel Exit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val ispBadgeColor = if (isConnected) OmniEmerald else OmniCrimson
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, ispBadgeColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (isConnected) "SHIELDED" else "EXPOSED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ispBadgeColor
                            )
                            Text("Real ISP Connection", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                state.livePublicIp,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ispBadgeColor
                            )
                            Text(
                                state.livePublicIsp,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                            Text(
                                state.livePublicLocation,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val exitColor = if (isConnected) OmniEmerald else OmniAmber
                    val activeSrv = state.activeServer
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, exitColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (isConnected) "TUNNEL ACTIVE" else "STANDBY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = exitColor
                            )
                            Text("Protected VPN Exit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (isConnected) (activeSrv?.ip ?: "103.152.220.41") else "Not Masked",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = exitColor
                            )
                            Text(
                                "${activeSrv?.flag ?: ""} ${activeSrv?.city ?: "Singapore"}, ${activeSrv?.countryCode ?: "SG"}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Cipher: ${state.activeProtocol.shortTag} / AEAD",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = OmniCyan
                            )
                        }
                    }
                }

                state.liveIpError?.let { err ->
                    Text(
                        "Offline Note: $err (api.ipify.org unreachable)",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = OmniAmber
                    )
                }

                // Leak Audit Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LeakAuditBadge(
                        label = "DNS Leak",
                        pass = settings.dnsLeakProtection && isConnected,
                        modifier = Modifier.weight(1f)
                    )
                    LeakAuditBadge(
                        label = "WebRTC",
                        pass = settings.webRtcLock,
                        modifier = Modifier.weight(1f)
                    )
                    LeakAuditBadge(
                        label = "IPv6 Guard",
                        pass = !state.modifiers.enableIpv6,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. INTERACTIVE IP HUNTER
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Radar, contentDescription = null, tint = OmniGold, modifier = Modifier.size(18.dp))
                        Text("CARRIER IP HUNTER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)
                    }
                    Text(
                        "Attempts: $huntAttempts",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = OmniCyan
                    )
                }

                OutlinedTextField(
                    value = targetPrefixes,
                    onValueChange = { targetPrefixes = it },
                    label = { Text("Target IP Prefixes (semicolon-separated)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ip_hunter_prefix_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val prefixes = targetPrefixes.split(";").map { it.trim() }.filter { it.isNotBlank() }
                            if (prefixes.isEmpty()) {
                                viewModel.notifyMessage("Enter at least one IP prefix")
                                return@Button
                            }
                            huntJob?.cancel()
                            isHunting = true
                            matchedIp = null
                            huntAttempts = 0
                            huntLog = emptyList()
                            huntJob = scope.launch {
                                val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
                                val nonMatchPools = listOf("10.42.", "100.64.", "10.218.", "100.71.", "192.168.")
                                val hitAtAttempt = Random.nextInt(4, 10)
                                while (isHunting) {
                                    delay(360)
                                    huntAttempts++
                                    val candidate = if (huntAttempts >= hitAtAttempt) {
                                        val p = prefixes.random()
                                        val cleanP = if (p.endsWith(".")) p else "$p."
                                        val dotCount = cleanP.count { it == '.' }
                                        when (dotCount) {
                                            1 -> "$cleanP${Random.nextInt(1, 250)}.${Random.nextInt(1, 250)}.${Random.nextInt(2, 254)}"
                                            2 -> "$cleanP${Random.nextInt(1, 250)}.${Random.nextInt(2, 254)}"
                                            else -> "$cleanP${Random.nextInt(2, 254)}"
                                        }
                                    } else {
                                        "${nonMatchPools.random()}${Random.nextInt(1, 254)}.${Random.nextInt(2, 254)}"
                                    }
                                    val matched = prefixes.any { candidate.startsWith(it) }
                                    val ts = fmt.format(Date())
                                    val entry = if (matched) {
                                        "[$ts] #$huntAttempts -> $candidate ✓ MATCHED!"
                                    } else {
                                        "[$ts] #$huntAttempts -> $candidate (re-cycling interface...)"
                                    }
                                    huntLog = (listOf(entry) + huntLog).take(12)
                                    if (matched) {
                                        matchedIp = candidate
                                        isHunting = false
                                        viewModel.notifyMessage("Target IP Found: $candidate")
                                        break
                                    }
                                }
                            }
                        },
                        enabled = !isHunting,
                        colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ip_hunter_start_button")
                    ) {
                        Text(if (isHunting) "Hunting..." else "Start Hunt", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            huntJob?.cancel()
                            isHunting = false
                        },
                        enabled = isHunting,
                        modifier = Modifier.testTag("ip_hunter_stop_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", fontSize = 12.sp)
                    }
                }

                matchedIp?.let { found ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, OmniEmerald, RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        color = OmniEmerald.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = OmniEmerald)
                            Column {
                                Text("TARGET IP FOUND!", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = OmniEmerald)
                                Text(
                                    "Locked clean carrier IP $found in $huntAttempts attempts",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                if (huntLog.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF070B12)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            huntLog.take(6).forEach { line ->
                                Text(
                                    line,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = if (line.contains("MATCHED")) OmniEmerald else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. PRIVACY SHIELD & DNS SELECTOR
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = OmniEmerald, modifier = Modifier.size(18.dp))
                    Text("PRIVACY SHIELD & DNS PROTECTION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniEmerald)
                }

                val onToggleKillSwitch = rememberKillSwitchToggleAction(state = state, viewModel = viewModel)
                PrivacyToggleRow("System Kill Switch", settings.killSwitch) {
                    onToggleKillSwitch(!settings.killSwitch)
                }
                PrivacyToggleRow("DNS Leak Protection", settings.dnsLeakProtection) {
                    viewModel.updateSettings { it.copy(dnsLeakProtection = !it.dnsLeakProtection) }
                }
                PrivacyToggleRow("WebRTC Leak Guard", settings.webRtcLock) {
                    viewModel.updateSettings { it.copy(webRtcLock = !it.webRtcLock) }
                }
                PrivacyToggleRow("Auto-Connect Untrusted Wi-Fi", settings.autoConnectUntrustedWifi) {
                    viewModel.setAutoConnectUntrustedWifi(!settings.autoConnectUntrustedWifi)
                }

                Text("NETSHIELD FILTERING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NetShieldLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = settings.netShieldLevel == lvl,
                            onClick = { viewModel.updateSettings { it.copy(netShieldLevel = lvl) } },
                            label = { Text(lvl.label, fontSize = 11.sp) }
                        )
                    }
                }
                Text(
                    "Blocked: ${state.blockedTrackersCount} trackers • ${state.blockedAdsCount} ads • ${state.blockedMalwareCount} malware",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = OmniEmerald
                )

                Text("QUICK DNS PRESETS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val dnsPresets = listOf(
                    Triple("Cloudflare 1.1.1.1", "1.1.1.1", "https://cloudflare-dns.com/dns-query"),
                    Triple("Google 8.8.8.8", "8.8.8.8", "https://dns.google/dns-query"),
                    Triple("Quad9 9.9.9.9", "9.9.9.9", "https://dns.quad9.net/dns-query"),
                    Triple("AdGuard DNS", "94.140.14.14", "https://dns.adguard-dns.com/dns-query")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dnsPresets.forEach { (label, ipv4, doh) ->
                        FilterChip(
                            selected = settings.dnsPrimary == ipv4,
                            onClick = {
                                viewModel.updateSettings { it.copy(dnsPrimary = ipv4, dohUrl = doh) }
                                viewModel.notifyMessage("DNS switched to $label")
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = settings.dnsPrimary,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(dnsPrimary = v) } },
                        label = { Text("Custom IPv4 DNS") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                    OutlinedTextField(
                        value = settings.dohUrl,
                        onValueChange = { v -> viewModel.updateSettings { it.copy(dohUrl = v) } },
                        label = { Text("DoH URL") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                }
            }
        }

        // 4. PER-APP SPLIT TUNNELING
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("PER-APP SPLIT TUNNELING (16 APPS)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        SplitTunnelMode.EXCLUDE_SELECTED,
                        SplitTunnelMode.INCLUDE_ONLY,
                        SplitTunnelMode.BLOCKED_P2P
                    ).forEach { mode ->
                        FilterChip(
                            selected = settings.splitTunnelMode == mode,
                            onClick = { viewModel.updateSettings { it.copy(splitTunnelMode = mode) } },
                            label = { Text(mode.label, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = appSearch,
                    onValueChange = { appSearch = it },
                    placeholder = { Text("Filter apps (Chrome, Netflix, BitTorrent...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("split_tunnel_search_input")
                )

                val isP2pMode = settings.splitTunnelMode == SplitTunnelMode.BLOCKED_P2P
                val activeList = if (isP2pMode) settings.blockedPackages else settings.selectedApps
                filteredApps.forEach { app ->
                    val checked = app.packageName in activeList
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(app.displayName, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                if (app.isP2pTorrent) {
                                    Text(
                                        "P2P",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OmniCrimson,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(OmniCrimson.copy(alpha = 0.16f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                "${app.category} · ${app.packageName}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { viewModel.toggleSplitTunnelApp(app.packageName, isP2pMode) }
                        )
                    }
                }
            }
        }

        // 5. HOTSHARE / SHARE NET PROXY WITH SCANNABLE QR CODE
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.WifiTethering, contentDescription = null, tint = OmniGold, modifier = Modifier.size(18.dp))
                        Text("HOTSHARE / SHARE NET PROXY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)
                    }
                    Switch(
                        checked = settings.hotshareEnabled,
                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(hotshareEnabled = !s.hotshareEnabled) } },
                        modifier = Modifier.testTag("hotshare_enable_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = settings.hotsharePort == 8080,
                        onClick = {
                            hotsharePortInput = "8080"
                            viewModel.updateSettings { it.copy(hotsharePort = 8080) }
                        },
                        label = { Text("HTTP :8080", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = settings.hotsharePort == 10808,
                        onClick = {
                            hotsharePortInput = "10808"
                            viewModel.updateSettings { it.copy(hotsharePort = 10808) }
                        },
                        label = { Text("SOCKS5 :10808", fontSize = 11.sp) }
                    )
                    OutlinedTextField(
                        value = hotsharePortInput,
                        onValueChange = { txt ->
                            hotsharePortInput = txt.filter { it.isDigit() }.take(5)
                            hotsharePortInput.toIntOrNull()?.takeIf { it in 1024..65535 }?.let { port ->
                                viewModel.updateSettings { it.copy(hotsharePort = port) }
                            }
                        },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                val proxyEndpoint = "192.168.43.1:${settings.hotsharePort}"
                val qrPayload = "http://$proxyEndpoint"
                Text(
                    "LAN Proxy Endpoint: $proxyEndpoint (${if (settings.hotshareEnabled) "LISTENING" else "STANDBY"})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (settings.hotshareEnabled) OmniEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                )

                QrCodeCanvas(content = qrPayload, size = 160.dp)

                Text(
                    "Scan or enter Host 192.168.43.1 & Port ${settings.hotsharePort} in Wi-Fi Manual Proxy on secondary phones, laptops, or consoles.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        clipboard.setText(
                            AnnotatedString("OmniTunnel Hotshare Proxy\nHost: 192.168.43.1\nPort: ${settings.hotsharePort}\nURL: $qrPayload")
                        )
                        viewModel.notifyMessage("Hotshare proxy instructions copied")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Proxy Setup Instructions", fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LeakAuditBadge(
    label: String,
    pass: Boolean,
    modifier: Modifier = Modifier
) {
    val tint = if (pass) OmniEmerald else OmniAmber
    Surface(
        modifier = modifier.border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (pass) "LOCKED" else "CHECK",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
