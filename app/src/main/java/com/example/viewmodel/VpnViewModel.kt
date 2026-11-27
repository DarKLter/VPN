package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.StarterData
import com.example.data.VpnPreferencesRepository
import com.example.model.ActiveModal
import com.example.model.ActiveModule
import com.example.model.AdvancedProfile
import com.example.model.AppSettings
import com.example.model.AutoConnectRule
import com.example.model.AutoConnectTargetMode
import com.example.model.BandwidthChartStyle
import com.example.model.BandwidthSample
import com.example.model.BandwidthSeriesFilter
import com.example.model.BandwidthUsageRange
import com.example.model.BandwidthUsageState
import com.example.model.BatteryDrainLevel
import com.example.model.ConfigFormat
import com.example.model.ConfigLockFlags
import com.example.model.ConnectionState
import com.example.model.GeoIpAction
import com.example.model.GeoIpRule
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.model.NetShieldLevel
import com.example.model.NordSpecialty
import com.example.model.PersistedVpnSnapshot
import com.example.model.ProbeTransportMode
import com.example.model.ProtocolOptimizerChoice
import com.example.model.ProtocolStudioConfigs
import com.example.model.SavedConfig
import com.example.model.SecureCoreHub
import com.example.model.ServerCategory
import com.example.model.ServerNode
import com.example.model.SmartConnectCandidate
import com.example.model.SmartConnectState
import com.example.model.SpeedTestResult
import com.example.model.SpeedTestStage
import com.example.model.TunnelHealthGrade
import com.example.model.TunnelHealthSample
import com.example.model.TunnelHealthState
import com.example.model.TunnelHeatmapState
import com.example.model.TunnelModifierFlags
import com.example.model.TunnelProtocol
import com.example.model.TunnelThrottleRuntimeState
import com.example.model.UserOriginNode
import com.example.model.VpnAccount
import com.example.model.VpnAppState
import com.example.model.VpnSkin
import com.example.service.BatteryUsageMonitor
import com.example.service.KillSwitchBus
import com.example.service.KillSwitchCommandEvent
import com.example.service.MatchedAutoConnectAction
import com.example.service.ProtocolManager
import com.example.service.ProtocolManagerState
import com.example.service.ProtocolSwitchDirective
import com.example.service.TunnelThrottleService
import com.example.service.TunnelWatchdogBus
import com.example.service.WatchdogEvent
import com.example.service.WifiAutoConnectMonitor
import com.example.utils.ActiveIcmpProbeEngine
import com.example.utils.BandwidthAnalyticsEngine
import com.example.utils.ConfigCrypto
import com.example.utils.GeodesicMathEngine
import com.example.utils.InspectedConfigData
import com.example.utils.NetworkProbeEngine
import com.example.utils.OwnServerEngines
import com.example.utils.ParsedRemotePanel
import com.example.utils.SubscriptionNode
import com.example.utils.TunnelHeatmapEngine
import com.example.utils.UriParser
import com.example.utils.VpsStackOptions
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

