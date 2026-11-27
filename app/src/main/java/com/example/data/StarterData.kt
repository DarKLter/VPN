package com.example.data

import com.example.model.AdvancedProfile
import com.example.model.ConfigFormat
import com.example.model.ConfigLockFlags
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.model.MeshnetDevice
import com.example.model.SavedConfig
import com.example.model.ServerCategory
import com.example.model.ServerNode
import com.example.model.SpeedTestResult
import com.example.model.TunnelModifierFlags
import com.example.model.TunnelProtocol
import com.example.model.TweakPreset
import com.example.model.VpnAccount
import com.example.model.VpnSkin

object StarterData {

    val defaultPayload: String =
        "GET wss://cdn.cloudflare-edge.net/ HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf]User-Agent: OmniTunnel/2026[crlf][crlf]"

    val starterServers: List<ServerNode>
        get() = GlobalServersCatalog.allStarterServers

    val starterTweaks: List<TweakPreset> = listOf(
        TweakPreset(
            id = "twk-ws-cf",
            name = "WebSocket + Cloudflare CDN",
            category = "CDN / WS",
            protocol = TunnelProtocol.SSH,
            modifiers = TunnelModifierFlags(
                usePayload = true, useTlsStunnel = true, useWebSocket = true,
                autoReplace200 = true, enableDns = true, antiDpiFragment = true, forwardUdpGw = true
            ),
            sni = "cdn.cloudflare-edge.net",
            remoteProxy = "104.21.48.192:443",
            payload = defaultPayload,
            description = "SSH over WebSocket + TLS 1.3 with Cloudflare CDN front-domain injection."
        ),
        TweakPreset(
            id = "twk-auto-direct",
            name = "All-Country Auto Direct",
            category = "Direct",
            protocol = TunnelProtocol.DIRECT,
            modifiers = TunnelModifierFlags(
                usePayload = false, useHttpProxy = false, useTlsStunnel = false,
                useWebSocket = false, enableDns = true, antiDpiFragment = false
            ),
            sni = "direct.omnitunnel.net",
            remoteProxy = "",
            payload = "CONNECT [host_port] HTTP/1.1[crlf]Host: [host][crlf][crlf]",
            description = "Zero-overhead direct routing for unrestricted networks and rapid failover."
        ),
        TweakPreset(
            id = "twk-tls-cf",
            name = "TLS/SSL SNI CloudFront",
            category = "SSL / SNI",
            protocol = TunnelProtocol.SSH,
            modifiers = TunnelModifierFlags(
                usePayload = true, useTlsStunnel = true, useTlsProxy = true,
                useWebSocket = false, enableDns = true, antiDpiFragment = true
            ),
            sni = "d111111abcdef8.cloudfront.net",
            remoteProxy = "13.225.78.44:443",
            payload = "GET / HTTP/1.1[crlf]Host: d111111abcdef8.cloudfront.net[crlf]Connection: Keep-Alive[crlf][crlf]",
            description = "Stunnel SSL/TLS 1.3 SNI spoofing routed through CloudFront edge nodes."
        ),
        TweakPreset(
            id = "twk-vless-reality",
            name = "V2Ray VLESS-Reality",
            category = "Xray Core",
            protocol = TunnelProtocol.VLESS,
            modifiers = TunnelModifierFlags(
                usePayload = false, useTlsStunnel = true, useWebSocket = false,
                enableDns = true, antiDpiFragment = true, forwardUdpGw = true
            ),
            sni = "www.microsoft.com",
            remoteProxy = "103.152.220.41:443",
            payload = "VLESS+XTLS-Vision+REALITY // uTLS chrome_124",
            description = "Next-gen XTLS-Vision Reality eliminating TLS fingerprint anomalies."
        ),
        TweakPreset(
            id = "twk-vmess-ws",
            name = "VMess WS-TLS",
            category = "Xray Core",
            protocol = TunnelProtocol.VMESS,
            modifiers = TunnelModifierFlags(
                usePayload = true, useTlsStunnel = true, useWebSocket = true,
                autoReplace200 = true, enableDns = true, antiDpiFragment = true
            ),
            sni = "ws-edge.omnitunnel.net",
            remoteProxy = "172.67.142.88:443",
            payload = "GET /vmess-ws HTTP/1.1[crlf]Host: ws-edge.omnitunnel.net[crlf]Upgrade: websocket[crlf][crlf]",
            description = "Encrypted VMess transport multiplexed over TLS WebSocket path /vmess-ws."
        ),
        TweakPreset(
            id = "twk-softether",
            name = "SoftEther SSL-VPN HTTPS",
            category = "SSL-VPN",
            protocol = TunnelProtocol.SOFTETHER,
            modifiers = TunnelModifierFlags(
                usePayload = false, useTlsStunnel = true, enableDns = true,
                dataCompression = true, forwardUdpGw = true
            ),
            sni = "vpn-hub.omnitunnel.net",
            remoteProxy = "45.76.198.114:443",
            payload = "SOFTETHER_HTTPS_ENCAP // VirtualHub: VPNGATE",
            description = "Firewall-piercing HTTPS Layer-2/3 encapsulation for SoftEther hubs."
        ),
        TweakPreset(
            id = "twk-hysteria2",
            name = "Hysteria 2 High-Speed UDP",
            category = "QUIC / Gaming",
            protocol = TunnelProtocol.HYSTERIA2,
            modifiers = TunnelModifierFlags(
                usePayload = false, useTlsStunnel = true, enableDns = true,
                forwardUdpGw = true, antiDpiFragment = false
            ),
            sni = "hy2-quic.omnitunnel.net",
            remoteProxy = "103.152.220.41:443",
            payload = "HYSTERIA2+BRUTAL_CC // Obfs: salamander",
            description = "Brutal congestion-control QUIC UDP tunnel built for lossy mobile links."
        ),
        TweakPreset(
            id = "twk-dnstt",
            name = "SlowDNS / DNSTT",
            category = "DNS Tunnel",
            protocol = TunnelProtocol.DNSTT,
            modifiers = TunnelModifierFlags(
                usePayload = false, useTlsStunnel = false, enableDns = true,
                antiDpiFragment = false, dataCompression = true
            ),
            sni = "ns1.dns-tunnel.omnitunnel.net",
            remoteProxy = "1.1.1.1:53",
            payload = "DNSTT_UDP_RESOLVER // PubKey: 8f9c2a...e41b",
            description = "Resilient encrypted DNS tunnel over UDP/53 for captive portals & fallback."
        )
    )

