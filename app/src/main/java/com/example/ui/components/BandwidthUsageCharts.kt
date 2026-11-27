package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.AreaChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QueryStats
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BandwidthBucket
import com.example.model.BandwidthChartStyle
import com.example.model.BandwidthSeriesFilter
import com.example.model.BandwidthUsageRange
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.BandwidthAnalyticsEngine
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun BandwidthUsageDashboardCard(
    state: VpnAppState,
    onToggleExpanded: () -> Unit,
    onSelectRange: (BandwidthUsageRange) -> Unit,
    onSelectChartStyle: (BandwidthChartStyle) -> Unit,
    onSelectSeriesFilter: (BandwidthSeriesFilter) -> Unit,
    onOpenFullAnalytics: () -> Unit
) {
    val usage = state.bandwidthUsage
    val isDark = state.settings.nightMode
    val cardBg = if (isDark) Color(0xFF0A1220) else Color(0xFFF8FAFC)
    val tileBg = if (isDark) Color(0xFF111C2E) else Color(0xFFEFF6FF)

    val buckets = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) {
        usage.hourlyBuckets
    } else {
        usage.dailyBuckets
    }
    val todayTotalMb = usage.dailyBuckets.lastOrNull()?.totalMb ?: state.dailyDataUsedMb
    val totalDownloadMb = buckets.sumOf { it.downloadMb }
    val totalUploadMb = buckets.sumOf { it.uploadMb }
    val totalPeriodMb = totalDownloadMb + totalUploadMb

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .border(1.dp, OmniCyan.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
            .testTag("dashboard_bandwidth_usage_card"),
        shape = RoundedCornerShape(12.dp),
        color = cardBg
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // === COLLAPSIBLE HEADER BAR ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("dashboard_bandwidth_usage_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.QueryStats,
                        contentDescription = null,
                        tint = OmniCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Bandwidth Trends",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(OmniCyan.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Today ${BandwidthAnalyticsEngine.formatDataVolume(todayTotalMb)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = OmniCyan
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniSparklinePreview(
                        buckets = usage.hourlyBuckets.takeLast(12),
                        modifier = Modifier
                            .width(42.dp)
                            .height(16.dp)
                    )
                    Icon(
                        imageVector = if (usage.dashboardExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = stringResource(R.string.cd_toggle_bandwidth_trends),
                        tint = OmniCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // === EXPANDABLE RECHARTS-STYLE CONTENT ===
            AnimatedVisibility(visible = usage.dashboardExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Range & Style Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BandwidthUsageRange.entries.forEach { range ->
                                CompactChartPill(
                                    label = range.label,
                                    selected = usage.selectedRange == range,
                                    accent = OmniCyan,
                                    onClick = { onSelectRange(range) },
                                    tag = "dash_bw_range_${range.name.lowercase()}"
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BandwidthChartStyle.entries.forEach { style ->
                                CompactChartPill(
                                    label = style.label,
                                    selected = usage.chartStyle == style,
                                    accent = OmniEmerald,
                                    onClick = { onSelectChartStyle(style) },
                                    tag = "dash_bw_style_${style.name.lowercase()}"
                                )
                            }
                        }
                    }

                    // Interactive Recharts-Style Canvas
                    RechartsStyleBandwidthChart(
                        buckets = buckets,
                        range = usage.selectedRange,
                        chartStyle = usage.chartStyle,
                        seriesFilter = usage.seriesFilter,
                        isDark = isDark,
                        chartHeight = 165.dp
                    )

                    // Series Filter + Compact KPI Row + Full Analytics Jump
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BandwidthMetricTile(
                            label = "Total",
                            value = BandwidthAnalyticsEngine.formatDataVolume(totalPeriodMb),
                            accent = Color.White,
                            bg = tileBg,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        BandwidthMetricTile(
                            label = "Down",
                            value = BandwidthAnalyticsEngine.formatDataVolume(totalDownloadMb),
                            accent = OmniCyan,
                            bg = tileBg,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        BandwidthMetricTile(
                            label = "Up",
                            value = BandwidthAnalyticsEngine.formatDataVolume(totalUploadMb),
                            accent = OmniEmerald,
                            bg = tileBg,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BandwidthSeriesFilter.entries.forEach { filter ->
                                CompactChartPill(
                                    label = filter.label,
                                    selected = usage.seriesFilter == filter,
                                    accent = when (filter) {
                                        BandwidthSeriesFilter.DOWNLOAD -> OmniCyan
                                        BandwidthSeriesFilter.UPLOAD -> OmniEmerald
                                        BandwidthSeriesFilter.ALL -> OmniGold
                                    },
                                    onClick = { onSelectSeriesFilter(filter) },
                                    tag = "dash_bw_filter_${filter.name.lowercase()}"
                                )
                            }
                        }
                        TextButton(
                            onClick = onOpenFullAnalytics,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("dashboard_open_full_bandwidth_btn")
                        ) {
                            Text("Full Analytics", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                            Spacer(Modifier.width(3.dp))
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = OmniCyan, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BandwidthUsageAnalyticsWorkspace(
    state: VpnAppState,
    onSelectRange: (BandwidthUsageRange) -> Unit,
    onSelectChartStyle: (BandwidthChartStyle) -> Unit,
    onSelectSeriesFilter: (BandwidthSeriesFilter) -> Unit,
    onResetHistory: () -> Unit,
    modifier: Modifier = Modifier,
    extraContent: @Composable () -> Unit = {}
) {
    val usage = state.bandwidthUsage
    val isDark = state.settings.nightMode
    val surfaceBg = if (isDark) Color(0xFF0A1220) else MaterialTheme.colorScheme.surface
    val tileBg = if (isDark) Color(0xFF111C2E) else Color(0xFFEFF6FF)

    val buckets = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) {
        usage.hourlyBuckets
    } else {
        usage.dailyBuckets
    }
    val totalDownloadMb = buckets.sumOf { it.downloadMb }
    val totalUploadMb = buckets.sumOf { it.uploadMb }
    val totalMb = totalDownloadMb + totalUploadMb
    val peakBucket = buckets.maxByOrNull { it.totalMb }
    val avgMb = if (buckets.isNotEmpty()) totalMb / buckets.size else 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // === MAIN RECHARTS-STYLE ANALYTICS CARD ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, OmniCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .testTag("bandwidth_analytics_main_card"),
            shape = RoundedCornerShape(16.dp),
            color = surfaceBg
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VPN Bandwidth Consumption Trends",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (isDark) Color.White else Color(0xFF0F172A)
                        )
                        Text(
                            text = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) {
                                "Rolling 24-hour encrypted tunnel throughput (tap or scrub chart)"
                            } else {
                                "7-day encrypted traffic consumption pattern (tap or scrub chart)"
                            },
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ChartStyleIconPill(
                            icon = Icons.Default.AreaChart,
                            label = "Area",
                            selected = usage.chartStyle == BandwidthChartStyle.AREA,
                            onClick = { onSelectChartStyle(BandwidthChartStyle.AREA) },
                            tag = "analytics_style_area"
                        )
                        ChartStyleIconPill(
                            icon = Icons.Default.BarChart,
                            label = "Bar",
                            selected = usage.chartStyle == BandwidthChartStyle.BAR,
                            onClick = { onSelectChartStyle(BandwidthChartStyle.BAR) },
                            tag = "analytics_style_bar"
                        )
                    }
                }

                // Segmented Daily 24h | Weekly 7d Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) Color(0xFF131E33) else Color(0xFFE2E8F0))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BandwidthUsageRange.entries.forEach { range ->
                        val selected = usage.selectedRange == range
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) OmniCyan.copy(alpha = 0.24f) else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) OmniCyan.copy(alpha = 0.7f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectRange(range) }
                                .padding(vertical = 7.dp)
                                .testTag("analytics_range_${range.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = range.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) OmniCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Series Filter Pills + Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        BandwidthSeriesFilter.entries.forEach { filter ->
                            CompactChartPill(
                                label = filter.label,
                                selected = usage.seriesFilter == filter,
                                accent = when (filter) {
                                    BandwidthSeriesFilter.DOWNLOAD -> OmniCyan
                                    BandwidthSeriesFilter.UPLOAD -> OmniEmerald
                                    BandwidthSeriesFilter.ALL -> OmniGold
                                },
                                onClick = { onSelectSeriesFilter(filter) },
                                tag = "analytics_filter_${filter.name.lowercase()}"
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChartLegendDot("Download", OmniCyan)
                        ChartLegendDot("Upload", OmniEmerald)
                    }
                }

                // Full-Size Recharts-Style Interactive Chart
                RechartsStyleBandwidthChart(
                    buckets = buckets,
                    range = usage.selectedRange,
                    chartStyle = usage.chartStyle,
                    seriesFilter = usage.seriesFilter,
                    isDark = isDark,
                    chartHeight = 225.dp
                )
            }
        }

        // === KPI SUMMARY GRID ===
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BandwidthMetricTile(
                label = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) "24h Total" else "7-Day Total",
                value = BandwidthAnalyticsEngine.formatDataVolume(totalMb),
                accent = Color.White,
                bg = tileBg,
                isDark = isDark,
                modifier = Modifier.weight(1f)
            )
            BandwidthMetricTile(
                label = "Download",
                value = BandwidthAnalyticsEngine.formatDataVolume(totalDownloadMb),
                accent = OmniCyan,
                bg = tileBg,
                isDark = isDark,
                modifier = Modifier.weight(1f)
            )
            BandwidthMetricTile(
                label = "Upload",
                value = BandwidthAnalyticsEngine.formatDataVolume(totalUploadMb),
                accent = OmniEmerald,
                bg = tileBg,
                isDark = isDark,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BandwidthMetricTile(
                label = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) "Peak Hour" else "Peak Day",
                value = peakBucket?.let { "${it.label} (${BandwidthAnalyticsEngine.formatDataVolume(it.totalMb)})" } ?: "—",
                accent = OmniGold,
                bg = tileBg,
                isDark = isDark,
                modifier = Modifier.weight(1f)
            )
            BandwidthMetricTile(
                label = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) "Hourly Avg" else "Daily Avg",
                value = BandwidthAnalyticsEngine.formatDataVolume(avgMb),
                accent = OmniCyan,
                bg = tileBg,
                isDark = isDark,
                modifier = Modifier.weight(1f)
            )
        }

        // Optional inline telemetry modules (e.g. Real-Time 60m Tunnel Heatmap)
        extraContent()

        // === CONSUMPTION BREAKDOWN TABLE ===
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = surfaceBg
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
                    Text(
                        text = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) {
                            "RECENT HOURLY BREAKDOWN"
                        } else {
                            "7-DAY CONSUMPTION BREAKDOWN"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniCyan
                    )
                    OutlinedButton(
                        onClick = onResetHistory,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("bandwidth_reset_history_btn")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset History", fontSize = 10.sp)
                    }
                }

                val rows = if (usage.selectedRange == BandwidthUsageRange.DAILY_24H) {
                    buckets.takeLast(8).reversed()
                } else {
                    buckets.reversed()
                }
                val maxRowTotal = max(1.0, rows.maxOfOrNull { it.totalMb } ?: 1.0)

                rows.forEach { bucket ->
                    BucketBreakdownRow(
                        bucket = bucket,
                        maxTotalMb = maxRowTotal,
                        isDark = isDark
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun RechartsStyleBandwidthChart(
    buckets: List<BandwidthBucket>,
    range: BandwidthUsageRange,
    chartStyle: BandwidthChartStyle,
    seriesFilter: BandwidthSeriesFilter,
    isDark: Boolean,
    chartHeight: Dp
) {
    val chartDesc = stringResource(R.string.cd_bandwidth_chart)
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var activeIndex by remember(range, buckets.size) { mutableStateOf<Int?>(null) }

    val showDown = seriesFilter == BandwidthSeriesFilter.ALL || seriesFilter == BandwidthSeriesFilter.DOWNLOAD
    val showUp = seriesFilter == BandwidthSeriesFilter.ALL || seriesFilter == BandwidthSeriesFilter.UPLOAD

    val maxVal = remember(buckets, seriesFilter, chartStyle) {
        val rawMax = buckets.maxOfOrNull { b ->
            when (seriesFilter) {
                BandwidthSeriesFilter.DOWNLOAD -> b.downloadMb
                BandwidthSeriesFilter.UPLOAD -> b.uploadMb
                BandwidthSeriesFilter.ALL -> max(b.downloadMb, b.uploadMb)
            }
        } ?: 10.0
        max(10.0, rawMax * 1.18)
    }

    val chartBg = if (isDark) Color(0xFF060C18) else Color(0xFFF1F5F9)
    val gridColor = if (isDark) Color(0xFF334155).copy(alpha = 0.45f) else Color(0xFF94A3B8).copy(alpha = 0.35f)
    val axisTextColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    fun indexForX(x: Float, width: Float): Int? {
        if (buckets.isEmpty() || width <= 0f) return null
        val leftPad = 10f
        val rightPad = 10f
        val usable = (width - leftPad - rightPad).coerceAtLeast(1f)
        val norm = ((x - leftPad) / usable).coerceIn(0f, 1f)
        return (norm * (buckets.size - 1)).roundToInt().coerceIn(0, buckets.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(chartBg)
            .border(1.dp, gridColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(top = 8.dp, bottom = 6.dp, start = 8.dp, end = 8.dp)
            .semantics { contentDescription = chartDesc }
    ) {
        // Floating Recharts-style Telemetry Tooltip Banner (always reserves crisp top status line)
        val inspected = activeIndex?.let { buckets.getOrNull(it) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (inspected != null) Color(0xFF0F1B33) else Color.Transparent
                )
                .border(
                    width = if (inspected != null) 1.dp else 0.dp,
                    color = if (inspected != null) OmniCyan.copy(alpha = 0.55f) else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("bandwidth_chart_tooltip"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (inspected != null) {
                Text(
                    text = inspected.label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color.White
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "DL ${BandwidthAnalyticsEngine.formatDataVolume(inspected.downloadMb)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniCyan
                    )
                    Text(
                        text = "UL ${BandwidthAnalyticsEngine.formatDataVolume(inspected.uploadMb)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniEmerald
                    )
                    Text(
                        text = "Σ ${BandwidthAnalyticsEngine.formatDataVolume(inspected.totalMb)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniGold
                    )
                }
            } else {
                Text(
                    text = "Max ${BandwidthAnalyticsEngine.formatDataVolume(maxVal)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = axisTextColor
                )
                Text(
                    text = "Tap, scrub, or hover points to inspect",
                    fontSize = 9.sp,
                    color = axisTextColor
                )
            }
        }

        // Main Plot Row: Y-Axis Labels + Interactive Canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-Axis Ticks
            Column(
                modifier = Modifier
                    .width(46.dp)
                    .fillMaxSize()
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                listOf(1.0, 0.66, 0.33, 0.0).forEach { frac ->
                    Text(
                        text = BandwidthAnalyticsEngine.formatDataVolume(maxVal * frac)
                            .replace(".00", "")
                            .replace(" MB", "M")
                            .replace(" GB", "G"),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = axisTextColor,
                        maxLines = 1
                    )
                }
            }

            // Recharts-style Canvas Plot
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(buckets, canvasSize) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull() ?: continue
                                when (event.type) {
                                    PointerEventType.Enter, PointerEventType.Move -> {
                                        if (change.type != PointerType.Touch) {
                                            activeIndex = indexForX(change.position.x, canvasSize.width.toFloat())
                                        }
                                    }
                                    PointerEventType.Exit -> {
                                        activeIndex = null
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .pointerInput(buckets, canvasSize) {
                        detectTapGestures { pos ->
                            val idx = indexForX(pos.x, canvasSize.width.toFloat())
                            activeIndex = if (activeIndex == idx) null else idx
                        }
                    }
                    .pointerInput(buckets, canvasSize) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, _ ->
                                activeIndex = indexForX(change.position.x, canvasSize.width.toFloat())
                            }
                        )
                    }
                    .testTag("bandwidth_recharts_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f || buckets.isEmpty()) return@Canvas

                    val padTop = 8f
                    val padBottom = 6f
                    val padLeft = 10f
                    val padRight = 10f
                    val plotW = (w - padLeft - padRight).coerceAtLeast(1f)
                    val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

                    // 1. Horizontal dashed Cartesian Gridlines (Recharts CartesianGrid)
                    val dashGrid = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    for (i in 0..3) {
                        val y = padTop + plotH * (i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(padLeft, y),
                            end = Offset(w - padRight, y),
                            strokeWidth = 1f,
                            pathEffect = if (i == 3) null else dashGrid
                        )
                    }

                    fun xFor(index: Int): Float {
                        if (buckets.size <= 1) return padLeft + plotW * 0.5f
                        return padLeft + (index.toFloat() / (buckets.size - 1)) * plotW
                    }

                    fun yFor(mb: Double): Float {
                        val norm = (mb / maxVal).coerceIn(0.0, 1.0).toFloat()
                        return padTop + plotH * (1f - norm)
                    }

                    // 2. Render AreaChart or BarChart
                    if (chartStyle == BandwidthChartStyle.AREA) {
                        fun drawSmoothArea(values: List<Double>, lineColor: Color) {
                            if (values.size < 2) return
                            val pts = values.mapIndexed { idx, v -> Offset(xFor(idx), yFor(v)) }
                            val linePath = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 0 until pts.size - 1) {
                                    val p0 = pts[i]
                                    val p1 = pts[i + 1]
                                    val midX = (p0.x + p1.x) * 0.5f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(pts.last().x, padTop + plotH)
                                lineTo(pts.first().x, padTop + plotH)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        lineColor.copy(alpha = 0.34f),
                                        lineColor.copy(alpha = 0.02f)
                                    ),
                                    startY = padTop,
                                    endY = padTop + plotH
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = lineColor,
                                style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        if (showDown) drawSmoothArea(buckets.map { it.downloadMb }, OmniCyan)
                        if (showUp) drawSmoothArea(buckets.map { it.uploadMb }, OmniEmerald)
                    } else {
                        // Recharts-style Grouped Rounded BarChart
                        val slotW = plotW / buckets.size.coerceAtLeast(1)
                        val barGroupW = (slotW * 0.72f).coerceAtLeast(4f)
                        val gap = if (showDown && showUp) 2.5f else 0f
                        val singleBarW = if (showDown && showUp) ((barGroupW - gap) * 0.5f).coerceAtLeast(2f) else barGroupW

                        buckets.forEachIndexed { idx, b ->
                            val centerX = padLeft + slotW * (idx + 0.5f)
                            val isActiveCol = activeIndex == idx

                            if (isActiveCol) {
                                drawRect(
                                    color = OmniCyan.copy(alpha = 0.11f),
                                    topLeft = Offset(centerX - slotW * 0.45f, padTop),
                                    size = Size(slotW * 0.9f, plotH)
                                )
                            }

                            if (showDown && showUp) {
                                val downTop = yFor(b.downloadMb)
                                val downH = (padTop + plotH - downTop).coerceAtLeast(2f)
                                drawRoundRect(
                                    color = if (isActiveCol) OmniCyan else OmniCyan.copy(alpha = 0.85f),
                                    topLeft = Offset(centerX - singleBarW - gap * 0.5f, downTop),
                                    size = Size(singleBarW, downH),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                                val upTop = yFor(b.uploadMb)
                                val upH = (padTop + plotH - upTop).coerceAtLeast(2f)
                                drawRoundRect(
                                    color = if (isActiveCol) OmniEmerald else OmniEmerald.copy(alpha = 0.85f),
                                    topLeft = Offset(centerX + gap * 0.5f, upTop),
                                    size = Size(singleBarW, upH),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            } else {
                                val v = if (showDown) b.downloadMb else b.uploadMb
                                val col = if (showDown) OmniCyan else OmniEmerald
                                val top = yFor(v)
                                val barH = (padTop + plotH - top).coerceAtLeast(2f)
                                drawRoundRect(
                                    color = if (isActiveCol) col else col.copy(alpha = 0.85f),
                                    topLeft = Offset(centerX - singleBarW * 0.5f, top),
                                    size = Size(singleBarW, barH),
                                    cornerRadius = CornerRadius(5f, 5f)
                                )
                            }
                        }
                    }

                    // 3. Recharts Interactive Vertical Crosshair & Active Dots
                    activeIndex?.let { idx ->
                        val b = buckets.getOrNull(idx) ?: return@let
                        val cursorX = if (chartStyle == BandwidthChartStyle.AREA) {
                            xFor(idx)
                        } else {
                            val slotW = plotW / buckets.size.coerceAtLeast(1)
                            padLeft + slotW * (idx + 0.5f)
                        }
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(cursorX, padTop),
                            end = Offset(cursorX, padTop + plotH),
                            strokeWidth = 1.4f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                        )
                        if (chartStyle == BandwidthChartStyle.AREA) {
                            if (showDown) {
                                val pt = Offset(cursorX, yFor(b.downloadMb))
                                drawCircle(OmniCyan.copy(alpha = 0.30f), radius = 9f, center = pt)
                                drawCircle(OmniCyan, radius = 4.8f, center = pt)
                                drawCircle(Color.White, radius = 2.1f, center = pt)
                            }
                            if (showUp) {
                                val pt = Offset(cursorX, yFor(b.uploadMb))
                                drawCircle(OmniEmerald.copy(alpha = 0.30f), radius = 9f, center = pt)
                                drawCircle(OmniEmerald, radius = 4.8f, center = pt)
                                drawCircle(Color.White, radius = 2.1f, center = pt)
                            }
                        }
                    }
                }
            }
        }

        // X-Axis Tick Labels
        val xLabels = remember(buckets, range) {
            if (buckets.isEmpty()) emptyList()
            else if (range == BandwidthUsageRange.WEEKLY_7D) {
                buckets.map { it.label }
            } else {
                listOf(
                    buckets.first().label,
                    buckets[buckets.size / 4].label,
                    buckets[buckets.size / 2].label,
                    buckets[(buckets.size * 3) / 4].label,
                    "Now"
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, end = 6.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabels.forEach { tick ->
                Text(
                    text = tick,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.sp,
                    color = axisTextColor
                )
            }
        }
    }
}

@Composable
private fun MiniSparklinePreview(
    buckets: List<BandwidthBucket>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (buckets.size < 2) return@Canvas
        val maxV = max(1.0, buckets.maxOf { it.totalMb })
        val path = Path()
        buckets.forEachIndexed { idx, b ->
            val x = (idx.toFloat() / (buckets.size - 1)) * size.width
            val y = size.height * (1f - (b.totalMb / maxV).toFloat().coerceIn(0f, 1f))
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = OmniCyan, style = Stroke(width = 1.8f, cap = StrokeCap.Round))
    }
}

@Composable
private fun CompactChartPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.05f))
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartStyleIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) OmniEmerald.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (selected) OmniEmerald.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) OmniEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) OmniEmerald else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BandwidthMetricTile(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (accent == Color.White && !isDark) Color(0xFF0F172A) else accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BucketBreakdownRow(
    bucket: BandwidthBucket,
    maxTotalMb: Double,
    isDark: Boolean
) {
    val downFrac = (bucket.downloadMb / maxTotalMb).toFloat().coerceIn(0f, 1f)
    val upFrac = (bucket.uploadMb / maxTotalMb).toFloat().coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = bucket.label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color.White else Color(0xFF0F172A)
            )
            Text(
                text = "↓ ${BandwidthAnalyticsEngine.formatDataVolume(bucket.downloadMb)}  ↑ ${BandwidthAnalyticsEngine.formatDataVolume(bucket.uploadMb)}  •  ${BandwidthAnalyticsEngine.formatDataVolume(bucket.totalMb)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (downFrac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(downFrac.coerceAtMost(1f))
                            .height(6.dp)
                            .background(OmniCyan)
                    )
                }
                if (upFrac > 0f && downFrac < 1f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((upFrac / (1f - downFrac).coerceAtLeast(0.01f)).coerceAtMost(1f))
                            .height(6.dp)
                            .background(OmniEmerald)
                    )
                }
            }
        }
    }
}
