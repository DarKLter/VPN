# Real-Time 60-Minute Tunnel Heatmap & Wi-Fi Auto-Connect Rules

Add a real-time, D3-inspired native Jetpack Compose Canvas **Tunnel Heatmap** inside the **Bandwidth Trends** screen visualizing packet loss across the last 60 minutes, alongside an **Auto-Connect Rules** engine in **Settings** that automatically launches a VPN connection—targeting either **Smart Connect** or a chosen server—whenever the device joins a matching Wi-Fi SSID or an untrusted public network.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> All visualization, Wi-Fi rule matching, and target routing preferences below were confirmed directly by you and will guide the implementation.

- **Confirmed Decision 1 (Native Compose Canvas D3-Style 60-Minute Heatmap):** Render the 60-minute packet-loss distribution natively on Jetpack Compose `Canvas` (avoiding heavy WebView D3 wrappers) as a crisp **12 × 5** thermal cell matrix with a continuous color ramp, tap/scrub/hover cell tooltips, and live updates from every active ICMP/TCP tunnel probe.
- **Confirmed Decision 2 (Custom SSID Rules + Untrusted Public Wi-Fi Mode):** Support both user-defined Wi-Fi SSID rules (exact or wildcard `*` matching) and an automatic **Untrusted / Public Wi-Fi** rule that triggers on captive-portal or non-validated public networks.
- **Confirmed Decision 3 (Per-Rule Target Choice):** Every custom SSID rule—and the Untrusted Public Wi-Fi rule—lets you choose either **Smart Connect** (auto-pings 3 closest regional hubs and connects to the fastest) or a **specific VPN server** from your server directory.

---

## 1. Overview & Core Concept

- **What It Does:**
  1. **Tunnel Heatmap (Bandwidth Trends Screen):** Tracks and renders per-minute packet loss percentages over a rolling 60-minute window (`-60m` to `Now`) using a D3-style thermal color scale (`0%` Emerald → `2%` Cyan → `6%` Gold → `15%` Amber-Orange → `>15%` Crimson), updating live whenever tunnel probes execute.
  2. **Auto-Connect Rules (Settings → Tunnel):** Monitors real Android Wi-Fi connectivity via `ConnectivityManager` and `WifiManager`, evaluates user-defined SSID rules plus the untrusted public Wi-Fi guard, and automatically connects the VPN to each rule's configured target (**Smart Connect** or a specific server).
- **Target Audience / Persona:** Mobile travelers and network-conscious users who want instant visual proof of tunnel stability over the past hour and hands-free VPN protection whenever they walk into cafés, airports, hotels, or unfamiliar public Wi-Fi hotspots.
- **Key Value:** Immediately spots intermittent packet-loss bursts across the last hour and eliminates the risk of forgetting to turn on the VPN on public networks.

---

## 2. User Experience & Visual Design

### Key User Flows
1. **Inspecting the 60-Minute Tunnel Heatmap:**
   - User opens **Bandwidth Trends** from the left three-line menu (`≡`).
   - Beneath the Daily 24h / Weekly 7d consumption charts sits the **Tunnel Heatmap (Last 60 Minutes)** card with a 12-column × 5-row cell grid (`-60m` → `Now`), thermal severity legend, and four live KPI tiles (**60m Avg Loss**, **Peak Loss**, **Clean Mins**, **Current Min**).
   - Tapping, dragging/scrubbing, or hovering over any minute cell highlights it with a luminous focus ring and displays a live D3-style inspection bar showing the exact timestamp (`HH:mm`), packet-loss percentage, `lost / sent` probe ratio, average RTT ms, and health grade.
   - Tapping **Probe Now** runs an immediate active probe and updates the newest (`Now`) cell live; **Reset** clears the 60-minute window cleanly.
