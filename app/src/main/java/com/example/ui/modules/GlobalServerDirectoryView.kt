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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.model.ServerCategory
import com.example.model.ServerNode
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.components.SignalStrengthBars
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel

private enum class ServerFilterTab(val label: String) {
    ALL("All"),
    FASTEST("Fastest"),
    FREE("Free Plug & Play"),
    VPNGATE("VPN Gate"),
    VIP("VIP"),
    GAMING("Gaming"),
    STREAMING("Streaming"),
    SECURE_CORE("Secure Core"),
    OWN("My Own Servers")
}

@Composable
fun GlobalServerDirectoryView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Geodesic Map & Smart Connect, 1 = Servers List
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ServerFilterTab.ALL) }
    var showAddServerDialog by remember { mutableStateOf(false) }

    val filteredServers = remember(state.servers, searchQuery, activeFilter) {
        val base = when (activeFilter) {
            ServerFilterTab.ALL -> state.servers
            ServerFilterTab.FASTEST -> state.servers.sortedBy { it.pingMs }.take(12)
            ServerFilterTab.FREE -> state.servers.filter { it.category == ServerCategory.FREE }
            ServerFilterTab.VPNGATE -> state.servers.filter { it.category == ServerCategory.VPNGATE }
            ServerFilterTab.VIP -> state.servers.filter { it.category == ServerCategory.VIP }
            ServerFilterTab.GAMING -> state.servers.filter { it.category == ServerCategory.GAMING }
            ServerFilterTab.STREAMING -> state.servers.filter { it.category == ServerCategory.STREAMING }
            ServerFilterTab.SECURE_CORE -> state.servers.filter { it.category == ServerCategory.SECURE_CORE }
            ServerFilterTab.OWN -> state.servers.filter { it.category == ServerCategory.OWN || it.isCustom }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) base
        else base.filter { srv ->
            srv.name.contains(q, true) ||
                srv.country.contains(q, true) ||
                srv.city.contains(q, true) ||
                srv.ip.contains(q, true) ||
                srv.host.contains(q, true) ||
                srv.protocols.any { it.shortTag.contains(q, true) || it.displayName.contains(q, true) }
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
                title = "Global Servers & Geodesic Map (${state.servers.size})",
                subtitle = "Smart Connect Auto-Ping • Geodesic Latency Arcs • 30+ Nodes",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }

        // === TOP VIEW MODE SWITCHER: GEODESIC MAP | SERVERS LIST ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                0 to ("Geodesic Map & Smart" to Icons.Default.Public),
                1 to ("Servers List (${state.servers.size})" to Icons.Default.FormatListBulleted)
            ).forEach { (idx, pair) ->
                val selected = viewMode == idx
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) OmniCyan.copy(alpha = 0.22f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (selected) OmniCyan.copy(alpha = 0.65f) else Color.Transparent,
                            shape = RoundedCornerShape(9.dp)
                        )
                        .clickable { viewMode = idx }
                        .padding(vertical = 8.dp, horizontal = 8.dp)
                        .testTag(if (idx == 0) "servers_tab_geodesic_map" else "servers_tab_list"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = pair.second,
                        contentDescription = null,
                        tint = if (selected) OmniCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = pair.first,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) OmniCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (viewMode == 0) {
            SmartConnectMapWorkspace(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )
        } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search country, city, IP, or protocol (e.g. Tokyo, VLESS)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_directory_search")
            )

            // 9 Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ServerFilterTab.entries.forEach { tab ->
                    val label = if (tab == ServerFilterTab.ALL) "All (${state.servers.size})" else tab.label
                    FilterChip(
                        selected = activeFilter == tab,
                        onClick = { activeFilter = tab },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            // Action Bar: Ping All, Auto-Select Best, + Add Custom Server
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { viewModel.pingAllServersStaggered() },
                    enabled = !state.isPingingAllServers,
                    colors = ButtonDefaults.buttonColors(containerColor = OmniCyan),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("server_ping_all_button")
                ) {
                    if (state.isPingingAllServers) {
                        CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(4.dp))
                        Text("Pinging...", fontSize = 11.sp, color = Color.Black)
                    } else {
                        Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.Black)
                        Spacer(Modifier.width(4.dp))
                        Text("Ping All", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = { viewModel.selectAutoBestPing() },
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("server_auto_best_button")
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Auto Best", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = { showAddServerDialog = true },
                    modifier = Modifier.testTag("server_add_custom_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Custom", fontSize = 11.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // VPN Gate Cache Strip
            if (activeFilter == ServerFilterTab.ALL || activeFilter == ServerFilterTab.VPNGATE) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OmniGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        color = OmniGold.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("VPN GATE PUBLIC RELAY DIRECTORY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniGold)
                                Text(
                                    "6 volunteer SoftEther/OpenVPN nodes • ${state.vpnGateCacheTimestamp}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.refreshVpnGateCache() },
                                modifier = Modifier.testTag("refresh_vpngate_cache_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Refresh", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            if (filteredServers.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            "No servers match your current search or filter.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(filteredServers, key = { it.id }) { node ->
                ServerDirectoryCard(
                    node = node,
                    isSelected = node.id == state.selectedServerId,
                    onSelect = { viewModel.selectServer(node.id) },
                    onConnect = { viewModel.connectToServer(node.id) }
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
        }
    }

    if (showAddServerDialog) {
        AddCustomServerDialog(
            onDismiss = { showAddServerDialog = false },
            onAdd = { name, country, code, city, host, ip, port, protocols ->
                viewModel.addCustomServer(name, country, code, city, host, ip, port, protocols)
                showAddServerDialog = false
            }
        )
    }
}

@Composable
private fun ServerDirectoryCard(
    node: ServerNode,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onConnect: () -> Unit
) {
    val categoryColor = when (node.category) {
        ServerCategory.VIP -> OmniGold
        ServerCategory.GAMING -> OmniCyan
        ServerCategory.SECURE_CORE -> Color(0xFF9C7AFF)
        ServerCategory.VPNGATE -> OmniAmber
        ServerCategory.STREAMING -> Color(0xFF38BDF8)
        ServerCategory.OWN -> OmniEmerald
        ServerCategory.FREE -> Color(0xFF94A3B8)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) OmniCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onSelect),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(node.flag, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                node.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(categoryColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(node.category.label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = categoryColor)
                            }
                        }
                        Text(
                            "${node.city}, ${node.country} • ${node.ip}:${node.port}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SignalStrengthBars(node.signalStrength)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${node.pingMs} ms",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = when {
                                node.pingMs < 50 -> OmniEmerald
                                node.pingMs < 100 -> OmniGold
                                else -> OmniAmber
                            }
                        )
                    }
                    Text(
                        "Load ${node.loadPercent}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { node.loadPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (node.loadPercent < 60) OmniEmerald else OmniAmber
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    node.protocols.take(5).joinToString(" · ") { it.shortTag } +
                        if (node.protocols.size > 5) " +${node.protocols.size - 5}" else "",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = OmniCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onConnect,
                    modifier = Modifier.testTag("connect_server_${node.id}")
                ) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Connect", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AddCustomServerDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String, String, Int, List<TunnelProtocol>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Singapore") }
    var countryCode by remember { mutableStateOf("SG") }
    var city by remember { mutableStateOf("Singapore") }
    var host by remember { mutableStateOf("") }
    var ip by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("443") }
    var selectedProtos by remember {
        mutableStateOf(setOf(TunnelProtocol.VLESS, TunnelProtocol.SSH, TunnelProtocol.HYSTERIA2))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom VPS Server", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Server Label") },
                    placeholder = { Text("My Ubuntu VPS #01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = countryCode,
                        onValueChange = { countryCode = it.uppercase().take(2) },
                        label = { Text("ISO") },
                        singleLine = true,
                        modifier = Modifier.width(72.dp)
                    )
                }
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Hostname / Domain") },
                    placeholder = { Text("vps.mydomain.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = ip,
                        onValueChange = { ip = it },
                        label = { Text("IP Address") },
                        placeholder = { Text("203.0.113.25") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.width(88.dp)
                    )
                }
                Text("Supported Protocols", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        TunnelProtocol.VLESS,
                        TunnelProtocol.VMESS,
                        TunnelProtocol.SSH,
                        TunnelProtocol.SOFTETHER,
                        TunnelProtocol.HYSTERIA2,
                        TunnelProtocol.OPENVPN,
                        TunnelProtocol.WIREGUARD
                    ).forEach { proto ->
                        val picked = proto in selectedProtos
                        FilterChip(
                            selected = picked,
                            onClick = {
                                selectedProtos = if (picked && selectedProtos.size > 1) {
                                    selectedProtos - proto
                                } else {
                                    selectedProtos + proto
                                }
                            },
                            label = { Text(proto.shortTag, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        name,
                        country,
                        countryCode,
                        city,
                        host,
                        ip,
                        port.toIntOrNull() ?: 443,
                        selectedProtos.toList()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
            ) {
                Text("Save Server")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
