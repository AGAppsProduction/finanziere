# Security notes

Automated checks: GitHub CodeQL (`.github/workflows/codeql.yml`, runs on every push to main, on pull requests and weekly) and Dependabot (`.github/dependabot.yml`). Results are under *Security > Code scanning*. The repository history was checked for committed keystores, passwords and API keys (none found); `*.jks`, `*.keystore` and `Keys/` are git-ignored.

## Handled
- Automatic Android backup is off (`allowBackup="false"`), so the finance database is not copied to Google backups or via `adb backup`.
- The in-app WebViews (help and about pages) have file and content access disabled; bundled pages in `assets/` still load.
- The app-lock PIN is stored as a salted PBKDF2 hash (120,000 iterations, random 16-byte salt) instead of a plain SHA-1 hash. Existing SHA-1 PINs are not migrated (the app has no users yet), so anyone upgrading from an older test build must set the PIN again.

## Known limitations (from the first CodeQL scan, 2026-12-03)
- The local SQLite database and preferences are not encrypted. They live in the app's private storage, which other apps cannot read, but the data is readable on a rooted device. Encryption (for example SQLCipher) is a possible future change. Most of the "cleartext storage" alerts are this one point.
- The app-lock PIN is short (up to 7 digits), so even a salted hash can be brute-forced by someone who can read the app's private files. It protects against casual access to an unlocked phone, not against a determined attacker with file access.
- Exports and local backups are written as plain files in the app folder.
- The import code (`AbstractImportActivity`) sanitises file names and copies into the app cache; the related path alerts are believed to be false positives and are to be confirmed.
- Certificate pinning is not used for exchange-rate downloads (HTTPS only).
