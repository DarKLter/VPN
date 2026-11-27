package com.example.ui.modules

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalWifiConnectedNoInternet4
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AdvancedProfile
import com.example.model.BackgroundTheme
import com.example.model.ProtocolOptimizerChoice
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.model.VpnSkin
import com.example.service.KillSwitchBus
import com.example.service.ProtocolManagerState
import com.example.service.TunnelWatchdogBus
import com.example.ui.components.AutoConnectRulesCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsTab1UiAndTheme(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val s = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("8 VPN UI SKINS GALLERY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
        VpnSkin.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { skin ->
                    val selected = state.activeSkin == skin
                    val brand = Color(skin.brandColorHex)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) brand else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.selectSkin(skin) }
                            .testTag("settings_skin_card_${skin.id}"),
                        color = if (selected) brand.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(brand)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skin.displayName, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (selected) "Active Skin" else "Tap to switch",
                                    fontSize = 10.sp,
                                    color = if (selected) brand else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        SettingsSwitchRowShared("Night / Dark Mode", s.nightMode) {
            viewModel.updateSettings { it.copy(nightMode = !it.nightMode) }
        }
        SettingsSwitchRowShared("Mobile Frame Mode (412dp)", s.mobileFrameMode) {
            viewModel.toggleMobileFrameMode()
        }
        SettingsSwitchRowShared("Live Speed Notification Bar", s.showNotificationSpeedBar) {
            viewModel.updateSettings { it.copy(showNotificationSpeedBar = !it.showNotificationSpeedBar) }
        }

        Text("5 ANIMATED BACKGROUND THEMES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniGold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackgroundTheme.entries.forEach { bg ->
                val active = s.backgroundTheme == bg
                val previewColors = when (bg) {
                    BackgroundTheme.CYBER_GRID -> listOf(Color(0xFF071426), Color(0xFF00E5FF))
                    BackgroundTheme.WORLD_MAP -> listOf(Color(0xFF0A192F), Color(0xFF38BDF8))
                    BackgroundTheme.TOPOGRAPHIC -> listOf(Color(0xFF091B16), Color(0xFF10B981))
                    BackgroundTheme.GLASSMORPHISM -> listOf(Color(0xFF1D1138), Color(0xFFA78BFA))
                    BackgroundTheme.TACTICAL_HEX -> listOf(Color(0xFF1A1407), Color(0xFFF5B041))
                }
                Surface(
                    modifier = Modifier
                        .width(126.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (active) 2.dp else 1.dp,
                            color = if (active) previewColors[1] else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { viewModel.updateSettings { it.copy(backgroundTheme = bg) } },
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .background(Brush.horizontalGradient(previewColors))
                        )
                        Text(
                            bg.label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTab2Profiles(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    var editingProfile by remember { mutableStateOf<AdvancedProfile?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("SAVED ADVANCED PROFILES (${state.profiles.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                Text("Bundle Skin + Server + Protocol + SNI + DNS + Kill Switch", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = {
                    editingProfile = null
                    showProfileDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                modifier = Modifier.testTag("settings_new_profile_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("New", fontSize = 11.sp)
            }
        }

        state.profiles.forEach { prof ->
            val srv = state.servers.find { it.id == prof.serverId }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(prof.skin.brandColorHex).copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prof.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "${prof.skin.shortName} · ${srv?.flag ?: ""} ${srv?.name ?: prof.serverId} · ${prof.protocol.shortTag}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = OmniCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "SNI: ${prof.sni} • DNS: ${prof.dnsPreset} • KillSwitch: ${if (prof.killSwitch) "ON" else "OFF"} • Anti-DPI: ${if (prof.antiDpi) "ON" else "OFF"}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.selectSkin(prof.skin)
                                viewModel.applyProfile(prof, connectNow = true)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("activate_profile_${prof.id}")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("1-Tap Activate", fontSize = 11.sp)
                        }
                        IconButton(
                            onClick = {
                                editingProfile = prof
                                showProfileDialog = true
                            }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit profile", tint = OmniGold)
                        }
                        IconButton(
                            onClick = { viewModel.deleteProfile(prof.id) }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete profile", tint = OmniCrimson)
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        ProfileEditorDialog(
            initial = editingProfile,
            state = state,
            onDismiss = { showProfileDialog = false },
            onSave = { prof ->
                viewModel.saveOrUpdateProfile(prof)
                showProfileDialog = false
            }
        )
    }
}

@Composable
private fun ProfileEditorDialog(
    initial: AdvancedProfile?,
    state: VpnAppState,
    onDismiss: () -> Unit,
    onSave: (AdvancedProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var skin by remember { mutableStateOf(initial?.skin ?: state.activeSkin) }
    var protocol by remember { mutableStateOf(initial?.protocol ?: state.activeProtocol) }
    var sni by remember { mutableStateOf(initial?.sni ?: state.sniHost) }
    var dnsPreset by remember { mutableStateOf(initial?.dnsPreset ?: "Cloudflare 1.1.1.1") }
    var killSwitch by remember { mutableStateOf(initial?.killSwitch ?: state.settings.killSwitch) }
    var antiDpi by remember { mutableStateOf(initial?.antiDpi ?: state.modifiers.antiDpiFragment) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Advanced Profile" else "Edit Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    placeholder = { Text("e.g. PH Low-Ping Gaming") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Skin", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VpnSkin.entries.forEach { sk ->
                        FilterChip(selected = skin == sk, onClick = { skin = sk }, label = { Text(sk.shortName, fontSize = 10.sp) })
                    }
                }
                Text("Protocol", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TunnelProtocol.SSH, TunnelProtocol.VLESS, TunnelProtocol.VMESS, TunnelProtocol.HYSTERIA2, TunnelProtocol.SOFTETHER, TunnelProtocol.OPENVPN, TunnelProtocol.WIREGUARD).forEach { p ->
                        FilterChip(selected = protocol == p, onClick = { protocol = p }, label = { Text(p.shortTag, fontSize = 10.sp) })
                    }
                }
                OutlinedTextField(
                    value = sni,
                    onValueChange = { sni = it },
                    label = { Text("SNI Host") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dnsPreset,
                    onValueChange = { dnsPreset = it },
                    label = { Text("DNS Preset") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Kill Switch", fontSize = 12.sp)
                    Switch(checked = killSwitch, onCheckedChange = { killSwitch = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Anti-DPI Fragment", fontSize = 12.sp)
                    Switch(checked = antiDpi, onCheckedChange = { antiDpi = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = AdvancedProfile(
                        id = initial?.id ?: "prof-${System.currentTimeMillis()}",
                        name = name.trim().ifBlank { "${skin.shortName} ${protocol.shortTag} Profile" },
                        skin = skin,
                        serverId = initial?.serverId ?: state.selectedServerId,
                        protocol = protocol,
                        tweakId = initial?.tweakId ?: state.selectedTweakId,
                        sni = sni.ifBlank { state.sniHost },
                        remoteProxy = initial?.remoteProxy ?: state.remoteProxy,
                        payload = initial?.payload ?: state.customPayload,
                        dnsPreset = dnsPreset,
                        killSwitch = killSwitch,
                        antiDpi = antiDpi
                    )
                    onSave(saved)
                },
                colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
            ) { Text("Save Profile") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SettingsTab3TunnelPerformance(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val context = LocalContext.current
    val s = state.settings
    val w = state.watchdog
    val ks = state.killSwitchState
    val protocolMgrState by viewModel.protocolManagerState.collectAsStateWithLifecycle()
    val throttleThreshold by viewModel.throttleThresholdPercent.collectAsStateWithLifecycle()
    val throttle by viewModel.tunnelThrottleState.collectAsStateWithLifecycle()
    var optimizerDropdownExpanded by remember { mutableStateOf(false) }
    var udpgwInput by remember(s.udpgwPort) { mutableStateOf(s.udpgwPort.toString()) }
    val backoffPreview = remember(s.reconnectBaseDelaySec, s.maxReconnectAttempts) {
        TunnelWatchdogBus.formatBackoffPreview(s.reconnectBaseDelaySec, s.maxReconnectAttempts)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshVpnPermissionState()
    }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val granted = result.resultCode == Activity.RESULT_OK || viewModel.refreshVpnPermissionState()
        viewModel.setKillSwitchEnabled(enabled = granted, consentGranted = granted)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // === PROTOCOL OPTIMIZER (PROTOCOLMANAGER: WIREGUARD / OPENVPN / IKEV2) ===
        ProtocolOptimizerCard(
            selectedChoice = protocolMgrState.selectedChoice,
            activeProtocol = state.activeProtocol,
            managerState = protocolMgrState,
            expanded = optimizerDropdownExpanded,
            onExpandedChange = { optimizerDropdownExpanded = it },
            onSelectChoice = { choice ->
                optimizerDropdownExpanded = false
                viewModel.applyProtocolOptimizer(choice)
            },
            onReTuneOptimal = { viewModel.reTuneActiveProtocol() }
        )

        // === BATTERY-SAVING TUNNEL THROTTLE ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = when {
                        throttle.isThrottlingActive -> OmniGold.copy(alpha = 0.85f)
                        s.tunnelThrottleEnabled -> OmniEmerald.copy(alpha = 0.45f)
                        else -> Color(0xFF64748B).copy(alpha = 0.35f)
                    },
                    shape = RoundedCornerShape(14.dp)
                ),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            val throttleAccent = when {
                throttle.isThrottlingActive -> OmniGold
                s.tunnelThrottleEnabled -> OmniEmerald
                else -> Color(0xFF94A3B8)
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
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
                        Icon(
                            imageVector = Icons.Default.BatterySaver,
                            contentDescription = stringResource(R.string.cd_tunnel_throttle),
                            tint = throttleAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Battery-Saving Tunnel Throttle",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Reduces background handshake & probe frequency without disconnecting VPN",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = throttleAccent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = when {
                                throttle.isThrottlingActive -> "THROTTLING"
                                s.tunnelThrottleEnabled -> "AUTO STANDBY"
                                else -> "OFF"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = throttleAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Master Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Throttle on Low Battery / Power Saver", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Scales keepalive 3× and lowers ICMP probes (2s → 10s) to conserve battery",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = s.tunnelThrottleEnabled,
                        onCheckedChange = { viewModel.setTunnelThrottleEnabled(it) },
                        modifier = Modifier.testTag("settings_tunnel_throttle_switch")
                    )
                }

                // Low-Battery Threshold Slider (10% - 50%, bound to TunnelThrottleService StateFlow)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Low-Battery Trigger Threshold", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "≤ $throttleThreshold%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = throttleAccent
                        )
                    }
                    Slider(
                        value = throttleThreshold.toFloat().coerceIn(10f, 50f),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(10, 50)
                            viewModel.setTunnelThrottleBatteryThreshold(snapped)
                        },
                        valueRange = 10f..50f,
                        steps = 7,
                        enabled = s.tunnelThrottleEnabled,
                        modifier = Modifier.testTag("settings_tunnel_throttle_slider")
                    )
                }

                // Manual Force Eco-Throttle Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Force Eco-Throttle Now", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Immediately slow background handshakes even while above threshold or charging",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = s.tunnelThrottleManualForce,
                        onCheckedChange = { viewModel.setTunnelThrottleManualForce(it) },
                        modifier = Modifier.testTag("settings_tunnel_throttle_force_switch")
                    )
                }

                // Live Power & Cadence Telemetry Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Battery: ${throttle.batteryPercent}%${if (throttle.isCharging) " ⚡" else ""}${if (throttle.isSystemPowerSave) " • Saver" else ""}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = throttleAccent
                            )
                            Text(
                                text = "KA ${throttle.effectiveKeepAliveSec}s • Probe ${throttle.effectiveProbeIntervalSec}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniCyan
                            )
                        }
                        Text(
                            text = throttle.triggerReason,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // === NETWORK-LEVEL KILL SWITCH (ANDROID VPNSERVICE BLACKHOLE TUN) ===
        val ksAccent = when {
            ks.isTrafficBlocked -> OmniCrimson
            s.killSwitch && ks.vpnPermissionGranted -> OmniEmerald
            s.killSwitch -> OmniGold
            else -> Color(0xFF94A3B8)
        }
        val ksBadgeLabel = when {
            ks.isTrafficBlocked -> "TRAFFIC LOCKED"
            s.killSwitch && ks.vpnPermissionGranted -> "ARMED • TUN READY"
            s.killSwitch -> "CONSENT NEEDED"
            else -> "OFF"
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (ks.isTrafficBlocked) 1.5.dp else 1.dp,
                    color = ksAccent.copy(alpha = if (ks.isTrafficBlocked) 0.9f else 0.45f),
                    shape = RoundedCornerShape(14.dp)
                ),
            shape = RoundedCornerShape(14.dp),
            color = if (ks.isTrafficBlocked) Color(0xFF240A12) else MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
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
                        Icon(
                            imageVector = if (ks.isTrafficBlocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = ksAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                "Kill Switch (Network-Level Lock)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Android VpnService Blackhole TUN (0.0.0.0/0, ::/0)",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = ksAccent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = ksBadgeLabel,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = ksAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Primary Kill Switch Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Block All Internet on Drop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Forces OS to drop all non-tunnel traffic while reconnecting until recovery or manual unlock",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = s.killSwitch,
                        onCheckedChange = { enable ->
                            if (enable) {
                                val prepIntent = KillSwitchBus.prepareVpnIntent(context)
                                if (prepIntent != null) {
                                    vpnConsentLauncher.launch(prepIntent)
                                } else {
                                    viewModel.setKillSwitchEnabled(enabled = true, consentGranted = true)
                                }
                            } else {
                                viewModel.setKillSwitchEnabled(enabled = false, consentGranted = ks.vpnPermissionGranted)
                            }
                        },
                        modifier = Modifier.testTag("settings_tunnel_kill_switch")
                    )
                }

                // Enforcement Telemetry Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "VPN Consent: ${if (ks.vpnPermissionGranted) "GRANTED" else "PROMPT ON ENABLE"}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = if (ks.vpnPermissionGranted) OmniEmerald else OmniGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Blocked: ${ks.blockedPacketsCount} pkts",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = if (ks.isTrafficBlocked) OmniCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Lock State: ${ks.lockReason}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Active Emergency Unlock Button (shown whenever network is locked)
                if (ks.isTrafficBlocked) {
                    Button(
                        onClick = { viewModel.unlockKillSwitchAndDisconnect() },
                        colors = ButtonDefaults.buttonColors(containerColor = OmniCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_killswitch_unlock_btn")
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Unlock Internet & Disconnect", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // System Always-on VPN Settings Shortcut
                OutlinedButton(
                    onClick = { viewModel.openSystemVpnSettings() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_system_vpn_btn")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(15.dp), tint = OmniCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("Open Android Always-on VPN Settings", fontSize = 11.sp)
                }
            }
        }

        // === WI-FI & PUBLIC NETWORK AUTO-CONNECT RULES CARD ===
        AutoConnectRulesCard(
            state = state,
            onSetMasterEnabled = { viewModel.setAutoConnectRulesEnabled(it) },
            onSetUntrustedWifiEnabled = { viewModel.setAutoConnectUntrustedWifi(it) },
            onSetUntrustedWifiTarget = { mode, serverId -> viewModel.setUntrustedWifiTarget(mode, serverId) },
            onAddRule = { ssid, mode, serverId -> viewModel.addAutoConnectRule(ssid, mode, serverId) },
            onToggleRule = { viewModel.toggleAutoConnectRule(it) },
            onDeleteRule = { viewModel.deleteAutoConnectRule(it) },
            onTestRule = { viewModel.testAutoConnectRule(it) },
            onTestUntrustedRule = { viewModel.testUntrustedWifiRule() },
            onRefreshWifiStatus = { viewModel.refreshWifiAutoConnectStatus() }
        )

        // === SERVICE-BASED AUTO-RECONNECT & NETWORK WATCHDOG CARD ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    if (w.isReconnecting) OmniGold.copy(alpha = 0.65f) else OmniCyan.copy(alpha = 0.35f),
                    RoundedCornerShape(14.dp)
                ),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = null,
                            tint = if (w.isReconnecting) OmniGold else OmniEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                "Auto-Reconnect Watchdog Service",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "ConnectivityManager Foreground Monitor",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val statusColor = when {
                        w.isReconnecting -> OmniGold
                        w.serviceRunning -> OmniEmerald
                        else -> Color(0xFF94A3B8)
                    }
                    val statusText = when {
                        w.isReconnecting -> "RECONNECTING"
                        w.serviceRunning -> "ACTIVE"
                        else -> "STANDBY"
                    }
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = statusText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Live Telemetry Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Transport: ${w.networkTransport}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = OmniCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Recoveries: ${w.successfulRecoveries}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = OmniEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Status: ${w.lastEventReason}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Reconnect on Signal Drop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Restores tunnel automatically via persistent notification service",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = s.autoReconnect,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(autoReconnect = enabled) }
                        },
                        modifier = Modifier.testTag("settings_auto_reconnect_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reconnect on Wi-Fi ↔ Mobile Switch", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Detects carrier handoffs and re-authenticates sockets seamlessly",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = s.reconnectOnNetworkSwitch,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(reconnectOnNetworkSwitch = enabled) }
                        },
                        modifier = Modifier.testTag("settings_network_switch_toggle")
                    )
                }

                // Max Retries Chips
                Text("MAX RETRY ATTEMPTS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(3 to "3 Retries", 5 to "5 Retries", 10 to "10 Retries", 0 to "Unlimited").forEach { (limit, label) ->
                        FilterChip(
                            selected = s.maxReconnectAttempts == limit,
                            onClick = { viewModel.updateSettings { it.copy(maxReconnectAttempts = limit) } },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.testTag("watchdog_max_retries_$limit")
                        )
                    }
                }

                // Base Backoff Delay Chips + Schedule Preview
                Text("EXPONENTIAL BACKOFF BASE DELAY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 5).forEach { sec ->
                        FilterChip(
                            selected = s.reconnectBaseDelaySec == sec,
                            onClick = { viewModel.updateSettings { it.copy(reconnectBaseDelaySec = sec) } },
                            label = { Text("${sec}s", fontSize = 11.sp) },
                            modifier = Modifier.testTag("watchdog_backoff_${sec}s")
                        )
                    }
                }
                Text(
                    "Backoff Curve (max 30s): $backoffPreview",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = OmniGold
                )

                // On-Demand Service Test Triggers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.simulateSignalDrop() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("watchdog_sim_drop_btn")
                    ) {
                        Icon(
                            Icons.Default.SignalWifiConnectedNoInternet4,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = OmniGold
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Test Signal Drop", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { viewModel.simulateNetworkSwitch() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("watchdog_sim_switch_btn")
                    ) {
                        Icon(
                            Icons.Default.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = OmniCyan
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Test Net Switch", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        SettingsSwitchRowShared("CPU WakeLock (Keep Alive)", s.wakeLock) {
            viewModel.updateSettings { it.copy(wakeLock = !it.wakeLock) }
        }
        SettingsSwitchRowShared("TCP Fast Open (TFO)", s.tcpFastOpen) {
            viewModel.updateSettings { it.copy(tcpFastOpen = !it.tcpFastOpen) }
        }
        SettingsSwitchRowShared("Data Compression (LZ4/Zstd)", state.modifiers.dataCompression) {
            viewModel.updateModifiers { it.copy(dataCompression = !it.dataCompression) }
        }
        SettingsSwitchRowShared("Forward UDP (BadVPN UDPGW)", state.modifiers.forwardUdpGw) {
            viewModel.updateModifiers { it.copy(forwardUdpGw = !it.forwardUdpGw) }
        }

        // Custom MTU Slider (1280 - 1500)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Custom TUN MTU", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("${s.mtu} bytes", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = OmniCyan, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = s.mtu.toFloat().coerceIn(1280f, 1500f),
                    onValueChange = { v -> viewModel.setManualMtu(v.roundToInt()) },
                    valueRange = 1280f..1500f,
                    modifier = Modifier.testTag("settings_mtu_slider")
                )
            }
        }

        // Keep-Alive Interval + Buffers + UDPGW Port
        Text("KEEP-ALIVE INTERVAL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(15, 30, 45, 60).forEach { sec ->
                FilterChip(
                    selected = s.keepAliveSec == sec,
                    onClick = { viewModel.updateSettings { it.copy(keepAliveSec = sec) } },
                    label = { Text("${sec}s", fontSize = 11.sp) }
                )
            }
        }

        Text("SEND / RECEIVE SOCKET BUFFER (KB)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(32, 64, 128, 256).forEach { kb ->
                FilterChip(
                    selected = s.sendBufferKb == kb,
                    onClick = { viewModel.updateSettings { it.copy(sendBufferKb = kb, recvBufferKb = kb) } },
                    label = { Text("${kb} KB", fontSize = 11.sp) }
                )
            }
        }

        OutlinedTextField(
            value = udpgwInput,
            onValueChange = { txt ->
                udpgwInput = txt.filter(Char::isDigit).take(5)
                udpgwInput.toIntOrNull()?.takeIf { it in 1024..65535 }?.let { port ->
                    viewModel.updateSettings { it.copy(udpgwPort = port) }
                }
            },
            label = { Text("UDPGW Port (Default: 7300)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SettingsTab4AntiDpi(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val s = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsSwitchRowShared("Anti-DPI TLS Fragmentation", state.modifiers.antiDpiFragment) {
            viewModel.updateModifiers { it.copy(antiDpiFragment = !it.antiDpiFragment) }
        }
        SettingsSwitchRowShared("TLS Padding / Noise Injection", s.tlsPadding) {
            viewModel.updateSettings { it.copy(tlsPadding = !it.tlsPadding) }
        }
        SettingsSwitchRowShared("Mixed SNI Case Obfuscation", s.mixedSniCase) {
            viewModel.updateSettings { it.copy(mixedSniCase = !it.mixedSniCase) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = s.tlsFragmentLength,
                onValueChange = { v -> viewModel.updateSettings { it.copy(tlsFragmentLength = v) } },
                label = { Text("Fragment Length") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = s.tlsFragmentInterval,
                onValueChange = { v -> viewModel.updateSettings { it.copy(tlsFragmentInterval = v) } },
                label = { Text("Interval (ms)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Text("uTLS BROWSER FINGERPRINT SPOOFING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("chrome_124", "firefox_126", "safari_17", "ios_17", "randomized").forEach { fp ->
                FilterChip(
                    selected = s.utlsFingerprint == fp,
                    onClick = { viewModel.updateSettings { it.copy(utlsFingerprint = fp) } },
                    label = { Text(fp, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp) }
                )
            }
        }

        Text("HTTP RESPONSE PATCHING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniGold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("HTTP/1.1 200 OK", "HTTP/1.1 101 Switching Protocols").forEach { statusLine ->
                FilterChip(
                    selected = s.httpPatchStatusLine == statusLine,
                    onClick = { viewModel.updateSettings { it.copy(httpPatchStatusLine = statusLine) } },
                    label = { Text(statusLine, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp) }
                )
            }
        }
    }
}

@Composable
fun SettingsSwitchRowShared(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProtocolOptimizerCard(
    selectedChoice: ProtocolOptimizerChoice,
    activeProtocol: TunnelProtocol,
    managerState: ProtocolManagerState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectChoice: (ProtocolOptimizerChoice) -> Unit,
    onReTuneOptimal: () -> Unit
) {
    val accent = when (selectedChoice) {
        ProtocolOptimizerChoice.WIREGUARD -> OmniEmerald
        ProtocolOptimizerChoice.OPENVPN -> OmniCyan
        ProtocolOptimizerChoice.IKEV2 -> OmniGold
    }
    val isSynced = activeProtocol == selectedChoice.protocol

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (managerState.isRehandshaking) 1.5.dp else 1.dp,
                color = if (managerState.isRehandshaking) OmniGold.copy(alpha = 0.85f) else accent.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            ),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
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
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.cd_protocol_optimizer),
                        tint = if (managerState.isRehandshaking) OmniGold else accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Protocol Optimizer",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ProtocolManager auto-tunes MTU, port & keepalive with live re-handshake",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = (if (managerState.isRehandshaking) OmniGold else accent).copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (managerState.isRehandshaking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(10.dp),
                                strokeWidth = 1.5.dp,
                                color = OmniGold
                            )
                        }
                        Text(
                            text = if (managerState.isRehandshaking) "RE-HANDSHAKING" else selectedChoice.badge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (managerState.isRehandshaking) OmniGold else accent
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = onExpandedChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_protocol_optimizer_dropdown")
            ) {
                OutlinedTextField(
                    value = "${selectedChoice.displayName}  •  ${selectedChoice.transportSummary}",
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text("Restricted Network Protocol") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    ProtocolOptimizerChoice.entries.forEach { choice ->
                        val choiceAccent = when (choice) {
                            ProtocolOptimizerChoice.WIREGUARD -> OmniEmerald
                            ProtocolOptimizerChoice.OPENVPN -> OmniCyan
                            ProtocolOptimizerChoice.IKEV2 -> OmniGold
                        }
                        DropdownMenuItem(
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = choice.displayName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (choice == selectedChoice) choiceAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "MTU ${choice.recommendedMtu} • :${choice.recommendedPort}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = choiceAccent
                                        )
                                    }
                                    Text(
                                        text = choice.transportSummary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = choice.restrictedNetworkTip,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            onClick = { onSelectChoice(choice) },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                            modifier = Modifier.testTag("optimizer_option_${choice.name.lowercase()}")
                        )
                    }
                }
            }

            // Live Auto-Tuned Parameters Strip + Manual Override Reset
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MTU ${managerState.effectiveMtu} • Port ${managerState.effectivePort} • KA ${managerState.effectiveKeepAliveSec}s",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (managerState.hasManualOverride) OmniGold else accent
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (managerState.hasManualOverride) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = OmniCyan.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable(onClick = onReTuneOptimal)
                                        .testTag("settings_protocol_retune_btn")
                                ) {
                                    Text(
                                        text = "RE-TUNE",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OmniCyan,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    managerState.isRehandshaking -> "LIVE RE-BIND"
                                    managerState.hasManualOverride -> "CUSTOM"
                                    isSynced -> "ACTIVE"
                                    else -> "ENGINE: ${activeProtocol.shortTag}"
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    managerState.isRehandshaking || managerState.hasManualOverride -> OmniGold
                                    isSynced -> OmniEmerald
                                    else -> OmniGold
                                }
                            )
                        }
                    }
                    Text(
                        text = selectedChoice.restrictedNetworkTip,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