2. **Configuring Wi-Fi Auto-Connect Rules in Settings:**
   - User opens **Settings → 3. Tunnel** and scrolls to the **Auto-Connect Rules (Wi-Fi & Public Networks)** card.
   - A live Wi-Fi telemetry strip shows current Wi-Fi connection status, detected SSID (or an opt-in **Grant SSID Access** button requesting foreground location permission only when needed on Android 10+), and captive-portal/untrusted indicator.
   - User toggles **Auto-Connect on Untrusted / Public Wi-Fi** and chooses its target (**Smart Connect** or a specific server).
   - User taps **+ Add SSID Rule**, enters a Wi-Fi SSID or wildcard (e.g., `Airport_Free*` or one-tap **Use Current Wi-Fi**), picks whether that rule triggers **Smart Connect** or a specific server node, and saves.
   - Each saved rule row provides an enable/disable toggle, target pill, **Test Trigger** button (to verify rule matching immediately), and delete action.

### Visual Identity & Theme
- **Aesthetic Direction:** High-precision dark cyber-telemetry matching OmniTunnel Ultra's obsidian surfaces, subtle bordered cards, and monospace diagnostics.
- **Color Palette & Mood:** D3-inspired perceptual thermal loss scale—Emerald (`0%` lossless), Cyan (`0.1–2%`), Gold (`2–6%`), Amber-Orange (`6–15%`), and Crimson (`>15%` severe drop)—on deep obsidian card containers (`#0A1220` dark / `#F8FAFC` light).
- **Typography & Hierarchy:** Crisp Material 3 section titles paired with `JetBrains Mono` for minute timestamps, loss percentages, SSID tags, and rule target pills.
- **Interactive Feedback & Motion:** Smooth pointer hover and touch drag-scrub selection across all 60 heatmap cells, minimum `48.dp` interactive targets on rule toggles and buttons, and non-blocking snackbar + Log Tabs entries whenever an Auto-Connect rule fires.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: Native Compose Canvas Heatmap vs. Embedded WebView D3/Recharts**
  - *Chosen Approach:* Build the 60-minute D3-style thermal matrix natively on Jetpack Compose `Canvas` with pointer drag/hover hit-testing.
  - *Why:* Zero WebView startup overhead, crisp native DPI scaling, full offline reliability, instant 60fps reactivity to live ICMP probes, and exact theme alignment with existing Bandwidth Trends charts.
  - *Alternatives Considered:* Embedding a WebView loading JS D3/Recharts, which adds latency, memory overhead, and awkward scrolling inside Compose layouts.
- **Decision 2: Least-Privilege Play-Compliant Wi-Fi Detection**
  - *Chosen Approach:* Use zero-permission `ConnectivityManager.NetworkCallback` to detect Wi-Fi connections and captive-portal/untrusted public networks automatically; request foreground `ACCESS_FINE_LOCATION` (never background location) strictly on demand when the user opts into reading live Wi-Fi SSID names on Android 10+.
  - *Why:* Fully complies with Google Play location minimization policies while still delivering working public-Wi-Fi protection even if the user declines location permission.
  - *Alternatives Considered:* Requesting `ACCESS_BACKGROUND_LOCATION` on launch, which violates Play policy when foreground/on-demand detection suffices.
- **Decision 3: Smart Debouncing on Auto-Connect Triggers**
  - *Chosen Approach:* Deduplicate triggers per network session so the rule connects automatically once when joining a matching Wi-Fi, without fighting the user if they manually disconnect while remaining on the same network.
  - *Why:* Prevents annoying auto-reconnect loops when a user intentionally disconnects the VPN on a matched Wi-Fi network.
  - *Alternatives Considered:* Re-triggering on every connectivity callback, which would make manual disconnects impossible.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                    Bandwidth Trends Screen                              │
