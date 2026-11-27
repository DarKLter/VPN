package com.example.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModule
import com.example.model.VpnAppState
import com.example.ui.components.BandwidthUsageAnalyticsWorkspace
import com.example.ui.components.TunnelHealthCard
import com.example.ui.components.TunnelHeatmapCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel

/**
 * Dedicated full-screen Tunnel Health view opened from the left three-line menu.
 */
@Composable
fun TunnelHealthScreen(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    LaunchedEffect(Unit) {
        if (state.tunnelHealth.samples.isEmpty()) {
            viewModel.probeTunnelHealthNow()
        }
    }

    val throttle = state.tunnelThrottle
    val health = state.tunnelHealth
    val server = state.activeServer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .testTag("tunnel_health_screen")
    ) {
        ModuleHeaderBar(
            title = "Tunnel Health",
            subtitle = "${state.activeProtocol.shortTag} • ${server?.city ?: "Global"} • Active ICMP / TCP RTT",
            onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TunnelHealthCard(
                state = state,
                onToggleExpanded = {},
                onToggleTarget = { viewModel.toggleTunnelHealthTarget() },
                onProbeNow = { viewModel.probeTunnelHealthNow() },
                onClearHistory = { viewModel.clearTunnelHealthHistory() },
                alwaysExpanded = true
            )

            // Active Tunnel & Battery Throttle Cadence Diagnostics Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .border(
                        1.dp,
                        (if (throttle.isThrottlingActive) OmniGold else OmniCyan).copy(alpha = 0.35f),
                        RoundedCornerShape(14.dp)
                    ),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LIVE TRANSPORT & CADENCE DIAGNOSTICS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniCyan
                    )
                    TelemetryInfoRow("Connection State", state.connectionState.label, OmniEmerald)
                    TelemetryInfoRow(
                        "Active Endpoint",
                        "${server?.flag ?: ""} ${server?.name ?: "None"} (:${server?.port ?: state.activeProtocol.defaultPort})",
                        MaterialTheme.colorScheme.onSurface
                    )
                    TelemetryInfoRow(
                        "Probe Transport",
                        "${health.lastProbeMode.label} → ${health.activeTarget}",
                        OmniCyan
                    )
                    TelemetryInfoRow(
                        "TUN MTU / KeepAlive",
                        "MTU ${state.settings.mtu} • KA ${throttle.effectiveKeepAliveSec}s",
                        OmniGold
                    )
                    TelemetryInfoRow(
                        "Battery Throttle",
                        if (throttle.isThrottlingActive) {
                            "ECO ACTIVE (Probes ${throttle.effectiveProbeIntervalSec}s)"
                        } else {
                            "Normal (${throttle.batteryPercent}% • Probes ${throttle.effectiveProbeIntervalSec}s)"
                        },
                        if (throttle.isThrottlingActive) OmniGold else OmniEmerald
                    )
                }
            }

            // Quick Actions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.openSpeedAndLogsTab(0) },
                    colors = ButtonDefaults.buttonColors(containerColor = OmniCyan),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("health_open_log_tabs_btn")
                ) {
                    Text("Open Log Tabs", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { viewModel.openSettingsTab(2) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("health_open_tunnel_settings_btn")
                ) {
                    Text("Tunnel Settings", fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * Dedicated full-screen Bandwidth Trends view opened from the left three-line menu.
 */
@Composable
fun BandwidthTrendsScreen(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .testTag("bandwidth_trends_screen")
    ) {
        ModuleHeaderBar(
            title = "Bandwidth Trends",
            subtitle = "Daily 24h / Weekly 7d Analytics & 60m Tunnel Heatmap",
            onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
        )

        BandwidthUsageAnalyticsWorkspace(
            state = state,
            onSelectRange = { viewModel.setBandwidthRange(it) },
            onSelectChartStyle = { viewModel.setBandwidthChartStyle(it) },
            onSelectSeriesFilter = { viewModel.setBandwidthSeriesFilter(it) },
            onResetHistory = { viewModel.resetBandwidthHistory() },
            modifier = Modifier.weight(1f),
            extraContent = {
                TunnelHeatmapCard(
                    state = state,
                    onProbeNow = { viewModel.probeTunnelHealthNow() },
                    onResetHeatmap = { viewModel.resetTunnelHeatmap() }
                )
            }
        )
    }
}

@Composable
private fun TelemetryInfoRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
