# OmniTunnel Ultra — Android Multi-Protocol VPN & Tunneling Client

**OmniTunnel Ultra** is a native Android (Kotlin + Jetpack Compose + Material 3) multi-protocol VPN, custom tunnel workspace, and self-hosted server management client featuring **8 switchable VPN UI skins**, automated regional latency routing, real-time telemetry charts, network-level Kill Switch protection, and battery-aware background throttling.

---

## Key Features

- **8 Renamed Switchable VPN UI Skins (Default: Crimson Pulse):** Launches directly into **Crimson Pulse** with one-tap switching in the left three-line menu (`≡`) between *Crimson Pulse*, *Cobalt Injector*, *Midnight Deck*, *Nebula Core*, *Arctic Mesh*, *Aegis Armor*, *Neon Flux*, and *Solar Apex*.
- **Protocol Optimizer (`ProtocolManager`):** Dedicated protocol switching engine in **Settings → Tunnel** toggling between **WireGuard**, **OpenVPN**, and **IKEv2 (MOBIKE)** with immediate auto-tuning of MTU, port, and keepalive, seamless live re-handshaking on active connections (without disconnecting or tripping the Kill Switch), and support for manual MTU overrides with one-tap **Re-Tune**.
- **Battery-Saving Tunnel Throttle (`TunnelThrottleService`):** Lifecycle-bound Android `BatteryManager` + `PowerManager` power controller exposing reactive `StateFlow` streams—including `manualThresholdPercent` bound directly to the `10%–50%` threshold slider—that automatically engages on low battery or Android Battery Saver (plus manual Force Eco-Mode) to scale background handshakes (`3×` up to `180s`) and ICMP probes (`2s → 10s`) without dropping the VPN.
- **Automated Smart Connect & Geodesic Latency World Map:** Privacy-first origin detection (Timezone / Live IP with manual city override, zero location permissions), true great-circle SLERP geodesic arcs color-coded by RTT tier, hover/tap-and-scrub live ping tooltips, and parallel 3-closest regional hub auto-selection.
- **Network-Level Kill Switch (`VpnService` Blackhole TUN):** Routes `0.0.0.0/0` and `::/0` into an Android blackhole TUN if an active tunnel unexpectedly drops during reconnection, paired with an always-visible header shield pill (`KS OFF` / `KS ARMED` / `KS LOCKED`), quick-toggle bottom sheet, crimson dashboard lock banner, and system Always-On VPN shortcut.
- **Service-Based Auto-Reconnect & Network Watchdog:** Foreground service (`dataSync`) listening to `ConnectivityManager.NetworkCallback` for Wi-Fi ↔ cellular handoffs and exponential-backoff recovery.
- **Dedicated Tunnel Health & Bandwidth Trends Screens:** Open **Tunnel Health** (active ICMP/TCP RTT chart, jitter, packet loss, Eco-Throttle badge) or **Bandwidth Trends** (Daily 24h & Weekly 7d interactive Area/Bar charts) cleanly from the left three-line menu (`≡`).
- **Log Tabs Workspace:** Consolidated **Log Tabs** screen (**Live Logs**, **Speed Test**, and **Usage Trends**) accessible directly from the compact top header and the left navigation drawer.
- **Multi-Protocol Studio & Config Vault:** Manage SSH, V2Ray/Xray (VLESS, VMess, Trojan), Shadowsocks (AEAD-2022), Hysteria 2, SoftEther SSL-VPN, SlowDNS (DNSTT), OpenVPN, WireGuard, and IKEv2 profiles, URI parsers, and JSON workspace backups.

---

## How to Use OmniTunnel Ultra

1. **Navigate from the Left Three-Line Menu (`≡`):** App launches cleanly into **Crimson Pulse**. Tap the top-left three-line menu icon (`≡`) anytime to switch between all **8 renamed UI skins** or open **Dashboard**, **Tunnel Health**, **Bandwidth Trends**, **Protocol & Payload**, **Config Unlocker**, **SNI Finder**, **Own Server & VPS**, **Log Tabs**, **Servers & Smart Map**, **Accounts**, and **Settings**.
2. **Select or Auto-Pick the Fastest Server:**
   - Open **Servers & Smart Map** from the left menu (or tap the **Smart** pill on the *Nebula Core*, *Arctic Mesh*, or *Aegis Armor* map).
   - Tap **Smart Connect (Auto-Ping 3 Closest Hubs)** to measure live latency across your 3 nearest regional hubs and connect automatically to the fastest one.
   - Hover, tap, or scrub across any server pin or geodesic arc to view live ping, distance, and server load, or tap **Origin** to manually override your map origin city.
