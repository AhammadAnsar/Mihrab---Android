# Mihrab (মিহরাব | محراب) — Native Android Mosque Management

**Mihrab Native** (`com.aistudio.mihrab.mhqbtr`) is a Bangladesh-first, 100% offline-first native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room SQLite**, and **Preferences DataStore**.

## Core Capabilities
- **100% Offline-First & Zero-Cost Operation:** Zero cloud backend, zero internet permissions, zero broad storage permissions (uses Android SAF and Photo Picker), and zero third-party SDK bloat.
- **Quiet Sanctuary 2.0 UI:** Warm light/dark Material 3 color system, locally bundled **Noto Sans Bengali**, **Noto Serif Bengali**, **Noto Naskh Arabic**, and **Plus Jakarta Sans** typography, runtime Bangla / English / Arabic (RTL) switching, Bangla digits (`০-৯`), **Easy Mode (`সহজ মোড`)**, and adaptive Phone `NavigationBar` + Tablet `NavigationRail`.
- **Double-Entry Accounting Engine (Simple Register UI):**
  - Donations (named or anonymous), Monthly Contributions (`মাসিক চাঁদা`), Donation Box Denomination Counting (`দানবাক্স গণনা`), Expenses, Contra Transfers (`নগদ ↔ ব্যাংক`), Balanced Opening Entries.
  - Exact minor-unit (`Long` poisha) checked arithmetic, `operationId` + SHA-256 `payloadHash` idempotency, maker-checker approvals, immutable posted ledger with reversals, physical cash reconciliation, restricted-fund protection, and fiscal period closing.
- **Administration, Worship & Services:**
  - Unified Person Directory, Committee Terms & Meetings, Staff Roster & Atomic Payroll (`PENDING → APPROVED → PAID`), Locally Approved Prayer Schedule & Notices, Sanitized Fullscreen Offline Digital Display Studio & Board (`TV মোড`), Assets/Waqf/Library Register, and Privacy-Minimized Welfare/Zakat Cases.
- **Printable Evidence & Encrypted Backup:**
  - Multi-page A4 Statement PDF & A5 Receipt Voucher PDF with bundled Bengali font shaping (`StaticLayout` + `PdfDocument`), RFC-4180 CSV with formula-injection neutralization, and AES-256-GCM authenticated `.mihrab-backup` export/guarded restore via SAF.
- **Android API 24–36 Compatibility:** Native `SecretKeyFactory("PBKDF2WithHmacSHA256")` on API 26+ with a verified bit-for-bit RFC 2898 / RFC 8018 `HmacSHA256` fallback on Android 7.0–7.1 (API 24–25).

## Quick Start (Linux, macOS, Windows)
Prerequisites: **JDK 21** and **Android SDK Platform 36** (`platforms;android-36`, `build-tools;36.0.0`). No signing secrets or `.env` files are required for debug builds.

```bash
# Linux / macOS
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug

# Windows (CMD / PowerShell)
gradlew.bat :app:assembleDebug
gradlew.bat :app:testDebugUnitTest
gradlew.bat :app:lintDebug

# Optional compact shrunk debug APK for slow-network sideloading (~5.2 MB)
./gradlew :app:assembleDebug -Pmihrab.shrinkDebug=true
```

## Documentation
- [Build Guide](docs/BUILD-GUIDE.md) — Android Studio & CLI setup, JDK/SDK requirements, environment-aware signing, and CI.
- [Installation Guide](docs/INSTALLATION-GUIDE.md) — Google AI Studio WebUSB vs Android Studio ADB vs sideloading, and signature-conflict handling without data loss.
- [Audit Report](docs/AUDIT-REPORT.md) — Repository-level build, signing, API-level, startup, database, and dependency audit findings and fixes.
- [QA Report](docs/QA-REPORT.md) — Measured build performance, APK sizes, 29 automated test results, Android Lint breakdown, and honest PASS/FAIL/BLOCKED/NOT TESTED status matrix.
- [Troubleshooting Guide](docs/TROUBLESHOOTING.md) — Actionable fixes for Gradle sync, keystore conflicts, WebUSB/ADB install errors, and Play Protect scan delays.
- [Architecture](ARCHITECTURE.md) | [Security & Privacy](SECURITY-PRIVACY.md) | [Design System](docs/design-system.md)
