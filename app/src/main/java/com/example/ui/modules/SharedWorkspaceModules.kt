package com.example.ui.modules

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.ActiveModule
import com.example.model.LogLevel
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import com.example.ui.components.BandwidthSparklineCanvas
import com.example.ui.components.PayloadSyntaxText
import com.example.ui.components.SignalStrengthBars
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel

@Composable
fun ModuleHeaderBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back_to_dashboard)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun LiveLogConsoleView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    SpeedAndLogsHost(
        state = state,
        viewModel = viewModel,
        embedded = embedded
    )
}

@Composable
fun ServersDirectoryView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    GlobalServerDirectoryView(
        state = state,
        viewModel = viewModel,
        embedded = embedded
    )
}

@Composable
fun ToolsHubView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.navigationBarsPadding() else Modifier)
    ) {
        if (!embedded) {
            ModuleHeaderBar(
                title = "Tunneling Tools Hub",
                subtitle = "Unified Part 1–6 engineering utilities",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToolLaunchCard(
                title = "Protocols & Payload Generator",
                subtitle = "Compose HTTP/WS/TLS payloads, test tweak presets & tunnel matrices",
                icon = Icons.Default.Tune,
                accent = OmniCyan
            ) { viewModel.navigateModule(ActiveModule.PROTOCOLS_PAYLOAD) }

            ToolLaunchCard(
                title = "Config Vault & Unlocker",
                subtitle = "Inspect, export, lock & import .ehi, .hc, .ovpn, .hat configs",
                icon = Icons.Default.VpnKey,
                accent = OmniGold
            ) { viewModel.navigateModule(ActiveModule.CONFIG_UNLOCKER) }

            ToolLaunchCard(
                title = "SNI Host Checker & IP Hunter",
                subtitle = "Probe bug hosts, SNI TLS endpoints & clean carrier IP ranges",
                icon = Icons.Default.Search,
                accent = OmniEmerald
            ) { viewModel.navigateModule(ActiveModule.SNI_FINDER) }

            ToolLaunchCard(
                title = "Own Web Server, SoftEther RPC & VPS",
                subtitle = "Self-hosted tunnel panel, SoftEther hub RPC & installer scripts",
                icon = Icons.Default.Storage,
                accent = OmniAmber
            ) { viewModel.navigateModule(ActiveModule.OWN_SERVER_VPS) }

            ToolLaunchCard(
                title = "Speed Test & Live Diagnostics",
                subtitle = "Run multi-protocol throughput benchmark and inspect console logs",
                icon = Icons.Default.Speed,
                accent = Color(0xFF38BDF8)
            ) { viewModel.navigateModule(ActiveModule.SPEED_AND_LOGS) }

            ToolLaunchCard(
                title = "Hotshare Proxy & Tethering",
                subtitle = "Port ${state.settings.hotsharePort} • ${if (state.settings.hotshareEnabled) "Active" else "Standby"}",
                icon = Icons.Default.Dns,
                accent = Color(0xFFA78BFA)
            ) { viewModel.navigateModule(ActiveModule.SETTINGS) }
        }
    }
}

@Composable
private fun ToolLaunchCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PayloadStudioView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    ProtocolStudioHost(
        state = state,
        viewModel = viewModel,
        embedded = embedded
    )
}

@Composable
fun ConfigVaultView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    ConfigVaultInspectorHost(
        state = state,
        viewModel = viewModel,
        embedded = embedded
    )
}

@Composable
fun SniHostScannerView(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    SniAndPrivacyHost(
        state = state,
        viewModel = viewModel,
        embedded = false
    )
}

@Composable
fun OwnServerPanelView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    OwnServerSuiteHost(
        state = state,
        viewModel = viewModel,
        embedded = embedded
    )
}

@Composable
fun AccountManagerView(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    AccountPortalView(
        state = state,
        viewModel = viewModel,
        embedded = embedded
    )
}
