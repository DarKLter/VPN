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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.VpnAppState
import com.example.ui.components.SkinBackgroundBackdrop
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.modules.LiveLogConsoleView
import com.example.ui.modules.PayloadStudioView
import com.example.ui.modules.SettingsWorkspaceView
import com.example.ui.modules.ToolsHubView
import com.example.ui.theme.IzphPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.VpnViewModel

@Composable
fun IzphProSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) IzphPalette.Background else IzphPalette.LightBackground
    val cardColor = if (isDark) IzphPalette.GlassCard else IzphPalette.LightGlassCard
    val textPrimary = if (isDark) Color.White else Color(0xFF071426)
    val textMuted = if (isDark) IzphPalette.MutedText else Color(0xFF335370)

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val bottomTabs = listOf("HOME", "PAYLOAD", "LOGS", "TOOLS", "SETTINGS")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        SkinBackgroundBackdrop(
            theme = state.settings.backgroundTheme,
            accentColor = IzphPalette.ElectricCyan,
            isDark = isDark
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // === TOP BAR ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDark) IzphPalette.DeepBlue else Color(0xFF0B2545))
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NEON FLUX",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "PRO v2026",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1200),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(IzphPalette.MetallicGold)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.syncOnlineConfigs() },
                    modifier = Modifier.testTag("izph_sync_btn")
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.cd_sync_configs),
                        tint = IzphPalette.ElectricCyan
                    )
                }
                IconButton(
                    onClick = { selectedBottomTab = 2 },
                    modifier = Modifier.testTag("izph_logs_btn")
                ) {
                    Icon(
                        Icons.Default.Terminal,
                        contentDescription = stringResource(R.string.cd_open_logs),
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = { selectedBottomTab = 4 },
                    modifier = Modifier.testTag("izph_settings_btn")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = Color.White
                    )
                }
            }

            // === TAB HOST ===
            Box(modifier = Modifier.weight(1f)) {
                when (selectedBottomTab) {
                    0 -> IzphHomeDashboard(
                        state = state,
                        viewModel = viewModel,
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textMuted = textMuted
                    )
                    1 -> PayloadStudioView(state = state, viewModel = viewModel, embedded = true)
                    2 -> LiveLogConsoleView(state = state, viewModel = viewModel, embedded = true)
                    3 -> ToolsHubView(state = state, viewModel = viewModel, embedded = true)
                    4 -> SettingsWorkspaceView(state = state, viewModel = viewModel, embedded = true)
                }
            }

            // === BOTTOM TABS ===
            NavigationBar(
                containerColor = if (isDark) Color(0xFF061020) else Color.White,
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
                                color = if (selectedBottomTab == idx) IzphPalette.ElectricCyan else textMuted,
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
private fun IzphHomeDashboard(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color
) {
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING
    val ringColor = when {
        isConnected -> IzphPalette.NeonEmerald
        isConnecting -> IzphPalette.MetallicGold
        else -> IzphPalette.ElectricCyan
    }

    val infiniteTransition = rememberInfiniteTransition(label = "izphCore")
    val spin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isConnecting) 1200 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "izphSpin"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // === GLOWING CIRCULAR POWER CORE ===
        Box(
            modifier = Modifier
                .size(196.dp)
                .clip(CircleShape)
                .clickable { viewModel.toggleConnection() }
                .testTag("izph_power_core_btn"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringColor.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.25f),
                    radius = size.minDimension * 0.44f,
                    style = Stroke(width = 8f)
                )
                rotate(degrees = spin) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0f to Color.Transparent,
                            0.4f to ringColor,
                            0.75f to ringColor.copy(alpha = 0.3f),
                            1f to Color.Transparent
                        ),
                        startAngle = 0f,
                        sweepAngle = 290f,
                        useCenter = false,
                        style = Stroke(width = 10f, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_connect_tunnel),
                    tint = ringColor,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.connectionState.label,
                    color = ringColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = formatDuration(state.sessionDurationSec),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            }
        }

        // Dual Glowing Telemetry Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IzphSpeedPill("↓ DL", formatSpeed(state.downloadKbps), IzphPalette.ElectricCyan, cardColor, Modifier.weight(1f))
            IzphSpeedPill("↑ UP", formatSpeed(state.uploadKbps), IzphPalette.NeonEmerald, cardColor, Modifier.weight(1f))
        }

        // === CARD 1: SERVER SELECTOR ===
        val server = state.activeServer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, IzphPalette.ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .clickable { viewModel.openModal(ActiveModal.ServerPicker) }
                .testTag("izph_server_selector_card"),
            color = cardColor
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(server?.flag ?: "🌐", fontSize = 24.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SERVER NODE", fontSize = 10.sp, color = IzphPalette.ElectricCyan, fontWeight = FontWeight.Bold)
                        Text(
                            text = server?.name ?: "Select Server",
                            color = textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = "${server?.pingMs ?: 0} ms",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = IzphPalette.NeonEmerald
                    )
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = IzphPalette.ElectricCyan)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Load ${server?.loadPercent ?: 0}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = textMuted
                    )
                    Spacer(Modifier.width(8.dp))
                    LinearProgressIndicator(
                        progress = { (server?.loadPercent ?: 0) / 100f },
                        color = IzphPalette.ElectricCyan,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // === CARD 2: TWEAK / NETWORK / PROTOCOL PRESET SELECTOR ===
        val tweak = state.activeTweak
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, IzphPalette.MetallicGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .clickable { viewModel.openModal(ActiveModal.TweakPresetPicker) }
                .testTag("izph_tweak_selector_card"),
            color = cardColor
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IzphPalette.MetallicGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = IzphPalette.MetallicGold)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("TWEAK / PROTOCOL PRESET", fontSize = 10.sp, color = IzphPalette.MetallicGold, fontWeight = FontWeight.Bold)
                    Text(
                        text = tweak?.name ?: "Custom Payload Mode",
                        color = textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.activeProtocol.shortTag} • SNI: ${state.sniHost.ifBlank { "Direct" }}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = IzphPalette.MetallicGold)
            }
        }

        // === QUICK ACTION STRIP (4 BUTTONS) ===
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IzphQuickTile("Own Account", Icons.Default.Person, cardColor, textPrimary, Modifier.weight(1f)) {
                viewModel.navigateModule(ActiveModule.ACCOUNTS)
            }
            IzphQuickTile("Sync Panel", Icons.Default.Sync, cardColor, textPrimary, Modifier.weight(1f)) {
                viewModel.syncOnlineConfigs()
            }
            IzphQuickTile("Speed Test", Icons.Default.Speed, cardColor, textPrimary, Modifier.weight(1f)) {
                viewModel.runSpeedTest()
                viewModel.navigateModule(ActiveModule.SPEED_AND_LOGS)
            }
            IzphQuickTile("SNI & Unlocker", Icons.Default.Search, cardColor, textPrimary, Modifier.weight(1f)) {
                viewModel.openConfigVault(tab = 0)
            }
        }
    }
}

@Composable
private fun IzphSpeedPill(
    label: String,
    value: String,
    accent: Color,
    cardColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(99.dp)),
        color = cardColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun IzphQuickTile(
    label: String,
    icon: ImageVector,
    cardColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, IzphPalette.ElectricCyan.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = cardColor
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = IzphPalette.ElectricCyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 10.sp, color = textColor, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
