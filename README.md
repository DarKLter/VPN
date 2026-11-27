# OmniTunnel Ultra — Complete User Manual, VPS, V2Ray/SSH & Signed APK Guide

**OmniTunnel Ultra** (`applicationId = com.aistudio.omnitunnel.kxvqrz`, `namespace = com.example`, `minSdk = 24`, `targetSdk = 36`) is a native Android (**Kotlin + Jetpack Compose + Material 3**) multi-protocol VPN, custom tunneling studio, real-time telemetry suite, and self-hosted VPS management application featuring **8 switchable VPN UI skins**, automated geodesic latency routing, a live 60-minute packet-loss heatmap, Wi-Fi Auto-Connect rules, a real-time Battery Usage monitor, and an in-app Signed APK Build & Deploy guide.

---

## Table of Contents

1. [Full Feature Set & 8 Renamed VPN Skins](#1-full-feature-set--8-renamed-vpn-skins)
2. [Core Architecture & App Logic](#2-core-architecture--app-logic)
3. [Step-by-Step Settings Configuration (All 8 Tabs)](#3-step-by-step-settings-configuration-all-8-tabs)
4. [Complete VPS Setup Guide (Self-Hosted Linux Server)](#4-complete-vps-setup-guide-self-hosted-linux-server)
   - [4.1 Provision & Harden Your Linux VPS](#41-provision--harden-your-linux-vps)
   - [4.2 Enable TCP BBR & UFW Firewall](#42-enable-tcp-bbr--ufw-firewall)
   - [4.3 In-App 1-Click VPS Script Generator (`install-omnitunnel-vps.sh`)](#43-in-app-1-click-vps-script-generator-install-omnitunnel-vpssh)
   - [4.4 Manual Server Install: Xray-Core (VLESS + REALITY & VMess WS)](#44-manual-server-install-xray-core-vless--reality--vmess-ws)
   - [4.5 Manual Server Install: OpenSSH, Dropbear & Stunnel4 TLS](#45-manual-server-install-openssh-dropbear--stunnel4-tls)
   - [4.6 Manual Server Install: WireGuard, OpenVPN, IKEv2 & SoftEther](#46-manual-server-install-wireguard-openvpn-ikev2--softether)
5. [V2Ray / Xray & SSH Configuration Guide (Inside OmniTunnel Ultra)](#5-v2ray--xray--ssh-configuration-guide-inside-omnitunnel-ultra)
   - [5.1 Configure V2Ray / Xray (VLESS, VMess, Trojan)](#51-configure-v2ray--xray-vless-vmess-trojan)
   - [5.2 Import Xray Subscriptions & Remote JSON Panels](#52-import-xray-subscriptions--remote-json-panels)
   - [5.3 Configure SSH / Dropbear & Respite HTTP-Injector](#53-configure-ssh--dropbear--respite-http-injector)
   - [5.4 Connect Legitimate Third-Party & Free-Tier Accounts (VPN Gate & Managed Hosts)](#54-connect-legitimate-third-party--free-tier-accounts-vpn-gate--managed-hosts)
6. [Step-by-Step: Generate a Signed Release APK in the IDE](#6-step-by-step-generate-a-signed-release-apk-in-the-ide)
   - [6.1 Prerequisites & Release Metadata Check](#61-prerequisites--release-metadata-check)
   - [6.2 Create & Back Up a Release Keystore (`.jks`)](#62-create--back-up-a-release-keystore-jks)
   - [6.3 Use the Top-Level IDE `Build` Menu Wizard](#63-use-the-top-level-ide-build-menu-wizard)
   - [6.4 Environment-Based Release Signing (Matching `app/build.gradle.kts`)](#64-environment-based-release-signing-matching-appbuildgradlekts)
   - [6.5 Verify the APK Signature & Install on Your Smartphone](#65-verify-the-apk-signature--install-on-your-smartphone)
7. [Responsible Use Notice & Troubleshooting](#7-responsible-use-notice--troubleshooting)

---

## 1. Full Feature Set & 8 Renamed VPN Skins

Tap the top-left three-line menu icon (**≡**) at any time to switch between all **8 renamed skins** or open any workspace module:

| Skin Codename | Default / Style | Accent | Highlights |
| --- | --- | --- | --- |
| **Crimson Pulse** *(Default Launch Skin)* | Clean power dial | `#DA3940` | Minimalist 1-tap connect ring, active server pill, quick route stats |
| **Cobalt Injector** | Classic HTTP / SSH payload console | `#1565C0` | Payload, SNI/Proxy editor, modifier switches, live tunnel controls |
| **Midnight Deck** | Dark compact custom-tunnel deck | `#1E3A5F` | Fast SSH credential bar, custom payload & WebSocket quick switches |
| **Nebula Core** | Multi-hop geodesic world map | `#6D4AFF` | Interactive great-circle SLERP map, Secure Core 2-hop relay, Smart Connect |
| **Arctic Mesh** | Geodesic map + Meshnet hub | `#4687FF` | Specialty relays (Double VPN, Onion, Obfuscated, P2P) & Meshnet devices |
| **Aegis Armor** | Security-first radar & map | `#10B981` | Threat guard counters, geodesic hub map, Smart Connect button |
| **Neon Flux** | High-contrast cyber dial | `#00E5FF` | Rapid protocol & tweak switcher with live throughput telemetry |
| **Solar Apex** | Amber tactical panel | `#F5B041` | Compact tactical telemetry strip, quick server & tweak selector |

### Navigation Chrome & Workspace Screens
- **Compact Top App Bar (`Scaffold.topBar`):** Houses the left **≡** drawer trigger, active screen/skin title, a direct **1-tap Kill Switch control** (`KS OFF` / `KS ON` / `LOCKED` + dropdown trigger for the Kill Switch status sheet), a **Logs** pill jumping straight to **Log Tabs**, and the **Settings** icon.
- **Left Navigation Drawer (`ModalNavigationDrawer`):** Provides direct access to **Dashboard**, **Tunnel Health**, **Bandwidth Trends** (with **60-Minute Tunnel Heatmap**), **Battery Usage**, **Protocol & Payload** (7 protocol engines + Payload Generator), **Config Unlocker**, **SNI Finder**, **Own Server & VPS**, **Log Tabs**, **Servers & Smart Map**, **Accounts**, **Tools**, **Build & Deploy**, **Settings**, and all **8 VPN UI Skins** (plus Night/Light theme and Mobile 412dp frame toggles).

---

## 2. Core Architecture & App Logic

OmniTunnel Ultra follows **MVVM (`VpnViewModel` + `StateFlow<VpnAppState>`)** backed by **Jetpack DataStore** (JSON persistence via Moshi) and dedicated Android service engines:

1. **Protocol Optimizer (`ProtocolManager`):**
   - Switches cleanly between **WireGuard** (`UDP 51820`, `MTU 1420`, `KA 25s`), **OpenVPN** (`TCP 443`, `MTU 1380`, `KA 30s`), and **IKEv2 / MOBIKE** (`UDP 500/4500`, `MTU 1360`, `KA 45s`).
   - Performs a seamless **non-destructive live re-handshake** when switching protocols mid-session without tripping the Kill Switch.
   - Tracks manual **TUN MTU** overrides with a one-tap **RE-TUNE** action to restore protocol defaults.
2. **Real-Time Tunnel Health & 60-Minute Tunnel Heatmap (`ActiveIcmpProbeEngine` + `TunnelHeatmapEngine`):**
   - Runs real ICMP / TCP RTT probes against your active VPN endpoint (or `1.1.1.1`) on a dynamic cadence (`2s` normal / `10s` eco).
   - Feeds every live probe into both the rolling 30-sample **Tunnel Health** latency/jitter graph and the **12 × 5 (60-minute) native Compose Canvas Tunnel Heatmap** inside **Bandwidth Trends** (and **Log Tabs → Usage Trends**), color-coding packet loss from Emerald (`0%`) to Crimson (`>15%`) with tap, drag-scrub, and hover cell inspection.
3. **Wi-Fi & Public Network Auto-Connect Rules (`WifiAutoConnectMonitor`):**
   - Uses zero-permission `ConnectivityManager.NetworkCallback` to detect Wi-Fi joins, captive portals, and unvalidated/untrusted public networks.
   - Supports opt-in foreground Location permission (never background location) for live Android 10+ SSID matching (exact names or `*` wildcards such as `Airport_Free*`).
   - Evaluates custom SSID rules first, then falls back to the **Untrusted / Public Wi-Fi** rule, connecting via **Smart Connect** or a rule-specific server with per-session debouncing so manual disconnects are respected.
4. **Battery Usage Monitor & Advisory Drain Engine (`BatteryUsageMonitor` + `TunnelThrottleService`):**
   - `BatteryUsageMonitor` reads live Android `BatteryManager` electrical metrics (`CURRENT_NOW`, `CURRENT_AVERAGE`, `VOLTAGE`, `TEMPERATURE`, `CAPACITY`, `isCharging`) with zero extra permissions, attributes estimated milliwatt (`mW`) and session `mWh` draw across Tunnel Encryption, Active Health Probes, KeepAlive/Watchdog, and Telemetry UI, and shows **strictly advisory-only** polling-rate suggestions when high drain is detected (never changing throttle settings automatically).
   - `TunnelThrottleService` independently monitors `BatteryManager` and `PowerManager.isPowerSaveMode`, scaling background keepalives (`3×` up to `180s`) and relaxing probe intervals (`2s → 10s`) whenever battery drops to or below your threshold slider (`10%–50%`), Android Battery Saver enables, or you toggle **Force Eco-Throttle Now**.
5. **Network-Level Kill Switch (`KillSwitchVpnService` + `KillSwitchBus`):**
   - Requests Android `VpnService.prepare()` consent once; if an active tunnel unexpectedly drops, binds a blackhole TUN interface (`0.0.0.0/0` & `::/0`) so unencrypted packets cannot leak until recovery or manual unlock.
6. **Auto-Reconnect Watchdog (`TunnelWatchdogService`):**
   - Foreground `dataSync` service monitoring Wi-Fi ↔ cellular handovers and dropouts with exponential backoff (`1s–5s` base, capped at `30s`) and live notification actions (**Reconnect** / **Stop**).
7. **Automated Smart Connect & Geodesic Map (`GeodesicMathEngine`):**
   - Resolves your approximate region via system timezone or live IP (zero GPS permission, with manual city override), renders great-circle SLERP arcs, and probes the **3 closest regional hubs** in parallel to auto-connect to the lowest-RTT node.

---

## 3. Step-by-Step Settings Configuration (All 8 Tabs)

Open **Settings** from the top bar gear icon or the left **≡** drawer:

1. **Tab 1 — UI & Skins:** Pick any of the 8 skins, toggle **Night / Dark Mode**, enable **Mobile Frame Mode (412dp)**, toggle the live notification speed bar, and choose from 5 animated backgrounds (*Cyber Grid*, *World Map*, *Topographic*, *Glassmorphism*, *Tactical Hex*).
2. **Tab 2 — Profiles:** Save Skin + Server + Protocol + SNI + DNS + Kill Switch combinations as 1-tap workspace profiles.
3. **Tab 3 — Tunnel:**
   - **Protocol Optimizer:** Select WireGuard, OpenVPN (TCP 443), or IKEv2 (MOBIKE).
   - **Battery-Saving Tunnel Throttle:** Enable auto-throttle, set the `10%–50%` threshold slider, optionally **Force Eco-Throttle Now**, or tap **Open Battery Usage Monitor** for live `mW` telemetry and advisory tips.
   - **Kill Switch:** Arm blackhole TUN protection, grant Android VPN consent, or open Android's system *Always-on VPN* settings.
   - **Auto-Connect Rules:** Toggle the Wi-Fi engine, choose **Untrusted / Public Wi-Fi** target (Smart Connect or specific server), grant opt-in foreground SSID access, add wildcard SSID rules (`Cafe_WiFi*`), and run **Test Trigger** to verify behavior.
   - **Auto-Reconnect Watchdog & Buffers:** Tune max retries, exponential backoff curve, TUN MTU (`1280–1500`), KeepAlive (`15–60s`), Send/Recv buffers, BadVPN UDPGW port (`7300`), WakeLock, and TCP Fast Open.
4. **Tab 4 — Anti-DPI:** Configure TLS ClientHello fragmentation (`10-50` bytes, `10-20ms` interval), TLS padding, mixed SNI casing, HTTP status patch line, and uTLS browser fingerprint (`chrome_124`, `firefox_125`, `safari_17`).
5. **Tab 5 — DNS & GeoIP:** Set primary/secondary IPv4 DNS (`1.1.1.1`, `8.8.8.8`), IPv6 DNS, DNS-over-HTTPS (DoH) URL, LAN bypass, and custom GeoIP/Domain routing rules (`DIRECT`, `PROXY`, `BLOCK`).
6. **Tab 6 — Security:** Toggle System Kill Switch, DNS Leak Protection, WebRTC IP Leak Lock, Auto-Connect on Untrusted Wi-Fi, and NetShield threat filtering (*Off*, *Malware Only*, *Malware, Ads & Trackers*).
7. **Tab 7 — Split Apps:** Choose *All Apps*, *Tunnel Only Selected*, *Bypass Selected*, or *Blocked P2P*, and manage per-app routing.
8. **Tab 8 — Backup:** Enable LAN Hotshare proxy (`0.0.0.0:8080`), export/import full workspace `.json` backups via Android Storage Access Framework (SAF) or clipboard, jump to **Signed APK Build & Deploy Guide**, or Factory Reset.

---

## 4. Complete VPS Setup Guide (Self-Hosted Linux Server)

Hosting your own Linux VPS gives you dedicated bandwidth, private IP reputation, full key ownership, and zero shared-tenant throttling.

### 4.1 Provision & Harden Your Linux VPS
1. Provision a clean **Ubuntu 24.04 LTS**, **Ubuntu 22.04 LTS**, or **Debian 12** instance (`1 vCPU`, `1 GB RAM`, `1+ TB/mo` bandwidth) from a reputable provider such as **Oracle Cloud (Always-Free ARM/AMD tier)**, **Hetzner**, **DigitalOcean**, **Vultr**, **Linode (Akamai)**, or **AWS Lightsail**.
2. *(Optional but recommended for TLS / WebSocket / SoftEther / 3x-ui)* Point a domain `A` record (e.g., `vpn.yourdomain.com`) to your VPS public IPv4 address.
3. Connect over SSH and update the system:
   ```bash
   ssh root@YOUR_VPS_IP
   apt update && apt upgrade -y
   apt install -y curl wget unzip socat jq ufw ca-certificates
   ```
4. Harden SSH login by adding your public SSH key (`~/.ssh/authorized_keys`), keeping `PermitRootLogin prohibit-password`, and creating a non-root admin user if desired.

### 4.2 Enable TCP BBR & UFW Firewall
Enable Linux kernel **TCP BBR** congestion control for significantly lower latency and steadier throughput on mobile networks:
```bash
cat <<'EOF' >> /etc/sysctl.conf
net.core.default_qdisc=fq
net.ipv4.tcp_congestion_control=bbr
net.ipv4.ip_forward=1
net.ipv6.conf.all.forwarding=1
EOF
sysctl -p
sysctl net.ipv4.tcp_congestion_control   # Should print: bbr
```

Open only the ports for the protocols you actually deploy (always allow SSH before enabling `ufw` so you do not lock yourself out):
```bash
ufw allow 22/tcp        # OpenSSH management
ufw allow 443/tcp       # Xray VLESS/REALITY, OpenVPN TCP, Stunnel4, or SoftEther HTTPS
ufw allow 51820/udp     # WireGuard (if using WireGuard)
ufw allow 500,4500/udp  # IKEv2 / IPsec (if using strongSwan)
ufw enable
ufw status numbered
```
> **Cloud Firewall Reminder:** If you use **Oracle Cloud**, **AWS**, or **GCP**, also allow those same TCP/UDP ingress ports in the cloud provider's web **Security List / Security Group** firewall.

### 4.3 In-App 1-Click VPS Script Generator (`install-omnitunnel-vps.sh`)
OmniTunnel Ultra includes a built-in script builder so you don't have to assemble multi-protocol server scripts manually:
1. Open **≡ Menu → Own Server & VPS → VPS Script** tab.
2. Select your target OS (**Ubuntu 24.04 LTS**, **Ubuntu 22.04 LTS**, or **Debian 12**).
3. Enter your **VPS Domain / Public IP**, **Let's Encrypt Email**, and desired ports (**SSH/TLS**, **Xray TLS**, **SE RPC**, **Hy2 UDP**, **DNSTT Nameserver Domain**).
4. Check only the stack modules you want to deploy (up to 9 modules):
   - *Xray-Core (VLESS XTLS-Vision + REALITY + VMess WS)*
   - *OpenSSH + Dropbear + Stunnel4 + WebSocket Proxy*
   - *SoftEther VPN Server (SSL-VPN + WireGuard + JSON-RPC)*
   - *OpenVPN Multi-User Server (TCP/UDP AES-256-GCM)*
   - *Shadowsocks-2022 (AEAD-Blake3)*
   - *Hysteria 2 (QUIC + Salamander Obfuscation)*
   - *DNSTT SlowDNS Server (UDP/53)*
   - *3x-ui Web Admin Panel*
   - *TCP BBR Congestion Control & UFW Firewall Rules*
5. Tap **Save .sh** (or **Copy Script** / **Share**) to export `install-omnitunnel-vps.sh`, upload it to your VPS, review it, and run:
   ```bash
   chmod +x install-omnitunnel-vps.sh
   sudo ./install-omnitunnel-vps.sh
   ```
6. Back inside the app, tap **Import Matching Client Config & VPS Node** to automatically register your VPS server and pre-fill matching client credentials.

### 4.4 Manual Server Install: Xray-Core (VLESS + REALITY & VMess WS)

#### Option 1 — VLESS + XTLS-Vision + REALITY on TCP 443 (Recommended: No Domain Needed)
1. Install official `XTLS/Xray-core`:
   ```bash
   bash -c "$(curl -L https://github.com/XTLS/Xray-install/raw/main/install-release.sh)" @ install
   ```
2. Generate a UUID, X25519 key pair, and random 8-byte Short ID:
   ```bash
   xray uuid
   xray x25519
   openssl rand -hex 8
   ```
   Save the printed **UUID**, **Private key** (stays on server), **Public key** (`pbk` for client), and **Short ID** (`sid`).
3. Create `/usr/local/etc/xray/config.json`:
   ```json
   {
     "log": { "loglevel": "warning" },
     "inbounds": [
       {
         "listen": "0.0.0.0",
         "port": 443,
         "protocol": "vless",
         "settings": {
           "clients": [
             {
               "id": "PASTE_YOUR_UUID_HERE",
               "flow": "xtls-rprx-vision"
             }
           ],
           "decryption": "none"
         },
         "streamSettings": {
           "network": "tcp",
           "security": "reality",
           "realitySettings": {
             "show": false,
             "dest": "www.microsoft.com:443",
             "xver": 0,
             "serverNames": ["www.microsoft.com"],
             "privateKey": "PASTE_SERVER_PRIVATE_KEY_HERE",
             "shortIds": ["PASTE_SHORT_ID_HERE"]
           }
         },
         "sniffing": {
           "enabled": true,
           "destOverride": ["http", "tls", "quic"]
         }
       }
     ],
     "outbounds": [
       { "protocol": "freedom", "tag": "direct" },
       { "protocol": "blackhole", "tag": "block" }
     ]
   }
   ```
4. Validate and start Xray:
   ```bash
   xray run -test -config /usr/local/etc/xray/config.json
   systemctl enable --now xray
   systemctl status xray
   ```
5. Assemble your client share URI (paste into **Protocol & Payload → V2Ray / Xray**):
   ```text
   vless://YOUR_UUID@YOUR_VPS_IP:443?encryption=none&flow=xtls-rprx-vision&security=reality&sni=www.microsoft.com&fp=chrome&pbk=YOUR_PUBLIC_KEY&sid=YOUR_SHORT_ID&type=tcp#MyVPS-Reality
   ```

#### Option 2 — VMess / VLESS + WebSocket + TLS (Domain + Reverse Proxy / CDN Friendly)
If you own a domain (`vpn.yourdomain.com`) with a Let's Encrypt certificate (via Certbot or Nginx/Caddy reverse proxy):
- Run Xray listening locally on `127.0.0.1:10000` with `"network": "ws"` and `"wsSettings": { "path": "/v2ray" }`.
- Terminate HTTPS TLS 1.3 on port `443` in Nginx/Caddy and proxy `/v2ray` to `http://127.0.0.1:10000` with WebSocket upgrade headers (`Upgrade: $http_upgrade`, `Connection: "upgrade"`).
- In OmniTunnel Ultra, select **Network Transport = `ws`**, **WS / XHTTP Path = `/v2ray`**, **Host Header = `vpn.yourdomain.com`**, **TLS Mode = `tls`**, and **SNI = `vpn.yourdomain.com`**.

### 4.5 Manual Server Install: OpenSSH, Dropbear & Stunnel4 TLS
1. Create a restricted **non-shell tunneling user** (can forward tunnels but cannot open an interactive Linux shell):
   ```bash
   adduser --disabled-password --gecos "" --shell /usr/sbin/nologin tunneluser
   passwd tunneluser
   ```
2. Verify TCP forwarding in `/etc/ssh/sshd_config`:
   ```text
   AllowTcpForwarding yes
   GatewayPorts no
   PermitTunnel yes
   ClientAliveInterval 30
   ClientAliveCountMax 3
   ```
   Reload SSH: `systemctl reload ssh`.
3. *(Optional)* Install **Dropbear** on port `143` or `2222` as a lightweight SSH daemon:
   ```bash
   apt install -y dropbear
   # Edit /etc/default/dropbear to set DROPBEAR_PORT=2222 and NO_START=0
   systemctl enable --now dropbear
   ```
4. *(Optional)* Wrap SSH inside TLS on port **443** using **Stunnel4** (so SSH traffic appears as standard HTTPS):
   ```bash
   apt install -y stunnel4
   openssl req -new -x509 -days 3650 -nodes \
     -out /etc/stunnel/stunnel.pem -keyout /etc/stunnel/stunnel.pem \
     -subj "/CN=vpn.yourdomain.com"
   chmod 600 /etc/stunnel/stunnel.pem

   cat <<'EOF' > /etc/stunnel/stunnel.conf
   pid = /run/stunnel4/stunnel.pid
   cert = /etc/stunnel/stunnel.pem

   [ssh-tls]
   accept = 443
   connect = 127.0.0.1:22
   EOF
   systemctl enable --now stunnel4
   ```
5. *(Optional)* For UDP traffic (DNS/VoIP/gaming) over SSH tunnels, deploy **BadVPN UDPGW** listening on `127.0.0.1:7300` and match **UDPGW Port = `7300`** in OmniTunnel Ultra.

### 4.6 Manual Server Install: WireGuard, OpenVPN, IKEv2 & SoftEther
- **WireGuard (Fastest & Most Battery-Efficient):**
  ```bash
  apt install -y wireguard qrencode
  wg genkey | tee /etc/wireguard/server_private.key | wg pubkey > /etc/wireguard/server_public.key
  chmod 600 /etc/wireguard/server_private.key
  # Configure /etc/wireguard/wg0.conf on UDP 51820 with Address 10.66.66.1/24 & NAT PostUp/PostDown
  systemctl enable --now wg-quick@wg0
  ```
  Import your client `.conf` in **Protocol & Payload → OVPN / WG / UDP** (or **Config Unlocker**).
- **OpenVPN on TCP 443 (Firewall-Resilient):** Deploy OpenVPN with `AES-256-GCM` and `tls-crypt-v2` on TCP `443` (using Easy-RSA or after auditing `angristan/openvpn-install`), download the `.ovpn` profile, import into **Config Unlocker**, and choose **OpenVPN** in **Settings → 3. Tunnel → Protocol Optimizer**.
- **IKEv2 / IPsec (`strongSwan` with MOBIKE):**
  ```bash
  apt install -y strongswan strongswan-pki libcharon-extra-plugins
  ```
  Generate CA/server certs with `pki`, configure `/etc/swanctl/conf.d/ikev2.conf` with `mobike = yes`, allow UDP `500,4500`, and select **IKEv2** in **Protocol Optimizer**.
- **SoftEther SSL-VPN + JSON-RPC:** Install SoftEther VPN Server, enable TCP `443` and RPC port `5555`, create a Virtual Hub + user, and manage hubs/users/sessions live inside **≡ Menu → Own Server & VPS → SoftEther RPC** (supports `GetServerInfo`, `EnumHub`, `CreateHub`, `EnumUser`, `CreateUser`, `EnumSession`, `DisconnectSession`, `EnableSecureNAT`, and `SetDDnsClient`).

---

## 5. V2Ray / Xray & SSH Configuration Guide (Inside OmniTunnel Ultra)

### 5.1 Configure V2Ray / Xray (VLESS, VMess, Trojan)
Open **≡ Menu → Protocol & Payload → Protocol Studio → V2Ray / Xray**:

#### Fast Method — 1-Tap Share URI Import
1. Paste any `vless://`, `vmess://`, or `trojan://` URI into the **Share URI** field at the top of the card.
2. Tap **Parse** — OmniTunnel Ultra automatically populates Sub-Protocol, Address/Host, Port, UUID/Password, Flow, Network Transport, WS/gRPC paths, TLS/REALITY mode, SNI, uTLS fingerprint, `pbk`, `sid`, and `SpiderX`.
3. Tap **Activate VLESS** (or VMess/Trojan) to bind the engine to your active session.

#### Manual Configuration Reference
| Field | Recommended Value (VLESS + REALITY) | Recommended Value (VMess / VLESS + WS + TLS) |
| --- | --- | --- |
| **Sub-Protocol** | `VLESS` | `VMess` or `VLESS` |
| **Address / Host** | `YOUR_VPS_IP` | `vpn.yourdomain.com` |
| **Port** | `443` | `443` |
| **UUID / Password** | Server UUID (or tap refresh icon to generate UUID v4) | Server UUID (or Trojan Password) |
| **Security / Encryption** | `none` *(VLESS uses TLS/REALITY encryption)* | `auto` (VMess) / `none` (VLESS) |
| **XTLS Flow** | `xtls-rprx-vision` | `none` |
| **Network Transport** | `raw/tcp` | `ws` *(or `grpc`, `httpupgrade`, `xhttp`, `mkcp`)* |
| **WS / XHTTP Path & Host** | *(hidden for `raw/tcp`)* | Path `/v2ray`, Host `vpn.yourdomain.com` |
| **TLS / REALITY Mode** | `reality` | `tls` |
| **SNI / Server Name** | Must match server `serverNames` (e.g. `www.microsoft.com`) | `vpn.yourdomain.com` |
| **uTLS Fingerprint** | `chrome` *(or `firefox`, `safari`, `ios`, `android`, `randomized`)* | `chrome` |
| **ALPN** | `h2,http/1.1` | `h2,http/1.1` |
| **REALITY `pbk` / `sid`** | Paste server X25519 **Public Key** & **Short ID** | *(only used when Mode = `reality`)* |
| **Allow Insecure TLS** | `OFF` *(enable only for local self-signed testing)* | `OFF` |

#### Advanced Tuning & Export
- **Mux Multiplexing:** Enable only for non-XTLS transports (`ws` / `grpc`) to multiplex `1–32` streams. Keep Mux **OFF** when using `xtls-rprx-vision`.
- **TLS ClientHello Fragmentation:** Enable on restrictive networks to split TLS handshake packets (customize **Packets**, **Length**, and **Interval**).
- **Live Share URI & `config.json` Export:** Copy the auto-generated Share URI at the bottom of the panel, or tap **Export config.json** to copy a full Xray-Core JSON config or save it directly to **Config Unlocker / Vault**.

### 5.2 Import Xray Subscriptions & Remote JSON Panels
- **Subscription Sync (`Own Server & VPS → Xray Sub`):**
  1. Enter your provider or 3x-ui **Remote Subscription URL** (plus optional **Bearer API Token**).
  2. Choose an **Auto-Sync Interval** (`Manual`, `6h`, or `24h`), or paste raw Base64 / multi-line URIs (`vless://`, `vmess://`, `trojan://`, `ss://`, `hy2://`).
  3. Tap **Sync / Decode** to import all nodes directly into **Servers & Smart Map** and **Accounts**.
- **Remote JSON Panel (`Own Server & VPS → Remote JSON`):**
  - Host `appdetails.json` and `filedetails.json` (ICS-OpenVPN standard) on your HTTPS server, enter both URLs, and tap **Sync From Server** to push updated server lists, `.ovpn` profiles, and app metadata.

### 5.3 Configure SSH / Dropbear & Respite HTTP-Injector
Open **≡ Menu → Protocol & Payload → Protocol Studio → SSH / Respite** (or use the quick-access **Cobalt Injector** / **Midnight Deck** skins):

1. **SSH & Dropbear Credentials:**
   - Enter **SSH Host / IP** and select the port (`22`, `80`, `443`, or `2222`) + optional **Dropbear Port**.
   - Enter your **Username** and either your **Password** or toggle **Authenticate with SSH Private Key (PEM)** and paste your OpenSSH private key (`-----BEGIN OPENSSH PRIVATE KEY-----`).
2. **Choose a Tunnel Connection Mode:**
   - **Direct (No Proxy):** Plain SSH directly to port `22` / `2222`.
   - **HTTP Proxy:** Connects via an upstream HTTP CONNECT proxy (`Remote Proxy IP:Port` + optional `Proxy Auth User:Pass`).
   - **TLS / SSL (Stunnel):** Connects through Stunnel4 on port `443` with your **SNI / Server Name** (`vpn.yourdomain.com`).
   - **TLS / SSL Proxy** or **SSL + Custom Payload:** Combines TLS SNI with custom HTTP headers authored in the **Payload Generator** tab.
   - **SSH WebSocket (WS / WSS):** Upgrades an HTTP/HTTPS WebSocket handshake into an SSH tunnel over ports `80` or `443`.
3. **Optional Respite & Performance Controls:**
   - **Auto-Replace HTTP Response Status:** Rewrite proxy status responses to `HTTP/1.1 200 Connection Established` or `HTTP/1.1 101 Switching Protocols` when working with strict corporate proxies.
   - **Data Compression (`zlib`):** Helpful on slow links; keep off on fast links to save CPU and battery.
   - **Keep-Alive (`5–300s`) & UDPGW Port (`7300`):** Keep TCP sessions alive across NAT timeouts and forward UDP packets through BadVPN UDPGW.
4. **Verify Before Connecting:**
   - Tap **Simulate CONNECT** to inspect the exact HTTP/TLS handshake transcript before going live.
   - Tap **Activate SSH** to load the credentials (`host:port@user:pass`), SNI, and proxy into the active tunnel, then return to **Dashboard** and tap **Connect**.

### 5.4 Connect Legitimate Third-Party & Free-Tier Accounts (VPN Gate & Managed Hosts)
If you prefer not to manage your own Linux VPS:
- **Free Community Academic Relays (VPN Gate):**
  1. Open **≡ Menu → Servers & Smart Map** and filter by **VPN Gate**.
  2. Pick a low-ping community SoftEther / OpenVPN relay (operated by academic volunteers via the University of Tsukuba VPN Gate project) or tap **Smart Connect**.
  3. Tap **Connect** and confirm your route in **Tunnel Health** and **SNI Finder → IP Privacy**.
- **Authorized Third-Party SSH / V2Ray / WireGuard Providers:**
  1. Register with a reputable commercial VPN or managed SSH/V2Ray/WireGuard host (or deploy on an Always-Free cloud VPS you control).
  2. Import credentials via **Protocol & Payload** (1-tap URI paste), **≡ Menu → Accounts** (with expiry & data-quota tracking), or **Servers & Smart Map → + Custom**.
  3. Verify latency, jitter, packet loss, and throughput in **Tunnel Health**, **Bandwidth Trends** (60-minute Tunnel Heatmap), and **Log Tabs → Speed Test**.

---

## 6. Step-by-Step: Generate a Signed Release APK in the IDE

An interactive checklist version of this workflow is also built directly into the app at **≡ Menu → Build & Deploy** (and **Settings → 8. Backup → Open Signed APK Build & Deploy Guide**).

### 6.1 Prerequisites & Release Metadata Check
1. Open the project in **Android Studio** (or IntelliJ IDEA with the Android plugin) and wait for Gradle Sync to finish cleanly.
2. Open `app/build.gradle.kts` and verify:
   - `namespace = "com.example"` *(leave unchanged so generated `R` resources and Kotlin imports stay intact)*.
   - `applicationId = "com.aistudio.omnitunnel.kxvqrz"` *(unique app identifier on device & Play Store)*.
   - Increment `versionCode` (integer) and `versionName` (e.g., `"1.1"`) for each new release.
3. Run **Build → Make Project** from the top menu bar and confirm zero Kotlin/Gradle errors.

### 6.2 Create & Back Up a Release Keystore (`.jks`)
You can generate your private signing keystore either inside the IDE wizard (Step 6.3) or from a terminal using Java `keytool`:
```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA -keysize 2048 \
  -validity 10000
```
- Enter a strong **Keystore Password**, **Key Password**, and your Distinguished Name (Name / Org / Country).
- **Security Warning:** Move `my-upload-key.jks` to a private encrypted directory outside your Git repo and back up the file + passwords in a password manager. **Never commit `.jks` or `.keystore` files to GitHub.** If you lose your release keystore, Android will refuse to install future updates over your existing app without uninstalling first.

### 6.3 Use the Top-Level IDE `Build` Menu Wizard
1. In the top-level IDE menu bar, click **Build → Generate Signed App Bundle / APK…**.
2. Choose your package format and click **Next**:
   - Select **APK** to generate a standalone `.apk` you can install directly on any Android smartphone.
   - Select **Android App Bundle** (`.aab`) if publishing to the Google Play Console.
3. Under **Module**, ensure `app` is selected.
4. Under **Key store path**:
   - Click **Choose existing…** and select your `.jks` file (e.g., `my-upload-key.jks`), **OR**
   - Click **Create new…** to generate a brand-new `.jks` keystore directly inside the wizard.
5. Fill in:
   - **Key store password**
   - **Key alias** (e.g., `upload`)
   - **Key password**
   - *(Optional)* Leave **Remember passwords** unchecked on shared machines, then click **Next**.
6. Under **Build Variants**, select **`release`**.
7. Under **Signature Versions** (when building APK), ensure **V2 (Full APK Signature)** is checked (also check **V1 (Jar Signature)** only if targeting legacy Android 6.0 / API 23 devices).
8. Click **Create** (or **Finish**).
9. Once Gradle finishes, click **locate** in the bottom-right *"Generate Signed APK"* notification balloon to open the output folder containing `app-release.apk` (typically `app/release/app-release.apk`).

### 6.4 Environment-Based Release Signing (Matching `app/build.gradle.kts`)
This repository already includes a secure, environment-driven `signingConfigs.release` block inside `app/build.gradle.kts` (do **not** hardcode passwords into Gradle files or remove the pre-configured `signingConfigs`):
- `KEYSTORE_PATH` — absolute path to your `.jks` file (defaults to `${rootDir}/my-upload-key.jks`)
- `STORE_PASSWORD` — keystore password
- `keyAlias` — `"upload"`
- `KEY_PASSWORD` — key password

To build a signed release APK from a local terminal or CI pipeline (e.g., GitHub Actions Secrets):
```bash
export KEYSTORE_PATH="/secure/path/my-upload-key.jks"
export STORE_PASSWORD="YOUR_STORE_PASSWORD"
export KEY_PASSWORD="YOUR_KEY_PASSWORD"

gradle :app:assembleRelease
```
The signed APK will be written to `app/build/outputs/apk/release/app-release.apk`.

For routine debug builds and JVM tests:
```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

### 6.5 Verify the APK Signature & Install on Your Smartphone
1. **Verify V2/V3 Signature Integrity** using Android SDK `apksigner`:
   ```bash
   apksigner verify --verbose --print-certs \
     app/build/outputs/apk/release/app-release.apk
   ```
   Confirm the output reports `Verifies` and shows your certificate DN and SHA-256 fingerprint.
2. **Transfer to Your Android Smartphone:**
   - Copy `app-release.apk` (or `app-debug.apk`) to your phone via **USB File Transfer**, **Google Drive**, or **Quick Share**.
3. **Install on Device:**
   - Open your smartphone's **Files** app → **Downloads** → tap `app-release.apk`.
   - If Android displays a security prompt, tap **Settings** → toggle on **Allow from this source** (*Install unknown apps*), navigate back, and tap **Install**.
   - Launch **OmniTunnel Ultra** from your home screen.

---

## 7. Responsible Use Notice & Troubleshooting

### Responsible Use Notice
OmniTunnel Ultra is designed exclusively for **legitimate online privacy, encrypted remote access, self-hosted VPS administration, and network telemetry diagnostics**. Always operate this software in compliance with local laws, organizational network policies, and your internet service provider's terms of service. This project does **not** provide, endorse, or include instructions for carrier billing bypasses, unpaid mobile data workarounds, or captive-portal payment circumvention.

### Troubleshooting
- **Kill Switch prompts for VPN permission:** Android requires a one-time `VpnService.prepare()` confirmation before any app can bind a blackhole TUN lock. Approve the system prompt to arm Kill Switch.
- **Wi-Fi Auto-Connect shows "Grant SSID Access":** Android 10+ requires foreground Location permission to read live Wi-Fi SSID names. Tap **Grant SSID** in **Settings → 3. Tunnel → Auto-Connect Rules** (untrusted/captive public Wi-Fi detection still works without Location permission).
- **High VPN battery drain alert:** Open **≡ Menu → Battery Usage** to inspect live milliwatt (`mW`) draw and advisory polling tips, then optionally enable **Battery-Saving Tunnel Throttle** or switch to **WireGuard** in **Settings → 3. Tunnel**.
- **Notifications not showing on Android 13+:** Grant `POST_NOTIFICATIONS` when prompted so the Auto-Reconnect Watchdog and Kill Switch status alerts remain visible.
- **`INSTALL_FAILED_UPDATE_INCOMPATIBLE` when installing APK:** An older build signed with a different keystore (e.g., `debug.keystore` vs your release `.jks`) is already installed. Uninstall the previous debug build first, then install your signed release APK.
