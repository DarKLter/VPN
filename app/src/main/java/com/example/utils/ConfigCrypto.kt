package com.example.utils

import android.util.Base64
import com.example.model.ConfigFormat
import com.example.model.ConfigLockFlags
import com.example.model.SavedConfig
import com.example.model.TunnelProtocol
import com.example.model.V2RayEngineConfig
import com.example.model.Hysteria2EngineConfig
import com.example.model.ShadowsocksEngineConfig
import com.example.model.WireGuardEngineConfig
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedConfigPackage(
    val alg: String = "AES-256-GCM",
    val kdf: String = "PBKDF2-SHA256",
    val iterations: Int = 100_000,
    val salt: String,
    val iv: String,
    val ciphertext: String
)

data class InspectedConfigData(
    val filename: String,
    val format: ConfigFormat,
    val formatLabel: String,
    val connectionMode: String,
    val protocol: TunnelProtocol,
    val sni: String,
    val remoteProxy: String,
    val payload: String,
    val serverHost: String,
    val serverPort: String,
    val username: String,
    val passwordOrUuid: String,
    val transportPath: String,
    val utlsFingerprint: String,
    val alpn: String,
    val antiDpiFragment: Boolean,
    val dns: String,
    val expiryDate: String?,
    val creatorNote: String?,
    val locked: Boolean,
    val lockFlags: ConfigLockFlags = ConfigLockFlags(false, false, false, false),
    val extraSummary: String = "",
    val rawSource: String = ""
)

sealed class ConfigParseResult {
    data class Unlocked(val data: InspectedConfigData) : ConfigParseResult()
    data class Locked(
        val filename: String,
        val format: ConfigFormat,
        val formatLabel: String,
        val lockFlags: ConfigLockFlags,
        val expiryDate: String?,
        val creatorNote: String?,
        val demoPasswordHint: String?,
        val encryptedPackage: EncryptedConfigPackage,
        val rawSource: String
    ) : ConfigParseResult()
    data class Invalid(val errorMessage: String) : ConfigParseResult()
}

object ConfigCrypto {

    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128
    private val secureRandom = SecureRandom()

    // === REAL CLIENT-SIDE PBKDF2-SHA256 + AES-256-GCM CRYPTO ENGINE ===

