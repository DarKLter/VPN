package com.example.model

import com.squareup.moshi.JsonClass

enum class VpnSkin(
    val id: String,
    val displayName: String,
    val shortName: String,
    val brandColorHex: Long,
    val isPart1Complete: Boolean
) {
    EXPRESS_VPN("expressvpn", "Crimson Pulse", "Crimson", 0xFFDA3940, true),
    HTTP_INJECTOR("http_injector", "Cobalt Injector", "Cobalt", 0xFF1565C0, true),
    HTTP_CUSTOM("http_custom", "Midnight Deck", "Midnight", 0xFF1E3A5F, true),
    PROTON_VPN("protonvpn", "Nebula Core", "Nebula", 0xFF6D4AFF, true),
    NORD_VPN("nordvpn", "Arctic Mesh", "Arctic", 0xFF4687FF, true),
    STRONGHOLD("stronghold", "Aegis Armor", "Aegis", 0xFF10B981, true),
    IZPH_PRO("izph_pro", "Neon Flux", "Neon", 0xFF00E5FF, true),
    VIP_SNIPHER("vip_snipher", "Solar Apex", "Apex", 0xFFF5B041, true)
}

enum class BackgroundTheme(val id: String, val label: String) {
    CYBER_GRID("cyber_grid", "Cyber Grid"),
    WORLD_MAP("world_map", "World Map"),
    TOPOGRAPHIC("topographic", "Topographic"),
    GLASSMORPHISM("glassmorphism", "Glassmorphism"),
    TACTICAL_HEX("tactical_hex", "Tactical Hex")
}

enum class ConnectionState(val label: String) {
    DISCONNECTED("DISCONNECTED"),
    CONNECTING("CONNECTING"),
    CONNECTED("CONNECTED"),
    RECONNECTING("RECONNECTING")
}

enum class SecureCoreHub(
    val code: String,
    val country: String,
    val flag: String,
    val lat: Double,
    val lng: Double
) {
    CH("CH", "Switzerland", "\uD83C\uDDE8\uD83C\uDDED", 47.3769, 8.5417),
    IS("IS", "Iceland", "\uD83C\uDDEE\uD83C\uDDF8", 64.1466, -21.9426),
    SE("SE", "Sweden", "\uD83C\uDDF8\uD83C\uDDEA", 59.3293, 18.0686)
}

enum class NordSpecialty(val label: String, val subtitle: String) {
    DOUBLE_VPN("Double VPN", "2-hop encrypted relay"),
    ONION_OVER_VPN("Onion Over VPN", "Tor privacy layer"),
    OBFUSCATED("Obfuscated Servers", "Stealth Anti-DPI bypass"),
    P2P("P2P", "High-speed file sharing"),
    DEDICATED_IP("Dedicated IP", "Static private endpoint"),
    CUSTOM_TUNNEL("SoftEther / V2Ray / SSH", "Custom protocol engine")
}

@JsonClass(generateAdapter = true)
data class MeshnetDevice(
    val id: String,
    val name: String,
    val deviceType: String,
    val meshIp: String,
    val online: Boolean,
    val isVps: Boolean = false
)

enum class TunnelProtocol(
    val id: String,
    val displayName: String,
    val shortTag: String,
    val defaultPort: Int
) {
    SSH("ssh", "SSH (Dropbear / OpenSSH)", "SSH", 443),
    VLESS("vless", "V2Ray / Xray (VLESS)", "VLESS", 443),
    VMESS("vmess", "V2Ray / Xray (VMess)", "VMESS", 443),
    TROJAN("trojan", "Trojan-GFW / TLS", "TROJAN", 443),
    SHADOWSOCKS("shadowsocks", "Shadowsocks (AEAD)", "SS", 8388),
    DNSTT("dnstt", "SlowDNS (DNSTT)", "DNSTT", 53),
    HYSTERIA2("hysteria2", "Hysteria 2 (QUIC/UDP)", "HY2", 443),
    SOFTETHER("softether", "SoftEther SSL-VPN", "SOFTETHER", 443),
    OPENVPN("openvpn", "OpenVPN (TCP/UDP)", "OVPN", 1194),
    WIREGUARD("wireguard", "WireGuard Kernel", "WG", 51820),
    IKEV2("ikev2", "IKEv2 / IPsec (MOBIKE)", "IKEV2", 500),
    UDP_CUSTOM("udp_custom", "UDP Custom Raw", "UDP-C", 36712),
    DIRECT("direct", "Direct / Native", "DIRECT", 80)
}

