# Mihrab Android — QA & Verification Report

**Application:** Mihrab (`com.aistudio.mihrab.mhqbtr`)  
**Verification Date:** 2026-12-31  
**Build Environment:** Linux Cloud Build Container (JDK 21.0.13.1 Temurin, Gradle 9.3.1, AGP 9.1.1, Kotlin 2.4.21, KSP 2.3.14, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`, Build-Tools `36.0.0`)

---

## 1. Master Verification Status Matrix

| Check | Command / Evidence | Result | Status |
| :--- | :--- | :--- | :---: |
| Gradle Wrapper (`gradlew` + `gradlew.bat` + JAR) | `./gradlew --version`, `ls -la gradlew*` | Gradle 9.3.1, JDK 21, `gradlew` `0755`, `gradlew.bat` restored (2,896 B) | **PASS** |
| Dependency Resolution (`debugRuntimeClasspath`) | `./gradlew :app:dependencies` | Clean offline tree; zero Firebase/internet/API-key deps | **PASS** |
| Debug APK Build & Profile | `./gradlew :app:assembleDebug --stacktrace --profile` | `app-debug.apk` built (**13.0 MB** / 13,632,721 B), v2 signed; up-to-date rebuild **1s** (config cache reused) | **PASS** |
| Release Signing Guard (No Secrets) | `./gradlew :app:verifyReleaseSigning` | Fails fast with actionable missing-credential error; never falls back to debug | **PASS** |
| Release R8 Minification | `./gradlew :app:minifyReleaseWithR8` | Single `classes.dex` (**3.4 MB** uncompressed, ~2 MB APK) | **PASS** |
| Room Schema Export | `app/schemas/.../MihrabDatabase/2.json` | Exported 99 KB v2 schema covering all 29 tables | **PASS** |
| Unit & Robolectric Tests | `./gradlew :app:testDebugUnitTest --stacktrace` | **29 tests run, 29 passed, 0 failed, 0 skipped, 0 errors** | **PASS** |
| Instrumented Test Compilation | `./gradlew :app:compileDebugAndroidTestKotlin` | Compiles cleanly with Compose + Room + Crypto assertions | **PASS** |
| Android Lint Static Analysis | `./gradlew :app:lintDebug --stacktrace` | **0 Fatal, 0 Error, 25 Warning** (down from 60; 0 code/manifest/resource warnings) | **PASS** |
| Physical Device / Emulator `adb install` | `adb devices -l`, `:app:installDebug` | No Android emulator or ADB runtime exists in the cloud build container | **BLOCKED** |
| On-Device Instrumented Execution | `./gradlew :app:connectedDebugAndroidTest` | Requires connected physical device or local AVD | **NOT TESTED** |
| Signed Production Release APK | `./gradlew :app:assembleRelease` | Requires authorized production `my-upload-key.jks` + `STORE_PASSWORD` + `KEY_PASSWORD` | **BLOCKED** |

---

## 2. Build Performance & Debug APK Size Comparison

| Metric | Original Baseline (`docs/qa-report.md`) | Prior Debug-R8 Experiment | Current Default Debug | Current Optional `-Pmihrab.shrinkDebug=true` |
| :--- | :---: | :---: | :---: | :---: |
| **Debug APK Size** | ~21 MB | 5.2 MB | **13.0 MB** (38% smaller than baseline) | **5.2 MB** (single DEX) |
| **Debug Minify Overhead** | None | `minifyDebugWithR8` (~1m 47s cold) | **None** (`isMinifyEnabled = false`) | Opt-in only |
| **Incremental / Up-to-Date Build** | Unmeasured | Slow R8 re-run on code edits | **1s** up-to-date / **2–4s** incremental test edit (Config Cache reused) | Opt-in only |
| **Resources (`resources.arsc`)** | ~481 KB (80+ locales) | 20 KB (`bn`, `en`, `ar`) | Filtered to `bn`, `en`, `ar` | 20 KB (`bn`, `en`, `ar`) |
| **APK Signature Verification** | v2 | v2 (`apksigner verify` PASS) | v2 (`apksigner verify` PASS, 1 signer) | v2 (`apksigner verify` PASS) |

---

## 3. Automated Test Suite Results (`29 / 29 PASSED`)

| Test Suite | Tests | Passed | Failed | Scope Verified |
| :--- | :---: | :---: | :---: | :--- |
| `com.example.MihrabDomainTest` | 9 | 9 | 0 | Minor-unit integer math, Bangla/Arabic digits, `MosqueDateValidator` leap/month-end rules, RBAC split report matrix, CSV formula neutralization, bounded SAF stream reader, `PasswordHasher` salted verification, **RFC PBKDF2-HMAC-SHA256 vectors + API 24–25 `HmacSHA256` fallback bit-for-bit parity with JDK `SecretKeyFactory`** |
| `com.example.MihrabDatabaseAndServicesRobolectricTest` | 11 | 11 | 0 | Opening balance vs transfer non-inflation, Committee aggregate-only report isolation, competing restricted-fund approval guard, guarded backup restore & per-entry unbalanced rejection, period-bounded reports & multi-page Bangla PDF layout, invalid calendar/account-type rejection, contribution idempotency & module enforcement, `LockUserItem` DTO & password rotation & Welfare lifecycle & returned-entry resubmit, Room `MIGRATION_1_2` backfill & full `RoomOpenDelegate.onValidateSchema()` v1→v2 upgrade, Display Studio persistence |
| `com.example.MihrabEndToEndRobolectricTest` | 6 | 6 | 0 | Fresh launch reaches `FirstRunSetupScreen` without hanging, `MainActivity` recreation/rotation & `AppContainer` singleton preservation, offline manifest zero-network/storage permission enforcement, end-to-end setup → donation → expense → maker-checker approval → balance verification → wrong/valid login → lock, language (`bn`/`en`/`ar` RTL) + dark theme + easy mode DataStore persistence, cross-API `BackupCrypto` key parity |
| `com.example.ExampleRobolectricTest` | 2 | 2 | 0 | App context resources & `MainActivity` Compose smoke launch |
| `com.example.ExampleUnitTest` | 1 | 1 | 0 | Baseline JVM test runner sanity |

---

## 4. Android Lint Breakdown (`60 → 25` Warnings, `0` Errors)
- **Resolved (36 warnings eliminated):**
  - `RedundantLabel` x1 (`AndroidManifest.xml`)
  - `UseKtx` x1 (`ReportExporter.kt` now uses `Canvas.withTranslation`)
  - `ModifierParameter` x7 (`MihrabPrimitives.kt`)
  - `UnusedResources` x12 (`colors.xml`, `strings.xml`)
  - `GradleDependency` / `NewerVersionAvailable` x15 (removed unused third-party catalog entries)
- **Remaining 25 non-blocking warnings (documented intentionally):**
  - `OldTargetApi` x1 — intentional stable `targetSdk = 36` alignment so GitHub Actions CI, Android Studio, and Google AI Studio all resolve published `platforms;android-36` + `build-tools;36.0.0`.
  - `GradleDependency` x12, `NewerVersionAvailable` x5, `AndroidGradlePluginVersion` x2 — pinned to the tested, mutually compatible AGP 9.1.1 / Kotlin 2.4.21 / Room 2.7.0 / Compose BOM 2026.06.01 toolchain.
  - `IconLauncherShape` x5 — legacy API 24–25 square PNG fallbacks (`mipmap-*/ic_launcher.png`); Android 8+ (API 26+) renders the adaptive & monochrome vectors in `mipmap-anydpi-v26/`.

---

## 5. Required Local On-Device Verification Checklist (Before Any Release)
Because this cloud container has no ADB or emulator, execute on a real Android device or local AVD (recommended: API 24/25 + API 34+):
1. `adb devices -l`
2. `./gradlew :app:installDebug`
3. `./gradlew :app:connectedDebugAndroidTest`
4. Verify launch reaches First-Run Setup / Lock screen, inspect `adb logcat` for zero crashes/ANRs, verify native `PdfDocument` rendering in Report Studio, verify Photo Picker logo persistence across process death, and verify Display Board fullscreen mode.
