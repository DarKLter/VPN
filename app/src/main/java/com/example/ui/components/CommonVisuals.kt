package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BackgroundTheme
import com.example.model.BandwidthSample
import com.example.model.VpnAppState
import com.example.service.KillSwitchBus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

fun formatDuration(totalSec: Long): String {
    val hrs = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}

fun formatSpeed(kbps: Float): String {
    return if (kbps >= 1024f) {
        String.format(Locale.US, "%.2f MB/s", kbps / 1024f)
    } else {
        String.format(Locale.US, "%.1f KB/s", kbps)
    }
}

@Composable
fun BandwidthSparklineCanvas(
    samples: List<BandwidthSample>,
    downloadColor: Color = OmniCyan,
    uploadColor: Color = OmniGold,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Subtle baseline grid lines
        val gridColor = Color.White.copy(alpha = 0.07f)
        for (i in 1..3) {
            val y = h * (i / 4f)
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }

        if (samples.size < 2) {
            drawLine(
                color = downloadColor.copy(alpha = 0.25f),
                start = Offset(0f, h * 0.78f),
                end = Offset(w, h * 0.78f),
                strokeWidth = 2f
            )
            return@Canvas
        }

        val maxVal = max(
            samples.maxOf { max(it.downloadKbps, it.uploadKbps) },
            100f
        ) * 1.15f
        val stepX = w / (samples.size - 1).coerceAtLeast(1)

        val dlPath = Path()
        val dlFill = Path()
        val ulPath = Path()

        samples.forEachIndexed { idx, sample ->
            val x = idx * stepX
            val yDl = h - (sample.downloadKbps / maxVal).coerceIn(0.05f, 0.96f) * h
            val yUl = h - (sample.uploadKbps / maxVal).coerceIn(0.05f, 0.96f) * h
            if (idx == 0) {
                dlPath.moveTo(x, yDl)
                dlFill.moveTo(x, h)
                dlFill.lineTo(x, yDl)
                ulPath.moveTo(x, yUl)
            } else {
                dlPath.lineTo(x, yDl)
                dlFill.lineTo(x, yDl)
                ulPath.lineTo(x, yUl)
            }
        }
        dlFill.lineTo(w, h)
        dlFill.close()

        drawPath(
            path = dlFill,
            brush = Brush.verticalGradient(
                colors = listOf(downloadColor.copy(alpha = 0.30f), Color.Transparent)
            )
        )
        drawPath(
            path = dlPath,
            color = downloadColor,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = ulPath,
            color = uploadColor.copy(alpha = 0.85f),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun SkinBackgroundBackdrop(
    theme: BackgroundTheme,
    accentColor: Color,
    isDark: Boolean,
    showRadarSweep: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bgAnim")
    val radarAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarAngle"
    )
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftPhase"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val alphaFactor = if (isDark) 0.10f else 0.08f
        val lineColor = accentColor.copy(alpha = alphaFactor)

        when (theme) {
            BackgroundTheme.CYBER_GRID -> {
                // Moving neon perspective grid + soft radial glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.12f + breathe * 0.06f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.22f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.5f, size.height * 0.22f)
                )
                val step = 42.dp.toPx()
                val offsetY = driftPhase * step
                var x = 0f
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = -step + offsetY
                while (y < size.height + step) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
            }
            BackgroundTheme.WORLD_MAP -> {
                // Subtle darkened vector world topology backdrop
                val dotStep = 26.dp.toPx()
                var x = dotStep * 0.5f
                while (x < size.width) {
                    var y = dotStep * 0.5f
                    while (y < size.height) {
                        drawCircle(lineColor.copy(alpha = alphaFactor * 0.65f), radius = 1.6f, center = Offset(x, y))
                        y += dotStep
                    }
                    x += dotStep
                }
                val sweepY = size.height * driftPhase
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accentColor.copy(alpha = 0.18f), Color.Transparent)
                    ),
                    start = Offset(0f, sweepY),
                    end = Offset(size.width, sweepY),
                    strokeWidth = 2.5f
                )
            }
            BackgroundTheme.TOPOGRAPHIC -> {
                // Clean Express-style flowing geometric contour waves
                val waveCount = 11
                val spacing = size.height / (waveCount + 1)
                for (i in 1..waveCount) {
                    val baseY = i * spacing
                    val path = Path()
                    val phase = driftPhase * 6.28318f + i * 0.55f
                    var px = 0f
                    while (px <= size.width + 24f) {
                        val normX = px / size.width.coerceAtLeast(1f)
                        val py = baseY + sin(normX * 4.2f + phase).toFloat() * 14.dp.toPx() +
                            cos(normX * 2.1f - phase * 0.5f).toFloat() * 6.dp.toPx()
                        if (px == 0f) path.moveTo(px, py) else path.lineTo(px, py)
                        px += 18f
                    }
                    drawPath(
                        path = path,
                        color = accentColor.copy(alpha = if (isDark) 0.10f else 0.11f),
                        style = Stroke(width = 1.3f)
                    )
                }
            }
            BackgroundTheme.GLASSMORPHISM -> {
                // Slow drifting translucent aurora orbs
                val orb1 = Offset(
                    size.width * (0.22f + 0.14f * cos(driftPhase * 6.28318f).toFloat()),
                    size.height * (0.20f + 0.08f * sin(driftPhase * 6.28318f).toFloat())
                )
                val orb2 = Offset(
                    size.width * (0.80f - 0.12f * sin(driftPhase * 6.28318f).toFloat()),
                    size.height * (0.68f + 0.10f * cos(driftPhase * 6.28318f).toFloat())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.20f), Color.Transparent),
                        center = orb1,
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = orb1
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(OmniGold.copy(alpha = 0.13f), Color.Transparent),
                        center = orb2,
                        radius = size.width * 0.52f
                    ),
                    radius = size.width * 0.52f,
                    center = orb2
                )
            }
            BackgroundTheme.TACTICAL_HEX -> {
                // Brushed gunmetal hexagonal radar grid
                val radius = 26.dp.toPx()
                val dx = radius * 1.75f
                val dy = radius * 1.55f
                var row = 0
                var y = 0f
                while (y < size.height + radius) {
                    var x = if (row % 2 == 0) 0f else dx / 2f
                    while (x < size.width + radius) {
                        val hex = Path()
                        for (i in 0..5) {
                            val angle = Math.toRadians((60 * i - 30).toDouble())
                            val px = x + radius * cos(angle).toFloat()
                            val py = y + radius * sin(angle).toFloat()
                            if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                        }
                        hex.close()
                        drawPath(
                            hex,
                            color = accentColor.copy(alpha = (if (isDark) 0.09f else 0.07f) + breathe * 0.03f),
                            style = Stroke(width = 1.1f)
                        )
                        x += dx
                    }
                    y += dy
                    row++
                }
            }
        }

        if (showRadarSweep) {
            val radarCenter = Offset(size.width * 0.5f, size.height * 0.27f)
            val maxR = size.width * 0.44f
            for (ring in 1..4) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.12f),
                    radius = maxR * (ring / 4f),
                    center = radarCenter,
                    style = Stroke(width = 1.2f)
                )
            }
            rotate(degrees = radarAngle, pivot = radarCenter) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to accentColor.copy(alpha = 0.24f),
                        center = radarCenter
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(radarCenter.x - maxR, radarCenter.y - maxR),
                    size = androidx.compose.ui.geometry.Size(maxR * 2f, maxR * 2f)
                )
            }
        }
    }
}

