# DSHGO · DeepSeek Harness Android client & host plugin

[![Release](https://img.shields.io/badge/release-v1.3.4-blue.svg)](https://github.com/bjtintin1986/DSHGO/releases)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later%20%7C%20Apache--2.0%20%7C%20MIT-blue.svg)](LICENSE-GPLv3)
[![DSH](https://img.shields.io/badge/DeepSeek%20Harness-plugin-4D6BFE.svg)](https://platform.deepseek.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-lightgrey.svg)](#)

[简体中文](README.md) | English

> The Android client for DeepSeek Harness (dsh) **plus** its desktop host plugin — one product in two halves:
> `app/` is the DSHGO APK, `dshgo-connector/` is a DeepSeek Harness host plugin. Same repo, same version.
> One-tap cloud sign-in, custom LAN address, Capy session push notifications, file upload, adaptive layout and a freshly drawn vector icon.

```
[DSHGO]   com.dsh.android · v1.3.4
[DSH]     DSH Web UI  · 127.0.0.1:6528
[Plugin]  dshgo-connector 1.3.4 → reverse tunnel 20001 → relay → phone
```

---

## Contents

- [1. Direct download](#1-direct-download)
- [2. What is this](#2-what-is-this)
- [3. Overview](#3-overview)
- [4. Features](#4-features)
- [5. How it works](#5-how-it-works)
- [6. Install](#6-install)
- [7. Quick start](#7-quick-start)
- [8. dshgo-connector (DSH plugin)](#8-dshgo-connector-dsh-plugin)
- [9. Configuration](#9-configuration)
- [10. Relay & gate](#10-relay--gate)
- [11. Build from source](#11-build-from-source)
- [12. Changelog](#12-changelog)
- [13. License](#13-license)

---

## 1. Direct download

**Releases**: <https://github.com/bjtintin1986/DSHGO/releases>

**Mirrors** (synced):

- Gitee: <https://gitee.com/tintin1986/DSHGO>
- GitCode: <https://gitcode.com/tintin1986/DSHGO>
- CNB: <https://cnb.cool/tintin1986/DSHGO>

### Android app (install on the phone)

| File | Description |
|---|---|
| `dshgo-1.3.4.apk` | Android client (8.7 MB, Android 8.0+, debug-signed, sideload-ready) |

```bash
adb install -r dshgo-1.3.4.apk
```

### DSH host plugin (install on the computer)

| File | Description |
|---|---|
| `dshgo-connector-1.3.3.tgz` | DeepSeek Harness host plugin (5.6 KB: `index.js`, `client.js`, `cordis.patch.yml`, `locale/`, `icon.svg`, `docs/`) |

```bash
dsh plugin --profile desktop add ./dshgo-connector-1.3.3.tgz
# or: DeepSeek Harness → Plugins → Add plugin → pick the dshgo-connector/ folder
```

Telemetry: none. Both halves talk only to your own relay.

## 2. What is this

DSHGO wraps DeepSeek Harness's built-in Web UI in a native Android shell so you can drive your PC's Harness from the phone:

- the `dshgo-connector` host plugin keeps a reverse SSH tunnel to a relay, exposing the local DSH Web UI (default `127.0.0.1:6528`);
- the relay is protected by an access-code gate — a bare visit only shows a login page;
- the app taps **Cloud sign-in** and lands on your host page with the code already applied;
- on the same Wi‑Fi you can also just enter `http://<pc-ip>:3080`.

## 3. Overview

| Item | Value |
| --- | --- |
| App name | DSHGO |
| Package | `com.dsh.android` |
| Version | v1.3.4 (versionCode 14) |
| Platform | Android 8.0+ (minSdk 26, targetSdk 34) |
| Stack | Kotlin 1.9.24 · Jetpack Compose (Material 3) · Android WebView |
| Phone half | `app/` (Gradle project) |
| Desktop half | `dshgo-connector/` (DeepSeek Harness host-only bundle, Node.js ESM) |
| Connection | One-tap cloud login (relay + gate) or any custom Web UI URL |

## 4. Features

| Feature | Notes |
|---|---|
| One-tap cloud login | Opens your host without typing any address |
| Hidden URL | Cloud entry URL + key are hex-obfuscated; the top bar only shows "Cloud DSH · connected" |
| Custom address | Auto-prefixes `http://`, connects to any LAN DSH |
| Remembers address | Stored in `SharedPreferences` |
| File upload | Handles `<input type=file>` inside the Web UI |
| Push notifications | Foreground service polls the relay every 15 s for Capy session events |
| Deep link | `dshgo://open?url=...` jumps straight to a URL |
| Pairing code | 6-digit code shown in the DSH plugin panel; the app verifies it against the relay, then the host plugin auto-approves DSH pairing |

## 5. How it works

```mermaid
flowchart LR
  APP[DSHGO Android app] -->|one-tap cloud: gate key| RELAY[Relay<br/>gate + /__push /__pull]
  APP -->|LAN http://IP:3080| DSHWEB
  RELAY -->|127.0.0.1:20001| TUN[Reverse SSH tunnel]
  TUN -->|dshgo-connector plugin| DSHWEB[DSH Web UI<br/>127.0.0.1:6528]
```

## 6. Install

1. DeepSeek Harness running on the computer (Web UI on `6528` by default).
2. Install `dshgo-connector` into DSH on that computer (see above).
3. Install `dshgo-1.3.4.apk` on the phone.
4. Make sure the relay is reachable and the gate key matches.

## 7. Quick start

1. Read the 6-digit code in the PC's **Settings → DSHGO phone pairing** panel.
2. Open DSHGO, type the code into the **配对码** field and tap **配对**: the app checks it against the relay, opens the host page, and the host plugin auto-approves DSH's pairing request within seconds — you land straight in the workspace.
3. With a bound host you can also tap **云端直连登录** to skip typing anything; or type a LAN address into **电脑 DSH 地址** and tap **连接**.

## 8. dshgo-connector (DSH plugin)

Full docs: [dshgo-connector/README.md](dshgo-connector/README.md).

| Field | Default | Description |
| --- | --- | --- |
| `sshHost` | `134.175.134.173` | Relay host |
| `sshUser` | `administrator` | Relay SSH user |
| `sshKey` | `~/.ssh/id_ed25519_main` | SSH key used to log in to the relay |
| `remotePort` | `20001` | Port the tunnel listens on at the relay |
| `localPort` | `0` | Local DSH Web UI port; `0` auto-detects |
| `retryMs` | `5000` | Reconnect delay |
| `enabled` | `true` | Toggle the tunnel |

## 9. Configuration

```yaml
- insert:
    - id: dshgo-connector
      name: dshgo-connector
      config:
        sshHost: 134.175.134.173
        sshUser: administrator
        sshKey: "C:/Users/<you>/.ssh/id_ed25519"
        remotePort: 20001
        localPort: 0
        enabled: true
```

## 10. Relay & gate

The relay is a single Node.js file (`router.js`) that serves three things:

| Path | Method | Purpose |
| --- | --- | --- |
| `/` | GET | No cookie → access-code login page; with cookie → proxy to DSH |
| `/__gate` | POST | Validate the access code and set an HttpOnly cookie |
| `/__paircode` | GET/POST | Issue / verify a 6-digit pairing code |
| `/__push` `/__pull` | POST / GET | Key-protected session notification push/pull |

## 11. Build from source

Requirements: JDK 17, Gradle 8.7, Android SDK 34.

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

Rendering UI snapshots on the JVM (Paparazzi):

```bash
gradle recordPaparazziDebug
```

## 12. Changelog

### v1.3.9
- Relay addresses now come from dsh.hubgeek.top: both the app and the plugin fetch dshgo-relays.json on startup and walk the list, falling over to the next relay when one is unreachable (multi-IP redundancy)
- If the feed is unreachable the last cached list is used, then the built-in default
- Plugin v1.3.8: the tunnel rotates through the relay list; a short-lived exit (<15s) switches to the next relay and the list is refreshed before each start

### v1.3.8
- Optional vs forced updates: when latest.json's app.force or app.minVersion triggers, the app auto-downloads and launches the installer on startup; otherwise it shows a confirm dialog (Update now / Later)
- Silent update check runs once at startup; the manual 检查更新 button still works

### v1.3.7
- Online update: the login page's 检查更新 button reads latest.json (CNB → GitCode in China, GitHub abroad), downloads the APK and launches the installer
- The host plugin checks latest.json on start and every 6 hours, downloads the new dshgo-connector tgz and replaces itself (restart DSH to apply)
- latest.json lives at the repo root and lists all four platforms' download URLs

### v1.3.6
- Host plugin auto-approves DSH pairing requests (no click needed on the PC)
- Settings panel shows a single 6-digit pair code; the second match box and request list are gone
- App and panel both use the same 6-digit code; the app verifies it against the relay before entering
- Works on older Android WebViews (101+) via injected JS polyfills and a viewport-height fix
- Login page: 配对码 + 配对, 电脑 DSH 地址 + 连接, 云端直连登录 button below them

### v1.3.4
- Pairing-code field in the app; DSH plugin panel shows a 6-digit code
- Plugin settings panel (theme-aware, centred, tech style)

### v1.3.3
- New hand-drawn vector icon, simplified login page, gate-protected relay, hidden URL, session notifications
- `dshgo-connector` host plugin with reverse tunnel

### v1.3.1
- New icon, redesigned setup screen, relay gate, cloud entry hides the address

### v1.3.0
- Remote account login, deep link `dshgo://open?url=`, WebView caret fix

## 13. License

Triple-licensed: **GPL-3.0-or-later / Apache-2.0 / MIT** — all three apply at the same time (not a choice):

- [GPL-3.0-or-later](LICENSE-GPLv3)
- [Apache License 2.0](LICENSE-APACHE)
- [MIT License](LICENSE-MIT)

Copyright © 2026 bjtintin1986
