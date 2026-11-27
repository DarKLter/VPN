package com.example.ui.modules

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SpeedTestStage
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpeedTestStudioTab(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val latest = state.speedTestHistory.firstOrNull()
    val gaugeValue = if (state.isSpeedTestRunning || state.speedTestStage == SpeedTestStage.DONE) {
        state.speedTestLiveMbps
    } else {
        (latest?.downloadMbps ?: 0.0).toFloat()
    }
    val animatedMbps by animateFloatAsState(
        targetValue = gaugeValue.coerceIn(0f, 520f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "speedometer_mbps"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Radial Speedometer Gauge Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, OmniCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF070C16)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${state.activeServer?.flag ?: ""} ${state.activeServer?.name ?: "OmniTunnel Node"}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(OmniCyan.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            state.speedTestStage.label.uppercase(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = OmniCyan
                        )
                    }
                }

                // Animated Radial Speedometer Canvas (0 to 500+ Mbps)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(205.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RadialSpeedometerCanvas(
                        mbps = animatedMbps,
                        isUploadPhase = state.speedTestStage == SpeedTestStage.UPLOAD,
                        modifier = Modifier.size(210.dp)
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 42.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", animatedMbps),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (state.speedTestStage == SpeedTestStage.UPLOAD) Color(0xFFA78BFA) else OmniCyan
                        )
                        Text(
                            text = if (state.speedTestStage == SpeedTestStage.UPLOAD) "UPLOAD Mbps" else "DOWNLOAD Mbps",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                // Live 4-Metric Row (Ping, Jitter, Download, Upload)
                val showPing = if (state.speedTestLivePingMs > 0) state.speedTestLivePingMs else (latest?.pingMs ?: 0)
                val showJitter = if (state.speedTestLiveJitterMs > 0) state.speedTestLiveJitterMs else (latest?.jitterMs ?: 0)
                val showDl = state.speedTestDownSeries.lastOrNull()?.toDouble() ?: (latest?.downloadMbps ?: 0.0)
                val showUl = state.speedTestUpSeries.lastOrNull()?.toDouble() ?: (latest?.uploadMbps ?: 0.0)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpeedMetricPill("PING", "${showPing}ms", OmniGold, Modifier.weight(1f))
                    SpeedMetricPill("JITTER", "${showJitter}ms", OmniAmber, Modifier.weight(1f))
                    SpeedMetricPill("DOWN", String.format(Locale.US, "%.1f", showDl), OmniEmerald, Modifier.weight(1f))
                    SpeedMetricPill("UP", String.format(Locale.US, "%.1f", showUl), Color(0xFFA78BFA), Modifier.weight(1f))
                }

                Button(
                    onClick = { viewModel.runSpeedTest() },
                    enabled = !state.isSpeedTestRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speed_test_start_button")
                ) {
                    if (state.isSpeedTestRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Running ${state.speedTestStage.label}...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start Real-Time Speed Test", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Dual-Line Live Throughput Graph (Download Cyan/Emerald vs Upload Violet/Amber)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LIVE DUAL-LINE THROUGHPUT GRAPH", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("● DL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniEmerald)
                        Text("● UL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA78BFA))
                    }
                }
                DualThroughputGraphCanvas(
                    downSamples = state.speedTestDownSeries.ifEmpty {
                        state.bandwidthHistory.map { it.downloadKbps / 12f }
                    },
                    upSamples = state.speedTestUpSeries.ifEmpty {
                        state.bandwidthHistory.map { it.uploadKbps / 12f }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                )
            }
        }

        // Persistent Speed Test History Table
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "SPEED TEST HISTORY (${state.speedTestHistory.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniGold
                    )
                    OutlinedButton(
                        onClick = { viewModel.clearSpeedTestHistory() },
                        enabled = state.speedTestHistory.isNotEmpty(),
                        modifier = Modifier.testTag("speed_test_clear_history_btn")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear History", fontSize = 11.sp)
                    }
                }

                if (state.speedTestHistory.isEmpty()) {
                    Text(
                        "No benchmark records yet. Tap Start Real-Time Speed Test above to record your first run.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.speedTestHistory.forEach { rec ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(rec.serverName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(
                                        "${rec.timestamp} · ${rec.protocol.shortTag}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = OmniGold
                                    )
                                }
                                Text(
                                    "↓ ${rec.downloadMbps} Mbps   ↑ ${rec.uploadMbps} Mbps   • Ping ${rec.pingMs}ms (Jitter ${rec.jitterMs}ms)",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = OmniEmerald
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SpeedMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 9.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
        }
    }
}

