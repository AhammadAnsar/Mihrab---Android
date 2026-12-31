# Mihrab (মিহরাব | محراب) — Native Android Mosque Management

**Mihrab Native** is a Bangladesh-first, offline-first native Android application built in **Kotlin**, **Jetpack Compose (Material 3)**, and **Room SQLite**.

## Core Capabilities Implemented
- **100% Offline-First Operation:** Works without internet, cloud accounts, or runtime AI. Zero unnecessary permissions (no internet, contacts, SMS, location, or broad storage permissions).
- **Quiet Sanctuary / প্রশান্ত মিহরাব UI:** Custom warm light/dark Material 3 palette, locally bundled **Noto Sans Bengali**, **Noto Naskh Arabic**, and **Plus Jakarta Sans** typography, runtime Bangla / English / Arabic (RTL) switching, Bangla numerals (`০-৯`), **Easy Mode (`সহজ মোড`)**, and adaptive Phone `NavigationBar` + Tablet `NavigationRail`.
- **Double-Entry Accounting Engine (Simple Register UI):**
  - Donations (named or anonymous), Monthly Contributions (`মাসিক চাঁদা`), Friday Donation Box Denomination Counting (`দানবাক্স গণনা`), Expenses, Contra Transfers (`নগদ ↔ ব্যাংক`), Balanced Opening Entries.
  - Long minor-unit (`poisha`) checked arithmetic, `operationId` + SHA-256 `payloadHash` idempotency, maker-checker approval workflow, immutable posted history with opposite-side reversals, physical cash reconciliation, restricted-fund spending protection, fiscal period closing, and full-SQL aggregate totals.
- **Administration, Worship & Services:**
  - Unified Person Directory, Committee Terms & Meetings, Staff Roster & Atomic Payroll (`PENDING → APPROVED → PAID`), Locally Approved Prayer Schedule & Mosque Notices, Sanitized Fullscreen Offline Digital Display Board (`TV মোড`), Waqf/Assets/Library Register, and Privacy-Minimized Welfare/Zakat Cases.
- **Printable Evidence & Encrypted Backup:**
  - Real A4 Monthly Statement PDF & A5 Receipt Voucher PDF with bundled Bangla font rendering (`PdfDocument`), RFC-4180 UTF-8 CSV with spreadsheet formula-injection neutralization, and AES-256-GCM authenticated `.mihrab-backup` export/staged restore via Android SAF.

## Build & Verification Commands
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
