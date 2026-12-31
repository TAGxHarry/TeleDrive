<div align="center">

<img src="app/src/main/res/drawable-xxxhdpi/ic_launcher_art.png" alt="TeleDrive Logo" width="110" />

# TeleDrive

**Personal Unlimited Telegram Cloud Drive & AES-256 Encrypted Vault**

Use **TeleDrive** directly in your browser with zero installation, or download the native Android APK.

[![Web App](https://img.shields.io/badge/Web%20App-Live%20on%20Cloudflare-F38020?style=for-the-badge&logo=cloudflare&logoColor=white)](https://teledrive.devloper-h7.workers.dev)
[![Android APK](https://img.shields.io/badge/Download-Android%20APK%20v1.0-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/TAGxHarry/TeleDrive/releases/latest/download/TeleDrive-v1.0.apk)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#build-from-source)

</div>

---

## Quick Access

| Platform | How to Use | Link |
| :--- | :--- | :--- |
| **Web App** | Open directly in any browser (no install needed) | [**Launch TeleDrive Web**](https://teledrive.devloper-h7.workers.dev) |
| **Android APK** | Install native app on Android (`arm64-v8a`) | [**Download TeleDrive-v1.0.apk**](https://github.com/TAGxHarry/TeleDrive/releases/latest/download/TeleDrive-v1.0.apk) |
| **Releases** | View version history & release notes | [**All GitHub Releases**](https://github.com/TAGxHarry/TeleDrive/releases) |

---

## Previews

<div align="center">
<table>
  <tr>
    <td align="center"><b>Android APK Preview</b><br/><sub>Native Jetpack Compose UI (Cloud Drive &amp; Multi-Select)</sub></td>
    <td align="center"><b>Web App Preview</b><br/><sub>Browser Client (Live on Cloudflare)</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/android-preview.png" alt="TeleDrive Android APK Preview" width="260" /></td>
    <td align="center"><img src="docs/screenshots/web-app.png" alt="TeleDrive Web App Preview" width="460" /></td>
  </tr>
</table>
</div>

---

## Key Features

- **Unlimited Telegram Cloud Storage:** Organize your files into **Spaces** (`Saved Messages`, custom channels, and folders) with instant search and type filters (`All`, `Photos`, `Videos`, `Docs`).
- **AES-256 Encrypted Cloud Vault:** Password-protected vault that encrypts files client-side before upload so nothing is readable outside TeleDrive.
- **Hold & Slide Multi-Select:** Long-press and slide across files to batch select, **Copy**, **Move**, **Download**, **Star**, or **Delete** (with bottom **Undo** snackbar).
- **Resumable Transfer Manager:** Pause, Resume, and Cancel active uploads/downloads with live speed (`KB/s` / `MB/s`) and progress tracking.
- **In-App Media Preview & Open With:** Preview images, videos, and PDFs directly, or open downloaded files in external apps.
- **Cross-Device Sync & Dark Mode:** Real-time sync across devices with clean Light & Dark themes.

---

## Security & Privacy

- **100% Client-Side:** Connects directly to Telegram's official MTProto network (TDLib on Android, GramJS on Web).
- **No Middleman Server:** Your files, session, and API credentials stay on your own device and Telegram account.
- **Encrypted Vault:** Files stored in the Vault are encrypted with your password using AES-256 before leaving your device.

---

## Build from Source

1. **Clone the repository:**
   ```bash
   git clone https://github.com/TAGxHarry/TeleDrive.git
   cd TeleDrive
   ```
2. **Build the Android APK** (Android Studio or CLI with JDK 17):
   ```bash
   ./gradlew assembleRelease
   ```
3. **Sign in:** Enter your own Telegram `API ID` & `API Hash` from [my.telegram.org](https://my.telegram.org) inside the app.