enum class ProtocolOptimizerChoice(
    val displayName: String,
    val protocol: TunnelProtocol,
    val badge: String,
    val recommendedPort: Int,
    val recommendedMtu: Int,
    val recommendedKeepAliveSec: Int,
    val transportSummary: String,
    val restrictedNetworkTip: String
) {
    WIREGUARD(
        displayName = "WireGuard",
        protocol = TunnelProtocol.WIREGUARD,
        badge = "HIGH SPEED",
        recommendedPort = 51820,
        recommendedMtu = 1420,
        recommendedKeepAliveSec = 25,
        transportSummary = "UDP 51820 • Noise_IKpsk2",
        restrictedNetworkTip = "Lowest latency & battery draw on open mobile/broadband networks."
    ),
    OPENVPN(
        displayName = "OpenVPN",
        protocol = TunnelProtocol.OPENVPN,
        badge = "FIREWALL READY",
        recommendedPort = 443,
        recommendedMtu = 1380,
        recommendedKeepAliveSec = 30,
        transportSummary = "TCP 443 • TLS-Crypt v2",
        restrictedNetworkTip = "Blends with standard HTTPS :443 traffic on strict corporate or hotel firewalls."
    ),
    IKEV2(
        displayName = "IKEv2",
        protocol = TunnelProtocol.IKEV2,
        badge = "MOBILE ROAMING",
        recommendedPort = 500,
        recommendedMtu = 1360,
        recommendedKeepAliveSec = 45,
        transportSummary = "UDP 500/4500 • IPsec MOBIKE",
        restrictedNetworkTip = "Fastest seamless handoff across Wi-Fi and 4G/5G switches in restricted NAT environments."
    )
}

@JsonClass(generateAdapter = true)
data class TunnelModifierFlags(
    val usePayload: Boolean = true,
    val useHttpProxy: Boolean = false,
    val useTlsStunnel: Boolean = true,
    val useTlsProxy: Boolean = false,
    val useWebSocket: Boolean = true,
    val autoReplace200: Boolean = true,
    val enableDns: Boolean = true,
    val enableIpv6: Boolean = false,
    val antiDpiFragment: Boolean = true,
    val dataCompression: Boolean = false,
    val forwardUdpGw: Boolean = true
)

enum class ServerCategory(val label: String) {
    FREE("Free"),
    VPNGATE("VPN Gate"),
    VIP("VIP"),
    GAMING("Gaming"),
    STREAMING("Streaming"),
    SECURE_CORE("Secure Core"),
    OWN("Own Server")
}

