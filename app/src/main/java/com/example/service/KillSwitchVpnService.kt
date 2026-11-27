package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream

class KillSwitchVpnService : VpnService() {

    companion object {
        private const val TAG = "KillSwitchVpnService"
        private const val CHANNEL_ID = "omnitunnel_killswitch_channel"
        private const val NOTIFICATION_ID = 4199
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var drainJob: Job? = null
    private var currentReason: String = "Unexpected drop — All traffic blocked"

    override fun onCreate() {
        super.onCreate()
        ensureAlertChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            KillSwitchBus.ACTION_ENGAGE_LOCK -> {
                currentReason = intent.getStringExtra(KillSwitchBus.EXTRA_LOCK_REASON)
                    ?: "Unexpected drop — Blocking all internet traffic"
                engageBlackholeTun(currentReason)
            }

            KillSwitchBus.ACTION_UPDATE_REASON -> {
                currentReason = intent.getStringExtra(KillSwitchBus.EXTRA_LOCK_REASON) ?: currentReason
                val state = KillSwitchBus.runtimeState.value
                updateAlertNotification(
                    reason = currentReason,
                    packets = state.blockedPacketsCount,
                    tunActive = state.enforcedViaVpnTun
                )
            }

            KillSwitchBus.ACTION_NOTIF_RECONNECT -> {
                KillSwitchBus.emitEvent(KillSwitchCommandEvent.ReconnectRequested)
            }

            KillSwitchBus.ACTION_NOTIF_UNLOCK -> {
                releaseBlackholeAndStop()
                KillSwitchBus.emitEvent(KillSwitchCommandEvent.UnlockAndDisconnectRequested)
                return START_NOT_STICKY
            }

            KillSwitchBus.ACTION_RELEASE_LOCK -> {
                releaseBlackholeAndStop()
                return START_NOT_STICKY
            }

            else -> {
                if (tunInterface == null && !KillSwitchBus.runtimeState.value.isTrafficBlocked) {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
        return START_STICKY
    }

    private fun engageBlackholeTun(reason: String) {
        val hasVpnConsent = try {
            prepare(this) == null
        } catch (_: Exception) {
            false
        }

        promoteToForeground(
            reason = reason,
            packets = KillSwitchBus.runtimeState.value.blockedPacketsCount,
            tunActive = hasVpnConsent
        )

        if (!hasVpnConsent) {
            KillSwitchBus.updateRuntime {
                it.copy(
                    isTrafficBlocked = true,
                    vpnPermissionGranted = false,
                    enforcedViaVpnTun = false,
                    lockReason = "$reason (Grant VPN consent in Settings)"
                )
            }
            return
        }

        if (tunInterface != null) {
            KillSwitchBus.updateRuntime {
                it.copy(
                    isTrafficBlocked = true,
                    vpnPermissionGranted = true,
                    enforcedViaVpnTun = true,
                    lockReason = reason
                )
            }
            return
        }

        try {
            val builder = Builder()
                .setSession("OmniTunnel Kill Switch Lock")
                .setMtu(1280)
                .addAddress("10.255.255.1", 32)
                .addRoute("0.0.0.0", 0)
                .setBlocking(true)

            // Block IPv6 system-wide too (guard on devices without IPv6 stack)
            try {
                builder.addAddress("fd00:dead:beef::1", 128)
                builder.addRoute("::", 0)
            } catch (_: Exception) {
            }

            // Exempt OmniTunnel itself so our watchdog can detect carrier return & reconnect
            try {
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {
            }

            val fd = builder.establish()
            if (fd != null) {
                tunInterface = fd
                KillSwitchBus.updateRuntime {
                    it.copy(
                        isTrafficBlocked = true,
                        vpnPermissionGranted = true,
                        enforcedViaVpnTun = true,
                        blockedPacketsCount = 0L,
                        blockedBytesCount = 0L,
                        lockReason = reason
                    )
                }
                startBlackholeDrainLoop(fd)
                updateAlertNotification(reason = reason, packets = 0L, tunActive = true)
            } else {
                KillSwitchBus.updateRuntime {
                    it.copy(
                        isTrafficBlocked = true,
                        vpnPermissionGranted = false,
                        enforcedViaVpnTun = false,
                        lockReason = "$reason (VPN interface unavailable)"
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to establish Kill Switch blackhole TUN: ${e.message}")
            KillSwitchBus.updateRuntime {
                it.copy(
                    isTrafficBlocked = true,
                    enforcedViaVpnTun = false,
                    lockReason = "$reason (Fallback guard active)"
                )
            }
        }
    }

    private fun startBlackholeDrainLoop(fd: ParcelFileDescriptor) {
        drainJob?.cancel()
        drainJob = serviceScope.launch {
            val buffer = ByteArray(4096)
            var packets = 0L
            var bytes = 0L
            var lastUiPushMs = 0L
            try {
                FileInputStream(fd.fileDescriptor).use { input ->
                    while (isActive) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        // Intentionally discard packet (network-level blackhole drop)
                        packets++
                        bytes += read.toLong()
                        val now = System.currentTimeMillis()
                        if (now - lastUiPushMs >= 350L || packets <= 3L) {
                            lastUiPushMs = now
                            KillSwitchBus.updateRuntime {
                                it.copy(
                                    blockedPacketsCount = packets,
                                    blockedBytesCount = bytes
                                )
                            }
                            if (packets % 25L == 0L || packets == 1L) {
                                updateAlertNotification(currentReason, packets, tunActive = true)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Expected when tunInterface is closed cleanly on release
            }
        }
    }

    private fun releaseBlackholeAndStop() {
        drainJob?.cancel()
        drainJob = null
        try {
            tunInterface?.close()
        } catch (_: Exception) {
        }
        tunInterface = null

        KillSwitchBus.updateRuntime {
            it.copy(
                isTrafficBlocked = false,
                enforcedViaVpnTun = false,
                lockReason = "Standby"
            )
        }
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onRevoke() {
        drainJob?.cancel()
        try {
            tunInterface?.close()
        } catch (_: Exception) {
        }
        tunInterface = null
        KillSwitchBus.updateRuntime {
            it.copy(
                isTrafficBlocked = false,
                vpnPermissionGranted = false,
                enforcedViaVpnTun = false,
                lockReason = "VPN permission revoked by system"
            )
        }
        KillSwitchBus.emitEvent(KillSwitchCommandEvent.VpnConsentRevoked)
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        drainJob?.cancel()
        try {
            tunInterface?.close()
        } catch (_: Exception) {
        }
        tunInterface = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureAlertChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.killswitch_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.killswitch_channel_desc)
                enableLights(true)
                lightColor = Color.RED
            }
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildAlertNotification(reason: String, packets: Long, tunActive: Boolean): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            200,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reconnectIntent = Intent(this, KillSwitchVpnService::class.java).apply {
            action = KillSwitchBus.ACTION_NOTIF_RECONNECT
        }
        val reconnectPendingIntent = PendingIntent.getService(
            this,
            201,
            reconnectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val unlockIntent = Intent(this, KillSwitchVpnService::class.java).apply {
            action = KillSwitchBus.ACTION_NOTIF_UNLOCK
        }
        val unlockPendingIntent = PendingIntent.getService(
            this,
            202,
            unlockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val modeTag = if (tunActive) "Blackhole TUN • $packets pkts blocked" else "VPN Consent Needed"
        val bodyText = "$reason\n$modeTag"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(0xFFF43F5E.toInt())
            .setContentTitle("KILL SWITCH ACTIVE • Internet Blocked")
            .setContentText(reason)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(contentPendingIntent)
            .addAction(0, getString(R.string.watchdog_action_reconnect), reconnectPendingIntent)
            .addAction(0, getString(R.string.killswitch_action_unlock), unlockPendingIntent)
            .build()
    }

    private fun promoteToForeground(reason: String, packets: Long, tunActive: Boolean) {
        val notif = buildAlertNotification(reason, packets, tunActive)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
        } catch (e: Exception) {
            Log.w(TAG, "KillSwitch startForeground fallback: ${e.message}")
            updateAlertNotification(reason, packets, tunActive)
        }
    }

    private fun updateAlertNotification(reason: String, packets: Long, tunActive: Boolean) {
        try {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            mgr.notify(NOTIFICATION_ID, buildAlertNotification(reason, packets, tunActive))
        } catch (_: Exception) {
        }
    }
}
