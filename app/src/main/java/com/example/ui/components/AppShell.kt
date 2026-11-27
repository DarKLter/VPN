package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.ActiveModal
import com.example.model.ActiveModule
import com.example.model.ConnectionState
import com.example.model.VpnAppState
import com.example.model.VpnSkin
import com.example.ui.modules.AccountManagerView
import com.example.ui.modules.BandwidthTrendsScreen
import com.example.ui.modules.BatteryUsageScreen
import com.example.ui.modules.BuildAndDeployScreen
import com.example.ui.modules.ConfigVaultView
import com.example.ui.modules.LiveLogConsoleView
import com.example.ui.modules.OwnServerPanelView
import com.example.ui.modules.PayloadStudioView
import com.example.ui.modules.ServersDirectoryView
import com.example.ui.modules.SettingsWorkspaceView
import com.example.ui.modules.SniHostScannerView
import com.example.ui.modules.ToolsHubView
import com.example.ui.modules.TunnelHealthScreen
import com.example.ui.skins.ExpressVpnSkin
import com.example.ui.skins.HttpCustomSkin
import com.example.ui.skins.HttpInjectorSkin
import com.example.ui.skins.IzphProSkin
import com.example.ui.skins.NordVpnSkin
import com.example.ui.skins.ProtonVpnSkin
import com.example.ui.skins.StrongholdVpnSkin
import com.example.ui.skins.VipSnipherSkin
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel
import kotlinx.coroutines.launch

private val MAP_INTERACTIVE_SKINS = setOf(
    VpnSkin.PROTON_VPN,
    VpnSkin.NORD_VPN,
    VpnSkin.STRONGHOLD
)

