# Finanziere

Finanziere is a free, open-source personal finance tracker for Android. It is private by design: your data stays on your device, there are no ads and no analytics, and backup to your own Google Drive is optional.

Google Play: coming soon · Privacy policy: https://agappsproduction.com/finanziere/privacy.html

## About

Finanziere is derived from [Financier](https://github.com/handydevcom/financier) by Handydev, which is a fork of the great [Financisto](https://github.com/dsolonenko/financisto) by Denis Solonenko and contributors. Credits for the original authors are kept in the app (About) and in the source.

Changes from Financier 2.0.25: new application id and name, Dropbox backup removed, Google Drive backup fixed, crash reporting removed, new icon.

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

Open the project in Android Studio or run `./gradlew assembleGoogleplayDebug`.

Google Drive backup needs an OAuth client in Google Cloud for the package `com.agappsproduction.finanziere` and your signing certificate's SHA-1.

For release builds, put your signing details in `Keys/financier.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). The `Keys/` folder and keystore files are git-ignored: never commit them.

## License

GNU General Public License v2.0 only, see [license.txt](license.txt). Anyone who receives the app may receive its source code under the same terms.
