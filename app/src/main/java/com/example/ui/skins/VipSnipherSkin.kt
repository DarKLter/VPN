package com.example.ui.skins

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.ActiveModule
import com.example.model.ConnectionState
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.components.BandwidthSparklineCanvas
import com.example.ui.components.SkinBackgroundBackdrop
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.modules.ConfigVaultView
import com.example.ui.modules.LiveLogConsoleView
import com.example.ui.modules.OwnServerPanelView
import com.example.ui.modules.PayloadStudioView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VipSnipherPalette
import com.example.viewmodel.VpnViewModel

@Composable
fun VipSnipherSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) VipSnipherPalette.Background else VipSnipherPalette.LightBackground
    val cardColor = if (isDark) VipSnipherPalette.CarbonCard else VipSnipherPalette.LightCarbonCard
    val textPrimary = if (isDark) Color(0xFFFDF8EE) else Color(0xFF1A1610)
    val textMuted = if (isDark) VipSnipherPalette.MutedText else Color(0xFF5A5347)

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val bottomTabs = listOf("CONNECT", "PAYLOAD", "UNLOCKER", "SERVER", "LOGS")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        SkinBackgroundBackdrop(
            theme = state.settings.backgroundTheme,
            accentColor = VipSnipherPalette.Gold,
            isDark = isDark,
            showRadarSweep = true
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // === TOP BAR ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF111018))
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = VipSnipherPalette.Gold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "SOLAR APEX",
                        color = VipSnipherPalette.Gold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp
                    )
                }

                IconButton(
                    onClick = { viewModel.syncOnlineConfigs() },
                    modifier = Modifier.testTag("vip_cloud_update_btn")
                ) {
                    Icon(
                        Icons.Default.CloudDownload,
                        contentDescription = stringResource(R.string.cd_sync_configs),
                        tint = VipSnipherPalette.Gold
                    )
                }
                IconButton(
                    onClick = {
                        viewModel.runSpeedTest()
                        viewModel.navigateModule(ActiveModule.SPEED_AND_LOGS)
                    },
                    modifier = Modifier.testTag("vip_speed_btn")
                ) {
                    Icon(
                        Icons.Default.Speed,
                        contentDescription = stringResource(R.string.cd_speed_test),
                        tint = VipSnipherPalette.Crimson
                    )
                }
                IconButton(
                    onClick = { viewModel.navigateModule(ActiveModule.SETTINGS) },
                    modifier = Modifier.testTag("vip_settings_btn")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = Color.White
                    )
                }
            }

            // === TAB CONTENT ===
            Box(modifier = Modifier.weight(1f)) {
                when (selectedBottomTab) {
                    0 -> VipSnipherConnectTab(
                        state = state,
                        viewModel = viewModel,
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textMuted = textMuted,
                        isDark = isDark
                    )
                    1 -> PayloadStudioView(state = state, viewModel = viewModel, embedded = true)
                    2 -> ConfigVaultView(state = state, viewModel = viewModel, embedded = true)
                    3 -> OwnServerPanelView(state = state, viewModel = viewModel, embedded = true)
                    4 -> LiveLogConsoleView(state = state, viewModel = viewModel, embedded = true)
                }
            }

            // === BOTTOM TABS ===
            NavigationBar(
                containerColor = if (isDark) Color(0xFF0E0E16) else Color.White,
                modifier = Modifier.navigationBarsPadding()
            ) {
                bottomTabs.forEachIndexed { idx, label ->
                    NavigationBarItem(
                        selected = selectedBottomTab == idx,
                        onClick = { selectedBottomTab = idx },
                        icon = {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (selectedBottomTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedBottomTab == idx) VipSnipherPalette.Gold else textMuted,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VipSnipherConnectTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    isDark: Boolean
) {
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING
    val pulseTransition = rememberInfiniteTransition(label = "vipPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isConnected || isConnecting) 1.06f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val coreAccent = when {
        isConnected -> VipSnipherPalette.Emerald
        isConnecting -> VipSnipherPalette.Crimson
        else -> VipSnipherPalette.Gold
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // === VIP RADAR POWER CORE ===
        Box(
            modifier = Modifier
                .size(172.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            coreAccent.copy(alpha = 0.25f),
                            Color(0xFF14121B)
                        )
                    )
                )
                .border(3.dp, coreAccent, CircleShape)
                .clickable { viewModel.toggleConnection() }
                .testTag("vip_radar_core_btn"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_connect_tunnel),
                    tint = coreAccent,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.connectionState.label,
                    color = coreAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = state.activeProtocol.shortTag,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1200),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(VipSnipherPalette.Gold)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Masked IP & Real-time throughput summary
        Text(
            text = "IP: ${state.maskedIp}  •  ${formatDuration(state.sessionDurationSec)}",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = if (isConnected) VipSnipherPalette.Emerald else textMuted
        )

        // === VIP SERVER SELECTOR + AUTO BEST PING ===
        val server = state.activeServer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, VipSnipherPalette.BorderGold, RoundedCornerShape(12.dp))
                    .clickable { viewModel.openModal(ActiveModal.ServerPicker) }
                    .testTag("vip_server_selector_card"),
                color = cardColor
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(server?.flag ?: "🌐", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("VIP NODE", fontSize = 9.sp, color = VipSnipherPalette.Gold, fontWeight = FontWeight.Bold)
                        Text(
                            server?.name ?: "Select",
                            color = textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "${server?.pingMs ?: 0}ms",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = VipSnipherPalette.Emerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = { viewModel.selectAutoBestPing() },
                modifier = Modifier
                    .height(58.dp)
                    .testTag("vip_auto_best_ping_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VipSnipherPalette.Gold)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF1A1200), modifier = Modifier.size(16.dp))
                    Text("Best Ping", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1200))
                }
            }
        }

        // === PROTOCOL & MODE PRESET SELECTOR ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, VipSnipherPalette.BorderGold, RoundedCornerShape(12.dp))
                .clickable { viewModel.openModal(ActiveModal.TweakPresetPicker) }
                .testTag("vip_preset_selector_card"),
            color = cardColor
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PROTOCOL & MODE PRESET", fontSize = 9.sp, color = VipSnipherPalette.Gold, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${state.activeTweak?.name ?: "Custom"} (${state.activeProtocol.displayName})",
                        color = textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = VipSnipherPalette.Gold)
            }
        }

        // === INLINE QUICK-TOGGLE PILLS ===
        val mods = state.modifiers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VipPill("Custom Payload", mods.usePayload) {
                viewModel.updateModifiers { it.copy(usePayload = !it.usePayload) }
            }
            VipPill("SSL/TLS SNI", mods.useTlsStunnel) {
                viewModel.updateModifiers { it.copy(useTlsStunnel = !it.useTlsStunnel) }
            }
            VipPill("V2Ray/Xray", state.activeProtocol == TunnelProtocol.VLESS || state.activeProtocol == TunnelProtocol.VMESS) {
                viewModel.setProtocol(
                    if (state.activeProtocol == TunnelProtocol.VLESS) TunnelProtocol.SSH else TunnelProtocol.VLESS
                )
            }
            VipPill("Auto-Ping", state.settings.autoReconnect) {
                viewModel.updateSettings { it.copy(autoReconnect = !it.autoReconnect) }
            }
            VipPill("Anti-DPI", mods.antiDpiFragment) {
                viewModel.updateModifiers { it.copy(antiDpiFragment = !it.antiDpiFragment) }
            }
        }

        // === LIVE MINI-CONSOLE & BANDWIDTH SPARKLINE ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, VipSnipherPalette.BorderGold, RoundedCornerShape(12.dp)),
            color = cardColor
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("LIVE TELEMETRY SPARKLINE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = VipSnipherPalette.Gold)
                    Text(
                        "↓ ${formatSpeed(state.downloadKbps)}  ↑ ${formatSpeed(state.uploadKbps)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = VipSnipherPalette.Emerald
                    )
                }
                Spacer(Modifier.height(6.dp))
                BandwidthSparklineCanvas(
                    samples = state.bandwidthHistory,
                    downloadColor = VipSnipherPalette.Gold,
                    uploadColor = VipSnipherPalette.Crimson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF08080D) else Color(0xFFF3EFE6))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    state.logs.takeLast(4).forEach { log ->
                        Text(
                            text = "[${log.timestamp}] ${log.level.tag}: ${log.message}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (isDark) Color(0xFFFCE7B2) else Color(0xFF2B251C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = VipSnipherPalette.Gold,
            selectedLabelColor = Color(0xFF1A1200)
        )
    )
}
