package com.example.ui.skins

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModule
import com.example.model.BackgroundTheme
import com.example.model.ConnectionState
import com.example.model.SecureCoreHub
import com.example.model.VpnAppState
import com.example.ui.components.BandwidthSparklineCanvas
import com.example.ui.components.SkinBackgroundBackdrop
import com.example.ui.components.WorldMapCanvas
import com.example.ui.components.WorldMapTheme
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.modules.LiveLogConsoleView
import com.example.ui.modules.PayloadStudioView
import com.example.ui.modules.ServersDirectoryView
import com.example.ui.modules.SettingsWorkspaceView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StrongholdPalette
import com.example.viewmodel.VpnViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StrongholdVpnSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) StrongholdPalette.CarbonMatte else StrongholdPalette.LightCanvas
    val cardColor = if (isDark) StrongholdPalette.Gunmetal else StrongholdPalette.LightCard
    val textPrimary = if (isDark) Color(0xFFEBF4F0) else Color(0xFF0E1614)
    val textMuted = if (isDark) StrongholdPalette.Muted else Color(0xFF475A55)

    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING
    val statusColor = when {
        isConnected -> StrongholdPalette.ArmoredEmerald
        isConnecting -> StrongholdPalette.TacticalAmber
        else -> StrongholdPalette.AlertCrimson
    }

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val bottomTabs = listOf("Armor Core", "Servers", "Studio", "Logs", "Settings")

    val pulseTransition = rememberInfiniteTransition(label = "strongholdLed")
    val ledAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "ledAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        SkinBackgroundBackdrop(
            theme = BackgroundTheme.TACTICAL_HEX,
            accentColor = if (isConnected) StrongholdPalette.ArmoredEmerald else StrongholdPalette.TacticalAmber,
            isDark = isDark
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // === EXACT TOP BAR ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF10161D))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = StrongholdPalette.ArmoredEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "AEGIS ARMOR",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = ledAlpha))
                )

                Spacer(Modifier.weight(1f))

                // Active Cipher Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StrongholdPalette.ArmoredEmerald.copy(alpha = 0.16f))
                        .border(1.dp, StrongholdPalette.ArmoredEmerald.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (state.activeProtocol.name == "VLESS") "XTLS-Vision" else "AES-256-GCM",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = StrongholdPalette.ArmoredEmerald
                    )
                }

                // Ping Radar Sweep Button
                IconButton(
                    onClick = { viewModel.runPingRadarSweep() },
                    modifier = Modifier.testTag("stronghold_ping_radar_btn")
                ) {
                    if (state.isPingRadarSweeping) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = StrongholdPalette.TacticalAmber
                        )
                    } else {
                        Icon(
                            Icons.Default.Radar,
                            contentDescription = "Ping Radar Sweep",
                            tint = StrongholdPalette.TacticalAmber
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.navigateModule(ActiveModule.SETTINGS) },
                    modifier = Modifier.testTag("stronghold_settings_btn")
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
                    0 -> StrongholdArmorCoreTab(
                        state = state,
                        viewModel = viewModel,
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textMuted = textMuted,
                        statusColor = statusColor,
                        isDark = isDark
                    )
                    1 -> ServersDirectoryView(state, viewModel, embedded = true)
                    2 -> PayloadStudioView(state, viewModel, embedded = true)
                    3 -> LiveLogConsoleView(state, viewModel, embedded = true)
                    4 -> SettingsWorkspaceView(state, viewModel, embedded = true)
                }
            }

            // === BOTTOM NAVIGATION BAR ===
            NavigationBar(
                containerColor = if (isDark) Color(0xFF0E141B) else Color.White,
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
                                color = if (selectedBottomTab == idx) StrongholdPalette.ArmoredEmerald else textMuted,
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
private fun StrongholdArmorCoreTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    statusColor: Color,
    isDark: Boolean
) {
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    var showTacticalMap by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "hexPulse")
    val glowPulse by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // === HEXAGONAL ARMORED POWER CORE ===
        Box(
            modifier = Modifier
                .size(192.dp)
                .clickable { viewModel.toggleConnection() }
                .testTag("stronghold_hex_core_btn"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f

                fun hexPath(radius: Float): Path = Path().apply {
                    for (i in 0..5) {
                        val angle = Math.toRadians((60 * i - 90).toDouble())
                        val px = cx + radius * cos(angle).toFloat()
                        val py = cy + radius * sin(angle).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }

                // Outer glow halo
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(statusColor.copy(alpha = 0.24f * glowPulse), Color.Transparent)
                    ),
                    radius = size.minDimension * 0.5f
                )
                // Outer armored hex ring
                drawPath(
                    hexPath(size.minDimension * 0.45f),
                    color = statusColor.copy(alpha = 0.35f),
                    style = Stroke(width = 4f)
                )
                // Inner filled carbon hex
                drawPath(
                    hexPath(size.minDimension * 0.39f),
                    color = Color(0xFF141B23)
                )
                drawPath(
                    hexPath(size.minDimension * 0.39f),
                    color = statusColor,
                    style = Stroke(width = 7f)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = stringResource(R.string.cd_connect_tunnel),
                    tint = statusColor,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isConnected) "ARMOR ENGAGED" else "UNPROTECTED",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                    color = statusColor
                )
                Text(
                    text = formatDuration(state.sessionDurationSec),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = Color.White
                )
            }
        }

        // === MULTI-LAYER DEFENSE MATRIX (2x2 GRID) ===
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TacticalMatrixCard(
                    title = "Strict Kill Switch",
                    checked = state.settings.killSwitch,
                    cardColor = cardColor,
                    textPrimary = textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stronghold_killswitch_card")
                ) { viewModel.updateSettings { it.copy(killSwitch = !it.killSwitch) } }

                TacticalMatrixCard(
                    title = "DNS / IPv6 / WebRTC Lock",
                    checked = state.settings.webRtcLock && state.modifiers.enableDns,
                    cardColor = cardColor,
                    textPrimary = textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stronghold_leaklock_card")
                ) {
                    val enable = !(state.settings.webRtcLock && state.modifiers.enableDns)
                    viewModel.updateSettings { it.copy(webRtcLock = enable) }
                    viewModel.updateModifiers { it.copy(enableDns = enable, enableIpv6 = false) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TacticalMatrixCard(
                    title = "Stealth Anti-DPI",
                    checked = state.modifiers.antiDpiFragment,
                    cardColor = cardColor,
                    textPrimary = textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stronghold_antidpi_card")
                ) { viewModel.updateModifiers { it.copy(antiDpiFragment = !it.antiDpiFragment) } }

                TacticalMatrixCard(
                    title = "Multi-Hop Relay",
                    checked = state.settings.secureCoreEnabled,
                    cardColor = cardColor,
                    textPrimary = textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stronghold_multihop_card")
                ) { viewModel.toggleSecureCore() }
            }
        }

        // Tappable Multi-Hop Hub Selector (CH / IS / SE)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("HOP HUB:", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = textMuted)
                SecureCoreHub.entries.forEach { hub ->
                    val active = state.settings.secureCoreEnabled && state.settings.secureCoreHub == hub
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) StrongholdPalette.ArmoredEmerald else cardColor)
                            .border(1.dp, StrongholdPalette.BorderGunmetal, RoundedCornerShape(6.dp))
                            .clickable { viewModel.selectSecureCoreHub(hub) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${hub.flag} ${hub.code}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color(0xFF04140D) else textPrimary
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(cardColor)
                    .border(1.dp, StrongholdPalette.ArmoredEmerald.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable { showTacticalMap = !showTacticalMap }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Public, contentDescription = null, tint = StrongholdPalette.ArmoredEmerald, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (showTacticalMap) "Hide Map" else "Tactical Map", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textPrimary)
            }
        }

        AnimatedVisibility(visible = showTacticalMap) {
            WorldMapCanvas(
                servers = state.servers,
                activeServer = state.activeServer,
                originServer = state.originServer,
                connectionState = state.connectionState,
                secureCoreEnabled = state.settings.secureCoreEnabled,
                secureCoreHub = state.settings.secureCoreHub,
                theme = WorldMapTheme.STRONGHOLD,
                isDark = isDark,
                onConnectServer = { node -> viewModel.connectToServer(node.id) },
                userOrigin = state.smartConnect.origin,
                smartConnectState = state.smartConnect,
                onSmartConnect = { viewModel.runSmartConnect() },
                onProbeServer = { node -> viewModel.probeSingleServerOnMap(node.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )
        }

        // === ACTIVE NODE & TELEMETRY CARD ===
        val server = state.activeServer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StrongholdPalette.BorderGunmetal, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = cardColor
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${server?.flag ?: "🌐"} ${server?.name ?: "None"}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = textPrimary
                    )
                    Text(
                        text = state.activeProtocol.shortTag,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = StrongholdPalette.TacticalAmber
                    )
                }
                Text(
                    text = "Virtual IP: ${state.maskedIp}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = StrongholdPalette.ArmoredEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "↓ ${formatSpeed(state.downloadKbps)}   ↑ ${formatSpeed(state.uploadKbps)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = textPrimary
                    )
                    Text(
                        text = "Today: ${String.format(Locale.US, "%.1f MB", state.dailyDataUsedMb)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = textMuted
                    )
                }
                Spacer(Modifier.height(4.dp))
                BandwidthSparklineCanvas(
                    samples = state.bandwidthHistory,
                    downloadColor = StrongholdPalette.ArmoredEmerald,
                    uploadColor = StrongholdPalette.TacticalAmber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )
            }
        }
    }
}

@Composable
private fun TacticalMatrixCard(
    title: String,
    checked: Boolean,
    cardColor: Color,
    textPrimary: Color,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(
                1.dp,
                if (checked) StrongholdPalette.ArmoredEmerald.copy(alpha = 0.65f) else StrongholdPalette.BorderGunmetal,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onToggle),
        color = cardColor
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (checked) "ARMED" else "OFF",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (checked) StrongholdPalette.ArmoredEmerald else StrongholdPalette.Muted
                )
                Switch(
                    checked = checked,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = StrongholdPalette.ArmoredEmerald,
                        checkedThumbColor = Color.White
                    )
                )
            }
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
