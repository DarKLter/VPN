package com.example.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.SmartConnectCandidate
import com.example.model.UserOriginNode
import com.example.model.VpnAppState
import com.example.ui.components.WorldMapCanvas
import com.example.ui.components.WorldMapTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.GeodesicMathEngine
import com.example.viewmodel.VpnViewModel

@Composable
fun SmartConnectMapWorkspace(
    state: VpnAppState,
    viewModel: VpnViewModel,
    modifier: Modifier = Modifier
) {
    val sc = state.smartConnect
    var showOriginPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // === ORIGIN NODE & ONE-TAP SMART CONNECT HEADER ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, OmniCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = OmniCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Origin: ${sc.origin.label}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${sc.origin.sourceLabel} • ${String.format(java.util.Locale.US, "%.2f°, %.2f°", sc.origin.lat, sc.origin.lng)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showOriginPicker = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("smart_connect_origin_btn")
                    ) {
                        Icon(
                            Icons.Default.Public,
                            contentDescription = stringResource(R.string.cd_change_origin),
                            modifier = Modifier.size(14.dp),
                            tint = OmniCyan
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Origin", fontSize = 11.sp)
                    }
                }

                Button(
                    onClick = { viewModel.runSmartConnect() },
                    enabled = !sc.isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OmniEmerald,
                        contentColor = Color(0xFF031710)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("smart_connect_run_btn")
                ) {
                    if (sc.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF031710)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Probing 3 Closest Regional Hubs…", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_smart_connect),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Smart Connect (Auto-Ping 3 Closest Hubs)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Text(
                    text = sc.statusMessage,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (sc.winnerServerId != null) OmniEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // === INTERACTIVE GEODESIC LATENCY WORLD MAP ===
        WorldMapCanvas(
            servers = state.servers,
            activeServer = state.activeServer,
            originServer = state.originServer,
            connectionState = state.connectionState,
            secureCoreEnabled = state.settings.secureCoreEnabled,
            secureCoreHub = state.settings.secureCoreHub,
            theme = WorldMapTheme.NORD,
            isDark = state.settings.nightMode,
            onConnectServer = { srv -> viewModel.connectToServer(srv.id) },
            userOrigin = sc.origin,
            smartConnectState = sc,
            onSmartConnect = { viewModel.runSmartConnect() },
            onProbeServer = { srv -> viewModel.probeSingleServerOnMap(srv.id) },
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
        )

        // Latency Color Legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hover or tap/scrub arcs & pins for live RTT",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LatencyLegendPill("<60ms", OmniEmerald)
                LatencyLegendPill("<120ms", OmniCyan)
                LatencyLegendPill("<200ms", OmniGold)
                LatencyLegendPill("200+", OmniCrimson)
            }
        }

        // === 3 CLOSEST REGIONAL HUBS LIVE RACE CARDS ===
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Radar, contentDescription = null, tint = OmniCyan, modifier = Modifier.size(16.dp))
            Text(
                text = "3 CLOSEST REGIONAL HUBS FROM ${sc.origin.countryCode}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = OmniCyan
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sc.candidates.forEachIndexed { idx, cand ->
                SmartConnectCandidateCard(
                    rank = idx + 1,
                    candidate = cand,
                    onClick = { viewModel.connectToServer(cand.serverId) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
    }

    if (showOriginPicker) {
        OriginNodePickerDialog(
            currentOrigin = sc.origin,
            onSelectAuto = {
                viewModel.setManualOrigin(null)
                showOriginPicker = false
            },
            onSelectPreset = { preset ->
                viewModel.setManualOrigin(preset)
                showOriginPicker = false
            },
            onDismiss = { showOriginPicker = false }
        )
    }
}

@Composable
private fun SmartConnectCandidateCard(
    rank: Int,
    candidate: SmartConnectCandidate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pingColor = when {
        candidate.livePingMs == null -> OmniCyan
        candidate.livePingMs < 60 -> OmniEmerald
        candidate.livePingMs < 120 -> OmniCyan
        candidate.livePingMs < 200 -> OmniGold
        else -> OmniCrimson
    }
    val borderColor = if (candidate.isWinner) OmniEmerald else pingColor.copy(alpha = 0.35f)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(if (candidate.isWinner) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("smart_connect_candidate_$rank"),
        shape = RoundedCornerShape(12.dp),
        color = if (candidate.isWinner) OmniEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(candidate.flag, fontSize = 18.sp)
                if (candidate.isWinner) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Fastest regional hub",
                        tint = OmniEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Text(
                        "#$rank",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = candidate.city,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = GeodesicMathEngine.formatDistanceKm(candidate.distanceKm),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (candidate.isProbing) {
                Text(
                    text = "Probing…",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniGold
                )
            } else {
                Text(
                    text = candidate.livePingMs?.let { "$it ms" } ?: "Tap ping",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = pingColor
                )
            }
            if (candidate.isWinner) {
                Text(
                    text = "FASTEST",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniEmerald
                )
            }
        }
    }
}

@Composable
private fun LatencyLegendPill(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OriginNodePickerDialog(
    currentOrigin: UserOriginNode,
    onSelectAuto: () -> Unit,
    onSelectPreset: (UserOriginNode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Map Origin Node", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            1.dp,
                            if (!currentOrigin.isManualOverride) OmniEmerald else OmniCyan.copy(alpha = 0.35f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(onClick = onSelectAuto)
                        .testTag("origin_preset_auto"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Auto-Detect (Timezone / Live IP)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OmniEmerald)
                        Text("Privacy-first — zero Android location permissions", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                GeodesicMathEngine.originPresets.forEach { preset ->
                    val selected = currentOrigin.isManualOverride && currentOrigin.label == preset.label
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (selected) OmniCyan else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectPreset(preset) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) OmniCyan.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(preset.label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            Text(
                                "${preset.countryCode} • ${String.format(java.util.Locale.US, "%.1f°, %.1f°", preset.lat, preset.lng)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