@JsonClass(generateAdapter = true)
data class ServerNode(
    val id: String,
    val name: String,
    val country: String,
    val countryCode: String,
    val flag: String,
    val city: String,
    val lat: Double,
    val lng: Double,
    val host: String,
    val ip: String,
    val port: Int,
    val pingMs: Int,
    val loadPercent: Int,
    val category: ServerCategory,
    val protocols: List<TunnelProtocol>,
    val signalStrength: Int,
    val ovpnFileIndex: Int? = null,
    val isCustom: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TweakPreset(
    val id: String,
    val name: String,
    val category: String,
    val protocol: TunnelProtocol,
    val modifiers: TunnelModifierFlags,
    val sni: String,
    val remoteProxy: String,
    val payload: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class VpnAccount(
    val id: String,
    val username: String,
    val passwordOrUuid: String,
    val serverId: String,
    val protocol: TunnelProtocol,
    val createdAt: String,
    val expiresAt: String,
    val dataLimitGb: Int?,
    val dataUsedMb: Double,
    val maxDevices: Int,
    val active: Boolean,
    val uri: String
)

enum class ConfigFormat(val ext: String) {
    EHI("ehi"),
    HC("hc"),
    OVPN("ovpn"),
    CONF("conf"),
    NPV4("npv4"),
    HAT("hat"),
    JSON("json")
}

@JsonClass(generateAdapter = true)
data class ConfigLockFlags(
    val payload: Boolean = true,
    val proxy: Boolean = true,
    val sni: Boolean = true,
    val credentials: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SavedConfig(
    val id: String,
    val name: String,
    val format: ConfigFormat,
    val locked: Boolean,
    val encryptedBlob: String? = null,
    val salt: String? = null,
    val iv: String? = null,
    val demoPasswordHint: String? = null,
    val lockFlags: ConfigLockFlags = ConfigLockFlags(),
    val expiryDate: String? = null,
    val creatorNote: String? = null,
    val rawPayload: String? = null,
    val rawSni: String? = null,
    val rawProxy: String? = null,
    val rawProtocol: TunnelProtocol = TunnelProtocol.SSH,
    val createdAt: String
)

@JsonClass(generateAdapter = true)
data class AdvancedProfile(
    val id: String,
    val name: String,
    val skin: VpnSkin,
    val serverId: String,
    val protocol: TunnelProtocol,
    val tweakId: String? = null,
    val sni: String,
    val remoteProxy: String,
    val payload: String,
    val dnsPreset: String,
    val killSwitch: Boolean,
    val antiDpi: Boolean
)

enum class LogLevel(val tag: String) {
    INFO("INFO"),
    HANDSHAKE("HANDSHAKE"),
    TRAFFIC("TRAFFIC"),
    WARN("WARN"),
    ERROR("ERROR")
}

@JsonClass(generateAdapter = true)
data class LogEntry(
    val id: String,
    val timestamp: String,
    val level: LogLevel,
    val source: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class SpeedTestResult(
    val id: String,
    val timestamp: String,
    val serverName: String,
    val protocol: TunnelProtocol,
    val pingMs: Int,
    val jitterMs: Int,
    val downloadMbps: Double,
    val uploadMbps: Double
)

@JsonClass(generateAdapter = true)
data class BandwidthSample(
    val downloadKbps: Float,
    val uploadKbps: Float
)

@JsonClass(generateAdapter = true)
data class BandwidthBucket(
    val label: String,
    val epochKey: Long,
    val downloadMb: Double,
    val uploadMb: Double
) {
    val totalMb: Double get() = downloadMb + uploadMb
}

enum class BandwidthUsageRange(val label: String) {
    DAILY_24H("Daily 24h"),
    WEEKLY_7D("Weekly 7d")
}

enum class BandwidthChartStyle(val label: String) {
    AREA("Area"),
    BAR("Bar")
}

enum class BandwidthSeriesFilter(val label: String) {
    ALL("All"),
    DOWNLOAD("Down"),
    UPLOAD("Up")
}

data class BandwidthUsageState(
    val hourlyBuckets: List<BandwidthBucket> = emptyList(),
    val dailyBuckets: List<BandwidthBucket> = emptyList(),
    val selectedRange: BandwidthUsageRange = BandwidthUsageRange.DAILY_24H,
    val chartStyle: BandwidthChartStyle = BandwidthChartStyle.AREA,
    val seriesFilter: BandwidthSeriesFilter = BandwidthSeriesFilter.ALL,
    val dashboardExpanded: Boolean = false
)

enum class NetShieldLevel(val label: String) {
    OFF("Off"),
    MALWARE_ONLY("Malware Only"),
    FULL_BLOCK("Malware, Ads & Trackers")
}

enum class SplitTunnelMode(val label: String) {
    ALL_APPS("All Apps"),
    INCLUDE_ONLY("Tunnel Only Selected"),
    EXCLUDE_SELECTED("Bypass Selected"),
    BLOCKED_P2P("Blocked P2P / Torrent")
}

enum class GeoIpAction(val label: String) {
    DIRECT("Direct"),
    PROXY("Proxy"),
    BLOCK("Block")
}

@JsonClass(generateAdapter = true)
data class GeoIpRule(
    val id: String,
    val matchType: String,
    val pattern: String,
    val action: GeoIpAction,
    val enabled: Boolean = true
)

data class RemoteUpdateInfo(
    val version: String,
    val title: String,
    val description: String,
    val size: String,
    val adsEnabled: Boolean
)

enum class SpeedTestStage(val label: String) {
    IDLE("Ready"),
    PING("1/3 Ping & Jitter"),
    DOWNLOAD("2/3 Download Speed"),
    UPLOAD("3/3 Upload Speed"),
    DONE("Benchmark Complete")
}

data class WatchdogRuntimeState(
    val serviceRunning: Boolean = false,
    val networkTransport: String = "Wi-Fi",
    val isNetworkValidated: Boolean = true,
    val isReconnecting: Boolean = false,
    val currentAttempt: Int = 0,
    val maxAttempts: Int = 5,
    val nextRetryInSec: Int = 0,
    val lastEventReason: String = "Standby",
    val successfulRecoveries: Int = 0
)

data class KillSwitchRuntimeState(
    val isTrafficBlocked: Boolean = false,
    val vpnPermissionGranted: Boolean = false,
    val enforcedViaVpnTun: Boolean = false,
    val blockedPacketsCount: Long = 0L,
    val blockedBytesCount: Long = 0L,
    val lockReason: String = "Standby"
)

enum class ProbeTransportMode(val label: String) {
    IDLE("IDLE"),
    ICMP("ICMP"),
    TCP_FALLBACK("TCP RTT"),
    TIMEOUT("TIMEOUT")
}

enum class TunnelHealthGrade(val label: String) {
    IDLE("IDLE"),
    EXCELLENT("EXCELLENT"),
    GOOD("GOOD"),
    FAIR("FAIR"),
    DEGRADED("DEGRADED"),
    OFFLINE("OFFLINE")
}

data class TunnelHealthSample(
    val timestampMs: Long,
    val latencyMs: Float?,
    val jitterMs: Float,
    val probeMode: ProbeTransportMode,
    val targetHost: String
)

data class TunnelHealthState(
    val expanded: Boolean = false,
    val useCloudflareTarget: Boolean = false,
    val isProbing: Boolean = false,
    val activeTarget: String = "1.1.1.1",
    val lastProbeMode: ProbeTransportMode = ProbeTransportMode.IDLE,
    val currentLatencyMs: Int? = null,
    val avgLatencyMs: Int? = null,
    val minLatencyMs: Int? = null,
    val jitterMs: Float = 0f,
    val packetLossPercent: Float = 0f,
    val probesSent: Int = 0,
    val probesLost: Int = 0,
    val grade: TunnelHealthGrade = TunnelHealthGrade.IDLE,
    val samples: List<TunnelHealthSample> = emptyList()
)

data class UserOriginNode(
    val label: String = "Manila, PH",
    val countryCode: String = "PH",
    val lat: Double = 14.5995,
    val lng: Double = 120.9842,
    val isManualOverride: Boolean = false,
    val sourceLabel: String = "Timezone"
)

data class SmartConnectCandidate(
    val serverId: String,
    val serverName: String,
    val flag: String,
    val city: String,
    val countryCode: String,
    val lat: Double,
    val lng: Double,
    val distanceKm: Int,
    val livePingMs: Int?,
    val probeMode: ProbeTransportMode = ProbeTransportMode.IDLE,
    val isProbing: Boolean = false,
    val isWinner: Boolean = false
)

data class SmartConnectState(
    val isRunning: Boolean = false,
    val origin: UserOriginNode = UserOriginNode(),
    val candidates: List<SmartConnectCandidate> = emptyList(),
    val winnerServerId: String? = null,
    val statusMessage: String = "Ready — pings 3 closest regional hubs"
)

data class TunnelThrottleRuntimeState(
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val isSystemPowerSave: Boolean = false,
    val isThrottlingActive: Boolean = false,
    val effectiveKeepAliveSec: Int = 30,
    val effectiveProbeIntervalSec: Int = 2,
    val triggerReason: String = "Normal Power (Full Frequency)"
)

data class TunnelHeatmapBucket(
    val minuteEpoch: Long,
    val label: String,
    val probesSent: Int,
    val probesLost: Int,
    val packetLossPercent: Float,
    val avgLatencyMs: Int? = null,
    val maxLatencyMs: Int? = null
)

data class TunnelHeatmapState(
    val buckets: List<TunnelHeatmapBucket> = emptyList(),
    val lastUpdatedMs: Long = 0L
)

enum class AutoConnectTargetMode(val label: String) {
    SMART_CONNECT("Smart Connect"),
    SPECIFIC_SERVER("Specific Server")
}

@JsonClass(generateAdapter = true)
data class AutoConnectRule(
    val id: String,
    val ssidPattern: String,
    val enabled: Boolean = true,
    val targetMode: AutoConnectTargetMode = AutoConnectTargetMode.SMART_CONNECT,
    val targetServerId: String? = null
)

data class WifiNetworkSnapshot(
    val isWifiConnected: Boolean = false,
    val detectedSsid: String? = null,
    val isCaptivePortal: Boolean = false,
    val isUntrustedPublic: Boolean = false,
    val ssidPermissionGranted: Boolean = false,
    val networkSessionKey: String = "",
    val lastEvaluatedAtMs: Long = 0L,
    val lastMatchSummary: String = "Standby — waiting for matching Wi-Fi network"
)

enum class BatteryDrainLevel(val label: String) {
    CHARGING("CHARGING"),
    LOW("EFFICIENT"),
    MODERATE("MODERATE"),
    HIGH("HIGH DRAIN")
}

data class BatteryDrainTip(
    val id: String,
    val title: String,
    val detail: String,
    val recommendedSetting: String,
    val estimatedSavings: String
)

data class BatteryUsageSample(
    val timestampMs: Long,
    val vpnPowerMw: Float,
    val deviceCurrentMa: Float
)

data class BatteryUsageState(
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val voltageMv: Int = 3920,
    val temperatureC: Float = 31.5f,
    val deviceCurrentMa: Float = 0f,
    val vpnPowerMw: Float = 0f,
    val sessionVpnEnergyMwh: Float = 0f,
    val estimatedPercentPerHour: Float = 0f,
    val usesHardwareFuelGauge: Boolean = false,
    val drainLevel: BatteryDrainLevel = BatteryDrainLevel.LOW,
    val encryptionSharePct: Int = 45,
    val probeSharePct: Int = 25,
    val keepAliveSharePct: Int = 20,
    val telemetrySharePct: Int = 10,
    val samples: List<BatteryUsageSample> = emptyList(),
    val advisoryTips: List<BatteryDrainTip> = emptyList(),
    val lastSampledAtMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AppSettings(
    val nightMode: Boolean = true,
    val mobileFrameMode: Boolean = false,
    val backgroundTheme: BackgroundTheme = BackgroundTheme.CYBER_GRID,
    val showNotificationSpeedBar: Boolean = true,
    val autoReconnect: Boolean = true,
    val reconnectOnNetworkSwitch: Boolean = true,
    val maxReconnectAttempts: Int = 5, // 0 = Unlimited
    val reconnectBaseDelaySec: Int = 2,
    val wakeLock: Boolean = true,
    val keepAliveSec: Int = 30,
    val tcpFastOpen: Boolean = true,
    val mtu: Int = 1420,
    val protocolOptimizer: ProtocolOptimizerChoice = ProtocolOptimizerChoice.WIREGUARD,
    val tunnelThrottleEnabled: Boolean = true,
    val tunnelThrottleManualForce: Boolean = false,
    val tunnelThrottleBatteryThreshold: Int = 20,
    val sendBufferKb: Int = 64,
    val recvBufferKb: Int = 64,
    val udpgwPort: Int = 7300,
    val tlsFragmentLength: String = "10-50",
    val tlsFragmentInterval: String = "10-20ms",
    val tlsPadding: Boolean = true,
    val mixedSniCase: Boolean = true,
    val utlsFingerprint: String = "chrome_124",
    val dnsPrimary: String = "1.1.1.1",
    val dnsSecondary: String = "8.8.8.8",
    val dohUrl: String = "https://cloudflare-dns.com/dns-query",
    val bypassLan: Boolean = true,
    val killSwitch: Boolean = false,
    val dnsLeakProtection: Boolean = true,
    val netShieldLevel: NetShieldLevel = NetShieldLevel.FULL_BLOCK,
    val webRtcLock: Boolean = true,
    val autoConnectRulesEnabled: Boolean = true,
    val autoConnectUntrustedWifi: Boolean = true,
    val untrustedWifiTargetMode: AutoConnectTargetMode = AutoConnectTargetMode.SMART_CONNECT,
    val untrustedWifiTargetServerId: String? = null,
    val autoConnectRules: List<AutoConnectRule> = listOf(
        AutoConnectRule(
            id = "ac-airport",
            ssidPattern = "Airport_Free*",
            enabled = true,
            targetMode = AutoConnectTargetMode.SMART_CONNECT,
            targetServerId = null
        ),
        AutoConnectRule(
            id = "ac-cafe",
            ssidPattern = "Cafe_Guest_WiFi",
            enabled = true,
            targetMode = AutoConnectTargetMode.SPECIFIC_SERVER,
            targetServerId = "srv-sg-1"
        )
    ),
    val splitTunnelMode: SplitTunnelMode = SplitTunnelMode.EXCLUDE_SELECTED,
    val selectedApps: List<String> = listOf("com.android.chrome", "org.telegram.messenger", "com.omni.mobilebanking"),
    val blockedPackages: List<String> = listOf("com.bittorrent.client", "com.utorrent.client"),
    val hotshareEnabled: Boolean = false,
    val hotsharePort: Int = 8080,
    // Part 2 protection, multi-hop & Meshnet controls
    val secureCoreEnabled: Boolean = false,
    val secureCoreHub: SecureCoreHub = SecureCoreHub.CH,
    val vpnAcceleratorEnabled: Boolean = true,
    val adBlockerEnabled: Boolean = true,
    val threatManagerEnabled: Boolean = true,
    val maliciousLinkGuardEnabled: Boolean = true,
    val meshnetRouteThroughVps: Boolean = false,
    // Part 6 DNS/IPv6, HTTP patch & GeoIP routing rules
    val dnsIpv6: String = "2606:4700:4700::1111",
    val httpPatchStatusLine: String = "HTTP/1.1 200 OK",
    val geoIpRules: List<GeoIpRule> = listOf(
        GeoIpRule("geo-1", "GeoIP", "private,lan", GeoIpAction.DIRECT, true),
        GeoIpRule("geo-2", "Domain", "geosite:category-ads-all", GeoIpAction.BLOCK, true),
        GeoIpRule("geo-3", "GeoIP", "cn,ru,ir", GeoIpAction.PROXY, true),
        GeoIpRule("geo-4", "Domain", "geosite:netflix,youtube", GeoIpAction.PROXY, true)
    )
)

enum class ActiveModule(val title: String, val shortLabel: String) {
    DASHBOARD("Dashboard", "Dashboard"),
    TUNNEL_HEALTH("Tunnel Health", "Tunnel Health"),
    BANDWIDTH_TRENDS("Bandwidth Trends", "Bandwidth Trends"),
    BATTERY_USAGE("Battery Usage Monitor", "Battery Usage"),
    PROTOCOLS_PAYLOAD("Protocols & Payload Studio", "Protocols & Payload"),
    CONFIG_UNLOCKER("Config Vault & Unlocker", "Config Unlocker"),
    SNI_FINDER("SNI Finder & IP Hunter", "SNI Finder"),
    OWN_SERVER_VPS("Own Server, SoftEther & VPS", "Own Server & VPS"),
    SPEED_AND_LOGS("Log Tabs", "Log Tabs"),
    SERVERS("Global Servers Directory", "Servers"),
    ACCOUNTS("Account Manager", "Accounts"),
    TOOLS("Tunneling Tools Hub", "Tools"),
    BUILD_DEPLOY("Build & Deploy Guide", "Build & Deploy"),
    SETTINGS("OmniTunnel Settings", "Settings")
}

sealed interface ActiveModal {
    data object None : ActiveModal
    data object TunnelTypeMatrix : ActiveModal
    data object ServerPicker : ActiveModal
    data object TweakPresetPicker : ActiveModal
    data object PayloadEditor : ActiveModal
    data object SniProxyEditor : ActiveModal
    data object ConfigAction : ActiveModal
}

@JsonClass(generateAdapter = true)
data class PersistedVpnSnapshot(
    val activeSkin: VpnSkin = VpnSkin.EXPRESS_VPN,
    val activeProtocol: TunnelProtocol = TunnelProtocol.SSH,
    val modifiers: TunnelModifierFlags = TunnelModifierFlags(),
    val selectedServerId: String = "srv-sg-1",
    val selectedTweakId: String = "twk-ws-cf",
    val activeConfigName: String = "sg-ws-tls.ehi",
    val customPayload: String = "GET wss://cdn.cloudflare-edge.net/ HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf]User-Agent: OmniTunnel/2026[crlf][crlf]",
    val remoteProxy: String = "104.21.48.192:443",
    val sniHost: String = "cdn.cloudflare-edge.net",
    val sshCredentialBar: String = "sg1.omnitunnel.net:443@omni_pro:Ultra2026!",
    val startSshEnabled: Boolean = true,
    val dailyDataUsedMb: Double = 48.6,
    val blockedTrackersCount: Int = 142,
    val blockedAdsCount: Int = 89,
    val blockedMalwareCount: Int = 14,
    val blockedLinksCount: Int = 7,
    val recentServerIds: List<String> = listOf("srv-sg-1", "srv-jp-1", "srv-de-1", "srv-us-1"),
    val settings: AppSettings = AppSettings(),
    val savedConfigs: List<SavedConfig> = emptyList(),
    val accounts: List<VpnAccount> = emptyList(),
    val profiles: List<AdvancedProfile> = emptyList(),
    val speedTestHistory: List<SpeedTestResult> = emptyList(),
    val protocolConfigs: ProtocolStudioConfigs = ProtocolStudioConfigs(),
    val customServers: List<ServerNode> = emptyList(),
    val vpnGateCacheTimestamp: String = "Cached just now",
    val hourlyBandwidthBuckets: List<BandwidthBucket> = emptyList(),
    val dailyBandwidthBuckets: List<BandwidthBucket> = emptyList()
)

data class VpnAppState(
    val activeSkin: VpnSkin = VpnSkin.EXPRESS_VPN,
    val activeModule: ActiveModule = ActiveModule.DASHBOARD,
    val activeModal: ActiveModal = ActiveModal.None,
    val commandBarExpanded: Boolean = true,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val activeProtocol: TunnelProtocol = TunnelProtocol.SSH,
    val modifiers: TunnelModifierFlags = TunnelModifierFlags(),
    val servers: List<ServerNode> = emptyList(),
    val selectedServerId: String = "srv-sg-1",
    val recentServerIds: List<String> = listOf("srv-sg-1", "srv-jp-1", "srv-de-1", "srv-us-1"),
    val activeSpecialty: NordSpecialty? = null,
    val meshnetDevices: List<MeshnetDevice> = emptyList(),
    val tweakPresets: List<TweakPreset> = emptyList(),
    val selectedTweakId: String = "twk-ws-cf",
    val activeConfigName: String = "sg-ws-tls.ehi",
    val customPayload: String = "",
    val remoteProxy: String = "104.21.48.192:443",
    val sniHost: String = "cdn.cloudflare-edge.net",
    val sshCredentialBar: String = "sg1.omnitunnel.net:443@omni_pro:Ultra2026!",
    val startSshEnabled: Boolean = true,
    val sessionDurationSec: Long = 0L,
    val downloadKbps: Float = 0f,
    val uploadKbps: Float = 0f,
    val dailyDataUsedMb: Double = 48.6,
    val bandwidthHistory: List<BandwidthSample> = emptyList(),
    val blockedTrackersCount: Int = 142,
    val blockedAdsCount: Int = 89,
    val blockedMalwareCount: Int = 14,
    val blockedLinksCount: Int = 7,
    val isPingRadarSweeping: Boolean = false,
    val realIp: String = "192.168.43.108 (Local ISP)",
    val maskedIp: String = "192.168.43.108 (Unprotected)",
    val logs: List<LogEntry> = emptyList(),
    val savedConfigs: List<SavedConfig> = emptyList(),
    val accounts: List<VpnAccount> = emptyList(),
    val profiles: List<AdvancedProfile> = emptyList(),
    val speedTestHistory: List<SpeedTestResult> = emptyList(),
    val isSpeedTestRunning: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val protocolConfigs: ProtocolStudioConfigs = ProtocolStudioConfigs(),
    val configVaultInitialTab: Int = 0,
    val pendingInspectConfigId: String? = null,
    // Part 5 live IP test, VPN Gate cache & directory sweep state
    val vpnGateCacheTimestamp: String = "Cached just now",
    val isPingingAllServers: Boolean = false,
    val livePublicIp: String = "Not tested yet",
    val livePublicIsp: String = "Tap Run IP Address Test",
    val livePublicLocation: String = "—",
    val liveIpError: String? = null,
    val isTestingPublicIp: Boolean = false,
    // Part 6 live speed test gauge, remote panel update modal & deep-link tabs
    val speedTestStage: SpeedTestStage = SpeedTestStage.IDLE,
    val speedTestLiveMbps: Float = 0f,
    val speedTestLivePingMs: Int = 0,
    val speedTestLiveJitterMs: Int = 0,
    val speedTestDownSeries: List<Float> = emptyList(),
    val speedTestUpSeries: List<Float> = emptyList(),
    val remoteUpdateInfo: RemoteUpdateInfo? = null,
    val showRemoteUpdateModal: Boolean = false,
    val ownServerInitialTab: Int = 0,
    val settingsInitialTab: Int = 0,
    val speedAndLogsInitialTab: Int = 0,
    // Service-based Auto-Reconnect & Network Watchdog runtime telemetry
    val watchdog: WatchdogRuntimeState = WatchdogRuntimeState(),
    // Network-Level Kill Switch (VpnService Blackhole TUN) runtime telemetry
    val killSwitchState: KillSwitchRuntimeState = KillSwitchRuntimeState(),
    // Real-time Tunnel Health active ICMP / TCP RTT monitor state
    val tunnelHealth: TunnelHealthState = TunnelHealthState(),
    // Automated Smart Connect & Geodesic Map state
    val smartConnect: SmartConnectState = SmartConnectState(),
    // Daily (24h) & Weekly (7d) VPN Bandwidth Usage Analytics state
    val bandwidthUsage: BandwidthUsageState = BandwidthUsageState(),
    // Battery-Saving Tunnel Throttle live power telemetry
    val tunnelThrottle: TunnelThrottleRuntimeState = TunnelThrottleRuntimeState(),
    // Real-time 60-minute packet-loss Tunnel Heatmap state
    val tunnelHeatmap: TunnelHeatmapState = TunnelHeatmapState(),
    // Live Wi-Fi & Public Network Auto-Connect monitor telemetry
    val wifiAutoConnect: WifiNetworkSnapshot = WifiNetworkSnapshot(),
    // Background VPN Battery Usage monitor & advisory polling tips
    val batteryUsage: BatteryUsageState = BatteryUsageState()
) {
    val activeServer: ServerNode?
        get() = servers.find { it.id == selectedServerId } ?: servers.firstOrNull()

    val activeTweak: TweakPreset?
        get() = tweakPresets.find { it.id == selectedTweakId } ?: tweakPresets.firstOrNull()

    /**
     * Auto-matches the nearest (lowest-ping) starter node as the World Map origin,
     * picking the next-nearest node if the nearest node is itself the exit server.
     */
    val originServer: ServerNode?
        get() {
            val sorted = servers.sortedBy { it.pingMs }
            return sorted.firstOrNull { it.id != selectedServerId } ?: sorted.firstOrNull()
        }
}
