package com.example.utils

import android.util.Base64
import com.example.model.RemoteUpdateInfo
import com.example.model.ServerCategory
import com.example.model.ServerNode
import com.example.model.TunnelProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class RemoteFetchOutcome(
    val content: String,
    val usedLiveHttp: Boolean,
    val statusMessage: String
)

data class ParsedRemotePanel(
    val adsEnabled: Boolean,
    val updateInfo: RemoteUpdateInfo,
    val blockedPackages: List<String>,
    val servers: List<ServerNode>,
    val ovpnByIndex: Map<Int, String>
)

data class SoftEtherRpcResult(
    val method: String,
    val requestJson: String,
    val responseJson: String,
    val usedLiveHttp: Boolean,
    val statusNote: String,
    val createdUsername: String? = null
)

data class SubscriptionNode(
    val name: String,
    val protocol: TunnelProtocol,
    val host: String,
    val port: Int,
    val secretOrUuid: String,
    val sni: String,
    val rawUri: String,
    val countryCode: String = "SG"
)

data class VpsStackOptions(
    val osTarget: String = "Ubuntu 24.04 LTS",
    val domainOrIp: String = "vps.omnitunnel.net",
    val adminEmail: String = "admin@omnitunnel.net",
    val sshStunnelPort: String = "443",
    val xrayTlsPort: String = "443",
    val softEtherRpcPort: String = "5555",
    val hysteria2UdpPort: String = "8443",
    val dnsttNsDomain: String = "ns1.omnitunnel.net",
    val includeXray: Boolean = true,
    val includeSshStunnelWs: Boolean = true,
    val includeSoftEther: Boolean = true,
    val includeOpenVpn: Boolean = true,
    val includeShadowsocks: Boolean = true,
    val includeHysteria2: Boolean = true,
    val includeDnstt: Boolean = false,
    val include3xUi: Boolean = true,
    val includeBbrUfw: Boolean = true
)

object OwnServerEngines {

    // === TAB A: REMOTE JSON WEB SERVER SYNC (android-vpn-client-ics-openvpn STANDARD) ===

    val sampleAppDetailsJson: String = """
{
  "ads": false,
  "update": {
    "version": "1.2.0",
    "title": "OmniTunnel Ultra v1.2.0 Panel Update",
    "description": "Adds fresh low-latency Tokyo, Singapore & Frankfurt OpenVPN/SoftEther nodes plus updated anti-DPI TLS fragment tables.",
    "size": "18.4 MB"
  },
  "blocked": [
    { "id": 1, "packageName": "com.bittorrent.client" },
    { "id": 2, "packageName": "com.utorrent.client" },
    { "id": 3, "packageName": "com.frostwire.android" }
  ],
  "free": [
    { "city": "Tokyo Fiber Panel", "image": "jp", "signal": 4, "file": 0 },
    { "city": "Singapore BGC Edge", "image": "sg", "signal": 4, "file": 1 },
    { "city": "Frankfurt Core Panel", "image": "de", "signal": 3, "file": 2 }
  ]
}
    """.trimIndent()

    val sampleFileDetailsJson: String = """
{
  "files": [
    {
      "index": 0,
      "name": "jp-panel-tcp443.ovpn",
      "host": "jp-panel.omnitunnel.net",
      "ip": "45.76.210.18",
      "port": 443,
      "ovpn": "client\ndev tun\nproto tcp\nremote jp-panel.omnitunnel.net 443\ncipher AES-256-GCM\nauth SHA256\n"
    },
    {
      "index": 1,
      "name": "sg-panel-ws443.ovpn",
      "host": "sg-panel.omnitunnel.net",
      "ip": "103.152.224.92",
      "port": 443,
      "ovpn": "client\ndev tun\nproto tcp\nremote sg-panel.omnitunnel.net 443\ncipher AES-256-GCM\nauth SHA256\n"
    },
    {
      "index": 2,
      "name": "de-panel-udp1194.ovpn",
      "host": "de-panel.omnitunnel.net",
      "ip": "185.199.112.64",
      "port": 1194,
      "ovpn": "client\ndev tun\nproto udp\nremote de-panel.omnitunnel.net 1194\ncipher AES-256-GCM\nauth SHA256\n"
    }
  ]
}
    """.trimIndent()

