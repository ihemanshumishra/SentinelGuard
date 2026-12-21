<div align="center">

<img src="docs/assets/social-preview.jpg" alt="SentinelGuard — Open-Source Android Security, Malware Scanner & Smart Permission Auditor" width="100%" />

# SentinelGuard

**Open-source, non-root Android Security Scanner, Malware/Ransomware Detector & Smart Permission Auditor**

Built with **Kotlin**, **Jetpack Compose**, and **Material 3** — zero mock data, 100% real Android system APIs, on-device privacy first.

<p>
  <a href="https://github.com/ihemanshumishra/SentinelGuard/releases/download/v1.0.0/SentinelGuard.apk">
    <img src="https://img.shields.io/badge/Download_APK-v1.0.0-00E676?style=for-the-badge&logo=android&logoColor=white" alt="Download SentinelGuard APK v1.0.0" />
  </a>
  <a href="https://github.com/ihemanshumishra/SentinelGuard/releases/latest">
    <img src="https://img.shields.io/github/v/release/ihemanshumishra/SentinelGuard?style=for-the-badge&color=00E5FF" alt="Latest Release" />
  </a>
  <a href="INSTALL.md">
    <img src="https://img.shields.io/badge/Install_Guide-EN_%7C_HI-192235?style=for-the-badge" alt="Installation Guide English & Hindi" />
  </a>
</p>

<p>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="MIT License" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B_(API_26--34)-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <a href="https://github.com/ihemanshumishra/SentinelGuard/stargazers"><img src="https://img.shields.io/github/stars/ihemanshumishra/SentinelGuard?style=social" alt="GitHub Stars" /></a>
</p>

