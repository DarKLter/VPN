package com.example.ui.skins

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.BackgroundTheme
import com.example.model.ConnectionState
import com.example.model.ServerCategory
import com.example.model.VpnAppState
import com.example.ui.components.SignalStrengthBars
import com.example.ui.components.SkinBackgroundBackdrop
import com.example.ui.components.formatDuration
import com.example.ui.modules.AccountManagerView
import com.example.ui.modules.PayloadStudioView
import com.example.ui.modules.SettingsWorkspaceView
import com.example.ui.theme.ExpressPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.VpnViewModel

@Composable
fun ExpressVpnSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) ExpressPalette.DarkCanvas else ExpressPalette.LightCanvas
    val cardColor = if (isDark) ExpressPalette.DarkCard else ExpressPalette.LightCard
    val textPrimary = if (isDark) ExpressPalette.DarkText else ExpressPalette.LightText
    val textMuted = if (isDark) ExpressPalette.DarkMuted else ExpressPalette.LightMuted

    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING
    val stateAccent = when {
        isConnected -> ExpressPalette.ConnectedEmerald
        isConnecting -> ExpressPalette.ConnectingAmber
        else -> ExpressPalette.CoralRed
    }

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val bottomTabs = listOf("VPN", "Protection", "Tunnel Studio", "Profile", "Options")
    var showLocationsSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        SkinBackgroundBackdrop(
            theme = if (state.settings.backgroundTheme == BackgroundTheme.CYBER_GRID) {
                BackgroundTheme.TOPOGRAPHIC
            } else {
                state.settings.backgroundTheme
            },
            accentColor = stateAccent,
            isDark = isDark
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // === EXACT TOP BAR ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardColor.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Minimalist Crimson Pulse crest emblem & clean wordmark
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(stateAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("C", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Crimson Pulse",
                        color = textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                // Live Protocol & Protection Shield badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(stateAccent.copy(alpha = 0.14f))
                        .border(1.dp, stateAccent.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = stateAccent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = state.activeProtocol.shortTag,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = stateAccent
                    )
                }
            }

            // === TAB CONTENT ===
            Box(modifier = Modifier.weight(1f)) {
                when (selectedBottomTab) {
                    0 -> ExpressVpnMainCanvas(
                        state = state,
                        viewModel = viewModel,
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textMuted = textMuted,
                        stateAccent = stateAccent,
                        onOpenLocations = { showLocationsSheet = true }
                    )
                    1 -> ExpressProtectionTab(state, viewModel, cardColor, textPrimary, textMuted, stateAccent)
                    2 -> PayloadStudioView(state, viewModel, embedded = true)
                    3 -> AccountManagerView(state, viewModel, embedded = true)
                    4 -> SettingsWorkspaceView(state, viewModel, embedded = true)
                }
            }

            // === BOTTOM NAVIGATION BAR ===
            NavigationBar(
                containerColor = cardColor,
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
                                color = if (selectedBottomTab == idx) stateAccent else textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    }

    if (showLocationsSheet) {
        ExpressLocationsSheetDialog(
            state = state,
            viewModel = viewModel,
            onDismiss = { showLocationsSheet = false }
        )
    }
}

@Composable
private fun ExpressVpnMainCanvas(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    stateAccent: Color,
    onOpenLocations: () -> Unit
) {
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING

    val infiniteTransition = rememberInfiniteTransition(label = "expressHalo")
    val spin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "expressSpin"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "expressPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        // === GIANT 144dp CIRCULAR POWER CORE ===
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(CircleShape)
                .clickable { viewModel.toggleConnection() }
                .testTag("express_power_core_btn"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(stateAccent.copy(alpha = 0.24f * pulse), Color.Transparent)
                    )
                )
                drawCircle(
                    color = stateAccent.copy(alpha = 0.28f),
                    radius = size.minDimension * 0.45f,
                    style = Stroke(width = 8f)
                )
                if (isConnecting) {
                    rotate(spin) {
                        drawArc(
                            color = ExpressPalette.ConnectingAmber,
                            startAngle = 0f,
                            sweepAngle = 150f,
                            useCenter = false,
                            style = Stroke(width = 10f, cap = StrokeCap.Round)
                        )
                    }
                } else {
                    drawCircle(
                        color = stateAccent,
                        radius = size.minDimension * 0.45f,
                        style = Stroke(width = if (isConnected) 9f else 6f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(cardColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_connect_tunnel),
                    tint = stateAccent,
                    modifier = Modifier.size(52.dp)
                )
            }
        }

        // === PROTECTION STATUS & REAL VS MASKED IP PILL ===
        Text(
            text = when {
                isConnected -> "Connected"
                isConnecting -> "Connecting..."
                else -> "Not Connected"
            },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = stateAccent
        )

        Surface(
            shape = RoundedCornerShape(99.dp),
            color = cardColor,
            modifier = Modifier.border(1.dp, stateAccent.copy(alpha = 0.3f), RoundedCornerShape(99.dp))
        ) {
            Text(
                text = if (isConnected) {
                    "Masked: ${state.maskedIp}  •  ${formatDuration(state.sessionDurationSec)}"
                } else {
                    "Real IP: ${state.realIp}"
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = textMuted,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // === SMART LOCATION CARD ===
        val server = state.activeServer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenLocations)
                .testTag("express_smart_location_card"),
            color = cardColor
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(server?.flag ?: "🌐", fontSize = 28.sp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SMART LOCATION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = textMuted
                    )
                    Text(
                        text = "${server?.city ?: "Select"} — ${server?.country ?: ""}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = "${server?.name ?: ""} • ${server?.pingMs ?: 0} ms",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = stateAccent
                    )
                }
                IconButton(
                    onClick = onOpenLocations,
                    modifier = Modifier.testTag("express_locations_more_btn")
                ) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = "Open VPN Locations", tint = textPrimary)
                }
            }
        }

        // === PROTECTION STRIP ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = cardColor
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ADVANCED PROTECTION",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = textMuted
                )
                ExpressSwitchRow(
                    title = "Threat Manager (Tracker Blocker)",
                    subtitle = "${state.blockedTrackersCount} trackers blocked",
                    checked = state.settings.threatManagerEnabled,
                    accent = stateAccent,
                    textPrimary = textPrimary,
                    textMuted = textMuted
                ) {
                    viewModel.updateSettings { it.copy(threatManagerEnabled = !it.threatManagerEnabled) }
                }
                ExpressSwitchRow(
                    title = "Ad Blocker",
                    subtitle = "${state.blockedAdsCount} ads filtered",
                    checked = state.settings.adBlockerEnabled,
                    accent = stateAccent,
                    textPrimary = textPrimary,
                    textMuted = textMuted
                ) {
                    viewModel.updateSettings { it.copy(adBlockerEnabled = !it.adBlockerEnabled) }
                }
                ExpressSwitchRow(
                    title = "Network Lock (Kill Switch)",
                    subtitle = if (state.settings.killSwitch) "Active — drops non-VPN leaks" else "Standby",
                    checked = state.settings.killSwitch,
                    accent = stateAccent,
                    textPrimary = textPrimary,
                    textMuted = textMuted
                ) {
                    viewModel.updateSettings { it.copy(killSwitch = !it.killSwitch) }
                }
            }
        }
    }
}

