# Security notes

Automated checks: GitHub CodeQL (`.github/workflows/codeql.yml`, runs on every push to main, on pull requests and weekly) and Dependabot (`.github/dependabot.yml`). Results are under *Security > Code scanning*. The repository history was checked for committed keystores, passwords and API keys (none found); `*.jks`, `*.keystore` and `Keys/` are git-ignored.

## Handled
- Automatic Android backup is off (`allowBackup="false"`), so the finance database is not copied to Google backups or via `adb backup`.
- The in-app WebViews (help and about pages) have file and content access disabled; bundled pages in `assets/` still load.

## Known limitations (from the first CodeQL scan, 2026-12-03)
- The local SQLite database and preferences are not encrypted. They live in the app's private storage, which other apps cannot read, but the data is readable on a rooted device. Encryption (for example SQLCipher) is a possible future change. Most of the "cleartext storage" alerts are this one point.
- Exports and local backups are written as plain files in the app folder.
- The app-lock PIN is stored as an unsalted SHA-1 hash. Planned: salted PBKDF2, which is easy to change while there are no existing users.
- The import code (`AbstractImportActivity`) sanitises file names and copies into the app cache; the related path alerts are believed to be false positives and are to be confirmed.
- Certificate pinning is not used for exchange-rate downloads (HTTPS only).
