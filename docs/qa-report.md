# Mihrab Android — QA & Verification Report

**Application:** Mihrab (`com.aistudio.mihrab.mhqbtr`)  
**Build Environment:** Linux Cloud Build Container (AGP + Kotlin Compose + Room KSP, `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)

---

## 1. Executed Automated Checks & Results

### A. Unit & Robolectric Regression Suite
**Command:** `./gradlew :app:testDebugUnitTest`  
**Result:** **PASSED** (`22 tests completed, 0 failed, 0 skipped, 0 errors`)

| Test Suite | Tests | Passed | Failed | Scope Covered |
| :--- | :---: | :---: | :---: | :--- |
| `com.example.MihrabDomainTest` | 8 | 8 | 0 | Minor-unit integer math, Bangla digits, `MosqueDateValidator` leap/month-end rules (`P0-05`, `P1-13`), RBAC aggregate vs detailed report split (`P0-01`), CSV formula-injection neutralization (`P1-13`), bounded SAF stream ceiling (`P1-10`), `BackupCrypto` AES-256-GCM tamper detection, `PasswordHasher` PBKDF2-SHA256 |
| `com.example.MihrabDatabaseAndServicesRobolectricTest` | 11 | 11 | 0 | Opening balance vs transfer non-inflation, Committee Member aggregate-only export vs blocked detailed/CSV/receipt (`P0-01`), competing restricted-fund approval protection (`P0-02`), guarded restore re-auth & confirmation + per-entry unbalanced backup rejection (`P0-03`, `P0-06`), period-bounded `ReportService` + 65-row CSV + `StaticLayout`/`Noto Serif Bengali` multi-page pagination (`P0-04`, `P2-16`), invalid calendar date & account-type pairing rejection (`P0-05`), contribution `operationId` idempotency + module toggle backend enforcement + ledger total count (`P1-07`, `P1-08`, `P1-12`), `LockUserItem` DTO + password rotation + Welfare `OPEN->APPROVED->DISBURSED->REVERSED` + Returned entry edit/resubmit (`P1-09`, `P1-11`, `P1-15`), Room `MIGRATION_1_2` non-destructive backfill + full `RoomOpenDelegate.onValidateSchema()` v1→v2 upgrade (`P1-14`), Display Studio Room persistence & module guard (`P2-17`) |
| `com.example.ExampleRobolectricTest` | 2 | 2 | 0 | Application context resource sanity and `MainActivity` full Jetpack Compose launch smoke test |
| `com.example.ExampleUnitTest` | 1 | 1 | 0 | Baseline JVM test runner sanity |

### B. Android Lint Static Analysis
**Command:** `./gradlew :app:lintDebug`  
**Result:** **PASSED** (`BUILD SUCCESSFUL`)  
**Summary (`app/build/reports/lint-results-debug.xml`):** `0 Fatal`, `0 Error`, `60 Warning` (non-blocking upstream/dependency/localization advisories).

### C. Native Debug APK Build
**Command:** `./gradlew :app:assembleDebug`  
**Result:** **PASSED** (`BUILD SUCCESSFUL`)  
**Artifact:** `app/build/outputs/apk/debug/app-debug.apk` (`21 MB`, signed with project `debugConfig`).

---

## 2. Room Database Schema & Migration Verification
- Verified `MihrabDatabase.MIGRATION_1_2` both at raw SQLite backfill level and end-to-end via `Room.databaseBuilder(...).addMigrations(MIGRATION_1_2)` triggering Room's `RoomOpenDelegate.onValidateSchema()` across all 29 v2 tables:
  - Preserves existing `mosques` rows and defaults new columns (`logoPath = ""`, `contactPhone = ""`, `establishedYear = ""`, `inactivityLockMinutes = 5`).
  - Backfills `person_roles` from legacy `persons.rolesCsv` (`MEMBER,DONOR` -> 2 normalized rows).
  - Backfills `cashbox_denominations` from legacy `cashbox_collections.denominationsJson` (`{"100000":3,"50000":2}` -> 2 normalized rows with exact `subtotalMinor`).
  - Seeds `display_settings` (`SANCTUARY_BOARD`, `noticeDurationSec = 10`) for every existing mosque.
  - Zero usage of `fallbackToDestructiveMigration()`.

---

## 3. Security & Policy Verification Checklist
- `FLAG_SECURE` enabled automatically on production release builds (`if (!BuildConfig.DEBUG)`) on `MainActivity` to prevent screenshots/app-switcher leakage of sensitive ledger and member records (`P1-09`), while keeping debug builds visible on streaming emulators and local QA previews.
- Zero broad media/storage permissions requested; Mosque profile photo selection uses the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`) and copies privately into app-internal storage.
- `LockUserItem` projection strips `passwordHash`, `passwordSalt`, and `kdfIterations` from pre-authentication state.
- `PublicDisplaySnapshot` isolates Display Board state from all accounting, donor, staff, and welfare tables, and Display Board exit requires active user password verification or immediate session lock.

---

## 4. Environment Disclosures & On-Device Manual Verification Checklist
Because this cloud build environment does **not** include an Android Emulator or ADB runtime, the following checks could **not** be executed inside the container and must be run on a local Android emulator or physical device before any release:

1. **Instrumented Compose Tests (`./gradlew :app:connectedDebugAndroidTest`):** Run on a physical Android device or AVD (API 24–37).
2. **Real Device Visual & Screenshot Verification:**
   - Verify **Quiet Sanctuary 2.0** light/dark contrast, `Noto Serif Bengali` glyph shaping, and adaptive/monochrome launcher icon on Home Screen.
   - Verify Mosque Profile Card photo selection via Android Photo Picker (`PickVisualMedia`) and persistence across process death.
   - Verify **Report Studio** on-device `android.graphics.pdf.PdfDocument` native SkPDF rendering (JVM Robolectric verifies `StaticLayout` pagination, `Noto Serif Bengali` resource loading, and CSV output, while native SkPDF binary PDF output requires an Android runtime).
   - Verify **Display Studio** & **Mosque Display Board** across portrait phone and landscape tablet/TV orientations (`FLAG_KEEP_SCREEN_ON`, burn-in pixel shift, notice cycling, and password/lock exit gate).
   - Verify system font scaling (`1.3x` / `1.5x`) and TalkBack screen-reader traversal across primary forms and dialogs.
3. **Git / Release Governance:** No merge to `main` and no release publication were performed.
