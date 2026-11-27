package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TunnelHeatmapBucket
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.TunnelHeatmapEngine
import java.util.Locale

private const val HEATMAP_COLS = 12
private const val HEATMAP_ROWS = 5

/**
 * Real-time D3-inspired native Jetpack Compose Canvas 60-minute Tunnel Packet-Loss Heatmap.
 * Renders a 12 × 5 thermal cell matrix (-60m -> Now) with tap, drag-scrub, and pointer hover inspection.
 */
@Composable
fun TunnelHeatmapCard(
    state: VpnAppState,
    onProbeNow: () -> Unit,
    onResetHeatmap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = state.settings.nightMode
    val surfaceBg = if (isDark) Color(0xFF0A1220) else MaterialTheme.colorScheme.surface
    val chartBg = if (isDark) Color(0xFF060C18) else Color(0xFFF1F5F9)
    val tileBg = if (isDark) Color(0xFF111C2E) else Color(0xFFEFF6FF)
    val axisColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    val buckets = remember(state.tunnelHeatmap.buckets) {
        if (state.tunnelHeatmap.buckets.size == TunnelHeatmapEngine.WINDOW_MINUTES) {
            state.tunnelHeatmap.buckets
        } else {
            TunnelHeatmapEngine.advanceWindow(state.tunnelHeatmap.buckets)
        }
    }
    val summary = remember(buckets) { TunnelHeatmapEngine.computeSummary(buckets) }
    var selectedCellIndex by remember { mutableStateOf<Int?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val heatmapDesc = stringResource(R.string.cd_tunnel_heatmap)

    val inspectedBucket = selectedCellIndex?.let { buckets.getOrNull(it) } ?: buckets.lastOrNull()
    val inspectedIsExplicit = selectedCellIndex != null

    fun cellIndexForOffset(pos: Offset, size: IntSize): Int? {
        if (size.width <= 0 || size.height <= 0 || buckets.isEmpty()) return null
        val col = ((pos.x / size.width.toFloat()) * HEATMAP_COLS).toInt().coerceIn(0, HEATMAP_COLS - 1)
        val row = ((pos.y / size.height.toFloat()) * HEATMAP_ROWS).toInt().coerceIn(0, HEATMAP_ROWS - 1)
        val idx = row * HEATMAP_COLS + col
        return idx.coerceIn(0, buckets.lastIndex)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, OmniEmerald.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
            .testTag("tunnel_heatmap_card"),
        shape = RoundedCornerShape(16.dp),
        color = surfaceBg
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // === HEADER ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = OmniEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Tunnel Heatmap (Last 60 Minutes)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Live packet-loss distribution • 12×5 thermal grid (-60m → Now)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val liveBadgeColor = heatmapColorForLoss(
                    probesSent = buckets.lastOrNull()?.probesSent ?: 0,
                    lossPercent = summary.currentMinuteLossPercent,
                    isDark = isDark
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = liveBadgeColor.copy(alpha = 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (state.tunnelHealth.isProbing) OmniCyan else liveBadgeColor)
                        )
                        Text(
                            text = if (state.tunnelHealth.isProbing) "PROBING" else "LIVE 60M",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.tunnelHealth.isProbing) OmniCyan else liveBadgeColor
                        )
                    }
                }
            }

            // === D3-STYLE LIVE INSPECTION BAR ===
            if (inspectedBucket != null) {
                val cellColor = heatmapColorForLoss(
                    probesSent = inspectedBucket.probesSent,
                    lossPercent = inspectedBucket.packetLossPercent,
                    isDark = isDark
                )
                val gradeLabel = TunnelHeatmapEngine.severityGradeLabel(inspectedBucket)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) Color(0xFF0F1B33) else Color(0xFFE2E8F0))
                        .border(
                            width = 1.dp,
                            color = if (inspectedIsExplicit) cellColor.copy(alpha = 0.7f) else cellColor.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("tunnel_heatmap_tooltip"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (inspectedIsExplicit) inspectedBucket.label else "${inspectedBucket.label} (Now)",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isDark) Color.White else Color(0xFF0F172A)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cellColor.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = gradeLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cellColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = if (inspectedBucket.probesSent > 0) {
                                "Lost ${inspectedBucket.probesLost}/${inspectedBucket.probesSent} pkts • Avg ${inspectedBucket.avgLatencyMs?.let { "${it}ms" } ?: "—"} • Peak ${inspectedBucket.maxLatencyMs?.let { "${it}ms" } ?: "—"}"
                            } else {
                                "No active probe samples recorded in this minute yet — tap Probe Now"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            color = axisColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f%%", inspectedBucket.packetLossPercent),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = cellColor
                    )
                }
            }

            // === 12 × 5 NATIVE CANVAS THERMAL MATRIX ===
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(chartBg)
                    .border(1.dp, axisColor.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .semantics { contentDescription = heatmapDesc }
            ) {
                // Column offset header (+0m ... +11m)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("+0m", "+3m", "+6m", "+9m", "+11m").forEach { tick ->
                        Text(
                            text = tick,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.sp,
                            color = axisColor
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Row Y-axis time window labels
                    Column(
                        modifier = Modifier
                            .width(34.dp)
                            .fillMaxSize()
                            .padding(end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        listOf("-60m", "-48m", "-36m", "-24m", "-12m").forEach { rowLabel ->
                            Text(
                                text = rowLabel,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                color = axisColor,
                                maxLines = 1
                            )
                        }
                    }

                    // Interactive 60-cell thermal Canvas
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
                                                    selectedCellIndex = cellIndexForOffset(change.position, canvasSize)
                                                }
                                            }
                                            PointerEventType.Exit -> {
                                                selectedCellIndex = null
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                            .pointerInput(buckets, canvasSize) {
                                detectTapGestures { pos ->
                                    val idx = cellIndexForOffset(pos, canvasSize)
                                    selectedCellIndex = if (selectedCellIndex == idx) null else idx
                                }
                            }
                            .pointerInput(buckets, canvasSize) {
                                detectDragGestures(
                                    onDrag = { change, _ ->
                                        selectedCellIndex = cellIndexForOffset(change.position, canvasSize)
                                    }
                                )
                            }
                            .testTag("tunnel_heatmap_canvas")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f || buckets.isEmpty()) return@Canvas

                            val gap = 4.dp.toPx()
                            val cellW = ((w - gap * (HEATMAP_COLS - 1)) / HEATMAP_COLS).coerceAtLeast(4f)
                            val cellH = ((h - gap * (HEATMAP_ROWS - 1)) / HEATMAP_ROWS).coerceAtLeast(4f)
                            val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())

                            for (row in 0 until HEATMAP_ROWS) {
                                for (col in 0 until HEATMAP_COLS) {
                                    val idx = row * HEATMAP_COLS + col
                                    val bucket = buckets.getOrNull(idx) ?: continue
                                    val left = col * (cellW + gap)
                                    val top = row * (cellH + gap)
                                    val fillColor = heatmapColorForLoss(
                                        probesSent = bucket.probesSent,
                                        lossPercent = bucket.packetLossPercent,
                                        isDark = isDark
                                    )
                                    val isSelected = selectedCellIndex == idx
                                    val isCurrentCell = idx == buckets.lastIndex

                                    drawRoundRect(
                                        color = fillColor.copy(
                                            alpha = if (bucket.probesSent == 0) {
                                                if (isDark) 0.45f else 0.65f
                                            } else {
                                                0.92f
                                            }
                                        ),
                                        topLeft = Offset(left, top),
                                        size = Size(cellW, cellH),
                                        cornerRadius = radius
                                    )

                                    // Subtle inner highlight on top edge for depth
                                    if (bucket.probesSent > 0) {
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.14f),
                                            topLeft = Offset(left + 1f, top + 1f),
                                            size = Size((cellW - 2f).coerceAtLeast(1f), (cellH * 0.28f).coerceAtLeast(1f)),
                                            cornerRadius = radius
                                        )
                                    }

                                    // Live "Now" corner marker on newest cell
                                    if (isCurrentCell) {
                                        drawCircle(
                                            color = Color.White,
                                            radius = 2.6.dp.toPx(),
                                            center = Offset(left + cellW - 4.5.dp.toPx(), top + 4.5.dp.toPx())
                                        )
                                    }

                                    // Active tap/scrub/hover focus ring
                                    if (isSelected) {
                                        drawRoundRect(
                                            color = Color.White,
                                            topLeft = Offset(left - 1.dp.toPx(), top - 1.dp.toPx()),
                                            size = Size(cellW + 2.dp.toPx(), cellH + 2.dp.toPx()),
                                            cornerRadius = radius,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // D3 Thermal Legend Scale
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap or scrub cells",
                        fontSize = 9.sp,
                        color = axisColor
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HeatmapLegendSwatch("0%", OmniEmerald)
                        HeatmapLegendSwatch("≤2%", OmniCyan)
                        HeatmapLegendSwatch("≤6%", OmniGold)
                        HeatmapLegendSwatch("≤15%", Color(0xFFF97316))
                        HeatmapLegendSwatch(">15%", OmniCrimson)
                    }
                }
            }

            // === 4 KPI SUMMARY TILES ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeatmapKpiTile(
                    label = "60m Avg Loss",
                    value = String.format(Locale.US, "%.1f%%", summary.avgLossPercent),
                    accent = heatmapColorForLoss(1, summary.avgLossPercent, isDark),
                    bg = tileBg,
                    modifier = Modifier.weight(1f)
                )
                HeatmapKpiTile(
                    label = "Peak Loss",
                    value = String.format(Locale.US, "%.1f%%", summary.peakLossPercent),
                    accent = if (summary.peakLossPercent > 6f) OmniCrimson else OmniGold,
                    bg = tileBg,
                    modifier = Modifier.weight(1f)
                )
                HeatmapKpiTile(
                    label = "Clean Mins",
                    value = "${summary.cleanMinutesCount}/${summary.activeMinutesCount.coerceAtLeast(1)}",
                    accent = OmniEmerald,
                    bg = tileBg,
                    modifier = Modifier.weight(1f)
                )
                HeatmapKpiTile(
                    label = "Now Min",
                    value = String.format(Locale.US, "%.1f%%", summary.currentMinuteLossPercent),
                    accent = OmniCyan,
                    bg = tileBg,
                    modifier = Modifier.weight(1f)
                )
            }

            // === ACTION BUTTONS ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onProbeNow,
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tunnel_heatmap_probe_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.NetworkCheck,
                        contentDescription = stringResource(R.string.cd_probe_heatmap_now),
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.tunnelHealth.isProbing) "Probing…" else "Probe Now",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = {
                        selectedCellIndex = null
                        onResetHeatmap()
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("tunnel_heatmap_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.cd_reset_heatmap),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("Reset 60m", fontSize = 12.sp)
                }
            }
        }
    }
}

private fun heatmapColorForLoss(
    probesSent: Int,
    lossPercent: Float,
    isDark: Boolean
): Color = when {
    probesSent <= 0 -> if (isDark) Color(0xFF1E293B) else Color(0xFFCBD5E1)
    lossPercent <= 0.01f -> OmniEmerald
    lossPercent <= 2.0f -> OmniCyan
    lossPercent <= 6.0f -> OmniGold
    lossPercent <= 15.0f -> Color(0xFFF97316)
    else -> OmniCrimson
}

@Composable
private fun HeatmapLegendSwatch(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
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
private fun HeatmapKpiTile(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
