package com.example.ui.modules

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModule
import com.example.model.BatteryDrainLevel
import com.example.model.BatteryUsageSample
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel
import java.util.Locale
import kotlin.math.max

/**
 * Dedicated Battery Usage Monitor screen opened from the left three-line NavigationDrawer
 * or Settings -> Tunnel. Tracks real-time background VPN energy consumption and displays
 * strictly advisory polling-rate throttle recommendations without altering user settings.
 */
@Composable
fun BatteryUsageScreen(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    LaunchedEffect(Unit) {
        viewModel.refreshBatteryUsageNow()
    }

    val usage = state.batteryUsage
    val throttle = state.tunnelThrottle
    val isDark = state.settings.nightMode
    val surfaceBg = if (isDark) Color(0xFF0A1220) else MaterialTheme.colorScheme.surface
    val tileBg = if (isDark) Color(0xFF111C2E) else Color(0xFFEFF6FF)

    val drainAccent = when (usage.drainLevel) {
        BatteryDrainLevel.CHARGING -> OmniCyan
        BatteryDrainLevel.LOW -> OmniEmerald
        BatteryDrainLevel.MODERATE -> OmniGold
        BatteryDrainLevel.HIGH -> OmniCrimson
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .testTag("battery_usage_screen")
    ) {
        ModuleHeaderBar(
            title = "Battery Usage",
            subtitle = "${state.activeProtocol.shortTag} • ${String.format(Locale.US, "%.0f mW", usage.vpnPowerMw)} • ${usage.drainLevel.label}",
            onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // === HERO POWER & REAL-TIME DRAIN SPARKLINE CARD ===
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, drainAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .testTag("battery_usage_hero_card"),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (usage.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                                contentDescription = stringResource(R.string.cd_battery_usage),
                                tint = drainAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Background VPN Energy Draw",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isDark) Color.White else Color(0xFF0F172A)
                                )
                                Text(
                                    text = if (usage.usesHardwareFuelGauge) {
                                        "Live Android BatteryManager Fuel Gauge"
                                    } else {
                                        "BatteryManager + Protocol Load Telemetry"
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = drainAccent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = usage.drainLevel.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = drainAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Primary Telemetry KPI Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BatteryKpiTile(
                            label = "VPN Power",
                            value = String.format(Locale.US, "%.0f mW", usage.vpnPowerMw),
                            accent = drainAccent,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )
                        BatteryKpiTile(
                            label = "Est. Burn",
                            value = String.format(Locale.US, "%.1f%%/hr", usage.estimatedPercentPerHour),
                            accent = if (usage.drainLevel == BatteryDrainLevel.HIGH) OmniCrimson else OmniGold,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )
                        BatteryKpiTile(
                            label = "Session",
                            value = String.format(Locale.US, "%.2f mWh", usage.sessionVpnEnergyMwh),
                            accent = OmniCyan,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BatteryKpiTile(
                            label = "Battery",
                            value = "${usage.batteryPercent}%${if (usage.isCharging) " ⚡" else ""}",
                            accent = OmniEmerald,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )
                        BatteryKpiTile(
                            label = "Current",
                            value = String.format(Locale.US, "%.0f mA", usage.deviceCurrentMa),
                            accent = OmniCyan,
                            bg = tileBg,
                            modifier = Modifier.weight(1f)
                        )
                        BatteryKpiTile(
                            label = "Thermal",
                            value = String.format(Locale.US, "%.1f°C • %.2fV", usage.temperatureC, usage.voltageMv / 1000f),
                            accent = if (usage.temperatureC >= 39.5f) OmniCrimson else MaterialTheme.colorScheme.onSurface,
                            bg = tileBg,
                            modifier = Modifier.weight(1.3f)
                        )
                    }

                    // Real-Time Power Sparkline Canvas
                    BatteryPowerSparkline(
                        samples = usage.samples,
                        accent = drainAccent,
                        isDark = isDark
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.refreshBatteryUsageNow() },
                            colors = ButtonDefaults.buttonColors(containerColor = OmniCyan),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("battery_sample_now_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sample Now", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { viewModel.resetBatteryUsageSession() },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("battery_reset_session_btn")
                        ) {
                            Text("Reset Session", fontSize = 12.sp)
                        }
                    }
                }
            }

            // === SERVICE COMPONENT ENERGY ATTRIBUTION CARD ===
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OmniCyan.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                    .testTag("battery_breakdown_card"),
                shape = RoundedCornerShape(14.dp),
                color = surfaceBg
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = "BACKGROUND VPN ENERGY ATTRIBUTION",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OmniCyan
                    )
                    EnergyShareBar(
                        label = "Tunnel Encryption (${state.activeProtocol.shortTag})",
                        percent = usage.encryptionSharePct,
                        color = OmniCyan
                    )
                    EnergyShareBar(
                        label = "Active ICMP/TCP Probes (${throttle.effectiveProbeIntervalSec}s cadence)",
                        percent = usage.probeSharePct,
                        color = if (throttle.effectiveProbeIntervalSec <= 3) OmniGold else OmniEmerald
                    )
                    EnergyShareBar(
                        label = "KeepAlive & Watchdog (${throttle.effectiveKeepAliveSec}s${if (state.settings.wakeLock) " + WakeLock" else ""})",
                        percent = usage.keepAliveSharePct,
                        color = OmniEmerald
                    )
                    EnergyShareBar(
                        label = "Live Speed Bar & Telemetry UI",
                        percent = usage.telemetrySharePct,
                        color = Color(0xFFA78BFA)
                    )
                }
            }

            // === ADVISORY-ONLY POLLING & THROTTLE SUGGESTIONS CARD ===
            val isHighOrModerate = usage.drainLevel == BatteryDrainLevel.HIGH || usage.drainLevel == BatteryDrainLevel.MODERATE
            val tipBorderColor = if (usage.drainLevel == BatteryDrainLevel.HIGH) OmniCrimson else OmniGold
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isHighOrModerate) 1.3.dp else 1.dp,
                        color = if (isHighOrModerate) tipBorderColor.copy(alpha = 0.65f) else OmniEmerald.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("battery_advisory_tips_card"),
                shape = RoundedCornerShape(14.dp),
                color = surfaceBg
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (usage.drainLevel == BatteryDrainLevel.HIGH) Icons.Default.Warning else Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = if (isHighOrModerate) tipBorderColor else OmniEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "POLLING & BATTERY ADVISORY TIPS",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isHighOrModerate) tipBorderColor else OmniEmerald
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "ADVISORY ONLY",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "Recommendations below never change your throttle settings automatically. Review and apply manually in Settings → Tunnel if desired.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    usage.advisoryTips.forEach { tip ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battery_tip_${tip.id}"),
                            shape = RoundedCornerShape(10.dp),
                            color = tileBg
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tip.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = OmniEmerald.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = tip.estimatedSavings,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OmniEmerald,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tip.detail,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Suggestion: ${tip.recommendedSetting}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = OmniCyan
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.openSettingsTab(2) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("battery_open_tunnel_settings_btn")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = OmniCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Settings → Tunnel Throttle Controls", fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BatteryPowerSparkline(
    samples: List<BatteryUsageSample>,
    accent: Color,
    isDark: Boolean
) {
    val chartDesc = stringResource(R.string.cd_battery_power_chart)
    val chartBg = if (isDark) Color(0xFF060C18) else Color(0xFFF1F5F9)
    val maxMw = remember(samples) {
        max(120f, (samples.maxOfOrNull { it.vpnPowerMw } ?: 120f) * 1.25f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(chartBg)
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(8.dp)
            .semantics { contentDescription = chartDesc }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "VPN Power Timeline (${samples.size} samples)",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Scale 0–${maxMw.toInt()} mW",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = accent
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .testTag("battery_power_sparkline_canvas")
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val gridCol = Color.Gray.copy(alpha = 0.22f)
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(gridCol, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            if (samples.size < 2) {
                val singleMw = samples.firstOrNull()?.vpnPowerMw ?: 0f
                val y = h * (1f - (singleMw / maxMw).coerceIn(0f, 1f))
                drawLine(accent.copy(alpha = 0.7f), Offset(0f, y), Offset(w, y), strokeWidth = 2.2f)
                return@Canvas
            }

            val pts = samples.mapIndexed { idx, s ->
                val x = (idx.toFloat() / (samples.size - 1)) * w
                val y = h * (1f - (s.vpnPowerMw / maxMw).coerceIn(0f, 1f))
                Offset(x, y)
            }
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
                lineTo(pts.last().x, h)
                lineTo(pts.first().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.32f), accent.copy(alpha = 0.02f))
                )
            )
            drawPath(
                path = linePath,
                color = accent,
                style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val lastPt = pts.last()
            drawCircle(accent.copy(alpha = 0.3f), radius = 8f, center = lastPt)
            drawCircle(accent, radius = 4f, center = lastPt)
        }
    }
}