    val starterConfigs: List<SavedConfig> by lazy {
        val lockedStunnelData = com.example.utils.InspectedConfigData(
            filename = "VIP-Stunnel-SNI-Locked.hc",
            format = ConfigFormat.HC,
            formatLabel = "HTTP Custom (.hc)",
            connectionMode = "TLS/SSL Stunnel + Custom Payload",
            protocol = TunnelProtocol.SSH,
            sni = "vip-edge.cloudfront.net",
            remoteProxy = "13.225.78.44:443",
            payload = "GET wss://vip-edge.cloudfront.net/ HTTP/1.1[crlf]Host: [host][crlf]X-Online-Host: vip-edge.cloudfront.net[crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
            serverHost = "sg1.omnitunnel.net",
            serverPort = "443",
            username = "vip_stunnel_01",
            passwordOrUuid = "Stunnel#VIP2026",
            transportPath = "TLS 1.3 Stunnel + WS /vip",
            utlsFingerprint = "chrome",
            alpn = "h2,http/1.1",
            antiDpiFragment = true,
            dns = "1.1.1.1",
            expiryDate = "2027-03-31",
            creatorNote = "VIP Stunnel SNI locked bundle — unlocked with AES-256-GCM!",
            locked = true,
            lockFlags = ConfigLockFlags(payload = true, proxy = true, sni = true, credentials = true)
        )
        val encStunnel = com.example.utils.ConfigCrypto.encryptConfigPayload(
            com.example.utils.ConfigCrypto.inspectedToPayloadJson(lockedStunnelData),
            "VIP2026"
        )

        val lockedHy2Data = com.example.utils.InspectedConfigData(
            filename = "Pro-Hysteria2-QUIC-Locked.ehi",
            format = ConfigFormat.EHI,
            formatLabel = "HTTP Injector (.ehi)",
            connectionMode = "Hysteria 2 QUIC + Salamander Obfs",
            protocol = TunnelProtocol.HYSTERIA2,
            sni = "hy2-brutal.omnitunnel.net",
            remoteProxy = "jp1.omnitunnel.net:443",
            payload = "hysteria2://Hy2Brutal%232026@jp1.omnitunnel.net:443?obfs=salamander&obfs-password=salamander-omni-99&sni=hy2-brutal.omnitunnel.net&mport=20000-50000#Pro-Hy2",
            serverHost = "jp1.omnitunnel.net",
            serverPort = "443",
            username = "Obfs: salamander",
            passwordOrUuid = "Hy2Brutal#2026",
            transportPath = "QUIC/UDP Port-Hop 20000-50000",
            utlsFingerprint = "quic",
            alpn = "h3",
            antiDpiFragment = false,
            dns = "1.1.1.1",
            expiryDate = "2027-06-30",
            creatorNote = "Pro Gaming Hysteria 2 Brutal QUIC bundle — encrypted with AES-256-GCM!",
            locked = true,
            lockFlags = ConfigLockFlags(payload = true, proxy = true, sni = true, credentials = true)
        )
        val encHy2 = com.example.utils.ConfigCrypto.encryptConfigPayload(
            com.example.utils.ConfigCrypto.inspectedToPayloadJson(lockedHy2Data),
            "OMNI123"
        )

        listOf(
            SavedConfig(
                id = "cfg-p4-1",
                name = "SG-Cloudflare-WS-101.ehi",
                format = ConfigFormat.EHI,
                locked = false,
                lockFlags = ConfigLockFlags(payload = false, proxy = false, sni = false, credentials = false),
                expiryDate = "2027-01-31",
                creatorNote = "HTTP Injector SSH + WebSocket + Custom Payload + Cloudflare Proxy",
                rawPayload = defaultPayload,
                rawSni = "cdn.cloudflare-edge.net",
                rawProxy = "104.21.48.192:443",
                rawProtocol = TunnelProtocol.SSH,
                createdAt = "2026-11-20"
            ),
            SavedConfig(
                id = "cfg-p4-2",
                name = "PH-VLESS-Reality-Ultra.hc",
                format = ConfigFormat.HC,
                locked = false,
                lockFlags = ConfigLockFlags(payload = false, proxy = false, sni = false, credentials = false),
                expiryDate = "2027-02-28",
                creatorNote = "HTTP Custom Xray VLESS XTLS-Vision + REALITY + Anti-DPI Fragment",
                rawPayload = "vless://9a3f8c2e-7b41-4d90-a512-77c9f0e2318a@sg1.omnitunnel.net:443?encryption=none&flow=xtls-rprx-vision&security=reality&sni=www.microsoft.com&fp=chrome&pbk=cK8vR2mN9pQ4xT7wL1yZ6bF3hJ5dS0aE8uV2nM4kP9w&sid=6ba85179e30d4fc2&type=tcp#PH-VLESS-Reality",
                rawSni = "www.microsoft.com",
                rawProxy = "sg1.omnitunnel.net:443",
                rawProtocol = TunnelProtocol.VLESS,
                createdAt = "2026-11-21"
            ),
            SavedConfig(
                id = "cfg-p4-3",
                name = "JP-VPNGate-TCP443.ovpn",
                format = ConfigFormat.OVPN,
                locked = false,
                lockFlags = ConfigLockFlags(payload = false, proxy = false, sni = false, credentials = false),
                expiryDate = "2027-04-15",
                creatorNote = "Tokyo VPN Gate OpenVPN TCP/443 AEAD profile with inline CA & TLS-Auth",
                rawPayload = """client
dev tun
proto tcp
remote jp1.omnitunnel.net 443
resolv-retry infinite
nobind
persist-key
persist-tun
cipher AES-256-GCM
auth SHA256
<ca>
-----BEGIN CERTIFICATE-----
MIIOmniTunnelVPNGateTokyoRootCA2026
-----END CERTIFICATE-----
</ca>
<tls-auth>
-----BEGIN OpenVPN Static key V1-----
a84c91f2e03b77d491c28e504f1a92bc
-----END OpenVPN Static key V1-----
</tls-auth>""",
                rawSni = "jp1.omnitunnel.net",
                rawProxy = "jp1.omnitunnel.net:443",
                rawProtocol = TunnelProtocol.OPENVPN,
                createdAt = "2026-11-22"
            ),
            SavedConfig(
                id = "cfg-p4-4",
                name = "US-SoftEther-HTTPS-L3.json",
                format = ConfigFormat.JSON,
                locked = false,
                lockFlags = ConfigLockFlags(payload = false, proxy = false, sni = false, credentials = false),
                expiryDate = "2027-05-01",
                creatorNote = "SoftEther SSL-VPN over HTTPS + AES-256-GCM VirtualHub DEFAULT",
                rawPayload = "SOFTETHER_HTTPS_L3 // Hub: DEFAULT // Cipher: AES-256-GCM + RSA-4096 // NAT-T ON",
                rawSni = "us-hub.softether.net",
                rawProxy = "us-hub.softether.net:443",
                rawProtocol = TunnelProtocol.SOFTETHER,
                createdAt = "2026-11-23"
            ),
            SavedConfig(
                id = "cfg-p4-5",
                name = "VIP-Stunnel-SNI-Locked.hc",
                format = ConfigFormat.HC,
                locked = true,
                encryptedBlob = encStunnel.ciphertext,
                salt = encStunnel.salt,
                iv = encStunnel.iv,
                demoPasswordHint = "VIP2026",
                lockFlags = ConfigLockFlags(payload = true, proxy = true, sni = true, credentials = true),
                expiryDate = "2027-03-31",
                creatorNote = "AES-256-GCM Password-Locked VIP Stunnel + SNI Config",
                rawPayload = null,
                rawSni = null,
                rawProxy = null,
                rawProtocol = TunnelProtocol.SSH,
                createdAt = "2026-11-24"
            ),
            SavedConfig(
                id = "cfg-p4-6",
                name = "Pro-Hysteria2-QUIC-Locked.ehi",
                format = ConfigFormat.EHI,
                locked = true,
                encryptedBlob = encHy2.ciphertext,
                salt = encHy2.salt,
                iv = encHy2.iv,
                demoPasswordHint = "OMNI123",
                lockFlags = ConfigLockFlags(payload = true, proxy = true, sni = true, credentials = true),
                expiryDate = "2027-06-30",
                creatorNote = "AES-256-GCM Password-Locked Pro Hysteria 2 QUIC Bundle",
                rawPayload = null,
                rawSni = null,
                rawProxy = null,
                rawProtocol = TunnelProtocol.HYSTERIA2,
                createdAt = "2026-11-25"
            )
        )
    }

