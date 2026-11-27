package com.example.ui.skins

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import com.example.model.VpnAppState
import com.example.ui.components.PayloadSyntaxText
import com.example.ui.components.SkinBackgroundBackdrop
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.modules.LiveLogConsoleView
import com.example.ui.modules.ServersDirectoryView
import com.example.ui.modules.ToolsHubView
import com.example.ui.theme.InjectorPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.VpnViewModel
import java.util.Locale

@Composable
fun HttpInjectorSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) InjectorPalette.Background else InjectorPalette.LightBackground
    val cardColor = if (isDark) InjectorPalette.Card else InjectorPalette.LightCard
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) InjectorPalette.MutedText else Color(0xFF475569)

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("HOME", "LOG", "TOOLS", "SERVERS")

    var showConfigMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        SkinBackgroundBackdrop(
            theme = state.settings.backgroundTheme,
            accentColor = InjectorPalette.AccentCyan,
            isDark = isDark
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // === TOP BAR (Royal Blue Evozi Pro Style) ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InjectorPalette.TopBar)
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cobalt Injector",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = state.activeConfigName,
                                color = Color(0xFFE0F2FE),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Config File Icon Dropdown
                Box {
                    IconButton(
                        onClick = { showConfigMenu = true },
                        modifier = Modifier.testTag("injector_config_btn")
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = stringResource(R.string.cd_config_menu),
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showConfigMenu,
                        onDismissRequest = { showConfigMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Import Config") },
                            onClick = {
                                showConfigMenu = false
                                viewModel.openConfigVault(tab = 0)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export / Lock Config") },
                            onClick = {
                                showConfigMenu = false
                                viewModel.openConfigVault(tab = 1)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Config") },
                            onClick = {
                                showConfigMenu = false
                                viewModel.clearActiveConfig()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Config Inspector") },
                            onClick = {
                                showConfigMenu = false
                                viewModel.openConfigVault(tab = 0)
                            }
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.navigateModule(ActiveModule.SETTINGS) },
                    modifier = Modifier.testTag("injector_settings_btn")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = Color.White
                    )
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("injector_overflow_btn")
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options),
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Clear Data / Logs") },
                            onClick = {
                                showOverflowMenu = false
                                viewModel.clearLogs()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Restore Default") },
                            onClick = {
                                showOverflowMenu = false
                                viewModel.restoreDefaults()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Remote JSON Sync") },
                            onClick = {
                                showOverflowMenu = false
                                viewModel.syncOnlineConfigs()
                            }
                        )
                    }
                }
            }

            // === SUB-TABS DIRECTLY UNDER TOP BAR ===
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = InjectorPalette.TopBar,
                contentColor = Color.White,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = InjectorPalette.AccentCyan,
                        height = 3.dp
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (selectedTab == idx) Color.White else Color.White.copy(alpha = 0.7f)
                            )
                        }
                    )
                }
            }

            // === TAB CONTENT ===
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> InjectorHomeTab(
                        state = state,
                        viewModel = viewModel,
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textMuted = textMuted,
                        isDark = isDark
                    )
                    1 -> LiveLogConsoleView(state = state, viewModel = viewModel, embedded = true)
                    2 -> ToolsHubView(state = state, viewModel = viewModel, embedded = true)
                    3 -> ServersDirectoryView(state = state, viewModel = viewModel, embedded = true)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InjectorHomeTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    isDark: Boolean
) {
    val mods = state.modifiers
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Tunnel Type Selector Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, InjectorPalette.CardBorder, RoundedCornerShape(12.dp))
                    .clickable { viewModel.openModal(ActiveModal.TunnelTypeMatrix) }
                    .testTag("injector_tunnel_type_card"),
                color = cardColor
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(InjectorPalette.TopBar.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = null,
                            tint = InjectorPalette.AccentCyan
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TUNNEL TYPE", fontSize = 10.sp, color = InjectorPalette.AccentCyan, fontWeight = FontWeight.Bold)
                        Text(
                            text = buildString {
                                append(state.activeProtocol.displayName)
                                if (mods.useWebSocket) append(" + WS")
                                if (mods.useTlsStunnel) append(" + TLS/SSL")
                                if (mods.useHttpProxy) append(" + Proxy")
                            },
                            color = textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Node: ${state.activeServer?.flag ?: ""} ${state.activeServer?.name ?: "None"} (${state.activeServer?.pingMs ?: 0} ms)",
                            color = textMuted,
                            fontSize = 11.sp
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = textMuted)
                }
            }

            // 2. Custom Payload Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, InjectorPalette.CardBorder, RoundedCornerShape(12.dp)),
                color = cardColor
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CUSTOM PAYLOAD",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = InjectorPalette.AccentCyan
                        )
                        IconButton(
                            onClick = { viewModel.navigateModule(ActiveModule.PROTOCOLS_PAYLOAD) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("injector_edit_payload_btn")
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.cd_edit_payload),
                                tint = InjectorPalette.AccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF0E131B) else Color(0xFFF1F5F9))
                            .clickable { viewModel.openModal(ActiveModal.PayloadEditor) }
                            .padding(10.dp)
                    ) {
                        PayloadSyntaxText(payload = state.customPayload, isDark = isDark)
                    }
                }
            }

            // 3. Remote Proxy & SNI Row
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, InjectorPalette.CardBorder, RoundedCornerShape(12.dp)),
                color = cardColor
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "REMOTE PROXY & SNI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = InjectorPalette.AccentCyan
                        )
                        Row {
                            IconButton(
                                onClick = { viewModel.swapProxyAndSni() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.SwapHoriz,
                                    contentDescription = stringResource(R.string.cd_swap_proxy_sni),
                                    tint = textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.updateRemoteProxy("")
                                    viewModel.updateSniHost("")
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_field),
                                    tint = textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.remoteProxy,
                            onValueChange = { viewModel.updateRemoteProxy(it) },
                            label = { Text("Remote Proxy IP:Port", fontSize = 11.sp) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = textPrimary
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = InjectorPalette.AccentCyan,
                                unfocusedBorderColor = InjectorPalette.CardBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.sniHost,
                            onValueChange = { viewModel.updateSniHost(it) },
                            label = { Text("SNI / Server Name", fontSize = 11.sp) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = textPrimary
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = InjectorPalette.AccentCyan,
                                unfocusedBorderColor = InjectorPalette.CardBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Quick Toggles Strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, InjectorPalette.CardBorder, RoundedCornerShape(12.dp)),
                color = cardColor
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        "QUICK TUNNEL FLAGS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = textMuted,
                        modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        InjectorCheckboxChip("Start SSH", state.startSshEnabled, textPrimary) {
                            viewModel.toggleStartSsh(it)
                        }
                        InjectorCheckboxChip("DNS (Default/Custom)", mods.enableDns, textPrimary) {
                            viewModel.updateModifiers { m -> m.copy(enableDns = it) }
                        }
                        InjectorCheckboxChip("Auto Reconnect", state.settings.autoReconnect, textPrimary) {
                            viewModel.updateSettings { s -> s.copy(autoReconnect = it) }
                        }
                        InjectorCheckboxChip("Data Compression", mods.dataCompression, textPrimary) {
                            viewModel.updateModifiers { m -> m.copy(dataCompression = it) }
                        }
                        InjectorCheckboxChip("UDPGW", mods.forwardUdpGw, textPrimary) {
                            viewModel.updateModifiers { m -> m.copy(forwardUdpGw = it) }
                        }
                    }
                }
            }
        }

        // === PRIMARY FOOTER BAR ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            color = if (isDark) Color(0xFF161D29) else Color.White,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "↓ ${formatSpeed(state.downloadKbps)}   ↑ ${formatSpeed(state.uploadKbps)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (isConnected) InjectorPalette.ActiveEmerald else textMuted
                    )
                    Text(
                        text = "${formatDuration(state.sessionDurationSec)}  •  ${String.format(Locale.US, "%.1f MB", state.dailyDataUsedMb)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = textPrimary
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.toggleConnection() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("injector_start_stop_btn"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isConnected -> InjectorPalette.StopCrimson
                            isConnecting -> Color(0xFFD97706)
                            else -> InjectorPalette.TopBar
                        }
                    )
                ) {
                    Text(
                        text = when {
                            isConnected -> "STOP"
                            isConnecting -> "CONNECTING..."
                            else -> "START"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun InjectorCheckboxChip(
    label: String,
    checked: Boolean,
    textColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = InjectorPalette.AccentCyan,
                checkmarkColor = Color(0xFF061621)
            )
        )
        Text(text = label, fontSize = 12.sp, color = textColor)
    }
}
