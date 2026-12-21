# SentinelGuard — Installation & Setup Guide

Complete step-by-step instructions to install **SentinelGuard** properly on your Android device (Android 8.0 / API 26 or newer).

---

## Method 1: Install APK Directly on Phone (Recommended)

1. **Download the APK**
   - Go to the repository's **Releases** page and download the latest `SentinelGuard.apk` (v1.0.0+).
   - Or verify the file hash before installing if a SHA-256 checksum is listed on the release notes.

2. **Allow Installation from Your Browser / File Manager**
   - Open your **Downloads** folder on the phone and tap `SentinelGuard.apk`.
   - If Android displays *"For your security, your phone is not allowed to install unknown apps from this source"*:
     - Tap **Settings → Allow from this source → Go back**.

3. **Install the App**
   - Tap **Install**.
   - If **Google Play Protect** shows *"Unrecognized app developer"*, this is normal for open-source APKs signed locally rather than via Google Play. Only proceed (**More details → Install anyway**) if you downloaded it from this official repository or compiled it from source yourself.

---

## Method 2: Install Using ADB (From PC/Laptop)

1. On your Android phone: **Settings → About phone → Tap "Build number" 7 times** to enable Developer Options.
2. Open **Settings → Developer options → Enable USB debugging**.
3. Connect your phone via USB cable and approve the RSA debugging prompt on your phone.
4. Run on your PC:
   ```bash
   adb devices
   adb install -r SentinelGuard.apk
   ```

---

## Method 3: Build & Install From Source

### Prerequisites
- **JDK 17** (`JAVA_HOME` configured)
- **Android SDK** (`platforms/android-34`, `build-tools/34.0.0`, `platform-tools`)

### Commands
```bash
git clone https://github.com/ihemanshumishra/SentinelGuard.git
cd SentinelGuard
```
Create a `local.properties` file in the root folder pointing to your Android SDK:
- **Windows:** `sdk.dir=C:/Users/<YourUser>/AppData/Local/Android/Sdk`
- **macOS:** `sdk.dir=/Users/<YourUser>/Library/Android/sdk`
- **Linux:** `sdk.dir=/home/<YourUser>/Android/Sdk`

Then compile:
```bash
# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## Mandatory Post-Install Setup (First Run)

1. **Open SentinelGuard → Go to the `Storage` tab.**
2. **Grant `All Files Access`:**
   - Tap **Enable** next to *All Files Access* → toggle **Allow access to manage all files** ON → press Back.
   - *Why?* Allows scanning `/Downloads`, `Documents`, and storage folders for leftover APKs, hidden executables, and ransomware extensions.
3. **Grant `Usage Access`:**
   - Tap **Enable** next to *Usage Access* → select **SentinelGuard** → toggle **Permit usage access** ON → press Back.
   - *Why?* Lets the auditor display when risky or privileged apps were last active.
4. **Run Your First Scan:**
   - Go to **Dashboard** → tap **Run Full Deep Scan**.
5. **Review High-Risk Findings:**
   - Go to **Threats** tab and check the **Sideloaded** and **Active Admin/Accessibility** filter chips first.
   - Critical apps appear at the top with a red badge and risk score.
6. **Optional VirusTotal Verification:**
   - Tap any flagged app → tap **Check on VirusTotal** to open its SHA-256 report directly in your browser (**no API key required**).
   - Or paste a free VirusTotal API v3 key in the **Storage** tab (encrypted locally via `EncryptedSharedPreferences`; 4 req/min rate limit enforced automatically).

---

## Troubleshooting

- **"App not installed" / signature mismatch:** Uninstall any older copy of SentinelGuard signed with a different key, then install the new APK.
- **Permissions still show red after enabling:** Return directly to SentinelGuard; status refreshes automatically on resume. If needed, close and reopen the app.
- **Android 13/14 Restricted Settings prompt:** SentinelGuard does *not* request Accessibility or Notification Listener permissions for itself. Only All Files Access and Usage Access are needed.
- **Want to verify APK integrity on Windows PowerShell:**
  ```powershell
  Get-FileHash SentinelGuard.apk -Algorithm SHA256
  ```

---

## हिंदी क्विक इंस्टॉलेशन गाइड (Hindi Quick Guide)

1. **Releases** पेज से `SentinelGuard.apk` डाउनलोड करके फोन में टैप करें।
2. यदि **Install unknown apps** की अनुमति मांगे, तो **Settings → Allow from this source** ऑन करें और **Install** दबाएं।
3. ऐप खोलने के बाद **Storage** टैब से ये **2 परमिशन** ऑन करें:
   - **All Files Access** (ताकि स्टोरेज और Downloads में मौजूद संदिग्ध APK/फ़ाइलों की जांच हो सके)
   - **Usage Access** (ताकि संदिग्ध ऐप्स की आखिरी एक्टिविटी समय दिख सके)
4. **Dashboard** टैब पर जाकर **Run Full Deep Scan** चलाएं।
5. स्कैन के बाद **Threats** टैब में **Sideloaded** और **Active Admin/Accessibility** फिल्टर चेक करें।
6. किसी भी संदिग्ध ऐप पर क्लिक करके बिना API Key के भी **Check on VirusTotal** बटन से सीधे 70+ एंटीवायरस का रिजल्ट ब्राउज़र में देख सकते हैं।
