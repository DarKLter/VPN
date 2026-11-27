package com.example.ui.modules

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModule
import com.example.model.LogLevel
import com.example.model.VpnAppState
import com.example.ui.components.BandwidthUsageAnalyticsWorkspace
import com.example.ui.components.TunnelHeatmapCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.viewmodel.VpnViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedAndLogsHost(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(state.speedAndLogsInitialTab) }
    LaunchedEffect(state.speedAndLogsInitialTab) {
        selectedTab = state.speedAndLogsInitialTab.coerceIn(0, 2)
    }
    val tabs = listOf("Live Logs", "Speed Test", "Usage Trends")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.navigationBarsPadding() else Modifier)
    ) {
        if (!embedded) {
            ModuleHeaderBar(
                title = "Log Tabs",
                subtitle = "${state.activeProtocol.shortTag} engine • ${state.logs.size} diagnostic events",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { idx, label ->
                val tabTag = when (idx) {
                    0 -> "tab_live_logs"
                    1 -> "tab_speed_test"
                    else -> "tab_usage_trends"
                }
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag(tabTag),
                    text = {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> ProtocolLiveTerminalTab(state = state, viewModel = viewModel)
                1 -> SpeedTestStudioTab(state = state, viewModel = viewModel)
                else -> BandwidthUsageAnalyticsWorkspace(
                    state = state,
                    onSelectRange = { viewModel.setBandwidthRange(it) },
                    onSelectChartStyle = { viewModel.setBandwidthChartStyle(it) },
                    onSelectSeriesFilter = { viewModel.setBandwidthSeriesFilter(it) },
                    onResetHistory = { viewModel.resetBandwidthHistory() },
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
    }
}

@Composable
private fun ProtocolLiveTerminalTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var levelFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var autoScroll by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    val filteredLogs = remember(state.logs, levelFilter, searchQuery) {
        state.logs.filter { log ->
            val matchLevel = when (levelFilter) {
                "INFO" -> log.level == LogLevel.INFO
                "HANDSHAKE" -> log.level == LogLevel.HANDSHAKE
                "TRAFFIC" -> log.level == LogLevel.TRAFFIC
                "WARN/ERR" -> log.level == LogLevel.WARN || log.level == LogLevel.ERROR
                else -> true
            }
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                log.message.contains(q, true) ||
                log.source.contains(q, true) ||
                log.level.tag.contains(q, true)
            matchLevel && matchQuery
        }
    }

    val exportedLogText = remember(filteredLogs) {
        filteredLogs.joinToString("\n") { "[${it.timestamp}] ${it.level.tag} ${it.source}: ${it.message}" }
    }

    val saveLogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportedLogText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.notifyMessage("Saved terminal logs (.txt)")
            }.onFailure {
                viewModel.notifyMessage("Export failed: ${it.message}")
            }
        }
    }

    LaunchedEffect(filteredLogs.size, autoScroll) {
        if (autoScroll && filteredLogs.isNotEmpty()) {
            listState.animateScrollToItem(filteredLogs.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL", "INFO", "HANDSHAKE", "TRAFFIC", "WARN/ERR").forEach { tag ->
                FilterChip(
                    selected = levelFilter == tag,
                    onClick = { levelFilter = tag },
                    label = { Text(tag, fontSize = 11.sp) }
                )
            }
        }

        // Search + Auto-Scroll Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search logs (SNI, REALITY, QUIC...)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_log_search")
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Auto-Scroll", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Switch(checked = autoScroll, onCheckedChange = { autoScroll = it })
            }
        }

        // Action Bar: Copy, Save .txt, Share, Connect/Disconnect, Clear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(exportedLogText))
                    viewModel.notifyMessage("Copied ${filteredLogs.size} log lines")
                },
                modifier = Modifier.testTag("terminal_copy_log_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { saveLogLauncher.launch("omnitunnel-logs.txt") },
                modifier = Modifier.testTag("terminal_save_txt_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save .txt", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "OmniTunnel Ultra Diagnostic Logs")
                        putExtra(Intent.EXTRA_TEXT, exportedLogText)
                    }
                    context.startActivity(Intent.createChooser(share, "Share Logs"))
                }
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share", fontSize = 11.sp)
            }
            OutlinedButton(onClick = { viewModel.toggleConnection() }) {
                Text(if (state.connectionState.name == "CONNECTED") "Disconnect" else "Test Connect", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { viewModel.clearLogs() },
                modifier = Modifier.testTag("terminal_clear_btn")
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp), tint = OmniCrimson)
                Spacer(Modifier.width(3.dp))
                Text("Clear", fontSize = 11.sp, color = OmniCrimson)
            }
        }

        // High-Contrast Monospace Console (#05080F)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF05080F)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filteredLogs, key = { it.id }) { log ->
                    val lvlColor = when (log.level) {
                        LogLevel.INFO -> Color(0xFF60A5FA)
                        LogLevel.HANDSHAKE -> OmniCyan
                        LogLevel.TRAFFIC -> OmniEmerald
                        LogLevel.WARN -> OmniAmber
                        LogLevel.ERROR -> OmniCrimson
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "[${log.timestamp}] ",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = "${log.level.tag} ",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = lvlColor
                        )
                        Text(
                            text = "${log.source}: ${log.message}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }
    }
}
