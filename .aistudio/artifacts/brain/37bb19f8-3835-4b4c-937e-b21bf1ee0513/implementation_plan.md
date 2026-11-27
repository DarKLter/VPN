# VPN Battery Usage Monitor, Build & Deploy Guide, Expanded Documentation & Codebase Audit

Add a live **Battery Usage** monitor measuring background VPN energy consumption with advisory polling-rate recommendations, an interactive **Build & Deploy** signed APK and release keystore guide inside the app, a comprehensive step-by-step **README.md** walkthrough covering full app logic and legitimate server/account setup, and a targeted codebase cleanup eliminating discovered bugs and duplicate code.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> Your confirmed preferences from Phase 1 directly govern the implementation below. Note that documentation for third-party servers, self-hosted VPS, and free-tier relays is scoped strictly to legitimate privacy, self-hosted cloud infrastructure, and authorized providers (no carrier billing bypass or unpaid data circumvention).

- **Confirmed Decision 1 (Battery Usage Placement):** Mount **Battery Usage** as a dedicated screen in the left three-line Navigation Drawer (alongside a live drain badge and direct Settings link) plus a summary entry inside **Settings → Tunnel**.
- **Confirmed Decision 2 (Advisory-Only Drain Suggestions):** When high VPN energy drain is detected, display clear, actionable polling-rate and keepalive throttling tips **without** automatically modifying the user's throttle settings (offering a manual shortcut to **Settings → Tunnel** if they choose to apply them).
- **Confirmed Decision 3 (In-App Build & Deploy Guide + Comprehensive README):** Provide both an interactive in-app **Build & Deploy** screen explaining the IDE **Build** menu and release keystore signing workflow AND a thoroughly expanded **README.md** documenting full app logic, Settings configuration, self-hosted VPS deployment, and legitimate third-party / free-tier SSH, V2Ray, and VPN Gate account setup.

---

## 1. Overview & Core Concept

- **What It Does:**
  1. **Battery Usage Monitor:** Samples real Android `BatteryManager` electrical telemetry (instantaneous current `mA`, battery voltage `V`, power draw `mW`, temperature `°C`, remaining charge `mAh`, and session energy consumed `mWh` / `%/hr`) combined with live VPN service activity (active protocol, keepalive cadence, ICMP probe rate, speed-bar ticker, and Anti-DPI load) to break down background VPN energy consumption and emit advisory polling-rate throttle tips whenever high drain is detected.
  2. **In-App Build & Deploy Guide:** A structured, interactive walkthrough right inside OmniTunnel Ultra guiding developers step-by-step through the IDE top-level **Build → Generate Signed App Bundle / APK** flow, creating and safeguarding a `.jks` release keystore, configuring `signingConfigs` safely via environment/secrets, verifying APK signature integrity, and sideloading onto an Android phone.
  3. **Comprehensive README.md Manual:** Expands the project documentation into a complete step-by-step handbook covering all 8 skins, internal architecture and state logic, every Settings tab, deploying a personal Linux VPS (WireGuard, OpenVPN TCP 443, IKEv2, OpenSSH, Xray VLESS/REALITY, SoftEther), connecting legitimate third-party / free-tier SSH, V2Ray, and VPN Gate accounts, and building signed APKs.
  4. **Codebase Bug & Duplicate-Code Cleanup:** Fixes real state-desync bugs, removes orphaned UI components and unused ViewModel handlers, eliminates triplicated VPN consent launchers and duplicated chart helpers, and reduces hot-path allocations.
- **Target Audience / Persona:** Power VPN users monitoring smartphone battery life during long encrypted sessions, and builders/self-hosters who want clear in-app and README instructions to sign, install, and configure their own VPN infrastructure cleanly.
- **Key Value:** Transparent, non-intrusive battery diagnostics with zero surprise settings changes, clear signed-APK release guidance, and a leaner, bug-free codebase.

---

## 2. User Experience & Visual Design

### Key User Flows
1. **Monitoring VPN Battery Consumption:**
   - User opens the left three-line menu (`≡`) and taps **Battery Usage** (showing a live drain badge like `185 mW` or `HIGH`).
   - Top hero card displays a custom Compose `Canvas` power-draw gauge & rolling 30-sample energy sparkline (`mW` / `mA`), session `mWh` consumed, estimated `%/hr` burn rate, battery temperature, and charging status.
   - Breakdown card attributes estimated energy share across **Tunnel Encryption & Protocol**, **Active ICMP/TCP Health Probes**, **KeepAlive & Watchdog Service**, and **Live Telemetry UI**, with a **Reset Session** button.
   - When high drain is detected (e.g., `> 4.5 %/hr`, aggressive `2s` probe cadence, or elevated thermal load), an **Advisory Drain Tips** panel surfaces concrete recommendations (such as relaxing ICMP probes `2s → 10s`, raising KeepAlive `30s → 90s`, or switching to WireGuard) **without altering any setting automatically**, alongside an optional **Open Tunnel Settings** link.