    fun encryptConfigPayload(jsonObject: JSONObject, passphrase: String): EncryptedConfigPackage {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty" }
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val secretKey = deriveAes256Key(passphrase, salt, PBKDF2_ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintext = jsonObject.toString().toByteArray(Charsets.UTF_8)
        val ciphertext = cipher.doFinal(plaintext)

        return EncryptedConfigPackage(
            alg = "AES-256-GCM",
            kdf = "PBKDF2-SHA256",
            iterations = PBKDF2_ITERATIONS,
            salt = Base64.encodeToString(salt, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertext = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        )
    }

    fun decryptConfigPayload(pkg: EncryptedConfigPackage, passphrase: String): JSONObject {
        if (passphrase.isEmpty()) {
            throw IllegalArgumentException("Invalid password or corrupted config")
        }
        return try {
            val salt = Base64.decode(pkg.salt, Base64.DEFAULT)
            val iv = Base64.decode(pkg.iv, Base64.DEFAULT)
            val ciphertext = Base64.decode(pkg.ciphertext, Base64.DEFAULT)
            val secretKey = deriveAes256Key(passphrase, salt, pkg.iterations.coerceAtLeast(10_000))

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = cipher.doFinal(ciphertext)
            JSONObject(String(plaintext, Charsets.UTF_8))
        } catch (_: Exception) {
            throw IllegalArgumentException("Invalid password or corrupted config")
        }
    }

    private fun deriveAes256Key(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    // === CONTAINER SERIALIZATION & BASE64 PORTABLE PACKAGES ===

    fun inspectedToPayloadJson(data: InspectedConfigData): JSONObject = JSONObject().apply {
        put("filename", data.filename)
        put("format", data.format.name)
        put("formatLabel", data.formatLabel)
        put("connectionMode", data.connectionMode)
        put("protocol", data.protocol.name)
        put("sni", data.sni)
        put("remoteProxy", data.remoteProxy)
        put("payload", data.payload)
        put("serverHost", data.serverHost)
        put("serverPort", data.serverPort)
        put("username", data.username)
        put("passwordOrUuid", data.passwordOrUuid)
        put("transportPath", data.transportPath)
        put("utlsFingerprint", data.utlsFingerprint)
        put("alpn", data.alpn)
        put("antiDpiFragment", data.antiDpiFragment)
        put("dns", data.dns)
        put("expiryDate", data.expiryDate ?: "")
        put("creatorNote", data.creatorNote ?: "")
        put("extraSummary", data.extraSummary)
    }

    fun jsonToInspected(
        obj: JSONObject,
        fallbackFilename: String = "unlocked_config.ehi",
        fallbackFormat: ConfigFormat = ConfigFormat.EHI,
        wasLocked: Boolean = false,
        lockFlags: ConfigLockFlags = ConfigLockFlags(false, false, false, false),
        rawSource: String = ""
    ): InspectedConfigData {
        val fmt = runCatching { ConfigFormat.valueOf(obj.optString("format", fallbackFormat.name)) }
            .getOrDefault(fallbackFormat)
        val proto = runCatching { TunnelProtocol.valueOf(obj.optString("protocol", TunnelProtocol.SSH.name)) }
            .getOrDefault(TunnelProtocol.SSH)
        return InspectedConfigData(
            filename = obj.optString("filename", fallbackFilename).ifBlank { fallbackFilename },
            format = fmt,
            formatLabel = obj.optString("formatLabel", formatDisplayLabel(fmt)),
            connectionMode = obj.optString("connectionMode", defaultConnectionMode(proto, obj.optString("payload", ""))),
            protocol = proto,
            sni = obj.optString("sni", ""),
            remoteProxy = obj.optString("remoteProxy", ""),
            payload = obj.optString("payload", ""),
            serverHost = obj.optString("serverHost", ""),
            serverPort = obj.optString("serverPort", proto.defaultPort.toString()),
            username = obj.optString("username", ""),
            passwordOrUuid = obj.optString("passwordOrUuid", ""),
            transportPath = obj.optString("transportPath", ""),
            utlsFingerprint = obj.optString("utlsFingerprint", "chrome"),
            alpn = obj.optString("alpn", "h2,http/1.1"),
            antiDpiFragment = obj.optBoolean("antiDpiFragment", false),
            dns = obj.optString("dns", "1.1.1.1"),
            expiryDate = obj.optString("expiryDate", "").ifBlank { null },
            creatorNote = obj.optString("creatorNote", "").ifBlank { null },
            locked = wasLocked,
            lockFlags = lockFlags,
            extraSummary = obj.optString("extraSummary", ""),
            rawSource = rawSource
        )
    }

    fun buildPortableContainerJson(
        data: InspectedConfigData,
        encryptedPackage: EncryptedConfigPackage? = null,
        demoPasswordHint: String? = null
    ): String {
        val root = JSONObject().apply {
            put("omnitunnel_config", "1.0")
            put("filename", data.filename)
            put("format", data.format.name)
            put("formatLabel", data.formatLabel)
            put("locked", encryptedPackage != null)
            put("expiryDate", data.expiryDate ?: "")
            put("creatorNote", data.creatorNote ?: "")
            if (!demoPasswordHint.isNullOrBlank()) {
                put("demoPasswordHint", demoPasswordHint)
            }
            put("lockFlags", JSONObject().apply {
                put("payload", data.lockFlags.payload)
                put("proxy", data.lockFlags.proxy)
                put("sni", data.lockFlags.sni)
                put("credentials", data.lockFlags.credentials)
            })
            if (encryptedPackage != null) {
                put("alg", encryptedPackage.alg)
                put("kdf", encryptedPackage.kdf)
                put("iterations", encryptedPackage.iterations)
                put("salt", encryptedPackage.salt)
                put("iv", encryptedPackage.iv)
                put("ciphertext", encryptedPackage.ciphertext)
            } else {
                put("config", inspectedToPayloadJson(data))
            }
        }
        return root.toString(2)
    }

    fun encodePortableBase64(containerJson: String): String {
        return "OMNI1://" + Base64.encodeToString(containerJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun savedConfigToPortableString(cfg: SavedConfig): String {
        if (cfg.format == ConfigFormat.OVPN && !cfg.locked && !cfg.rawPayload.isNullOrBlank() && cfg.rawPayload.contains("dev tun")) {
            return cfg.rawPayload
        }
        if (cfg.locked && !cfg.encryptedBlob.isNullOrBlank() && !cfg.salt.isNullOrBlank() && !cfg.iv.isNullOrBlank()) {
            val pkg = EncryptedConfigPackage(
                salt = cfg.salt,
                iv = cfg.iv,
                ciphertext = cfg.encryptedBlob
            )
            val metaData = InspectedConfigData(
                filename = cfg.name,
                format = cfg.format,
                formatLabel = formatDisplayLabel(cfg.format),
                connectionMode = "Encrypted Bundle",
                protocol = cfg.rawProtocol,
                sni = "",
                remoteProxy = "",
                payload = "",
                serverHost = "",
                serverPort = cfg.rawProtocol.defaultPort.toString(),
                username = "",
                passwordOrUuid = "",
                transportPath = "",
                utlsFingerprint = "chrome",
                alpn = "h2,http/1.1",
                antiDpiFragment = true,
                dns = "1.1.1.1",
                expiryDate = cfg.expiryDate,
                creatorNote = cfg.creatorNote,
                locked = true,
                lockFlags = cfg.lockFlags
            )
            return buildPortableContainerJson(metaData, pkg, cfg.demoPasswordHint)
        }
        val plain = InspectedConfigData(
            filename = cfg.name,
            format = cfg.format,
            formatLabel = formatDisplayLabel(cfg.format),
            connectionMode = defaultConnectionMode(cfg.rawProtocol, cfg.rawPayload.orEmpty()),
            protocol = cfg.rawProtocol,
            sni = cfg.rawSni.orEmpty(),
            remoteProxy = cfg.rawProxy.orEmpty(),
            payload = cfg.rawPayload.orEmpty(),
            serverHost = cfg.rawProxy?.substringBefore(":")?.ifBlank { cfg.rawSni.orEmpty() } ?: cfg.rawSni.orEmpty(),
            serverPort = cfg.rawProxy?.substringAfter(":", cfg.rawProtocol.defaultPort.toString())
                ?: cfg.rawProtocol.defaultPort.toString(),
            username = "omni_pro",
            passwordOrUuid = "Ultra2026!",
            transportPath = if (cfg.rawPayload.orEmpty().contains("websocket", true)) "/ws-edge" else "/",
            utlsFingerprint = "chrome",
            alpn = "h2,http/1.1",
            antiDpiFragment = true,
            dns = "1.1.1.1",
            expiryDate = cfg.expiryDate,
            creatorNote = cfg.creatorNote,
            locked = false,
            lockFlags = cfg.lockFlags
        )
        return buildPortableContainerJson(plain, null, null)
    }

    // === SMART MULTI-FORMAT AUTO-DETECTOR & PARSER ===

    fun parseAnyConfigInput(rawText: String, filenameHint: String? = null): ConfigParseResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return ConfigParseResult.Invalid("Paste a config file, Base64 block, or share URI to inspect.")
        }

        // 1. Standard Share URIs (vmess://, vless://, trojan://, ss://, hysteria2://, hy2://)
        val lower = trimmed.lowercase()
        if (lower.startsWith("vmess://") || lower.startsWith("vless://") || lower.startsWith("trojan://")) {
            return UriParser.parseV2RayUri(trimmed, V2RayEngineConfig()).fold(
                onSuccess = { v ->
                    val proto = when (v.subProtocol) {
                        "VMess" -> TunnelProtocol.VMESS
                        "Trojan" -> TunnelProtocol.TROJAN
                        else -> TunnelProtocol.VLESS
                    }
                    val mode = buildString {
                        append("Xray ${v.subProtocol}")
                        append(" + ${v.network.uppercase()}")
                        if (v.security != "none") append(" + ${v.security.uppercase()}")
                    }
                    ConfigParseResult.Unlocked(
                        InspectedConfigData(
                            filename = filenameHint ?: "${v.subProtocol.lowercase()}_${v.address}.json",
                            format = ConfigFormat.JSON,
                            formatLabel = "Share URI (${v.subProtocol})",
                            connectionMode = mode,
                            protocol = proto,
                            sni = v.sni,
                            remoteProxy = "${v.address}:${v.port}",
                            payload = trimmed,
                            serverHost = v.address,
                            serverPort = v.port,
                            username = v.flow,
                            passwordOrUuid = v.uuidOrPassword,
                            transportPath = if (v.network == "grpc") "gRPC: ${v.grpcServiceName}" else "${v.network.uppercase()} ${v.wsPath}",
                            utlsFingerprint = v.utlsFingerprint,
                            alpn = v.alpn,
                            antiDpiFragment = v.tlsFragmentEnabled,
                            dns = "1.1.1.1",
                            expiryDate = null,
                            creatorNote = "Decoded from ${v.subProtocol} share URI",
                            locked = false,
                            rawSource = trimmed
                        )
                    )
                },
                onFailure = { ConfigParseResult.Invalid(it.message ?: "Malformed V2Ray URI") }
            )
        }
        if (lower.startsWith("ss://")) {
            return UriParser.parseShadowsocksUri(trimmed, ShadowsocksEngineConfig()).fold(
                onSuccess = { ss ->
                    ConfigParseResult.Unlocked(
                        InspectedConfigData(
                            filename = filenameHint ?: "ss_${ss.server}.json",
                            format = ConfigFormat.JSON,
                            formatLabel = "Shadowsocks SIP002 URI",
                            connectionMode = "Shadowsocks (${ss.method})",
                            protocol = TunnelProtocol.SHADOWSOCKS,
                            sni = ss.server,
                            remoteProxy = "${ss.server}:${ss.port}",
                            payload = trimmed,
                            serverHost = ss.server,
                            serverPort = ss.port,
                            username = ss.method,
                            passwordOrUuid = ss.passwordPsk,
                            transportPath = if (ss.plugin != "none") "${ss.plugin};${ss.pluginOpts}" else "Direct AEAD",
                            utlsFingerprint = "none",
                            alpn = "none",
                            antiDpiFragment = false,
                            dns = "1.1.1.1",
                            expiryDate = null,
                            creatorNote = "Decoded from SIP002 ss:// URI",
                            locked = false,
                            rawSource = trimmed
                        )
                    )
                },
                onFailure = { ConfigParseResult.Invalid(it.message ?: "Malformed ss:// URI") }
            )
        }
        if (lower.startsWith("hysteria2://") || lower.startsWith("hy2://")) {
            return UriParser.parseHysteria2Uri(trimmed, Hysteria2EngineConfig()).fold(
                onSuccess = { hy ->
                    val host = hy.serverPort.substringBefore(":")
                    val port = hy.serverPort.substringAfter(":", "443")
                    ConfigParseResult.Unlocked(
                        InspectedConfigData(
                            filename = filenameHint ?: "hysteria2_$host.json",
                            format = ConfigFormat.JSON,
                            formatLabel = "Hysteria 2 QUIC URI",
                            connectionMode = "Hysteria 2 QUIC + ${hy.obfsType.uppercase()}",
                            protocol = TunnelProtocol.HYSTERIA2,
                            sni = hy.sni,
                            remoteProxy = hy.serverPort,
                            payload = trimmed,
                            serverHost = host,
                            serverPort = port,
                            username = "Obfs: ${hy.obfsType}",
                            passwordOrUuid = hy.authPassword,
                            transportPath = "UDP Port-Hop ${hy.portHoppingRange}",
                            utlsFingerprint = "quic",
                            alpn = hy.alpn,
                            antiDpiFragment = false,
                            dns = "1.1.1.1",
                            expiryDate = null,
                            creatorNote = "Decoded from Hysteria 2 URI",
                            locked = false,
                            rawSource = trimmed
                        )
                    )
                },
                onFailure = { ConfigParseResult.Invalid(it.message ?: "Malformed Hysteria 2 URI") }
            )
        }

        // 2. Base64-wrapped OmniTunnel container (OMNI1://... or raw Base64 JSON)
        val maybeJsonText = when {
            trimmed.startsWith("OMNI1://") -> decodeBase64Safe(trimmed.removePrefix("OMNI1://"))
            trimmed.startsWith("{") -> trimmed
            isLikelyBase64(trimmed) -> decodeBase64Safe(trimmed)
            else -> null
        }

        if (maybeJsonText != null && maybeJsonText.trimStart().startsWith("{")) {
            val jsonParsed = runCatching { parseOmniJsonContainer(JSONObject(maybeJsonText), filenameHint, trimmed) }
            if (jsonParsed.isSuccess) return jsonParsed.getOrThrow()
        }

        // 3. Raw OpenVPN (.ovpn)
        if (trimmed.contains("dev tun", true) || trimmed.contains("remote ", true) && (trimmed.contains("proto ", true) || trimmed.contains("<ca>", true))) {
            return ConfigParseResult.Unlocked(parseOvpnProfile(trimmed, filenameHint))
        }

        // 4. Raw WireGuard (.conf)
        if (trimmed.contains("[Interface]", true) && trimmed.contains("[Peer]", true)) {
            val wg = UriParser.parseWireGuardConf(trimmed, WireGuardEngineConfig())
            val host = wg.endpoint.substringBefore(":")
            val port = wg.endpoint.substringAfter(":", "51820")
            return ConfigParseResult.Unlocked(
                InspectedConfigData(
                    filename = filenameHint ?: "wireguard_$host.conf",
                    format = ConfigFormat.CONF,
                    formatLabel = "WireGuard (.conf)",
                    connectionMode = "WireGuard Kernel Noise_IKpsk2",
                    protocol = TunnelProtocol.WIREGUARD,
                    sni = host,
                    remoteProxy = wg.endpoint,
                    payload = trimmed,
                    serverHost = host,
                    serverPort = port,
                    username = "AllowedIPs: ${wg.allowedIps}",
                    passwordOrUuid = wg.publicKey,
                    transportPath = "MTU ${wg.mtu} | Keepalive ${wg.persistentKeepalive}s",
                    utlsFingerprint = "none",
                    alpn = "udp",
                    antiDpiFragment = false,
                    dns = wg.dns,
                    expiryDate = null,
                    creatorNote = "Parsed WireGuard [Interface] + [Peer] profile",
                    locked = false,
                    rawSource = trimmed
                )
            )
        }

        return ConfigParseResult.Invalid("Unrecognized format. Supported: .ehi, .hc, .ovpn, .npv4, .hat, .conf, .json, Base64 container, or vmess/vless/trojan/ss/hysteria2 URI.")
    }

    private fun parseOmniJsonContainer(
        obj: JSONObject,
        filenameHint: String?,
        rawSource: String
    ): ConfigParseResult {
        val defaultFormat = inferFormatFromFilename(filenameHint) ?: ConfigFormat.JSON
        val fmt = runCatching { ConfigFormat.valueOf(obj.optString("format", defaultFormat.name)) }
            .getOrDefault(defaultFormat)
        val filename = obj.optString("filename", filenameHint ?: "imported.${fmt.ext}")
            .ifBlank { filenameHint ?: "imported.${fmt.ext}" }

        // Check if encrypted AES-256-GCM package
        val hasCiphertext = obj.has("ciphertext") && obj.has("salt") && obj.has("iv")
        if (hasCiphertext || obj.optBoolean("locked", false)) {
            val lfObj = obj.optJSONObject("lockFlags")
            val lockFlags = ConfigLockFlags(
                payload = lfObj?.optBoolean("payload", true) ?: true,
                proxy = lfObj?.optBoolean("proxy", true) ?: true,
                sni = lfObj?.optBoolean("sni", true) ?: true,
                credentials = lfObj?.optBoolean("credentials", true) ?: true
            )
            val pkg = EncryptedConfigPackage(
                alg = obj.optString("alg", "AES-256-GCM"),
                kdf = obj.optString("kdf", "PBKDF2-SHA256"),
                iterations = obj.optInt("iterations", PBKDF2_ITERATIONS),
                salt = obj.optString("salt", ""),
                iv = obj.optString("iv", ""),
                ciphertext = obj.optString("ciphertext", "")
            )
            return ConfigParseResult.Locked(
                filename = filename,
                format = fmt,
                formatLabel = obj.optString("formatLabel", formatDisplayLabel(fmt)),
                lockFlags = lockFlags,
                expiryDate = obj.optString("expiryDate", "").ifBlank { null },
                creatorNote = obj.optString("creatorNote", "").ifBlank { null },
                demoPasswordHint = obj.optString("demoPasswordHint", "").ifBlank { null },
                encryptedPackage = pkg,
                rawSource = rawSource
            )
        }

        // Check if Xray-core config.json
        if (obj.has("outbounds") && obj.has("inbounds")) {
            val outbounds = obj.optJSONArray("outbounds")
            val first = outbounds?.optJSONObject(0)
            val protoStr = first?.optString("protocol", "vless") ?: "vless"
            val stream = first?.optJSONObject("streamSettings")
            val net = stream?.optString("network", "tcp") ?: "tcp"
            val sec = stream?.optString("security", "tls") ?: "tls"
            val tlsObj = stream?.optJSONObject("tlsSettings") ?: stream?.optJSONObject("realitySettings")
            val sni = tlsObj?.optString("serverName", "") ?: ""
            val fp = tlsObj?.optString("fingerprint", "chrome") ?: "chrome"
            val proto = when (protoStr.lowercase()) {
                "vmess" -> TunnelProtocol.VMESS
                "trojan" -> TunnelProtocol.TROJAN
                else -> TunnelProtocol.VLESS
            }
            return ConfigParseResult.Unlocked(
                InspectedConfigData(
                    filename = filename,
                    format = ConfigFormat.JSON,
                    formatLabel = "Xray-Core JSON (.json)",
                    connectionMode = "V2Ray/Xray ${proto.shortTag} + ${net.uppercase()} + ${sec.uppercase()}",
                    protocol = proto,
                    sni = sni,
                    remoteProxy = "127.0.0.1:10808",
                    payload = rawSource,
                    serverHost = sni.ifBlank { "xray.omnitunnel.net" },
                    serverPort = "443",
                    username = proto.shortTag,
                    passwordOrUuid = "See Xray JSON outbound",
                    transportPath = net.uppercase(),
                    utlsFingerprint = fp,
                    alpn = "h2,http/1.1",
                    antiDpiFragment = rawSource.contains("fragment", true),
                    dns = "1.1.1.1",
                    expiryDate = null,
                    creatorNote = "Imported Xray-Core JSON outbound",
                    locked = false,
                    rawSource = rawSource
                )
            )
        }

        // Standard unlocked OmniTunnel container
        val inner = obj.optJSONObject("config") ?: obj
        val lfObj = obj.optJSONObject("lockFlags")
        val lockFlags = ConfigLockFlags(
            payload = lfObj?.optBoolean("payload", false) ?: false,
            proxy = lfObj?.optBoolean("proxy", false) ?: false,
            sni = lfObj?.optBoolean("sni", false) ?: false,
            credentials = lfObj?.optBoolean("credentials", false) ?: false
        )
        return ConfigParseResult.Unlocked(
            jsonToInspected(
                obj = inner,
                fallbackFilename = filename,
                fallbackFormat = fmt,
                wasLocked = false,
                lockFlags = lockFlags,
                rawSource = rawSource
            )
        )
    }

    private fun parseOvpnProfile(raw: String, filenameHint: String?): InspectedConfigData {
        var remoteHost = "ovpn.omnitunnel.net"
        var remotePort = "443"
        var proto = "tcp"
        var cipher = "AES-256-GCM"
        var httpProxy = ""
        var sni = ""

        raw.lines().map { it.trim() }.forEach { line ->
            when {
                line.startsWith("remote ", true) -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 2) remoteHost = parts[1]
                    if (parts.size >= 3) remotePort = parts[2]
                }
                line.startsWith("proto ", true) -> proto = line.substringAfter(" ").trim()
                line.startsWith("cipher ", true) || line.startsWith("data-ciphers ", true) ->
                    cipher = line.substringAfter(" ").trim()
                line.startsWith("http-proxy ", true) -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 3) httpProxy = "${parts[1]}:${parts[2]}"
                }
                line.startsWith("sni ", true) || line.contains("Host:", true) -> {
                    sni = line.substringAfter(" ").trim()
                }
            }
        }
        val blocks = UriParser.detectOvpnInlineBlocks(raw)
        val detected = buildList {
            if (blocks.hasCa) add("<ca>")
            if (blocks.hasCert) add("<cert>")
            if (blocks.hasKey) add("<key>")
            if (blocks.hasTlsAuth) add("<tls-auth>")
            if (blocks.hasTlsCrypt) add("<tls-crypt>")
        }.joinToString(" ").ifBlank { "External certs" }

