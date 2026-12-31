# Mihrab Android — Repository Audit & Remediation Report

**Repository:** `Mihrab---Android` (`com.aistudio.mihrab.mhqbtr`)  
**Audit Date:** 2026-12-31

---

## 1. Confirmed Root Causes & Fixes Implemented

| # | Area | Confirmed Root Cause | Fix Implemented | Status |
| :-: | :--- | :--- | :--- | :---: |
| 1 | **Windows Wrapper** | `gradlew.bat` was missing from the repository root; Windows clones could not run Gradle. | Restored official Gradle 9.3.1 `gradlew.bat` via `./gradlew wrapper --gradle-version 9.3.1`, verified `gradle-wrapper.jar` (46,175 B) and Linux executable permissions (`0755`) on `gradlew`, and increased `networkTimeout` from `10000` to `60000` ms. | **PASS** |
| 2 | **Signing Portability** | `app/build.gradle.kts` referenced `${rootDir}/debug.keystore`, which is gitignored; fresh Android Studio / CI clones failed on missing debug keystore. | Preserved Google AI Studio's exact `signingConfigs` (`release` and `debugConfig`) untouched and added configuration-cache-safe `ensureLocalDebugKeystore` (reuses `~/.android/debug.keystore` or runs `keytool` only if `${rootDir}/debug.keystore` is absent) + `verifyReleaseSigning` (fails fast with actionable error; never falls back to debug). | **PASS** |
| 3 | **Debug Build Speed** | Debug build previously enabled `isMinifyEnabled = true` and `isShrinkResources = true`, forcing a ~1m 47s R8 pass on every debug build and slowing AI Studio / Android Studio iteration. | Restored fast default debug config (`isMinifyEnabled = false`, `isShrinkResources = false`, `isCrunchPngs = false`) while keeping `-Pmihrab.shrinkDebug=true` as an optional flag for compact 5.2 MB sideloading and keeping Release R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) active. | **PASS** |
| 4 | **Unused Plugins & Dependencies** | Unused `google-services` and `secrets` plugins were active in `build.gradle.kts` / `app/build.gradle.kts`, and 20+ unused cloud/networking/camera entries lived in `libs.versions.toml`, causing sync warnings (`google-services.json missing`) and lint noise. | Removed unused `google-services` and `secrets` plugins and cleaned `libs.versions.toml`, `gradle.properties`, and `app/build.gradle.kts` to strictly active offline libraries. Verified zero Firebase/internet/API-key dependencies on `debugRuntimeClasspath`. | **PASS** |
| 5 | **Android API 24–25 Crash** | `PasswordHasher.kt` called `SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")`, which throws `NoSuchAlgorithmException` on Android 7.0/7.1 (API 24–25), breaking setup, login, and encrypted backup/restore. | Added a standard RFC 2898 / RFC 8018 PBKDF2-HMAC-SHA256 fallback using `Mac.getInstance("HmacSHA256")` (API 1+) in `PasswordHasher.kt`. Verified bit-for-bit parity against RFC test vectors, JDK `SecretKeyFactory`, and `BackupCrypto` AES-256-GCM keys. Audited entire codebase for other API 26+ calls (none found). | **PASS** |
| 6 | **Startup & Lifecycle Safety** | (a) `MainActivity` created a non-singleton `AppContainer`; (b) `MihrabViewModel.bootstrap` had no `.catch` or retry mechanism; (c) `MihrabRootApp` rendered a blank screen if `selectedMosqueForLock == null`; (d) `safeCall` swallowed `CancellationException`; (e) `_busy` boolean raced on overlapping actions; (f) `PreferencesRepository` lacked DataStore `IOException` catch. | Implemented process-wide `AppContainer.getInstance(context)`, explicit `AppBootstrapState.errorMessage` + `retryBootstrap()` + branded Bangla/English Retry screen in `MihrabRootApp`, `CancellationException` rethrow, `AtomicInteger` busy counter, exception-safe auth/setup calls, and DataStore `IOException -> emptyPreferences()` recovery. | **PASS** |
| 7 | **Room Schema Export** | `MihrabDatabase` had `exportSchema = false`, so versioned SQLite schema JSON was not checked in. | Enabled `exportSchema = true` and configured KSP `room.schemaLocation`, `room.incremental`, `room.generateKotlin`. Exported `app/schemas/com.example.core.database.MihrabDatabase/2.json` (99 KB). Confirmed zero `fallbackToDestructiveMigration()` usage and verified `MIGRATION_1_2`. | **PASS** |
| 8 | **Actionable Lint Warnings** | Baseline `lintDebug` reported 60 warnings (including 7 `ModifierParameter`, 12 `UnusedResources`, 1 `RedundantLabel`, 1 `UseKtx`). | Resolved all 21 actionable code/manifest/resource lint warnings cleanly without global suppressions. Total lint warnings dropped from **60 → 24** (`0 Fatal`, `0 Error`, `0 code/manifest/resource warnings`). | **PASS** |
| 9 | **GitHub Actions CI & SDK Stability** | No CI workflow existed, and requesting unpublished `platforms;android-37` / `build-tools;37.0.0` failed on GitHub Actions `sdkmanager`. | Aligned `app/build.gradle.kts` (`compileSdk = 36`, `targetSdk = 36`) and `.github/workflows/android-ci.yml` (`platform-tools`, `platforms;android-36`, `build-tools;36.0.0`) to stable API 36 (matching AGP 9.1.1's default `36.0.0` build-tools), with wrapper validation, JDK 21, Gradle caching, zero-secret debug APK build, unit/Robolectric tests, lint, and artifact uploads. | **PASS** |

---

## 2. Dependency Compatibility Matrix (Active Runtime & Test)

| Dependency / Plugin | Version | Role | Status |
| :--- | :--- | :--- | :---: |
| Android Gradle Plugin (`com.android.application`) | `9.1.1` | Android build system + built-in Kotlin | Verified |
| Gradle Wrapper | `9.3.1` | Build tool (JDK 21 compatible) | Verified |
| Kotlin Compose Compiler Plugin | `2.4.21` | Compose compiler for Kotlin 2.4 | Verified |
| KSP (`com.google.devtools.ksp`) | `2.3.14` | Room DAO code generation & schema export | Verified |
| Jetpack Compose BOM | `2026.06.01` | `ui 1.11.4`, `material3 1.4.0`, `material-icons-core 1.7.8` | Verified |
| `androidx.activity:activity-compose` | `1.10.1` | Edge-to-edge, SAF, Photo Picker | Verified |
| `androidx.core:core-ktx` | `1.18.0` | KTX extensions (`Canvas.withTranslation`, `ResourcesCompat`) | Verified |
| `androidx.lifecycle:*` | `2.8.7` (resolved `2.9.4`) | `ViewModel`, `collectAsStateWithLifecycle` | Verified |
| `androidx.room:room-{runtime,ktx,compiler}` | `2.7.0` | Offline SQLite persistence & migrations | Verified |
| `androidx.datastore:datastore-preferences` | `1.1.7` | UI preferences & backup timestamps | Verified |
| `org.jetbrains.kotlinx:kotlinx-coroutines-*` | `1.10.2` | Structured concurrency & Flow | Verified |
| `org.robolectric:robolectric` | `4.16.1` | Local JVM Android + Compose tests (`@Config(sdk = [36])`) | Verified |
| `androidx.compose.ui:ui-test-junit4` / `manifest` | BOM `1.11.4` | Compose UI test assertions | Verified |

---

## 3. Modified & Added Files
- **Build & Wrapper:** `build.gradle.kts`, `app/build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew.bat` (restored), `.github/workflows/android-ci.yml` (added)
- **Security & API 24–25 Compatibility:** `app/src/main/java/com/example/core/security/PasswordHasher.kt`
- **Startup, Lifecycle & Database:** `app/src/main/java/com/example/core/AppContainer.kt`, `app/src/main/java/com/example/MainActivity.kt`, `app/src/main/java/com/example/MihrabRootApp.kt`, `app/src/main/java/com/example/feature/MihrabViewModel.kt`, `app/src/main/java/com/example/core/data/PreferencesRepository.kt`, `app/src/main/java/com/example/core/database/MihrabDatabase.kt`, `app/schemas/com.example.core.database.MihrabDatabase/2.json` (generated)
- **Lint & Quality Fixes:** `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/example/core/reporting/ReportExporter.kt`, `app/src/main/java/com/example/core/designsystem/MihrabPrimitives.kt`, `app/src/main/res/values/colors.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-bn/strings.xml`, `app/src/main/res/values-ar/strings.xml`
- **Automated Tests:** `app/src/test/java/com/example/MihrabDomainTest.kt`, `app/src/test/java/com/example/MihrabEndToEndRobolectricTest.kt` (added), `app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt`
- **Documentation:** `README.md`, `docs/BUILD-GUIDE.md`, `docs/INSTALLATION-GUIDE.md`, `docs/AUDIT-REPORT.md`, `docs/QA-REPORT.md`, `docs/TROUBLESHOOTING.md`
