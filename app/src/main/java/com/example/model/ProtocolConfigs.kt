package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class V2RayEngineConfig(
    val subProtocol: String = "VLESS", // VLESS, VMess, Trojan
    val address: String = "sg1.omnitunnel.net",
    val port: String = "443",
    val uuidOrPassword: String = "9a3f8c2e-7b41-4d90-a512-77c9f0e2318a",
    val alterId: String = "0",
    val encryption: String = "none", // auto, none, aes-128-gcm, chacha20-poly1305
    val flow: String = "xtls-rprx-vision", // none, xtls-rprx-vision, xtls-rprx-vision-udp443
    val network: String = "ws", // raw/tcp, ws, grpc, httpupgrade, xhttp, mkcp
    val wsPath: String = "/vless-ws",
    val hostHeader: String = "cdn.cloudflare-edge.net",
    val grpcServiceName: String = "omni-grpc",
    val security: String = "reality", // none, tls, reality
    val sni: String = "www.microsoft.com",
    val utlsFingerprint: String = "chrome",
    val alpn: String = "h2,http/1.1",
    val allowInsecure: Boolean = false,
    val realityPublicKey: String = "cK8vR2mN9pQ4xT7wL1yZ6bF3hJ5dS0aE8uV2nM4kP9w",
    val realityShortId: String = "6ba85179e30d4fc2",
    val realitySpiderX: String = "/",
    val enableMux: Boolean = true,
    val muxConcurrency: Int = 8,
    val tlsFragmentEnabled: Boolean = true,
    val tlsFragmentPackets: String = "tlshello",
    val tlsFragmentLength: String = "10-20",
    val tlsFragmentInterval: String = "10-20ms"
)

@JsonClass(generateAdapter = true)
data class SshInjectorConfig(
    val host: String = "sg1.omnitunnel.net",
    val port: String = "443",
    val dropbearPort: String = "143",
    val username: String = "omni_pro",
    val password: String = "Ultra2026!",
    val privateKeyPem: String = "",
    val usePrivateKey: Boolean = false,
    val tunnelMode: String = "SSH WebSocket (WS / WSS)",
    val remoteProxy: String = "104.21.48.192:443",
    val proxyAuth: String = "",
    val sni: String = "cdn.cloudflare-edge.net",
    val autoReplaceResponse: Boolean = true,
    val replaceStatusLine: String = "HTTP/1.1 101 Switching Protocols",
    val keepAliveSec: Int = 30,
    val zlibCompression: Boolean = false,
    val udpgwPort: Int = 7300
)

