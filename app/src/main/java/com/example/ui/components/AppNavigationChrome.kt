package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.model.BatteryDrainLevel
import com.example.model.VpnAppState
import com.example.model.VpnSkin
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel
import java.util.Locale

private data class DrawerNavItem(
    val module: ActiveModule,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val badgeColor: Color = OmniCyan
)

private data class DrawerShortcutItem(
    val label: String,
    val badge: String? = null,
    val onClick: () -> Unit
)

/**
 * Compact top-level Material 3 [TopAppBar] mounted directly in the main [Scaffold].
 * Houses the three-line hamburger menu icon, active screen/skin title, a direct 1-tap
 * Kill Switch toggle with live status badge & quick-sheet trigger, Log Tabs link, and
 * Settings entry point.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun OmniTopAppBar(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onOpenDrawer: () -> Unit,
    onOpenKillSwitchSheet: () -> Unit,
    onOpenLogTabs: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isDark = state.settings.nightMode
    val barBg = if (isDark) Color(0xFF0A0F1A) else Color(0xFF1E293B)
    val skinAccent = Color(state.activeSkin.brandColorHex)
    val headerTitle = if (state.activeModule == ActiveModule.DASHBOARD) {
        state.activeSkin.displayName
    } else {
        state.activeModule.shortLabel
    }
    val logsActive = state.activeModule == ActiveModule.SPEED_AND_LOGS
    val settingsActive = state.activeModule == ActiveModule.SETTINGS

    val toggleKillSwitch = rememberKillSwitchToggleAction(state = state, viewModel = viewModel)
    val toggleKillSwitchDirect: () -> Unit = { toggleKillSwitch(!state.settings.killSwitch) }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = barBg,
            navigationIconContentColor = Color.White,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        ),
        navigationIcon = {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.testTag("header_open_drawer_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = stringResource(R.string.cd_open_drawer),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(skinAccent)
                )
                Text(
                    text = headerTitle,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        actions = {
            // Direct 1-Tap Kill Switch Toggle + Status Badge & Quick Sheet Trigger
            TopBarKillSwitchToggle(
                state = state,
                onDirectToggle = toggleKillSwitchDirect,
                onOpenSheet = onOpenKillSwitchSheet
            )

            Spacer(Modifier.width(4.dp))

            // Log Tabs Link
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .border(
                        width = 1.dp,
                        color = if (logsActive) OmniCyan else Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(99.dp)
                    )
                    .clickable(onClick = onOpenLogTabs)
                    .testTag("header_log_tabs_btn"),
                shape = RoundedCornerShape(99.dp),
                color = if (logsActive) OmniCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = stringResource(R.string.cd_open_logs),
                        tint = if (logsActive) OmniCyan else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Logs",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (logsActive) OmniCyan else Color.White
                    )
                }
            }

            // Settings Entry Point
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("header_settings_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = if (settingsActive) OmniCyan else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopBarKillSwitchToggle(
    state: VpnAppState,
    onDirectToggle: () -> Unit,
    onOpenSheet: () -> Unit
) {
    val ks = state.killSwitchState
    val enabled = state.settings.killSwitch
    val locked = ks.isTrafficBlocked

    val accent = when {
        locked -> OmniCrimson
        enabled && ks.vpnPermissionGranted -> OmniEmerald
        enabled -> OmniGold
        else -> Color(0xFF94A3B8)
    }
    val statusLabel = when {
        locked -> "LOCKED"
        enabled && ks.vpnPermissionGranted -> "KS ON"
        enabled -> "KS WAIT"
        else -> "KS OFF"
    }

    val pulse = rememberInfiniteTransition(label = "topbar_ks_pulse")
    val lockAlpha by pulse.animateFloat(
        initialValue = if (locked) 0.45f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "topbar_ks_alpha"
    )

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .border(
                width = if (locked || enabled) 1.2.dp else 1.dp,
                color = accent.copy(alpha = if (locked) 0.9f else 0.55f),
                shape = RoundedCornerShape(99.dp)
            )
            .testTag("header_killswitch_pill"),
        shape = RoundedCornerShape(99.dp),
        color = if (locked) Color(0xFF330C18) else accent.copy(alpha = 0.14f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Left tap zone: direct 1-tap toggle ON/OFF (long-press opens status sheet)
            Row(
                modifier = Modifier
                    .combinedClickable(
                        onClick = onDirectToggle,
                        onLongClick = onOpenSheet
                    )
                    .padding(start = 8.dp, end = 5.dp, top = 6.dp, bottom = 6.dp)
                    .testTag("header_killswitch_toggle_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (locked) Icons.Default.Lock else Icons.Default.Shield,
                    contentDescription = stringResource(R.string.cd_killswitch_status_pill),
                    tint = accent,
                    modifier = Modifier
                        .size(13.dp)
                        .alpha(lockAlpha)
                )
                Text(
                    text = statusLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            // Right micro-button: 1-tap opens full Kill Switch status & emergency sheet
            Box(
                modifier = Modifier
                    .height(16.dp)
                    .width(1.dp)
                    .background(accent.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .clickable(onClick = onOpenSheet)
                    .padding(horizontal = 5.dp, vertical = 6.dp)
                    .testTag("header_killswitch_sheet_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_killswitch_status_pill),
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Full left-side [ModalDrawerSheet] incorporating all workspace destinations
 * (Dashboard, Tunnel Health, Bandwidth Trends, Protocol & Payload, Config Unlocker,
 * SNI Finder, Own Server & VPS, Log Tabs, Servers, Accounts, Tools, Settings),
 * all 8 renamed VPN skins, and contextual skin quick actions.
 */