        return InspectedConfigData(
            filename = filenameHint ?: "profile_${remoteHost}.ovpn",
            format = ConfigFormat.OVPN,
            formatLabel = "OpenVPN (.ovpn)",
            connectionMode = if (httpProxy.isNotBlank()) "OpenVPN ${proto.uppercase()} + HTTP Proxy" else "OpenVPN ${proto.uppercase()} ($cipher)",
            protocol = TunnelProtocol.OPENVPN,
            sni = sni.ifBlank { remoteHost },
            remoteProxy = httpProxy.ifBlank { "$remoteHost:$remotePort" },
            payload = raw,
            serverHost = remoteHost,
            serverPort = remotePort,
            username = "Cipher: $cipher",
            passwordOrUuid = "Inline PEM: $detected",
            transportPath = "TUN ${proto.uppercase()}/$remotePort",
            utlsFingerprint = "openssl",
            alpn = "none",
            antiDpiFragment = false,
            dns = "1.1.1.1",
            expiryDate = null,
            creatorNote = "Parsed OpenVPN profile • Inline blocks: $detected",
            locked = false,
            extraSummary = detected,
            rawSource = raw
        )
    }

    fun formatDisplayLabel(fmt: ConfigFormat): String = when (fmt) {
        ConfigFormat.EHI -> "HTTP Injector (.ehi)"
        ConfigFormat.HC -> "HTTP Custom (.hc)"
        ConfigFormat.OVPN -> "OpenVPN (.ovpn)"
        ConfigFormat.CONF -> "WireGuard (.conf)"
        ConfigFormat.NPV4 -> "NapsternetV (.npv4)"
        ConfigFormat.HAT -> "HA Tunnel (.hat)"
        ConfigFormat.JSON -> "Universal JSON (.json)"
    }

    private fun defaultConnectionMode(proto: TunnelProtocol, payload: String): String = when (proto) {
        TunnelProtocol.SSH -> when {
            payload.contains("websocket", true) -> "SSH WebSocket + TLS + Custom Payload"
            payload.contains("CONNECT", true) -> "HTTP Proxy + Custom Payload"
            else -> "TLS/SSL Stunnel + SSH"
        }
        TunnelProtocol.VLESS -> "V2Ray/Xray VLESS + XTLS-Vision + REALITY"
        TunnelProtocol.VMESS -> "V2Ray/Xray VMess + WS-TLS"
        TunnelProtocol.TROJAN -> "Trojan-GFW + TLS 1.3"
        TunnelProtocol.SOFTETHER -> "SoftEther SSL-VPN over HTTPS (L3)"
        TunnelProtocol.HYSTERIA2 -> "Hysteria 2 QUIC + Salamander Obfs"
        TunnelProtocol.DNSTT -> "DNSTT / SlowDNS over UDP :53"
        TunnelProtocol.OPENVPN -> "OpenVPN TCP/UDP AEAD"
        TunnelProtocol.WIREGUARD -> "WireGuard Kernel Noise_IKpsk2"
        TunnelProtocol.IKEV2 -> "IKEv2 / IPsec MOBIKE (UDP 500/4500)"
        TunnelProtocol.SHADOWSOCKS -> "Shadowsocks AEAD-2022"
        TunnelProtocol.UDP_CUSTOM -> "UDP Custom Multiplexed"
        TunnelProtocol.DIRECT -> "Direct Native Route"
    }

    private fun inferFormatFromFilename(name: String?): ConfigFormat? {
        val ext = name?.substringAfterLast(".", "")?.lowercase() ?: return null
        return ConfigFormat.entries.firstOrNull { it.ext.equals(ext, ignoreCase = true) }
    }

    private fun isLikelyBase64(s: String): Boolean {
        val clean = s.replace("\n", "").replace("\r", "").trim()
        return clean.length >= 24 && clean.matches(Regex("^[A-Za-z0-9+/=_-]+$"))
    }

    private fun decodeBase64Safe(raw: String): String? = runCatching {
        val norm = raw.trim().replace('-', '+').replace('_', '/')
        val padded = when (norm.length % 4) {
            2 -> "$norm=="
            3 -> "$norm="
            else -> norm
        }
        String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
    }.getOrNull()
}
