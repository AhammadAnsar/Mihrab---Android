# Mihrab Android — Troubleshooting Guide

## 1. Google AI Studio "Install on Device" (WebUSB) Issues

| Symptom | Likely Cause | Fix |
| :--- | :--- | :--- |
| Hangs on "Connecting" or "Installing" indefinitely | Local **ADB server** or **Android Studio** is holding the phone's USB debugging interface, blocking Chrome WebUSB. | Close Android Studio, run `adb kill-server` in terminal, unplug & replug the USB cable, and retry WebUSB in Chrome/Edge. |
| Timeout during APK upload or install | Charge-only cable, screen locked before RSA prompt accepted, or Play Protect cloud scanning delay. | Use a data-rated USB cable, keep the phone screen unlocked, accept **Allow USB Debugging**, and tap **More details → Install anyway** if Play Protect prompts. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Phone already has Mihrab installed from a different signing keystore (e.g. local Android Studio or CI APK). | **Export an encrypted `.mihrab-backup` first** from inside the installed app, then uninstall the old copy, install the new APK, and restore the backup. |

---

## 2. Android Studio & ADB Installation Errors

| Error Code / Message | Cause | Resolution |
| :--- | :--- | :--- |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Different debug or release signing certificate than existing installed package. | Back up inside Mihrab (`More → Backup & Restore`), uninstall old APK, reinstall, and restore backup. |
| `INSTALL_FAILED_VERSION_DOWNGRADE` | Attempting to install a lower `versionCode` over a newer build. | Increment `versionCode` in `app/build.gradle.kts` or install a build with equal/higher `versionCode`. |
| `INSTALL_FAILED_INSUFFICIENT_STORAGE` | Device internal storage is critically low. | Free at least 100 MB on device storage and retry. |
| `INSTALL_FAILED_OLDER_SDK` | Device runs Android 6.0 (API 23) or older (`minSdk = 24`). | Mihrab requires Android 7.0 (API 24) or higher. |
| `INSTALL_PARSE_FAILED_NO_CERTIFICATES` | Corrupted or unsigned APK file. | Re-run `./gradlew :app:assembleDebug` and verify with `apksigner verify --verbose app/build/outputs/apk/debug/app-debug.apk`. |
| `device unauthorized` in `adb devices` | USB debugging RSA prompt was not accepted on phone. | Revoke USB debugging authorizations in Developer Options, reconnect USB, and tap **Always allow**. |

---

## 3. Gradle Sync & Build Issues in Android Studio

| Symptom | Cause | Resolution |
| :--- | :--- | :--- |
| `Unsupported class file major version` / JDK mismatch | Android Studio Gradle JDK is set to JDK 11 or 17 instead of JDK 21. | Set **Gradle JDK = 21** in Android Studio Settings → Build Tools → Gradle. |
| `Failed to find target with hash string 'android-36'` | Android SDK Platform 36 is not installed locally. | Open Android Studio **SDK Manager** and install **Android SDK Platform 36** and **Build-Tools 36.0.0**. |
| `Release signing credentials are incomplete` | Running `assembleRelease` / `bundleRelease` without `KEYSTORE_PATH` / `my-upload-key.jks`, `STORE_PASSWORD`, or `KEY_PASSWORD`. | Provide authorized production signing credentials via environment variables (see `docs/BUILD-GUIDE.md`). Never use `debug.keystore` for production. |
| Wrapper download timeout on slow network | Network hiccup fetching Gradle 9.3.1 distribution. | `gradle-wrapper.properties` now uses `networkTimeout=60000` (60s). Retry once network stabilizes. |

---

## 4. Runtime & Database Diagnostics
- **Startup Error Screen ("অ্যাপ চালু করতে সমস্যা হয়েছে"):** Tap **আবার চেষ্টা করুন (Retry)** to re-trigger Room database bootstrap. Never clear app data before checking whether a `.mihrab-backup` exists.
- **Android 7.0 / 7.1 (API 24–25) Password/Backup:** `PasswordHasher` automatically uses its RFC 2898 `HmacSHA256` fallback on API 24–25, producing bit-for-bit identical hashes and AES-256-GCM backup keys as Android 8+ (API 26–36).
- **Collecting Crash Logs via ADB:**
  ```bash
  adb logcat -d -s AndroidRuntime:E SQLiteLog:E System.err:W > mihrab-logcat.txt
  ```
