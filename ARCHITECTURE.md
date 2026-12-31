# Mihrab Native — Architecture & Data Dictionary

## Layered Package Structure (`com.example`)
- `core.model` — Stable enums/codes, checked `Long` minor-unit `MoneyMath`, minSdk-24-safe `MosqueClock` (timezone-aware ISO date/time), BDT denomination reference.
- `core.security` — `PasswordHasher` (PBKDF2-HMAC-SHA256, 120,000 iterations, 16-byte random salt, constant-time comparison), `RolePermissions` (default-deny 7-role RBAC matrix), `SessionManager` (in-memory session; locked on boot/restore), `BackupCrypto` (AES-256-GCM + PBKDF2 + AAD + SHA-256).
- `core.database` — Strict relational Room SQLite schema (`MihrabDatabase` with `PRAGMA foreign_keys = ON`), 26 normalized entities with `ForeignKey.RESTRICT` on financial records, composite indexes, and full-DB SQL aggregate DAOs.
- `core.domain` — Pure/transactional services (`AuthAndSetupService`, `AccountingService`, `ContributionService`, `OperationsService`, `NextPrayerCalculator`).
- `core.backup` — Portable encrypted `.mihrab-backup` export, staged verification preview, and atomic restore with mandatory session lock.
- `core.reporting` — A4/A5 `PdfDocument` generator using bundled `Noto Sans Bengali` + formula-injection-safe UTF-8 CSV exporter.
- `core.designsystem` & `ui.theme` — Quiet Sanctuary color tokens, local typography, `MihrabArchMark`, and accessible Compose primitives.
- `feature.*` — `MihrabViewModel`, `onboarding` (5-step setup + Lock), `home`, `accounts` (Add Sheet, Tx Editor + Review, Cashbox Counter, Contribution Collector, Ledger/Approvals/Funds/Dues/Reconcile), `people`, `governance` (Committee + Staff/Payroll), `worship` (Schedule + Fullscreen TV Display), `operations` (Assets/Waqf + Welfare), and `settings` (More, Backup, Users/Roles, Audit Log).

## Key Invariants Enforced
1. **Double-Entry Balance:** Every journal entry has >=2 lines, strictly one positive side per line, and `SUM(debitMinor) == SUM(creditMinor) > 0`.
2. **Full-DB SQL Aggregation:** Cash, bank, mobile wallet, fund net resources, and monthly income/expense are aggregated across all `POSTED` rows in SQLite (never bounded by UI pagination).
3. **Immutable Posted History:** Posted journals cannot be edited or deleted; corrections post linked opposite-side reversals that atomically release contribution allocations and reverse linked payroll statuses.
4. **Session-Scoped Reactivity:** All sensitive Room `Flow`s in `MihrabViewModel` switch to `flowOf(emptyList())` immediately when `SessionManager` locks.
