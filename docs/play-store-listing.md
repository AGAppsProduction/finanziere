# Google Play listing and Play Console answers

Everything to paste into Play Console for the first release (1.0.0, versionCode 1). Store texts live in `fastlane/metadata/android/en-US/`. Please re-check each answer against the current Play Console wording before submitting.

## Store listing

| Field | Value |
|---|---|
| App name | Finanziere: Money Tracker |
| Short description (80 max) | `fastlane/metadata/android/en-US/short_description.txt` |
| Full description (4000 max) | `fastlane/metadata/android/en-US/full_description.txt` |
| App icon 512x512 | `fastlane/metadata/android/en-US/images/icon.png` |
| Feature graphic 1024x500 | `fastlane/metadata/android/en-US/images/featureGraphic.png` |
| Phone screenshots (2 to 8, required) | Not made yet: capture them from the real app (see below) |
| App or game | App |
| Category | Finance (alternative: Productivity) |
| Tags | Personal finance, Budgeting (pick from the offered list) |
| Contact email | clasp-keg-activism@duck.com |
| Website | https://agappsproduction.com/finanziere/ |
| Privacy policy URL | https://agappsproduction.com/finanziere/privacy.html |
| Price | Free, no in-app purchases, no ads |

Screenshots: run the app on a phone or emulator with a few made-up accounts and transactions, then take 4 to 6 screenshots (accounts, add transaction, reports, budgets, backup). Use sample data only, never real finances.

## App content declarations

| Declaration | Answer |
|---|---|
| Privacy policy | URL above |
| Ads | No ads |
| App access | All functionality available without login |
| Target audience | 18 and over (not designed for children) |
| News app | No |
| Government app | No |
| Health apps | No |
| Financial features | The app only records and reports the user's own entries. It does not move money, lend, or hold funds. Choose the option that matches that (personal finance management or "none of these"). |
| Data safety | See below |

## Content rating (IARC questionnaire)

Category: utility, productivity or communication-free app. Answer **No** to violence, fear, sexual content, language, controlled substances, gambling, user-generated content, location sharing and purchases. Expect an "Everyone" / PEGI 3 style rating.

## Data safety form

The app has no developer server. Nothing is collected by the developer.

- Does your app collect or share any of the required user data types? **No data collected, no data shared.**
  - Optional Google Drive backup: the user signs in with Google and the app writes backup files to the user's own Drive (scope `drive.file`, files created by the app only). This is a user-initiated transfer to the user's own account, and the developer never receives it.
  - Exchange-rate download (optional): sends currency codes only, and the provider sees the IP address like any web request. No personal data.
- Is all of the user data collected by your app encrypted in transit? Not applicable (nothing collected). If asked about data sent to rate providers: HTTPS.
- Do you provide a way for users to request that their data is deleted? Not applicable (nothing collected). Data stays on the device and is removed by uninstalling or clearing storage.

Third-party SDKs bundled: Google Play services (sign-in) and Google API client for Drive only. No analytics, ads or crash-reporting SDKs (ACRA was removed).

## Permissions justification

| Permission | Why |
|---|---|
| CAMERA | Attach a photo to a transaction (optional feature; the camera hardware is not required) |
| INTERNET | Download exchange rates, Google Drive backup |
| GET_ACCOUNTS | Choose the Google account for Drive backup |
| READ/WRITE_EXTERNAL_STORAGE | Create, import and export backup and data files |
| RECEIVE_BOOT_COMPLETED | Re-create scheduled transaction reminders after a reboot |
| WAKE_LOCK, VIBRATE | Scheduled reminders, PIN keypad feedback |
| USE_FINGERPRINT | Optional biometric unlock |
| INSTALL_SHORTCUT | Home-screen shortcuts |

## Before the first release

1. Make this repository public (GPL v2 requires the source to be available to recipients).
2. Create the Google Cloud OAuth client for `com.agappsproduction.finanziere` with the SHA-1 of the **Play app signing key** (and of your upload key for local test builds), then enable the Drive API and configure the OAuth consent screen (the `drive.file` scope is non-sensitive).
3. Build a signed `.aab` (`./gradlew bundleGoogleplayRelease`) with your keystore in `Keys/` and upload it to the internal testing track.
4. Check the current Play requirement for target API level: `targetSdkVersion` is 34 here, and new apps and updates are required to target a newer level.
5. Individual developer accounts may need a closed test with a minimum number of testers for a minimum number of days before production access. Check the Play Console dashboard.
