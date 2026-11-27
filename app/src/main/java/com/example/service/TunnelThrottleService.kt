package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.model.TunnelThrottleRuntimeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lifecycle-bound battery power monitor and adaptive handshake throttle controller.
 *
 * Uses Android [BatteryManager] (`BATTERY_PROPERTY_CAPACITY`, `isCharging`, and
 * `ACTION_BATTERY_CHANGED`) alongside [PowerManager.isPowerSaveMode] with zero extra
 * permissions. Exposes reactive [StateFlow] streams—including [manualThresholdPercent]
 * for the Settings UI threshold slider—so background keepalive handshakes and active
 * ICMP/TCP health probes scale smoothly during low-battery or high-power periods
 * without disconnecting the active VPN tunnel.
 */
class TunnelThrottleService(
    private val context: Context
) {
    private val _manualThresholdPercent = MutableStateFlow(DEFAULT_THRESHOLD_PERCENT)
    val manualThresholdPercent: StateFlow<Int> = _manualThresholdPercent.asStateFlow()

    private val _throttleEnabled = MutableStateFlow(true)
    val throttleEnabled: StateFlow<Boolean> = _throttleEnabled.asStateFlow()

    private val _manualForceEco = MutableStateFlow(false)
    val manualForceEco: StateFlow<Boolean> = _manualForceEco.asStateFlow()

    private val _baseKeepAliveSec = MutableStateFlow(DEFAULT_BASE_KEEPALIVE_SEC)
    val baseKeepAliveSec: StateFlow<Int> = _baseKeepAliveSec.asStateFlow()

    private val _batteryLevelPercent = MutableStateFlow(85)
    val batteryLevelPercent: StateFlow<Int> = _batteryLevelPercent.asStateFlow()

    private val _isCharging = MutableStateFlow(false)
    val isCharging: StateFlow<Boolean> = _isCharging.asStateFlow()

    private val _isSystemPowerSave = MutableStateFlow(false)
    val isSystemPowerSave: StateFlow<Boolean> = _isSystemPowerSave.asStateFlow()

    private val _throttleState = MutableStateFlow(TunnelThrottleRuntimeState())
    val throttleState: StateFlow<TunnelThrottleRuntimeState> = _throttleState.asStateFlow()

    private var receiverRegistered = false

    private val powerBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshNow(intent)
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    context,
                    powerBroadcastReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                receiverRegistered = true
            }
        }
        refreshNow()
    }

    fun stop() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(powerBroadcastReceiver) }
        receiverRegistered = false
    }

    /**
     * Updates the manual low-battery threshold slider StateFlow (10%–50%) and
     * immediately re-evaluates handshake & probe throttling cadence.
     */
    fun setManualThreshold(percent: Int): Int {
        val clamped = percent.coerceIn(MIN_THRESHOLD_PERCENT, MAX_THRESHOLD_PERCENT)
        _manualThresholdPercent.value = clamped
        recomputeThrottleState()
        return clamped
    }

    fun setEnabled(enabled: Boolean) {
        _throttleEnabled.value = enabled
        if (!enabled) {
            _manualForceEco.value = false
        }
        recomputeThrottleState()
    }

    fun setManualForce(force: Boolean) {
        if (force) {
            _throttleEnabled.value = true
        }
        _manualForceEco.value = force
        recomputeThrottleState()
    }

    fun updateBaseKeepAlive(seconds: Int) {
        _baseKeepAliveSec.value = seconds.coerceIn(15, 60)
        recomputeThrottleState()
    }

    /**
     * Atomically hydrates configuration from persisted DataStore settings or backup imports.
     */
    fun syncConfiguration(
        enabled: Boolean,
        manualForce: Boolean,
        thresholdPercent: Int,
        baseKeepAliveSec: Int
    ) {
        _throttleEnabled.value = enabled
        _manualForceEco.value = enabled && manualForce
        _manualThresholdPercent.value = thresholdPercent.coerceIn(MIN_THRESHOLD_PERCENT, MAX_THRESHOLD_PERCENT)
        _baseKeepAliveSec.value = baseKeepAliveSec.coerceIn(15, 60)
        refreshNow()
    }

    /**
     * Reads current battery percentage, charging status, and Android Battery Saver state
     * using Android [BatteryManager] and [PowerManager] APIs, then updates all StateFlows.
     */
    fun refreshNow(stickyOrEventIntent: Intent? = null): TunnelThrottleRuntimeState {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager

        val batteryIntent = if (stickyOrEventIntent?.action == Intent.ACTION_BATTERY_CHANGED) {
            stickyOrEventIntent
        } else {
            runCatching {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
        }

        // Primary: BatteryManager.BATTERY_PROPERTY_CAPACITY (API 21+); fallback: sticky intent extras
        val rawPropertyPct = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: Int.MIN_VALUE
        }.getOrDefault(Int.MIN_VALUE)

        val fallbackLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val fallbackScale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val fallbackPct = if (fallbackLevel >= 0 && fallbackScale > 0) {
            ((fallbackLevel * 100) / fallbackScale).coerceIn(0, 100)
        } else {
            _batteryLevelPercent.value
        }

        val resolvedPct = if (rawPropertyPct in 0..100) rawPropertyPct else fallbackPct

        // Primary: BatteryManager.isCharging (API 23+); fallback: sticky status extra
        val statusExtra = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val stickyCharging = statusExtra == BatteryManager.BATTERY_STATUS_CHARGING ||
            statusExtra == BatteryManager.BATTERY_STATUS_FULL
        val resolvedCharging = runCatching {
            batteryManager?.isCharging ?: stickyCharging
        }.getOrDefault(stickyCharging)

        val resolvedPowerSave = powerManager?.isPowerSaveMode == true

        _batteryLevelPercent.value = resolvedPct
        _isCharging.value = resolvedCharging
        _isSystemPowerSave.value = resolvedPowerSave

        return recomputeThrottleState()
    }

    private fun recomputeThrottleState(): TunnelThrottleRuntimeState {
        val enabled = _throttleEnabled.value
        val manualForce = _manualForceEco.value
        val threshold = _manualThresholdPercent.value
        val baseKeepAlive = _baseKeepAliveSec.value.coerceIn(15, 60)
        val batteryPct = _batteryLevelPercent.value
        val charging = _isCharging.value
        val powerSave = _isSystemPowerSave.value

        val isLowBattery = !charging && batteryPct <= threshold

        val activeReason: String? = when {
            !enabled -> null
            manualForce -> "Manual Power-Save Override"
            powerSave -> "Android Battery Saver Active"
            isLowBattery -> "Low Battery ($batteryPct% ≤ $threshold%)"
            else -> null
        }

        val isThrottling = activeReason != null
        val effectiveKeepAlive = if (isThrottling) {
            (baseKeepAlive * THROTTLE_KEEPALIVE_MULTIPLIER).coerceAtMost(MAX_THROTTLED_KEEPALIVE_SEC)
        } else {
            baseKeepAlive
        }
        val effectiveProbeInterval = if (isThrottling) {
            THROTTLED_PROBE_INTERVAL_SEC
        } else {
            NORMAL_PROBE_INTERVAL_SEC
        }

        val reasonText = activeReason ?: when {
            !enabled -> "Tunnel Throttle Disabled"
            charging -> "Charging ($batteryPct%) — Standby"
            else -> "Armed • Standby (triggers ≤$threshold% or Battery Saver)"
        }

        val next = TunnelThrottleRuntimeState(
            batteryPercent = batteryPct,
            isCharging = charging,
            isSystemPowerSave = powerSave,
            isThrottlingActive = isThrottling,
            effectiveKeepAliveSec = effectiveKeepAlive,
            effectiveProbeIntervalSec = effectiveProbeInterval,
            triggerReason = reasonText
        )
        _throttleState.value = next
        return next
    }

    companion object {
        const val MIN_THRESHOLD_PERCENT = 10
        const val MAX_THRESHOLD_PERCENT = 50
        const val DEFAULT_THRESHOLD_PERCENT = 20
        const val DEFAULT_BASE_KEEPALIVE_SEC = 30
        const val THROTTLE_KEEPALIVE_MULTIPLIER = 3
        const val MAX_THROTTLED_KEEPALIVE_SEC = 180
        const val NORMAL_PROBE_INTERVAL_SEC = 2
        const val THROTTLED_PROBE_INTERVAL_SEC = 10
    }
}
