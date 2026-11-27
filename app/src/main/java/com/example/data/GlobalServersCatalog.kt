package com.example.data

import com.example.model.ServerCategory
import com.example.model.ServerNode
import com.example.model.TunnelProtocol

data class SplitTunnelAppEntry(
    val packageName: String,
    val displayName: String,
    val category: String,
    val isP2pTorrent: Boolean = false
)

data class CdnPresetList(
    val name: String,
    val badge: String,
    val hosts: List<String>
)

object GlobalServersCatalog {

    val cdnDiagnosticPresets: List<CdnPresetList> = listOf(
        CdnPresetList(
            name = "Cloudflare Edge",
            badge = "CF",
            hosts = listOf("cloudflare.com", "1.1.1.1", "workers.dev", "pages.dev", "cdnjs.cloudflare.com")
        ),
        CdnPresetList(
            name = "Amazon CloudFront",
            badge = "AWS",
            hosts = listOf("d111111abcdef8.cloudfront.net", "aws.amazon.com", "cloudfront.net")
        ),
        CdnPresetList(
            name = "Fastly CDN",
            badge = "FSL",
            hosts = listOf("fastly.com", "fastly.net", "github.githubassets.com")
        ),
        CdnPresetList(
            name = "Google Cloud / GStatic",
            badge = "GCP",
            hosts = listOf("www.gstatic.com", "fonts.googleapis.com", "cloud.google.com")
        ),
        CdnPresetList(
            name = "Akamai & Global Edge",
            badge = "AKA",
            hosts = listOf("akamai.com", "microsoft.com", "apple.com", "cdn.jsdelivr.net")
        )
    )

    val splitTunnelApps: List<SplitTunnelAppEntry> = listOf(
        SplitTunnelAppEntry("com.android.chrome", "Chrome", "Browser"),
        SplitTunnelAppEntry("com.google.android.youtube", "YouTube", "Streaming"),
        SplitTunnelAppEntry("com.netflix.mediaclient", "Netflix", "Streaming"),
        SplitTunnelAppEntry("com.mobile.legends", "Mobile Legends", "Gaming"),
        SplitTunnelAppEntry("com.tencent.ig", "PUBG Mobile", "Gaming"),
        SplitTunnelAppEntry("com.whatsapp", "WhatsApp", "Messaging"),
        SplitTunnelAppEntry("org.telegram.messenger", "Telegram", "Messaging"),
        SplitTunnelAppEntry("com.omni.mobilebanking", "Banking App", "Finance"),
        SplitTunnelAppEntry("com.spotify.music", "Spotify", "Music"),
        SplitTunnelAppEntry("com.discord", "Discord", "Voice & Chat"),
        SplitTunnelAppEntry("com.instagram.android", "Instagram", "Social"),
        SplitTunnelAppEntry("com.zhiliaoapp.musically", "TikTok", "Social"),
        SplitTunnelAppEntry("us.zoom.videomeetings", "Zoom", "Productivity"),
        SplitTunnelAppEntry("com.valvesoftware.android.steam.community", "Steam", "Gaming"),
        SplitTunnelAppEntry("com.bittorrent.client", "BitTorrent", "P2P / Torrent", isP2pTorrent = true),
        SplitTunnelAppEntry("com.utorrent.client", "uTorrent", "P2P / Torrent", isP2pTorrent = true)
    )

    private val coreProtos = listOf(
        TunnelProtocol.SSH, TunnelProtocol.VLESS, TunnelProtocol.VMESS,
        TunnelProtocol.HYSTERIA2, TunnelProtocol.SOFTETHER, TunnelProtocol.WIREGUARD
    )
    private val allProtos = TunnelProtocol.entries