@Composable
fun OmniTunnelAppShell(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var askedNotifPermThisSession by remember { mutableStateOf(false) }
    var showKillSwitchSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Service continues gracefully even if notification permission is declined
    }

    LaunchedEffect(state.connectionState) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotifPermThisSession &&
            state.connectionState != ConnectionState.DISCONNECTED
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotifPermThisSession = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Close drawer first on system Back; otherwise return from secondary modules to Dashboard
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && state.activeModule != ActiveModule.DASHBOARD) {
        viewModel.navigateModule(ActiveModule.DASHBOARD)
    }

    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val closeDrawerAndRun: (() -> Unit) -> Unit = { action ->
        scope.launch {
            drawerState.close()
            action()
        }
    }

    // Enable edge-swipe drawer everywhere except interactive geodesic world-map views
    val isInteractiveMapView = state.activeModule == ActiveModule.SERVERS ||
        (state.activeModule == ActiveModule.DASHBOARD && state.activeSkin in MAP_INTERACTIVE_SKINS)
    val drawerGesturesEnabled = drawerState.isOpen || !isInteractiveMapView

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerGesturesEnabled,
        drawerContent = {
            OmniNavigationDrawerContent(
                state = state,
                viewModel = viewModel,
                closeDrawerAndRun = closeDrawerAndRun
            )
        }
    ) {
        Scaffold(
            topBar = {
                OmniTopAppBar(
                    state = state,
                    viewModel = viewModel,
                    onOpenDrawer = openDrawer,
                    onOpenKillSwitchSheet = { showKillSwitchSheet = true },
                    onOpenLogTabs = { viewModel.openSpeedAndLogsTab(0) },
                    onOpenSettings = { viewModel.navigateModule(ActiveModule.SETTINGS) }
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = if (state.settings.nightMode) Color(0xFF06090E) else Color(0xFFE2E8F0)
        ) { innerPadding ->
            // === WORKSPACE CONTAINER (Mobile Frame vs Full-Screen) ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                val frameModifier = if (state.settings.mobileFrameMode) {
                    Modifier
                        .widthIn(max = 412.dp)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(2.dp, OmniCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                } else {
                    Modifier.fillMaxSize()
                }

                Column(modifier = frameModifier) {
                    // Android Notification-Style Live Speed Bar when connected
                    AnimatedVisibility(
                        visible = state.connectionState == ConnectionState.CONNECTED &&
                            state.settings.showNotificationSpeedBar
                    ) {
                        NotificationSpeedBar(
                            state = state,
                            onDisconnect = { viewModel.disconnectTunnel() },
                            onTapBar = { viewModel.openSpeedAndLogsTab(0) }
                        )
                    }

                    // Live Service Auto-Reconnect, Network Watchdog & Kill Switch Lock Banner
                    AnimatedVisibility(
                        visible = state.connectionState == ConnectionState.CONNECTED ||
                            state.connectionState == ConnectionState.RECONNECTING ||
                            state.watchdog.isReconnecting ||
                            state.watchdog.serviceRunning ||
                            state.killSwitchState.isTrafficBlocked
                    ) {
                        DashboardWatchdogBadgeStrip(
                            state = state,
                            onOpenWatchdogSettings = { viewModel.openSettingsTab(2) },
                            onRetryNow = {
                                if (state.killSwitchState.isTrafficBlocked) {
                                    viewModel.retryFromKillSwitchLock()
                                } else {
                                    viewModel.retryReconnectNow()
                                }
                            },
                            onCancelReconnect = {
                                if (state.killSwitchState.isTrafficBlocked) {
                                    viewModel.unlockKillSwitchAndDisconnect()
                                } else {
                                    viewModel.cancelReconnectAndDisconnect()
                                }
                            }
                        )
                    }

                    // Active Skin or Sub-Module Host
                    Box(modifier = Modifier.weight(1f)) {
                        when (state.activeModule) {
                            ActiveModule.DASHBOARD -> {
                                when (state.activeSkin) {
                                    VpnSkin.EXPRESS_VPN -> ExpressVpnSkin(state, viewModel, openDrawer)
                                    VpnSkin.HTTP_INJECTOR -> HttpInjectorSkin(state, viewModel, openDrawer)
                                    VpnSkin.HTTP_CUSTOM -> HttpCustomSkin(state, viewModel, openDrawer)
                                    VpnSkin.PROTON_VPN -> ProtonVpnSkin(state, viewModel, openDrawer)
                                    VpnSkin.NORD_VPN -> NordVpnSkin(state, viewModel, openDrawer)
                                    VpnSkin.STRONGHOLD -> StrongholdVpnSkin(state, viewModel, openDrawer)
                                    VpnSkin.IZPH_PRO -> IzphProSkin(state, viewModel, openDrawer)
                                    VpnSkin.VIP_SNIPHER -> VipSnipherSkin(state, viewModel, openDrawer)
                                }
                            }
                            ActiveModule.TUNNEL_HEALTH -> TunnelHealthScreen(state, viewModel)
                            ActiveModule.BANDWIDTH_TRENDS -> BandwidthTrendsScreen(state, viewModel)
                            ActiveModule.BATTERY_USAGE -> BatteryUsageScreen(state, viewModel)
                            ActiveModule.PROTOCOLS_PAYLOAD -> PayloadStudioView(state, viewModel)
                            ActiveModule.CONFIG_UNLOCKER -> ConfigVaultView(state, viewModel)
                            ActiveModule.SNI_FINDER -> SniHostScannerView(state, viewModel)
                            ActiveModule.OWN_SERVER_VPS -> OwnServerPanelView(state, viewModel)
                            ActiveModule.SPEED_AND_LOGS -> LiveLogConsoleView(state, viewModel)
                            ActiveModule.SERVERS -> ServersDirectoryView(state, viewModel)
                            ActiveModule.ACCOUNTS -> AccountManagerView(state, viewModel)
                            ActiveModule.TOOLS -> ToolsHubView(state, viewModel)
                            ActiveModule.BUILD_DEPLOY -> BuildAndDeployScreen(state, viewModel)
                            ActiveModule.SETTINGS -> SettingsWorkspaceView(state, viewModel)
                        }
                    }
                }
            }
        }
    }

    // === KILL SWITCH QUICK TOGGLE & STATUS SHEET ===
    if (showKillSwitchSheet) {
        KillSwitchQuickSheet(
            state = state,
            viewModel = viewModel,
            onDismiss = { showKillSwitchSheet = false }
        )
    }

    // === SHARED MODAL ROUTER ===
    when (state.activeModal) {
        ActiveModal.None -> Unit
        ActiveModal.TunnelTypeMatrix -> TunnelTypeMatrixDialog(state, viewModel) { viewModel.dismissModal() }
        ActiveModal.ServerPicker -> ServerPickerDialog(state, viewModel) { viewModel.dismissModal() }
        ActiveModal.TweakPresetPicker -> TweakPresetPickerDialog(state, viewModel) { viewModel.dismissModal() }
        ActiveModal.PayloadEditor -> PayloadEditorDialog(state, viewModel) { viewModel.dismissModal() }
        ActiveModal.SniProxyEditor -> SniProxyEditorDialog(state, viewModel) { viewModel.dismissModal() }
        ActiveModal.ConfigAction -> ConfigActionDialog(state, viewModel) { viewModel.dismissModal() }
    }

    // === REMOTE JSON PANEL UPDATE AVAILABLE MODAL (appdetails.json) ===
    val remoteUpdate = state.remoteUpdateInfo
    if (state.showRemoteUpdateModal && remoteUpdate != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissRemoteUpdateModal() },
            title = {
                Text(remoteUpdate.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OmniGold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Version ${remoteUpdate.version} • Package Size: ${remoteUpdate.size}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = OmniCyan
                    )
                    Text(remoteUpdate.description, fontSize = 13.sp)
                    Text(
                        "Synced from remote appdetails.json • Panel Ads Flag: ${if (remoteUpdate.adsEnabled) "Enabled" else "Disabled"}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissRemoteUpdateModal()
                        viewModel.notifyMessage("OmniTunnel v${remoteUpdate.version} manifest applied")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OmniCyan)
                ) {
                    Text("Apply Update", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissRemoteUpdateModal() }) {
                    Text("Later")
                }
            }
        )
    }
}

