# StreamControl — Smart TV Remote & TV Bridge

**StreamControl** is a two-module Android remote control ecosystem built with Jetpack Compose and Material 3. It pairs a modern phone remote application (`:app`) with a lightweight companion background service (`:tvbridge`) running directly on the television.

> [!IMPORTANT]
> **Target Hardware:** This project was specifically developed and tuned for the **Toshiba M550NP 4K Google TV** (board/platform `lushan`), using its vendor system properties (`sys.vt.*`), input passthrough URIs (`com.vt.tv.tvcenter`, `com.vt.source.*`), settings activities, and factory infrared keymaps extracted from `/vendor/tvconfig/config/ir_config.ini`.

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [What the Application Does](#what-the-application-does)
   - [Multi-Transport Control Engine](#multi-transport-control-engine)
   - [Phone Remote App (`:app`)](#phone-remote-app-app)
   - [TV Companion Bridge (`:tvbridge`)](#tv-companion-bridge-tvbridge)
3. [Project Structure](#project-structure)
4. [Tech Stack & Build Configuration](#tech-stack--build-configuration)
5. [How to Build & Run](#how-to-build--run)
   - [Prerequisites](#prerequisites)
   - [1. Build Both Modules](#1-build-both-modules)
   - [2. Deploy `:tvbridge` to the TV](#2-deploy-tvbridge-to-the-tv)
   - [3. Deploy `:app` to the Phone](#3-deploy-app-to-the-phone)
   - [4. First-Time Pairing & Setup](#4-first-time-pairing--setup)
6. [Working on the Project](#working-on-the-project)
   - [Wi-Fi Auto-Update Watcher](#wi-fi-auto-update-watcher)
   - [Customizing Hardware & Network Defaults](#customizing-hardware--network-defaults)

---

## Architecture Overview

StreamControl splits responsibilities between the phone controller and the TV companion service so that the remote stays fast, two-way synchronized, and resilient even when the TV is in standby or deep sleep:

```
┌──────────────────────────────────────────┐          ┌──────────────────────────────────────────┐
│          Phone App (:app)                │          │      Toshiba M550NP Google TV (:tvbridge)│
│  com.streamcontrol.tvremote              │          │  com.streamcontrol.tvbridge              │
│                                          │          │                                          │
│  • Jetpack Compose + Material 3 UI       │          │  • TvBridgeService (HTTP Server :9876)   │
│  • TvControlManager (orchestrator)       │◄────────►│  • TvRemoteAccessibilityService          │
│  • AdbTcpClient (LAN ADB :5555)          │   LAN    │  • PinOverlayActivity (6-digit pairing)  │
│  • BluetoothHidController (BT HID)       │  BT HID  │  • WakeUpActivity (screen wake)          │
│  • IrAndWolController (38kHz NEC + WoL)  │ IR / WoL │  • BootReceiver (auto-start on boot)     │
└──────────────────────────────────────────┘          └──────────────────────────────────────────┘
```

---

## What the Application Does

### Multi-Transport Control Engine

`TvControlManager` coordinates **four complementary control transports** and automatically selects or combines them based on TV reachability and command type:

| Transport | Class / Service | Port / Protocol | Purpose |
| :--- | :--- | :--- | :--- |
| **LAN 2-Way Sync** | `TvControlManager` ↔ `TvBridgeService` | HTTP + JSON on TCP `9876` | Real-time status polling (every 1.6s), volume, silent brightness dimming, input switching, app launching, sleep timer, live text sync, and PIN pairing. |
| **Bluetooth HID** | `BluetoothHidController` | `BluetoothProfile.HID_DEVICE` | Emulates a composite Bluetooth Keyboard (Report ID `1`) + Consumer Control TV Remote (Report ID `2`) for low-latency navigation, media keys, channel up/down, and voice search. |
| **LAN ADB over TCP** | `AdbTcpClient` | Raw ADB protocol on TCP `5555` | Pure-Kotlin ADB client with 2048-bit RSA key generation/signing (`CNXN`/`AUTH`/`OPEN`). Dispatches instant `input keyevent` and `input text` shell commands without external binaries. |
| **IR Blaster + WoL** | `IrAndWolController` | 38 kHz NEC IR + UDP ports `7` & `9` | Transmits Toshiba M550NP factory NEC IR codes (`0x22DD`, `0x807F`, `0x40BF`, `0x00FD`) via `ConsumerIrManager` and sends Ethernet Wake-on-LAN Magic Packets to wake the TV from standby or deep sleep. |

---

### Phone Remote App (`:app`)

The phone application (`MainActivity.kt` and `ui/`) provides a single-screen ergonomic remote with modal overlays:

- **Live Status Top Bar**
  - **Connection Pill:** Displays TV name, live state dot (**Green** = Awake, **Amber** = Standby, **Red** = Deep Off / Unreachable), and active transport badge (`LAN`, `LAN+BT`, `LAN+KEY`, `STANDBY`, `BT`, `IR+WoL`, `OFFLINE`). Tapping opens the **Pairing & Connection Hub**.
  - **Context-Aware Power Button:** Wakes the TV from networked standby or deep sleep (firing LAN Bridge wake, ADB `KEYCODE_WAKEUP`, WoL Magic Packet, BT HID power, and multi-table IR power codes), or puts an awake TV into standby.
  - **Quick Action Icons:** Live Keyboard trigger, top-down **Remote Settings** sheet, and overflow menu (Pairing Hub, quick switch to `PC (HDMI 3)`, Dark/Light theme toggle).

- **Dual Navigation Modes**
  - **Touchpad Mode:** Cyber-glass touchpad with a 9×9 dot matrix, corner L-reticles, radial tracking puck with spring physics, directional swipe detection (`Up`/`Down`/`Left`/`Right`), and tap-to-select (`OK`).
  - **D-Pad Mode:** 312dp sculpted circular D-pad with 84dp directional hit targets and a 104dp center `OK` button.

- **Core Navigation Row**
  - Dedicated pill buttons for **Back**, **Home**, **Google Assistant** (`KEYCODE_ASSIST` / BT Voice Search), and **Extra Controls**.

- **3D Cylindrical Scroll Wheels (Volume & Brightness)**
  - Vertical drag-controlled 3D knurled scroll wheels with animated level tracks, percentage readouts, haptic feedback, and top/bottom fine-step tap zones.
  - **Safe Volume Lock:** Limits the Volume wheel to a configurable ceiling (`5%`–`80%`, default `20%`), toggleable directly on the wheel header or in **Remote Settings**.

- **Quick Utility Row**
  - **Mute Toggle** and **Direct Input Selector** supporting `HDMI 3 (This PC)` (`HW4`), `Google TV Home` (`HOME`), `HDMI 1` (`HW2`), `HDMI 2` (`HW3`), and `Live TV Tuner` (`TUNER`).

- **Extra Controls Bottom Sheet (`ExtraControlsSheet.kt`)**
  - **Playback & Channels:** Rewind, Play/Pause, Fast Forward, Captions/Subtitles, and Channel Up/Down.
  - **Quick Apps & Custom Pinned Shortcuts:** Built-in tiles for **YouTube**, **Plex**, **Toffee**, and **PC HDMI 3**, plus a customizable row of pinned TV apps queried dynamically from the TV (`GET /apps`) with an Edit mode to unpin shortcuts.
  - **Custom Widgets:** Picture Mode OSD, Sound Mode OSD, Sleep Timer cycler (`Off` → `15m` → `30m` → `60m` → `90m`), live Audio Output route indicator (`TV Speakers`, `BT: <device>`, `HDMI eARC`, `Headphones`), Wi-Fi Settings, TV Settings, Screen Cast (`ACTION_CAST_SETTINGS`), and a **0–9 Direct Channel Number Pad**.

- **Auto-Triggered Live Keyboard**
  - When a text input field is focused on the TV, `RemoteKeyboardDialog` opens automatically on the phone and streams edits live to the TV via Accessibility `ACTION_SET_TEXT` (with ADB/BT key fallback) and `ACTION_IME_ENTER` on submit.

- **Theming (`Theme.kt`)**
  - Includes custom Material 3 `DarkRemoteColors` and `LightRemoteColors` palettes switchable at runtime.

---

### TV Companion Bridge (`:tvbridge`)

The TV module has zero third-party runtime dependencies so it stays lightweight on Google TV:

- **`TvBridgeService`:** A `START_STICKY` foreground service (`foregroundServiceType="connectedDevice"`) running an embedded `ServerSocket` HTTP+JSON server on port `9876`. Exposed endpoints:
  - `GET /ping`, `GET /status` — Returns screen power state (`sys.vt.screen.state`, `sys.vt.power.off`, `PowerManager.isInteractive`), focused text state, volume, mute, brightness, active input (`sys.vt.input.switch_source_id`), foreground package, audio output route, and remaining sleep timer.
  - `POST /power?action=wake|sleep|toggle` — Wakes screen via `WakeUpActivity` + wake lock, or locks/sleeps screen via Accessibility `GLOBAL_ACTION_LOCK_SCREEN`.
  - `POST /pair/start` & `POST /pair/confirm?pin=...` — Displays a 6-digit PIN overlay on the TV (`PinOverlayActivity`) and issues a persistent pairing token.
  - `POST /volume?level=...` | `delta=...` | `mute=toggle` — Adjusts `AudioManager.STREAM_MUSIC`.
  - `POST /brightness?level=...` — Applies silent screen dimming without opening TV Settings sidebars.
  - `POST /input?id=HOME|TUNER|HW2|HW3|HW4` — Switches Toshiba M550NP passthrough inputs via `com.vt.tv.tvcenter.LiveTVMainActivity`.
  - `GET /apps` & `POST /launch?pkg=...` — Lists and launches `CATEGORY_LEANBACK_LAUNCHER` TV apps.
  - `POST /media?cmd=...` — Dispatches media keys, Back/Home/Assistant, and Toshiba/Android TV settings panels (`picture_settings`, `sound_settings`, `tv_menu`, `quick_settings`, `tv_settings`, `wifi_settings`, `bluetooth_settings`).
  - `POST /text?value=...` | `action=enter` — Reads/writes focused text fields and triggers IME Enter.
  - `POST /sleep?minutes=...` — Schedules automatic TV standby.
- **`TvRemoteAccessibilityService`:** Tracks the active foreground TV package, performs global Back/Home/Sleep actions, reads/sets text in focused inputs, and renders a non-touchable `TYPE_ACCESSIBILITY_OVERLAY` black dimmer + auto-hiding floating Brightness OSD pill.
- **`BootReceiver`:** Automatically starts `TvBridgeService` on `BOOT_COMPLETED` and `QUICKBOOT_POWERON`.

---

## Project Structure

```text
smart-remote-app/
├── app/                                      # Phone Remote Android application
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── kotlin/com/streamcontrol/tvremote/
│       │   ├── MainActivity.kt               # Main Compose UI, Touchpad/D-Pad, Scroll Wheels, Modals
│       │   ├── control/
│       │   │   ├── TvControlManager.kt       # Multi-transport orchestrator & HTTP client (:9876)
│       │   │   ├── AdbTcpClient.kt           # Pure-Kotlin ADB over TCP (:5555) RSA client
│       │   │   ├── BluetoothHidController.kt # Composite Keyboard + Consumer Control BT HID
│       │   │   └── IrAndWolController.kt     # 38kHz NEC IR Blaster + Ethernet Wake-on-LAN
│       │   └── ui/
│       │       ├── ExtraControlsSheet.kt     # Extra Controls bottom sheet & Number Pad dialog
│       │       ├── RemoteIcons.kt            # Vector icons
│       │       └── Theme.kt                  # Material 3 Dark/Light color tokens & typography
│       └── res/                              # Launcher icons, app_logo, app_wall, colors
├── tvbridge/                                 # Google TV Companion Bridge application
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── kotlin/com/streamcontrol/tvbridge/
│       │   ├── TvBridgeService.kt            # Foreground HTTP+JSON server on port 9876
│       │   ├── TvRemoteAccessibilityService.kt # Text sync, global actions, silent brightness overlay
│       │   ├── PinOverlayActivity.kt         # 6-digit PIN pairing UI (Leanback + Launcher)
│       │   ├── WakeUpActivity.kt             # Translucent screen wake activity
│       │   └── BootReceiver.kt               # Auto-starts TvBridgeService on boot
│       └── res/xml/accessibility_service.xml
├── scripts/
│   └── auto_sync_wifi.ps1                    # PowerShell file-watcher for Wi-Fi ADB live updates
├── Start-AutoUpdate.bat                      # Windows launcher for auto_sync_wifi.ps1
├── build.gradle.kts                          # Root Gradle configuration
├── settings.gradle.kts                       # Includes :app and :tvbridge
└── gradle.properties                         # JVM & AndroidX flags
```

---

## Tech Stack & Build Configuration

| Property | Value |
| :--- | :--- |
| **Build System** | Gradle Kotlin DSL (`gradlew` / `gradlew.bat`) |
| **Android Gradle Plugin** | `9.5.3` |
| **Kotlin Compose Plugin** | `2.4.0` |
| **Java Compatibility** | Java `17` |
| **SDK Versions** | `compileSdk = 37` (`compileSdkMinor = 2`), `minSdk = 26`, `targetSdk = 36` |
| **`:app` Dependencies** | Compose BOM `2026.11.01`, Material 3, `core-ktx:1.19.1`, `activity-compose:1.13.0` |
| **`:tvbridge` Dependencies** | Android Framework SDK only (no external libraries) |

---

## How to Build & Run

### Prerequisites

- **JDK 17** (e.g., Android Studio's bundled JBR)
- **Android SDK** with platform `37` (`compileSdk = 37`) and `platform-tools` (`adb`)
- An **Android phone** (Android 8.0 / API 26+) on the same Wi-Fi/LAN as the TV (optional: IR blaster hardware for IR fallback)
- A **Toshiba M550NP Google TV** (or compatible Google TV) with **Developer Options** and **Network/USB Debugging** enabled

### 1. Build Both Modules

From the project root (`smart-remote-app/`):

```powershell
.\gradlew.bat :app:assembleDebug :tvbridge:assembleDebug
```

Generated APKs:
- Phone app: `app\build\outputs\apk\debug\app-debug.apk`
- TV bridge: `tvbridge\build\outputs\apk\debug\tvbridge-debug.apk`

### 2. Deploy `:tvbridge` to the TV

1. Connect to your Toshiba M550NP Google TV over ADB (replace `<TV_IP>` with your TV's IP address):
   ```powershell
   adb connect <TV_IP>:5555
   ```
2. Install the TV Bridge APK:
   ```powershell
   adb -s <TV_IP>:5555 install -r tvbridge\build\outputs\apk\debug\tvbridge-debug.apk
   ```
3. Launch **StreamControl TV Bridge** (`PinOverlayActivity`) once on the TV to start `TvBridgeService` on port `9876`:
   ```powershell
   adb -s <TV_IP>:5555 shell am start -n com.streamcontrol.tvbridge/.PinOverlayActivity
   ```
4. On the TV, enable the Accessibility Service so text sync, sleep/lock, and silent brightness work:
   - Go to **Settings → System → Accessibility → StreamControl Remote Helper** and toggle it **On**.

### 3. Deploy `:app` to the Phone

Connect your phone via USB or Wi-Fi ADB and install the remote app:

```powershell
adb -s <PHONE_TARGET> install -r app\build\outputs\apk\debug\app-debug.apk
adb -s <PHONE_TARGET> shell am start -n com.streamcontrol.tvremote/.MainActivity
```

### 4. First-Time Pairing & Setup

1. Open **StreamControl** on your phone and tap the **TV status pill** in the top-left corner to open the **Pairing & Connection Hub**.
2. Enter your TV's IP address in **TV IP Address (Ethernet / Wi-Fi)**.
3. **LAN 2-Way Sync:** Tap **Show TV PIN**, read the 6-digit PIN displayed on the TV, enter it on your phone, and tap **Verify**.
4. **LAN Universal D-Pad Bridge (ADB TCP):** Tap **Authorize** and accept the **"Allow USB debugging?"** prompt on the TV screen (select *"Always allow from this computer"*).
5. **Bluetooth HID Remote (Optional):** Tap **Pair BT** and accept the Bluetooth pairing prompt on the TV.

---

## Working on the Project

### Wi-Fi Auto-Update Watcher

For rapid UI/feature iteration on `:app` without a USB cable, the repository includes a Windows Wi-Fi auto-sync script:

- Double-click **`Start-AutoUpdate.bat`** (or run `scripts\auto_sync_wifi.ps1` directly).
- The watcher monitors `app\src\**`, `app\build.gradle.kts`, and `build.gradle.kts`.
- Whenever you save a file, it debounces rapid edits, runs `gradlew.bat :app:assembleDebug --quiet`, connects to the phone over Wi-Fi ADB, installs the updated APK (`adb install -r -t`), and relaunches `MainActivity`.

> [!NOTE]
> Before running `Start-AutoUpdate.bat` on a different machine or phone, update `$PhoneIp`, `$sdkRoot`, and `$jbrPath` at the top of `scripts/auto_sync_wifi.ps1` to match your local environment.

### Customizing Hardware & Network Defaults

If you are adapting the project for a different TV unit or local network:

- **Default TV Profile (`TvControlManager.kt`):** Update the default `TvProfile` values (`name`, `ip`, `ethernetMac`, `bluetoothMac`) in `app/src/main/kotlin/com/streamcontrol/tvremote/control/TvControlManager.kt`.
- **IR Keymaps (`IrAndWolController.kt`):** Factory NEC IR codes (`0x22DD`, `0x807F`, `0x40BF`, `0x00FD`) are defined in `IrAndWolController.IrCommand`.
- **TV Input Routing (`TvBridgeService.kt`):** Toshiba M550NP HDMI/Tuner passthrough URIs (`com.vt.source.external/.hdmi.HdmiTvInputService/HW2..HW4` and `com.vt.tv.tvcenter.LiveTVMainActivity`) are handled in the `/input` route of `TvBridgeService.kt`.
