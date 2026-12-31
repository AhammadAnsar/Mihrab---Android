# Mihrab Native — Security & Privacy Summary

## Threat Model & Safeguards
- **Local Authentication (No Auto-Admin):** Local accounts use salted `PBKDF2WithHmacSHA256` (120,000 iterations, 16-byte random salt) with constant-time digest comparison and 5-attempt lockout throttling. Cold boot and backup restore always require explicit unlock.
- **Default-Deny RBAC:** Permissions are enforced inside domain services and reactive queries before data materialization (e.g., Imam cannot read private finance; Committee Member receives aggregates only; Muazzin cannot approve/post journals).
- **Zero Unnecessary Permissions:** The manifest declares zero dangerous permissions (no network, storage, contacts, SMS, or location). File exports/restores use Android SAF (`CreateDocument`/`OpenDocument`) and report sharing uses a cache-scoped `FileProvider`.
- **Backup Isolation:** `android:allowBackup="false"` and explicit exclusion rules prevent unencrypted Android cloud backup of the local mosque database. User-initiated portable backups use AES-256-GCM encryption with user recovery passphrase and SHA-256 payload verification.
- **Beneficiary & Donor Dignity:** Anonymous donations require no donor identity; welfare cases store minimized aliases and redact personal identities in ledger memos; the Digital Mosque Display Board renders only approved prayer times and approved public notices.
- **Export Hardening:** CSV cells starting with `=`, `+`, `-`, `@`, `\t`, or `\r` are neutralized with a leading single quote to prevent spreadsheet formula injection.
