# Notice

Finanziere is free software, distributed under the GNU General Public License, version 2 only (see [license.txt](license.txt)), without any warranty.

## Origin and copyright

Finanziere is a modified version of **Financier 2.0.25** by Handydev (https://github.com/handydevcom/financier), which is a fork of **Financisto** by Denis Solonenko (https://github.com/dsolonenko/financisto). The original copyright and license notices in the source files are kept as they were. The authors and contributors of Financisto and Financier are listed in the app under About, and in [app/src/main/assets/about.htm](app/src/main/assets/about.htm).

- Copyright (c) 2010 Denis Solonenko and the Financisto and Financier contributors.
- Modifications in Finanziere: copyright (c) 2026 AG Apps Production.

"Financisto" and "Financier" are names of the original projects. Finanziere is an independent project and is not affiliated with or endorsed by their authors.

## Changes made to the original (GPL v2, section 2a)

Date of the first modified release: 29 November 2026 (Finanziere 1.0.0). Compared with Financier 2.0.25:

- New application id (`com.agappsproduction.finanziere`), app name, launcher icon and store texts.
- Dropbox backup and the F-Droid and "untied" build variants removed; only the Google Play variant remains.
- Google Drive backup fixed (account restored after restart, errors reported).
- ACRA crash reporting and its settings entry removed.
- Privacy policy link in About now points to https://agappsproduction.com/finanziere/privacy.html.
- Updated to Android 16 (API 36) with newer Gradle, Android Gradle Plugin and Kotlin; edge-to-edge handling added.
- New "Load sample data" menu item.
- Internal Java package renamed from `com.handydev.financier` to `com.agappsproduction.finanziere`; app-lock PIN stored as a salted PBKDF2 hash; automatic Android backup disabled.

The full list of changes is in the git history of this repository, which starts with the unmodified import of Financier 2.0.25.