@Composable
private fun RadialSpeedometerCanvas(
    mbps: Float,
    isUploadPhase: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeW = 14.dp.toPx()
        val pad = strokeW + 8.dp.toPx()
        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
        val topLeft = Offset(pad, pad)
        val startAngle = 140f
        val maxSweep = 260f
        val progress = (mbps / 500f).coerceIn(0f, 1f)

        // Track arc
        drawArc(
            color = Color(0xFF1E293B),
            startAngle = startAngle,
            sweepAngle = maxSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Glowing active arc
        val activeBrush = if (isUploadPhase) {
            Brush.sweepGradient(listOf(Color(0xFFA78BFA), OmniAmber, Color(0xFFEC4899)))
        } else {
            Brush.sweepGradient(listOf(OmniCyan, OmniEmerald, OmniGold))
        }
        drawArc(
            brush = activeBrush,
            startAngle = startAngle,
            sweepAngle = maxSweep * progress,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Tick marks (0, 100, 200, 300, 400, 500)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = (arcSize.width / 2f) - strokeW * 0.85f
        for (i in 0..10) {
            val deg = startAngle + (maxSweep * i / 10f)
            val rad = deg * PI / 180.0
            val innerLen = if (i % 2 == 0) 11.dp.toPx() else 6.dp.toPx()
            val p1 = Offset(cx + (rOuter * cos(rad)).toFloat(), cy + (rOuter * sin(rad)).toFloat())
            val p2 = Offset(cx + ((rOuter - innerLen) * cos(rad)).toFloat(), cy + ((rOuter - innerLen) * sin(rad)).toFloat())
            drawLine(
                color = if (i % 2 == 0) Color(0xFF94A3B8) else Color(0xFF475569),
                start = p1,
                end = p2,
                strokeWidth = if (i % 2 == 0) 2.dp.toPx() else 1.2.dp.toPx()
            )
        }

        // Animated Needle
        val needleDeg = startAngle + maxSweep * progress
        val needleRad = needleDeg * PI / 180.0
        val needleLen = rOuter - 12.dp.toPx()
        val tip = Offset(cx + (needleLen * cos(needleRad)).toFloat(), cy + (needleLen * sin(needleRad)).toFloat())
        drawLine(
            color = if (isUploadPhase) Color(0xFFA78BFA) else OmniCyan,
            start = Offset(cx, cy),
            end = tip,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White,
            radius = 5.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun DualThroughputGraphCanvas(
    downSamples: List<Float>,
    upSamples: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF05080F))
    ) {
        // Horizontal grid lines
        for (i in 1..3) {
            val y = size.height * i / 4f
            drawLine(Color(0xFF1E293B), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        val maxVal = maxOf(
            downSamples.maxOrNull() ?: 10f,
            upSamples.maxOrNull() ?: 10f,
            25f
        )

        fun drawSeries(samples: List<Float>, color: Color) {
            if (samples.size < 2) return
            val path = Path()
            val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
            samples.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = size.height - ((v / maxVal).coerceIn(0f, 1f) * (size.height - 16f)) - 8f
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        drawSeries(downSamples, OmniEmerald)
        drawSeries(upSamples, Color(0xFFA78BFA))
    }
}