2. **Following the Build & Deploy Guide:**
   - User opens **Build & Deploy** from the left three-line menu (`≡`) (or via the quick shortcut in **Settings → 8. Backup**).
   - Interactive collapsible checklist walks through 5 clear stages: **1. Prerequisites & Application ID**, **2. Create Release Keystore (`.jks`)**, **3. Top-Level IDE `Build` Menu → Generate Signed APK**, **4. Configure Gradle Signing Safely (No Hardcoded Passwords)**, and **5. Verify & Install APK on Smartphone** — complete with copyable `keytool` and `apksigner` command snippets and completion checkboxes.
3. **Reading Full Setup & Architecture Docs:**
   - Developers and users browsing the repository open **README.md** for an end-to-end manual covering all modules, Settings tabs, self-hosted VPS provisioning, legitimate third-party/free-tier SSH & V2Ray account configuration, and signed APK generation.

### Visual Identity & Theme
- **Aesthetic Direction:** High-precision cyber-telemetry dark/light Material 3 matching OmniTunnel Ultra's obsidian surfaces (`#0A1220` dark / `#F8FAFC` light), crisp `1.dp` semantic borders, and technical clarity.
- **Color Palette & Mood:** Emerald (`#10B981`) for efficient low drain, Cyan (`#00E5FF`) for active power telemetry and IDE build steps, Gold (`#F5B041`) for moderate drain advisories, and Crimson (`#EF4444`) for high-drain alerts.
- **Typography & Hierarchy:** Clean Material 3 section titles paired with `JetBrains Mono` for electrical telemetry (`mW`, `mA`, `mWh`, `°C`, `%/hr`), `keytool` commands, and step badges.
- **Interactive Feedback & Motion:** Smooth animated progress gauges, spring-animated expandable guide cards, one-tap clipboard copy confirmation snackbars on command blocks, minimum `48.dp` interactive targets, and full `navigationBarsPadding()` safe-area compliance.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1: Advisory-Only Drain Suggestions vs. Automatic Polling Throttling**
  - *Chosen Approach:* Compute real-time drain severity and render tailored, actionable tips without mutating `AppSettings` or `TunnelThrottleService` state automatically.
  - *Why:* Respects your explicit preference for full manual control over polling/keepalive settings while still alerting you clearly whenever high drain occurs.
  - *Alternatives Considered:* Auto-enabling Force Eco-Throttle on high drain, which could surprise users who intentionally want rapid 2-second probes.
- **Decision 2: Real Android `BatteryManager` Electrical Telemetry with Hardware-Safe Fallbacks**
  - *Chosen Approach:* Read live `BATTERY_PROPERTY_CURRENT_NOW`, `BATTERY_PROPERTY_CURRENT_AVERAGE`, `BATTERY_PROPERTY_CHARGE_COUNTER`, `EXTRA_VOLTAGE`, and `EXTRA_TEMPERATURE` via Android `BatteryManager` (zero permissions required), falling back cleanly to a protocol-weighted energy estimate on emulators or devices that report `0` for hardware coulomb counters.
  - *Why:* Gives genuine milliwatt/milliamp readings on physical smartphones while remaining accurate and non-zero on emulators that lack fuel-gauge sensors.
  - *Alternatives Considered:* Reading `/sys/class/power_supply/` files directly, which fails under SELinux on modern Android versions.
- **Decision 3: Focused Bug & Duplication Cleanup Without Breaking Existing Features**
  - *Chosen Approach:* Fix verified state-sync bugs (Untrusted Wi-Fi toggle bypassing live monitor refresh, backup import not re-evaluating Wi-Fi rules, redundant double bandwidth reconciliation), delete dead/orphaned dashboard card code, consolidate duplicated `ChartLegendDot` and Kill Switch VPN consent helpers, and eliminate unnecessary `SimpleDateFormat` allocations in heatmap loops.
  - *Why:* Improves runtime correctness, reduces maintenance overhead, and keeps APK size lean with zero visual or behavioral regressions.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                   Left Navigation Drawer & Settings                        │
│  • Battery Usage Screen (Live Drain Gauge + Breakdown + Advisory Tips)     │
│  • Build & Deploy Screen (Interactive IDE Signed APK & Keystore Guide)     │
│  • Settings → Tunnel (Battery Summary Link) & Backup (Build Guide Link)    │
└──────────────────────────┬───────────────────────────────┬─────────────────┘
                           │ StateFlow                     │ Interactive UI
                           ▼                               ▼