@Composable
private fun ExpressProtectionTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Express Protection Suite", style = MaterialTheme.typography.titleLarge, color = textPrimary)
        Surface(shape = RoundedCornerShape(16.dp), color = cardColor, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressSwitchRow(
                    title = "Threat Manager",
                    subtitle = "${state.blockedTrackersCount} trackers & ${state.blockedMalwareCount} malware stopped",
                    checked = state.settings.threatManagerEnabled,
                    accent = accent,
                    textPrimary = textPrimary,
                    textMuted = textMuted
                ) { viewModel.updateSettings { it.copy(threatManagerEnabled = !it.threatManagerEnabled) } }
                ExpressSwitchRow(
                    title = "Ad Blocker",
                    subtitle = "${state.blockedAdsCount} display & pop-up ads blocked",
                    checked = state.settings.adBlockerEnabled,
                    accent = accent,
                    textPrimary = textPrimary,
                    textMuted = textMuted
                ) { viewModel.updateSettings { it.copy(adBlockerEnabled = !it.adBlockerEnabled) } }
                ExpressSwitchRow(
                    title = "Network Lock (Kill Switch)",
                    subtitle = "Blocks all internet traffic if tunnel disconnects unexpectedly",
                    checked = state.settings.killSwitch,
                    accent = accent,
                    textPrimary = textPrimary,
                    textMuted = textMuted
                ) { viewModel.updateSettings { it.copy(killSwitch = !it.killSwitch) } }
                ExpressSwitchRow(
                    title = "WebRTC Leak Lock",
                    subtitle = "Prevents local browser IP exposure",
                    checked = state.settings.webRtcLock,
                    accent = accent,
                    textPrimary = textPrimary,
                    textMuted = textMuted
                ) { viewModel.updateSettings { it.copy(webRtcLock = !it.webRtcLock) } }
            }
        }
    }
}

@Composable
private fun ExpressSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    textPrimary: Color,
    textMuted: Color,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
            Text(subtitle, fontSize = 11.sp, color = textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color.White)
        )
    }
}

@Composable
private fun ExpressLocationsSheetDialog(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onDismiss: () -> Unit
) {
    val tabs = listOf("Recommended", "All Locations", "Recent", "VPN Gate", "Own Servers")
    var selectedTab by remember { mutableIntStateOf(0) }

    val filteredServers = remember(state.servers, state.recentServerIds, selectedTab) {
        when (selectedTab) {
            0 -> state.servers.sortedBy { it.pingMs }.take(6)
            1 -> state.servers
            2 -> state.recentServerIds.mapNotNull { id -> state.servers.find { it.id == id } }
            3 -> state.servers.filter { it.category == ServerCategory.VPNGATE || it.category == ServerCategory.FREE }
            else -> state.servers.filter { it.isCustom || it.category == ServerCategory.OWN }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VPN Locations", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close_dialog))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredServers, key = { it.id }) { srv ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.connectToServer(srv.id)
                                    onDismiss()
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(srv.flag, fontSize = 22.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(srv.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${srv.city}, ${srv.country}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                SignalStrengthBars(srv.signalStrength)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "${srv.pingMs} ms",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = ExpressPalette.ConnectedEmerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