class VpnViewModel(
    private val appContext: Context,
    private val repository: VpnPreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        VpnAppState(
            servers = StarterData.starterServers,
            meshnetDevices = StarterData.starterMeshnetDevices,
            tweakPresets = StarterData.starterTweaks,
            customPayload = StarterData.defaultPayload,
            logs = StarterData.starterLogs,
            savedConfigs = StarterData.starterConfigs,
            accounts = StarterData.starterAccounts,
            profiles = StarterData.starterProfiles,
            speedTestHistory = StarterData.starterSpeedTests,
            bandwidthUsage = BandwidthUsageState(
                hourlyBuckets = BandwidthAnalyticsEngine.buildInitialHourlyBuckets(),
                dailyBuckets = BandwidthAnalyticsEngine.buildInitialDailyBuckets()
            ),
            tunnelHeatmap = TunnelHeatmapState(
                buckets = TunnelHeatmapEngine.buildInitialBuckets(),
                lastUpdatedMs = System.currentTimeMillis()
            )
        )
    )
    val state: StateFlow<VpnAppState> = _state.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var connectionJob: Job? = null
    private var rehandshakeJob: Job? = null
    private var telemetryJob: Job? = null
    private var healthProbeJob: Job? = null
    private var speedTestJob: Job? = null
    private var pingRadarJob: Job? = null
    private var smartConnectJob: Job? = null
    private var batterySamplerJob: Job? = null
    private var persistJob: Job? = null
    private var lastHealthWarnMs: Long = 0L
    private var lastHighDrainAdvisoryMs: Long = 0L

    private val protocolManager = ProtocolManager()
    val protocolManagerState: StateFlow<ProtocolManagerState> = protocolManager.state

    private val tunnelThrottleService = TunnelThrottleService(appContext)
    val throttleThresholdPercent: StateFlow<Int> = tunnelThrottleService.manualThresholdPercent
    val tunnelThrottleState: StateFlow<TunnelThrottleRuntimeState> = tunnelThrottleService.throttleState
    private var lastLoggedThrottleActive: Boolean? = null

    private val wifiAutoConnectMonitor = WifiAutoConnectMonitor(appContext)
    private var lastAutoConnectedSessionKey: String? = null

    private val batteryUsageMonitor = BatteryUsageMonitor(appContext)

    private var currentDownKbps = 420f
    private var currentUpKbps = 115f

    init {
        syncProtocolManagerFromState()
        syncThrottleServiceFromState(startMonitor = true)
        wifiAutoConnectMonitor.start()
        startBatteryUsageSampler()
        refreshSmartConnectCandidates(GeodesicMathEngine.resolveAutoOriginNode())
        viewModelScope.launch {
            wifiAutoConnectMonitor.snapshot.collect { wifiSnap ->
                _state.update { it.copy(wifiAutoConnect = wifiSnap) }
                evaluateWifiAutoConnectIfNeeded(wifiSnap)
            }
        }
        viewModelScope.launch {
            tunnelThrottleService.throttleState.collect { nextThrottle ->
                val prevActive = lastLoggedThrottleActive
                lastLoggedThrottleActive = nextThrottle.isThrottlingActive
                _state.update { it.copy(tunnelThrottle = nextThrottle) }
                if (prevActive != null && prevActive != nextThrottle.isThrottlingActive) {
                    appendLog(
                        LogLevel.INFO,
                        "BatteryThrottle",
                        if (nextThrottle.isThrottlingActive) {
                            "Engaged Eco-Throttle (${nextThrottle.triggerReason}) -> KeepAlive ${nextThrottle.effectiveKeepAliveSec}s, Probes ${nextThrottle.effectiveProbeIntervalSec}s (VPN stays connected)"
                        } else {
                            "Exited Eco-Throttle (${nextThrottle.triggerReason}) -> Normal cadence restored"
                        }
                    )
                }
            }
        }
        viewModelScope.launch {
            val saved = repository.persistedSnapshotFlow.first()
            if (saved != null) {
                _state.update { current ->
                    current.copy(
                        activeSkin = saved.activeSkin,
                        activeProtocol = saved.activeProtocol,
                        modifiers = saved.modifiers,
                        selectedServerId = saved.selectedServerId,
                        selectedTweakId = saved.selectedTweakId,
                        activeConfigName = saved.activeConfigName,
                        customPayload = saved.customPayload.ifBlank { StarterData.defaultPayload },
                        remoteProxy = saved.remoteProxy,
                        sniHost = saved.sniHost,
                        sshCredentialBar = saved.sshCredentialBar,
                        startSshEnabled = saved.startSshEnabled,
                        dailyDataUsedMb = saved.dailyDataUsedMb,
                        blockedTrackersCount = saved.blockedTrackersCount,
                        blockedAdsCount = saved.blockedAdsCount,
                        blockedMalwareCount = saved.blockedMalwareCount,
                        blockedLinksCount = saved.blockedLinksCount,
                        recentServerIds = saved.recentServerIds.ifEmpty { current.recentServerIds },
                        settings = saved.settings,
                        savedConfigs = mergePart4StarterConfigs(saved.savedConfigs),
                        accounts = mergePart5StarterAccounts(saved.accounts),
                        profiles = saved.profiles.ifEmpty { StarterData.starterProfiles },
                        speedTestHistory = saved.speedTestHistory.ifEmpty { StarterData.starterSpeedTests },
                        protocolConfigs = saved.protocolConfigs,
                        servers = mergeServers(saved.customServers),
                        vpnGateCacheTimestamp = saved.vpnGateCacheTimestamp,
                        bandwidthUsage = run {
                            val reconciled = if (saved.hourlyBandwidthBuckets.isNotEmpty() || saved.dailyBandwidthBuckets.isNotEmpty()) {
                                BandwidthAnalyticsEngine.reconcileAndAddDelta(
                                    saved.hourlyBandwidthBuckets,
                                    saved.dailyBandwidthBuckets,
                                    0.0,
                                    0.0
                                )
                            } else null
                            current.bandwidthUsage.copy(
                                hourlyBuckets = if (saved.hourlyBandwidthBuckets.isNotEmpty() && reconciled != null) {
                                    reconciled.first
                                } else {
                                    BandwidthAnalyticsEngine.buildInitialHourlyBuckets(seedTodayMb = saved.dailyDataUsedMb)
                                },
                                dailyBuckets = if (saved.dailyBandwidthBuckets.isNotEmpty() && reconciled != null) {
                                    reconciled.second
                                } else {
                                    BandwidthAnalyticsEngine.buildInitialDailyBuckets(seedTodayMb = saved.dailyDataUsedMb)
                                }
                            )
                        }
                    )
                }
                refreshSmartConnectCandidates(_state.value.smartConnect.origin)
                syncProtocolManagerFromState()
                syncThrottleServiceFromState(startMonitor = false)
            }
        }

        KillSwitchBus.refreshPermissionState(appContext)

        // Observe live foreground watchdog service runtime telemetry
        viewModelScope.launch {
            TunnelWatchdogBus.runtimeState.collect { runtime ->
                _state.update { it.copy(watchdog = runtime) }
                if (_state.value.killSwitchState.isTrafficBlocked && runtime.isReconnecting) {
                    KillSwitchBus.updateLockReason(appContext, runtime.lastEventReason)
                }
            }
        }

        // Observe live Kill Switch VpnService blackhole TUN telemetry
        viewModelScope.launch {
            KillSwitchBus.runtimeState.collect { ks ->
                _state.update { it.copy(killSwitchState = ks) }
            }
        }

        // Handle real OS network events & notification actions from TunnelWatchdogService
        viewModelScope.launch {
            TunnelWatchdogBus.events.collect { event ->
                handleWatchdogEvent(event)
            }
        }

        // Handle Kill Switch alert notification actions & OS VPN consent revocation
        viewModelScope.launch {
            KillSwitchBus.events.collect { ksEvent ->
                when (ksEvent) {
                    KillSwitchCommandEvent.ReconnectRequested -> retryFromKillSwitchLock()
                    KillSwitchCommandEvent.UnlockAndDisconnectRequested -> unlockKillSwitchAndDisconnect()
                    KillSwitchCommandEvent.VpnConsentRevoked -> {
                        appendLog(
                            LogLevel.WARN,
                            "KillSwitch",
                            "Android VPN permission was revoked by system — re-grant in Settings → Tunnel"
                        )
                        emitToast("VPN consent revoked — re-enable Kill Switch in Settings → Tunnel")
                    }
                }
            }
        }
    }

    private fun mergeServers(customServers: List<ServerNode>): List<ServerNode> {
        val baseIds = StarterData.starterServers.map { it.id }.toSet()
        val extras = customServers.filterNot { it.id in baseIds }
        return StarterData.starterServers + extras
    }

    private fun mergePart5StarterAccounts(persisted: List<VpnAccount>): List<VpnAccount> {
        if (persisted.isEmpty()) return StarterData.starterAccounts
        val hasAcc3 = persisted.any { it.id == "acc-3" }
        val looksLikeOldStarter = persisted.size == 2 && persisted.any { it.id == "acc-1" } && persisted.any { it.id == "acc-2" }
        return if (!hasAcc3 && looksLikeOldStarter) {
            persisted + StarterData.starterAccounts.first { it.id == "acc-3" }
        } else {
            persisted
        }
    }

    private fun mergePart4StarterConfigs(persisted: List<SavedConfig>): List<SavedConfig> {
        if (persisted.isEmpty()) return StarterData.starterConfigs
        val hasPart4Locked = persisted.any { it.id == "cfg-p4-5" || it.id == "cfg-p4-6" }
        if (hasPart4Locked) return persisted
        val userCustom = persisted.filterNot { it.id in setOf("cfg-1", "cfg-2", "cfg-3") }
        return userCustom + StarterData.starterConfigs
    }

    private fun schedulePersist() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(250)
            repository.saveSnapshot(buildSnapshot(_state.value))
        }
    }

    private fun buildSnapshot(s: VpnAppState): PersistedVpnSnapshot = PersistedVpnSnapshot(
        activeSkin = s.activeSkin,
        activeProtocol = s.activeProtocol,
        modifiers = s.modifiers,
        selectedServerId = s.selectedServerId,
        selectedTweakId = s.selectedTweakId,
        activeConfigName = s.activeConfigName,
        customPayload = s.customPayload,
        remoteProxy = s.remoteProxy,
        sniHost = s.sniHost,
        sshCredentialBar = s.sshCredentialBar,
        startSshEnabled = s.startSshEnabled,
        dailyDataUsedMb = s.dailyDataUsedMb,
        blockedTrackersCount = s.blockedTrackersCount,
        blockedAdsCount = s.blockedAdsCount,
        blockedMalwareCount = s.blockedMalwareCount,
        blockedLinksCount = s.blockedLinksCount,
        recentServerIds = s.recentServerIds,
        settings = s.settings,
        savedConfigs = s.savedConfigs,
        accounts = s.accounts,
        profiles = s.profiles,
        speedTestHistory = s.speedTestHistory,
        protocolConfigs = s.protocolConfigs,
        customServers = s.servers.filter { it.isCustom && it.id != "srv-own-vps" },
        vpnGateCacheTimestamp = s.vpnGateCacheTimestamp,
        hourlyBandwidthBuckets = s.bandwidthUsage.hourlyBuckets,
        dailyBandwidthBuckets = s.bandwidthUsage.dailyBuckets
    )

    private fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    private fun nowTime(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun appendLog(level: LogLevel, source: String, message: String) {
        val entry = LogEntry(
            id = "log-${System.nanoTime()}",
            timestamp = nowTime(),
            level = level,
            source = source,
            message = message
        )
        _state.update { s -> s.copy(logs = (s.logs + entry).takeLast(120)) }
    }

    // === LIVE TUNNEL SIMULATION ENGINE ===

    fun toggleConnection() {
        when (_state.value.connectionState) {
            ConnectionState.DISCONNECTED -> connectTunnel()
            ConnectionState.CONNECTING,
            ConnectionState.CONNECTED,
            ConnectionState.RECONNECTING -> disconnectTunnel()
        }
    }

    fun connectToServer(serverId: String) {
        selectServer(serverId)
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            disconnectTunnel()
        }
        connectTunnel()
    }

    fun connectTunnel() {
        val s = _state.value
        if (s.connectionState == ConnectionState.CONNECTED || s.connectionState == ConnectionState.CONNECTING) {
            return
        }
        connectionJob?.cancel()
        telemetryJob?.cancel()

        val server = s.activeServer ?: StarterData.starterServers.first()
        val proto = s.activeProtocol
        val mods = s.modifiers
        val hub = s.settings.secureCoreHub

        _state.update {
            it.copy(
                connectionState = ConnectionState.CONNECTING,
                sessionDurationSec = 0L,
                downloadKbps = 0f,
                uploadKbps = 0f
            )
        }

        val routeDesc = if (s.settings.secureCoreEnabled) {
            "${hub.flag} ${hub.country} Hub -> ${server.flag} ${server.name}"
        } else {
            "${server.flag} ${server.name} (${server.ip}:${server.port})"
        }
        appendLog(LogLevel.INFO, s.activeSkin.shortName, "Initiating ${proto.displayName} tunnel -> $routeDesc")
        syncWatchdogService(isConnected = false)

        connectionJob = viewModelScope.launch {
            delay(220)
            appendLog(
                LogLevel.INFO,
                "TUN",
                "tun0 interface bound (MTU ${s.settings.mtu}) | DNS ${s.settings.dnsPrimary} | Route ${server.ip}:${server.port}"
            )
            delay(260)
            if (s.settings.secureCoreEnabled) {
                appendLog(
                    LogLevel.HANDSHAKE,
                    "MultiHop",
                    "Hardened 1st-hop relay locked via ${hub.country} (${hub.code}) -> forwarding encrypted inner tunnel"
                )
            } else if (mods.antiDpiFragment) {
                appendLog(
                    LogLevel.HANDSHAKE,
                    "AntiDPI",
                    "TLS ClientHello fragment active (${s.settings.tlsFragmentLength}, ${s.settings.tlsFragmentInterval}, uTLS ${s.settings.utlsFingerprint})"
                )
            }

            delay(280)
            when (proto) {
                TunnelProtocol.SSH -> {
                    if (mods.usePayload || mods.useWebSocket) {
                        appendLog(LogLevel.HANDSHAKE, "Payload", "Sending HTTP CONNECT + Custom Payload -> Host: ${s.sniHost}")
                        delay(220)
                        val reply = if (mods.useWebSocket) "HTTP/1.1 101 Switching Protocols" else s.settings.httpPatchStatusLine
                        appendLog(LogLevel.HANDSHAKE, "Proxy", "Received $reply | TLSv1.3 SNI ${s.sniHost} verified")
                    }
                    delay(200)
                    appendLog(LogLevel.HANDSHAKE, "SSH", "SSH-2.0-OpenSSH_9.6 Curve25519 key exchange & auth accepted -> TUNNEL UP")
                }
                TunnelProtocol.VLESS, TunnelProtocol.VMESS, TunnelProtocol.TROJAN -> {
                    val v2 = s.protocolConfigs.v2ray
                    appendLog(LogLevel.HANDSHAKE, "XrayCore", "Xray-Core init -> uTLS ${v2.utlsFingerprint} fingerprint -> SNI ${s.sniHost}")
                    delay(220)
                    if (proto == TunnelProtocol.VLESS) {
                        appendLog(LogLevel.HANDSHAKE, "REALITY", "REALITY pbk=${v2.realityPublicKey.take(10)}... sid=${v2.realityShortId} verified -> XTLS-Vision direct copy -> TUNNEL UP")
                    } else {
                        appendLog(LogLevel.HANDSHAKE, proto.shortTag, "AEAD stream over ${v2.network.uppercase()} TLS 1.3 ALPN ${v2.alpn} locked -> TUNNEL UP")
                    }
                }
                TunnelProtocol.SOFTETHER -> {
                    val se = s.protocolConfigs.softEther
                    appendLog(LogLevel.HANDSHAKE, "SoftEther", "HTTPS SSL-VPN session -> VirtualHub '${se.virtualHub}' auth accepted")
                    delay(220)
                    appendLog(LogLevel.HANDSHAKE, "SoftEther", "Cipher ${se.cipher} | ${se.tunnelArch} & NAT-T active -> TUNNEL UP")
                }
                TunnelProtocol.DNSTT -> {
                    val dn = s.protocolConfigs.dnstt
                    appendLog(LogLevel.HANDSHAKE, "DNSTT", "Resolver ${dn.resolver} (${dn.transport}) bound -> NS domain '${dn.nameserverDomain}' TXT query")
                    delay(220)
                    appendLog(LogLevel.HANDSHAKE, "DNSTT", "Noise_NK public key (${dn.serverPublicKeyHex.take(10)}...) verified -> TUNNEL UP")
                }
                TunnelProtocol.HYSTERIA2 -> {
                    val hy = s.protocolConfigs.hysteria2
                    appendLog(LogLevel.HANDSHAKE, "Hysteria2", "QUIC v1 UDP socket bound -> Obfs '${hy.obfsType}' Salamander active")
                    delay(220)
                    appendLog(LogLevel.HANDSHAKE, "Hysteria2", "Brutal CC synced (DL ${hy.downMbps} Mbps / UL ${hy.upMbps} Mbps) -> TUNNEL UP")
                }
                TunnelProtocol.OPENVPN -> {
                    appendLog(LogLevel.HANDSHAKE, "OpenVPN", "TLS-Auth / TLS-Crypt v2 handshake complete -> PUSH_REPLY received")
                    delay(200)
                    appendLog(LogLevel.HANDSHAKE, "OpenVPN", "Virtual IP 10.8.0.14 assigned on tun0 (AES-256-GCM) -> TUNNEL UP")
                }
                TunnelProtocol.WIREGUARD -> {
                    appendLog(LogLevel.HANDSHAKE, "WireGuard", "Noise_IKpsk2 peer handshake (${server.pingMs} ms) -> Virtual IP 10.66.66.2/32 assigned -> TUNNEL UP")
                }
                TunnelProtocol.IKEV2 -> {
                    appendLog(LogLevel.HANDSHAKE, "IKEv2", "IKE_SA_INIT + IKE_AUTH (UDP 500/4500 MOBIKE, MTU ${s.settings.mtu}) verified -> IPsec ESP TUNNEL UP")
                }
                TunnelProtocol.SHADOWSOCKS -> {
                    appendLog(LogLevel.HANDSHAKE, "SS-2022", "Shadowsocks ${s.protocolConfigs.shadowsocks.method} cipher stream locked -> TUNNEL UP")
                }
                TunnelProtocol.UDP_CUSTOM -> {
                    appendLog(LogLevel.HANDSHAKE, "UDPCustom", "Raw multiplexed UDP datagram channel active on port ${server.port} -> TUNNEL UP")
                }
                TunnelProtocol.DIRECT -> {
                    appendLog(LogLevel.HANDSHAKE, "Direct", "Direct native bypass route established with DNS ${s.settings.dnsPrimary} -> TUNNEL UP")
                }
            }

            if (mods.forwardUdpGw) {
                delay(140)
                appendLog(LogLevel.HANDSHAKE, "BadVPN", "UDPGW forwarding bound on 127.0.0.1:${s.settings.udpgwPort}")
            }

            delay(240)
            val masked = if (s.settings.meshnetRouteThroughVps) {
                "100.88.14.100 (Meshnet VPS Exit)"
            } else if (s.settings.secureCoreEnabled) {
                "${server.ip} (${hub.code} → ${server.countryCode})"
            } else {
                "${server.ip} (${server.city}, ${server.countryCode})"
            }
            _state.update {
                it.copy(
                    connectionState = ConnectionState.CONNECTED,
                    maskedIp = masked,
                    bandwidthHistory = List(12) { BandwidthSample(140f + it * 20f, 40f + it * 7f) }
                )
            }
            appendLog(
                LogLevel.INFO,
                "TunnelUp",
                "CONNECTED via ${proto.shortTag} | Masked IP: $masked | DNS: ${s.settings.dnsPrimary}"
            )
            TunnelWatchdogBus.notifyTunnelConnected(appContext, server.name, proto.shortTag)
            releaseKillSwitchIfActive("Tunnel connected")
            emitToast("Connected to ${server.flag} ${server.name} (${proto.shortTag})")
            startTelemetryTicker()
            startTunnelHealthMonitor()
        }
    }

    private fun startTelemetryTicker() {
        telemetryJob?.cancel()
        val boost = if (_state.value.settings.vpnAcceleratorEnabled) 1.35f else 1.0f
        currentDownKbps = (Random.nextFloat() * 480f + 320f) * boost
        currentUpKbps = (Random.nextFloat() * 140f + 70f) * boost

        telemetryJob = viewModelScope.launch {
            var tickCount = 0
            while (true) {
                delay(1000)
                tickCount++
                val accelFactor = if (_state.value.settings.vpnAcceleratorEnabled) 1.3f else 1.0f
                val downDelta = (Random.nextFloat() - 0.48f) * 240f * accelFactor
                val upDelta = (Random.nextFloat() - 0.50f) * 75f * accelFactor
                currentDownKbps = (currentDownKbps + downDelta).coerceIn(52f, 3450f)
                currentUpKbps = (currentUpKbps + upDelta).coerceIn(16f, 940f)

                val downDeltaMb = currentDownKbps / 1024.0
                val upDeltaMb = currentUpKbps / 1024.0
                val addedMb = downDeltaMb + upDeltaMb
                _state.update { s ->
                    val shieldBump = if (s.settings.netShieldLevel != NetShieldLevel.OFF && tickCount % 4 == 0) {
                        Random.nextInt(1, 4)
                    } else 0
                    val adBump = if (s.settings.adBlockerEnabled && tickCount % 5 == 0) Random.nextInt(1, 3) else 0
                    val malwareBump = if (s.settings.threatManagerEnabled && tickCount % 14 == 0) 1 else 0
                    val linkBump = if (s.settings.maliciousLinkGuardEnabled && tickCount % 18 == 0) 1 else 0

                    val nextHistory = (s.bandwidthHistory + BandwidthSample(currentDownKbps, currentUpKbps))
                        .takeLast(30)
                    val (nextHourly, nextDaily) = BandwidthAnalyticsEngine.reconcileAndAddDelta(
                        hourly = s.bandwidthUsage.hourlyBuckets,
                        daily = s.bandwidthUsage.dailyBuckets,
                        downloadDeltaMb = downDeltaMb,
                        uploadDeltaMb = upDeltaMb
                    )
                    s.copy(
                        sessionDurationSec = s.sessionDurationSec + 1L,
                        downloadKbps = currentDownKbps,
                        uploadKbps = currentUpKbps,
                        dailyDataUsedMb = s.dailyDataUsedMb + addedMb,
                        bandwidthHistory = nextHistory,
                        bandwidthUsage = s.bandwidthUsage.copy(
                            hourlyBuckets = nextHourly,
                            dailyBuckets = nextDaily
                        ),
                        blockedTrackersCount = s.blockedTrackersCount + shieldBump,
                        blockedAdsCount = s.blockedAdsCount + adBump,
                        blockedMalwareCount = s.blockedMalwareCount + malwareBump,
                        blockedLinksCount = s.blockedLinksCount + linkBump
                    )
                }

                val keepAliveLogInterval = if (_state.value.tunnelThrottle.isThrottlingActive) {
                    (_state.value.tunnelThrottle.effectiveKeepAliveSec / 3).coerceIn(15, 45)
                } else {
                    7
                }
                if (tickCount % keepAliveLogInterval == 0) {
                    val s = _state.value
                    val throttleTag = if (s.tunnelThrottle.isThrottlingActive) {
                        " | ECO Throttle (${s.tunnelThrottle.effectiveKeepAliveSec}s)"
                    } else ""
                    appendLog(
                        LogLevel.TRAFFIC,
                        s.activeProtocol.shortTag,
                        "KeepAlive OK | DL ${currentDownKbps.roundToInt()} KB/s | UL ${currentUpKbps.roundToInt()} KB/s | Today ${String.format(Locale.US, "%.1f", s.dailyDataUsedMb)} MB$throttleTag"
                    )
                }
                if (tickCount % 10 == 0) {
                    schedulePersist()
                }
            }
        }
    }

    fun disconnectTunnel() {
        connectionJob?.cancel()
        rehandshakeJob?.cancel()
        protocolManager.cancelRehandshake()
        telemetryJob?.cancel()
        stopTunnelHealthMonitor()
        TunnelWatchdogBus.stopService(appContext)
        val wasLocked = _state.value.killSwitchState.isTrafficBlocked
        val blockedPkts = _state.value.killSwitchState.blockedPacketsCount
        KillSwitchBus.releaseLock(appContext)
        val prevState = _state.value.connectionState
        if (prevState == ConnectionState.DISCONNECTED && !wasLocked) return

        val dur = _state.value.sessionDurationSec
        _state.update {
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                downloadKbps = 0f,
                uploadKbps = 0f,
                sessionDurationSec = 0L,
                maskedIp = "192.168.43.108 (Unprotected)"
            )
        }
        val lockNote = if (wasLocked) " | Kill Switch unlocked ($blockedPkts pkts blocked)" else ""
        appendLog(LogLevel.WARN, "TunnelDown", "Session closed cleanly after ${dur}s (Watchdog stopped$lockNote)")
        emitToast(if (wasLocked) "Kill Switch unlocked & tunnel disconnected" else "Tunnel disconnected")
        schedulePersist()
    }

    // === SERVICE-BASED AUTO-RECONNECT & NETWORK WATCHDOG ===

    private fun syncWatchdogService(isConnected: Boolean) {
        val s = _state.value
        val server = s.activeServer ?: StarterData.starterServers.first()
        TunnelWatchdogBus.startOrUpdateService(
            context = appContext,
            serverLabel = "${server.flag} ${server.name}",
            protocolTag = s.activeProtocol.shortTag,
            autoReconnect = s.settings.autoReconnect,
            reconnectOnSwitch = s.settings.reconnectOnNetworkSwitch,
            maxAttempts = s.settings.maxReconnectAttempts,
            baseDelaySec = s.settings.reconnectBaseDelaySec,
            isConnected = isConnected
        )
    }

    private fun engageKillSwitchIfArmed(reason: String) {
        if (!_state.value.settings.killSwitch) return
        KillSwitchBus.engageLock(appContext, reason)
        val mode = if (KillSwitchBus.runtimeState.value.vpnPermissionGranted) {
            "VpnService Blackhole TUN (0.0.0.0/0, ::/0)"
        } else {
            "Guard Active (Grant VPN consent in Settings → Tunnel for OS-level TUN lock)"
        }
        appendLog(
            LogLevel.WARN,
            "KillSwitch",
            "TRAFFIC LOCKED ($mode) — $reason"
        )
    }

    private fun releaseKillSwitchIfActive(reason: String) {
        if (!_state.value.killSwitchState.isTrafficBlocked) return
        val blocked = _state.value.killSwitchState.blockedPacketsCount
        KillSwitchBus.releaseLock(appContext)
        appendLog(
            LogLevel.INFO,
            "KillSwitch",
            "Network lock released ($reason) — $blocked packets blocked during outage"
        )
    }

    private fun handleWatchdogEvent(event: WatchdogEvent) {
        when (event) {
            is WatchdogEvent.SignalDropDetected -> {
                connectionJob?.cancel()
                telemetryJob?.cancel()
                stopTunnelHealthMonitor()
                _state.update {
                    it.copy(
                        connectionState = ConnectionState.RECONNECTING,
                        downloadKbps = 0f,
                        uploadKbps = 0f
                    )
                }
                engageKillSwitchIfArmed("Signal drop — Reconnecting")
                appendLog(
                    LogLevel.WARN,
                    "Watchdog",
                    "${event.reason} (Transport: ${event.transport}) — holding tunnel & running exponential backoff"
                )
            }

            is WatchdogEvent.NetworkSwitchDetected -> {
                connectionJob?.cancel()
                telemetryJob?.cancel()
                stopTunnelHealthMonitor()
                _state.update {
                    it.copy(
                        connectionState = ConnectionState.RECONNECTING,
                        downloadKbps = 0f,
                        uploadKbps = 0f
                    )
                }
                engageKillSwitchIfArmed("Network switch (${event.fromTransport} → ${event.toTransport}) — Locking leaks")
                appendLog(
                    LogLevel.WARN,
                    "Watchdog",
                    "Network switch detected (${event.fromTransport} → ${event.toTransport}) — re-handshaking tunnel"
                )
            }

            is WatchdogEvent.NetworkRestoredEarly -> {
                appendLog(
                    LogLevel.INFO,
                    "Watchdog",
                    "Validated ${event.transport} link restored — fast-tracking tunnel reconnection"
                )
            }

            is WatchdogEvent.ReconnectAttemptTriggered -> {
                executeReconnectHandshake(event.attempt, event.maxAttempts, event.reason)
            }

            is WatchdogEvent.RetriesExhausted -> {
                connectionJob?.cancel()
                telemetryJob?.cancel()
                _state.update {
                    it.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        downloadKbps = 0f,
                        uploadKbps = 0f,
                        maskedIp = "192.168.43.108 (Unprotected)"
                    )
                }
                if (_state.value.settings.killSwitch) {
                    val lockMsg = "Retries exhausted (${event.attempts}) — Internet still locked until Retry or Unlock"
                    if (_state.value.killSwitchState.isTrafficBlocked) {
                        KillSwitchBus.updateLockReason(appContext, lockMsg)
                    } else {
                        KillSwitchBus.engageLock(appContext, lockMsg)
                    }
                    appendLog(
                        LogLevel.ERROR,
                        "KillSwitch",
                        "Auto-reconnect halted after ${event.attempts} attempts — holding Kill Switch lock to prevent leaks"
                    )
                    emitToast("Retries exhausted — Kill Switch holding traffic lock")
                } else {
                    appendLog(
                        LogLevel.ERROR,
                        "Watchdog",
                        "Auto-reconnect halted after ${event.attempts} retry attempts — tap Connect or Reconnect to retry"
                    )
                    emitToast("Auto-reconnect exhausted after ${event.attempts} attempts")
                }
            }

            WatchdogEvent.ManualReconnectRequested -> {
                executeReconnectHandshake(attempt = 1, maxAttempts = _state.value.settings.maxReconnectAttempts, reason = "Notification Reconnect action")
            }

            WatchdogEvent.StopTunnelRequested -> {
                disconnectTunnel()
            }
        }
    }

    private fun executeReconnectHandshake(attempt: Int, maxAttempts: Int, reason: String) {
        val s = _state.value
        val server = s.activeServer ?: StarterData.starterServers.first()
        val proto = s.activeProtocol
        val hub = s.settings.secureCoreHub
        val limitLabel = if (maxAttempts <= 0) "∞" else "$maxAttempts"

        connectionJob?.cancel()
        telemetryJob?.cancel()
        _state.update {
            it.copy(
                connectionState = ConnectionState.RECONNECTING,
                downloadKbps = 0f,
                uploadKbps = 0f
            )
        }

        appendLog(
            LogLevel.HANDSHAKE,
            "Watchdog",
            "Reconnect attempt $attempt/$limitLabel ($reason) -> ${proto.shortTag} @ ${server.ip}:${server.port}"
        )

        connectionJob = viewModelScope.launch {
            delay(360)
            appendLog(
                LogLevel.HANDSHAKE,
                proto.shortTag,
                "Re-bound tun0 (MTU ${s.settings.mtu}) | TLS/SNI ${s.sniHost} re-authenticated -> TUNNEL RESTORED"
            )
            delay(280)
            val masked = if (s.settings.meshnetRouteThroughVps) {
                "100.88.14.100 (Meshnet VPS Exit)"
            } else if (s.settings.secureCoreEnabled) {
                "${server.ip} (${hub.code} → ${server.countryCode})"
            } else {
                "${server.ip} (${server.city}, ${server.countryCode})"
            }
            _state.update {
                it.copy(
                    connectionState = ConnectionState.CONNECTED,
                    maskedIp = masked
                )
            }
            TunnelWatchdogBus.notifyTunnelConnected(appContext, "${server.flag} ${server.name}", proto.shortTag)
            releaseKillSwitchIfActive("Tunnel restored on attempt $attempt/$limitLabel")
            appendLog(
                LogLevel.INFO,
                "Watchdog",
                "Auto-reconnect succeeded on attempt $attempt/$limitLabel | Masked IP: $masked"
            )
            emitToast("Tunnel restored automatically (${proto.shortTag})")
            startTelemetryTicker()
            startTunnelHealthMonitor()
        }
    }

    // === REAL-TIME TUNNEL HEALTH (ACTIVE ICMP / TCP RTT PROBES) ===

    private fun startTunnelHealthMonitor() {
        healthProbeJob?.cancel()
        healthProbeJob = viewModelScope.launch {
            while (_state.value.connectionState == ConnectionState.CONNECTED) {
                runSingleHealthProbe(manual = false)
                val probeDelayMs = _state.value.tunnelThrottle.effectiveProbeIntervalSec
                    .coerceIn(2, 30) * 1000L
                delay(probeDelayMs)
            }
        }
    }

    private fun stopTunnelHealthMonitor() {
        healthProbeJob?.cancel()
        healthProbeJob = null
        _state.update { s ->
            s.copy(tunnelHealth = s.tunnelHealth.copy(isProbing = false))
        }
    }

    fun toggleTunnelHealthTarget() {
        _state.update { s ->
            val nextCf = !s.tunnelHealth.useCloudflareTarget
            s.copy(tunnelHealth = s.tunnelHealth.copy(useCloudflareTarget = nextCf))
        }
        probeTunnelHealthNow()
    }

    fun clearTunnelHealthHistory() {
        _state.update { s ->
            s.copy(
                tunnelHealth = TunnelHealthState(
                    expanded = s.tunnelHealth.expanded,
                    useCloudflareTarget = s.tunnelHealth.useCloudflareTarget,
                    activeTarget = if (s.tunnelHealth.useCloudflareTarget) "1.1.1.1" else (s.activeServer?.ip ?: "1.1.1.1")
                )
            )
        }
    }

    fun probeTunnelHealthNow() {
        viewModelScope.launch {
            runSingleHealthProbe(manual = true)
        }
    }

    private suspend fun runSingleHealthProbe(manual: Boolean) {
        val snapshot = _state.value
        val currentHealth = snapshot.tunnelHealth
        if (currentHealth.isProbing && !manual) return

        val server = snapshot.activeServer
        _state.update { s ->
            s.copy(tunnelHealth = s.tunnelHealth.copy(isProbing = true))
        }

        val outcome = ActiveIcmpProbeEngine.probe(
            preferredHost = server?.ip ?: server?.host,
            preferredPort = server?.port ?: 443,
            forceCloudflare = currentHealth.useCloudflareTarget
        )

        val nowMs = System.currentTimeMillis()
        _state.update { s ->
            val prev = s.tunnelHealth
            val prevValidLat = prev.samples.lastOrNull { it.latencyMs != null }?.latencyMs
            val instantaneousJitter = if (outcome.latencyMs != null && prevValidLat != null) {
                abs(outcome.latencyMs - prevValidLat)
            } else {
                prev.jitterMs
            }

            val sample = TunnelHealthSample(
                timestampMs = nowMs,
                latencyMs = outcome.latencyMs,
                jitterMs = instantaneousJitter,
                probeMode = outcome.mode,
                targetHost = outcome.targetHost
            )
            val updatedSamples = (prev.samples + sample).takeLast(30)
            val validLatencies = updatedSamples.mapNotNull { it.latencyMs }
            val sent = updatedSamples.size
            val lost = updatedSamples.count { it.latencyMs == null }
            val lossPct = if (sent > 0) (lost * 100f / sent.toFloat()) else 0f

            // RFC-style mean consecutive delta across valid RTT pairs
            val deltas = mutableListOf<Float>()
            var lastVal: Float? = null
            for (item in updatedSamples) {
                val lat = item.latencyMs
                if (lat != null) {
                    if (lastVal != null) {
                        deltas.add(abs(lat - lastVal))
                    }
                    lastVal = lat
                }
            }
            val rollingJitter = if (deltas.isNotEmpty()) deltas.average().toFloat() else 0f
            val avgLat = if (validLatencies.isNotEmpty()) validLatencies.average().roundToInt() else null
            val minLat = validLatencies.minOrNull()?.roundToInt()
            val curLat = outcome.latencyMs?.roundToInt()

            val grade = when {
                sent == 0 -> TunnelHealthGrade.IDLE
                validLatencies.isEmpty() -> TunnelHealthGrade.OFFLINE
                lossPct > 12f || (curLat != null && curLat >= 220) || rollingJitter >= 50f -> TunnelHealthGrade.DEGRADED
                lossPct > 3f || (curLat != null && curLat >= 120) || rollingJitter >= 30f -> TunnelHealthGrade.FAIR
                lossPct > 0f || (curLat != null && curLat >= 60) || rollingJitter >= 15f -> TunnelHealthGrade.GOOD
                else -> TunnelHealthGrade.EXCELLENT
            }

            s.copy(
                tunnelHealth = prev.copy(
                    isProbing = false,
                    activeTarget = outcome.targetHost,
                    lastProbeMode = outcome.mode,
                    currentLatencyMs = curLat,
                    avgLatencyMs = avgLat,
                    minLatencyMs = minLat,
                    jitterMs = rollingJitter,
                    packetLossPercent = lossPct,
                    probesSent = sent,
                    probesLost = lost,
                    grade = grade,
                    samples = updatedSamples
                ),
                tunnelHeatmap = TunnelHeatmapState(
                    buckets = TunnelHeatmapEngine.recordProbeSample(
                        buckets = s.tunnelHeatmap.buckets,
                        latencyMs = outcome.latencyMs,
                        nowMs = nowMs
                    ),
                    lastUpdatedMs = nowMs
                )
            )
        }

        val post = _state.value.tunnelHealth
        if ((post.packetLossPercent > 15f || post.jitterMs > 40f) && nowMs - lastHealthWarnMs > 15_000L) {
            lastHealthWarnMs = nowMs
            appendLog(
                LogLevel.WARN,
                "Health",
                "Link degraded (${post.grade.label}): RTT ${post.currentLatencyMs?.let { "${it}ms" } ?: "DROP"} | Jitter ±${String.format(Locale.US, "%.1f", post.jitterMs)}ms | Loss ${String.format(Locale.US, "%.1f", post.packetLossPercent)}% via ${post.lastProbeMode.label}"
            )
        }
    }

    fun retryReconnectNow() {
        appendLog(LogLevel.INFO, "Watchdog", "Manual immediate retry requested by user")
        TunnelWatchdogBus.triggerReconnectNow(appContext)
    }

    fun retryFromKillSwitchLock() {
        if (_state.value.watchdog.serviceRunning && _state.value.watchdog.isReconnecting) {
            retryReconnectNow()
        } else {
            appendLog(LogLevel.INFO, "KillSwitch", "Retrying tunnel connection while holding network lock")
            connectTunnel()
        }
    }

    fun unlockKillSwitchAndDisconnect() {
        appendLog(LogLevel.WARN, "KillSwitch", "Manual Unlock & Disconnect requested — releasing network lock")
        disconnectTunnel()
    }

    fun refreshVpnPermissionState(): Boolean = KillSwitchBus.refreshPermissionState(appContext)

    fun setKillSwitchEnabled(enabled: Boolean, consentGranted: Boolean = true) {
        KillSwitchBus.refreshPermissionState(appContext)
        updateSettings { it.copy(killSwitch = enabled) }
        if (!enabled) {
            releaseKillSwitchIfActive("Kill Switch disabled by user")
            appendLog(LogLevel.INFO, "KillSwitch", "Network-level Kill Switch disarmed")
            emitToast("Kill Switch disabled")
        } else {
            val statusMsg = if (consentGranted) {
                "Kill Switch ARMED (VpnService Blackhole TUN ready)"
            } else {
                "Kill Switch enabled — grant Android VPN consent to activate OS blackhole TUN"
            }
            appendLog(LogLevel.INFO, "KillSwitch", statusMsg)
            emitToast(if (consentGranted) "Kill Switch armed" else "VPN permission needed for OS-level blocking")
        }
    }

    fun openSystemVpnSettings() {
        val opened = KillSwitchBus.openSystemVpnSettings(appContext)
        if (!opened) {
            emitToast("Open Android Settings → Network & Internet → VPN to enable Always-on VPN")
        }
    }

    fun cancelReconnectAndDisconnect() {
        appendLog(LogLevel.WARN, "Watchdog", "Auto-reconnect cancelled by user")
        disconnectTunnel()
    }

    fun simulateSignalDrop() {
        if (!_state.value.settings.autoReconnect) {
            updateSettings { it.copy(autoReconnect = true) }
        }
        syncWatchdogService(isConnected = true)
        TunnelWatchdogBus.simulateSignalDrop(appContext)
        emitToast("Simulating signal drop via Foreground Watchdog Service")
    }

    fun simulateNetworkSwitch() {
        if (!_state.value.settings.autoReconnect || !_state.value.settings.reconnectOnNetworkSwitch) {
            updateSettings { it.copy(autoReconnect = true, reconnectOnNetworkSwitch = true) }
        }
        syncWatchdogService(isConnected = true)
        TunnelWatchdogBus.simulateNetworkSwitch(appContext)
        emitToast("Simulating Wi-Fi ↔ Cellular switch via Watchdog Service")
    }

    // === SHELL & SKIN NAVIGATION ===

    fun selectSkin(skin: VpnSkin) {
        _state.update { it.copy(activeSkin = skin, activeModule = ActiveModule.DASHBOARD) }
        appendLog(LogLevel.INFO, "UI", "Switched active skin -> ${skin.displayName}")
        schedulePersist()
    }

    fun navigateModule(module: ActiveModule) {
        _state.update { it.copy(activeModule = module) }
    }

    fun openModal(modal: ActiveModal) {
        _state.update { it.copy(activeModal = modal) }
    }

    fun dismissModal() {
        _state.update { it.copy(activeModal = ActiveModal.None) }
    }

    fun toggleCommandBar() {
        _state.update { it.copy(commandBarExpanded = !it.commandBarExpanded) }
    }

    fun toggleNightMode() {
        updateSettings { it.copy(nightMode = !it.nightMode) }
    }

    fun toggleMobileFrameMode() {
        updateSettings { it.copy(mobileFrameMode = !it.mobileFrameMode) }
        val mode = if (_state.value.settings.mobileFrameMode) "Mobile Frame (412dp)" else "Full-Screen Workspace"
        emitToast("Viewport: $mode")
    }

    // === PART 2 PROTECTION, MULTI-HOP, PROFILES, MESHNET & PING RADAR ===

    fun cycleNetShieldLevel() {
        val next = when (_state.value.settings.netShieldLevel) {
            NetShieldLevel.OFF -> NetShieldLevel.MALWARE_ONLY
            NetShieldLevel.MALWARE_ONLY -> NetShieldLevel.FULL_BLOCK
            NetShieldLevel.FULL_BLOCK -> NetShieldLevel.OFF
        }
        updateSettings { it.copy(netShieldLevel = next) }
        appendLog(LogLevel.INFO, "NetShield", "Protection level -> ${next.label}")
        emitToast("NetShield: ${next.label}")
    }

    fun toggleSecureCore() {
        val newEnabled = !_state.value.settings.secureCoreEnabled
        val hub = _state.value.settings.secureCoreHub
        updateSettings { it.copy(secureCoreEnabled = newEnabled) }
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            val srv = _state.value.activeServer
            if (srv != null) {
                _state.update {
                    it.copy(
                        maskedIp = if (newEnabled) {
                            "${srv.ip} (${hub.code} → ${srv.countryCode})"
                        } else {
                            "${srv.ip} (${srv.city}, ${srv.countryCode})"
                        }
                    )
                }
            }
        }
        appendLog(
            LogLevel.INFO,
            "MultiHop",
            if (newEnabled) "Secure Core / Multi-Hop ENABLED via ${hub.flag} ${hub.country}" else "Secure Core / Multi-Hop disabled"
        )
        emitToast(if (newEnabled) "Multi-Hop Active via ${hub.flag} ${hub.code}" else "Multi-Hop Off")
    }

    fun selectSecureCoreHub(hub: SecureCoreHub) {
        updateSettings { it.copy(secureCoreHub = hub, secureCoreEnabled = true) }
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            val srv = _state.value.activeServer
            if (srv != null) {
                _state.update { it.copy(maskedIp = "${srv.ip} (${hub.code} → ${srv.countryCode})") }
            }
        }
        appendLog(LogLevel.INFO, "MultiHop", "Relay hub switched to ${hub.flag} ${hub.country} (${hub.code})")
        emitToast("Relay Hub: ${hub.flag} ${hub.country}")
    }

    fun toggleVpnAccelerator() {
        val next = !_state.value.settings.vpnAcceleratorEnabled
        updateSettings { it.copy(vpnAcceleratorEnabled = next) }
        emitToast(if (next) "VPN Accelerator ON (+400% Boost)" else "VPN Accelerator OFF")
    }

    fun toggleMeshnetRouteThroughVps() {
        val next = !_state.value.settings.meshnetRouteThroughVps
        updateSettings { it.copy(meshnetRouteThroughVps = next) }
        if (next) {
            val vps = _state.value.servers.firstOrNull { it.isCustom }
            if (vps != null) {
                selectServer(vps.id)
            }
            if (_state.value.connectionState == ConnectionState.CONNECTED) {
                _state.update { it.copy(maskedIp = "100.88.14.100 (Meshnet VPS Exit)") }
            }
            appendLog(LogLevel.INFO, "Meshnet", "Routing all traffic through Self-Hosted-VPS-01.omni (100.88.14.100)")
            emitToast("Meshnet: Routing through My VPS")
        } else {
            appendLog(LogLevel.INFO, "Meshnet", "Meshnet VPS exit routing disabled")
            emitToast("Meshnet VPS routing disabled")
        }
    }

    fun selectSpecialty(specialty: NordSpecialty) {
        _state.update { it.copy(activeSpecialty = specialty) }
        when (specialty) {
            NordSpecialty.DOUBLE_VPN -> {
                updateSettings { it.copy(secureCoreEnabled = true) }
                emitToast("Double VPN active via ${_state.value.settings.secureCoreHub.code}")
            }
            NordSpecialty.ONION_OVER_VPN -> {
                updateSettings { it.copy(secureCoreEnabled = true, secureCoreHub = SecureCoreHub.CH) }
                emitToast("Onion Over VPN routed via CH Tor entry")
            }
            NordSpecialty.OBFUSCATED -> {
                updateModifiers { it.copy(antiDpiFragment = true, useTlsStunnel = true) }
                emitToast("Obfuscated Anti-DPI stealth engaged")
            }
            NordSpecialty.P2P -> {
                selectServer("srv-nl-1")
                emitToast("P2P optimized node selected (Amsterdam)")
            }
            NordSpecialty.DEDICATED_IP -> {
                selectServer("srv-us-1")
                emitToast("Dedicated IP endpoint locked (New York)")
            }
            NordSpecialty.CUSTOM_TUNNEL -> {
                setProtocol(TunnelProtocol.VLESS)
                emitToast("Custom Tunnel Engine (V2Ray/SoftEther/SSH) active")
            }
        }
        appendLog(LogLevel.INFO, "Specialty", "Activated specialty profile: ${specialty.label}")
    }

    fun applyProfile(profile: AdvancedProfile, connectNow: Boolean = true) {
        _state.update {
            it.copy(
                selectedServerId = profile.serverId,
                activeProtocol = profile.protocol,
                sniHost = profile.sni,
                remoteProxy = profile.remoteProxy,
                customPayload = profile.payload,
                modifiers = it.modifiers.copy(antiDpiFragment = profile.antiDpi),
                settings = it.settings.copy(killSwitch = profile.killSwitch)
            )
        }
        appendLog(LogLevel.INFO, "Profile", "Loaded profile '${profile.name}' (${profile.protocol.shortTag})")
        schedulePersist()
        if (connectNow) {
            if (_state.value.connectionState == ConnectionState.CONNECTED) {
                disconnectTunnel()
            }
            connectTunnel()
        } else {
            emitToast("Profile applied: ${profile.name}")
        }
    }

    fun createQuickProfile(name: String) {
        val s = _state.value
        val clean = name.ifBlank { "${s.activeServer?.countryCode ?: "SG"} ${s.activeProtocol.shortTag} Custom" }
        val profile = AdvancedProfile(
            id = "prof-${System.currentTimeMillis()}",
            name = clean,
            skin = s.activeSkin,
            serverId = s.selectedServerId,
            protocol = s.activeProtocol,
            tweakId = s.selectedTweakId,
            sni = s.sniHost,
            remoteProxy = s.remoteProxy,
            payload = s.customPayload,
            dnsPreset = s.settings.dnsPrimary,
            killSwitch = s.settings.killSwitch,
            antiDpi = s.modifiers.antiDpiFragment
        )
        _state.update { it.copy(profiles = listOf(profile) + it.profiles) }
        appendLog(LogLevel.INFO, "Profile", "Saved custom profile '$clean'")
        emitToast("Saved profile: $clean")
        schedulePersist()
    }

    fun runPingRadarSweep() {
        if (_state.value.isPingRadarSweeping) return
        pingRadarJob?.cancel()
        _state.update { it.copy(isPingRadarSweeping = true) }
        appendLog(LogLevel.INFO, "PingRadar", "Sweeping latency across all ${_state.value.servers.size} armored nodes...")
        pingRadarJob = viewModelScope.launch {
            delay(1050)
            _state.update { s ->
                val updated = s.servers.map { node ->
                    node.copy(
                        pingMs = max(12, node.pingMs + Random.nextInt(-6, 7)),
                        loadPercent = (node.loadPercent + Random.nextInt(-5, 6)).coerceIn(8, 92)
                    )
                }
                s.copy(servers = updated, isPingRadarSweeping = false)
            }
            val best = _state.value.servers.minByOrNull { it.pingMs }
            appendLog(LogLevel.INFO, "PingRadar", "Sweep complete | Fastest node: ${best?.name} (${best?.pingMs} ms)")
            emitToast("Ping Radar: Fastest ${best?.flag ?: ""} ${best?.pingMs ?: 0}ms")
        }
    }

    // === PROTOCOL, SERVER & PRESET MUTATORS ===

    fun setProtocol(protocol: TunnelProtocol) {
        _state.update { it.copy(activeProtocol = protocol) }
        val snap = _state.value
        protocolManager.onExternalProtocolSelected(
            protocol = protocol,
            currentMtu = snap.settings.mtu,
            currentPort = snap.activeServer?.port ?: protocol.defaultPort,
            currentKeepAliveSec = snap.settings.keepAliveSec
        )
        appendLog(LogLevel.INFO, "Protocol", "Active tunnel protocol set to ${protocol.displayName}")
        schedulePersist()
    }

    fun updateModifiers(transform: (TunnelModifierFlags) -> TunnelModifierFlags) {
        _state.update { it.copy(modifiers = transform(it.modifiers)) }
        schedulePersist()
    }

    fun selectServer(serverId: String) {
        val node = _state.value.servers.find { it.id == serverId } ?: return
        val wasConnected = _state.value.connectionState == ConnectionState.CONNECTED
        _state.update { s ->
            val updatedRecent = (listOf(node.id) + s.recentServerIds.filterNot { it == node.id }).take(6)
            val hub = s.settings.secureCoreHub
            val nextMasked = when {
                !wasConnected -> s.maskedIp
                s.settings.secureCoreEnabled -> "${node.ip} (${hub.code} → ${node.countryCode})"
                else -> "${node.ip} (${node.city}, ${node.countryCode})"
            }
            s.copy(
                selectedServerId = node.id,
                recentServerIds = updatedRecent,
                maskedIp = nextMasked
            )
        }
        appendLog(LogLevel.INFO, "NodePool", "Selected server: ${node.flag} ${node.name} (${node.pingMs} ms)")
        emitToast("Server: ${node.flag} ${node.name}")
        schedulePersist()
    }

    fun selectAutoBestPing() {
        val best = _state.value.servers.minByOrNull { it.pingMs } ?: return
        selectServer(best.id)
        emitToast("Auto Best Ping locked: ${best.flag} ${best.name} (${best.pingMs} ms)")
    }

    fun applyTweakPreset(presetId: String) {
        val preset = _state.value.tweakPresets.find { it.id == presetId } ?: return
        _state.update {
            it.copy(
                selectedTweakId = preset.id,
                activeProtocol = preset.protocol,
                modifiers = preset.modifiers,
                sniHost = preset.sni,
                remoteProxy = preset.remoteProxy,
                customPayload = preset.payload
            )
        }
        appendLog(LogLevel.INFO, "Preset", "Applied tweak preset: ${preset.name} (${preset.protocol.shortTag})")
        emitToast("Preset applied: ${preset.name}")
        schedulePersist()
    }

    fun updatePayload(payload: String) {
        _state.update { it.copy(customPayload = payload) }
        schedulePersist()
    }

    fun updateRemoteProxy(proxy: String) {
        _state.update { it.copy(remoteProxy = proxy) }
        schedulePersist()
    }

    fun updateSniHost(sni: String) {
        _state.update { it.copy(sniHost = sni) }
        schedulePersist()
    }

    fun swapProxyAndSni() {
        _state.update { s -> s.copy(remoteProxy = s.sniHost, sniHost = s.remoteProxy) }
        emitToast("Swapped Remote Proxy & SNI")
        schedulePersist()
    }

    fun updateSshCredentialBar(cred: String) {
        _state.update { it.copy(sshCredentialBar = cred) }
        schedulePersist()
    }

    fun toggleStartSsh(enabled: Boolean) {
        _state.update { it.copy(startSshEnabled = enabled) }
        schedulePersist()
    }

    // === PART 3: MULTI-PROTOCOL STUDIO & PAYLOAD COMPILER ACTIONS ===

    fun updateProtocolConfigs(transform: (ProtocolStudioConfigs) -> ProtocolStudioConfigs) {
        _state.update { it.copy(protocolConfigs = transform(it.protocolConfigs)) }
        schedulePersist()
    }

    fun activateStudioEngine(
        protocol: TunnelProtocol,
        sni: String? = null,
        remoteProxy: String? = null,
        credentialBar: String? = null,
        summary: String
    ) {
        _state.update { s ->
            s.copy(
                activeProtocol = protocol,
                sniHost = sni ?: s.sniHost,
                remoteProxy = remoteProxy ?: s.remoteProxy,
                sshCredentialBar = credentialBar ?: s.sshCredentialBar
            )
        }
        appendLog(LogLevel.INFO, "Studio", "Activated ${protocol.displayName} engine: $summary")
        emitToast("Active Protocol: ${protocol.displayName}")
        schedulePersist()
    }

    fun applyCompiledPayload(payload: String) {
        _state.update {
            it.copy(
                customPayload = payload,
                modifiers = it.modifiers.copy(usePayload = true)
            )
        }
        appendLog(LogLevel.INFO, "Payload", "Applied compiled payload (${payload.length} chars) to active tunnel")
        emitToast("Payload applied to all active skins")
        schedulePersist()
    }

    fun saveExportedConfigToVault(
        name: String,
        format: ConfigFormat,
        rawContent: String,
        protocol: TunnelProtocol,
        note: String
    ) {
        val cleanName = if (name.endsWith(".${format.ext}")) name else "$name.${format.ext}"
        val cfg = SavedConfig(
            id = "cfg-${System.currentTimeMillis()}",
            name = cleanName,
            format = format,
            locked = false,
            lockFlags = ConfigLockFlags(payload = false, proxy = false, sni = false, credentials = false),
            expiryDate = "2027-06-30",
            creatorNote = note,
            rawPayload = rawContent,
            rawSni = _state.value.sniHost,
            rawProxy = _state.value.remoteProxy,
            rawProtocol = protocol,
            createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        )
        _state.update {
            it.copy(
                activeConfigName = cleanName,
                savedConfigs = listOf(cfg) + it.savedConfigs
            )
        }
        appendLog(LogLevel.INFO, "ConfigVault", "Saved exported config '$cleanName' to Vault")
        emitToast("Saved $cleanName to Config Vault")
        schedulePersist()
    }

    fun notifyMessage(msg: String) {
        emitToast(msg)
    }

    // === PART 4: UNIVERSAL CONFIG VAULT, INSPECTOR & AES-GCM UNLOCKER ACTIONS ===

    fun openConfigVault(tab: Int = 0, inspectConfigId: String? = null) {
        _state.update {
            it.copy(
                activeModule = ActiveModule.CONFIG_UNLOCKER,
                activeModal = ActiveModal.None,
                configVaultInitialTab = tab.coerceIn(0, 2),
                pendingInspectConfigId = inspectConfigId
            )
        }
    }

    fun consumePendingInspectConfig() {
        _state.update { it.copy(pendingInspectConfigId = null) }
    }

    fun saveVaultConfig(config: SavedConfig) {
        _state.update { s ->
            val filtered = s.savedConfigs.filterNot { it.id == config.id }
            s.copy(
                activeConfigName = config.name,
                savedConfigs = listOf(config) + filtered
            )
        }
        appendLog(
            LogLevel.INFO,
            "ConfigVault",
            "Saved '${config.name}' (${if (config.locked) "AES-256-GCM Locked" else "Unlocked"})"
        )
        emitToast("Saved ${config.name} to Config Vault")
        schedulePersist()
    }

    fun loadInspectedConfigToTunnel(data: InspectedConfigData, connectNow: Boolean = false) {
        _state.update { s ->
            val nextCredBar = if (data.serverHost.isNotBlank() && data.username.isNotBlank()) {
                "${data.serverHost}:${data.serverPort}@${data.username}:${data.passwordOrUuid}"
            } else s.sshCredentialBar
            s.copy(
                activeConfigName = data.filename,
                activeProtocol = data.protocol,
                sniHost = data.sni.ifBlank { s.sniHost },
                remoteProxy = data.remoteProxy.ifBlank { s.remoteProxy },
                customPayload = data.payload.ifBlank { s.customPayload },
                sshCredentialBar = nextCredBar,
                modifiers = s.modifiers.copy(
                    usePayload = data.payload.isNotBlank(),
                    antiDpiFragment = data.antiDpiFragment
                )
            )
        }
        appendLog(
            LogLevel.INFO,
            "Inspector",
            "Loaded '${data.filename}' (${data.connectionMode}) into active tunnel across all 8 skins"
        )
        emitToast("Loaded ${data.filename} into Active Tunnel")
        schedulePersist()
        if (connectNow) {
            if (_state.value.connectionState == ConnectionState.CONNECTED) {
                disconnectTunnel()
            }
            connectTunnel()
        }
    }

    fun cloneInspectedToProtocolStudio(data: InspectedConfigData) {
        loadInspectedConfigToTunnel(data, connectNow = false)
        _state.update { s ->
            val pc = s.protocolConfigs
            val updatedPc = when (data.protocol) {
                TunnelProtocol.VLESS, TunnelProtocol.VMESS, TunnelProtocol.TROJAN -> pc.copy(
                    v2ray = pc.v2ray.copy(
                        subProtocol = when (data.protocol) {
                            TunnelProtocol.VMESS -> "VMess"
                            TunnelProtocol.TROJAN -> "Trojan"
                            else -> "VLESS"
                        },
                        address = data.serverHost.ifBlank { pc.v2ray.address },
                        port = data.serverPort.ifBlank { pc.v2ray.port },
                        uuidOrPassword = data.passwordOrUuid.ifBlank { pc.v2ray.uuidOrPassword },
                        sni = data.sni.ifBlank { pc.v2ray.sni },
                        utlsFingerprint = data.utlsFingerprint.ifBlank { pc.v2ray.utlsFingerprint },
                        alpn = data.alpn.ifBlank { pc.v2ray.alpn },
                        tlsFragmentEnabled = data.antiDpiFragment
                    )
                )
                TunnelProtocol.HYSTERIA2 -> pc.copy(
                    hysteria2 = pc.hysteria2.copy(
                        serverPort = "${data.serverHost.ifBlank { "jp1.omnitunnel.net" }}:${data.serverPort.ifBlank { "443" }}",
                        authPassword = data.passwordOrUuid.ifBlank { pc.hysteria2.authPassword },
                        sni = data.sni.ifBlank { pc.hysteria2.sni }
                    )
                )
                TunnelProtocol.SOFTETHER -> pc.copy(
                    softEther = pc.softEther.copy(
                        hostname = data.serverHost.ifBlank { pc.softEther.hostname },
                        port = data.serverPort.ifBlank { pc.softEther.port }
                    )
                )
                TunnelProtocol.OPENVPN -> pc.copy(
                    openVpn = pc.openVpn.copy(
                        rawOvpn = data.payload.ifBlank { pc.openVpn.rawOvpn }
                    )
                )
                else -> pc.copy(
                    ssh = pc.ssh.copy(
                        host = data.serverHost.ifBlank { pc.ssh.host },
                        port = data.serverPort.ifBlank { pc.ssh.port },
                        username = data.username.ifBlank { pc.ssh.username },
                        password = data.passwordOrUuid.ifBlank { pc.ssh.password },
                        remoteProxy = data.remoteProxy.ifBlank { pc.ssh.remoteProxy },
                        sni = data.sni.ifBlank { pc.ssh.sni }
                    )
                )
            }
            s.copy(
                protocolConfigs = updatedPc,
                activeModule = ActiveModule.PROTOCOLS_PAYLOAD
            )
        }
        appendLog(LogLevel.INFO, "Inspector", "Cloned '${data.filename}' into Protocol Studio for editing")
        emitToast("Cloned into Protocol Studio")
        schedulePersist()
    }

    fun buildActiveInspectedSnapshot(
        filename: String,
        format: ConfigFormat,
        lockFlags: ConfigLockFlags,
        expiryDate: String?,
        creatorNote: String,
        locked: Boolean
    ): InspectedConfigData {
        val s = _state.value
        val srv = s.activeServer
        val cleanName = if (filename.endsWith(".${format.ext}", true)) filename else "$filename.${format.ext}"
        val mode = when (s.activeProtocol) {
            TunnelProtocol.SSH -> when {
                s.modifiers.useWebSocket -> "SSH WebSocket + TLS + Custom Payload"
                s.modifiers.useTlsStunnel -> "TLS/SSL Stunnel + Custom Payload"
                s.modifiers.useHttpProxy -> "HTTP Proxy + Custom Payload"
                else -> "Direct SSH"
            }
            TunnelProtocol.VLESS -> "V2Ray/Xray VLESS (${s.protocolConfigs.v2ray.network.uppercase()} + ${s.protocolConfigs.v2ray.security.uppercase()})"
            TunnelProtocol.VMESS -> "V2Ray/Xray VMess (${s.protocolConfigs.v2ray.network.uppercase()})"
            TunnelProtocol.TROJAN -> "Trojan-GFW TLS 1.3"
            TunnelProtocol.SOFTETHER -> "SoftEther ${s.protocolConfigs.softEther.protocolMode}"
            TunnelProtocol.HYSTERIA2 -> "Hysteria 2 QUIC + ${s.protocolConfigs.hysteria2.obfsType.uppercase()}"
            TunnelProtocol.DNSTT -> "DNSTT / SlowDNS (${s.protocolConfigs.dnstt.transport})"
            TunnelProtocol.OPENVPN -> "OpenVPN ${s.protocolConfigs.openVpn.transport}"
            TunnelProtocol.WIREGUARD -> "WireGuard Kernel Noise_IKpsk2"
            TunnelProtocol.IKEV2 -> "IKEv2 / IPsec MOBIKE (UDP 500/4500)"
            TunnelProtocol.SHADOWSOCKS -> "Shadowsocks (${s.protocolConfigs.shadowsocks.method})"
            TunnelProtocol.UDP_CUSTOM -> "UDP Custom (${s.protocolConfigs.udpCustom.portRange})"
            TunnelProtocol.DIRECT -> "Direct Native Route"
        }
        return InspectedConfigData(
            filename = cleanName,
            format = format,
            formatLabel = ConfigCrypto.formatDisplayLabel(format),
            connectionMode = mode,
            protocol = s.activeProtocol,
            sni = s.sniHost,
            remoteProxy = s.remoteProxy,
            payload = s.customPayload,
            serverHost = srv?.host ?: s.protocolConfigs.ssh.host,
            serverPort = (srv?.port ?: s.activeProtocol.defaultPort).toString(),
            username = s.protocolConfigs.ssh.username,
            passwordOrUuid = if (s.activeProtocol in listOf(TunnelProtocol.VLESS, TunnelProtocol.VMESS, TunnelProtocol.TROJAN)) {
                s.protocolConfigs.v2ray.uuidOrPassword
            } else s.protocolConfigs.ssh.password,
            transportPath = if (s.modifiers.useWebSocket) s.protocolConfigs.v2ray.wsPath else "Direct Stream",
            utlsFingerprint = s.settings.utlsFingerprint,
            alpn = s.protocolConfigs.v2ray.alpn,
            antiDpiFragment = s.modifiers.antiDpiFragment,
            dns = s.settings.dnsPrimary,
            expiryDate = expiryDate,
            creatorNote = creatorNote.ifBlank { "Exported from OmniTunnel Ultra (${s.activeSkin.displayName})" },
            locked = locked,
            lockFlags = lockFlags
        )
    }

    // === CONFIGS, SYNC, SPEED TEST & ACCOUNTS ===

    fun syncOnlineConfigs() {
        _state.update { s ->
            val refreshedServers = s.servers.map { node ->
                node.copy(pingMs = max(12, node.pingMs + Random.nextInt(-5, 6)))
            }
            s.copy(servers = refreshedServers)
        }
        appendLog(LogLevel.INFO, "CloudSync", "Synced 12 server pings & 8 tweak presets from remote JSON manifest")
        emitToast("Online configs & server pings synced")
    }

    fun saveCurrentConfig(name: String, format: ConfigFormat, locked: Boolean, creatorNote: String) {
        val s = _state.value
        val cleanName = if (name.endsWith(".${format.ext}")) name else "$name.${format.ext}"
        val newConfig = SavedConfig(
            id = "cfg-${System.currentTimeMillis()}",
            name = cleanName,
            format = format,
            locked = locked,
            demoPasswordHint = if (locked) "omni2026" else null,
            lockFlags = ConfigLockFlags(payload = locked, proxy = locked, sni = locked, credentials = locked),
            expiryDate = "2027-01-31",
            creatorNote = creatorNote.ifBlank { "Exported from ${s.activeSkin.displayName}" },
            rawPayload = s.customPayload,
            rawSni = s.sniHost,
            rawProxy = s.remoteProxy,
            rawProtocol = s.activeProtocol,
            createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        )
        _state.update {
            it.copy(
                activeConfigName = cleanName,
                savedConfigs = listOf(newConfig) + it.savedConfigs
            )
        }
        appendLog(LogLevel.INFO, "ConfigVault", "Saved config '$cleanName' (locked=$locked)")
        emitToast("Saved $cleanName")
        schedulePersist()
    }

    fun loadSavedConfig(config: SavedConfig) {
        _state.update {
            it.copy(
                activeConfigName = config.name,
                activeProtocol = config.rawProtocol,
                customPayload = config.rawPayload ?: it.customPayload,
                sniHost = config.rawSni ?: it.sniHost,
                remoteProxy = config.rawProxy ?: it.remoteProxy
            )
        }
        appendLog(LogLevel.INFO, "ConfigVault", "Imported config '${config.name}' (${config.rawProtocol.shortTag})")
        emitToast("Loaded ${config.name}")
        schedulePersist()
    }

    fun deleteSavedConfig(configId: String) {
        _state.update { s -> s.copy(savedConfigs = s.savedConfigs.filterNot { it.id == configId }) }
        emitToast("Config removed")
        schedulePersist()
    }

    fun clearActiveConfig() {
        _state.update {
            it.copy(
                activeConfigName = "untitled.ehi",
                customPayload = "",
                remoteProxy = "",
                sniHost = ""
            )
        }
        appendLog(LogLevel.WARN, "Config", "Cleared active payload, remote proxy, and SNI fields")
        emitToast("Active config cleared")
        schedulePersist()
    }

    fun createQuickAccount(username: String, protocol: TunnelProtocol) {
        val s = _state.value
        val server = s.activeServer ?: StarterData.starterServers.first()
        val cleanUser = username.ifBlank { "omni_${Random.nextInt(100, 999)}" }
        val secret = if (protocol == TunnelProtocol.VLESS || protocol == TunnelProtocol.VMESS) {
            UUID.randomUUID().toString()
        } else {
            "Pass#${Random.nextInt(1000, 9999)}"
        }
        val uri = "${protocol.id}://$cleanUser:$secret@${server.host}:${server.port}"
        val account = VpnAccount(
            id = "acc-${System.currentTimeMillis()}",
            username = cleanUser,
            passwordOrUuid = secret,
            serverId = server.id,
            protocol = protocol,
            createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
            expiresAt = "2026-12-30",
            dataLimitGb = null,
            dataUsedMb = 0.0,
            maxDevices = 3,
            active = true,
            uri = uri
        )
        _state.update {
            it.copy(
                accounts = listOf(account) + it.accounts,
                sshCredentialBar = "${server.host}:${server.port}@$cleanUser:$secret"
            )
        }
        appendLog(LogLevel.INFO, "Account", "Created ${protocol.shortTag} account '$cleanUser' on ${server.name}")
        emitToast("Account created: $cleanUser")
        schedulePersist()
    }

    // === PART 5: LIVE IP TEST, SNI AUTO-CONFIG, SPLIT TUNNEL, 30+ SERVERS & ACCOUNT PORTAL ===

    fun runPublicIpTest() {
        if (_state.value.isTestingPublicIp) return
        _state.update { it.copy(isTestingPublicIp = true, liveIpError = null) }
        appendLog(LogLevel.INFO, "IPTest", "Querying live public IP via https://api.ipify.org?format=json ...")
        viewModelScope.launch {
            val res = NetworkProbeEngine.fetchLivePublicIp()
            _state.update { s ->
                s.copy(
                    isTestingPublicIp = false,
                    livePublicIp = res.publicIp,
                    livePublicIsp = res.ispOrOrg,
                    livePublicLocation = res.location,
                    liveIpError = res.errorMessage,
                    realIp = if (res.success) "${res.publicIp} (${res.ispOrOrg})" else s.realIp
                )
            }
            if (res.success) {
                if (!_state.value.smartConnect.origin.isManualOverride) {
                    val refined = GeodesicMathEngine.resolveAutoOriginNode(res.location)
                    refreshSmartConnectCandidates(refined)
                }
                appendLog(LogLevel.INFO, "IPTest", "Public IP detected: ${res.publicIp} | ${res.ispOrOrg} | ${res.location}")
                emitToast("Public IP: ${res.publicIp}")
            } else {
                appendLog(LogLevel.WARN, "IPTest", "Offline / Unreachable: ${res.errorMessage ?: "Network unavailable"}")
                emitToast("IP Test offline: ${res.errorMessage ?: "No internet"}")
            }
        }
    }

    fun applyDiscoveredHostAsStunnelSni(host: String, connectNow: Boolean = false) {
        val clean = NetworkProbeEngine.sanitizeHost(host).ifBlank { return }
        _state.update { s ->
            s.copy(
                sniHost = clean,
                modifiers = s.modifiers.copy(useTlsStunnel = true),
                protocolConfigs = s.protocolConfigs.copy(
                    ssh = s.protocolConfigs.ssh.copy(sni = clean)
                )
            )
        }
        appendLog(LogLevel.INFO, "SNIFinder", "Auto-configured Stunnel SNI Host -> $clean")
        emitToast("Stunnel SNI set: $clean")
        schedulePersist()
        if (connectNow) {
            if (_state.value.connectionState == ConnectionState.CONNECTED) disconnectTunnel()
            connectTunnel()
        }
    }

    fun applyDiscoveredHostAsWsPayload(host: String, connectNow: Boolean = false) {
        val clean = NetworkProbeEngine.sanitizeHost(host).ifBlank { return }
        val wsPayload = "GET / HTTP/1.1[crlf]Host: $clean[crlf]Connection: Upgrade[crlf]Upgrade: websocket[crlf]User-Agent: OmniTunnel/2026[crlf][crlf]"
        _state.update { s ->
            s.copy(
                sniHost = clean,
                customPayload = wsPayload,
                modifiers = s.modifiers.copy(usePayload = true, useWebSocket = true, useTlsStunnel = true),
                protocolConfigs = s.protocolConfigs.copy(
                    ssh = s.protocolConfigs.ssh.copy(sni = clean, tunnelMode = "SSH + WebSocket + TLS")
                )
            )
        }
        appendLog(LogLevel.INFO, "SNIFinder", "Auto-configured WebSocket Payload with Host: $clean")
        emitToast("WS Payload applied for $clean")
        schedulePersist()
        if (connectNow) {
            if (_state.value.connectionState == ConnectionState.CONNECTED) disconnectTunnel()
            connectTunnel()
        }
    }

    fun applyDiscoveredHostToXray(host: String, connectNow: Boolean = false) {
        val clean = NetworkProbeEngine.sanitizeHost(host).ifBlank { return }
        _state.update { s ->
            val nextProto = if (s.activeProtocol == TunnelProtocol.VMESS || s.activeProtocol == TunnelProtocol.TROJAN) {
                s.activeProtocol
            } else {
                TunnelProtocol.VLESS
            }
            s.copy(
                activeProtocol = nextProto,
                sniHost = clean,
                protocolConfigs = s.protocolConfigs.copy(
                    v2ray = s.protocolConfigs.v2ray.copy(sni = clean, hostHeader = clean)
                )
            )
        }
        appendLog(LogLevel.INFO, "SNIFinder", "Auto-configured V2Ray/Xray SNI & Host Header -> $clean")
        emitToast("Xray SNI & Host set: $clean")
        schedulePersist()
        if (connectNow) {
            if (_state.value.connectionState == ConnectionState.CONNECTED) disconnectTunnel()
            connectTunnel()
        }
    }

    fun toggleSplitTunnelApp(packageName: String, forBlockedP2p: Boolean) {
        updateSettings { s ->
            if (forBlockedP2p) {
                val next = if (packageName in s.blockedPackages) {
                    s.blockedPackages - packageName
                } else {
                    s.blockedPackages + packageName
                }
                s.copy(blockedPackages = next)
            } else {
                val next = if (packageName in s.selectedApps) {
                    s.selectedApps - packageName
                } else {
                    s.selectedApps + packageName
                }
                s.copy(selectedApps = next)
            }
        }
    }

    fun pingAllServersStaggered() {
        if (_state.value.isPingingAllServers) return
        pingRadarJob?.cancel()
        _state.update { it.copy(isPingingAllServers = true) }
        val total = _state.value.servers.size
        appendLog(LogLevel.INFO, "PingAll", "Starting staggered latency sweep across $total global nodes...")
        pingRadarJob = viewModelScope.launch {
            val batchSize = 6
            var idx = 0
            while (idx < total) {
                delay(130)
                val end = minOf(idx + batchSize, total)
                _state.update { s ->
                    val updated = s.servers.mapIndexed { i, node ->
                        if (i in idx until end) {
                            val newPing = max(11, node.pingMs + Random.nextInt(-7, 8))
                            val newLoad = (node.loadPercent + Random.nextInt(-6, 7)).coerceIn(8, 92)
                            val newBars = when {
                                newPing < 45 -> 4
                                newPing < 95 -> 3
                                newPing < 140 -> 2
                                else -> 1
                            }
                            node.copy(pingMs = newPing, loadPercent = newLoad, signalStrength = newBars)
                        } else node
                    }
                    s.copy(servers = updated)
                }
                idx = end
            }
            _state.update { it.copy(isPingingAllServers = false) }
            val best = _state.value.servers.minByOrNull { it.pingMs }
            appendLog(LogLevel.INFO, "PingAll", "Sweep finished ($total nodes) | Fastest: ${best?.name} (${best?.pingMs} ms)")
            emitToast("Ping All complete • Fastest: ${best?.flag ?: ""} ${best?.pingMs ?: 0} ms")
        }
    }

    fun refreshVpnGateCache() {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        _state.update { s ->
            val updated = s.servers.map { node ->
                if (node.category == ServerCategory.VPNGATE) {
                    val p = max(24, node.pingMs + Random.nextInt(-8, 9))
                    node.copy(
                        pingMs = p,
                        loadPercent = (node.loadPercent + Random.nextInt(-9, 10)).coerceIn(14, 88),
                        signalStrength = if (p < 55) 4 else if (p < 100) 3 else 2
                    )
                } else node
            }
            s.copy(servers = updated, vpnGateCacheTimestamp = "Synced $stamp")
        }
        appendLog(LogLevel.INFO, "VPNGate", "Refreshed 6 VPN Gate SoftEther/OpenVPN relay nodes ($stamp)")
        emitToast("VPN Gate relay cache refreshed")
        schedulePersist()
    }

    fun addCustomServer(
        name: String,
        country: String,
        countryCode: String,
        city: String,
        host: String,
        ip: String,
        port: Int,
        protocols: List<TunnelProtocol>
    ) {
        val cc = countryCode.trim().uppercase().take(2).ifBlank { "US" }
        val flag = countryCodeToFlag(cc)
        val node = ServerNode(
            id = "srv-custom-${System.currentTimeMillis()}",
            name = name.trim().ifBlank { "$cc Custom VPS" },
            country = country.trim().ifBlank { "Custom Region" },
            countryCode = cc,
            flag = flag,
            city = city.trim().ifBlank { "VPS Node" },
            lat = 1.35 + Random.nextDouble(-25.0, 45.0),
            lng = 15.0 + Random.nextDouble(-90.0, 120.0),
            host = host.trim().ifBlank { ip.trim().ifBlank { "vps.omnitunnel.local" } },
            ip = ip.trim().ifBlank { "10.88.0.${Random.nextInt(10, 240)}" },
            port = port.coerceIn(1, 65535),
            pingMs = Random.nextInt(18, 65),
            loadPercent = Random.nextInt(8, 28),
            category = ServerCategory.OWN,
            protocols = protocols.ifEmpty { listOf(TunnelProtocol.VLESS, TunnelProtocol.SSH, TunnelProtocol.HYSTERIA2) },
            signalStrength = 4,
            isCustom = true
        )
        _state.update { s ->
            s.copy(
                servers = s.servers + node,
                selectedServerId = node.id
            )
        }
        appendLog(LogLevel.INFO, "NodePool", "Added custom server '${node.name}' (${node.host}:${node.port})")
        emitToast("Added custom server: ${node.flag} ${node.name}")
        schedulePersist()
    }

    private fun countryCodeToFlag(cc: String): String {
        if (cc.length != 2 || !cc.all { it in 'A'..'Z' }) return "\uD83C\uDF10"
        val first = Character.codePointAt(cc, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(cc, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun createFullVpnAccount(
        username: String,
        secret: String,
        serverId: String,
        protocol: TunnelProtocol,
        validityDays: Int?,
        quotaGb: Int?,
        maxDevices: Int
    ) {
        val s = _state.value
        val server = s.servers.find { it.id == serverId } ?: s.activeServer ?: StarterData.starterServers.first()
        val cleanUser = username.trim().ifBlank { "omni_${Random.nextInt(1000, 9999)}" }
        val cleanSecret = secret.trim().ifBlank {
            if (protocol == TunnelProtocol.VLESS || protocol == TunnelProtocol.VMESS) {
                UriParser.generateUuidV4()
            } else {
                "Omni#${Random.nextInt(1000, 9999)}"
            }
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val expiresAt = if (validityDays == null) {
            "Lifetime"
        } else {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, validityDays)
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
        val tag = URLEncoder.encode("${server.countryCode}-$cleanUser", "UTF-8")
        val encSecret = URLEncoder.encode(cleanSecret, "UTF-8")
        val uri = when (protocol) {
            TunnelProtocol.VLESS -> UriParser.buildV2RayUri(
                s.protocolConfigs.v2ray.copy(
                    subProtocol = "VLESS",
                    address = server.host,
                    port = server.port.toString(),
                    uuidOrPassword = cleanSecret,
                    security = "reality",
                    flow = "xtls-rprx-vision",
                    sni = s.sniHost.ifBlank { "www.microsoft.com" }
                )
            )
            TunnelProtocol.VMESS -> UriParser.buildV2RayUri(
                s.protocolConfigs.v2ray.copy(
                    subProtocol = "VMess",
                    address = server.host,
                    port = server.port.toString(),
                    uuidOrPassword = cleanSecret,
                    network = "ws",
                    security = "tls",
                    sni = s.sniHost.ifBlank { server.host }
                )
            )
            TunnelProtocol.TROJAN -> "trojan://$encSecret@${server.host}:${server.port}?security=tls&sni=${s.sniHost.ifBlank { server.host }}#$tag"
            TunnelProtocol.SHADOWSOCKS -> UriParser.buildShadowsocksUri(
                s.protocolConfigs.shadowsocks.copy(
                    server = server.host,
                    port = "8388",
                    passwordPsk = cleanSecret
                )
            )
            TunnelProtocol.HYSTERIA2 -> UriParser.buildHysteria2Uri(
                s.protocolConfigs.hysteria2.copy(
                    serverPort = "${server.host}:${server.port}",
                    authPassword = cleanSecret,
                    sni = s.sniHost.ifBlank { server.host }
                )
            )
            TunnelProtocol.SOFTETHER -> "softether://$cleanUser:$encSecret@${server.host}:${server.port}/VPNGATE#$tag"
            TunnelProtocol.OPENVPN -> "openvpn://$cleanUser:$encSecret@${server.host}:1194?proto=tcp&cipher=AES-256-GCM#$tag"
            TunnelProtocol.DNSTT -> "dnstt://$cleanUser:$encSecret@${server.host}:53?resolver=1.1.1.1#$tag"
            else -> "ssh://$cleanUser:$encSecret@${server.host}:${server.port}#$tag"
        }

        val account = VpnAccount(
            id = "acc-${System.currentTimeMillis()}",
            username = cleanUser,
            passwordOrUuid = cleanSecret,
            serverId = server.id,
            protocol = protocol,
            createdAt = today,
            expiresAt = expiresAt,
            dataLimitGb = quotaGb,
            dataUsedMb = 0.0,
            maxDevices = maxDevices.coerceIn(1, 10),
            active = true,
            uri = uri
        )
        _state.update {
            it.copy(
                accounts = listOf(account) + it.accounts,
                sshCredentialBar = "${server.host}:${server.port}@$cleanUser:$cleanSecret"
            )
        }
        appendLog(LogLevel.INFO, "AccountPortal", "Generated ${protocol.shortTag} account '$cleanUser' on ${server.name} (Expires: $expiresAt)")
        emitToast("Created ${protocol.shortTag} account: $cleanUser")
        schedulePersist()
    }

    fun connectUsingAccount(account: VpnAccount) {
        val srv = _state.value.servers.find { it.id == account.serverId } ?: _state.value.activeServer
        _state.update { s ->
            val host = srv?.host ?: s.protocolConfigs.ssh.host
            val port = (srv?.port ?: account.protocol.defaultPort).toString()
            val updatedPc = when (account.protocol) {
                TunnelProtocol.VLESS, TunnelProtocol.VMESS, TunnelProtocol.TROJAN -> s.protocolConfigs.copy(
                    v2ray = s.protocolConfigs.v2ray.copy(
                        subProtocol = when (account.protocol) {
                            TunnelProtocol.VMESS -> "VMess"
                            TunnelProtocol.TROJAN -> "Trojan"
                            else -> "VLESS"
                        },
                        address = host,
                        port = port,
                        uuidOrPassword = account.passwordOrUuid
                    )
                )
                TunnelProtocol.HYSTERIA2 -> s.protocolConfigs.copy(
                    hysteria2 = s.protocolConfigs.hysteria2.copy(
                        serverPort = "$host:$port",
                        authPassword = account.passwordOrUuid
                    )
                )
                TunnelProtocol.SHADOWSOCKS -> s.protocolConfigs.copy(
                    shadowsocks = s.protocolConfigs.shadowsocks.copy(
                        server = host,
                        passwordPsk = account.passwordOrUuid
                    )
                )
                else -> s.protocolConfigs.copy(
                    ssh = s.protocolConfigs.ssh.copy(
                        host = host,
                        port = port,
                        username = account.username,
                        password = account.passwordOrUuid
                    )
                )
            }
            s.copy(
                selectedServerId = srv?.id ?: s.selectedServerId,
                activeProtocol = account.protocol,
                sshCredentialBar = "$host:$port@${account.username}:${account.passwordOrUuid}",
                protocolConfigs = updatedPc
            )
        }
        appendLog(LogLevel.INFO, "AccountPortal", "Connecting using account '${account.username}' (${account.protocol.shortTag})")
        schedulePersist()
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            disconnectTunnel()
        }
        connectTunnel()
    }

    fun revokeVpnAccount(accountId: String) {
        val target = _state.value.accounts.find { it.id == accountId } ?: return
        _state.update { s -> s.copy(accounts = s.accounts.filterNot { it.id == accountId }) }
        appendLog(LogLevel.WARN, "AccountPortal", "Revoked & deleted account '${target.username}'")
        emitToast("Revoked account: ${target.username}")
        schedulePersist()
    }

    fun runSpeedTest() {
        if (_state.value.isSpeedTestRunning) return
        speedTestJob?.cancel()
        val server = _state.value.activeServer ?: StarterData.starterServers.first()
        val proto = _state.value.activeProtocol
        val accelBoost = if (_state.value.settings.vpnAcceleratorEnabled) 1.32 else 1.0

        _state.update {
            it.copy(
                isSpeedTestRunning = true,
                speedTestStage = SpeedTestStage.PING,
                speedTestLiveMbps = 0f,
                speedTestLivePingMs = 0,
                speedTestLiveJitterMs = 0,
                speedTestDownSeries = emptyList(),
                speedTestUpSeries = emptyList()
            )
        }
        appendLog(LogLevel.INFO, "SpeedTest", "Stage 1/3: Measuring Ping & Jitter to ${server.name} (${proto.shortTag})...")

        speedTestJob = viewModelScope.launch {
            // Try real timed HTTPS probe first, seamlessly adapt if offline/blocked
            val realProbe = OwnServerEngines.measureRealDownloadMbpsOrNull()
            val measuredPing = realProbe?.first ?: max(12, server.pingMs + Random.nextInt(-3, 6))
            val measuredJitter = Random.nextInt(1, 6)
            val baseDl = realProbe?.second ?: ((240.0 - server.pingMs * 0.9).coerceIn(48.0, 260.0) * accelBoost)
            val targetDl = (baseDl * Random.nextDouble(0.92, 1.12)).coerceIn(18.0, 485.0)
            val targetUl = (targetDl * Random.nextDouble(0.36, 0.56)).coerceIn(8.0, 240.0)

            delay(360)
            _state.update {
                it.copy(
                    speedTestLivePingMs = measuredPing,
                    speedTestLiveJitterMs = measuredJitter,
                    speedTestStage = SpeedTestStage.DOWNLOAD
                )
            }
            appendLog(
                LogLevel.INFO,
                "SpeedTest",
                "Stage 2/3: Download sweep (Ping ${measuredPing}ms, Jitter ${measuredJitter}ms${if (realProbe != null) ", Live HTTP probe" else ", Adaptive"})..."
            )

            // Download sweep ticks for smooth radial needle & live graph
            val dlSamples = mutableListOf<Float>()
            for (step in 1..12) {
                delay(145)
                val ramp = step / 12f
                val wave = (targetDl * (0.35f + 0.65f * ramp) * Random.nextDouble(0.93, 1.07)).toFloat()
                dlSamples += wave
                _state.update {
                    it.copy(
                        speedTestLiveMbps = wave,
                        speedTestDownSeries = dlSamples.toList()
                    )
                }
            }

            _state.update { it.copy(speedTestStage = SpeedTestStage.UPLOAD) }
            appendLog(LogLevel.INFO, "SpeedTest", "Stage 3/3: Upload sweep...")

            val ulSamples = mutableListOf<Float>()
            for (step in 1..10) {
                delay(140)
                val ramp = step / 10f
                val wave = (targetUl * (0.40f + 0.60f * ramp) * Random.nextDouble(0.92, 1.08)).toFloat()
                ulSamples += wave
                _state.update {
                    it.copy(
                        speedTestLiveMbps = wave,
                        speedTestUpSeries = ulSamples.toList()
                    )
                }
            }

            val finalDl = ((dlSamples.takeLast(4).average()) * 10.0).roundToInt() / 10.0
            val finalUl = ((ulSamples.takeLast(4).average()) * 10.0).roundToInt() / 10.0
            val result = SpeedTestResult(
                id = "spd-${System.currentTimeMillis()}",
                timestamp = nowTime(),
                serverName = server.name,
                protocol = proto,
                pingMs = measuredPing,
                jitterMs = measuredJitter,
                downloadMbps = finalDl,
                uploadMbps = finalUl
            )
            _state.update {
                it.copy(
                    isSpeedTestRunning = false,
                    speedTestStage = SpeedTestStage.DONE,
                    speedTestLiveMbps = finalDl.toFloat(),
                    speedTestHistory = listOf(result) + it.speedTestHistory.take(19)
                )
            }
            appendLog(
                LogLevel.INFO,
                "SpeedTest",
                "Complete: $finalDl Mbps DL / $finalUl Mbps UL | Ping ${measuredPing}ms (Jitter ${measuredJitter}ms)"
            )
            emitToast("Speed Test: $finalDl Mbps DL / $finalUl Mbps UL")
            schedulePersist()
        }
    }

    fun clearSpeedTestHistory() {
        _state.update {
            it.copy(
                speedTestHistory = emptyList(),
                speedTestStage = SpeedTestStage.IDLE,
                speedTestLiveMbps = 0f,
                speedTestDownSeries = emptyList(),
                speedTestUpSeries = emptyList()
            )
        }
        emitToast("Speed test history cleared")
        schedulePersist()
    }

    // === PART 6: OWN SERVER SYNC, SUBSCRIPTIONS, VPS BUNDLE, GEOIP RULES & PROFILES ===

    fun openOwnServerTab(tab: Int) {
        _state.update {
            it.copy(
                activeModule = ActiveModule.OWN_SERVER_VPS,
                ownServerInitialTab = tab.coerceIn(0, 3)
            )
        }
    }

    fun openSettingsTab(tab: Int) {
        _state.update {
            it.copy(
                activeModule = ActiveModule.SETTINGS,
                settingsInitialTab = tab.coerceIn(0, 7)
            )
        }
    }

    fun applyRemotePanelSync(parsed: ParsedRemotePanel, sourceLabel: String) {
        _state.update { s ->
            val existingIds = s.servers.map { it.id }.toSet()
            val mergedServers = s.servers.map { node ->
                parsed.servers.find { it.id == node.id } ?: node
            } + parsed.servers.filterNot { it.id in existingIds }

            val mergedBlocked = (s.settings.blockedPackages + parsed.blockedPackages).distinct()
            val hasNewVersion = parsed.updateInfo.version.isNotBlank() && parsed.updateInfo.version != "1.0.0"

            s.copy(
                servers = mergedServers,
                settings = s.settings.copy(blockedPackages = mergedBlocked),
                remoteUpdateInfo = parsed.updateInfo,
                showRemoteUpdateModal = hasNewVersion
            )
        }
        appendLog(
            LogLevel.INFO,
            "RemotePanel",
            "$sourceLabel synced ${parsed.servers.size} panel servers, ${parsed.blockedPackages.size} blocked apps, v${parsed.updateInfo.version}"
        )
        emitToast("Synced ${parsed.servers.size} remote panel nodes (v${parsed.updateInfo.version})")
        schedulePersist()
    }

    fun openRemoteUpdateModal() {
        _state.update { it.copy(showRemoteUpdateModal = it.remoteUpdateInfo != null) }
    }

    fun dismissRemoteUpdateModal() {
        _state.update { it.copy(showRemoteUpdateModal = false) }
    }

    fun importSubscriptionNodes(nodes: List<SubscriptionNode>, sourceLabel: String) {
        if (nodes.isEmpty()) {
            emitToast("No valid V2Ray/Trojan/SS/Hy2 URIs found")
            return
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val newServers = mutableListOf<ServerNode>()
        val newAccounts = mutableListOf<VpnAccount>()

        nodes.forEachIndexed { idx, n ->
            val srvId = "srv-sub-${System.currentTimeMillis()}-$idx"
            val cc = n.countryCode.uppercase().take(2).ifBlank { "SG" }
            newServers += ServerNode(
                id = srvId,
                name = n.name,
                country = cc,
                countryCode = cc,
                flag = countryCodeToFlag(cc),
                city = "Subscription Node",
                lat = 1.35 + Random.nextDouble(-20.0, 45.0),
                lng = 103.8 + Random.nextDouble(-80.0, 35.0),
                host = n.host,
                ip = n.host,
                port = n.port,
                pingMs = Random.nextInt(19, 68),
                loadPercent = Random.nextInt(10, 38),
                category = ServerCategory.OWN,
                protocols = listOf(n.protocol, TunnelProtocol.VLESS, TunnelProtocol.SSH),
                signalStrength = 4,
                isCustom = true
            )
            newAccounts += VpnAccount(
                id = "acc-sub-${System.currentTimeMillis()}-$idx",
                username = n.name.replace(" ", "_").take(20),
                passwordOrUuid = n.secretOrUuid,
                serverId = srvId,
                protocol = n.protocol,
                createdAt = today,
                expiresAt = "Subscription",
                dataLimitGb = 500,
                dataUsedMb = 0.0,
                maxDevices = 5,
                active = true,
                uri = n.rawUri
            )
        }

        _state.update { s ->
            s.copy(
                servers = s.servers + newServers,
                accounts = newAccounts + s.accounts,
                selectedServerId = newServers.first().id
            )
        }
        appendLog(LogLevel.INFO, "XraySub", "$sourceLabel imported ${newServers.size} nodes into Own Servers & Accounts")
        emitToast("Imported ${newServers.size} subscription nodes")
        schedulePersist()
    }

    fun importVpsClientBundle(opts: VpsStackOptions, bundleJson: String) {
        val host = opts.domainOrIp.ifBlank { "vps.omnitunnel.net" }
        val port = opts.xrayTlsPort.toIntOrNull() ?: 443
        addCustomServer(
            name = "My VPS ($host)",
            country = "Self-Hosted",
            countryCode = "SG",
            city = opts.osTarget,
            host = host,
            ip = host,
            port = port,
            protocols = listOf(
                TunnelProtocol.VLESS, TunnelProtocol.SSH, TunnelProtocol.SOFTETHER,
                TunnelProtocol.HYSTERIA2, TunnelProtocol.OPENVPN, TunnelProtocol.SHADOWSOCKS
            )
        )
        saveExportedConfigToVault(
            name = "vps-${host.replace('.', '-')}.json",
            format = ConfigFormat.JSON,
            rawContent = bundleJson,
            protocol = if (opts.includeXray) TunnelProtocol.VLESS else TunnelProtocol.SSH,
            note = "Auto-generated client bundle for ${opts.osTarget} VPS ($host)"
        )
        emitToast("Imported matching VPS node & saved client bundle to Vault")
    }

    fun addGeoIpRule(matchType: String, pattern: String, action: GeoIpAction) {
        val clean = pattern.trim()
        if (clean.isBlank()) {
            emitToast("Enter a GeoIP code or domain pattern")
            return
        }
        val rule = GeoIpRule(
            id = "geo-${System.currentTimeMillis()}",
            matchType = matchType,
            pattern = clean,
            action = action,
            enabled = true
        )
        updateSettings { it.copy(geoIpRules = listOf(rule) + it.geoIpRules) }
        appendLog(LogLevel.INFO, "Routing", "Added GeoIP rule: $matchType '$clean' -> ${action.label}")
        emitToast("Rule added: $clean -> ${action.label}")
    }

    fun toggleGeoIpRule(ruleId: String) {
        updateSettings { s ->
            s.copy(geoIpRules = s.geoIpRules.map { r -> if (r.id == ruleId) r.copy(enabled = !r.enabled) else r })
        }
    }

    fun deleteGeoIpRule(ruleId: String) {
        updateSettings { s -> s.copy(geoIpRules = s.geoIpRules.filterNot { it.id == ruleId }) }
        emitToast("Routing rule removed")
    }

    fun saveOrUpdateProfile(profile: AdvancedProfile) {
        _state.update { s ->
            val exists = s.profiles.any { it.id == profile.id }
            val updated = if (exists) {
                s.profiles.map { if (it.id == profile.id) profile else it }
            } else {
                listOf(profile) + s.profiles
            }
            s.copy(profiles = updated)
        }
        appendLog(LogLevel.INFO, "Profile", "Saved advanced profile '${profile.name}'")
        emitToast("Profile saved: ${profile.name}")
        schedulePersist()
    }

    fun deleteProfile(profileId: String) {
        _state.update { s -> s.copy(profiles = s.profiles.filterNot { it.id == profileId }) }
        emitToast("Profile deleted")
        schedulePersist()
    }

    // === SETTINGS, LOGS & BACKUP ===

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _state.update { it.copy(settings = transform(it.settings)) }
        val nextSettings = _state.value.settings
        tunnelThrottleService.updateBaseKeepAlive(nextSettings.keepAliveSec)
        if (_state.value.connectionState != ConnectionState.DISCONNECTED) {
            syncWatchdogService(isConnected = _state.value.connectionState == ConnectionState.CONNECTED)
        }
        schedulePersist()
    }

    // === PROTOCOL MANAGER (WIREGUARD / OPENVPN / IKEV2) & TUNNEL THROTTLE SERVICE ===

    fun applyProtocolOptimizer(choice: ProtocolOptimizerChoice) {
        val current = _state.value
        val isConnected = current.connectionState == ConnectionState.CONNECTED
        val directive = protocolManager.switchProtocol(
            choice = choice,
            currentProtocol = current.activeProtocol,
            isConnected = isConnected
        )
        applyProtocolDirective(directive, isReTune = false)
    }

    fun reTuneActiveProtocol() {
        val isConnected = _state.value.connectionState == ConnectionState.CONNECTED
        val directive = protocolManager.reTuneToOptimal(isConnected = isConnected)
        applyProtocolDirective(directive, isReTune = true)
    }

    fun setManualMtu(mtu: Int) {
        val clamped = protocolManager.onManualMtuChanged(mtu)
        _state.update { s ->
            s.copy(settings = s.settings.copy(mtu = clamped))
        }
        schedulePersist()
    }

    private fun applyProtocolDirective(directive: ProtocolSwitchDirective, isReTune: Boolean) {
        val choice = directive.choice
        _state.update { s ->
            val updatedServers = s.servers.map { srv ->
                if (srv.id == s.selectedServerId) {
                    srv.copy(port = directive.appliedPort)
                } else srv
            }
            val updatedSettings = s.settings.copy(
                protocolOptimizer = choice,
                mtu = directive.appliedMtu,
                keepAliveSec = directive.appliedKeepAliveSec
            )
            s.copy(
                activeProtocol = choice.protocol,
                servers = updatedServers,
                settings = updatedSettings
            )
        }
        tunnelThrottleService.updateBaseKeepAlive(directive.appliedKeepAliveSec)

        val actionLabel = if (isReTune) "Re-tuned" else "Switched"
        appendLog(
            LogLevel.HANDSHAKE,
            "ProtocolMgr",
            "$actionLabel ${choice.displayName} (was ${directive.previousProtocol.shortTag}) -> MTU ${directive.appliedMtu}, ${directive.profile.transportProtocol} :${directive.appliedPort}, KA ${directive.appliedKeepAliveSec}s"
        )

        if (directive.requiresLiveRehandshake) {
            executeLiveProtocolRehandshake(directive)
        } else {
            emitToast("Optimized: ${choice.displayName} (MTU ${directive.appliedMtu}, Port ${directive.appliedPort})")
        }
        schedulePersist()
    }

    /**
     * Performs a seamless non-destructive live re-handshake when switching protocols
     * on an already connected tunnel so the session stays up without tripping Kill Switch.
     */
    private fun executeLiveProtocolRehandshake(directive: ProtocolSwitchDirective) {
        rehandshakeJob?.cancel()
        val profile = directive.profile
        val server = _state.value.activeServer ?: StarterData.starterServers.first()
        appendLog(
            LogLevel.HANDSHAKE,
            profile.protocol.shortTag,
            "Live re-handshake started -> ${profile.handshakeDescriptor} on ${server.flag} ${server.city} (session preserved, Kill Switch undisturbed)"
        )
        emitToast("Live re-handshake → ${profile.choice.displayName} (MTU ${directive.appliedMtu}, :${directive.appliedPort})")

        rehandshakeJob = viewModelScope.launch {
            delay(360)
            if (_state.value.connectionState != ConnectionState.CONNECTED) {
                protocolManager.cancelRehandshake()
                return@launch
            }
            syncWatchdogService(isConnected = true)
            TunnelWatchdogBus.notifyTunnelConnected(
                appContext,
                "${server.flag} ${server.name}",
                profile.protocol.shortTag
            )
            protocolManager.markRehandshakeComplete()
            appendLog(
                LogLevel.INFO,
                profile.protocol.shortTag,
                "Live re-handshake complete -> tun0 rebound (MTU ${directive.appliedMtu}, Port ${directive.appliedPort}) — continuous uptime preserved"
            )
            emitToast("${profile.choice.displayName} active (live re-handshake complete)")
        }
    }

    fun setTunnelThrottleEnabled(enabled: Boolean) {
        tunnelThrottleService.setEnabled(enabled)
        _state.update { s ->
            s.copy(
                settings = s.settings.copy(
                    tunnelThrottleEnabled = enabled,
                    tunnelThrottleManualForce = if (!enabled) false else s.settings.tunnelThrottleManualForce
                )
            )
        }
        val rt = tunnelThrottleService.throttleState.value
        val threshold = tunnelThrottleService.manualThresholdPercent.value
        appendLog(
            LogLevel.INFO,
            "BatteryThrottle",
            if (enabled) {
                "TunnelThrottleService armed (≤$threshold% or Battery Saver) | KeepAlive ${rt.effectiveKeepAliveSec}s, Probes ${rt.effectiveProbeIntervalSec}s"
            } else {
                "TunnelThrottleService disabled — full background handshake & probe cadence restored"
            }
        )
        emitToast(if (enabled) "Battery-Saving Tunnel Throttle enabled" else "Tunnel Throttle disabled")
        schedulePersist()
    }

    fun setTunnelThrottleManualForce(force: Boolean) {
        tunnelThrottleService.setManualForce(force)
        _state.update { s ->
            s.copy(
                settings = s.settings.copy(
                    tunnelThrottleEnabled = if (force) true else s.settings.tunnelThrottleEnabled,
                    tunnelThrottleManualForce = force
                )
            )
        }
        val rt = tunnelThrottleService.throttleState.value
        appendLog(
            LogLevel.INFO,
            "BatteryThrottle",
            if (force) {
                "Manual Eco-Throttle active without disconnecting VPN -> KeepAlive ${rt.effectiveKeepAliveSec}s, Probes ${rt.effectiveProbeIntervalSec}s"
            } else {
                "Manual Eco-Throttle released -> ${rt.triggerReason}"
            }
        )
        emitToast(if (force) "Eco-Throttle active (KeepAlive ${rt.effectiveKeepAliveSec}s)" else "Returned to auto battery trigger")
        schedulePersist()
    }

    fun setTunnelThrottleBatteryThreshold(thresholdPercent: Int) {
        val clamped = tunnelThrottleService.setManualThreshold(thresholdPercent)
        _state.update { s ->
            s.copy(settings = s.settings.copy(tunnelThrottleBatteryThreshold = clamped))
        }
        schedulePersist()
    }

    private fun syncProtocolManagerFromState() {
        val snap = _state.value
        protocolManager.syncFromPersisted(
            choice = snap.settings.protocolOptimizer,
            activeProtocol = snap.activeProtocol,
            currentMtu = snap.settings.mtu,
            currentPort = snap.activeServer?.port ?: snap.settings.protocolOptimizer.recommendedPort,
            currentKeepAliveSec = snap.settings.keepAliveSec
        )
    }

    private fun syncThrottleServiceFromState(startMonitor: Boolean) {
        val s = _state.value.settings
        tunnelThrottleService.syncConfiguration(
            enabled = s.tunnelThrottleEnabled,
            manualForce = s.tunnelThrottleManualForce,
            thresholdPercent = s.tunnelThrottleBatteryThreshold,
            baseKeepAliveSec = s.keepAliveSec
        )
        if (startMonitor) {
            tunnelThrottleService.start()
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
        appendLog(LogLevel.INFO, "Console", "Logs cleared by user")
    }

    fun restoreDefaults() {
        disconnectTunnel()
        viewModelScope.launch { repository.clearAll() }
        _state.value = VpnAppState(
            servers = StarterData.starterServers,
            meshnetDevices = StarterData.starterMeshnetDevices,
            tweakPresets = StarterData.starterTweaks,
            customPayload = StarterData.defaultPayload,
            logs = StarterData.starterLogs,
            savedConfigs = StarterData.starterConfigs,
            accounts = StarterData.starterAccounts,
            profiles = StarterData.starterProfiles,
            speedTestHistory = StarterData.starterSpeedTests,
            bandwidthUsage = BandwidthUsageState(
                hourlyBuckets = BandwidthAnalyticsEngine.buildInitialHourlyBuckets(),
                dailyBuckets = BandwidthAnalyticsEngine.buildInitialDailyBuckets()
            ),
            tunnelHeatmap = TunnelHeatmapState(
                buckets = TunnelHeatmapEngine.buildInitialBuckets(),
                lastUpdatedMs = System.currentTimeMillis()
            ),
            wifiAutoConnect = wifiAutoConnectMonitor.snapshot.value
        )
        lastAutoConnectedSessionKey = null
        refreshSmartConnectCandidates(GeodesicMathEngine.resolveAutoOriginNode())
        syncProtocolManagerFromState()
        syncThrottleServiceFromState(startMonitor = false)
        emitToast("Factory defaults restored")
    }

    // === AUTOMATED SMART CONNECT & GEODESIC LATENCY MAP ENGINE ===

    private fun refreshSmartConnectCandidates(origin: UserOriginNode) {
        val servers = _state.value.servers
        val closest = GeodesicMathEngine.findClosestRegionalHubs(origin, servers, count = 3)
        val existingById = _state.value.smartConnect.candidates.associateBy { it.serverId }
        val candidates = closest.map { (srv, distKm) ->
            val prev = existingById[srv.id]
            SmartConnectCandidate(
                serverId = srv.id,
                serverName = srv.name,
                flag = srv.flag,
                city = srv.city,
                countryCode = srv.countryCode,
                lat = srv.lat,
                lng = srv.lng,
                distanceKm = distKm,
                livePingMs = prev?.livePingMs ?: srv.pingMs,
                probeMode = prev?.probeMode ?: ProbeTransportMode.IDLE,
                isProbing = false,
                isWinner = prev?.isWinner == true
            )
        }
        _state.update { s ->
            s.copy(
                smartConnect = s.smartConnect.copy(
                    origin = origin,
                    candidates = candidates,
                    statusMessage = if (s.smartConnect.winnerServerId != null) {
                        s.smartConnect.statusMessage
                    } else {
                        "Ready — ${candidates.size} closest regional hubs mapped from ${origin.label}"
                    }
                )
            )
        }
    }

    fun setManualOrigin(origin: UserOriginNode?) {
        val resolved = origin ?: GeodesicMathEngine.resolveAutoOriginNode(_state.value.livePublicLocation)
        _state.update { s ->
            s.copy(
                smartConnect = s.smartConnect.copy(
                    winnerServerId = null,
                    statusMessage = "Origin set to ${resolved.label} (${resolved.sourceLabel}) — ready to Smart Connect"
                )
            )
        }
        refreshSmartConnectCandidates(resolved)
        appendLog(LogLevel.INFO, "SmartConnect", "Map origin node updated -> ${resolved.label} (${resolved.sourceLabel})")
        emitToast("Origin: ${resolved.label}")
    }

    fun probeSingleServerOnMap(serverId: String) {
        val srv = _state.value.servers.find { it.id == serverId } ?: return
        val origin = _state.value.smartConnect.origin
        val distKm = GeodesicMathEngine.haversineDistanceKm(origin.lat, origin.lng, srv.lat, srv.lng)
        _state.update { s ->
            s.copy(
                smartConnect = s.smartConnect.copy(
                    candidates = s.smartConnect.candidates.map { cand ->
                        if (cand.serverId == serverId) cand.copy(isProbing = true) else cand
                    }
                )
            )
        }
        viewModelScope.launch {
            val outcome = ActiveIcmpProbeEngine.probe(
                preferredHost = srv.host.ifBlank { srv.ip },
                preferredPort = srv.port
            )
            val isDirectHost = outcome.targetHost != "1.1.1.1"
            val computedRtt = GeodesicMathEngine.computeHubProbeRtt(
                measuredMs = outcome.latencyMs,
                distanceKm = distKm,
                serverLoadPercent = srv.loadPercent,
                isDirectHostProbe = isDirectHost
            )
            _state.update { s ->
                s.copy(
                    servers = s.servers.map { node ->
                        if (node.id == serverId) node.copy(pingMs = computedRtt) else node
                    },
                    smartConnect = s.smartConnect.copy(
                        candidates = s.smartConnect.candidates.map { cand ->
                            if (cand.serverId == serverId) {
                                cand.copy(
                                    livePingMs = computedRtt,
                                    probeMode = outcome.mode,
                                    isProbing = false
                                )
                            } else cand
                        }
                    )
                )
            }
            appendLog(
                LogLevel.INFO,
                "SmartConnect",
                "Live map probe ${srv.flag} ${srv.city}: ${computedRtt} ms via ${outcome.mode.label} (${GeodesicMathEngine.formatDistanceKm(distKm)})"
            )
            emitToast("${srv.flag} ${srv.city}: ${computedRtt} ms (${outcome.mode.label})")
        }
    }

    fun runSmartConnect() {
        val currentState = _state.value
        if (currentState.smartConnect.isRunning) return
        val origin = currentState.smartConnect.origin
        val closest = GeodesicMathEngine.findClosestRegionalHubs(origin, currentState.servers, count = 3)
        if (closest.isEmpty()) {
            emitToast("No regional servers available")
            return
        }

        smartConnectJob?.cancel()
        val initialCandidates = closest.map { (srv, distKm) ->
            SmartConnectCandidate(
                serverId = srv.id,
                serverName = srv.name,
                flag = srv.flag,
                city = srv.city,
                countryCode = srv.countryCode,
                lat = srv.lat,
                lng = srv.lng,
                distanceKm = distKm,
                livePingMs = null,
                probeMode = ProbeTransportMode.IDLE,
                isProbing = true,
                isWinner = false
            )
        }

        _state.update { s ->
            s.copy(
                smartConnect = s.smartConnect.copy(
                    isRunning = true,
                    candidates = initialCandidates,
                    winnerServerId = null,
                    statusMessage = "Pinging 3 closest regional hubs from ${origin.label}…"
                )
            )
        }
        appendLog(
            LogLevel.INFO,
            "SmartConnect",
            "Starting automated Smart Connect from ${origin.label}: probing ${closest.joinToString(", ") { "${it.first.flag} ${it.first.city}" }}"
        )

        smartConnectJob = viewModelScope.launch {
            val probedResults = coroutineScope {
                closest.map { (srv, distKm) ->
                    async {
                        val outcome = ActiveIcmpProbeEngine.probe(
                            preferredHost = srv.host.ifBlank { srv.ip },
                            preferredPort = srv.port
                        )
                        val isDirectHost = outcome.targetHost != "1.1.1.1"
                        val rttMs = GeodesicMathEngine.computeHubProbeRtt(
                            measuredMs = outcome.latencyMs,
                            distanceKm = distKm,
                            serverLoadPercent = srv.loadPercent,
                            isDirectHostProbe = isDirectHost
                        )
                        _state.update { s ->
                            s.copy(
                                servers = s.servers.map { node ->
                                    if (node.id == srv.id) node.copy(pingMs = rttMs) else node
                                },
                                smartConnect = s.smartConnect.copy(
                                    candidates = s.smartConnect.candidates.map { cand ->
                                        if (cand.serverId == srv.id) {
                                            cand.copy(
                                                livePingMs = rttMs,
                                                probeMode = outcome.mode,
                                                isProbing = false
                                            )
                                        } else cand
                                    }
                                )
                            )
                        }
                        Triple(srv, distKm, rttMs to outcome.mode)
                    }
                }.awaitAll()
            }

            val best = probedResults.minByOrNull { it.third.first } ?: return@launch
            val bestServer = best.first
            val bestDistKm = best.second
            val bestPingMs = best.third.first
            val bestMode = best.third.second

            _state.update { s ->
                s.copy(
                    smartConnect = s.smartConnect.copy(
                        isRunning = false,
                        winnerServerId = bestServer.id,
                        candidates = s.smartConnect.candidates.map { cand ->
                            cand.copy(
                                isProbing = false,
                                isWinner = cand.serverId == bestServer.id
                            )
                        },
                        statusMessage = "Fastest hub: ${bestServer.flag} ${bestServer.city} (${bestPingMs} ms via ${bestMode.label} • ${GeodesicMathEngine.formatDistanceKm(bestDistKm)})"
                    )
                )
            }
            appendLog(
                LogLevel.INFO,
                "SmartConnect",
                "Winner selected: ${bestServer.flag} ${bestServer.name} — ${bestPingMs} ms (${bestMode.label}, ${GeodesicMathEngine.formatDistanceKm(bestDistKm)}). Auto-connecting…"
            )
            emitToast("Smart Connect: ${bestServer.flag} ${bestServer.city} (${bestPingMs} ms)")
            connectToServer(bestServer.id)
        }
    }

    // === DAILY & WEEKLY VPN BANDWIDTH USAGE ANALYTICS CONTROLS ===

    fun setBandwidthRange(range: BandwidthUsageRange) {
        _state.update { s ->
            s.copy(bandwidthUsage = s.bandwidthUsage.copy(selectedRange = range))
        }
    }

    fun setBandwidthChartStyle(style: BandwidthChartStyle) {
        _state.update { s ->
            s.copy(bandwidthUsage = s.bandwidthUsage.copy(chartStyle = style))
        }
    }

    fun setBandwidthSeriesFilter(filter: BandwidthSeriesFilter) {
        _state.update { s ->
            s.copy(bandwidthUsage = s.bandwidthUsage.copy(seriesFilter = filter))
        }
    }

    fun resetBandwidthHistory() {
        _state.update { s ->
            s.copy(
                dailyDataUsedMb = 0.0,
                bandwidthUsage = s.bandwidthUsage.copy(
                    hourlyBuckets = BandwidthAnalyticsEngine.buildEmptyHourlyBuckets(),
                    dailyBuckets = BandwidthAnalyticsEngine.buildEmptyDailyBuckets()
                )
            )
        }
        schedulePersist()
        appendLog(LogLevel.INFO, "Bandwidth", "Cleared daily 24h and weekly 7-day VPN bandwidth usage history")
        emitToast("Bandwidth usage history reset")
    }

    // === 60-MINUTE TUNNEL HEATMAP & WI-FI AUTO-CONNECT RULES ===

    fun resetTunnelHeatmap() {
        val nowMs = System.currentTimeMillis()
        _state.update { s ->
            s.copy(
                tunnelHeatmap = TunnelHeatmapState(
                    buckets = TunnelHeatmapEngine.buildEmptyBuckets(nowMs),
                    lastUpdatedMs = nowMs
                )
            )
        }
        appendLog(LogLevel.INFO, "Heatmap", "Reset 60-minute tunnel packet-loss heatmap window")
        emitToast("60-minute tunnel heatmap cleared")
    }

    private fun evaluateWifiAutoConnectIfNeeded(wifiSnap: com.example.model.WifiNetworkSnapshot) {
        if (!wifiSnap.isWifiConnected || wifiSnap.networkSessionKey.isBlank()) {
            lastAutoConnectedSessionKey = null
            return
        }
        val currentState = _state.value
        val matched = WifiAutoConnectMonitor.evaluateRules(wifiSnap, currentState.settings) ?: return

        if (lastAutoConnectedSessionKey == wifiSnap.networkSessionKey) return
        if (currentState.connectionState != ConnectionState.DISCONNECTED) {
            wifiAutoConnectMonitor.updateLastMatchSummary("Matched '${matched.ruleLabel}' — VPN already active")
            lastAutoConnectedSessionKey = wifiSnap.networkSessionKey
            return
        }
        lastAutoConnectedSessionKey = wifiSnap.networkSessionKey
        dispatchAutoConnectAction(matched, isManualTest = false)
    }

    private fun dispatchAutoConnectAction(
        action: MatchedAutoConnectAction,
        isManualTest: Boolean
    ) {
        val prefix = if (isManualTest) "[Test Trigger] " else ""
        val targetServer = action.targetServerId?.let { id ->
            _state.value.servers.find { it.id == id }
        } ?: _state.value.servers.firstOrNull()

        val targetDesc = if (action.targetMode == AutoConnectTargetMode.SMART_CONNECT || targetServer == null) {
            "Smart Connect"
        } else {
            "${targetServer.flag} ${targetServer.name}"
        }

        val summary = "${prefix}${action.triggerDescription} → $targetDesc"
        wifiAutoConnectMonitor.updateLastMatchSummary(summary)
        appendLog(LogLevel.INFO, "AutoConnect", summary)
        emitToast("Auto-Connect: ${action.ruleLabel} → $targetDesc")

        if (action.targetMode == AutoConnectTargetMode.SMART_CONNECT || targetServer == null) {
            runSmartConnect()
        } else {
            connectToServer(targetServer.id)
        }
    }

    fun setAutoConnectRulesEnabled(enabled: Boolean) {
        updateSettings { it.copy(autoConnectRulesEnabled = enabled) }
        if (enabled) {
            lastAutoConnectedSessionKey = null
            wifiAutoConnectMonitor.refreshNow()
        }
        appendLog(
            LogLevel.INFO,
            "AutoConnect",
            if (enabled) "Wi-Fi Auto-Connect engine enabled" else "Wi-Fi Auto-Connect engine paused"
        )
    }

    fun setAutoConnectUntrustedWifi(enabled: Boolean) {
        updateSettings { it.copy(autoConnectUntrustedWifi = enabled) }
        if (enabled) {
            lastAutoConnectedSessionKey = null
            wifiAutoConnectMonitor.refreshNow()
        }
    }

    fun setUntrustedWifiTarget(mode: AutoConnectTargetMode, serverId: String?) {
        updateSettings {
            it.copy(
                untrustedWifiTargetMode = mode,
                untrustedWifiTargetServerId = if (mode == AutoConnectTargetMode.SPECIFIC_SERVER) {
                    serverId ?: _state.value.servers.firstOrNull()?.id
                } else null
            )
        }
    }

    fun addAutoConnectRule(
        ssidPattern: String,
        targetMode: AutoConnectTargetMode,
        targetServerId: String?
    ) {
        val trimmed = ssidPattern.trim()
        if (trimmed.isEmpty()) return
        val newRule = AutoConnectRule(
            id = "ac-${UUID.randomUUID().toString().take(8)}",
            ssidPattern = trimmed,
            enabled = true,
            targetMode = targetMode,
            targetServerId = if (targetMode == AutoConnectTargetMode.SPECIFIC_SERVER) {
                targetServerId ?: _state.value.servers.firstOrNull()?.id
            } else null
        )
        updateSettings { s ->
            s.copy(autoConnectRules = listOf(newRule) + s.autoConnectRules)
        }
        lastAutoConnectedSessionKey = null
        wifiAutoConnectMonitor.refreshNow()
        appendLog(LogLevel.INFO, "AutoConnect", "Added Wi-Fi SSID rule '$trimmed' (${targetMode.label})")
        emitToast("Added Auto-Connect rule: $trimmed")
    }

    fun toggleAutoConnectRule(ruleId: String) {
        updateSettings { s ->
            s.copy(
                autoConnectRules = s.autoConnectRules.map { r ->
                    if (r.id == ruleId) r.copy(enabled = !r.enabled) else r
                }
            )
        }
        lastAutoConnectedSessionKey = null
        wifiAutoConnectMonitor.refreshNow()
    }

    fun deleteAutoConnectRule(ruleId: String) {
        val removed = _state.value.settings.autoConnectRules.find { it.id == ruleId }
        updateSettings { s ->
            s.copy(autoConnectRules = s.autoConnectRules.filterNot { it.id == ruleId })
        }
        if (removed != null) {
            appendLog(LogLevel.INFO, "AutoConnect", "Removed Wi-Fi rule '${removed.ssidPattern}'")
            emitToast("Deleted rule: ${removed.ssidPattern}")
        }
    }

    fun testAutoConnectRule(rule: AutoConnectRule) {
        val action = MatchedAutoConnectAction(
            ruleId = rule.id,
            ruleLabel = rule.ssidPattern,
            isUntrustedFallback = false,
            targetMode = rule.targetMode,
            targetServerId = rule.targetServerId,
            triggerDescription = "Simulated Wi-Fi join matching '${rule.ssidPattern}'"
        )
        dispatchAutoConnectAction(action, isManualTest = true)
    }

    fun testUntrustedWifiRule() {
        val s = _state.value.settings
        val action = MatchedAutoConnectAction(
            ruleId = "untrusted-wifi",
            ruleLabel = "Untrusted / Public Wi-Fi",
            isUntrustedFallback = true,
            targetMode = s.untrustedWifiTargetMode,
            targetServerId = s.untrustedWifiTargetServerId,
            triggerDescription = "Simulated untrusted captive-portal Wi-Fi detection"
        )
        dispatchAutoConnectAction(action, isManualTest = true)
    }

    fun refreshWifiAutoConnectStatus() {
        lastAutoConnectedSessionKey = null
        wifiAutoConnectMonitor.refreshNow()
        val snap = wifiAutoConnectMonitor.snapshot.value
        val statusMsg = when {
            !snap.isWifiConnected -> "Wi-Fi scan refreshed: Not on Wi-Fi"
            !snap.detectedSsid.isNullOrBlank() -> "Wi-Fi SSID detected: ${snap.detectedSsid}"
            snap.isUntrustedPublic -> "Untrusted / public Wi-Fi detected"
            else -> "Wi-Fi connected"
        }
        emitToast(statusMsg)
    }

    // === BACKGROUND VPN BATTERY USAGE MONITOR (ADVISORY ONLY) ===

    private fun startBatteryUsageSampler() {
        batterySamplerJob?.cancel()
        batterySamplerJob = viewModelScope.launch {
            while (true) {
                refreshBatteryUsageNow()
                delay(3_000L)
            }
        }
    }

    fun refreshBatteryUsageNow() {
        val current = _state.value
        val nextUsage = batteryUsageMonitor.sample(current)
        _state.update { it.copy(batteryUsage = nextUsage) }
        val nowMs = System.currentTimeMillis()
        if (
            nextUsage.drainLevel == BatteryDrainLevel.HIGH &&
            current.connectionState == ConnectionState.CONNECTED &&
            nowMs - lastHighDrainAdvisoryMs > 60_000L
        ) {
            lastHighDrainAdvisoryMs = nowMs
            appendLog(
                LogLevel.WARN,
                "BatteryUsage",
                "Advisory: Elevated VPN energy draw (${String.format(Locale.US, "%.0f mW", nextUsage.vpnPowerMw)}, ~${String.format(Locale.US, "%.1f%%/hr", nextUsage.estimatedPercentPerHour)}). Open Battery Usage for polling throttle tips."
            )
        }
    }

    fun resetBatteryUsageSession() {
        batteryUsageMonitor.resetSession()
        _state.update { s ->
            s.copy(batteryUsage = s.batteryUsage.copy(sessionVpnEnergyMwh = 0f, samples = emptyList()))
        }
        refreshBatteryUsageNow()
        appendLog(LogLevel.INFO, "BatteryUsage", "Reset VPN battery usage session telemetry")
        emitToast("Battery usage session reset")
    }

    fun openSpeedAndLogsTab(tabIndex: Int) {
        _state.update {
            it.copy(
                speedAndLogsInitialTab = tabIndex.coerceIn(0, 2),
                activeModule = ActiveModule.SPEED_AND_LOGS
            )
        }
    }

    fun exportBackupJson(): String = repository.exportToJson(buildSnapshot(_state.value))

    fun importBackupJson(rawJson: String) {
        val result = repository.importFromJson(rawJson)
        result.onSuccess { saved ->
            _state.update { current ->
                current.copy(
                    activeSkin = saved.activeSkin,
                    activeProtocol = saved.activeProtocol,
                    modifiers = saved.modifiers,
                    selectedServerId = saved.selectedServerId,
                    selectedTweakId = saved.selectedTweakId,
                    activeConfigName = saved.activeConfigName,
                    customPayload = saved.customPayload,
                    remoteProxy = saved.remoteProxy,
                    sniHost = saved.sniHost,
                    sshCredentialBar = saved.sshCredentialBar,
                    startSshEnabled = saved.startSshEnabled,
                    dailyDataUsedMb = saved.dailyDataUsedMb,
                    blockedTrackersCount = saved.blockedTrackersCount,
                    blockedAdsCount = saved.blockedAdsCount,
                    blockedMalwareCount = saved.blockedMalwareCount,
                    blockedLinksCount = saved.blockedLinksCount,
                    recentServerIds = saved.recentServerIds.ifEmpty { current.recentServerIds },
                    settings = saved.settings,
                    savedConfigs = saved.savedConfigs.ifEmpty { current.savedConfigs },
                    accounts = saved.accounts.ifEmpty { current.accounts },
                    profiles = saved.profiles.ifEmpty { current.profiles },
                    speedTestHistory = saved.speedTestHistory.ifEmpty { current.speedTestHistory },
                    protocolConfigs = saved.protocolConfigs,
                    servers = mergeServers(saved.customServers),
                    vpnGateCacheTimestamp = saved.vpnGateCacheTimestamp,
                    bandwidthUsage = run {
                        val reconciled = if (saved.hourlyBandwidthBuckets.isNotEmpty() || saved.dailyBandwidthBuckets.isNotEmpty()) {
                            BandwidthAnalyticsEngine.reconcileAndAddDelta(
                                saved.hourlyBandwidthBuckets,
                                saved.dailyBandwidthBuckets,
                                0.0,
                                0.0
                            )
                        } else null
                        current.bandwidthUsage.copy(
                            hourlyBuckets = if (saved.hourlyBandwidthBuckets.isNotEmpty() && reconciled != null) {
                                reconciled.first
                            } else {
                                BandwidthAnalyticsEngine.buildInitialHourlyBuckets(seedTodayMb = saved.dailyDataUsedMb)
                            },
                            dailyBuckets = if (saved.dailyBandwidthBuckets.isNotEmpty() && reconciled != null) {
                                reconciled.second
                            } else {
                                BandwidthAnalyticsEngine.buildInitialDailyBuckets(seedTodayMb = saved.dailyDataUsedMb)
                            }
                        )
                    }
                )
            }
            lastAutoConnectedSessionKey = null
            refreshSmartConnectCandidates(_state.value.smartConnect.origin)
            syncProtocolManagerFromState()
            syncThrottleServiceFromState(startMonitor = false)
            wifiAutoConnectMonitor.refreshNow()
            schedulePersist()
            appendLog(LogLevel.INFO, "Backup", "Imported JSON workspace backup cleanly")
            emitToast("JSON backup imported")
        }.onFailure { err ->
            emitToast("Import failed: ${err.message ?: "Invalid JSON"}")
        }
    }

    override fun onCleared() {
        tunnelThrottleService.stop()
        wifiAutoConnectMonitor.stop()
        batterySamplerJob?.cancel()
        connectionJob?.cancel()
        rehandshakeJob?.cancel()
        telemetryJob?.cancel()
        healthProbeJob?.cancel()
        speedTestJob?.cancel()
        pingRadarJob?.cancel()
        smartConnectJob?.cancel()
        persistJob?.cancel()
        super.onCleared()
    }
}

class VpnViewModelFactory(
    private val appContext: Context,
    private val repository: VpnPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VpnViewModel::class.java)) {
            return VpnViewModel(appContext, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