**[⬇ Direct APK Download (v1.0.0)](https://github.com/ihemanshumishra/SentinelGuard/releases/download/v1.0.0/SentinelGuard.apk)** • **[📖 Full Install Guide (EN/HI)](INSTALL.md)** • **[🐛 Report Bug](https://github.com/ihemanshumishra/SentinelGuard/issues)** • **[🤝 Contributing](CONTRIBUTING.md)**

</div>

---

## Visual Overview

<div align="center">
  <img src="docs/assets/app-showcase.jpg" alt="SentinelGuard UI Overview — Threat Scanner, Security Score Dashboard, and Smart Permission Auditor" width="100%" />
  <sub><em>Visual overview illustrating SentinelGuard's dark cybersecurity Material 3 interface: Threat Scanner, Security Score Dashboard, and Smart Permission Auditor.</em></sub>
</div>

---

## Why SentinelGuard?

Most Android "antivirus" apps hide behind subscriptions, show noisy fake junk warnings, or upload device data to the cloud. **SentinelGuard** is a transparent, open-source, **non-root Android security auditor** that tells you *exactly* why an app is flagged using real OS signals — all locally on your phone.

| Capability | SentinelGuard | Typical Free Cleaners |
|---|---|---|
| Real Android API checks (no fake/mock scores) | ✅ 100% Real APIs | ❌ Often inflated warnings |
| Smart Permission Necessity ("Is it needed?") | ✅ Category-based matrix | ❌ Rarely explained |
| Active Hijack Detection (Admin / Accessibility / Overlay) | ✅ Full live check | ⚠️ Limited |
| APK SHA-256 + Debug Certificate Detection | ✅ Built-in | ❌ No |
| Storage Dropper & Ransomware Extension Scanner | ✅ Depth-4 real scan | ❌ Ads / upsells |
| VirusTotal Hash Check (No API key required via browser) | ✅ Direct + API v3 | ❌ Paid |
| Open Source & Ad-Free | ✅ MIT License | ❌ Closed + Ads |

---

## Core Modules & Features

### 1. Smart Permission Necessity Engine
- Audits every installed user app and updated system app (toggle in Settings to include all system apps).
- Classifies apps via `ApplicationInfo.category` + package/label heuristics (Calculator, Flashlight, Wallpaper, PDF/Document, Utility/Cleaner, Game, Media/Photo, Social/Messaging, Banking/Finance, Shopping, Browser, Productivity, System).
- Evaluates actually **granted** dangerous & special permissions (`CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `READ_CONTACTS`, `MANAGE_EXTERNAL_STORAGE`, `SYSTEM_ALERT_WINDOW`, `REQUEST_INSTALL_PACKAGES`, `BIND_ACCESSIBILITY_SERVICE`, `BIND_DEVICE_ADMIN`).
- Labels every granted permission as **NECESSARY**, **QUESTIONABLE**, or **UNNECESSARY / SUSPICIOUS** with a plain 1-line reason.

### 2. Malware, Ransomware & Spyware Deep Scanner
Calculates a transparent **0–100 Risk Score** per app using real device indicators:
- **Sideload Detection:** Uses `InstallSourceInfo` (API 30+) / `getInstallerPackageName` to flag apps installed outside Google Play and major OEM stores.
- **Active Hijack Privileges:** Flags active **Device Admins**, **Accessibility Services**, **Notification Listeners**, and **Screen Overlay** grants.
- **Dangerous Combo Heuristics:** Flags toxic combinations (e.g., Sideloaded + Accessibility/Overlay/Device Admin, SMS + Boot Completed + Background Location, Banking Trojan combos).
- **Certificate & Integrity Check:** Computes streaming **SHA-256** from `ApplicationInfo.sourceDir` and flags debug-signed APKs (`CN=Android Debug`).
- **Hidden / Iconless Apps:** Detects user-installed apps with no launcher icon.
- **Optional VirusTotal API v3 Integration:** Paste a free VirusTotal API key (stored locally via `EncryptedSharedPreferences`) with built-in free-tier rate limiting (4 req/min). No key? Tap **Check on VirusTotal** to open `https://www.virustotal.com/gui/file/{sha256}` directly in your browser.

### 3. Resource-First Privacy Auditor
- Switch between **By App (Unnecessary First)** and **By Resource** (Camera, Microphone, Location FG/BG, SMS, Call Logs, Contacts, All Files, Overlay, Install Unknown Apps, Accessibility, Device Admin, Notification Listener).
- Shows exact counts (e.g., how many apps hold Microphone access and how many are flagged Unnecessary).
- Displays **last-active timestamps** (`UsageStatsManager`) and **Battery Optimization whitelist** status (`PowerManager.isIgnoringBatteryOptimizations`).

### 4. Storage & Dropper File Scanner
- Guided `MANAGE_EXTERNAL_STORAGE` flow.
- Scans `/Downloads`, `Documents`, and common external storage folders (depth limit 4) for:
  - Leftover `.apk`, `.xapk`, `.apks`, `.dex`, `.so`, `.sh` files
  - Hidden executable dotfiles (starting with `.`)
  - Ransomware-style encrypted extensions (`.locked`, `.enc`, `.crypt`, `.encrypted`, etc.)
- Shows file path, size, copyable **SHA-256** hash, and direct delete with confirmation dialog.

### 5. Direct Action Controls & Audit Report Export
- 1-click actions per app: **App Info**, **Uninstall**, **Device Admin Settings**, **Accessibility Settings**, **Notification Access**, **Copy SHA-256**, and **Check on VirusTotal**.
- **Export Full Security Report** in readable **Plain Text** or structured **JSON** via the Android Share Sheet.

---

## Installation Guide

See the complete step-by-step guide (including troubleshooting & Hindi quick guide) in **[INSTALL.md](INSTALL.md)**.

### Quick Install on Android Phone (Recommended)
1. Download **[SentinelGuard.apk (v1.0.0)](https://github.com/ihemanshumishra/SentinelGuard/releases/download/v1.0.0/SentinelGuard.apk)** *(16.07 MB • SHA-256: `971515771a9eae2bfb7a31f925a82a3d5ecf64f6b2df91e876a1cc87347898b9`)*.
2. Tap the downloaded APK on your phone → enable **Install unknown apps** if prompted → tap **Install**. *(If Play Protect shows an unrecognized developer warning, that is normal for self-compiled open-source debug APKs.)*
3. **Enable 2 Audit Permissions:** Open the **Storage** tab inside SentinelGuard and turn ON:
   - **All Files Access** (scans `/Downloads` and external storage for droppers/APKs)
   - **Usage Access** (shows when risky apps were last active)
4. Go to **Dashboard → Run Full Deep Scan**.
5. Check **Threats** tab filters: **Sideloaded** and **Active Admin/Accessibility**.

### Install via ADB (USB Debugging)
```bash
adb devices
adb install -r SentinelGuard.apk
```

---

## Build From Source

### Prerequisites
- **JDK 17** (`JAVA_HOME` configured)
- **Android SDK** (`platforms/android-34`, `build-tools/34.0.0`, `platform-tools`)

```bash
git clone https://github.com/ihemanshumishra/SentinelGuard.git
cd SentinelGuard

# Create local.properties with your Android SDK path:
# Windows: sdk.dir=C:/Users/<User>/AppData/Local/Android/Sdk
# macOS:   sdk.dir=/Users/<User>/Library/Android/sdk
# Linux:   sdk.dir=/home/<User>/Android/Sdk

# Compile debug APK
./gradlew assembleDebug        # macOS / Linux
.\gradlew.bat assembleDebug    # Windows
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## Tech Stack & Project Structure
- **Language:** Kotlin 1.9.24 • **UI:** Jetpack Compose (BOM `2024.06.00`) + Material 3
- **Concurrency:** Kotlin Coroutines & StateFlow • **Storage:** `EncryptedSharedPreferences`
- **SDK:** `minSdk = 26` (Android 8.0+), `targetSdk = 34`, `compileSdk = 34`
- **Build:** Gradle 8.7 + AGP 8.5.2 (JDK 17)

```text
SentinelGuard/
├── app/src/main/java/com/sentinelguard/app/
│   ├── MainActivity.kt
│   ├── auditor/PermissionNecessityEngine.kt
│   ├── data/{Models.kt, SecurePrefs.kt, VirusTotalClient.kt}
│   ├── scanner/{AppSecurityScanner.kt, ReportExporter.kt}
│   ├── storage/StorageDropperScanner.kt
│   └── ui/{MainViewModel.kt, SentinelGuardApp.kt, components/, screens/, theme/}
├── docs/assets/{social-preview.jpg, app-showcase.jpg}
├── INSTALL.md          # Full English + Hindi install guide
├── CONTRIBUTING.md     # Contribution guidelines
├── SECURITY.md         # Security & privacy policy
└── LICENSE             # MIT License
```

---

## Privacy, Disclaimer & License
- **100% Local Scans:** No app lists, permissions, or files leave your device. Only the file's SHA-256 hash is sent if you explicitly trigger a **VirusTotal API v3** lookup.
- **Disclaimer:** Heuristic flags are auditing signals — always verify before uninstalling system or critical apps.
- **Author:** [@ihemanshumishra](https://github.com/ihemanshumishra)
- **License:** [MIT License](LICENSE) — free to use, modify, and distribute with attribution.

---

<div align="center">
  <sub>If SentinelGuard helped audit your Android phone, consider giving this repo a ⭐ on GitHub!</sub><br />
  <sub><em>Topics: android-security • malware-scanner • ransomware-protection • permission-auditor • apk-scanner • virustotal • non-root • kotlin • jetpack-compose • cybersecurity • open-source</em></sub>
</div>