@Composable
private fun DashboardWatchdogBadgeStrip(
    state: VpnAppState,
    onOpenWatchdogSettings: () -> Unit,
    onRetryNow: () -> Unit,
    onCancelReconnect: () -> Unit
) {
    val w = state.watchdog
    val ks = state.killSwitchState
    val reconnecting = state.connectionState == ConnectionState.RECONNECTING || w.isReconnecting
    val limitLabel = if (w.maxAttempts <= 0) "∞" else "${w.maxAttempts}"

    if (ks.isTrafficBlocked) {
        val pulse = rememberInfiniteTransition(label = "killswitch_pulse")
        val lockAlpha by pulse.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
            label = "lock_alpha"
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .border(1.5.dp, OmniCrimson.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                .testTag("dashboard_killswitch_lock_banner"),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF2A0B14)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.cd_killswitch_lock),
                            tint = OmniCrimson,
                            modifier = Modifier
                                .size(16.dp)
                                .alpha(lockAlpha)
                        )
                        Spacer(Modifier.width(7.dp))
                        Column {
                            Text(
                                text = buildString {
                                    append("KILL SWITCH LOCKED • TRAFFIC BLOCKED")
                                    if (reconnecting && w.nextRetryInSec > 0) {
                                        append(" (${w.nextRetryInSec}s)")
                                    }
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniCrimson,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val modeInfo = if (ks.enforcedViaVpnTun) {
                                "Blackhole TUN • ${ks.blockedPacketsCount} pkts dropped"
                            } else {
                                "VPN Consent Required in Settings"
                            }
                            Text(
                                text = "$modeInfo • ${ks.lockReason}",
                                fontSize = 10.sp,
                                color = Color(0xFFFECDD3),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRetryNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OmniGold,
                            contentColor = Color(0xFF1A1204)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .testTag("killswitch_retry_now_btn")
                    ) {
                        Text(
                            if (reconnecting) "Retry Now (${w.currentAttempt.coerceAtLeast(1)}/$limitLabel)" else "Reconnect Tunnel",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onCancelReconnect,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .testTag("killswitch_unlock_stop_btn")
                    ) {
                        Text("Unlock & Disconnect", fontSize = 10.sp, color = Color(0xFFFDA4AF), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else if (reconnecting) {
        val pulse = rememberInfiniteTransition(label = "watchdog_pulse")
        val dotAlpha by pulse.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "dot_alpha"
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .border(1.dp, OmniGold.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                .testTag("dashboard_watchdog_reconnecting_banner"),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF231908)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .alpha(dotAlpha)
                                .clip(CircleShape)
                                .background(OmniGold)
                        )
                        Spacer(Modifier.width(7.dp))
                        Column {
                            Text(
                                text = buildString {
                                    append("RECONNECTING (${w.currentAttempt.coerceAtLeast(1)}/$limitLabel)")
                                    if (w.nextRetryInSec > 0) append(" • in ${w.nextRetryInSec}s")
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${w.networkTransport} • ${w.lastEventReason}",
                                fontSize = 10.sp,
                                color = Color(0xFFE5D4B3),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onRetryNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OmniGold,
                                contentColor = Color(0xFF1A1204)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("watchdog_retry_now_btn")
                        ) {
                            Text("Retry Now", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onCancelReconnect,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("watchdog_cancel_btn")
                        ) {
                            Text("Cancel", fontSize = 10.sp, color = OmniCrimson)
                        }
                    }
                }
            }
        }
    } else {
        val autoOn = state.settings.autoReconnect
        val accent = if (autoOn) OmniEmerald else Color(0xFF94A3B8)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                .clickable(onClick = onOpenWatchdogSettings)
                .testTag("dashboard_watchdog_badge"),
            shape = RoundedCornerShape(9.dp),
            color = if (state.settings.nightMode) Color(0xFF0C1524) else Color(0xFFF1F5F9)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (w.networkTransport == "Offline") Icons.Default.WifiOff else Icons.Default.Wifi,
                        contentDescription = null,
                        tint = if (w.networkTransport == "Offline") OmniCrimson else OmniCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = w.networkTransport,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (w.networkTransport == "Offline") OmniCrimson else OmniCyan
                    )
                    Text("•", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = stringResource(R.string.cd_watchdog_settings),
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (autoOn) "Watchdog ON" else "Watchdog OFF",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.settings.killSwitch) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = OmniCrimson.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "KILL SWITCH",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniCrimson,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (w.successfulRecoveries > 0) {
                        Text(
                            text = "${w.successfulRecoveries}x restored",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = OmniGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