@Composable
fun OmniNavigationDrawerContent(
    state: VpnAppState,
    viewModel: VpnViewModel,
    closeDrawerAndRun: (() -> Unit) -> Unit
) {
    val healthBadge = when {
        state.tunnelHealth.currentLatencyMs != null -> "${state.tunnelHealth.currentLatencyMs}ms"
        state.tunnelThrottle.isThrottlingActive -> "ECO"
        else -> null
    }
    val bandwidthBadge = String.format(Locale.US, "%.0f MB", state.dailyDataUsedMb)
    val logsBadge = if (state.logs.isNotEmpty()) "${state.logs.size}" else null

    val batteryBadge = when {
        state.batteryUsage.drainLevel == BatteryDrainLevel.HIGH -> "HIGH"
        state.batteryUsage.vpnPowerMw > 0f -> String.format(Locale.US, "%.0f mW", state.batteryUsage.vpnPowerMw)
        else -> "${state.batteryUsage.batteryPercent}%"
    }
    val batteryBadgeColor = when (state.batteryUsage.drainLevel) {
        BatteryDrainLevel.HIGH -> OmniCrimson
        BatteryDrainLevel.MODERATE -> OmniGold
        BatteryDrainLevel.CHARGING -> OmniCyan
        BatteryDrainLevel.LOW -> OmniEmerald
    }

    val workspaceItems = listOf(
        DrawerNavItem(ActiveModule.DASHBOARD, "Dashboard", Icons.Default.Home),
        DrawerNavItem(
            ActiveModule.TUNNEL_HEALTH,
            "Tunnel Health",
            Icons.Default.MonitorHeart,
            badge = healthBadge,
            badgeColor = if (state.tunnelThrottle.isThrottlingActive) OmniGold else OmniEmerald
        ),
        DrawerNavItem(
            ActiveModule.BANDWIDTH_TRENDS,
            "Bandwidth Trends",
            Icons.Default.ShowChart,
            badge = bandwidthBadge,
            badgeColor = OmniCyan
        ),
        DrawerNavItem(
            ActiveModule.BATTERY_USAGE,
            "Battery Usage",
            Icons.Default.BatteryStd,
            badge = batteryBadge,
            badgeColor = batteryBadgeColor
        ),
        DrawerNavItem(ActiveModule.PROTOCOLS_PAYLOAD, "Protocol & Payload", Icons.Default.Tune),
        DrawerNavItem(ActiveModule.CONFIG_UNLOCKER, "Config Unlocker", Icons.Default.LockOpen),
        DrawerNavItem(ActiveModule.SNI_FINDER, "SNI Finder", Icons.Default.Radar),
        DrawerNavItem(ActiveModule.OWN_SERVER_VPS, "Own Server & VPS", Icons.Default.Dns),
        DrawerNavItem(
            ActiveModule.SPEED_AND_LOGS,
            "Log Tabs",
            Icons.Default.Terminal,
            badge = logsBadge,
            badgeColor = OmniGold
        ),
        DrawerNavItem(ActiveModule.SERVERS, "Servers & Smart Map", Icons.Default.Public),
        DrawerNavItem(ActiveModule.ACCOUNTS, "Accounts", Icons.Default.ManageAccounts),
        DrawerNavItem(ActiveModule.TOOLS, "Tools", Icons.Default.Build),
        DrawerNavItem(
            ActiveModule.BUILD_DEPLOY,
            "Build & Deploy",
            Icons.Default.SystemUpdateAlt,
            badge = "APK",
            badgeColor = OmniEmerald
        ),
        DrawerNavItem(ActiveModule.SETTINGS, "Settings", Icons.Default.Settings)
    )

    val skinShortcuts = buildSkinQuickShortcuts(state.activeSkin, viewModel, closeDrawerAndRun)

    ModalDrawerSheet(
        modifier = Modifier
            .widthIn(max = 312.dp)
            .navigationBarsPadding(),
        drawerContainerColor = if (state.settings.nightMode) Color(0xFF0A101D) else Color(0xFFF8FAFC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp)
        ) {
            // === DRAWER HEADER ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OmniTunnel Ultra",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(state.activeSkin.brandColorHex)
                    )
                    Text(
                        text = "${state.activeSkin.displayName} • ${state.activeProtocol.shortTag}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.toggleMobileFrameMode() },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("drawer_viewport_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (state.settings.mobileFrameMode) Icons.Default.DesktopWindows else Icons.Default.PhoneAndroid,
                            contentDescription = stringResource(R.string.cd_toggle_viewport),
                            tint = OmniCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleNightMode() },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("drawer_theme_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (state.settings.nightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = OmniGold,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            // === SECTION 1: ALL WORKSPACE MODULES ===
            Text(
                text = "WORKSPACE",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = OmniCyan,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            workspaceItems.forEach { item ->
                val isSelected = state.activeModule == item.module
                NavigationDrawerItem(
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    label = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            item.badge?.let { badgeText ->
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = item.badgeColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = item.badgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    },
                    selected = isSelected,
                    onClick = {
                        closeDrawerAndRun {
                            if (item.module == ActiveModule.SPEED_AND_LOGS) {
                                viewModel.openSpeedAndLogsTab(0)
                            } else {
                                viewModel.navigateModule(item.module)
                            }
                        }
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = Color(state.activeSkin.brandColorHex).copy(alpha = 0.18f),
                        selectedIconColor = Color(state.activeSkin.brandColorHex),
                        selectedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 1.dp)
                        .height(46.dp)
                        .testTag("drawer_nav_${item.module.name.lowercase()}")
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // === SECTION 2: ALL 8 RENAMED UI SKINS ===
            Text(
                text = "ALL 8 UI SKINS",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = OmniGold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VpnSkin.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { skin ->
                            val isActiveSkin = state.activeSkin == skin
                            val accent = Color(skin.brandColorHex)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isActiveSkin) 1.5.dp else 1.dp,
                                        color = if (isActiveSkin) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        closeDrawerAndRun { viewModel.selectSkin(skin) }
                                    }
                                    .testTag("drawer_skin_${skin.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isActiveSkin) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 9.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = skin.displayName,
                                            fontSize = 11.sp,
                                            fontWeight = if (isActiveSkin) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isActiveSkin) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // === SECTION 3: CONTEXTUAL SKIN SHORTCUTS ===
            if (skinShortcuts.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "${state.activeSkin.displayName.uppercase(Locale.US)} SHORTCUTS",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(state.activeSkin.brandColorHex),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                skinShortcuts.forEach { shortcut ->
                    NavigationDrawerItem(
                        label = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(shortcut.label, fontSize = 12.sp)
                                shortcut.badge?.let {
                                    Text(
                                        it,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = OmniGold
                                    )
                                }
                            }
                        },
                        selected = false,
                        onClick = shortcut.onClick,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 1.dp)
                            .height(42.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun buildSkinQuickShortcuts(
    skin: VpnSkin,
    viewModel: VpnViewModel,
    runAndClose: (() -> Unit) -> Unit
): List<DrawerShortcutItem> {
    return when (skin) {
        VpnSkin.EXPRESS_VPN -> listOf(
            DrawerShortcutItem("Split Tunneling") { runAndClose { viewModel.openSettingsTab(6) } },
            DrawerShortcutItem("Saved Advanced Profiles") { runAndClose { viewModel.openSettingsTab(1) } },
            DrawerShortcutItem("Protocol Optimizer") { runAndClose { viewModel.openSettingsTab(2) } }
        )
        VpnSkin.HTTP_INJECTOR -> listOf(
            DrawerShortcutItem("Hotshare Tether") { runAndClose { viewModel.openSettingsTab(7) } },
            DrawerShortcutItem("SoftEther RPC") { runAndClose { viewModel.openOwnServerTab(1) } },
            DrawerShortcutItem("VPS Setup Scripts") { runAndClose { viewModel.openOwnServerTab(3) } }
        )
        VpnSkin.HTTP_CUSTOM -> listOf(
            DrawerShortcutItem("Tunnel Type Matrix") { runAndClose { viewModel.openModal(ActiveModal.TunnelTypeMatrix) } },
            DrawerShortcutItem("SlowDNS / Hysteria Presets") { runAndClose { viewModel.openModal(ActiveModal.TweakPresetPicker) } },
            DrawerShortcutItem("Anti-DPI Fragmentation") { runAndClose { viewModel.openSettingsTab(3) } }
        )
        VpnSkin.PROTON_VPN -> listOf(
            DrawerShortcutItem("Toggle Secure Core") { runAndClose { viewModel.toggleSecureCore() } },
            DrawerShortcutItem("Cycle NetShield") { runAndClose { viewModel.cycleNetShieldLevel() } }
        )
        VpnSkin.NORD_VPN -> listOf(
            DrawerShortcutItem("Toggle Meshnet VPS Exit") { runAndClose { viewModel.toggleMeshnetRouteThroughVps() } },
            DrawerShortcutItem("Remote JSON Sync") { runAndClose { viewModel.openOwnServerTab(0) } }
        )
        VpnSkin.STRONGHOLD -> listOf(
            DrawerShortcutItem("Run Ping Radar Sweep", "LIVE") { runAndClose { viewModel.runPingRadarSweep() } },
            DrawerShortcutItem("SoftEther RPC") { runAndClose { viewModel.openOwnServerTab(1) } }
        )
        VpnSkin.IZPH_PRO -> listOf(
            DrawerShortcutItem("V2Ray / Xray Sub Sync") { runAndClose { viewModel.openOwnServerTab(2) } },
            DrawerShortcutItem("VPS Setup Scripts") { runAndClose { viewModel.openOwnServerTab(3) } }
        )
        VpnSkin.VIP_SNIPHER -> listOf(
            DrawerShortcutItem("Own Web Server Sync") { runAndClose { viewModel.openOwnServerTab(0) } },
            DrawerShortcutItem("SoftEther Admin RPC") { runAndClose { viewModel.openOwnServerTab(1) } }
        )
    }
}
