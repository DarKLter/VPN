package com.example.service

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.model.BatteryDrainLevel
import com.example.model.BatteryDrainTip
import com.example.model.BatteryUsageSample
import com.example.model.BatteryUsageState
import com.example.model.ConnectionState
import com.example.model.TunnelProtocol
import com.example.model.VpnAppState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Zero-permission Android [BatteryManager] energy monitor that measures real hardware
 * electrical telemetry (instantaneous current, voltage, temperature) and attributes
 * background VPN service energy consumption across protocol encryption, ICMP/TCP
 * polling probes, KeepAlive/Watchdog heartbeats, and live telemetry UI.
 *
 * Strictly advisory: generates polling-rate throttling recommendations when high
 * battery drain is detected without automatically changing any user throttle settings.
 */
class BatteryUsageMonitor(
    private val appContext: Context
) {
    private var accumulatedSessionMwh: Float = 0f
    private var lastSampleTimestampMs: Long = 0L

    fun resetSession() {
        accumulatedSessionMwh = 0f
        lastSampleTimestampMs = System.currentTimeMillis()
    }

    fun sample(state: VpnAppState): BatteryUsageState {
        val nowMs = System.currentTimeMillis()
        val deltaHours = if (lastSampleTimestampMs > 0L) {
            ((nowMs - lastSampleTimestampMs).coerceIn(500L, 15_000L)) / 3_600_000f
        } else {
            0f
        }
        lastSampleTimestampMs = nowMs

        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val sticky = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val rawCap = runCatching {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: Int.MIN_VALUE
        }.getOrDefault(Int.MIN_VALUE)
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = when {
            rawCap in 0..100 -> rawCap
            level >= 0 && scale > 0 -> ((level * 100) / scale).coerceIn(0, 100)
            else -> state.tunnelThrottle.batteryPercent
        }

        val statusExtra = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val stickyCharging = statusExtra == BatteryManager.BATTERY_STATUS_CHARGING ||
            statusExtra == BatteryManager.BATTERY_STATUS_FULL
        val isCharging = runCatching { bm?.isCharging ?: stickyCharging }.getOrDefault(stickyCharging)

        val voltageMv = (sticky?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 3920) ?: 3920)
            .let { if (it in 2500..5200) it else 3920 }
        val tempTenths = sticky?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 315) ?: 315
        val temperatureC = (tempTenths / 10f).coerceIn(10f, 65f)

        // Read hardware fuel-gauge current (microamps -> milliamps). Some OEMs report negative when discharging.
        val rawCurrentUa = runCatching {
            val instant = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
            if (instant != Int.MIN_VALUE && instant != 0) {
                instant
            } else {
                bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) ?: 0
            }
        }.getOrDefault(0)
        val hasHardwareCurrent = rawCurrentUa != Int.MIN_VALUE && abs(rawCurrentUa) in 500..8_000_000
        val hardwareCurrentMa = if (hasHardwareCurrent) abs(rawCurrentUa) / 1000f else 0f

        // Compute component power draw (mW) attributable to the background VPN service
        val isActiveTunnel = state.connectionState == ConnectionState.CONNECTED ||
            state.connectionState == ConnectionState.CONNECTING ||
            state.connectionState == ConnectionState.RECONNECTING

        val protocolBaseMw = when (state.activeProtocol) {
            TunnelProtocol.WIREGUARD -> 58f
            TunnelProtocol.IKEV2 -> 74f
            TunnelProtocol.DIRECT -> 32f
            TunnelProtocol.SHADOWSOCKS -> 82f
            TunnelProtocol.VLESS, TunnelProtocol.VMESS, TunnelProtocol.TROJAN -> 108f
            TunnelProtocol.SSH -> 114f
            TunnelProtocol.OPENVPN -> 132f
            TunnelProtocol.SOFTETHER -> 126f
            TunnelProtocol.HYSTERIA2 -> 144f
            TunnelProtocol.UDP_CUSTOM -> 122f
            TunnelProtocol.DNSTT -> 152f
        }
        val throughputMw = ((state.downloadKbps + state.uploadKbps) / 1024f).coerceIn(0f, 5f) * 26f
        val antiDpiMw = if (state.modifiers.antiDpiFragment) 18f else 0f
        val secureCoreMw = if (state.settings.secureCoreEnabled) 24f else 0f
        val encryptionMw = if (isActiveTunnel) {
            protocolBaseMw + throughputMw + antiDpiMw + secureCoreMw
        } else {
            6f
        }

        val probeIntervalSec = state.tunnelThrottle.effectiveProbeIntervalSec.coerceIn(2, 30)
        val probeMw = if (isActiveTunnel) {
            // 2s polling wakes radio frequently (~95 mW); 10s eco polling drops sharply (~22 mW)
            (190f / probeIntervalSec.toFloat()).coerceIn(10f, 110f)
        } else {
            4f
        }

        val effectiveKeepAliveSec = state.tunnelThrottle.effectiveKeepAliveSec.coerceIn(15, 180)
        val wakeLockMw = if (state.settings.wakeLock && isActiveTunnel) 28f else 0f
        val watchdogMw = if (state.watchdog.serviceRunning) 16f else 4f
        val keepAliveMw = if (isActiveTunnel) {
            ((1200f / effectiveKeepAliveSec.toFloat()).coerceIn(8f, 65f)) + wakeLockMw + watchdogMw
        } else {
            watchdogMw
        }

        val telemetryMw = if (isActiveTunnel) {
            (if (state.settings.showNotificationSpeedBar) 18f else 8f) +
                (if (state.killSwitchState.isTrafficBlocked) 14f else 0f)
        } else {
            4f
        }

        var modeledVpnMw = encryptionMw + probeMw + keepAliveMw + telemetryMw
        val devicePowerMw = if (hasHardwareCurrent) (hardwareCurrentMa * (voltageMv / 1000f)) else 0f
        if (hasHardwareCurrent && devicePowerMw > 50f) {
            // Blend real hardware draw proportionally when fuel-gauge sensor is live
            val blended = (modeledVpnMw * 0.72f) + ((devicePowerMw * 0.24f).coerceIn(12f, 420f) * 0.28f)
            modeledVpnMw = blended.coerceAtLeast(10f)
        }

        val totalComponentMw = max(1f, encryptionMw + probeMw + keepAliveMw + telemetryMw)
        val encPct = ((encryptionMw / totalComponentMw) * 100f).roundToInt().coerceIn(5, 85)
        val prbPct = ((probeMw / totalComponentMw) * 100f).roundToInt().coerceIn(5, 70)
        val kaPct = ((keepAliveMw / totalComponentMw) * 100f).roundToInt().coerceIn(5, 65)
        val telPct = (100 - encPct - prbPct - kaPct).coerceAtLeast(3)

        if (isActiveTunnel && deltaHours > 0f) {
            accumulatedSessionMwh += modeledVpnMw * deltaHours
        }

        // Typical smartphone battery pack capacity ~17,500 mWh (4500 mAh @ 3.88 V)
        val estimatedPctPerHr = ((modeledVpnMw / NOMINAL_BATTERY_MWH) * 100f).coerceIn(0f, 25f)
        val effectiveCurrentMa = if (hasHardwareCurrent) {
            hardwareCurrentMa
        } else {
            (modeledVpnMw / (voltageMv / 1000f))
        }

        val drainLevel = when {
            isCharging -> BatteryDrainLevel.CHARGING
            estimatedPctPerHr >= HIGH_DRAIN_PCT_PER_HR || modeledVpnMw >= HIGH_DRAIN_MW || temperatureC >= 40.5f ->
                BatteryDrainLevel.HIGH
            estimatedPctPerHr >= MODERATE_DRAIN_PCT_PER_HR || modeledVpnMw >= MODERATE_DRAIN_MW ->
                BatteryDrainLevel.MODERATE
            else -> BatteryDrainLevel.LOW
        }

        val tips = buildAdvisoryTips(
            state = state,
            drainLevel = drainLevel,
            probeIntervalSec = probeIntervalSec,
            effectiveKeepAliveSec = effectiveKeepAliveSec,
            temperatureC = temperatureC,
            isActiveTunnel = isActiveTunnel
        )

        val nextSample = BatteryUsageSample(
            timestampMs = nowMs,
            vpnPowerMw = modeledVpnMw,
            deviceCurrentMa = effectiveCurrentMa
        )
        val nextSeries = (state.batteryUsage.samples + nextSample).takeLast(30)

        return BatteryUsageState(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            voltageMv = voltageMv,
            temperatureC = temperatureC,
            deviceCurrentMa = effectiveCurrentMa,
            vpnPowerMw = modeledVpnMw,
            sessionVpnEnergyMwh = accumulatedSessionMwh,
            estimatedPercentPerHour = estimatedPctPerHr,
            usesHardwareFuelGauge = hasHardwareCurrent,
            drainLevel = drainLevel,
            encryptionSharePct = encPct,
            probeSharePct = prbPct,
            keepAliveSharePct = kaPct,
            telemetrySharePct = telPct,
            samples = nextSeries,
            advisoryTips = tips,
            lastSampledAtMs = nowMs
        )
    }

    private fun buildAdvisoryTips(
        state: VpnAppState,
        drainLevel: BatteryDrainLevel,
        probeIntervalSec: Int,
        effectiveKeepAliveSec: Int,
        temperatureC: Float,
        isActiveTunnel: Boolean
    ): List<BatteryDrainTip> {
        val tips = mutableListOf<BatteryDrainTip>()

        if (isActiveTunnel && probeIntervalSec <= 3) {
            tips += BatteryDrainTip(
                id = "tip-probe-rate",
                title = "Throttle Active ICMP/TCP Probe Polling",
                detail = "Tunnel Health is currently probing every ${probeIntervalSec}s, keeping cellular/Wi-Fi radio power states awake.",
                recommendedSetting = "Settings → Tunnel → Enable Battery-Saving Tunnel Throttle (relaxes probes 2s → 10s)",
                estimatedSavings = "Save ~35–55 mW"
            )
        }

        if (isActiveTunnel && effectiveKeepAliveSec < 45) {
            tips += BatteryDrainTip(
                id = "tip-keepalive",
                title = "Increase Background KeepAlive Interval",
                detail = "KeepAlive packets fire every ${effectiveKeepAliveSec}s, increasing modem tail energy during screen-off standby.",
                recommendedSetting = "Settings → Tunnel → KeepAlive Interval → raise to 45s–60s (or use Eco-Throttle 3×)",
                estimatedSavings = "Save ~20–35 mW"
            )
        }

        if (state.activeProtocol != TunnelProtocol.WIREGUARD && state.activeProtocol != TunnelProtocol.DIRECT) {
            tips += BatteryDrainTip(
                id = "tip-protocol",
                title = "Switch to WireGuard for Lower CPU Overhead",
                detail = "${state.activeProtocol.displayName} requires heavier userspace framing than kernel-efficient WireGuard.",
                recommendedSetting = "Settings → Tunnel → Protocol Optimizer → WireGuard (UDP 51820, MTU 1420)",
                estimatedSavings = "Save ~30–70 mW"
            )
        }

        if (state.settings.wakeLock && (drainLevel == BatteryDrainLevel.HIGH || drainLevel == BatteryDrainLevel.MODERATE)) {
            tips += BatteryDrainTip(
                id = "tip-wakelock",
                title = "Review CPU WakeLock Usage",
                detail = "CPU WakeLock prevents deep Doze sleep while connected; consider turning it off on stable Wi-Fi networks.",
                recommendedSetting = "Settings → Tunnel → CPU WakeLock (Keep Alive) → Off",
                estimatedSavings = "Save ~25–30 mW"
            )
        }

        if (temperatureC >= 39.5f) {
            tips += BatteryDrainTip(
                id = "tip-thermal",
                title = "Elevated Battery Temperature (${String.format(java.util.Locale.US, "%.1f", temperatureC)}°C)",
                detail = "Sustained encrypted throughput plus rapid polling raises battery thermal load and accelerates drain.",
                recommendedSetting = "Consider pausing Speed Tests and enabling Eco-Throttle in Settings → Tunnel",
                estimatedSavings = "Lower thermal draw"
            )
        }

        if (tips.isEmpty()) {
            tips += BatteryDrainTip(
                id = "tip-optimal",
                title = "Background VPN Power Profile Looks Efficient",
                detail = "Current polling cadence (${probeIntervalSec}s probes, ${effectiveKeepAliveSec}s KeepAlive) is well balanced for long sessions.",
                recommendedSetting = "No manual changes needed right now",
                estimatedSavings = "Optimal"
            )
        }

        return tips
    }

    companion object {
        private const val NOMINAL_BATTERY_MWH = 17_500f
        private const val MODERATE_DRAIN_MW = 210f
        private const val HIGH_DRAIN_MW = 310f
        private const val MODERATE_DRAIN_PCT_PER_HR = 1.2f
        private const val HIGH_DRAIN_PCT_PER_HR = 1.85f
    }
}
