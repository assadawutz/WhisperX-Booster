# WhisperX-Booster — Official Technical & User Documentation
**Hyper-Polished Esports Edition | Android Jetpack Compose & Firebase AI Logic**

---

## 1. Introduction & Overview
**WhisperX-Booster** (WhisperX Pro Neural Engine) is an elite competitive gaming booster and hardware trigger mapping suite built specifically for MOBA games (Arena of Valor / ROV) on Android. It bridges high-performance system telemetry (ADPF, RAM cleanup, network QoS bonding) with physical/virtual shoulder trigger emulation (L1/R1 dual-stage press, macro combo chains, recoil assist, and haptic feedback) powered by an autonomous Gemini-driven AI commander (**WhisperX AI Agent**).

---

## 2. Core Architectural Modules

### Tab 1: Gaming Booster & WhisperX AI Neural Commander
* **Performance Modes (4 Tiers)**:
  - *Eco Saver*: 60 FPS / 240Hz Touch (Conservative thermal envelope)
  - *Balanced*: 90 FPS / 480Hz Touch (Smart frame pacing)
  - *GT Turbo*: 120 FPS / 720Hz Touch (Overdrive GPU clocks)
  - *Esports Max*: 144 FPS / 1000Hz Touch (Zero frame throttle pipeline)
* **Real-Time GT 50 Pro Telemetry**: Live CPU/GPU/Battery temperature monitoring, thermal trend graphs, Choreographer actual FPS, free/used RAM, Wi-Fi/5G link speed, and 1-tap memory cleanup.
* **Network Priority & QoS**: Standard, Low Latency, and Dual-Channel Pro (Wi-Fi + 5G bonding), Esports DNS Route Lock, and live TCP ping/jitter probing across regional ROV servers (SEA/TH, SG, TW, JP).
* **Thermal & Environmental Controls**: Thermal ceiling governor (38°C–46°C), vapor chamber cooling fan curves, bypass charging (direct SoC power), and Android Do Not Disturb (DND) notification lockdown.

### Tab 2: L/R Shoulder Trigger Studio & Dual-Wing Overlay Editor
* **HUD Drag & Drop Mapping**: Position Left (L1) and Right (R1) triggers anywhere on the screen or snap instantly to standard ROV virtual buttons (Normal Attack, Skill 1–2, Ultimate, Talent, Quick Buy, Active Item, Recall, Map Ping, or Custom XY).
* **Dual-Stage Light/Heavy Press**: Configure single press vs. 2-stage actuation (Light tap triggers primary action, deep press triggers secondary action with independent coordinate points).
* **Mapping Point Operations**: Single Tap, Auto Click Burst (4–20 CPS), Slide & Aim Offset, Recoil Control Assist (strength 0–10), and Tap + Recoil Assist.
* **ROV Pro Combo Chains**: Program multi-step macro chains (up to 4 sequential skill steps with 30–250 ms delay) and directional slide vectors.
* **Haptics & Practice Sandbox**: 4D haptic waveforms (Mech Click, Double Pulse, Heavy Impact, Zero Micro) with volume key trigger testing and 10s pre-match warm-up drills.

### Tab 3: ROV Loadouts & Cloud Sync
* **Local & Cloud Persistence**: Built with Room Database (`gt50_rov_booster.db`) for instant local caching and Firebase Firestore for cross-device cloud synchronization secured via Google Sign-In (Credential Manager).
* **Role-Based Profiles**: Dedicated presets for Marksman, Assassin, Mage, Fighter, and Roam, with full JSON export/import and an AI Counter-Pick Coach.

### Tab 4: Match Lab, APK/XAPK Exporter & Configuration Guide
* **Readiness Score & Diagnostics**: Pre-match readiness gauge (0–100) evaluating FPS capability, thermal headroom, free RAM, and DND status.
* **APK / XAPK Package Exporter (`ApkPackageExporter`)**: Export installed `base.apk` or complete `.xapk` bundles (including manifest, split APKs, and ROV loadouts) directly via Android Storage Access Framework (SAF).
* **Granular Customization**: Commander IGN, 4 RGB signature accent themes (Cyber Nitro, Imperial Gold, Phantom Crimson, Venom Emerald), 3 card corner geometry styles, overlay opacity slider, and voice EQ presets.
* **Gaming Booster Pro Configuration Guide**: Built-in interactive master guide covering Dynamic RAM management, Network Packet Prioritization, and Background Process Suspension.

---

## 3. WhisperX AI Agent (8 Live Executable Skills)
Powered by Firebase AI Logic (`Firebase.ai`) with Function Calling, the **WhisperX AI Agent** executes real hardware and software actions via 8 specialized tool functions:
1. `get_device_telemetry_skill` — Live hardware telemetry scan.
2. `run_booster_optimize_skill` — Performance mode tuning, cache purge, and DND lockdown.
3. `configure_trigger_mapping_skill` — Shoulder trigger and dual-stage mapping.
4. `program_macro_chain_skill` — Multi-step combo macro programming and slide vectors.
5. `switch_or_create_loadout_skill` — Loadout activation and hero profile creation.
6. `customize_hud_appearance_skill` — Theme palette, corner shape, and overlay opacity.
7. `probe_network_region_skill` — ROV server region selection and TCP ping probe.
8. `test_fire_trigger_skill` — Haptic motor pulse and arena visual ripple test.

---

## 4. 4-Tier Fallback & Self-Healing Architecture
* **Tier 1 (AI Neural Model Failover)**: Automatic failover from `gemini-4-hydrogen` (`ThinkingLevel.LOW`, 25s timeout) to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`, 35s timeout) on timeouts, HTTP 429 quota exhaustion, or 503/504 transient server overloads.
* **Tier 2 (Network Dual-Path QoS Fallback)**: Instant link bonding and traffic rerouting when ping exceeds 150ms or jitter exceeds 10ms for over 2 seconds.
* **Tier 3 (Thermal Throttle Governor)**: Dynamic frame pacing reduction and vapor chamber cooling activation upon hitting thermal safety ceilings.
* **Tier 4 (Ranked Safety Baseline Lock)**: Automatic macro suppression and 1:1 input enforcement upon detecting competitive ranked match state.

---

## 5. Trigger FSM & Macro Safety
* **Ranked Safe vs. Practice Only**: Ranked matches strictly enforce 1:1 touch mapping and disable all automated macro execution. Practice sandbox mode unlocks deterministic combo scheduling.
* **Dead Band & Swipe Interrupt**: 45–60g dead band with 5g hysteresis prevents jitter. `SWIPE_INTERRUPT` has top priority, instantly aborting waiting coroutines and purging active touch states to eliminate phantom touches.

---

## 6. Installation & Deployment Guide
1. **Development & Testing**: Interact with the fully responsive UI via the streaming emulator in AI Studio or run unit tests (`gradle :app:testDebugUnitTest`).
2. **Exporting Build Artifacts**: Use the Match Lab APK/XAPK export cards or export the project source code as a ZIP via the AI Studio Settings menu.
3. **Android Device Deployment**: Install the generated APK on an Android device (API 24–36), grant optional accessibility/overlay permissions for floating HUD mapping, and link your Google account for cloud Firestore synchronization.
