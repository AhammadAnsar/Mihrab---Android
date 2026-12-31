# Mihrab Android — Physical Device Installation Guide

**Package ID (`applicationId`):** `com.aistudio.mihrab.mhqbtr`  
**Minimum Android Version:** Android 7.0 (API 24)  
**Supported ABIs:** `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`

---

## 1. Installing via Google AI Studio (WebUSB / Install on Device)
1. Enable **Developer Options** and **USB Debugging** on the Android phone.
2. Connect the phone using a **data-capable USB cable** (avoid charge-only cables and unpowered USB hubs).
3. Close **Android Studio** and run `adb kill-server` on your computer first — **ADB and browser WebUSB cannot claim the same USB interface simultaneously** (this is the #1 cause of WebUSB hangs/timeouts).
4. Use Chrome or Edge on desktop, click **Install on Device**, select the phone in the WebUSB chooser, and tap **Allow USB Debugging** on the phone screen immediately.
5. Keep the phone screen unlocked during transfer and installation.

## 2. Installing via Android Studio / Local ADB
1. Verify the device is authorized:
   ```bash
   adb devices -l
   ```
   Confirm the status says `device` (not `unauthorized` or `offline`).
2. Install and preserve existing user data:
   ```bash
   ./gradlew :app:installDebug
   # or directly with adb:
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Launch and inspect startup logs if troubleshooting:
   ```bash
   adb shell am start -n com.aistudio.mihrab.mhqbtr/com.example.MainActivity
   adb logcat -s AndroidRuntime:E Mihrab:D SQLiteLog:E
   ```

## 3. Manual APK Sideloading on a Physical Phone
1. Transfer `app-debug.apk` (or compact `-Pmihrab.shrinkDebug=true` APK / signed `app-release.apk`) to the phone.
2. Tap the APK file and enable **Install unknown apps** for your file manager if prompted.
3. **Google Play Protect / OEM Scanner Pause:**
   - Because sideloaded debug/CI APKs are not downloaded from Google Play, Google Play Protect (and MIUI/Samsung security scanners) may scan or upload the APK before installation completes.
   - If the progress bar pauses on *Scanning* or *Installing*, tap **More details → Install anyway**, or temporarily disconnect mobile data/Wi-Fi during offline installation.
   - For slow networks or low-end phones, build the compact single-DEX debug APK (`./gradlew :app:assembleDebug -Pmihrab.shrinkDebug=true`, ~5.2 MB) or a properly signed release APK (~2 MB).

## 4. Handling Signature Conflicts Without Losing Data
If you see **`INSTALL_FAILED_UPDATE_INCOMPATIBLE`** or **"App not installed as package conflicts with an existing package"**, the APK you are installing was signed with a **different keystore** than the copy already on the phone (for example: switching from a Google AI Studio debug APK to a local Android Studio debug APK or a GitHub Actions CI debug APK).

**NEVER uninstall the existing app before backing up your mosque data!** Follow this zero-data-loss procedure:
1. Open the currently installed **Mihrab** app and log in as **Owner/Admin**.
2. Go to **More (`আরও`) → Backup & Restore (`ব্যাকআপ ও পুনরুদ্ধার`)**.
3. Tap **Export Encrypted Backup** and save the `.mihrab-backup` file to Downloads/Drive/USB with a memorable passphrase (at least 6 characters).
4. Verify the backup file size is non-zero in your phone's Files app.
5. Uninstall the old Mihrab build from Android Settings.
6. Install the new APK.
7. On the first-run setup screen, choose **Restore from Backup (`ব্যাকআপ থেকে পুনরুদ্ধার করুন`)**, select your `.mihrab-backup` file, enter the passphrase, and confirm the preview totals. All financial entries, funds, members, and schedules are restored intact.