3. **Optimize Protocol for Restricted Networks (`ProtocolManager`):**
   - Open **Settings → Tunnel** and select **WireGuard**, **OpenVPN**, or **IKEv2** from the **Protocol Optimizer** dropdown:
     - **WireGuard (`UDP 51820`, `MTU 1420`, `KA 25s`):** Best overall throughput and lowest battery draw on standard networks.
     - **OpenVPN (`TCP 443`, `MTU 1380`, `KA 30s`):** Best compatibility on strict corporate, school, or hotel firewalls that only permit standard HTTPS port `443`.
     - **IKEv2 (`UDP 500/4500`, `MTU 1360`, `KA 45s`):** Best seamless MOBIKE roaming stability across Wi-Fi and 4G/5G handoffs.
   - If a tunnel is already connected, `ProtocolManager` runs a non-destructive **live re-handshake** so your session stays connected without triggering the Kill Switch. You can also fine-tune the **Custom TUN MTU** slider manually and tap **RE-TUNE** anytime to snap back to optimal defaults.
4. **Enable Kill Switch Protection:**
   - Tap the always-visible **KS** shield pill in the compact top header (or open **Settings → Tunnel**), enable **Block All Traffic on Tunnel Drop**, and accept the Android VPN consent dialog.
   - For OS-level lock enforcement even when the app is closed, tap **System VPN** to enable Android's built-in *Always-on VPN* and *Block connections without VPN*.
5. **Save Battery with `TunnelThrottleService`:**
   - In **Settings → Tunnel**, keep **Auto-Throttle on Low Battery / Power Saver** enabled and drag the **Low-Battery Trigger Threshold** slider (`10%–50%`), backed directly by `TunnelThrottleService.manualThresholdPercent` (`StateFlow<Int>`).
   - When `BatteryManager` reports a battery level at or below your threshold (while unplugged), when Android Battery Saver is active, or when you toggle **Force Eco-Throttle Now**, background keepalives scale `3×` and active ICMP probes relax (`2s → 10s`) while your VPN stays connected.
6. **Track Speed, Health & Consumption Patterns:**
   - Open **Tunnel Health** from the left menu (`≡`) for real-time active ICMP/TCP RTT latency, jitter, packet loss, and the `ECO` badge when Tunnel Throttle is engaged.
   - Open **Bandwidth Trends** from the left menu (`≡`) or tap **Logs** in the compact header to open **Log Tabs** (**Live Logs**, **Speed Test**, and **Usage Trends**).

---

## How to Create Your Own Legitimate Self-Hosted VPN / Tunnel Server (VPS)

Hosting your own private VPS gives you dedicated bandwidth, full privacy control, and zero shared-IP congestion.

### 1. Provision a Cloud VPS
Rent a small Linux VPS (Ubuntu 22.04 / 24.04 LTS or Debian 12, 1 vCPU / 1 GB RAM is sufficient) from a reputable provider such as **DigitalOcean**, **Hetzner**, **Vultr**, **Linode (Akamai)**, **AWS Lightsail**, or **Oracle Cloud**.

Connect to your VPS via SSH:
```bash
ssh root@YOUR_VPS_IP
apt update && apt upgrade -y
```

### 2. Option A — Deploy WireGuard (Fastest Modern VPN)
```bash
apt install -y wireguard qrencode ufw
wg genkey | tee /etc/wireguard/server_private.key | wg pubkey > /etc/wireguard/server_public.key
chmod 600 /etc/wireguard/server_private.key
```
Create `/etc/wireguard/wg0.conf`, enable IP forwarding (`sysctl -w net.ipv4.ip_forward=1`), allow UDP port `51820` in `ufw`, and start the interface:
```bash
ufw allow 51820/udp
systemctl enable --now wg-quick@wg0
```
Import your generated client `.conf` into **OmniTunnel Ultra → Protocols & Payload → OVPN/WG/UDP** or **Config Vault**.