┌────────────────────────────────────────┐   ┌───────────────────────────────┐
│             VpnViewModel               │   │  Shared UI Helpers (Cleanup)  │
│ • Samples BatteryUsageMonitor every 3s │   │ • Shared ChartLegendDot       │
│ • Computes VPN component energy split  │   │ • Shared KillSwitch VPN       │
│ • Generates advisory drain suggestions │   │   consent launcher hook       │
│ • Fixed Auto-Connect & Backup sync     │   │ • Dead dashboard card removed │
└──────────────────┬─────────────────────┘   └───────────────────────────────┘
                   │
                   ▼
┌────────────────────────────────────────┐   ┌───────────────────────────────┐
│          BatteryUsageMonitor           │   │     Expanded README.md        │
│ • Android BatteryManager electrical    │   │ • Full features & app logic   │
│   properties (mA, mV, mW, °C, mWh)     │   │ • All 8 skins & Settings      │
│ • Protocol/probe/keepalive attribution │   │ • Own VPS & legitimate 3P     │
│ • Rolling 30-point drain history       │   │   SSH/V2Ray/VPN Gate setup    │
│ • High-drain advisory rule engine      │   │ • Signed APK & Keystore steps │
└────────────────────────────────────────┘   └───────────────────────────────┘
```

### Data Model & State
- **`BatteryDrainLevel` & `BatteryDrainTip`:** Severity tier (`LOW`, `MODERATE`, `HIGH`, `CHARGING`) paired with structured advisory tips (`id`, `title`, `detail`, `recommendedAction`, `estimatedSavingsLabel`) — strictly read-only recommendations.
- **`BatteryUsageSample` & `BatteryUsageState`:** Rolling 30-sample power series (`timestampMs`, `vpnPowerMw`, `deviceCurrentMa`), cumulative session energy (`sessionVpnEnergyMwh`), hourly burn estimate (`estimatedPercentPerHour`), hardware sensors (`voltageMv`, `temperatureC`, `batteryPercent`, `isCharging`, `usesHardwareFuelGauge`), component attribution shares (`encryptionSharePct`, `probeSharePct`, `keepAliveSharePct`, `telemetrySharePct`), and active advisory tips list.
- **`ActiveModule` Extensions:** Adds `BATTERY_USAGE` ("Battery Usage") and `BUILD_DEPLOY` ("Build & Deploy") destinations wired cleanly into the main shell, drawer navigation, and system Back handler.

### Codebase Audit Findings to Fix
1. **Untrusted Wi-Fi Toggle State-Sync Bug:** Security tab and Privacy/IP tab currently mutate `autoConnectUntrustedWifi` directly instead of calling `setAutoConnectUntrustedWifi(...)`, skipping live Wi-Fi re-evaluation and debounce reset.
2. **Backup Import Re-Evaluation Bug:** Importing a JSON backup restores Auto-Connect rules without resetting the network session debounce or refreshing the live Wi-Fi monitor.
3. **Redundant Startup/Import Computation:** Startup hydration and backup import invoke `reconcileAndAddDelta(...)` twice in a row instead of destructuring the pair once.
4. **Dead / Orphaned Code Removal:** Remove unused legacy `BandwidthUsageDashboardCard`, `MiniSparklinePreview`, and unreferenced ViewModel toggle handlers left behind after moving telemetry to dedicated drawer screens.
5. **Duplicate UI Component Consolidation:** Unify duplicated `ChartLegendDot` composables into one shared visual helper and extract the triplicated Kill Switch `VpnService.prepare()` consent launcher logic into one reusable Compose helper.
6. **Hot-Path Allocation Optimization:** Reuse a single `SimpleDateFormat` instance per window loop in the 60-minute heatmap engine instead of instantiating 60 formatters per update.

### Interactive Component & State Mapping
- **Live Power Sampling Loop** → Polls `BatteryUsageMonitor` on a lightweight cadence while connected or viewing the Battery Usage screen, appending to the 30-point power sparkline, accumulating session `mWh`, and refreshing advisory tips whenever drain exceeds thresholds.
- **Reset Session Stats Button** → Zeroes cumulative session `mWh` and clears the 30-point power graph cleanly.
- **Advisory Tip → Open Tunnel Settings Shortcut** → Navigates directly to **Settings → 3. Tunnel** so the user can manually adjust probe/keepalive/throttle settings if desired (zero silent auto-changes).
- **Build & Deploy Checklist & Copy Snippets** → Toggles per-step completion checkboxes locally, copies `keytool` / `apksigner` / Gradle signing commands to the Android clipboard, and shows confirmation snackbars.