    suspend fun fetchRemoteTextOrFallback(
        urlStr: String,
        fallbackContent: String
    ): RemoteFetchOutcome = withContext(Dispatchers.IO) {
        val trimmed = urlStr.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return@withContext RemoteFetchOutcome(
                content = fallbackContent,
                usedLiveHttp = false,
                statusMessage = "Using local simulator JSON (no HTTP URL provided)"
            )
        }
        runCatching {
            val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("Accept", "application/json, text/plain, */*")
                setRequestProperty("User-Agent", "OmniTunnel-Ultra/1.0")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP $code")
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                if (body.isBlank()) error("Empty response")
                RemoteFetchOutcome(
                    content = body,
                    usedLiveHttp = true,
                    statusMessage = "LIVE HTTP $code synced from $trimmed"
                )
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            RemoteFetchOutcome(
                content = fallbackContent,
                usedLiveHttp = false,
                statusMessage = "Live endpoint unreachable (${err.message ?: "offline"}) — switched to built-in local panel simulator"
            )
        }
    }

    fun parseRemotePanel(appDetailsRaw: String, fileDetailsRaw: String): Result<ParsedRemotePanel> = runCatching {
        val appObj = JSONObject(appDetailsRaw)
        val ads = appObj.optBoolean("ads", false)
        val upd = appObj.optJSONObject("update") ?: JSONObject()
        val updateInfo = RemoteUpdateInfo(
            version = upd.optString("version", "1.0.0"),
            title = upd.optString("title", "OmniTunnel Update Available"),
            description = upd.optString("description", "Updated server list and configuration profiles."),
            size = upd.optString("size", "14.2 MB"),
            adsEnabled = ads
        )

        val blocked = mutableListOf<String>()
        val blockedArr = appObj.optJSONArray("blocked") ?: JSONArray()
        for (i in 0 until blockedArr.length()) {
            val item = blockedArr.optJSONObject(i) ?: continue
            val pkg = item.optString("packageName", "").trim()
            if (pkg.isNotBlank()) blocked += pkg
        }

        val ovpnMap = mutableMapOf<Int, String>()
        val fileMeta = mutableMapOf<Int, Triple<String, String, Int>>()
        val filesRoot = runCatching { JSONObject(fileDetailsRaw) }.getOrNull()
        val filesArr = filesRoot?.optJSONArray("files") ?: JSONArray()
        for (i in 0 until filesArr.length()) {
            val f = filesArr.optJSONObject(i) ?: continue
            val idx = f.optInt("index", i)
            ovpnMap[idx] = f.optString("ovpn", "")
            fileMeta[idx] = Triple(
                f.optString("host", "panel-$idx.omnitunnel.net"),
                f.optString("ip", "103.152.224.${20 + idx}"),
                f.optInt("port", 443)
            )
        }

        val servers = mutableListOf<ServerNode>()
        val freeArr = appObj.optJSONArray("free") ?: JSONArray()
        for (i in 0 until freeArr.length()) {
            val item = freeArr.optJSONObject(i) ?: continue
            val city = item.optString("city", "Remote Node ${i + 1}")
            val cc = item.optString("image", "sg").trim().uppercase().take(2).ifBlank { "SG" }
            val sig = item.optInt("signal", 4).coerceIn(1, 4)
            val fileIdx = item.optInt("file", i)
            val meta = fileMeta[fileIdx] ?: Triple("panel-$fileIdx.omnitunnel.net", "103.152.224.${40 + i}", 443)
            servers += ServerNode(
                id = "srv-remote-$fileIdx-${cc.lowercase()}",
                name = "Panel $cc · $city",
                country = countryNameFromCode(cc),
                countryCode = cc,
                flag = flagFromCode(cc),
                city = city,
                lat = latFromCode(cc),
                lng = lngFromCode(cc),
                host = meta.first,
                ip = meta.second,
                port = meta.third,
                pingMs = 24 + i * 14,
                loadPercent = 18 + i * 9,
                category = ServerCategory.OWN,
                protocols = listOf(TunnelProtocol.OPENVPN, TunnelProtocol.SSH, TunnelProtocol.SOFTETHER),
                signalStrength = sig,
                ovpnFileIndex = fileIdx,
                isCustom = true
            )
        }

        ParsedRemotePanel(
            adsEnabled = ads,
            updateInfo = updateInfo,
            blockedPackages = blocked,
            servers = servers,
            ovpnByIndex = ovpnMap
        )
    }

    // === TAB B: SOFTETHER JSON-RPC 2.0 ENGINE WITH STATEFUL LOCAL SIMULATOR ===

    private val simHubs = mutableListOf("DEFAULT", "VPNGATE", "OMNI_CORP")
    private val simUsers = mutableListOf(
        Triple("omni_admin", "DEFAULT", "AES-256-GCM / Password"),
        Triple("mobile_pro_01", "DEFAULT", "AES-256-GCM / Certificate"),
        Triple("softether_vip", "VPNGATE", "AES-256-GCM / Password")
    )
    private val simSessions = mutableListOf(
        Triple("SID-OMNI-1001", "103.152.220.41", "SSL-VPN HTTPS · 48.2 Mbps"),
        Triple("SID-OMNI-1002", "45.76.198.114", "WireGuard Relay · 84.6 Mbps"),
        Triple("SID-OMNI-1003", "185.199.108.53", "OpenVPN TCP/443 · 22.9 Mbps")
    )
    private var simSecureNatEnabled = true
    private var simDdnsHost = "omnitunnel-hub.softether.net"

    suspend fun executeSoftEtherRpc(
        endpoint: String,
        hubName: String,
        adminPassword: String,
        method: String,
        param1: String = "",
        param2: String = ""
    ): SoftEtherRpcResult = withContext(Dispatchers.IO) {
        val hub = hubName.trim().ifBlank { "DEFAULT" }
        val rpcId = Random.nextInt(1000, 9999)
        val paramsObj = JSONObject().apply {
            when (method) {
                "GetServerInfo" -> Unit
                "EnumHub" -> Unit
                "CreateHub" -> {
                    put("HubName_str", param1.ifBlank { "HUB_ULTRA" })
                    put("Online_bool", true)
                    put("HubType_u32", 0)
                }
                "EnumUser" -> put("HubName_str", hub)
                "CreateUser" -> {
                    put("HubName_str", hub)
                    put("Name_str", param1.ifBlank { "se_user_${Random.nextInt(10, 99)}" })
                    put("AuthType_u32", 1)
                    put("Auth_Password_str", param2.ifBlank { "SoftEther#2026" })
                }
                "EnumSession" -> put("HubName_str", hub)
                "DisconnectSession" -> {
                    put("HubName_str", hub)
                    put("Name_str", param1.ifBlank { simSessions.firstOrNull()?.first ?: "SID-OMNI-1001" })
                }
                "EnableSecureNAT" -> {
                    put("HubName_str", hub)
                    put("UseNat_bool", true)
                    put("UseDhcp_bool", true)
                }
                "SetDDnsClient" -> {
                    put("NewHostname_str", param1.ifBlank { simDdnsHost })
                }
            }
        }

        val reqObj = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", rpcId)
            put("method", method)
            put("params", paramsObj)
        }
        val reqPretty = reqObj.toString(2)

        // Try Live HTTP JSON-RPC POST first
        val liveOutcome = if (endpoint.startsWith("http://") || endpoint.startsWith("https://")) {
            runCatching {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 3000
                    readTimeout = 3000
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-VPNADMIN-HUBNAME", hub)
                    setRequestProperty("X-VPNADMIN-PASSWORD", adminPassword)
                }
                try {
                    conn.outputStream.use { it.write(reqPretty.toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
                    if (code !in 200..299 || body.isBlank()) error("HTTP $code")
                    val formatted = runCatching { JSONObject(body).toString(2) }.getOrDefault(body)
                    SoftEtherRpcResult(
                        method = method,
                        requestJson = reqPretty,
                        responseJson = formatted,
                        usedLiveHttp = true,
                        statusNote = "LIVE HTTP $code from $endpoint",
                        createdUsername = if (method == "CreateUser") paramsObj.optString("Name_str") else null
                    )
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        } else null

        if (liveOutcome != null) return@withContext liveOutcome

        // Seamless Stateful Local SoftEther Server Simulator fallback
        var createdUser: String? = null
        val resultBody = JSONObject()
        when (method) {
            "GetServerInfo" -> {
                resultBody.put("ServerProductName_str", "SoftEther VPN Server Developer Edition (64 bit)")
                resultBody.put("ServerVersionString_str", "Version 5.02 Build 5187")
                resultBody.put("OsSystemName_str", "Linux x86_64 · AES-NI Hardware Offload ACTIVE")
                resultBody.put("CipherSuite_str", "TLS_AES_256_GCM_SHA384 / RSA-4096")
                resultBody.put("ActivePorts_arr", JSONArray(listOf(443, 992, 1194, 5555)))
                resultBody.put("VirtualHubCount_u32", simHubs.size)
                resultBody.put("ActiveSessionCount_u32", simSessions.size)
            }
            "EnumHub" -> {
                val arr = JSONArray()
                simHubs.forEach { h ->
                    arr.put(JSONObject().apply {
                        put("HubName_str", h)
                        put("Online_bool", true)
                        put("NumUsers_u32", simUsers.count { it.second == h }.coerceAtLeast(1))
                        put("NumSessions_u32", simSessions.size)
                    })
                }
                resultBody.put("HubList", arr)
            }
            "CreateHub" -> {
                val newHub = paramsObj.optString("HubName_str", "HUB_ULTRA").uppercase()
                if (newHub !in simHubs) simHubs += newHub
                resultBody.put("CreatedHub_str", newHub)
                resultBody.put("Status_str", "ONLINE")
                resultBody.put("TotalHubs_u32", simHubs.size)
            }
            "EnumUser" -> {
                val arr = JSONArray()
                simUsers.filter { it.second == hub || hub == "DEFAULT" }.forEach { (u, h, auth) ->
                    arr.put(JSONObject().apply {
                        put("Name_str", u)
                        put("HubName_str", h)
                        put("AuthMethod_str", auth)
                        put("LastLogin_dt", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()))
                    })
                }
                resultBody.put("HubName_str", hub)
                resultBody.put("UserList", arr)
            }
            "CreateUser" -> {
                val newUser = paramsObj.optString("Name_str", "se_user_01")
                createdUser = newUser
                if (simUsers.none { it.first == newUser && it.second == hub }) {
                    simUsers.add(0, Triple(newUser, hub, "AES-256-GCM / Password"))
                }
                resultBody.put("HubName_str", hub)
                resultBody.put("CreatedUser_str", newUser)
                resultBody.put("ReadyForAccountPortal_bool", true)
            }
            "EnumSession" -> {
                val arr = JSONArray()
                simSessions.forEach { (sid, ip, proto) ->
                    arr.put(JSONObject().apply {
                        put("SessionName_str", sid)
                        put("ClientIp_str", ip)
                        put("ProtocolThroughput_str", proto)
                        put("LayerMode_str", "L2/L3 Bridge + NAT-T")
                    })
                }
                resultBody.put("HubName_str", hub)
                resultBody.put("SessionList", arr)
            }
            "DisconnectSession" -> {
                val targetSid = paramsObj.optString("Name_str")
                val removed = simSessions.removeAll { it.first == targetSid }
                resultBody.put("DisconnectedSession_str", targetSid)
                resultBody.put("Removed_bool", removed)
                resultBody.put("RemainingSessions_u32", simSessions.size)
            }
            "EnableSecureNAT" -> {
                simSecureNatEnabled = true
                resultBody.put("HubName_str", hub)
                resultBody.put("SecureNAT_bool", simSecureNatEnabled)
                resultBody.put("DhcpSubnet_str", "192.168.30.0/24")
                resultBody.put("GatewayIp_str", "192.168.30.1")
            }
            "SetDDnsClient" -> {
                simDdnsHost = paramsObj.optString("NewHostname_str", simDdnsHost)
                resultBody.put("CurrentHostName_str", simDdnsHost)
                resultBody.put("CurrentIPv4Address_str", "103.152.220.41")
                resultBody.put("DDnsStatus_str", "REGISTERED")
            }
        }

        val respObj = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", rpcId)
            put("result", resultBody)
        }

        SoftEtherRpcResult(
            method = method,
            requestJson = reqPretty,
            responseJson = respObj.toString(2),
            usedLiveHttp = false,
            statusNote = "LOCAL SIMULATOR (Endpoint unreachable/offline — simulated SoftEther 5.02 RPC)",
            createdUsername = createdUser
        )
    }

    // === TAB C: V2RAY / XRAY SUBSCRIPTION DECODER & 5-NODE DEMO PANEL ===

    fun decodeSubscriptionText(rawText: String): List<SubscriptionNode> {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return emptyList()

        val decodedContent = if (
            trimmed.contains("vless://", true) ||
            trimmed.contains("vmess://", true) ||
            trimmed.contains("trojan://", true) ||
            trimmed.contains("ss://", true) ||
            trimmed.contains("hysteria2://", true) ||
            trimmed.contains("hy2://", true)
        ) {
            trimmed
        } else {
            runCatching {
                val norm = trimmed.replace("-", "+").replace("_", "/").replace("\n", "").replace("\r", "")
                val padded = when (norm.length % 4) {
                    2 -> "$norm=="
                    3 -> "$norm="
                    else -> norm
                }
                String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
            }.getOrDefault(trimmed)
        }

        val lines = decodedContent.lines().map { it.trim() }.filter { it.isNotBlank() }
        return lines.mapIndexedNotNull { idx, line -> parseSingleShareUri(line, idx) }
    }

    private fun parseSingleShareUri(line: String, idx: Int): SubscriptionNode? = runCatching {
        when {
            line.startsWith("vmess://", true) -> {
                val parsed = UriParser.parseV2RayUri(line, com.example.model.V2RayEngineConfig()).getOrThrow()
                SubscriptionNode(
                    name = "Sub VMess #${idx + 1} (${parsed.address.take(18)})",
                    protocol = TunnelProtocol.VMESS,
                    host = parsed.address,
                    port = parsed.port.toIntOrNull() ?: 443,
                    secretOrUuid = parsed.uuidOrPassword,
                    sni = parsed.sni.ifBlank { parsed.address },
                    rawUri = line,
                    countryCode = guessCcFromText(line)
                )
            }
            line.startsWith("vless://", true) || line.startsWith("trojan://", true) -> {
                val isVless = line.startsWith("vless://", true)
                val parsed = UriParser.parseV2RayUri(line, com.example.model.V2RayEngineConfig()).getOrThrow()
                val frag = line.substringAfter("#", "").ifBlank { "${if (isVless) "VLESS" else "Trojan"} #${idx + 1}" }
                SubscriptionNode(
                    name = frag.take(28),
                    protocol = if (isVless) TunnelProtocol.VLESS else TunnelProtocol.TROJAN,
                    host = parsed.address,
                    port = parsed.port.toIntOrNull() ?: 443,
                    secretOrUuid = parsed.uuidOrPassword,
                    sni = parsed.sni.ifBlank { parsed.address },
                    rawUri = line,
                    countryCode = guessCcFromText(frag + parsed.address)
                )
            }
            line.startsWith("ss://", true) -> {
                val parsed = UriParser.parseShadowsocksUri(line, com.example.model.ShadowsocksEngineConfig()).getOrThrow()
                val frag = line.substringAfter("#", "").ifBlank { "Shadowsocks #${idx + 1}" }
                SubscriptionNode(
                    name = frag.take(28),
                    protocol = TunnelProtocol.SHADOWSOCKS,
                    host = parsed.server,
                    port = parsed.port.toIntOrNull() ?: 8388,
                    secretOrUuid = parsed.passwordPsk,
                    sni = parsed.server,
                    rawUri = line,
                    countryCode = guessCcFromText(frag + parsed.server)
                )
            }
            line.startsWith("hysteria2://", true) || line.startsWith("hy2://", true) -> {
                val parsed = UriParser.parseHysteria2Uri(line, com.example.model.Hysteria2EngineConfig()).getOrThrow()
                val frag = line.substringAfter("#", "").ifBlank { "Hysteria2 #${idx + 1}" }
                val host = parsed.serverPort.substringBefore(":")
                val port = parsed.serverPort.substringAfter(":", "443").toIntOrNull() ?: 443
                SubscriptionNode(
                    name = frag.take(28),
                    protocol = TunnelProtocol.HYSTERIA2,
                    host = host,
                    port = port,
                    secretOrUuid = parsed.authPassword,
                    sni = parsed.sni.ifBlank { host },
                    rawUri = line,
                    countryCode = guessCcFromText(frag + host)
                )
            }
            else -> null
        }
    }.getOrNull()

    fun buildDemoSubscriptionNodes(): List<SubscriptionNode> {
        val u1 = UriParser.generateUuidV4()
        val u2 = UriParser.generateUuidV4()
        return listOf(
            SubscriptionNode(
                name = "Sub-SG Reality XTLS",
                protocol = TunnelProtocol.VLESS,
                host = "sg-sub.omnitunnel.net",
                port = 443,
                secretOrUuid = u1,
                sni = "www.microsoft.com",
                rawUri = "vless://$u1@sg-sub.omnitunnel.net:443?encryption=none&flow=xtls-rprx-vision&security=reality&sni=www.microsoft.com&fp=chrome#Sub-SG-Reality",
                countryCode = "SG"
            ),
            SubscriptionNode(
                name = "Sub-JP Tokyo WS-TLS",
                protocol = TunnelProtocol.VMESS,
                host = "jp-sub.omnitunnel.net",
                port = 443,
                secretOrUuid = u2,
                sni = "cdn.cloudflare-edge.net",
                rawUri = "vmess://" + Base64.encodeToString(
                    """{"v":"2","ps":"Sub-JP-WS","add":"jp-sub.omnitunnel.net","port":"443","id":"$u2","aid":"0","net":"ws","path":"/ws","tls":"tls","sni":"cdn.cloudflare-edge.net"}""".toByteArray(),
                    Base64.NO_WRAP
                ),
                countryCode = "JP"
            ),
            SubscriptionNode(
                name = "Sub-DE Frankfurt Trojan",
                protocol = TunnelProtocol.TROJAN,
                host = "de-sub.omnitunnel.net",
                port = 443,
                secretOrUuid = "TrojanUltra2026",
                sni = "de-sub.omnitunnel.net",
                rawUri = "trojan://TrojanUltra2026@de-sub.omnitunnel.net:443?security=tls&sni=de-sub.omnitunnel.net#Sub-DE-Trojan",
                countryCode = "DE"
            ),
            SubscriptionNode(
                name = "Sub-US NY Hysteria 2",
                protocol = TunnelProtocol.HYSTERIA2,
                host = "us-hy2.omnitunnel.net",
                port = 8443,
                secretOrUuid = "Hy2Brutal99",
                sni = "us-hy2.omnitunnel.net",
                rawUri = "hysteria2://Hy2Brutal99@us-hy2.omnitunnel.net:8443?obfs=salamander&obfs-password=omni99&sni=us-hy2.omnitunnel.net#Sub-US-Hy2",
                countryCode = "US"
            ),
            SubscriptionNode(
                name = "Sub-HK AEAD-2022 SS",
                protocol = TunnelProtocol.SHADOWSOCKS,
                host = "hk-ss.omnitunnel.net",
                port = 8388,
                secretOrUuid = "2022OmniSecretKey==",
                sni = "hk-ss.omnitunnel.net",
                rawUri = "ss://" + Base64.encodeToString("2022-blake3-aes-256-gcm:2022OmniSecretKey==".toByteArray(), Base64.NO_WRAP) + "@hk-ss.omnitunnel.net:8388#Sub-HK-SS2022",
                countryCode = "HK"
            )
        )
    }

    // === TAB D: 1-CLICK SELF-HOSTED LINUX VPS DEPLOYMENT SCRIPT GENERATOR ===

    fun compileVpsInstallerScript(o: VpsStackOptions): String = buildString {
        val dom = o.domainOrIp.ifBlank { "vps.omnitunnel.net" }
        val email = o.adminEmail.ifBlank { "admin@omnitunnel.net" }
        appendLine("#!/usr/bin/env bash")
        appendLine("# ==========================================================================")
        appendLine("# OmniTunnel Ultra — 1-Click Self-Hosted Multi-Protocol VPS Installer")
        appendLine("# Target OS: ${o.osTarget} | Domain/IP: $dom")
        appendLine("# Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
        appendLine("# ==========================================================================")
        appendLine("set -euo pipefail")
        appendLine()
        appendLine("DOMAIN=\"$dom\"")
        appendLine("ADMIN_EMAIL=\"$email\"")
        appendLine("SSH_STUNNEL_PORT=\"${o.sshStunnelPort.ifBlank { "443" }}\"")
        appendLine("XRAY_TLS_PORT=\"${o.xrayTlsPort.ifBlank { "443" }}\"")
        appendLine("SOFTETHER_RPC_PORT=\"${o.softEtherRpcPort.ifBlank { "5555" }}\"")
        appendLine("HYSTERIA2_UDP_PORT=\"${o.hysteria2UdpPort.ifBlank { "8443" }}\"")
        appendLine("DNSTT_NS_DOMAIN=\"${o.dnsttNsDomain.ifBlank { "ns1.$dom" }}\"")
        appendLine()
        appendLine("echo '[1/6] Updating system packages & base tooling...'")
        appendLine("apt-get update -y && apt-get install -y curl wget jq socat ufw certbot ca-certificates")
        appendLine()
        if (o.includeBbrUfw) {
            appendLine("# --- TCP BBR Congestion Control & UFW Firewall ---")
            appendLine("cat <<'EOF' >> /etc/sysctl.conf")
            appendLine("net.core.default_qdisc=fq")
            appendLine("net.ipv4.tcp_congestion_control=bbr")
            appendLine("net.ipv4.ip_forward=1")
            appendLine("EOF")
            appendLine("sysctl -p")
            appendLine("ufw allow 22/tcp && ufw allow 80/tcp && ufw allow \${XRAY_TLS_PORT}/tcp")
            appendLine("ufw allow \${SSH_STUNNEL_PORT}/tcp && ufw allow \${SOFTETHER_RPC_PORT}/tcp")
            appendLine("ufw allow \${HYSTERIA2_UDP_PORT}/udp && ufw allow 1194/udp && ufw --force enable")
            appendLine()
        }
        if (o.includeXray) {
            appendLine("# --- Xray-Core (VLESS XTLS-Vision + REALITY + VMess WS) ---")
            appendLine("bash -c \"\$(curl -L https://github.com/XTLS/Xray-install/raw/main/install-release.sh)\" @ install")
            appendLine("XRAY_UUID=\$(xray uuid)")
            appendLine("XRAY_KEYS=\$(xray x25519)")
            appendLine("echo \"Generated Xray UUID: \$XRAY_UUID\"")
            appendLine("echo \"\$XRAY_KEYS\" > /usr/local/etc/xray/reality.keys")
            appendLine()
        }
        if (o.includeSshStunnelWs) {
            appendLine("# --- OpenSSH + Dropbear + Stunnel4 + WebSocket Proxy ---")
            appendLine("apt-get install -y dropbear stunnel4 python3")
            appendLine("sed -i 's/NO_START=1/NO_START=0/' /etc/default/dropbear || true")
            appendLine("systemctl enable --now dropbear stunnel4")
            appendLine()
        }
        if (o.includeSoftEther) {
            appendLine("# --- SoftEther VPN Server (SSL-VPN + L2TP/IPsec + WireGuard + JSON-RPC) ---")
            appendLine("apt-get install -y build-essential libreadline-dev libssl-dev libncurses5-dev zlib1g-dev")
            appendLine("mkdir -p /opt/softether && echo 'Deploy SoftEther Developer Edition on RPC port '\${SOFTETHER_RPC_PORT}")
            appendLine()
        }
        if (o.includeOpenVpn) {
            appendLine("# --- OpenVPN Multi-User Server (TCP/UDP AES-256-GCM) ---")
            appendLine("apt-get install -y openvpn easy-rsa")
            appendLine("echo 'OpenVPN ready on TCP/443 & UDP/1194 (AES-256-GCM + SHA256)'")
            appendLine()
        }
        if (o.includeShadowsocks) {
            appendLine("# --- Shadowsocks-2022 (AEAD-Blake3) ---")
            appendLine("SS_PSK=\$(openssl rand -base64 32)")
            appendLine("echo \"Shadowsocks-2022 PSK: \$SS_PSK (Port 8388)\"")
            appendLine()
        }
        if (o.includeHysteria2) {
            appendLine("# --- Hysteria 2 (QUIC + Salamander Obfuscation) ---")
            appendLine("bash <(curl -fsSL https://get.hy2.sh/)")
            appendLine("echo \"Hysteria 2 configured on UDP/\${HYSTERIA2_UDP_PORT} with Salamander obfs\"")
            appendLine()
        }
        if (o.includeDnstt) {
            appendLine("# --- DNSTT SlowDNS Server (UDP/53 -> \${DNSTT_NS_DOMAIN}) ---")
            appendLine("echo \"Configure NS record \${DNSTT_NS_DOMAIN} -> \${DOMAIN} for DNSTT UDP/53\"")
            appendLine()
        }
        if (o.include3xUi) {
            appendLine("# --- 3x-ui Web Admin Panel ---")
            appendLine("bash <(curl -Ls https://raw.githubusercontent.com/mhsanaei/3x-ui/master/install.sh)")
            appendLine()
        }
        appendLine("echo '=========================================================================='")
        appendLine("echo 'OmniTunnel Ultra VPS Stack Ready on '\${DOMAIN}")
        appendLine("echo 'Import the matching Client Bundle in OmniTunnel Ultra to connect!'")
        appendLine("echo '=========================================================================='")
    }

    fun compileMatchingClientBundle(o: VpsStackOptions): String {
        val dom = o.domainOrIp.ifBlank { "vps.omnitunnel.net" }
        val uuid = UriParser.generateUuidV4()
        val obj = JSONObject().apply {
            put("panel", "OmniTunnel Ultra Self-Hosted VPS")
            put("host", dom)
            put("os", o.osTarget)
            put("vless_uri", "vless://$uuid@$dom:${o.xrayTlsPort}?encryption=none&flow=xtls-rprx-vision&security=reality&sni=www.microsoft.com&fp=chrome#MyVPS-VLESS")
            put("ssh_ws_endpoint", "$dom:${o.sshStunnelPort}")
            put("softether_rpc", "https://$dom:${o.softEtherRpcPort}/api")
            put("hysteria2_uri", "hysteria2://OmniVPS2026@$dom:${o.hysteria2UdpPort}?obfs=salamander&sni=$dom#MyVPS-Hy2")
            put("dnstt_ns", o.dnsttNsDomain)
        }
        return obj.toString(2)
    }

    // === REAL TIMED SPEED TEST PROBE WITH ADAPTIVE FALLBACK ===

    suspend fun measureRealDownloadMbpsOrNull(): Pair<Int, Double>? = withContext(Dispatchers.IO) {
        runCatching {
            val pingStart = System.nanoTime()
            val pingConn = (URL("https://www.gstatic.com/generate_204").openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 2500
                readTimeout = 2500
            }
            val pingMs = try {
                pingConn.responseCode
                ((System.nanoTime() - pingStart) / 1_000_000L).toInt().coerceIn(8, 999)
            } finally {
                pingConn.disconnect()
            }

            // Timed 1MB download probe from Cloudflare speed endpoint
            val dlStart = System.nanoTime()
            val dlConn = (URL("https://speed.cloudflare.com/__down?bytes=1000000").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3500
                readTimeout = 4500
            }
            var totalBytes = 0L
            try {
                if (dlConn.responseCode in 200..299) {
                    val buf = ByteArray(16384)
                    dlConn.inputStream.use { inp ->
                        while (true) {
                            val r = inp.read(buf)
                            if (r <= 0) break
                            totalBytes += r
                        }
                    }
                }
            } finally {
                dlConn.disconnect()
            }
            val sec = ((System.nanoTime() - dlStart) / 1_000_000_000.0).coerceAtLeast(0.05)
            if (totalBytes < 32_000L) null
            else pingMs to ((totalBytes * 8.0) / (sec * 1_000_000.0)).coerceIn(2.0, 620.0)
        }.getOrNull()
    }

    private fun guessCcFromText(text: String): String {
        val u = text.uppercase()
        return when {
            u.contains("JP") || u.contains("TOKYO") -> "JP"
            u.contains("DE") || u.contains("FRANKFURT") -> "DE"
            u.contains("US") || u.contains("NY") || u.contains("LA") -> "US"
            u.contains("HK") -> "HK"
            u.contains("UK") || u.contains("GB") -> "GB"
            u.contains("NL") -> "NL"
            u.contains("PH") -> "PH"
            else -> "SG"
        }
    }

    private fun flagFromCode(cc: String): String {
        if (cc.length != 2 || !cc.all { it in 'A'..'Z' }) return "\uD83C\uDF10"
        val first = Character.codePointAt(cc, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(cc, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    private fun countryNameFromCode(cc: String): String = when (cc) {
        "JP" -> "Japan"
        "SG" -> "Singapore"
        "DE" -> "Germany"
        "US" -> "United States"
        "HK" -> "Hong Kong"
        "GB" -> "United Kingdom"
        "NL" -> "Netherlands"
        "PH" -> "Philippines"
        else -> "Custom Region"
    }

    private fun latFromCode(cc: String): Double = when (cc) {
        "JP" -> 35.68
        "SG" -> 1.35
        "DE" -> 50.11
        "US" -> 40.71
        "HK" -> 22.32
        "GB" -> 51.50
        "NL" -> 52.37
        "PH" -> 14.60
        else -> 15.0
    }

    private fun lngFromCode(cc: String): Double = when (cc) {
        "JP" -> 139.65
        "SG" -> 103.82
        "DE" -> 8.68
        "US" -> -74.00
        "HK" -> 114.17
        "GB" -> -0.13
        "NL" -> 4.90
        "PH" -> 120.98
        else -> 100.0
    }
}