│  ┌──────────────────────────────┐  ┌─────────────────────────────────┐  │
│  │ Daily 24h / Weekly 7d Charts │  │ Real-Time 60m Tunnel Heatmap    │  │
│  │ (Area / Bar + Scrub Tooltip) │  │ • 12×5 Native Canvas Grid       │  │
│  └──────────────────────────────┘  │ • Live ICMP Probe Ingestion     │  │
│                                    │ • Tap / Scrub / Hover Tooltip   │  │
│                                    └────────────────┬────────────────┘  │
└─────────────────────────────────────────────────────┼───────────────────┘
                                                      │ StateFlow updates
                                                      ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                            VpnViewModel                                 │
│  • Records each active ICMP/TCP probe into rolling 60-minute buckets    │
│  • Evaluates Wi-Fi Auto-Connect rules → dispatches Smart Connect or     │
│    specific server connection & persists rules to DataStore             │
└──────────────────┬──────────────────────────────────┬───────────────────┘
                   │                                  │
                   ▼                                  ▼
┌──────────────────────────────────┐  ┌──────────────────────────────────┐
│     TunnelHeatmapEngine          │  │     WifiAutoConnectMonitor       │
│ • Maintains rolling 60 × 1-min   │  │ • ConnectivityManager callback   │
│   packet-loss & RTT buckets      │  │ • Captive-portal / untrusted     │
│ • Computes 60m avg, peak & clean │  │   public Wi-Fi detection         │
│   minute summary statistics      │  │ • Opt-in WifiManager SSID reader │
│                                  │  │ • Wildcard SSID rule matcher     │
└──────────────────────────────────┘  └──────────────────────────────────┘
                                                      ▲
                                                      │ rules & runtime perm
┌─────────────────────────────────────────────────────┴───────────────────┐
│                   Settings → Tunnel → Auto-Connect Rules                │
│  • Live Wi-Fi status + opt-in SSID permission prompt                    │
│  • Untrusted/Public Wi-Fi toggle + Smart Connect / Server selector      │
│  • Custom SSID rule list (Add / Toggle / Test Trigger / Delete)         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State
- **`TunnelHeatmapBucket` & `TunnelHeatmapState`:** 60 rolling 1-minute buckets storing `minuteEpoch`, `label` (`HH:mm`), `probesSent`, `probesLost`, `packetLossPercent`, `avgLatencyMs`, and `maxLatencyMs`, updated live from every active probe and persisted across rotations.
- **`AutoConnectTargetMode` & `AutoConnectRule`:** Persisted inside `AppSettings` / DataStore JSON backup, storing each rule's `id`, `ssidPattern`, `enabled`, `targetMode` (`SMART_CONNECT` or `SPECIFIC_SERVER`), and optional `targetServerId`.
- **`WifiNetworkSnapshot`:** Reactive `StateFlow` emitted by `WifiAutoConnectMonitor` containing `isWifiConnected`, `detectedSsid`, `isCaptivePortal`, `isUntrustedPublic`, `ssidPermissionGranted`, and `lastMatchSummary`.

### Interactive Component & State Mapping
- **Live ICMP/TCP Probe Completion** → `TunnelHeatmapEngine.recordProbeSample(...)` updates the current minute's `probesSent`, `probesLost`, `packetLossPercent`, and `avgLatencyMs` in `state.tunnelHeatmap` in real time.
- **Heatmap Cell Tap / Drag-Scrub / Hover** → hit-tests `(x, y)` inside the 12×5 `Canvas` grid to select cell index `0..59`, highlighting the cell and updating the live inspection strip immediately.
- **Wi-Fi Network Joined (or Manual Test Trigger)** → `WifiAutoConnectMonitor` matches enabled custom SSID rules first (exact or `*` wildcard), then checks the **Untrusted / Public Wi-Fi** rule; if VPN is disconnected, `VpnViewModel` invokes either `runSmartConnect()` or `connectToServer(serverId)` according to that rule's target.
- **Add / Edit / Delete / Toggle Rule in Settings** → mutates `settings.autoConnectRules`, persists via DataStore, and updates live evaluation immediately without requiring an app restart.
