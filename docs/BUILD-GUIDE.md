# Mihrab Android — Build & Signing Guide

## 1. Prerequisites
| Requirement | Verified Version | Notes |
| :--- | :--- | :--- |
| **JDK** | JDK 21 (Temurin / JetBrains Runtime 21) | Required by Gradle 9.3.1 & AGP 9.1.1 (`compileOptions` targets Java 11 bytecode) |
| **Gradle Wrapper** | Gradle 9.3.1 (`./gradlew` & `gradlew.bat`) | Wrapper network timeout set to `60000 ms` |
| **Android Gradle Plugin** | 9.1.1 | Uses AGP built-in Kotlin support |
| **Kotlin Compose Plugin** | 2.4.21 | Compatible with Compose BOM `2026.06.01` |
| **KSP** | 2.3.14 | Compiles Room `2.7.0` DAOs & exports `app/schemas/.../2.json` |
| **Android SDK** | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24` | Install `platforms;android-36` and `build-tools;36.0.0` (matches AGP 9.1.1 default build-tools) |

## 2. Android Studio Setup (Fresh GitHub Clone)
1. Clone the repository and open the root folder in **Android Studio** (compatible with AGP 9.1.1).
2. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, confirm **Gradle JDK** is set to **JDK 21**.
3. In **SDK Manager**, confirm **Android SDK Platform 36** and **Android SDK Build-Tools 36.0.0** are installed.
4. Click **Sync Project with Gradle Files**. No `local.properties` edits, API keys, or `google-services.json` files are needed.
5. Run the `app` configuration or build via terminal:
   - Linux/macOS: `./gradlew :app:assembleDebug`
   - Windows: `gradlew.bat :app:assembleDebug`

## 3. Environment-Aware Signing Architecture
`app/build.gradle.kts` preserves Google AI Studio's managed `signingConfigs` (`release` and `debugConfig`) while supporting zero-friction local Android Studio and GitHub Actions builds:

| Environment | Debug Signing Behavior | Release Signing Behavior |
| :--- | :--- | :--- |
| **Google AI Studio** | Uses AI Studio's managed `${rootDir}/debug.keystore` untouched (`ensureLocalDebugKeystore` is an instant no-op). | Uses `KEYSTORE_PATH` / `my-upload-key.jks`, `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload`. |
| **Local Android Studio** | If `${rootDir}/debug.keystore` is absent, `ensureLocalDebugKeystore` automatically copies `~/.android/debug.keystore` (same alias `androiddebugkey`, password `android`) or generates a local debug keystore via `keytool`. Gitignored — never committed. | `verifyReleaseSigning` fails fast with an actionable checklist if release keystore or env vars are missing. **Never** falls back to `debug.keystore`. |
| **GitHub Actions CI** | Auto-generates an ephemeral local `debug.keystore` without requiring any repository secrets. | Release builds are intentionally not run without authorized production signing secrets. |

### Production Release Build Command
```bash
export KEYSTORE_PATH=/secure/path/to/my-upload-key.jks
export STORE_PASSWORD='your-store-password'
export KEY_PASSWORD='your-key-password'
./gradlew :app:assembleRelease
# or Android App Bundle:
./gradlew :app:bundleRelease
```

## 4. Build Variants & Optimization Options
- **Default Debug (`./gradlew :app:assembleDebug`):**
  - `isMinifyEnabled = false`, `isShrinkResources = false`, `isCrunchPngs = false` for rapid Android Studio & Google AI Studio iteration (~1s up-to-date, ~4–12s incremental).
  - Locale filtering (`bn`, `en`, `ar`) + custom vector icons keep the debug APK at **13.0 MB** (down from 21 MB baseline).
- **Optional Compact Debug (`./gradlew :app:assembleDebug -Pmihrab.shrinkDebug=true`):**
  - Enables R8 library tree-shaking (`proguard-debug.pro`, `-dontobfuscate`) to produce a **~5.2 MB single-DEX** debug APK for slow-network sideloading or older devices.
- **Production Release (`./gradlew :app:assembleRelease`):**
  - `isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-rules.pro` -> **1 single `classes.dex` (3.4 MB uncompressed, ~2 MB APK)**.

## 5. Gradle Properties Summary
- `org.gradle.jvmargs=-Xmx3g -XX:MaxMetaspaceSize=768m -Dfile.encoding=UTF-8`
- `org.gradle.parallel=true`, `org.gradle.caching=true`, `org.gradle.configuration-cache=true`, `org.gradle.workers.max=4`
- `kotlin.compiler.execution.strategy=in-process`
- `android.nonTransitiveRClass=true`

## 6. GitHub Actions CI
Workflow path: `.github/workflows/android-ci.yml`.
Runs on pushes/PRs to `main`, `master`, `develop`:
1. Validates `gradle-wrapper.jar` (`gradle/actions/wrapper-validation@v4`).
2. Installs Temurin JDK 21 and Android SDK 36 (`platform-tools`, `platforms;android-36`, `build-tools;36.0.0`).
3. Builds `app-debug.apk` (zero secrets required).
4. Compiles `androidTest` sources (`:app:compileDebugAndroidTestKotlin`).
5. Executes all JVM & Robolectric unit tests (`:app:testDebugUnitTest`).
6. Runs Android Lint (`:app:lintDebug`).
7. Uploads JUnit reports, Lint HTML/XML reports, and the installable `app-debug.apk` artifact.

> **Important Signing Notice:** Each build source (Google AI Studio, local Android Studio, and ephemeral GitHub Actions CI) uses a different debug signing certificate unless they share the same `debug.keystore`. See [Installation Guide](INSTALLATION-GUIDE.md#4-handling-signature-conflicts-without-losing-data) before switching between APK sources on a device containing real mosque data.