### 3. Option B — Deploy OpenVPN on TCP 443 (Firewall-Friendly)
Install OpenVPN and Easy-RSA (or use the well-known open-source `angristan/openvpn-install` setup script after reviewing it), configure **TCP port 443** with **AES-256-GCM / TLS-Crypt**, download the generated `.ovpn` profile, and import it into OmniTunnel Ultra.

### 4. Option C — Deploy IKEv2 / IPsec (strongSwan)
```bash
apt install -y strongswan strongswan-pki libcharon-extra-plugins
ufw allow 500,4500/udp
```
Generate your CA & server certificates with `pki`, configure `/etc/swanctl/conf.d/ikev2.conf` with MOBIKE enabled, and select **IKEv2** in OmniTunnel's **Protocol Optimizer**.

### 5. Option D — Deploy Standard OpenSSH + Xray (VLESS / REALITY)
- **OpenSSH (Standard Secure Tunnel):** Create a dedicated non-shell forwarding user (`adduser --shell /usr/sbin/nologin tunneluser`), harden `/etc/ssh/sshd_config` (disable root password login, allow `AllowTcpForwarding yes`), and optionally run SSH behind TLS on port `443` for encrypted enterprise firewall compatibility.
- **Xray Core (VLESS + XTLS-Vision + REALITY):** Install official Xray-core from the `XTLS/Xray-core` GitHub release, generate a UUID (`xray uuid`) and x25519 keypair (`xray x25519`), configure `/usr/local/etc/xray/config.json` on TCP `443`, and copy the resulting `vless://...` URI into **OmniTunnel Ultra → Protocols & Payload → V2Ray/Xray** or **Config Vault**.

> Tip: You can also use **OmniTunnel Ultra → Own Server & VPS** to store your VPS connection profiles, SoftEther hubs, and server templates locally inside the app.

---

## How to Configure Standard SSH / V2Ray Accounts from Legitimate Providers

If you use a legitimate commercial VPN or managed SSH/V2Ray hosting provider:

1. **Create an Account on Your Provider's Dashboard:** Sign up with a reputable VPN or managed VPS/SSH provider and generate your credentials (host/IP, port, username/password for SSH, or UUID/TLS settings / subscription link for V2Ray/VLESS/VMess/Trojan/WireGuard).
2. **Import into OmniTunnel Ultra:**
   - **URI / Clipboard Import:** Copy a `vless://`, `vmess://`, `trojan://`, `ss://`, `hysteria2://`, or `ssh://` link and paste it inside **Protocols & Payload** or **Config Vault**.
   - **Manual Account Entry:** Open **Accounts** to add and manage server credentials with expiration tracking, or open **Servers → + Custom** to add your custom server host, IP, port, and supported protocols.
   - **Test Connectivity:** Open **Log Tabs → Speed Test** or **Tunnel Health** from the left menu (`≡`) to verify active RTT latency and packet loss.

---

## Responsible Use Notice

OmniTunnel Ultra is built for legitimate privacy protection, encrypted remote access, self-hosted server management, and network diagnostics. Always use this software in compliance with your local laws, network policies, and internet service provider terms of service. This project does **not** include or support carrier billing bypasses, unpaid data workarounds, or captive-portal payment circumvention.

---

## Building & Verifying Locally

- **Requirements:** Android Studio Ladybug+ / JDK 17+ / Android SDK (`compileSdk 36`, `minSdk 24`).
- **Build Debug APK:**
  ```bash
  gradle :app:assembleDebug
  ```
- **Run Android Lint:**
  ```bash
  gradle :app:lintDebug
  ```
- **Run Local Unit / Robolectric Tests:**
  ```bash
  gradle :app:testDebugUnitTest
  ```

### Troubleshooting
- **Kill Switch prompts for VPN consent:** Android requires explicit one-time user confirmation via `VpnService.prepare()` before any app can open a blackhole TUN interface. Accept the OS dialog to arm network-level blocking.
- **Notifications not appearing on Android 13+:** Grant the `POST_NOTIFICATIONS` permission when prompted so the Auto-Reconnect Watchdog and Kill Switch lock alerts remain visible in the status bar.
- **High latency on restricted Wi-Fi:** Open **Settings → Tunnel → Protocol Optimizer** and switch to **OpenVPN (TCP 443)** or **IKEv2 (MOBIKE)**, then run **Smart Connect** from the Geodesic Map to re-select the closest regional hub.
