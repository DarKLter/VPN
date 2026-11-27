package com.example.service

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.KillSwitchRuntimeState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface KillSwitchCommandEvent {
    data object ReconnectRequested : KillSwitchCommandEvent
    data object UnlockAndDisconnectRequested : KillSwitchCommandEvent
    data object VpnConsentRevoked : KillSwitchCommandEvent
}

object KillSwitchBus {
    private const val TAG = "KillSwitchBus"

    const val ACTION_ENGAGE_LOCK = "com.example.service.KILLSWITCH_ENGAGE"
    const val ACTION_UPDATE_REASON = "com.example.service.KILLSWITCH_UPDATE_REASON"
    const val ACTION_RELEASE_LOCK = "com.example.service.KILLSWITCH_RELEASE"
    const val ACTION_NOTIF_RECONNECT = "com.example.service.KILLSWITCH_NOTIF_RECONNECT"
    const val ACTION_NOTIF_UNLOCK = "com.example.service.KILLSWITCH_NOTIF_UNLOCK"

    const val EXTRA_LOCK_REASON = "extra_lock_reason"

    private val _runtimeState = MutableStateFlow(KillSwitchRuntimeState())
    val runtimeState: StateFlow<KillSwitchRuntimeState> = _runtimeState.asStateFlow()

    private val _events = MutableSharedFlow<KillSwitchCommandEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<KillSwitchCommandEvent> = _events.asSharedFlow()

    internal fun updateRuntime(transform: (KillSwitchRuntimeState) -> KillSwitchRuntimeState) {
        _runtimeState.update(transform)
    }

    internal fun emitEvent(event: KillSwitchCommandEvent) {
        _events.tryEmit(event)
    }

    fun prepareVpnIntent(context: Context): Intent? {
        return try {
            VpnService.prepare(context)
        } catch (e: Exception) {
            Log.w(TAG, "VpnService.prepare failed: ${e.message}")
            null
        }
    }

    fun refreshPermissionState(context: Context): Boolean {
        val granted = try {
            VpnService.prepare(context) == null
        } catch (_: Exception) {
            false
        }
        _runtimeState.update { it.copy(vpnPermissionGranted = granted) }
        return granted
    }

    fun engageLock(context: Context, reason: String) {
        val granted = refreshPermissionState(context)
        _runtimeState.update {
            it.copy(
                isTrafficBlocked = true,
                vpnPermissionGranted = granted,
                lockReason = reason
            )
        }
        val intent = Intent(context, KillSwitchVpnService::class.java).apply {
            action = ACTION_ENGAGE_LOCK
            putExtra(EXTRA_LOCK_REASON, reason)
        }
        dispatchServiceIntent(context, intent, startForeground = true)
    }

    fun updateLockReason(context: Context, reason: String) {
        if (!_runtimeState.value.isTrafficBlocked) return
        _runtimeState.update { it.copy(lockReason = reason) }
        val intent = Intent(context, KillSwitchVpnService::class.java).apply {
            action = ACTION_UPDATE_REASON
            putExtra(EXTRA_LOCK_REASON, reason)
        }
        dispatchServiceIntent(context, intent, startForeground = false)
    }

    fun releaseLock(context: Context) {
        val wasLocked = _runtimeState.value.isTrafficBlocked
        _runtimeState.update {
            it.copy(
                isTrafficBlocked = false,
                enforcedViaVpnTun = false,
                lockReason = "Standby"
            )
        }
        if (!wasLocked) return
        val intent = Intent(context, KillSwitchVpnService::class.java).apply {
            action = ACTION_RELEASE_LOCK
        }
        try {
            context.startService(intent)
        } catch (_: Exception) {
            try {
                context.stopService(Intent(context, KillSwitchVpnService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    fun openSystemVpnSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_VPN_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open VPN settings: ${e.message}")
            false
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
            Log.w(TAG, "KillSwitch service dispatch fallback: ${e.message}")
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