    val starterAccounts: List<VpnAccount> = listOf(
        VpnAccount(
            id = "acc-1",
            username = "omni_pro",
            passwordOrUuid = "Ultra2026!",
            serverId = "srv-sg-1",
            protocol = TunnelProtocol.SSH,
            createdAt = "2026-11-18",
            expiresAt = "2026-12-18",
            dataLimitGb = null,
            dataUsedMb = 642.4,
            maxDevices = 3,
            active = true,
            uri = "ssh://omni_pro@sg1.omnitunnel.net:443#SG-OmniTunnel"
        ),
        VpnAccount(
            id = "acc-2",
            username = "tokyo_xray_01",
            passwordOrUuid = "9a3f8c2e-7b41-4d90-a512-77c9f0e2318a",
            serverId = "srv-jp-1",
            protocol = TunnelProtocol.VLESS,
            createdAt = "2026-11-21",
            expiresAt = "2026-12-21",
            dataLimitGb = 250,
            dataUsedMb = 184.2,
            maxDevices = 5,
            active = true,
            uri = "vless://9a3f8c2e-7b41-4d90-a512-77c9f0e2318a@jp1.omnitunnel.net:443?encryption=none&flow=xtls-rprx-vision&security=reality&sni=www.microsoft.com&fp=chrome#JP-Tokyo"
        ),
        VpnAccount(
            id = "acc-3",
            username = "hy2_gamer_01",
            passwordOrUuid = "Hy2Gamer#2026",
            serverId = "srv-sg-1",
            protocol = TunnelProtocol.HYSTERIA2,
            createdAt = "2026-11-24",
            expiresAt = "2027-02-22",
            dataLimitGb = 200,
            dataUsedMb = 4120.5,
            maxDevices = 4,
            active = true,
            uri = "hysteria2://Hy2Gamer%232026@sg1.omnitunnel.net:443?obfs=salamander&obfs-password=salamander-omni-99&sni=hy2-quic.omnitunnel.net#SG-Gaming-Hy2"
        )
    )

