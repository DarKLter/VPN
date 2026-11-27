package com.example.ui.skins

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.ActiveModule
import com.example.model.ConnectionState
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.components.SkinBackgroundBackdrop
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.modules.AccountManagerView
import com.example.ui.modules.LiveLogConsoleView
import com.example.ui.modules.ToolsHubView
import com.example.ui.theme.HttpCustomPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.viewmodel.VpnViewModel
import java.util.Locale

@Composable
fun HttpCustomSkin(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit
) {
    val isDark = state.settings.nightMode
    val bgColor = if (isDark) HttpCustomPalette.Background else HttpCustomPalette.LightBackground
    val cardColor = if (isDark) HttpCustomPalette.Card else HttpCustomPalette.LightCard
    val textPrimary = if (isDark) Color(0xFFE6EDF3) else Color(0xFF0F172A)
    val textMuted = if (isDark) HttpCustomPalette.MutedText else Color(0xFF475569)

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val bottomTabs = listOf("MAIN", "LOG", "TOOLS", "ACCOUNT")
    var showPlusMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        SkinBackgroundBackdrop(
            theme = state.settings.backgroundTheme,
            accentColor = HttpCustomPalette.SteelAccent,
            isDark = isDark
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // === TOP BAR (Deep Steel-Blue AIO Style) ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HttpCustomPalette.Header)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Midnight Deck",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.activeProtocol.shortTag,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A1200),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(HttpCustomPalette.AmberTag)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // [+] Config Manager Menu
                Box {
                    IconButton(
                        onClick = { showPlusMenu = true },
                        modifier = Modifier.testTag("httpcustom_plus_btn")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.cd_config_menu),
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showPlusMenu,
                        onDismissRequest = { showPlusMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open Config .hc") },
                            onClick = {
                                showPlusMenu = false
                                viewModel.openConfigVault(tab = 2)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save / Lock Config") },
                            onClick = {
                                showPlusMenu = false
                                viewModel.openConfigVault(tab = 1)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Inspect & Unlock") },
                            onClick = {
                                showPlusMenu = false
                                viewModel.openConfigVault(tab = 0)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear / Reset") },
                            onClick = {
                                showPlusMenu = false
                                viewModel.clearActiveConfig()
                            }
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.navigateModule(ActiveModule.SETTINGS) },
                    modifier = Modifier.testTag("httpcustom_settings_btn")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = Color.White
                    )
                }
            }

            // === MAIN CONTENT AREA ===
            Box(modifier = Modifier.weight(1f)) {
                when (selectedBottomTab) {
                    0 -> HttpCustomMainTab(
                        state = state,
                        viewModel = viewModel,
                        cardColor = cardColor,
                        textPrimary = textPrimary,
                        textMuted = textMuted,
                        isDark = isDark
                    )
                    1 -> LiveLogConsoleView(state = state, viewModel = viewModel, embedded = true)
                    2 -> ToolsHubView(state = state, viewModel = viewModel, embedded = true)
                    3 -> AccountManagerView(state = state, viewModel = viewModel, embedded = true)
                }
            }

            // === BOTTOM TABS ===
            NavigationBar(
                containerColor = if (isDark) Color(0xFF101826) else Color.White,
                modifier = Modifier.navigationBarsPadding()
            ) {
                bottomTabs.forEachIndexed { idx, title ->
                    NavigationBarItem(
                        selected = selectedBottomTab == idx,
                        onClick = { selectedBottomTab = idx },
                        icon = {
                            Text(
                                text = title,
                                fontSize = 11.sp,
                                fontWeight = if (selectedBottomTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedBottomTab == idx) HttpCustomPalette.NeonGreen else textMuted
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HttpCustomMainTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    cardColor: Color,
    textPrimary: Color,
    textMuted: Color,
    isDark: Boolean
) {
    val clipboard = LocalClipboardManager.current
    var showPassword by remember { mutableStateOf(false) }
    val mods = state.modifiers
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Compact Server Credential Bar (host:port@user:pass)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, HttpCustomPalette.CardBorder, RoundedCornerShape(10.dp)),
            color = cardColor
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    "SERVER CREDENTIAL BAR (host:port@user:pass)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = HttpCustomPalette.AmberTag
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = state.sshCredentialBar,
                    onValueChange = { viewModel.updateSshCredentialBar(it) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = textPrimary
                    ),
                    trailingIcon = {
                        Row {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(R.string.cd_toggle_password),
                                    tint = textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = {
                                val clip = clipboard.getText()?.text
                                if (!clip.isNullOrBlank()) {
                                    viewModel.updateSshCredentialBar(clip)
                                }
                            }) {
                                Icon(
                                    Icons.Default.ContentPaste,
                                    contentDescription = stringResource(R.string.cd_paste_credentials),
                                    tint = HttpCustomPalette.SteelAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HttpCustomPalette.SteelAccent,
                        unfocusedBorderColor = HttpCustomPalette.CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. 2-Column 12-Item Feature Checkbox Matrix
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, HttpCustomPalette.CardBorder, RoundedCornerShape(10.dp)),
            color = cardColor
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                MatrixRow(
                    leftLabel = "Use Payload",
                    leftChecked = mods.usePayload,
                    onLeft = { viewModel.updateModifiers { m -> m.copy(usePayload = it) } },
                    rightLabel = "SSL/TLS (SNI)",
                    rightChecked = mods.useTlsStunnel,
                    onRight = { viewModel.updateModifiers { m -> m.copy(useTlsStunnel = it) } },
                    textColor = textPrimary
                )
                MatrixRow(
                    leftLabel = "V2Ray / Xray",
                    leftChecked = state.activeProtocol == TunnelProtocol.VLESS || state.activeProtocol == TunnelProtocol.VMESS,
                    onLeft = { if (it) viewModel.setProtocol(TunnelProtocol.VLESS) else viewModel.setProtocol(TunnelProtocol.SSH) },
                    rightLabel = "UDP Custom",
                    rightChecked = state.activeProtocol == TunnelProtocol.UDP_CUSTOM,
                    onRight = { if (it) viewModel.setProtocol(TunnelProtocol.UDP_CUSTOM) else viewModel.setProtocol(TunnelProtocol.SSH) },
                    textColor = textPrimary
                )
                MatrixRow(
                    leftLabel = "SlowDNS (DNSTT)",
                    leftChecked = state.activeProtocol == TunnelProtocol.DNSTT,
                    onLeft = { if (it) viewModel.setProtocol(TunnelProtocol.DNSTT) else viewModel.setProtocol(TunnelProtocol.SSH) },
                    rightLabel = "OpenVPN",
                    rightChecked = state.activeProtocol == TunnelProtocol.OPENVPN,
                    onRight = { if (it) viewModel.setProtocol(TunnelProtocol.OPENVPN) else viewModel.setProtocol(TunnelProtocol.SSH) },
                    textColor = textPrimary
                )
                MatrixRow(
                    leftLabel = "SoftEther SSL",
                    leftChecked = state.activeProtocol == TunnelProtocol.SOFTETHER,
                    onLeft = { if (it) viewModel.setProtocol(TunnelProtocol.SOFTETHER) else viewModel.setProtocol(TunnelProtocol.SSH) },
                    rightLabel = "Hysteria 2",
                    rightChecked = state.activeProtocol == TunnelProtocol.HYSTERIA2,
                    onRight = { if (it) viewModel.setProtocol(TunnelProtocol.HYSTERIA2) else viewModel.setProtocol(TunnelProtocol.SSH) },
                    textColor = textPrimary
                )
                MatrixRow(
                    leftLabel = "Enable DNS",
                    leftChecked = mods.enableDns,
                    onLeft = { viewModel.updateModifiers { m -> m.copy(enableDns = it) } },
                    rightLabel = "Auto Replace (200 OK)",
                    rightChecked = mods.autoReplace200,
                    onRight = { viewModel.updateModifiers { m -> m.copy(autoReplace200 = it) } },
                    textColor = textPrimary
                )
                MatrixRow(
                    leftLabel = "Anti-DPI Fragment",
                    leftChecked = mods.antiDpiFragment,
                    onLeft = { viewModel.updateModifiers { m -> m.copy(antiDpiFragment = it) } },
                    rightLabel = "Enable IPv6",
                    rightChecked = mods.enableIpv6,
                    onRight = { viewModel.updateModifiers { m -> m.copy(enableIpv6 = it) } },
                    textColor = textPrimary
                )
            }
        }

        // 3. Action Row: PAYLOAD | CONNECT/DISCONNECT | SNI / PROXY
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { viewModel.openModal(ActiveModal.PayloadEditor) },
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .testTag("httpcustom_payload_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("PAYLOAD", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            Button(
                onClick = { viewModel.toggleConnection() },
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("httpcustom_connect_btn"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isConnected -> OmniCrimson
                        isConnecting -> HttpCustomPalette.AmberTag
                        else -> HttpCustomPalette.NeonGreen
                    }
                )
            ) {
                Text(
                    text = when {
                        isConnected -> "DISCONNECT"
                        isConnecting -> "HANDSHAKE"
                        else -> "CONNECT"
                    },
                    color = if (isConnected) Color.White else Color(0xFF04140A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            OutlinedButton(
                onClick = { viewModel.openModal(ActiveModal.SniProxyEditor) },
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
                    .testTag("httpcustom_sni_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("SNI/PROXY", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        // 4. Inline Mini-Log & Daily Stats Card (Last 5 lines)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, HttpCustomPalette.CardBorder, RoundedCornerShape(10.dp)),
            color = cardColor
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isConnected) "● CONNECTED (${formatDuration(state.sessionDurationSec)})" else "○ IDLE",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isConnected) HttpCustomPalette.NeonGreen else textMuted
                    )
                    Text(
                        text = "Today: ${String.format(Locale.US, "%.1f MB", state.dailyDataUsedMb)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = HttpCustomPalette.AmberTag
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "↓ ${formatSpeed(state.downloadKbps)} | ↑ ${formatSpeed(state.uploadKbps)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = HttpCustomPalette.SteelAccent
                    )
                    Text(
                        text = "IP: ${state.maskedIp}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF090D12) else Color(0xFFF1F5F9))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    state.logs.takeLast(5).forEach { log ->
                        Text(
                            text = "[${log.timestamp}] ${log.source}: ${log.message}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (isDark) Color(0xFFA5F3FC) else Color(0xFF1E293B),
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
private fun MatrixRow(
    leftLabel: String,
    leftChecked: Boolean,
    onLeft: (Boolean) -> Unit,
    rightLabel: String,
    rightChecked: Boolean,
    onRight: (Boolean) -> Unit,
    textColor: Color
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable { onLeft(!leftChecked) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = leftChecked,
                onCheckedChange = onLeft,
                colors = CheckboxDefaults.colors(
                    checkedColor = HttpCustomPalette.NeonGreen,
                    checkmarkColor = Color(0xFF051A0D)
                )
            )
            Text(leftLabel, fontSize = 11.sp, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable { onRight(!rightChecked) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = rightChecked,
                onCheckedChange = onRight,
                colors = CheckboxDefaults.colors(
                    checkedColor = HttpCustomPalette.NeonGreen,
                    checkmarkColor = Color(0xFF051A0D)
                )
            )
            Text(rightLabel, fontSize = 11.sp, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
