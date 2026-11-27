package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class TunnelWatchdogService : Service() {

    companion object {
        private const val TAG = "TunnelWatchdogService"
        private const val CHANNEL_ID = "omnitunnel_watchdog_channel"
        private const val NOTIFICATION_ID = 4108
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var callbackRegistered = false

    private var serverLabel: String = "Singapore SG-01"
    private var protocolTag: String = "SSH"
    private var autoReconnectEnabled: Boolean = true
    private var reconnectOnSwitchEnabled: Boolean = true
    private var maxReconnectAttempts: Int = 5
    private var baseDelaySec: Int = 2
    private var tunnelConnected: Boolean = false

    private var lastNetworkHandle: Long? = null
    private var lastTransport: String = "Wi-Fi"
    private var simulatedOfflineRemainingAttempts: Int = 0

    private var backoffJob: Job? = null
    private var wakeCountdownSignal: CompletableDeferred<Unit>? = null
    private var reconnectConfirmedSignal: CompletableDeferred<Boolean>? = null

    override fun onCreate() {
        super.onCreate()
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ensureNotificationChannel()
        registerConnectivityMonitor()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            TunnelWatchdogBus.ACTION_START_OR_UPDATE -> {
                serverLabel = intent.getStringExtra(TunnelWatchdogBus.EXTRA_SERVER_LABEL) ?: serverLabel
                protocolTag = intent.getStringExtra(TunnelWatchdogBus.EXTRA_PROTOCOL_TAG) ?: protocolTag
                autoReconnectEnabled = intent.getBooleanExtra(TunnelWatchdogBus.EXTRA_AUTO_RECONNECT, autoReconnectEnabled)
                reconnectOnSwitchEnabled = intent.getBooleanExtra(TunnelWatchdogBus.EXTRA_RECONNECT_ON_SWITCH, reconnectOnSwitchEnabled)
                maxReconnectAttempts = intent.getIntExtra(TunnelWatchdogBus.EXTRA_MAX_ATTEMPTS, maxReconnectAttempts)
                baseDelaySec = intent.getIntExtra(TunnelWatchdogBus.EXTRA_BASE_DELAY_SEC, baseDelaySec)
                tunnelConnected = intent.getBooleanExtra(TunnelWatchdogBus.EXTRA_IS_CONNECTED, tunnelConnected)

                val currentTransport = readCurrentTransport()
                lastTransport = currentTransport
                TunnelWatchdogBus.updateRuntime {
                    it.copy(
                        serviceRunning = true,
                        networkTransport = currentTransport,
                        isNetworkValidated = currentTransport != "Offline",
                        maxAttempts = maxReconnectAttempts,
                        lastEventReason = if (tunnelConnected) "Monitoring $currentTransport" else it.lastEventReason
                    )
                }
                promoteToForeground(
                    title = "OmniTunnel • ${if (tunnelConnected) "Connected" else "Starting"} ($protocolTag)",
                    body = "$serverLabel • $currentTransport • Watchdog ${if (autoReconnectEnabled) "ON" else "OFF"}"
                )
            }

            TunnelWatchdogBus.ACTION_TUNNEL_CONNECTED -> {
                serverLabel = intent.getStringExtra(TunnelWatchdogBus.EXTRA_SERVER_LABEL) ?: serverLabel
                protocolTag = intent.getStringExtra(TunnelWatchdogBus.EXTRA_PROTOCOL_TAG) ?: protocolTag
                val wasReconnecting = TunnelWatchdogBus.runtimeState.value.isReconnecting
                tunnelConnected = true
                simulatedOfflineRemainingAttempts = 0
                reconnectConfirmedSignal?.complete(true)
                backoffJob?.cancel()
                backoffJob = null

                val currentTransport = readCurrentTransport().let {
                    if (it == "Offline" && lastTransport != "Offline") lastTransport else it
                }
                TunnelWatchdogBus.updateRuntime {
                    it.copy(
                        serviceRunning = true,
                        networkTransport = currentTransport,
                        isNetworkValidated = true,
                        isReconnecting = false,
                        currentAttempt = 0,
                        nextRetryInSec = 0,
                        lastEventReason = if (wasReconnecting) "Tunnel restored on $currentTransport" else "Protected on $currentTransport",
                        successfulRecoveries = if (wasReconnecting) it.successfulRecoveries + 1 else it.successfulRecoveries
                    )
                }
                updateNotification(
                    title = "OmniTunnel • Connected ($protocolTag)",
                    body = "$serverLabel • $currentTransport • Auto-Reconnect ${if (autoReconnectEnabled) "Active" else "Off"}"
                )
            }

            TunnelWatchdogBus.ACTION_RECONNECT_NOW -> {
                simulatedOfflineRemainingAttempts = 0
                if (backoffJob?.isActive == true) {
                    wakeCountdownSignal?.complete(Unit)
                } else {
                    TunnelWatchdogBus.emitEvent(WatchdogEvent.ManualReconnectRequested)
                    TunnelWatchdogBus.updateRuntime {
                        it.copy(
                            isReconnecting = true,
                            currentAttempt = 1,
                            nextRetryInSec = 0,
                            lastEventReason = "Manual reconnect triggered"
                        )
                    }
                    updateNotification(
                        title = "OmniTunnel • Reconnecting ($protocolTag)",
                        body = "Restoring $serverLabel on $lastTransport..."
                    )
                }
            }

            TunnelWatchdogBus.ACTION_STOP_TUNNEL -> {
                backoffJob?.cancel()
                tunnelConnected = false
                TunnelWatchdogBus.emitEvent(WatchdogEvent.StopTunnelRequested)
                stopWatchdogAndSelf()
                return START_NOT_STICKY
            }

            TunnelWatchdogBus.ACTION_STOP_SERVICE -> {
                stopWatchdogAndSelf()
                return START_NOT_STICKY
            }

            TunnelWatchdogBus.ACTION_SIMULATE_DROP -> {
                promoteToForeground(
                    title = "OmniTunnel • Signal Drop Detected",
                    body = "Running exponential backoff recovery..."
                )
                tunnelConnected = true
                simulatedOfflineRemainingAttempts = 1
                handleSignalDrop(reason = "Simulated signal drop (carrier lost)", simulated = true)
            }

            TunnelWatchdogBus.ACTION_SIMULATE_SWITCH -> {
                promoteToForeground(
                    title = "OmniTunnel • Network Switch Detected",
                    body = "Handing off tunnel across transport..."
                )
                tunnelConnected = true
                val from = lastTransport.ifBlank { "Wi-Fi" }
                val to = if (from.contains("Wi-Fi", ignoreCase = true)) "Cellular (5G)" else "Wi-Fi"
                lastTransport = to
                handleNetworkSwitch(fromTransport = from, toTransport = to)
            }

            else -> {
                promoteToForeground(
                    title = "OmniTunnel • Watchdog Ready",
                    body = "$serverLabel • Monitoring connectivity"
                )
            }
        }
        return START_STICKY
    }

    private fun registerConnectivityMonitor() {
        val cm = connectivityManager ?: return
        if (callbackRegistered) return

        val initialNetwork = cm.activeNetwork
        lastNetworkHandle = initialNetwork?.networkHandle
        lastTransport = readCurrentTransport()
        TunnelWatchdogBus.updateRuntime {
            it.copy(
                networkTransport = lastTransport,
                isNetworkValidated = lastTransport != "Offline"
            )
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                serviceScope.launch {
                    val transport = describeNetwork(cm.getNetworkCapabilities(network))
                    val prevHandle = lastNetworkHandle
                    val prevTransport = lastTransport
                    lastNetworkHandle = network.networkHandle
                    lastTransport = transport

                    TunnelWatchdogBus.updateRuntime {
                        it.copy(
                            networkTransport = transport,
                            isNetworkValidated = true
                        )
                    }

                    if (backoffJob?.isActive == true) {
                        TunnelWatchdogBus.emitEvent(WatchdogEvent.NetworkRestoredEarly(transport))
                        simulatedOfflineRemainingAttempts = 0
                        wakeCountdownSignal?.complete(Unit)
                    } else if (
                        tunnelConnected &&
                        autoReconnectEnabled &&
                        reconnectOnSwitchEnabled &&
                        prevHandle != null &&
                        prevHandle != network.networkHandle &&
                        prevTransport != "Offline"
                    ) {
                        handleNetworkSwitch(prevTransport, transport)
                    }
                }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                serviceScope.launch {
                    val transport = describeNetwork(caps)
                    val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    val prevTransport = lastTransport
                    val prevHandle = lastNetworkHandle
                    lastTransport = transport
                    lastNetworkHandle = network.networkHandle

                    TunnelWatchdogBus.updateRuntime {
                        it.copy(
                            networkTransport = transport,
                            isNetworkValidated = validated
                        )
                    }

                    if (validated && backoffJob?.isActive == true) {
                        TunnelWatchdogBus.emitEvent(WatchdogEvent.NetworkRestoredEarly(transport))
                        simulatedOfflineRemainingAttempts = 0
                        wakeCountdownSignal?.complete(Unit)
                    } else if (
                        tunnelConnected &&
                        autoReconnectEnabled &&
                        reconnectOnSwitchEnabled &&
                        prevHandle != null &&
                        prevTransport != "Offline" &&
                        prevTransport != transport &&
                        transport != "Offline"
                    ) {
                        handleNetworkSwitch(prevTransport, transport)
                    }
                }
            }

            override fun onLost(network: Network) {
                serviceScope.launch {
                    val currentTransport = readCurrentTransport()
                    lastTransport = currentTransport
                    val isNowOffline = currentTransport == "Offline"
                    TunnelWatchdogBus.updateRuntime {
                        it.copy(
                            networkTransport = currentTransport,
                            isNetworkValidated = !isNowOffline
                        )
                    }
                    if (tunnelConnected && autoReconnectEnabled) {
                        if (isNowOffline) {
                            handleSignalDrop(reason = "OS network signal lost", simulated = false)
                        } else if (reconnectOnSwitchEnabled) {
                            handleNetworkSwitch("Previous Link", currentTransport)
                        }
                    }
                }
            }
        }

        try {
            cm.registerDefaultNetworkCallback(callback)
            networkCallback = callback
            callbackRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register NetworkCallback: ${e.message}")
        }
    }

    private fun handleNetworkSwitch(fromTransport: String, toTransport: String) {
        if (!autoReconnectEnabled || !reconnectOnSwitchEnabled) return
        backoffJob?.cancel()
        val reason = "Network switch ($fromTransport → $toTransport)"
        TunnelWatchdogBus.emitEvent(WatchdogEvent.NetworkSwitchDetected(fromTransport, toTransport))
        TunnelWatchdogBus.updateRuntime {
            it.copy(
                serviceRunning = true,
                networkTransport = toTransport,
                isNetworkValidated = true,
                isReconnecting = true,
                currentAttempt = 1,
                maxAttempts = maxReconnectAttempts,
                nextRetryInSec = 0,
                lastEventReason = reason
            )
        }
        updateNotification(
            title = "OmniTunnel • Switching Network",
            body = "$fromTransport → $toTransport • Re-handshaking $protocolTag..."
        )
        startBackoffRecovery(reason = reason, immediateFirstAttempt = true, simulated = false)
    }

    private fun handleSignalDrop(reason: String, simulated: Boolean) {
        if (!autoReconnectEnabled) {
            TunnelWatchdogBus.updateRuntime {
                it.copy(lastEventReason = "Drop detected (Auto-Reconnect OFF)")
            }
            return
        }
        if (backoffJob?.isActive == true) return

        val transportLabel = if (simulated) "Offline" else lastTransport
        TunnelWatchdogBus.emitEvent(WatchdogEvent.SignalDropDetected(reason, transportLabel))
        TunnelWatchdogBus.updateRuntime {
            it.copy(
                serviceRunning = true,
                networkTransport = transportLabel,
                isNetworkValidated = false,
                isReconnecting = true,
                currentAttempt = 1,
                maxAttempts = maxReconnectAttempts,
                nextRetryInSec = baseDelaySec,
                lastEventReason = reason
            )
        }
        startBackoffRecovery(reason = reason, immediateFirstAttempt = false, simulated = simulated)
    }

    private fun startBackoffRecovery(
        reason: String,
        immediateFirstAttempt: Boolean,
        simulated: Boolean
    ) {
        backoffJob?.cancel()
        backoffJob = serviceScope.launch {
            var attempt = 1
            while (isActive) {
                val limit = maxReconnectAttempts
                if (limit > 0 && attempt > limit) {
                    TunnelWatchdogBus.updateRuntime {
                        it.copy(
                            isReconnecting = false,
                            nextRetryInSec = 0,
                            lastEventReason = "Auto-reconnect exhausted after $limit attempts"
                        )
                    }
                    updateNotification(
                        title = "OmniTunnel • Reconnect Failed",
                        body = "Stopped after $limit retry attempts • Tap Reconnect to try again"
                    )
                    TunnelWatchdogBus.emitEvent(WatchdogEvent.RetriesExhausted(limit))
                    break
                }

                val limitLabel = if (limit <= 0) "∞" else "$limit"
                val waitSec = if (attempt == 1 && immediateFirstAttempt) {
                    0
                } else {
                    TunnelWatchdogBus.computeBackoffDelaySec(baseDelaySec, attempt)
                }

                if (waitSec > 0) {
                    val wake = CompletableDeferred<Unit>()
                    wakeCountdownSignal = wake
                    for (sec in waitSec downTo 1) {
                        if (!isActive || wake.isCompleted) break
                        TunnelWatchdogBus.updateRuntime {
                            it.copy(
                                isReconnecting = true,
                                currentAttempt = attempt,
                                maxAttempts = limit,
                                nextRetryInSec = sec,
                                lastEventReason = "$reason • Retry $attempt/$limitLabel in ${sec}s"
                            )
                        }
                        updateNotification(
                            title = "OmniTunnel • Reconnecting ($attempt/$limitLabel)",
                            body = "$reason • Next retry in ${sec}s"
                        )
                        val wokenEarly = withTimeoutOrNull(1000L) { wake.await() } != null
                        if (wokenEarly) break
                    }
                    wakeCountdownSignal = null
                }

                if (!isActive) break

                // Check whether simulated signal is still offline for this attempt
                if (simulated && simulatedOfflineRemainingAttempts > 0) {
                    simulatedOfflineRemainingAttempts--
                    TunnelWatchdogBus.updateRuntime {
                        it.copy(
                            isReconnecting = true,
                            currentAttempt = attempt,
                            maxAttempts = limit,
                            nextRetryInSec = 0,
                            lastEventReason = "Attempt $attempt/$limitLabel failed (No carrier) — backing off"
                        )
                    }
                    updateNotification(
                        title = "OmniTunnel • Attempt $attempt/$limitLabel Failed",
                        body = "Waiting for signal restoration..."
                    )
                    delay(700L)
                    // Simulate OS network returning before next attempt
                    if (simulatedOfflineRemainingAttempts == 0) {
                        val restored = readCurrentTransport().takeUnless { it == "Offline" } ?: "Wi-Fi"
                        lastTransport = restored
                        TunnelWatchdogBus.updateRuntime {
                            it.copy(
                                networkTransport = restored,
                                isNetworkValidated = true
                            )
                        }
                        TunnelWatchdogBus.emitEvent(WatchdogEvent.NetworkRestoredEarly(restored))
                    }
                    attempt++
                    continue
                }

                // Check live connectivity if not simulated
                if (!simulated && readCurrentTransport() == "Offline") {
                    TunnelWatchdogBus.updateRuntime {
                        it.copy(
                            isReconnecting = true,
                            currentAttempt = attempt,
                            maxAttempts = limit,
                            nextRetryInSec = 0,
                            lastEventReason = "Attempt $attempt/$limitLabel waiting for network"
                        )
                    }
                    attempt++
                    continue
                }

                // Dispatch reconnect attempt to VpnViewModel and wait for confirmation
                val confirmed = CompletableDeferred<Boolean>()
                reconnectConfirmedSignal = confirmed
                TunnelWatchdogBus.updateRuntime {
                    it.copy(
                        isReconnecting = true,
                        currentAttempt = attempt,
                        maxAttempts = limit,
                        nextRetryInSec = 0,
                        lastEventReason = "Re-handshaking $protocolTag (Attempt $attempt/$limitLabel)..."
                    )
                }
                updateNotification(
                    title = "OmniTunnel • Restoring Tunnel ($attempt/$limitLabel)",
                    body = "Re-handshaking $serverLabel via $protocolTag..."
                )
                TunnelWatchdogBus.emitEvent(
                    WatchdogEvent.ReconnectAttemptTriggered(
                        attempt = attempt,
                        maxAttempts = limit,
                        reason = reason
                    )
                )

                val ok = withTimeoutOrNull(4500L) { confirmed.await() } == true
                reconnectConfirmedSignal = null
                if (ok) {
                    break
                }
                attempt++
            }
        }
    }

    private fun readCurrentTransport(): String {
        val cm = connectivityManager ?: return "Wi-Fi"
        return try {
            val active = cm.activeNetwork ?: return "Offline"
            val caps = cm.getNetworkCapabilities(active) ?: return "Offline"
            describeNetwork(caps)
        } catch (_: Exception) {
            "Wi-Fi"
        }
    }

    private fun describeNetwork(caps: NetworkCapabilities?): String {
        if (caps == null) return "Offline"
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN Link"
            else -> "Online"
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.watchdog_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.watchdog_channel_desc)
                setShowBadge(false)
            }
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reconnectIntent = Intent(this, TunnelWatchdogService::class.java).apply {
            action = TunnelWatchdogBus.ACTION_RECONNECT_NOW
        }
        val reconnectPendingIntent = PendingIntent.getService(
            this,
            101,
            reconnectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TunnelWatchdogService::class.java).apply {
            action = TunnelWatchdogBus.ACTION_STOP_TUNNEL
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentPendingIntent)
            .addAction(0, getString(R.string.watchdog_action_reconnect), reconnectPendingIntent)
            .addAction(0, getString(R.string.watchdog_action_stop), stopPendingIntent)
            .build()
    }

    private fun promoteToForeground(title: String, body: String) {
        val notification = buildNotification(title, body)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "startForeground fallback: ${e.message}")
            updateNotification(title, body)
        }
    }

    private fun updateNotification(title: String, body: String) {
        try {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            mgr.notify(NOTIFICATION_ID, buildNotification(title, body))
        } catch (e: Exception) {
            Log.w(TAG, "Notification update skipped: ${e.message}")
        }
    }

    private fun stopWatchdogAndSelf() {
        backoffJob?.cancel()
        backoffJob = null
        TunnelWatchdogBus.updateRuntime {
            it.copy(
                serviceRunning = false,
                isReconnecting = false,
                currentAttempt = 0,
                nextRetryInSec = 0,
                lastEventReason = "Standby"
            )
        }
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        backoffJob?.cancel()
        if (callbackRegistered) {
            try {
                networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
            } catch (_: Exception) {
            }
            callbackRegistered = false
        }
        TunnelWatchdogBus.updateRuntime {
            it.copy(
                serviceRunning = false,
                isReconnecting = false,
                nextRetryInSec = 0
            )
        }
        serviceScope.cancel()
        super.onDestroy()
    }
}
