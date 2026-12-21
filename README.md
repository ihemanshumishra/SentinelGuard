# SentinelGuard

An open-source, non-root **Android Security, Malware/Ransomware Scanner, and Smart Permission Auditor** built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

Every scan, risk score, permission audit, certificate check, and storage inspection runs directly against real Android system APIs on the device — **no mock or dummy data**.

> **Author & Maintainer:** [@ihemanshumishra](https://github.com/ihemanshumishra)  
> **License:** [MIT License](LICENSE)

---

## Features

### 1. Smart Permission Necessity Engine
- Inspects installed user apps and updated system apps (with a toggle in Settings to include all system apps).
- Classifies apps using `ApplicationInfo.category` + keyword heuristics (Calculator, Flashlight, Wallpaper, PDF/Document, Utility/Cleaner, Game, Media/Photo, Social/Messaging, Banking/Finance, Shopping, Browser, Productivity, System).
- Evaluates granted dangerous & special permissions (`CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `READ_CONTACTS`, `MANAGE_EXTERNAL_STORAGE`, `SYSTEM_ALERT_WINDOW`, `REQUEST_INSTALL_PACKAGES`, `BIND_ACCESSIBILITY_SERVICE`, `BIND_DEVICE_ADMIN`).
- Labels each granted permission as **NECESSARY**, **QUESTIONABLE**, or **UNNECESSARY / SUSPICIOUS** with a plain 1-line explanation.

### 2. Malware, Ransomware & Spyware Deep Scanner
Calculates a transparent **0–100 Risk Score** per app using real device signals:
- **Sideload Detection:** Uses `InstallSourceInfo` (API 30+) / `getInstallerPackageName` to flag apps installed outside Google Play and major OEM stores.
- **Active Hijack Privileges:** Flags active **Device Admins**, **Accessibility Services**, **Notification Listeners**, and **Screen Overlay** grants.
- **Dangerous Combo Heuristics:** Detects high-risk combinations (e.g., Sideloaded + Accessibility/Overlay/Device Admin, SMS + Boot Completed + Background Location, Banking Trojan combos).
- **Certificate & Integrity Check:** Computes streaming **SHA-256** of the APK (`ApplicationInfo.sourceDir`) and flags debug-signed APKs (`CN=Android Debug`).
- **Hidden / Iconless Apps:** Detects user-installed apps with no launcher icon.
- **Optional VirusTotal API v3 Integration:** Paste a free VirusTotal API key (stored locally with `EncryptedSharedPreferences`) to query hashes with automatic free-tier rate limiting (4 req/min). No API key? You can still open `https://www.virustotal.com/gui/file/{sha256}` directly in your browser.

### 3. Resource-First Privacy Auditor
- Switch between **By App (Unnecessary First)** and **By Resource** (Camera, Microphone, Location FG/BG, SMS, Call Logs, Contacts, All Files, Overlay, Install Unknown Apps, Accessibility, Device Admin, Notification Listener).
- Shows exact counts (e.g., how many apps hold Microphone access and how many are flagged Unnecessary).
- Displays **last-active timestamps** (`UsageStatsManager`) and **Battery Optimization whitelist** status (`PowerManager.isIgnoringBatteryOptimizations`).

### 4. Storage & Dropper File Scanner
- Guided `MANAGE_EXTERNAL_STORAGE` access flow.
- Scans `/Downloads`, `Documents`, and common external storage folders (depth limit 4) for:
  - Leftover `.apk`, `.xapk`, `.apks`, `.dex`, `.so`, `.sh` files
  - Hidden executable dotfiles (starting with `.`)
  - Ransomware-style encrypted extensions (`.locked`, `.enc`, `.crypt`, `.encrypted`, etc.)
- Displays path, size, SHA-256 hash (copyable), and direct delete with confirmation dialog.

### 5. Direct Action Controls & Audit Report Export
- 1-click buttons per app for **App Info**, **Uninstall**, **Device Admin Settings**, **Accessibility Settings**, **Notification Access**, **Copy SHA-256**, and **Check on VirusTotal**.
- **Export Full Security Report** in readable **Plain Text** or structured **JSON** via the Android Share Sheet.

---

## Tech Stack
- **Language:** Kotlin 1.9.24
- **UI:** Jetpack Compose (BOM `2024.06.00`) + Material 3 (Dark cybersecurity theme)
- **Concurrency:** Kotlin Coroutines & StateFlow
- **Security Storage:** `androidx.security:security-crypto` (`EncryptedSharedPreferences`)
- **SDK:** `minSdk = 26` (Android 8.0+), `targetSdk = 34`, `compileSdk = 34`
- **Build System:** Gradle 8.7 + Android Gradle Plugin 8.5.2 (JDK 17)

---

## Project Structure

```text
SentinelGuard/
├── app/src/main/java/com/sentinelguard/app/
│   ├── MainActivity.kt
│   ├── auditor/
│   │   └── PermissionNecessityEngine.kt
│   ├── data/
│   │   ├── Models.kt
│   │   ├── SecurePrefs.kt
│   │   └── VirusTotalClient.kt
│   ├── scanner/
│   │   ├── AppSecurityScanner.kt
│   │   └── ReportExporter.kt
│   ├── storage/
│   │   └── StorageDropperScanner.kt
│   └── ui/
│       ├── MainViewModel.kt
│       ├── SentinelGuardApp.kt
│       ├── components/CommonComponents.kt
│       ├── screens/
│       │   ├── AppDetailDialog.kt
│       │   ├── DashboardScreen.kt
│       │   ├── PermissionsScreen.kt
│       │   ├── StorageSettingsScreen.kt
│       │   └── ThreatsScreen.kt
│       └── theme/Theme.kt
├── LICENSE
├── CONTRIBUTING.md
├── SECURITY.md
└── README.md
```

---

## Installation Guide

See the complete step-by-step guide (including troubleshooting & Hindi quick guide) in **[INSTALL.md](INSTALL.md)**.

### Quick Install on Android Phone (Recommended)
1. Download the latest `SentinelGuard.apk` from the **[Releases](../../releases)** page.
2. Tap the downloaded APK on your phone. If prompted, enable **Install unknown apps** for your browser or file manager.
3. Tap **Install** and open **SentinelGuard**. *(If Google Play Protect warns about an unrecognized developer, that is expected for self-compiled open-source debug APKs — tap **More details → Install anyway** only if you trust the source or built it yourself.)*
4. **Enable 2 Required Audit Permissions:** Open the **Storage** tab inside SentinelGuard and grant:
   - **All Files Access** (so the Storage & Dropper Scanner can inspect `/Downloads` and external storage)
   - **Usage Access** (so the app can show when risky apps were last active)
5. Go to **Dashboard → Run Full Deep Scan**.

### Install via ADB (USB Debugging)
```bash
adb devices
adb install -r SentinelGuard.apk
```

---

## Getting Started (Build From Source)

### Prerequisites
- **JDK 17** (`JAVA_HOME` configured)
- **Android SDK** (`platforms/android-34`, `build-tools/34.0.0`, `platform-tools`)

### Build Debug APK
```bash
git clone https://github.com/ihemanshumishra/SentinelGuard.git
cd SentinelGuard

# Add your local SDK path in local.properties (do not commit this file)
# Windows example: sdk.dir=C\:\\Users\\<User>\\AppData\\Local\\Android\\Sdk
# macOS/Linux example: sdk.dir=/Users/<User>/Library/Android/sdk

# Build APK
./gradlew assembleDebug        # macOS / Linux
.\gradlew.bat assembleDebug    # Windows
```
The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## First-Run Testing Checklist
1. Install `app-debug.apk` on your Android device.
2. Open the **Storage** tab and enable **All Files Access** and **Usage Access** so storage scanning and last-active checks work completely.
3. On the **Dashboard** tab, tap **Run Full Deep Scan**.
4. Open the **Threats** tab and check the **Sideloaded** and **Active Admin/Accessibility** filters — high-risk apps appear at the top.
5. *(Optional)* Tap any flagged app and select **Check on VirusTotal** to open its SHA-256 report directly in the browser (no API key required), or add your free VirusTotal API v3 key in **Storage**.

---

## Privacy & Permissions Notice
- SentinelGuard performs all app, permission, certificate, and storage scans **locally on your device**.
- No data is transmitted to any external server unless you explicitly trigger a **VirusTotal API v3** lookup (which sends only the file's SHA-256 hash, never the APK or personal data).
- Your optional VirusTotal API key is encrypted on-device using Android Keystore + `EncryptedSharedPreferences`.

## Disclaimer
SentinelGuard is an auditing and heuristic threat-detection tool designed to help users review app risks and permissions. Heuristic flags do not guarantee an app is malicious — always verify before uninstalling system or critical apps.

## License
Released under the [MIT License](LICENSE). Copyright © 2026 [@ihemanshumishra](https://github.com/ihemanshumishra).
