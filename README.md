# Finanziere

Finanziere is a free, open-source personal finance tracker for Android. It is private by design: your data stays on your device, there are no ads and no analytics, and backup to your own Google Drive is optional.

Google Play: coming soon · Privacy policy: https://agappsproduction.com/finanziere/privacy.html

## About

Finanziere is derived from [Financier](https://github.com/handydevcom/financier) by Handydev, which is a fork of the great [Financisto](https://github.com/dsolonenko/financisto) by Denis Solonenko and contributors. Credits for the original authors are kept in the app (About), in the source files and in [NOTICE.md](NOTICE.md), which also lists the changes made.

Changes from Financier 2.0.25: new application id and name, Dropbox backup removed, Google Drive backup fixed, crash reporting removed, new icon, Android 16 (API 36) support, optional sample data.

## Features

- Multiple accounts, multiple currencies
- Home currency and exchange rates
- Transfers with downloadable rates
- Scheduled and recurring transactions
- Split transactions
- Hierarchical categories with custom attributes
- Recurring budgets
- Projects and payees
- Filtering and reporting
- Backup to Google Drive (optional) and automatic daily backups on the device
- QIF/CSV import/export

## Building

See [docs/release-and-oauth.md](docs/release-and-oauth.md) for building, signing and setting up Google Drive sign-in. In short: `./gradlew assembleGoogleplayDebug`. Release signing details are read from `~/.android-keys/finanziere-signing.properties` (or `Keys/financier.properties`), both outside git: never commit keystores or passwords.

## License

GNU General Public License v2.0 only, see [license.txt](license.txt) and [NOTICE.md](NOTICE.md). Anyone who receives the app may receive its source code under the same terms.
