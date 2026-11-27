package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.WatchdogRuntimeState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.min

sealed interface WatchdogEvent {
    data class SignalDropDetected(val reason: String, val transport: String) : WatchdogEvent
    data class NetworkSwitchDetected(val fromTransport: String, val toTransport: String) : WatchdogEvent
    data class NetworkRestoredEarly(val transport: String) : WatchdogEvent
    data class ReconnectAttemptTriggered(
        val attempt: Int,
        val maxAttempts: Int,
        val reason: String
    ) : WatchdogEvent
    data class RetriesExhausted(val attempts: Int) : WatchdogEvent
    data object ManualReconnectRequested : WatchdogEvent
    data object StopTunnelRequested : WatchdogEvent
}

object TunnelWatchdogBus {
    private const val TAG = "TunnelWatchdogBus"

    const val ACTION_START_OR_UPDATE = "com.example.service.ACTION_START_OR_UPDATE"
    const val ACTION_TUNNEL_CONNECTED = "com.example.service.ACTION_TUNNEL_CONNECTED"
    const val ACTION_STOP_SERVICE = "com.example.service.ACTION_STOP_SERVICE"
    const val ACTION_RECONNECT_NOW = "com.example.service.ACTION_RECONNECT_NOW"
    const val ACTION_STOP_TUNNEL = "com.example.service.ACTION_STOP_TUNNEL"
    const val ACTION_SIMULATE_DROP = "com.example.service.ACTION_SIMULATE_DROP"
    const val ACTION_SIMULATE_SWITCH = "com.example.service.ACTION_SIMULATE_SWITCH"

    const val EXTRA_SERVER_LABEL = "extra_server_label"
    const val EXTRA_PROTOCOL_TAG = "extra_protocol_tag"
    const val EXTRA_AUTO_RECONNECT = "extra_auto_reconnect"
    const val EXTRA_RECONNECT_ON_SWITCH = "extra_reconnect_on_switch"
    const val EXTRA_MAX_ATTEMPTS = "extra_max_attempts"
    const val EXTRA_BASE_DELAY_SEC = "extra_base_delay_sec"
    const val EXTRA_IS_CONNECTED = "extra_is_connected"

    private val _runtimeState = MutableStateFlow(WatchdogRuntimeState())
    val runtimeState: StateFlow<WatchdogRuntimeState> = _runtimeState.asStateFlow()

    private val _events = MutableSharedFlow<WatchdogEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<WatchdogEvent> = _events.asSharedFlow()

    internal fun updateRuntime(transform: (WatchdogRuntimeState) -> WatchdogRuntimeState) {
        _runtimeState.update(transform)
    }

    internal fun emitEvent(event: WatchdogEvent) {
        _events.tryEmit(event)
    }

    fun computeBackoffDelaySec(baseDelaySec: Int, attempt: Int): Int {
        val safeBase = baseDelaySec.coerceIn(1, 10)
        val shift = (attempt - 1).coerceIn(0, 6)
        return min(safeBase * (1 shl shift), 30)
    }

    fun formatBackoffPreview(baseDelaySec: Int, maxAttempts: Int): String {
        val count = if (maxAttempts <= 0) 5 else maxAttempts.coerceAtMost(5)
        val steps = (1..count).map { "${computeBackoffDelaySec(baseDelaySec, it)}s" }
        val suffix = if (maxAttempts <= 0 || maxAttempts > 5) " → 30s…" else ""
        return steps.joinToString(" → ") + suffix
    }

    fun startOrUpdateService(
        context: Context,
        serverLabel: String,
        protocolTag: String,
        autoReconnect: Boolean,
        reconnectOnSwitch: Boolean,
        maxAttempts: Int,
        baseDelaySec: Int,
        isConnected: Boolean
    ) {
        val intent = Intent(context, TunnelWatchdogService::class.java).apply {
            action = ACTION_START_OR_UPDATE
            putExtra(EXTRA_SERVER_LABEL, serverLabel)
            putExtra(EXTRA_PROTOCOL_TAG, protocolTag)
            putExtra(EXTRA_AUTO_RECONNECT, autoReconnect)
            putExtra(EXTRA_RECONNECT_ON_SWITCH, reconnectOnSwitch)
            putExtra(EXTRA_MAX_ATTEMPTS, maxAttempts)
            putExtra(EXTRA_BASE_DELAY_SEC, baseDelaySec)
            putExtra(EXTRA_IS_CONNECTED, isConnected)
        }
        dispatchServiceIntent(context, intent, startForeground = true)
    }

    fun notifyTunnelConnected(context: Context, serverLabel: String, protocolTag: String) {
        val intent = Intent(context, TunnelWatchdogService::class.java).apply {
            action = ACTION_TUNNEL_CONNECTED
            putExtra(EXTRA_SERVER_LABEL, serverLabel)
            putExtra(EXTRA_PROTOCOL_TAG, protocolTag)
        }
        dispatchServiceIntent(context, intent, startForeground = false)
    }

    fun triggerReconnectNow(context: Context) {
        val intent = Intent(context, TunnelWatchdogService::class.java).apply {
            action = ACTION_RECONNECT_NOW
        }
        dispatchServiceIntent(context, intent, startForeground = false)
    }

    fun simulateSignalDrop(context: Context) {
        val intent = Intent(context, TunnelWatchdogService::class.java).apply {
            action = ACTION_SIMULATE_DROP
        }
        dispatchServiceIntent(context, intent, startForeground = true)
    }

    fun simulateNetworkSwitch(context: Context) {
        val intent = Intent(context, TunnelWatchdogService::class.java).apply {
            action = ACTION_SIMULATE_SWITCH
        }
        dispatchServiceIntent(context, intent, startForeground = true)
    }

    fun stopService(context: Context) {
        try {
            val intent = Intent(context, TunnelWatchdogService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.stopService(intent)
        } catch (e: Exception) {
            Log.w(TAG, "stopService ignored: ${e.message}")
        }
        _runtimeState.update {
            it.copy(
                serviceRunning = false,
                isReconnecting = false,
                currentAttempt = 0,
                nextRetryInSec = 0,
                lastEventReason = "Standby"
            )
        }
    }

    private fun dispatchServiceIntent(context: Context, intent: Intent, startForeground: Boolean) {
        try {
            if (startForeground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            // Gracefully handle Android 12+ background FGS restrictions without crashing
            Log.w(TAG, "Foreground service dispatch fallback: ${e.message}")
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
