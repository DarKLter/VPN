package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AutoConnectRule
import com.example.model.AutoConnectTargetMode
import com.example.model.ServerNode
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold

/**
 * Settings card for managing Wi-Fi SSID & Untrusted Public Network Auto-Connect Rules.
 * Uses zero-permission ConnectivityManager for untrusted/captive Wi-Fi detection and
 * opt-in foreground location permission strictly when the user wants live SSID matching.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoConnectRulesCard(
    state: VpnAppState,
    onSetMasterEnabled: (Boolean) -> Unit,
    onSetUntrustedWifiEnabled: (Boolean) -> Unit,
    onSetUntrustedWifiTarget: (AutoConnectTargetMode, String?) -> Unit,
    onAddRule: (ssidPattern: String, targetMode: AutoConnectTargetMode, targetServerId: String?) -> Unit,
    onToggleRule: (ruleId: String) -> Unit,
    onDeleteRule: (ruleId: String) -> Unit,
    onTestRule: (AutoConnectRule) -> Unit,
    onTestUntrustedRule: () -> Unit,
    onRefreshWifiStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val wifi = state.wifiAutoConnect
    var showAddDialog by remember { mutableStateOf(false) }
    var untrustedServerExpanded by remember { mutableStateOf(false) }
    var locationDeniedNote by remember { mutableStateOf(false) }

    val ssidPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationDeniedNote = !granted
        onRefreshWifiStatus()
    }

    val accent = when {
        !s.autoConnectRulesEnabled -> Color(0xFF94A3B8)
        wifi.isUntrustedPublic -> OmniGold
        wifi.isWifiConnected -> OmniEmerald
        else -> OmniCyan
    }

    val untrustedServer = state.servers.find { it.id == s.untrustedWifiTargetServerId }
        ?: state.servers.firstOrNull()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("settings_autoconnect_rules_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // === HEADER ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (wifi.isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiFind,
                        contentDescription = stringResource(R.string.cd_auto_connect_rules),
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                    Column {
                        Text(
                            text = "Auto-Connect Rules (Wi-Fi & Public)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Automatically connect VPN on matching SSIDs or public Wi-Fi",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (s.autoConnectRulesEnabled) {
                            "${s.autoConnectRules.count { it.enabled }} ACTIVE"
                        } else {
                            "PAUSED"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // === LIVE WI-FI TELEMETRY STRIP ===
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            wifi.isUntrustedPublic -> OmniGold
                                            wifi.isWifiConnected -> OmniEmerald
                                            else -> Color(0xFF94A3B8)
                                        }
                                    )
                            )
                            Text(
                                text = when {
                                    !wifi.isWifiConnected -> "Wi-Fi: Not Connected"
                                    !wifi.detectedSsid.isNullOrBlank() -> "SSID: ${wifi.detectedSsid}"
                                    wifi.ssidPermissionGranted -> "Wi-Fi Connected (SSID hidden by OS)"
                                    else -> "Wi-Fi Connected (Grant SSID Access)"
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (wifi.isWifiConnected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onRefreshWifiStatus,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("autoconnect_refresh_wifi_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_wifi_status),
                                tint = OmniCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = wifi.lastMatchSummary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (wifi.isCaptivePortal || wifi.isUntrustedPublic) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = OmniGold.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (wifi.isCaptivePortal) "CAPTIVE PORTAL" else "PUBLIC / UNTRUSTED",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OmniGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (!wifi.ssidPermissionGranted) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (locationDeniedNote) {
                                    "SSID access denied — Untrusted/Captive public Wi-Fi detection still active."
                                } else {
                                    "Android requires foreground Location permission to read live Wi-Fi SSID names."
                                },
                                fontSize = 9.sp,
                                color = if (locationDeniedNote) OmniGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    ssidPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("autoconnect_grant_ssid_perm_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = OmniCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text("Grant SSID", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // === MASTER ENGINE SWITCH ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Wi-Fi Auto-Connect Engine", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Triggers VPN automatically when joining any matched SSID or public Wi-Fi",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = s.autoConnectRulesEnabled,
                    onCheckedChange = onSetMasterEnabled,
                    modifier = Modifier.testTag("settings_autoconnect_master_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            // === UNTRUSTED / PUBLIC WI-FI GUARD ===
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Connect on Untrusted / Public Wi-Fi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Detects captive portals, open hotspots & unvalidated public Wi-Fi automatically",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = s.autoConnectUntrustedWifi,
                        enabled = s.autoConnectRulesEnabled,
                        onCheckedChange = onSetUntrustedWifiEnabled,
                        modifier = Modifier.testTag("settings_autoconnect_untrusted_switch")
                    )
                }

                if (s.autoConnectUntrustedWifi) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoConnectTargetMode.entries.forEach { mode ->
                            FilterChip(
                                selected = s.untrustedWifiTargetMode == mode,
                                enabled = s.autoConnectRulesEnabled,
                                onClick = {
                                    onSetUntrustedWifiTarget(
                                        mode,
                                        if (mode == AutoConnectTargetMode.SPECIFIC_SERVER) {
                                            s.untrustedWifiTargetServerId ?: state.servers.firstOrNull()?.id
                                        } else null
                                    )
                                },
                                label = { Text(mode.label, fontSize = 10.sp) },
                                modifier = Modifier.testTag("untrusted_target_${mode.name.lowercase()}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(
                            onClick = onTestUntrustedRule,
                            enabled = s.autoConnectRulesEnabled,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("autoconnect_test_untrusted_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = OmniGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Test", fontSize = 10.sp)
                        }
                    }

                    if (s.untrustedWifiTargetMode == AutoConnectTargetMode.SPECIFIC_SERVER) {
                        ExposedDropdownMenuBox(
                            expanded = untrustedServerExpanded,
                            onExpandedChange = {
                                if (s.autoConnectRulesEnabled) untrustedServerExpanded = !untrustedServerExpanded
                            }
                        ) {
                            OutlinedTextField(
                                value = untrustedServer?.let { "${it.flag} ${it.name} (${it.pingMs}ms)" } ?: "Select VPN server",
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text("Untrusted Wi-Fi Target Server", fontSize = 11.sp) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = untrustedServerExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("untrusted_server_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = untrustedServerExpanded,
                                onDismissRequest = { untrustedServerExpanded = false }
                            ) {
                                state.servers.forEach { srv ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${srv.flag} ${srv.name} — ${srv.city} (${srv.pingMs}ms)", fontSize = 12.sp)
                                        },
                                        onClick = {
                                            onSetUntrustedWifiTarget(AutoConnectTargetMode.SPECIFIC_SERVER, srv.id)
                                            untrustedServerExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            // === CUSTOM SSID RULES LIST ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CUSTOM WI-FI SSID RULES (${s.autoConnectRules.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniCyan
                    )
                    Text(
                        text = "Supports exact SSIDs or wildcards like Airport_Free*",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("autoconnect_add_rule_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.cd_add_autoconnect_rule),
                        tint = Color.Black,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add SSID", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }

            if (s.autoConnectRules.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "No custom Wi-Fi SSID rules yet. Tap Add SSID to auto-protect a network.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                s.autoConnectRules.forEach { rule ->
                    AutoConnectRuleRow(
                        rule = rule,
                        masterEnabled = s.autoConnectRulesEnabled,
                        servers = state.servers,
                        onToggle = { onToggleRule(rule.id) },
                        onTest = { onTestRule(rule) },
                        onDelete = { onDeleteRule(rule.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddAutoConnectRuleDialog(
            currentSsid = wifi.detectedSsid,
            servers = state.servers,
            onDismiss = { showAddDialog = false },
            onSave = { ssid, mode, serverId ->
                onAddRule(ssid, mode, serverId)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AutoConnectRuleRow(
    rule: AutoConnectRule,
    masterEnabled: Boolean,
    servers: List<ServerNode>,
    onToggle: () -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit
) {
    val targetServer = rule.targetServerId?.let { id -> servers.find { it.id == id } }
    val targetBadgeText = if (rule.targetMode == AutoConnectTargetMode.SMART_CONNECT) {
        "Smart Connect"
    } else {
        targetServer?.let { "${it.flag} ${it.city}" } ?: "Specific Server"
    }
    val targetColor = if (rule.targetMode == AutoConnectTargetMode.SMART_CONNECT) OmniGold else OmniCyan

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (rule.enabled && masterEnabled) targetColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = RoundedCornerShape(10.dp)
            )
            .testTag("autoconnect_rule_row_${rule.id}"),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = rule.ssidPattern,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (rule.targetMode == AutoConnectTargetMode.SMART_CONNECT) Icons.Default.Bolt else Icons.Default.Public,
                        contentDescription = null,
                        tint = targetColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = targetBadgeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = targetColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onTest,
                enabled = masterEnabled,
                modifier = Modifier.testTag("autoconnect_test_rule_${rule.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.cd_test_autoconnect_rule),
                    tint = OmniEmerald,
                    modifier = Modifier.size(18.dp)
                )
            }

            Switch(
                checked = rule.enabled,
                enabled = masterEnabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("autoconnect_toggle_rule_${rule.id}")
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("autoconnect_delete_rule_${rule.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.cd_delete_autoconnect_rule),
                    tint = OmniCrimson,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAutoConnectRuleDialog(
    currentSsid: String?,
    servers: List<ServerNode>,
    onDismiss: () -> Unit,
    onSave: (ssidPattern: String, targetMode: AutoConnectTargetMode, targetServerId: String?) -> Unit
) {
    var ssidInput by remember { mutableStateOf(currentSsid ?: "") }
    var targetMode by remember { mutableStateOf(AutoConnectTargetMode.SMART_CONNECT) }
    var selectedServerId by remember { mutableStateOf(servers.firstOrNull()?.id) }
    var serverMenuExpanded by remember { mutableStateOf(false) }

    val selectedServer = servers.find { it.id == selectedServerId } ?: servers.firstOrNull()
    val quickSuggestions = remember(currentSsid) {
        buildList {
            if (!currentSsid.isNullOrBlank()) add(currentSsid)
            add("Airport_Free*")
            add("Hotel_Guest*")
            add("Starbucks*")
            add("Mall_Free_WiFi")
        }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Add Wi-Fi Auto-Connect Rule", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ssidInput,
                    onValueChange = { ssidInput = it },
                    singleLine = true,
                    label = { Text("Wi-Fi SSID or Wildcard (*)") },
                    placeholder = { Text("e.g. Airport_Free* or Cafe_WiFi") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autoconnect_dialog_ssid_input")
                )

                Text(
                    text = "QUICK PRESETS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniCyan
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSuggestions.forEach { preset ->
                        val isLive = preset == currentSsid
                        FilterChip(
                            selected = ssidInput.equals(preset, ignoreCase = true),
                            onClick = { ssidInput = preset },
                            label = {
                                Text(
                                    text = if (isLive) "Current: $preset" else preset,
                                    fontSize = 10.sp
                                )
                            }
                        )
                    }
                }

                Text(
                    text = "TRIGGERED VPN TARGET",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutoConnectTargetMode.entries.forEach { mode ->
                        FilterChip(
                            selected = targetMode == mode,
                            onClick = { targetMode = mode },
                            label = { Text(mode.label, fontSize = 11.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("autoconnect_dialog_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                if (targetMode == AutoConnectTargetMode.SPECIFIC_SERVER) {
                    ExposedDropdownMenuBox(
                        expanded = serverMenuExpanded,
                        onExpandedChange = { serverMenuExpanded = !serverMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedServer?.let { "${it.flag} ${it.name} (${it.pingMs}ms)" } ?: "Select Server",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text("Target VPN Server") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = serverMenuExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("autoconnect_dialog_server_picker")
                        )
                        ExposedDropdownMenu(
                            expanded = serverMenuExpanded,
                            onDismissRequest = { serverMenuExpanded = false }
                        ) {
                            servers.forEach { srv ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${srv.flag} ${srv.name} — ${srv.city} (${srv.pingMs}ms)", fontSize = 12.sp)
                                    },
                                    onClick = {
                                        selectedServerId = srv.id
                                        serverMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Smart Connect will auto-ping your 3 closest regional hubs and connect to the fastest server.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = ssidInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            trimmed,
                            targetMode,
                            if (targetMode == AutoConnectTargetMode.SPECIFIC_SERVER) selectedServer?.id else null
                        )
                    }
                },
                enabled = ssidInput.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                modifier = Modifier.testTag("autoconnect_dialog_save_btn")
            ) {
                Text("Save Rule", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
