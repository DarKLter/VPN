package com.example.utils

import android.util.Base64
import com.example.model.Hysteria2EngineConfig
import com.example.model.ShadowsocksEngineConfig
import com.example.model.SshInjectorConfig
import com.example.model.V2RayEngineConfig
import com.example.model.WireGuardEngineConfig
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.UUID

data class OvpnBlockSummary(
    val hasCa: Boolean,
    val hasCert: Boolean,
    val hasKey: Boolean,
    val hasTlsAuth: Boolean,
    val hasTlsCrypt: Boolean
)

object UriParser {

    private val secureRandom = SecureRandom()

    fun generateUuidV4(): String = UUID.randomUUID().toString()

    fun generate32ByteBase64Key(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun generate64HexKey(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun decodeBase64Flexible(raw: String): String {
        val normalized = raw.trim()
            .replace('-', '+')
            .replace('_', '/')
        val padded = when (normalized.length % 4) {
            2 -> "$normalized=="
            3 -> "$normalized="
            else -> normalized
        }
        return String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
    }

    private fun encodeBase64(raw: String): String =
        Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun parseQueryMap(query: String?): Map<String, String> {
        if (query.isNullOrBlank()) return emptyMap()
        return query.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else {
                val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                k to v
            }
        }.toMap()
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    // === V2RAY / XRAY BIDIRECTIONAL PARSER & BUILDER ===

    fun parseV2RayUri(input: String, fallback: V2RayEngineConfig): Result<V2RayEngineConfig> = runCatching {
        val trimmed = input.trim()
        when {
            trimmed.startsWith("vmess://", ignoreCase = true) -> {
                val decoded = decodeBase64Flexible(trimmed.substring(8))
                val obj = JSONObject(decoded)
                fallback.copy(
                    subProtocol = "VMess",
                    address = obj.optString("add", fallback.address),
                    port = obj.optString("port", fallback.port),
                    uuidOrPassword = obj.optString("id", fallback.uuidOrPassword),
                    alterId = obj.optString("aid", "0"),
                    encryption = obj.optString("scy", "auto"),
                    network = obj.optString("net", "ws").ifBlank { "ws" },
                    wsPath = obj.optString("path", "/"),
                    hostHeader = obj.optString("host", ""),
                    security = obj.optString("tls", "none").ifBlank { "none" },
                    sni = obj.optString("sni", obj.optString("host", fallback.sni)),
                    alpn = obj.optString("alpn", fallback.alpn),
                    utlsFingerprint = obj.optString("fp", fallback.utlsFingerprint)
                )
            }
            trimmed.startsWith("vless://", ignoreCase = true) || trimmed.startsWith("trojan://", ignoreCase = true) -> {
                val isVless = trimmed.startsWith("vless://", ignoreCase = true)
                val uri = URI(trimmed)
                val q = parseQueryMap(uri.rawQuery)
                val net = q["type"] ?: "raw/tcp"
                fallback.copy(
                    subProtocol = if (isVless) "VLESS" else "Trojan",
                    address = uri.host ?: fallback.address,
                    port = if (uri.port > 0) uri.port.toString() else "443",
                    uuidOrPassword = uri.userInfo ?: fallback.uuidOrPassword,
                    encryption = q["encryption"] ?: if (isVless) "none" else "auto",
                    flow = q["flow"] ?: "none",
                    network = net,
                    wsPath = q["path"] ?: fallback.wsPath,
                    hostHeader = q["host"] ?: fallback.hostHeader,
                    grpcServiceName = q["serviceName"] ?: fallback.grpcServiceName,
                    security = q["security"] ?: "tls",
                    sni = q["sni"] ?: q["peer"] ?: fallback.sni,
                    utlsFingerprint = q["fp"] ?: fallback.utlsFingerprint,
                    alpn = q["alpn"] ?: fallback.alpn,
                    allowInsecure = q["allowInsecure"] == "1" || q["allowInsecure"] == "true",
                    realityPublicKey = q["pbk"] ?: fallback.realityPublicKey,
                    realityShortId = q["sid"] ?: fallback.realityShortId,
                    realitySpiderX = q["spx"] ?: fallback.realitySpiderX
                )
            }
            else -> error("URI must start with vmess://, vless://, or trojan://")
        }
    }

    fun buildV2RayUri(cfg: V2RayEngineConfig): String {
        return when (cfg.subProtocol) {
            "VMess" -> {
                val json = JSONObject().apply {
                    put("v", "2")
                    put("ps", "OmniTunnel-${cfg.address}")
                    put("add", cfg.address)
                    put("port", cfg.port)
                    put("id", cfg.uuidOrPassword)
                    put("aid", cfg.alterId)
                    put("scy", cfg.encryption)
                    put("net", if (cfg.network == "raw/tcp") "tcp" else cfg.network)
                    put("type", "none")
                    put("host", cfg.hostHeader)
                    put("path", if (cfg.network == "grpc") cfg.grpcServiceName else cfg.wsPath)
                    put("tls", if (cfg.security == "none") "" else cfg.security)
                    put("sni", cfg.sni)
                    put("alpn", cfg.alpn)
                    put("fp", cfg.utlsFingerprint)
                }
                "vmess://${encodeBase64(json.toString())}"
            }
            "Trojan" -> {
                val params = mutableListOf(
                    "type=${enc(if (cfg.network == "raw/tcp") "tcp" else cfg.network)}",
                    "security=${enc(cfg.security)}"
                )
                if (cfg.sni.isNotBlank()) params += "sni=${enc(cfg.sni)}"
                if (cfg.utlsFingerprint.isNotBlank()) params += "fp=${enc(cfg.utlsFingerprint)}"
                if (cfg.alpn.isNotBlank()) params += "alpn=${enc(cfg.alpn)}"
                if (cfg.network == "ws" || cfg.network == "xhttp" || cfg.network == "httpupgrade") {
                    params += "path=${enc(cfg.wsPath)}"
                    if (cfg.hostHeader.isNotBlank()) params += "host=${enc(cfg.hostHeader)}"
                } else if (cfg.network == "grpc") {
                    params += "serviceName=${enc(cfg.grpcServiceName)}"
                }
                if (cfg.allowInsecure) params += "allowInsecure=1"
                "trojan://${enc(cfg.uuidOrPassword)}@${cfg.address}:${cfg.port}?${params.joinToString("&")}#OmniTunnel-Trojan"
            }
            else -> {
                val params = mutableListOf(
                    "encryption=${enc(cfg.encryption)}",
                    "type=${enc(if (cfg.network == "raw/tcp") "tcp" else cfg.network)}",
                    "security=${enc(cfg.security)}"
                )
                if (cfg.flow != "none" && cfg.flow.isNotBlank()) params += "flow=${enc(cfg.flow)}"
                if (cfg.sni.isNotBlank()) params += "sni=${enc(cfg.sni)}"
                if (cfg.utlsFingerprint.isNotBlank()) params += "fp=${enc(cfg.utlsFingerprint)}"
                if (cfg.alpn.isNotBlank()) params += "alpn=${enc(cfg.alpn)}"
                if (cfg.security == "reality") {
                    if (cfg.realityPublicKey.isNotBlank()) params += "pbk=${enc(cfg.realityPublicKey)}"
                    if (cfg.realityShortId.isNotBlank()) params += "sid=${enc(cfg.realityShortId)}"
                    if (cfg.realitySpiderX.isNotBlank()) params += "spx=${enc(cfg.realitySpiderX)}"
                }
                if (cfg.network == "ws" || cfg.network == "xhttp" || cfg.network == "httpupgrade") {
                    params += "path=${enc(cfg.wsPath)}"
                    if (cfg.hostHeader.isNotBlank()) params += "host=${enc(cfg.hostHeader)}"
                } else if (cfg.network == "grpc") {
                    params += "serviceName=${enc(cfg.grpcServiceName)}"
                }
                if (cfg.allowInsecure) params += "allowInsecure=1"
                "vless://${enc(cfg.uuidOrPassword)}@${cfg.address}:${cfg.port}?${params.joinToString("&")}#OmniTunnel-VLESS"
            }
        }
    }

    fun exportXrayConfigJson(cfg: V2RayEngineConfig): String {
        val portInt = cfg.port.toIntOrNull() ?: 443
        val netKey = if (cfg.network == "raw/tcp") "tcp" else cfg.network
        val streamSettings = JSONObject().apply {
            put("network", netKey)
            put("security", cfg.security)
            if (cfg.security == "tls") {
                put("tlsSettings", JSONObject().apply {
                    put("serverName", cfg.sni)
                    put("fingerprint", cfg.utlsFingerprint)
                    put("allowInsecure", cfg.allowInsecure)
                    put("alpn", JSONArray(cfg.alpn.split(",").map { it.trim() }.filter { it.isNotEmpty() }))
                })
            } else if (cfg.security == "reality") {
                put("realitySettings", JSONObject().apply {
                    put("serverName", cfg.sni)
                    put("fingerprint", cfg.utlsFingerprint)
                    put("publicKey", cfg.realityPublicKey)
                    put("shortId", cfg.realityShortId)
                    put("spiderX", cfg.realitySpiderX)
                })
            }
            when (netKey) {
                "ws" -> put("wsSettings", JSONObject().apply {
                    put("path", cfg.wsPath)
                    put("headers", JSONObject().put("Host", cfg.hostHeader))
                })
                "grpc" -> put("grpcSettings", JSONObject().put("serviceName", cfg.grpcServiceName))
                "httpupgrade" -> put("httpupgradeSettings", JSONObject().apply {
                    put("path", cfg.wsPath)
                    put("host", cfg.hostHeader)
                })
                "xhttp" -> put("xhttpSettings", JSONObject().apply {
                    put("path", cfg.wsPath)
                    put("host", cfg.hostHeader)
                })
            }
            if (cfg.tlsFragmentEnabled) {
                put("sockopt", JSONObject().put("dialerProxy", "fragment"))
            }
        }

        val outbound = JSONObject().apply {
            put("tag", "proxy")
            put("protocol", cfg.subProtocol.lowercase())
            val settings = when (cfg.subProtocol) {
                "Trojan" -> JSONObject().put(
                    "servers",
                    JSONArray().put(JSONObject().apply {
                        put("address", cfg.address)
                        put("port", portInt)
                        put("password", cfg.uuidOrPassword)
                    })
                )
                else -> JSONObject().put(
                    "vnext",
                    JSONArray().put(JSONObject().apply {
                        put("address", cfg.address)
                        put("port", portInt)
                        put("users", JSONArray().put(JSONObject().apply {
                            put("id", cfg.uuidOrPassword)
                            if (cfg.subProtocol == "VLESS") {
                                put("encryption", cfg.encryption)
                                if (cfg.flow != "none") put("flow", cfg.flow)
                            } else {
                                put("alterId", cfg.alterId.toIntOrNull() ?: 0)
                                put("security", cfg.encryption)
                            }
                        }))
                    })
                )
            }
            put("settings", settings)
            put("streamSettings", streamSettings)
            put("mux", JSONObject().apply {
                put("enabled", cfg.enableMux)
                put("concurrency", cfg.muxConcurrency)
            })
        }

        val outbounds = JSONArray().put(outbound)
        if (cfg.tlsFragmentEnabled) {
            outbounds.put(JSONObject().apply {
                put("tag", "fragment")
                put("protocol", "freedom")
                put("settings", JSONObject().put("fragment", JSONObject().apply {
                    put("packets", cfg.tlsFragmentPackets)
                    put("length", cfg.tlsFragmentLength)
                    put("interval", cfg.tlsFragmentInterval)
                }))
            })
        }

        val root = JSONObject().apply {
            put("log", JSONObject().put("loglevel", "warning"))
            put("inbounds", JSONArray().put(JSONObject().apply {
                put("tag", "socks-in")
                put("port", 10808)
                put("listen", "127.0.0.1")
                put("protocol", "socks")
                put("settings", JSONObject().put("udp", true))
            }))
            put("outbounds", outbounds)
        }
        return root.toString(2)
    }

    // === SHADOWSOCKS SIP002 BIDIRECTIONAL PARSER & BUILDER ===

    fun parseShadowsocksUri(input: String, fallback: ShadowsocksEngineConfig): Result<ShadowsocksEngineConfig> = runCatching {
        val trimmed = input.trim()
        require(trimmed.startsWith("ss://", ignoreCase = true)) { "URI must start with ss://" }
        val withoutScheme = trimmed.substring(5).substringBefore("#")
        val mainPart = withoutScheme.substringBefore("?")
        val query = if (withoutScheme.contains("?")) withoutScheme.substringAfter("?") else null
        val q = parseQueryMap(query)

        val (method, password, host, port) = if (mainPart.contains("@")) {
            val userInfoRaw = mainPart.substringBefore("@")
            val hostPort = mainPart.substringAfter("@")
            val decodedUser = if (userInfoRaw.contains(":")) userInfoRaw else decodeBase64Flexible(userInfoRaw)
            val m = decodedUser.substringBefore(":")
            val p = decodedUser.substringAfter(":", "")
            val h = hostPort.substringBeforeLast(":")
            val pt = hostPort.substringAfterLast(":", "8388")
            listOf(m, p, h, pt)
        } else {
            val decoded = decodeBase64Flexible(mainPart)
            val creds = decoded.substringBefore("@")
            val hostPort = decoded.substringAfter("@")
            listOf(
                creds.substringBefore(":"),
                creds.substringAfter(":", ""),
                hostPort.substringBeforeLast(":"),
                hostPort.substringAfterLast(":", "8388")
            )
        }

        val pluginParam = q["plugin"] ?: ""
        val pluginName = pluginParam.substringBefore(";", "none").ifBlank { "none" }
        val pluginOpts = if (pluginParam.contains(";")) pluginParam.substringAfter(";") else fallback.pluginOpts

        fallback.copy(
            server = host,
            port = port,
            method = method,
            passwordPsk = password,
            plugin = pluginName,
            pluginOpts = pluginOpts
        )
    }

    fun buildShadowsocksUri(cfg: ShadowsocksEngineConfig): String {
        val creds = encodeBase64("${cfg.method}:${cfg.passwordPsk}")
        val pluginSuffix = if (cfg.plugin != "none") {
            "?plugin=${enc("${cfg.plugin};${cfg.pluginOpts}")}"
        } else ""
        return "ss://$creds@${cfg.server}:${cfg.port}$pluginSuffix#OmniTunnel-SS"
    }

    // === HYSTERIA 2 BIDIRECTIONAL PARSER & BUILDER ===

    fun parseHysteria2Uri(input: String, fallback: Hysteria2EngineConfig): Result<Hysteria2EngineConfig> = runCatching {
        val trimmed = input.trim()
        require(trimmed.startsWith("hysteria2://", ignoreCase = true) || trimmed.startsWith("hy2://", ignoreCase = true)) {
            "URI must start with hysteria2:// or hy2://"
        }
        val normalized = if (trimmed.startsWith("hy2://", true)) "hysteria2://" + trimmed.substring(6) else trimmed
        val uri = URI(normalized)
        val q = parseQueryMap(uri.rawQuery)
        val port = if (uri.port > 0) uri.port else 443
        fallback.copy(
            serverPort = "${uri.host ?: "jp1.omnitunnel.net"}:$port",
            authPassword = uri.userInfo ?: fallback.authPassword,
            obfsType = q["obfs"] ?: "none",
            salamanderKey = q["obfs-password"] ?: fallback.salamanderKey,
            sni = q["sni"] ?: fallback.sni,
            insecureTls = q["insecure"] == "1" || q["insecure"] == "true",
            portHoppingRange = q["mport"] ?: fallback.portHoppingRange
        )
    }

    fun buildHysteria2Uri(cfg: Hysteria2EngineConfig): String {
        val params = mutableListOf<String>()
        if (cfg.obfsType != "none") {
            params += "obfs=${enc(cfg.obfsType)}"
            if (cfg.salamanderKey.isNotBlank()) params += "obfs-password=${enc(cfg.salamanderKey)}"
        }
        if (cfg.sni.isNotBlank()) params += "sni=${enc(cfg.sni)}"
        if (cfg.portHoppingRange.isNotBlank()) params += "mport=${enc(cfg.portHoppingRange)}"
        if (cfg.insecureTls) params += "insecure=1"
        val q = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
        return "hysteria2://${enc(cfg.authPassword)}@${cfg.serverPort}$q#OmniTunnel-Hy2"
    }

    // === WIREGUARD .CONF & OPENVPN INLINE DETECTOR ===

    fun exportWireGuardConf(cfg: WireGuardEngineConfig): String = buildString {
        appendLine("[Interface]")
        appendLine("PrivateKey = ${cfg.privateKey}")
        appendLine("Address = ${cfg.interfaceAddress}")
        appendLine("DNS = ${cfg.dns}")
        appendLine("MTU = ${cfg.mtu}")
        appendLine()
        appendLine("[Peer]")
        appendLine("PublicKey = ${cfg.publicKey}")
        if (cfg.presharedKey.isNotBlank()) appendLine("PresharedKey = ${cfg.presharedKey}")
        appendLine("Endpoint = ${cfg.endpoint}")
        appendLine("AllowedIPs = ${cfg.allowedIps}")
        appendLine("PersistentKeepalive = ${cfg.persistentKeepalive}")
    }

    fun parseWireGuardConf(raw: String, fallback: WireGuardEngineConfig): WireGuardEngineConfig {
        val kv = raw.lines()
            .map { it.trim() }
            .filter { it.contains("=") && !it.startsWith("#") }
            .associate {
                it.substringBefore("=").trim().lowercase() to it.substringAfter("=").trim()
            }
        return fallback.copy(
            privateKey = kv["privatekey"] ?: fallback.privateKey,
            publicKey = kv["publickey"] ?: fallback.publicKey,
            presharedKey = kv["presharedkey"] ?: fallback.presharedKey,
            endpoint = kv["endpoint"] ?: fallback.endpoint,
            interfaceAddress = kv["address"] ?: fallback.interfaceAddress,
            allowedIps = kv["allowedips"] ?: fallback.allowedIps,
            dns = kv["dns"] ?: fallback.dns,
            mtu = kv["mtu"] ?: fallback.mtu,
            persistentKeepalive = kv["persistentkeepalive"] ?: fallback.persistentKeepalive
        )
    }

    fun detectOvpnInlineBlocks(raw: String): OvpnBlockSummary = OvpnBlockSummary(
        hasCa = raw.contains("<ca>", ignoreCase = true) && raw.contains("</ca>", ignoreCase = true),
        hasCert = raw.contains("<cert>", ignoreCase = true) && raw.contains("</cert>", ignoreCase = true),
        hasKey = raw.contains("<key>", ignoreCase = true) && raw.contains("</key>", ignoreCase = true),
        hasTlsAuth = raw.contains("<tls-auth>", ignoreCase = true) && raw.contains("</tls-auth>", ignoreCase = true),
        hasTlsCrypt = raw.contains("<tls-crypt>", ignoreCase = true) && raw.contains("</tls-crypt>", ignoreCase = true)
    )

    // === RESPITE HTTP-INJECTOR CONNECT HANDSHAKE SIMULATOR ===

    fun simulateHttpConnectHandshake(ssh: SshInjectorConfig, rawPayload: String): String {
        val targetHostPort = "${ssh.host}:${ssh.port}"
        val expanded = rawPayload
            .ifBlank { "CONNECT [host_port] HTTP/1.1[crlf]Host: [host][crlf][crlf]" }
            .replace("[host_port]", targetHostPort)
            .replace("[host]", ssh.sni.ifBlank { ssh.host })
            .replace("[port]", ssh.port)
            .replace("[protocol]", "HTTP/1.1")
            .replace("[ua]", "OmniTunnel-Respite/2026 Android")
            .replace("[crlf]", "\\r\\n\n")
            .replace("[cr]", "\\r")
            .replace("[lf]", "\\n")
            .replace("[split]", "\n--- [TCP INSTANT SPLIT] ---\n")
            .replace("[delay_split]", "\n--- [TCP DELAY SPLIT 150ms] ---\n")

        val rawServerReply = if (ssh.tunnelMode.contains("WebSocket", true)) {
            "HTTP/1.1 101 Switching Protocols\nUpgrade: websocket\nConnection: Upgrade"
        } else {
            "HTTP/1.1 302 Found (Carrier Proxy)"
        }

        val patchedReply = if (ssh.autoReplaceResponse) {
            "${ssh.replaceStatusLine} [PATCHED BY RESPITE]"
        } else {
            rawServerReply
        }

        return buildString {
            appendLine(">>> MODE: ${ssh.tunnelMode}")
            appendLine(">>> PROXY: ${ssh.remoteProxy.ifBlank { "Direct -> $targetHostPort" }} | SNI: ${ssh.sni}")
            appendLine("--- OUTBOUND PAYLOAD ---")
            appendLine(expanded.trim())
            appendLine("--- RAW PROXY RESPONSE ---")
            appendLine(rawServerReply)
            appendLine("--- RESPITE PATCHER OUTPUT ---")
            appendLine(patchedReply)
            appendLine("✓ SSH-2.0-OpenSSH_9.6 banner negotiated | UDPGW :${ssh.udpgwPort} ready")
        }
    }
}