@Composable
private fun EnergyShareBar(
    label: String,
    percent: Int,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "$percent%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
        )
    }
}

@Composable
private fun BatteryKpiTile(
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
            .padding(horizontal = 8.dp, vertical = 7.dp),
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

private data class BuildDeployStep(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val bullets: List<String>,
    val codeSnippet: String? = null,
    val snippetLabel: String? = null
)

/**
 * Interactive in-app Build & Deploy guide explaining how to use the top-level IDE 'Build' menu
 * to generate a signed release APK, configure the release keystore, and install onto an Android phone.
 */
@Composable
fun BuildAndDeployScreen(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val isDark = state.settings.nightMode
    val surfaceBg = if (isDark) Color(0xFF0A1220) else MaterialTheme.colorScheme.surface
    val codeBg = if (isDark) Color(0xFF060C18) else Color(0xFFEFF6FF)
    val clipboard = LocalClipboardManager.current

    val steps = remember {
        listOf(
            BuildDeployStep(
                id = "step-1",
                number = 1,
                title = "Verify Release Metadata & App ID",
                subtitle = "Confirm unique applicationId, versionCode, and clean build",
                icon = Icons.Default.Info,
                accent = OmniCyan,
                bullets = listOf(
                    "Open app/build.gradle.kts and verify applicationId = \"com.aistudio.omnitunnel.kxvqrz\".",
                    "Increment versionCode (integer) and versionName (e.g. \"1.1.0\") before every new release.",
                    "Keep namespace = \"com.example\" unchanged so generated R resources and Compose imports stay intact.",
                    "Confirm Build → Make Project finishes with zero Kotlin or Lint errors."
                )
            ),
            BuildDeployStep(
                id = "step-2",
                number = 2,
                title = "Create & Back Up Your Release Keystore (.jks)",
                subtitle = "Generate a private RSA-2048 signing key stored outside Git",
                icon = Icons.Default.Key,
                accent = OmniGold,
                bullets = listOf(
                    "Store your keystore file (e.g. omnitunnel-release.jks) in a secure private folder—NEVER commit it to GitHub.",
                    "Write down your Keystore Password, Key Alias, and Key Password in a password manager; losing them prevents future app updates.",
                    "You can create the keystore either inside the IDE wizard (Step 3) or via the command below:"
                ),
                snippetLabel = "Generate Release Keystore (keytool)",
                codeSnippet = """keytool -genkeypair -v \
  -keystore omnitunnel-release.jks \
  -alias omnitunnel_release \
  -keyalg RSA -keysize 2048 \
  -validity 10000"""
            ),
            BuildDeployStep(
                id = "step-3",
                number = 3,
                title = "IDE Top-Level 'Build' Menu → Generate Signed APK",
                subtitle = "Exact Android Studio / IntelliJ signing wizard workflow",
                icon = Icons.Default.Build,
                accent = OmniEmerald,
                bullets = listOf(
                    "1. In the top-level IDE menu bar, click Build → Generate Signed App Bundle / APK…",
                    "2. Choose APK (for direct smartphone installation) or Android App Bundle (.aab for Google Play), then click Next.",
                    "3. Under Key store path, click Choose existing… (select omnitunnel-release.jks) or Create new… to create one in the wizard.",
                    "4. Enter Key store password, Key alias (e.g. omnitunnel_release), and Key password, then click Next.",
                    "5. Select the release build variant, check V2 (Full APK Signature) alongside V1 if targeting legacy devices, and click Create / Finish.",
                    "6. When the 'Generate Signed APK' notification appears, click locate to open app/release/app-release.apk."
                )
            ),
            BuildDeployStep(
                id = "step-4",
                number = 4,
                title = "Configure Release Signing Safely via Environment",
                subtitle = "Optional CLI release builds without hardcoding secrets",
                icon = Icons.Default.Security,
                accent = Color(0xFFA78BFA),
                bullets = listOf(
                    "Never hardcode keystore passwords inside build.gradle.kts or commit .jks files to source control.",
                    "Read signing credentials from environment variables or CI Secrets (GitHub Actions / AI Studio Secrets) so release builds remain reproducible and secure.",
                    "Add *.jks and *.keystore to .gitignore."
                ),
                snippetLabel = "Safe Release Signing Example (CLI / CI)",
                codeSnippet = """export OMNI_STORE_FILE="/secure/omnitunnel-release.jks"
export OMNI_STORE_PASS="YOUR_KEYSTORE_PASSWORD"
export OMNI_KEY_ALIAS="omnitunnel_release"
export OMNI_KEY_PASS="YOUR_KEY_PASSWORD"
./gradlew :app:assembleRelease"""
            ),
            BuildDeployStep(
                id = "step-5",
                number = 5,
                title = "Verify Signature & Install on Smartphone",
                subtitle = "Validate APK integrity and sideload cleanly onto Android",
                icon = Icons.Default.PhoneAndroid,
                accent = OmniEmerald,
                bullets = listOf(
                    "Verify the V2/V3 APK signature using apksigner from Android SDK build-tools before sharing.",
                    "Transfer app-release.apk to your smartphone via USB, Google Drive, or Quick Share.",
                    "Tap the APK in your phone's Files app, allow 'Install unknown apps' for your file manager if prompted, and tap Install."
                ),
                snippetLabel = "Verify Signed APK Integrity",
                codeSnippet = """apksigner verify --verbose --print-certs \
  app/build/outputs/apk/release/app-release.apk"""
            )
        )
    }

    val completedSteps = remember { mutableStateMapOf<String, Boolean>() }
    var expandedStepId by remember { mutableStateOf("step-3") }
    val doneCount = steps.count { completedSteps[it.id] == true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .testTag("build_deploy_screen")
    ) {
        ModuleHeaderBar(
            title = "Build & Deploy",
            subtitle = "IDE Build Menu • Signed Release APK & Keystore Setup",
            onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // === PROGRESS HEADER CARD ===
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OmniEmerald.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .testTag("build_deploy_progress_card"),
                shape = RoundedCornerShape(14.dp),
                color = surfaceBg
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Signed Release APK Checklist",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Build → Generate Signed App Bundle / APK…",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = OmniCyan
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = OmniEmerald.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$doneCount / ${steps.size} DONE",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniEmerald,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { doneCount.toFloat() / steps.size.toFloat() },
                        color = OmniEmerald,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                }
            }

            // === EXPANDABLE STEP CARDS ===
            steps.forEach { step ->
                val isExpanded = expandedStepId == step.id
                val isDone = completedSteps[step.id] == true
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isExpanded) 1.3.dp else 1.dp,
                            color = if (isDone) OmniEmerald.copy(alpha = 0.5f) else step.accent.copy(alpha = if (isExpanded) 0.65f else 0.28f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("build_deploy_${step.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = surfaceBg
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedStepId = if (isExpanded) "" else step.id
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = isDone,
                                onCheckedChange = { checked -> completedSteps[step.id] = checked },
                                modifier = Modifier.testTag("build_deploy_check_${step.id}")
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background((if (isDone) OmniEmerald else step.accent).copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Default.CheckCircle else step.icon,
                                    contentDescription = stringResource(R.string.cd_build_deploy_guide),
                                    tint = if (isDone) OmniEmerald else step.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Step ${step.number}: ${step.title}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = step.subtitle,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                step.bullets.forEach { bullet ->
                                    Text(
                                        text = "• $bullet",
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                val snippet = step.codeSnippet
                                if (snippet != null) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, step.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                        shape = RoundedCornerShape(10.dp),
                                        color = codeBg
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = step.snippetLabel ?: "Command",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = step.accent
                                                )
                                                IconButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(snippet))
                                                        viewModel.notifyMessage("Copied ${step.snippetLabel ?: "command"} to clipboard")
                                                    },
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .testTag("build_deploy_copy_${step.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCopy,
                                                        contentDescription = stringResource(R.string.cd_copy_build_command),
                                                        tint = OmniCyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = snippet,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                lineHeight = 14.sp,
                                                color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