    val starterMeshnetDevices: List<MeshnetDevice> = listOf(
        MeshnetDevice(
            id = "mesh-phone",
            name = "Pixel-9-Pro.omni",
            deviceType = "Android Phone",
            meshIp = "100.88.14.2",
            online = true,
            isVps = false
        ),
        MeshnetDevice(
            id = "mesh-laptop",
            name = "ThinkPad-X1.omni",
            deviceType = "Linux Laptop",
            meshIp = "100.88.14.9",
            online = true,
            isVps = false
        ),
        MeshnetDevice(
            id = "mesh-home",
            name = "Home-Workstation.omni",
            deviceType = "Home PC",
            meshIp = "100.88.14.21",
            online = true,
            isVps = false
        ),
        MeshnetDevice(
            id = "mesh-vps",
            name = "Self-Hosted-VPS-01.omni",
            deviceType = "Self-Hosted VPS Exit",
            meshIp = "100.88.14.100",
            online = true,
            isVps = true
        )
    )

    val starterProfiles: List<AdvancedProfile> = listOf(
        AdvancedProfile(
            id = "prof-1",
            name = "PH Low-Ping Gaming",
            skin = VpnSkin.VIP_SNIPHER,
            serverId = "srv-ph-mnl",
            protocol = TunnelProtocol.HYSTERIA2,
            tweakId = "twk-hysteria2",
            sni = "hy2-quic.omnitunnel.net",
            remoteProxy = "112.198.44.21:443",
            payload = "HYSTERIA2+BRUTAL_CC // Obfs: salamander",
            dnsPreset = "Cloudflare 1.1.1.1",
            killSwitch = false,
            antiDpi = true
        ),
        AdvancedProfile(
            id = "prof-2",
            name = "Strict Privacy Multi-Hop",
            skin = VpnSkin.PROTON_VPN,
            serverId = "srv-ch-1",
            protocol = TunnelProtocol.VLESS,
            tweakId = "twk-vless-reality",
            sni = "www.microsoft.com",
            remoteProxy = "185.159.157.22:443",
            payload = "VLESS+XTLS-Vision+REALITY // Secure Core CH -> DE",
            dnsPreset = "Quad9 9.9.9.9",
            killSwitch = true,
            antiDpi = true
        ),
        AdvancedProfile(
            id = "prof-3",
            name = "Stealth Anti-DPI Cloudflare WS",
            skin = VpnSkin.HTTP_INJECTOR,
            serverId = "srv-sg-1",
            protocol = TunnelProtocol.SSH,
            tweakId = "twk-ws-cf",
            sni = "cdn.cloudflare-edge.net",
            remoteProxy = "104.21.48.192:443",
            payload = defaultPayload,
            dnsPreset = "Cloudflare 1.1.1.1",
            killSwitch = true,
            antiDpi = true
        ),
        AdvancedProfile(
            id = "prof-4",
            name = "Self-Hosted SoftEther Office",
            skin = VpnSkin.HTTP_CUSTOM,
            serverId = "srv-own-vps",
            protocol = TunnelProtocol.SOFTETHER,
            tweakId = "twk-softether",
            sni = "vps.omnitunnel.net",
            remoteProxy = "103.152.220.41:443",
            payload = "SOFTETHER_HTTPS_ENCAP // VirtualHub: DEFAULT",
            dnsPreset = "Google 8.8.8.8",
            killSwitch = true,
            antiDpi = false
        )
    )

    val starterSpeedTests: List<SpeedTestResult> = listOf(
        SpeedTestResult(
            id = "spd-1",
            timestamp = "14:42:10",
            serverName = "SG-Marina Ultra #01",
            protocol = TunnelProtocol.SSH,
            pingMs = 24,
            jitterMs = 3,
            downloadMbps = 148.6,
            uploadMbps = 62.4
        )
    )

    val starterLogs: List<LogEntry> = listOf(
        LogEntry(
            id = "log-boot-1",
            timestamp = "15:00:01",
            level = LogLevel.INFO,
            source = "OmniCore",
            message = "OmniTunnel Ultra v1.0 initialized (8-skin engine ready)"
        ),
        LogEntry(
            id = "log-boot-2",
            timestamp = "15:00:01",
            level = LogLevel.INFO,
            source = "NodePool",
            message = "Loaded 38 global multi-country & VPN Gate nodes + 8 protocol presets"
        ),
        LogEntry(
            id = "log-boot-3",
            timestamp = "15:00:02",
            level = LogLevel.INFO,
            source = "Storage",
            message = "Local state key 'omnitunnel_ultra_v1' mounted offline"
        )
    )
}