@Composable
fun PayloadSyntaxText(
    payload: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val text = payload.ifBlank { "// Empty payload — tap Edit to compose HTTP/WS injection headers" }
    val methodColor = Color(0xFF38BDF8)
    val tokenColor = Color(0xFFF59E0B)
    val headerColor = Color(0xFF34D399)
    val defaultColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)

    val annotated = buildAnnotatedString {
        val tokens = Regex("(\\[[^\\]]+\\]|\\b(?:GET|POST|CONNECT|HEAD|PUT|PATCH|HTTP/1\\.[01]|VLESS|VMESS|HYSTERIA2|SOFTETHER|DNSTT)\\b|[A-Za-z-]+:)")
        var lastIndex = 0
        for (match in tokens.findAll(text)) {
            if (match.range.first > lastIndex) {
                withStyle(SpanStyle(color = defaultColor)) {
                    append(text.substring(lastIndex, match.range.first))
                }
            }
            val value = match.value
            val color = when {
                value.startsWith("[") -> tokenColor
                value.endsWith(":") -> headerColor
                else -> methodColor
            }
            withStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold)) {
                append(value)
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            withStyle(SpanStyle(color = defaultColor)) {
                append(text.substring(lastIndex))
            }
        }
    }

    Text(
        text = annotated,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        modifier = modifier
    )
}

@Composable
fun SignalStrengthBars(
    strength: Int,
    activeColor: Color = OmniEmerald,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 1..4) {
            val active = i <= strength
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((4 + i * 3).dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (active) activeColor else Color.Gray.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
fun NotificationSpeedBar(
    state: VpnAppState,
    onDisconnect: () -> Unit,
    onTapBar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val server = state.activeServer
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, OmniEmerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onTapBar)
            .testTag("notification_speed_bar"),
        color = Color(0xFF0A1F1A)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = OmniEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${server?.flag ?: ""} ${state.activeProtocol.shortTag}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "↓${formatSpeed(state.downloadKbps)} ↑${formatSpeed(state.uploadKbps)} • ${formatDuration(state.sessionDurationSec)} • ${String.format(Locale.US, "%.1fMB", state.dailyDataUsedMb)}",
                    color = Color(0xFFA7F3D0),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(OmniCrimson)
                    .clickable(onClick = onDisconnect)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("notification_disconnect_pill")
            ) {
                Text(
                    text = "Disconnect",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Shared chart legend indicator dot used across Tunnel Health and Bandwidth Trends charts.
 */
@Composable
fun ChartLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Shared Android VpnService consent & Kill Switch toggle action preventing duplicated
 * ActivityResultLauncher boilerplate and ensuring every Kill Switch switch requests OS VPN consent cleanly.
 */
@Composable
fun rememberKillSwitchToggleAction(
    state: VpnAppState,
    viewModel: VpnViewModel
): (Boolean) -> Unit {
    val context = LocalContext.current
    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val granted = result.resultCode == Activity.RESULT_OK || viewModel.refreshVpnPermissionState()
        viewModel.setKillSwitchEnabled(enabled = granted, consentGranted = granted)
    }
    return { enable ->
        if (enable) {
            val prepIntent = KillSwitchBus.prepareVpnIntent(context)
            if (prepIntent != null) {
                vpnConsentLauncher.launch(prepIntent)
            } else {
                viewModel.setKillSwitchEnabled(enabled = true, consentGranted = true)
            }
        } else {
            viewModel.setKillSwitchEnabled(
                enabled = false,
                consentGranted = state.killSwitchState.vpnPermissionGranted
            )
        }
    }
}