@JsonClass(generateAdapter = true)
data class SoftEtherEngineConfig(
    val hostname: String = "omni-hub.softether.net",
    val port: String = "443",
    val virtualHub: String = "DEFAULT",
    val protocolMode: String = "SSL-VPN over HTTPS (Firewall Resistant)",
    val tunnelArch: String = "L3 IP-Routing", // L2 Ethernet-Bridging | L3 IP-Routing
    val dualStackIpv6: Boolean = true,
    val authMethod: String = "Password", // Password | RADIUS / NT Domain | X.509 Client Certificate
    val username: String = "vpn_admin",
    val password: String = "SoftEther2026!",
    val cipher: String = "AES-256-GCM + RSA-4096",
    val natTraversal: Boolean = true,
    val aesNiAccel: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ShadowsocksEngineConfig(
    val server: String = "nl1.omnitunnel.net",
    val port: String = "8388",
    val passwordPsk: String = "k9M2xP7qR4vT8wZ1bN5cF3hJ6dS0aE8uV2nM4kP9wLo=",
    val method: String = "2022-blake3-aes-256-gcm",
    val plugin: String = "none", // none, v2ray-plugin, obfs-local
    val pluginOpts: String = "tls;host=cdn.cloudflare-edge.net"
)

@JsonClass(generateAdapter = true)
data class DnsttEngineConfig(
    val resolver: String = "1.1.1.1",
    val transport: String = "UDP :53", // UDP :53, DoH :443, DoT :853
    val nameserverDomain: String = "ns1.tunnel.omnitunnel.net",
    val serverPublicKeyHex: String = "8f9c2a41b7e05d63c4a91f28e7d3b6054a1c8e92f0b4d7136a5e2c98d1f3a41b",
    val sshAuth: String = "omni_pro:Ultra2026!",
    val mtu: Int = 1100
)

@JsonClass(generateAdapter = true)
data class Hysteria2EngineConfig(
    val serverPort: String = "jp1.omnitunnel.net:443",
    val authPassword: String = "Hy2Brutal#2026",
    val obfsType: String = "salamander", // none | salamander
    val salamanderKey: String = "salamander-omni-key-99",
    val sni: String = "hy2-quic.omnitunnel.net",
    val alpn: String = "h3",
    val upMbps: Int = 80,
    val downMbps: Int = 250,
    val portHoppingRange: String = "20000-50000",
    val insecureTls: Boolean = false
)

@JsonClass(generateAdapter = true)
data class OpenVpnEngineConfig(
    val rawOvpn: String = """client
dev tun
proto tcp
remote de1.omnitunnel.net 443
resolv-retry infinite
nobind
persist-key
persist-tun
cipher AES-256-GCM
auth SHA256
<ca>
-----BEGIN CERTIFICATE-----
MIIOmniTunnelDemoRootCA...
-----END CERTIFICATE-----
</ca>
<tls-auth>
-----BEGIN OpenVPN Static key V1-----
a84c91f2e03b...
-----END OpenVPN Static key V1-----
</tls-auth>""",
    val transport: String = "TCP", // TCP | UDP
    val authUsername: String = "omni_ovpn",
    val authPassword: String = "OvpnPass2026!"
)

@JsonClass(generateAdapter = true)
data class WireGuardEngineConfig(
    val privateKey: String = "aK9vR2mN8pQ4xT7wL1yZ6bF3hJ5dS0aE8uV2nM4kP1c=",
    val publicKey: String = "eP3wT7yU9iO2aS4dF6gH8jK0lZ1xC3vB5nM7qW9rT2k=",
    val presharedKey: String = "mN4bV6cX8zL0kJ2hG4fD6sA8pO0iU2yT4rE6wQ8aS1d=",
    val endpoint: String = "ch1.omnitunnel.net:51820",
    val interfaceAddress: String = "10.66.66.2/32, fd42:42:42::2/128",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val dns: String = "1.1.1.1, 1.0.0.1",
    val mtu: String = "1420",
    val persistentKeepalive: String = "25"
)

@JsonClass(generateAdapter = true)
data class UdpCustomEngineConfig(
    val serverHost: String = "kr1.omnitunnel.net",
    val portRange: String = "1-65535",
    val auth: String = "omni_udp:Ultra2026!",
    val excludePorts: String = "53,5300,7300",
    val bufferSizeKb: Int = 128
)

@JsonClass(generateAdapter = true)
data class ProtocolStudioConfigs(
    val v2ray: V2RayEngineConfig = V2RayEngineConfig(),
    val ssh: SshInjectorConfig = SshInjectorConfig(),
    val softEther: SoftEtherEngineConfig = SoftEtherEngineConfig(),
    val shadowsocks: ShadowsocksEngineConfig = ShadowsocksEngineConfig(),
    val dnstt: DnsttEngineConfig = DnsttEngineConfig(),
    val hysteria2: Hysteria2EngineConfig = Hysteria2EngineConfig(),
    val openVpn: OpenVpnEngineConfig = OpenVpnEngineConfig(),
    val wireGuard: WireGuardEngineConfig = WireGuardEngineConfig(),
    val udpCustom: UdpCustomEngineConfig = UdpCustomEngineConfig()
)