    val allStarterServers: List<ServerNode> = listOf(
        // === ASIA-PACIFIC (13) ===
        ServerNode("srv-ph-mnl", "PH-Manila BGC Fiber", "Philippines", "PH", "\uD83C\uDDF5\uD83C\uDDED", "Manila", 14.5995, 120.9842, "ph-mnl.omnitunnel.net", "112.198.44.21", 443, 16, 36, ServerCategory.VIP, allProtos, 4),
        ServerNode("srv-ph-ceb", "PH-Cebu Visayas Edge", "Philippines", "PH", "\uD83C\uDDF5\uD83C\uDDED", "Cebu", 10.3157, 123.8854, "ph-ceb.omnitunnel.net", "112.198.89.14", 443, 22, 29, ServerCategory.FREE, coreProtos, 4),
        ServerNode("srv-sg-1", "SG-01 Marina Gaming", "Singapore", "SG", "\uD83C\uDDF8\uD83C\uDDEC", "Singapore", 1.3521, 103.8198, "sg1.omnitunnel.net", "103.152.220.41", 443, 24, 31, ServerCategory.GAMING, allProtos, 4),
        ServerNode("srv-sg-2", "SG-02 Jurong Ultra VIP", "Singapore", "SG", "\uD83C\uDDF8\uD83C\uDDEC", "Singapore", 1.3329, 103.7436, "sg2.omnitunnel.net", "103.152.221.88", 443, 26, 25, ServerCategory.VIP, allProtos, 4),
        ServerNode("srv-jp-1", "JP-Tokyo Shibuya Gaming", "Japan", "JP", "\uD83C\uDDEF\uD83C\uDDF5", "Tokyo", 35.6762, 139.6503, "jp1.omnitunnel.net", "45.76.198.114", 443, 38, 42, ServerCategory.GAMING, allProtos, 4),
        ServerNode("srv-jp-2", "JP-Osaka Kansai Stream", "Japan", "JP", "\uD83C\uDDEF\uD83C\uDDF5", "Osaka", 34.6937, 135.5023, "jp2.omnitunnel.net", "45.76.204.52", 443, 41, 33, ServerCategory.STREAMING, coreProtos, 4),
        ServerNode("srv-kr-1", "KR-Seoul Low-Ping Arena", "South Korea", "KR", "\uD83C\uDDF0\uD83C\uDDF7", "Seoul", 37.5665, 126.9780, "kr1.omnitunnel.net", "211.234.119.70", 443, 39, 39, ServerCategory.GAMING, allProtos, 4),
        ServerNode("srv-hk-1", "HK-Kowloon Express", "Hong Kong", "HK", "\uD83C\uDDED\uD83C\uDDF0", "Hong Kong", 22.3193, 114.1694, "hk1.omnitunnel.net", "103.246.120.18", 443, 28, 44, ServerCategory.VIP, coreProtos, 4),
        ServerNode("srv-tw-1", "TW-Taipei Xinyi Direct", "Taiwan", "TW", "\uD83C\uDDF9\uD83C\uDDFC", "Taipei", 25.0330, 121.5654, "tw1.omnitunnel.net", "118.163.94.22", 443, 31, 28, ServerCategory.FREE, coreProtos, 4),
        ServerNode("srv-in-1", "IN-Mumbai Edge Direct", "India", "IN", "\uD83C\uDDEE\uD83C\uDDF3", "Mumbai", 19.0760, 72.8777, "in1.omnitunnel.net", "139.59.42.105", 443, 54, 58, ServerCategory.FREE, coreProtos, 3),
        ServerNode("srv-id-1", "ID-Jakarta Sudirman", "Indonesia", "ID", "\uD83C\uDDEE\uD83C\uDDE9", "Jakarta", -6.2088, 106.8456, "id1.omnitunnel.net", "103.112.16.77", 443, 37, 46, ServerCategory.FREE, coreProtos, 4),
        ServerNode("srv-vn-1", "VN-Hanoi Red River", "Vietnam", "VN", "\uD83C\uDDFB\uD83C\uDDF3", "Hanoi", 21.0278, 105.8342, "vn1.omnitunnel.net", "103.74.122.40", 443, 35, 38, ServerCategory.FREE, coreProtos, 4),
        ServerNode("srv-au-1", "AU-Sydney Harbour Relay", "Australia", "AU", "\uD83C\uDDE6\uD83C\uDDFA", "Sydney", -33.8688, 151.2093, "au1.omnitunnel.net", "103.21.244.62", 443, 92, 22, ServerCategory.STREAMING, coreProtos, 3),

        // === AMERICAS (7) ===
        ServerNode("srv-us-1", "US-New York Stream Pro", "United States", "US", "\uD83C\uDDFA\uD83C\uDDF8", "New York", 40.7128, -74.0060, "us-ny.omnitunnel.net", "198.51.100.84", 443, 89, 54, ServerCategory.STREAMING, allProtos, 3),
        ServerNode("srv-us-la", "US-Los Angeles West", "United States", "US", "\uD83C\uDDFA\uD83C\uDDF8", "Los Angeles", 34.0522, -118.2437, "us-la.omnitunnel.net", "198.51.102.31", 443, 78, 49, ServerCategory.STREAMING, coreProtos, 3),
        ServerNode("srv-us-dal", "US-Dallas Central Core", "United States", "US", "\uD83C\uDDFA\uD83C\uDDF8", "Dallas", 32.7767, -96.7970, "us-dal.omnitunnel.net", "198.51.105.19", 443, 94, 34, ServerCategory.FREE, coreProtos, 3),
        ServerNode("srv-us-mia", "US-Miami LatAm Gateway", "United States", "US", "\uD83C\uDDFA\uD83C\uDDF8", "Miami", 25.7617, -80.1918, "us-mia.omnitunnel.net", "198.51.109.66", 443, 98, 41, ServerCategory.VIP, coreProtos, 3),
        ServerNode("srv-ca-1", "CA-Toronto Maple Gate", "Canada", "CA", "\uD83C\uDDE8\uD83C\uDDE6", "Toronto", 43.6532, -79.3832, "ca1.omnitunnel.net", "192.99.211.48", 443, 96, 45, ServerCategory.FREE, coreProtos, 3),
        ServerNode("srv-br-1", "BR-Sao Paulo Paulista", "Brazil", "BR", "\uD83C\uDDE7\uD83C\uDDF7", "Sao Paulo", -23.5505, -46.6333, "br1.omnitunnel.net", "177.54.148.33", 443, 148, 28, ServerCategory.FREE, coreProtos, 2),
        ServerNode("srv-mx-1", "MX-Mexico City Reforma", "Mexico", "MX", "\uD83C\uDDF2\uD83C\uDDFD", "Mexico City", 19.4326, -99.1332, "mx1.omnitunnel.net", "187.188.62.14", 443, 121, 31, ServerCategory.FREE, coreProtos, 3),

        // === EUROPE (8) ===
        ServerNode("srv-gb-1", "UK-London Docklands", "United Kingdom", "GB", "\uD83C\uDDEC\uD83C\uDDE7", "London", 51.5072, -0.1276, "uk1.omnitunnel.net", "51.140.214.92", 443, 76, 49, ServerCategory.STREAMING, allProtos, 3),
        ServerNode("srv-de-1", "DE-Frankfurt Core X", "Germany", "DE", "\uD83C\uDDE9\uD83C\uDDEA", "Frankfurt", 50.1109, 8.6821, "de1.omnitunnel.net", "185.199.108.53", 443, 64, 27, ServerCategory.VIP, allProtos, 4),
        ServerNode("srv-nl-1", "NL-Amsterdam Privacy Hub", "Netherlands", "NL", "\uD83C\uDDF3\uD83C\uDDF1", "Amsterdam", 52.3676, 4.9041, "nl1.omnitunnel.net", "145.239.88.19", 443, 68, 34, ServerCategory.VIP, allProtos, 4),
        ServerNode("srv-fr-1", "FR-Paris La Defense", "France", "FR", "\uD83C\uDDEB\uD83C\uDDF7", "Paris", 48.8566, 2.3522, "fr1.omnitunnel.net", "51.158.92.41", 443, 73, 39, ServerCategory.STREAMING, coreProtos, 3),
        ServerNode("srv-ch-1", "CH-Zurich Secure Core", "Switzerland", "CH", "\uD83C\uDDE8\uD83C\uDDED", "Zurich", 47.3769, 8.5417, "ch1.omnitunnel.net", "185.159.157.22", 443, 71, 19, ServerCategory.SECURE_CORE, allProtos, 4),
        ServerNode("srv-is-1", "IS-Reykjavik Secure Core", "Iceland", "IS", "\uD83C\uDDEE\uD83C\uDDF8", "Reykjavik", 64.1466, -21.9426, "is1.omnitunnel.net", "185.112.144.18", 443, 84, 14, ServerCategory.SECURE_CORE, allProtos, 4),
        ServerNode("srv-se-1", "SE-Stockholm Secure Core", "Sweden", "SE", "\uD83C\uDDF8\uD83C\uDDEA", "Stockholm", 59.3293, 18.0686, "se1.omnitunnel.net", "185.65.134.91", 443, 77, 17, ServerCategory.SECURE_CORE, allProtos, 4),
        ServerNode("srv-es-1", "ES-Madrid Iberia", "Spain", "ES", "\uD83C\uDDEA\uD83C\uDDF8", "Madrid", 40.4168, -3.7038, "es1.omnitunnel.net", "185.94.188.62", 443, 81, 36, ServerCategory.FREE, coreProtos, 3),

        // === MIDDLE EAST & AFRICA (3) ===
        ServerNode("srv-ae-1", "AE-Dubai Internet City", "UAE", "AE", "\uD83C\uDDE6\uD83C\uDDEA", "Dubai", 25.2048, 55.2708, "ae1.omnitunnel.net", "185.146.20.44", 443, 66, 33, ServerCategory.VIP, coreProtos, 4),
        ServerNode("srv-tr-1", "TR-Istanbul Bosphorus", "Turkey", "TR", "\uD83C\uDDF9\uD83C\uDDF7", "Istanbul", 41.0082, 28.9784, "tr1.omnitunnel.net", "185.85.238.15", 443, 79, 44, ServerCategory.FREE, coreProtos, 3),
        ServerNode("srv-za-1", "ZA-Johannesburg Metro", "South Africa", "ZA", "\uD83C\uDDFF\uD83C\uDDE6", "Johannesburg", -26.2041, 28.0473, "za1.omnitunnel.net", "196.25.114.28", 443, 134, 21, ServerCategory.FREE, coreProtos, 2),

        // === VPN GATE PUBLIC VOLUNTEER RELAYS (6) ===
        ServerNode("vpngate-jp-01", "VPNGate JP-Tsukuba #01", "Japan", "JP", "\uD83C\uDDEF\uD83C\uDDF5", "Tsukuba", 36.0835, 140.0766, "public-vpn-01.opengw.net", "219.100.37.11", 443, 44, 52, ServerCategory.VPNGATE, listOf(TunnelProtocol.SOFTETHER, TunnelProtocol.OPENVPN, TunnelProtocol.SSH), 4, ovpnFileIndex = 1),
        ServerNode("vpngate-kr-02", "VPNGate KR-Busan #02", "South Korea", "KR", "\uD83C\uDDF0\uD83C\uDDF7", "Busan", 35.1796, 129.0756, "public-vpn-02.opengw.net", "121.138.94.20", 443, 47, 48, ServerCategory.VPNGATE, listOf(TunnelProtocol.SOFTETHER, TunnelProtocol.OPENVPN), 4, ovpnFileIndex = 2),
        ServerNode("vpngate-us-03", "VPNGate US-Seattle #03", "United States", "US", "\uD83C\uDDFA\uD83C\uDDF8", "Seattle", 47.6062, -122.3321, "public-vpn-03.opengw.net", "67.185.44.91", 443, 86, 57, ServerCategory.VPNGATE, listOf(TunnelProtocol.SOFTETHER, TunnelProtocol.OPENVPN), 3, ovpnFileIndex = 3),
        ServerNode("vpngate-th-04", "VPNGate TH-Bangkok #04", "Thailand", "TH", "\uD83C\uDDF9\uD83C\uDDED", "Bangkok", 13.7563, 100.5018, "public-vpn-04.opengw.net", "171.96.218.63", 443, 39, 44, ServerCategory.VPNGATE, listOf(TunnelProtocol.SOFTETHER, TunnelProtocol.OPENVPN), 4, ovpnFileIndex = 4),
        ServerNode("vpngate-vn-05", "VPNGate VN-HoChiMinh #05", "Vietnam", "VN", "\uD83C\uDDFB\uD83C\uDDF3", "Ho Chi Minh", 10.8231, 106.6297, "public-vpn-05.opengw.net", "113.161.78.42", 443, 34, 41, ServerCategory.VPNGATE, listOf(TunnelProtocol.SOFTETHER, TunnelProtocol.OPENVPN), 4, ovpnFileIndex = 5),
        ServerNode("vpngate-de-06", "VPNGate DE-Munich #06", "Germany", "DE", "\uD83C\uDDE9\uD83C\uDDEA", "Munich", 48.1351, 11.5820, "public-vpn-06.opengw.net", "91.64.112.19", 443, 69, 36, ServerCategory.VPNGATE, listOf(TunnelProtocol.SOFTETHER, TunnelProtocol.OPENVPN), 3, ovpnFileIndex = 6),

        // === STARTER SELF-HOSTED OWN VPS ===
        ServerNode("srv-own-vps", "My Self-Hosted VPS #01", "Singapore", "SG", "\uD83C\uDDF8\uD83C\uDDEC", "Private VPS", 1.2903, 103.8520, "myvps.omnitunnel.local", "100.88.14.100", 443, 19, 12, ServerCategory.OWN, allProtos, 4, isCustom = true)
    )
}
