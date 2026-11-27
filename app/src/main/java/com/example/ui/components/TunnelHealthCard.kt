package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ConnectionState
import com.example.model.ProbeTransportMode
import com.example.model.TunnelHealthGrade
import com.example.model.TunnelHealthSample
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TunnelHealthCard(
    state: VpnAppState,
    onToggleExpanded: () -> Unit,
    onToggleTarget: () -> Unit,
    onProbeNow: () -> Unit,
    onClearHistory: () -> Unit,
    alwaysExpanded: Boolean = false
) {
    val health = state.tunnelHealth
    val isExpanded = alwaysExpanded || health.expanded
    val isDark = state.settings.nightMode
    val isLive = state.connectionState == ConnectionState.CONNECTED || health.isProbing

    val gradeColor = when (health.grade) {
        TunnelHealthGrade.EXCELLENT -> OmniEmerald
        TunnelHealthGrade.GOOD -> OmniCyan
        TunnelHealthGrade.FAIR -> OmniGold
        TunnelHealthGrade.DEGRADED,
        TunnelHealthGrade.OFFLINE -> OmniCrimson
        TunnelHealthGrade.IDLE -> Color(0xFF94A3B8)
    }

    val pulse = rememberInfiniteTransition(label = "health_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = if (isLive) 0.35f else 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "health_dot_alpha"
    )

    val cardBg = if (isDark) Color(0xFF0A1220) else Color(0xFFF8FAFC)
    val tileBg = if (isDark) Color(0xFF111C2E) else Color(0xFFEFF6FF)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .border(1.dp, gradeColor.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .testTag("dashboard_tunnel_health_card"),
        shape = RoundedCornerShape(12.dp),
        color = cardBg
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // === COLLAPSIBLE HEADER BAR ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("tunnel_health_toggle_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(gradeColor)
                    )
                    Icon(
                        imageVector = Icons.Default.MonitorHeart,
                        contentDescription = null,
                        tint = gradeColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Tunnel Health",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else Color(0xFF0F172A)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = gradeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = health.grade.label,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = gradeColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (state.tunnelThrottle.isThrottlingActive) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = OmniEmerald.copy(alpha = 0.18f),
                            modifier = Modifier.testTag("tunnel_health_eco_badge")
                        ) {
                            Text(
                                text = "ECO ${state.tunnelThrottle.effectiveProbeIntervalSec}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniEmerald,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val summaryText = if (health.probesSent > 0) {
                        val latText = health.currentLatencyMs?.let { "${it}ms" } ?: "DROP"
                        val jitText = "±${String.format(Locale.US, "%.0f", health.jitterMs)}ms"
                        val lossText = "${String.format(Locale.US, "%.0f", health.packetLossPercent)}%"
                        "$latText • $jitText • $lossText"
                    } else if (state.connectionState == ConnectionState.CONNECTED) {
                        "Sampling…"
                    } else {
                        "Tap for ICMP"
                    }
                    Text(
                        text = summaryText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (health.currentLatencyMs == null && health.probesSent > 0) OmniCrimson else gradeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!alwaysExpanded) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = stringResource(R.string.cd_toggle_tunnel_health),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // === EXPANDED MINI-LINE CHART & TELEMETRY DETAILS ===
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 3 Live Metric Tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val latencyValue = health.currentLatencyMs?.let { "$it ms" } ?: "TIMEOUT"
                        val latencySub = if (health.minLatencyMs != null && health.avgLatencyMs != null) {
                            "min ${health.minLatencyMs} • avg ${health.avgLatencyMs}"
                        } else {
                            "2s ICMP probe"
                        }
                        val latencyColor = when {
                            health.probesSent == 0 -> OmniCyan
                            health.currentLatencyMs == null -> OmniCrimson
                            health.currentLatencyMs < 60 -> OmniEmerald
                            health.currentLatencyMs < 130 -> OmniCyan
                            health.currentLatencyMs < 220 -> OmniGold
                            else -> OmniCrimson
                        }
                        HealthMetricTile(
                            label = "LATENCY",
                            value = latencyValue,
                            subtitle = latencySub,
                            accent = latencyColor,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )

                        val jitterColor = when {
                            health.probesSent == 0 -> OmniGold
                            health.jitterMs < 15f -> OmniEmerald
                            health.jitterMs < 35f -> OmniGold
                            else -> OmniCrimson
                        }
                        HealthMetricTile(
                            label = "JITTER",
                            value = "±${String.format(Locale.US, "%.1f", health.jitterMs)} ms",
                            subtitle = "rolling delta",
                            accent = jitterColor,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )

                        val lossColor = when {
                            health.packetLossPercent <= 0.1f -> OmniEmerald
                            health.packetLossPercent <= 10f -> OmniGold
                            else -> OmniCrimson
                        }
                        val okCount = (health.probesSent - health.probesLost).coerceAtLeast(0)
                        HealthMetricTile(
                            label = "PKT LOSS",
                            value = "${String.format(Locale.US, "%.1f", health.packetLossPercent)}%",
                            subtitle = "$okCount/${health.probesSent} ok",
                            accent = lossColor,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Mini-Line Chart Container
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(98.dp)
                            .border(1.dp, gradeColor.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .testTag("tunnel_health_mini_chart"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF060C17) else Color(0xFFF1F5F9)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
                            TunnelHealthMiniLineCanvas(
                                samples = health.samples,
                                latencyColor = gradeColor,
                                jitterColor = OmniGold,
                                dropColor = OmniCrimson,
                                gridColor = if (isDark) Color(0x2894A3B8) else Color(0x33475569),
                                modifier = Modifier.fillMaxSize()
                            )

                            val maxScale = computeChartMaxMs(health.samples)
                            Column(
                                modifier = Modifier.align(Alignment.CenterStart),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${maxScale.roundToInt()}ms",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                                Spacer(Modifier.height(48.dp))
                                Text(
                                    "0ms",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }

                            if (health.samples.isEmpty()) {
                                Text(
                                    text = "Tap Probe Now or connect to stream live ICMP metrics",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }

                    // Legend + Probe Target & Actions Footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChartLegendDot("RTT", gradeColor)
                            ChartLegendDot("Jitter", OmniGold)
                            ChartLegendDot("Drop", OmniCrimson)
                        }

                        val modeColor = when (health.lastProbeMode) {
                            ProbeTransportMode.ICMP -> OmniEmerald
                            ProbeTransportMode.TCP_FALLBACK -> OmniCyan
                            ProbeTransportMode.TIMEOUT -> OmniCrimson
                            ProbeTransportMode.IDLE -> Color(0xFF94A3B8)
                        }
                        Text(
                            text = "${health.lastProbeMode.label} • ${health.activeTarget}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = modeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onToggleTarget,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("tunnel_health_target_toggle")
                        ) {
                            Text(
                                text = if (health.useCloudflareTarget) "Target: 1.1.1.1" else "Target: Auto Server",
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onProbeNow,
                            enabled = !health.isProbing,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OmniCyan),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("tunnel_health_probe_now_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_probe_tunnel_health),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (health.isProbing) "Probing…" else "Probe Now", fontSize = 10.sp)
                        }

                        TextButton(
                            onClick = onClearHistory,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("tunnel_health_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear tunnel health chart",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthMetricTile(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(9.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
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

private fun computeChartMaxMs(samples: List<TunnelHealthSample>): Float {
    val peakLat = samples.mapNotNull { it.latencyMs }.maxOrNull() ?: 100f
    val peakJit = samples.maxOfOrNull { it.jitterMs } ?: 20f
    return max(max(peakLat, peakJit) * 1.25f, 80f)
}

@Composable
private fun TunnelHealthMiniLineCanvas(
    samples: List<TunnelHealthSample>,
    latencyColor: Color,
    jitterColor: Color,
    dropColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val leftPad = 32.dp.toPx()
        val rightPad = 6.dp.toPx()
        val topPad = 6.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        // Horizontal reference grid lines (0%, 50%, 100%)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        for (i in 0..2) {
            val y = topPad + (chartH * i / 2f)
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1f,
                pathEffect = if (i == 1) dashEffect else null
            )
        }

        if (samples.isEmpty()) return@Canvas

        val maxMs = computeChartMaxMs(samples)
        val slotCount = max(samples.size - 1, 1)

        fun xFor(index: Int): Float = if (samples.size == 1) {
            leftPad + chartW
        } else {
            leftPad + (chartW * index / slotCount.toFloat())
        }

        fun yFor(ms: Float): Float {
            val norm = (ms / maxMs).coerceIn(0f, 1f)
            return topPad + chartH * (1f - norm)
        }

        // Build segmented latency paths (breaks cleanly across packet drops) + fill
        val latencyPath = Path()
        val fillPath = Path()
        val jitterPath = Path()
        var inLatencySegment = false
        var segStartX = leftPad
        var lastValidPoint: Offset? = null
        var hasJitterPoint = false

        samples.forEachIndexed { idx, sample ->
            val x = xFor(idx)
            val jy = yFor(sample.jitterMs)
            if (!hasJitterPoint) {
                jitterPath.moveTo(x, jy)
                hasJitterPoint = true
            } else {
                jitterPath.lineTo(x, jy)
            }

            val lat = sample.latencyMs
            if (lat != null) {
                val y = yFor(lat)
                if (!inLatencySegment) {
                    latencyPath.moveTo(x, y)
                    fillPath.moveTo(x, topPad + chartH)
                    fillPath.lineTo(x, y)
                    segStartX = x
                    inLatencySegment = true
                } else {
                    latencyPath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                lastValidPoint = Offset(x, y)
            } else {
                if (inLatencySegment && lastValidPoint != null) {
                    fillPath.lineTo(lastValidPoint!!.x, topPad + chartH)
                    fillPath.lineTo(segStartX, topPad + chartH)
                    fillPath.close()
                    inLatencySegment = false
                }
                // Crimson packet-drop vertical spike + X marker
                drawLine(
                    color = dropColor.copy(alpha = 0.65f),
                    start = Offset(x, topPad),
                    end = Offset(x, topPad + chartH),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dashEffect
                )
                val markerY = topPad + 7.dp.toPx()
                val r = 3.dp.toPx()
                drawLine(dropColor, Offset(x - r, markerY - r), Offset(x + r, markerY + r), strokeWidth = 1.6.dp.toPx())
                drawLine(dropColor, Offset(x - r, markerY + r), Offset(x + r, markerY - r), strokeWidth = 1.6.dp.toPx())
            }
        }

        if (inLatencySegment && lastValidPoint != null) {
            fillPath.lineTo(lastValidPoint!!.x, topPad + chartH)
            fillPath.lineTo(segStartX, topPad + chartH)
            fillPath.close()
        }

        // Gradient area fill under latency line
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(latencyColor.copy(alpha = 0.28f), latencyColor.copy(alpha = 0.02f)),
                startY = topPad,
                endY = topPad + chartH
            )
        )

        // Secondary Jitter overlay line
        drawPath(
            path = jitterPath,
            color = jitterColor.copy(alpha = 0.78f),
            style = Stroke(
                width = 1.3.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
            )
        )

        // Primary Latency line
        drawPath(
            path = latencyPath,
            color = latencyColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Glowing endpoint dot on latest valid latency reading
        lastValidPoint?.let { pt ->
            drawCircle(color = latencyColor.copy(alpha = 0.28f), radius = 5.5.dp.toPx(), center = pt)
            drawCircle(color = latencyColor, radius = 2.8.dp.toPx(), center = pt)
        }
    }
}
