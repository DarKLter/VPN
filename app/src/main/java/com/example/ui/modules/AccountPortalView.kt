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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModule
import com.example.model.ServerNode
import com.example.model.TunnelProtocol
import com.example.model.VpnAccount
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.QrCodeCanvas
import com.example.utils.UriParser
import com.example.viewmodel.VpnViewModel
import java.util.Locale

@Composable
fun AccountPortalView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    val clipboard = LocalClipboardManager.current

    var username by remember { mutableStateOf("") }
    var secretOrUuid by remember { mutableStateOf(UriParser.generateUuidV4()) }
    var selectedServerId by remember(state.selectedServerId) { mutableStateOf(state.selectedServerId) }
    var selectedProtocol by remember { mutableStateOf(TunnelProtocol.VLESS) }
    var validityDays by remember { mutableStateOf<Int?>(30) }
    var quotaGb by remember { mutableStateOf<Int?>(200) }
    var maxDevices by remember { mutableIntStateOf(3) }

    var showServerPicker by remember { mutableStateOf(false) }
    var qrPreviewAccount by remember { mutableStateOf<VpnAccount?>(null) }

    val selectedServer = state.servers.find { it.id == selectedServerId } ?: state.activeServer

    val portalProtocols = remember {
        listOf(
            TunnelProtocol.VLESS to "VLESS-Reality",
            TunnelProtocol.VMESS to "VMess-WS",
            TunnelProtocol.SSH to "SSH / Stunnel",
            TunnelProtocol.SOFTETHER to "SoftEther",
            TunnelProtocol.OPENVPN to "OpenVPN",
            TunnelProtocol.SHADOWSOCKS to "Shadowsocks-2022",
            TunnelProtocol.HYSTERIA2 to "Hysteria 2",
            TunnelProtocol.DNSTT to "DNSTT"
        )
    }

    val validityOptions = remember {
        listOf(3 to "3 Days", 7 to "7 Days", 30 to "30 Days", 90 to "90 Days", null to "Lifetime")
    }

    val quotaOptions = remember {
        listOf(50 to "50 GB", 200 to "200 GB", 1024 to "1 TB", null to "Unlimited")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.navigationBarsPadding() else Modifier)
    ) {
        if (!embedded) {
            ModuleHeaderBar(
                title = "VPN Account Creator & Portal",
                subtitle = "${state.accounts.size} provisioned accounts • 8 protocols & scannable QR URIs",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            // Account Generator Form Card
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
                        Text(
                            "CREATE OWN VPN ACCOUNT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = OmniGold
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            placeholder = { Text("e.g. vip_user_01") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_username_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = secretOrUuid,
                                onValueChange = { secretOrUuid = it },
                                label = { Text("Password / UUID v4") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("account_secret_input")
                            )
                            OutlinedButton(
                                onClick = { secretOrUuid = UriParser.generateUuidV4() },
                                modifier = Modifier.testTag("account_generate_uuid_button")
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = "Generate UUID v4", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("UUID", fontSize = 11.sp)
                            }
                        }

                        // Assign Server Picker Row
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, OmniCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .clickable { showServerPicker = true }
                                .testTag("account_server_picker_row"),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Storage, contentDescription = null, tint = OmniCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text("ASSIGN SERVER", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                                        Text(
                                            "${selectedServer?.flag ?: ""} ${selectedServer?.name ?: "Select Server"} (${selectedServer?.pingMs ?: 0}ms)",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text("Change", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                            }
                        }

                        // 8 Protocol Chips
                        Text("PROTOCOL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            portalProtocols.forEach { (proto, label) ->
                                FilterChip(
                                    selected = selectedProtocol == proto,
                                    onClick = { selectedProtocol = proto },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        // Validity Chips
                        Text("VALIDITY DURATION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            validityOptions.forEach { (days, label) ->
                                FilterChip(
                                    selected = validityDays == days,
                                    onClick = { validityDays = days },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        // Bandwidth Quota Chips
                        Text("BANDWIDTH QUOTA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quotaOptions.forEach { (gb, label) ->
                                FilterChip(
                                    selected = quotaGb == gb,
                                    onClick = { quotaGb = gb },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                        }

                        // Max Devices Stepper (1-10)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Max Concurrent Devices (1–10)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (maxDevices > 1) maxDevices-- },
                                    modifier = Modifier.testTag("account_devices_minus")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease devices")
                                }
                                Text(
                                    "$maxDevices",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = OmniCyan
                                )
                                IconButton(
                                    onClick = { if (maxDevices < 10) maxDevices++ },
                                    modifier = Modifier.testTag("account_devices_plus")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase devices")
                                }
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.createFullVpnAccount(
                                    username = username,
                                    secret = secretOrUuid,
                                    serverId = selectedServer?.id ?: "srv-sg-1",
                                    protocol = selectedProtocol,
                                    validityDays = validityDays,
                                    quotaGb = quotaGb,
                                    maxDevices = maxDevices
                                )
                                username = ""
                                secretOrUuid = UriParser.generateUuidV4()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_create_submit_button")
                        ) {
                            Text("Create VPN Account", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Active Accounts Section Header
            item {
                Text(
                    "LIVE PROVISIONED ACCOUNTS (${state.accounts.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniCyan,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Account Cards
            items(state.accounts, key = { it.id }) { account ->
                val srv = state.servers.find { it.id == account.serverId }
                AccountPortalCard(
                    account = account,
                    server = srv,
                    onCopyUri = {
                        clipboard.setText(AnnotatedString(account.uri))
                        viewModel.notifyMessage("Copied ${account.protocol.shortTag} URI for ${account.username}")
                    },
                    onShowQr = { qrPreviewAccount = account },
                    onConnect = { viewModel.connectUsingAccount(account) },
                    onRevoke = { viewModel.revokeVpnAccount(account.id) }
                )
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    // Server Picker Modal across all 30+ servers
    if (showServerPicker) {
        AlertDialog(
            onDismissRequest = { showServerPicker = false },
            title = { Text("Assign Server (${state.servers.size} Nodes)", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.servers, key = { it.id }) { srv ->
                        val picked = srv.id == selectedServerId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    1.dp,
                                    if (picked) OmniCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedServerId = srv.id
                                    showServerPicker = false
                                },
                            color = if (picked) OmniCyan.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${srv.flag} ${srv.name}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${srv.pingMs}ms",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = OmniEmerald
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showServerPicker = false }) { Text("Close") }
            }
        )
    }

    // Scannable QR Code Modal
    qrPreviewAccount?.let { acc ->
        AlertDialog(
            onDismissRequest = { qrPreviewAccount = null },
            title = {
                Text("${acc.username} · ${acc.protocol.shortTag} QR", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QrCodeCanvas(content = acc.uri, size = 200.dp)
                    Text(
                        acc.uri,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = OmniCyan,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(acc.uri))
                        viewModel.notifyMessage("Share URI copied to clipboard")
                    }
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy URI")
                }
            },
            dismissButton = {
                TextButton(onClick = { qrPreviewAccount = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AccountPortalCard(
    account: VpnAccount,
    server: ServerNode?,
    onCopyUri: () -> Unit,
    onShowQr: () -> Unit,
    onConnect: () -> Unit,
    onRevoke: () -> Unit
) {
    val limitMb = account.dataLimitGb?.times(1024.0)
    val usageRatio = if (limitMb != null && limitMb > 0) {
        (account.dataUsedMb / limitMb).toFloat().coerceIn(0f, 1f)
    } else 0.08f
    val usedGbStr = String.format(Locale.US, "%.2f GB", account.dataUsedMb / 1024.0)
    val quotaStr = account.dataLimitGb?.let { "$it GB" } ?: "Unlimited"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(account.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background((if (account.active) OmniEmerald else OmniCrimson).copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                if (account.active) "ACTIVE" else "EXPIRED",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (account.active) OmniEmerald else OmniCrimson
                            )
                        }
                    }
                    Text(
                        "${server?.flag ?: ""} ${server?.name ?: account.serverId} • Expires: ${account.expiresAt} • Max ${account.maxDevices} dev",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    account.protocol.shortTag,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = OmniGold
                )
            }

            // Data Usage Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Data Usage", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "$usedGbStr / $quotaStr",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = OmniCyan
                    )
                }
                LinearProgressIndicator(
                    progress = { usageRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (usageRatio < 0.8f) OmniEmerald else OmniAmber
                )
            }

            // Share URI Preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            ) {
                Text(
                    text = account.uri,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = OmniCyan,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(8.dp)
                )
            }

            // Action Buttons: Copy URI, QR, Connect, Revoke
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyUri,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Copy", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onShowQr,
                    modifier = Modifier.testTag("account_qr_${account.id}")
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = "Show QR Code", modifier = Modifier.size(16.dp))
                }
                Button(
                    onClick = onConnect,
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("account_connect_${account.id}")
                ) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Connect", fontSize = 11.sp)
                }
                IconButton(
                    onClick = onRevoke,
                    modifier = Modifier.testTag("account_revoke_${account.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Revoke account", tint = OmniCrimson)
                }
            }
        }
    }
}
