# Play Console: answers for every questionnaire (Finanziere 1.0.0)

Checked against the release bundle built from commit `61c92a3` (versionCode 1, versionName 1.0.0, package `com.agappsproduction.finanziere`). Play Console wording changes now and then: read each question and pick the option that matches the answer given here. Where a question depends on a judgement call, the recommended answer comes first and the alternative is explained.

Facts the answers rest on (verified in the merged release manifest and the bundle):

- Declared permissions: `CAMERA`, `INTERNET`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`, `WAKE_LOCK`, `USE_FINGERPRINT`, `INSTALL_SHORTCUT`. No storage, contacts, accounts, location, SMS, microphone, phone or advertising-ID (`AD_ID`) permission.
- No ads, analytics, crash-reporting or attribution SDK. Third-party code that talks to the network: Google Play services Sign-In and the Google Drive API client (optional backup), OkHttp (exchange-rate download).
- No developer server. All data is stored in the app's own database on the phone.
- No native libraries (pure Java/Kotlin, 64-bit compatible), min SDK 21, target SDK 36.
- Pictures attached to transactions stay in the app's own storage. Backups and exports are written to the app's own folder.
- The privacy policy is at https://agappsproduction.com/finanziere/privacy.html.

---

## 1. Set up your app (Dashboard > Set up your app)

### 1.1 App access
**All functionality is available without special access** (no login, no credentials for reviewers). Google sign-in is only needed for the optional Google Drive backup; there is nothing to test behind a login.

### 1.2 Ads
**No, my app does not contain ads.**

### 1.3 Content rating (IARC questionnaire)
- Email address: the contact email of the listing.
- Category: **All other app types** (utility, productivity, communication or other).

| Question | Answer |
|---|---|
| Violence (any depiction, cartoon, fantasy, realistic) | No |
| Fear / horror content | No |
| Sexual content or nudity | No |
| Profanity or crude humour | No |
| Controlled substances (alcohol, tobacco, drugs) | No |
| Gambling or simulated gambling | No |
| Users can interact or exchange content with other users | No |
| Shares the user's location with other users | No |
| Allows users to purchase digital goods | No |
| Unrestricted access to the internet / a web browser | No (only a fixed privacy-policy page is shown inside the app) |
| Is it a news or educational app | No |

Expected result: **Everyone / PEGI 3 / USK 0 / IARC 3+**. Submit and apply the rating.

### 1.4 Target audience and content
- Target age groups: **18 and over only** (a finance tool; not designed for children).
- Does the app appeal to children (cartoon characters, children's themes)? **No.**
- Do not enrol in the Designed for Families programme.

### 1.5 Data safety
Recommended answers (the conservative reading, which matches what Play's automated review can observe):

**Does your app collect or share any of the required user data types?** Yes (only for the optional backup, see below).

**Is all of the user data collected by your app encrypted in transit?** Yes (HTTPS for Google Drive and for the rate providers that the app can use).

**Do you provide a way for users to request that their data is deleted?** Yes: nothing is held by the developer; data on the phone is deleted by clearing the app's data or uninstalling, and backups in the user's own Google Drive can be deleted by the user in Google Drive.

Data types to declare:

| Category > type | Collected | Shared | Optional | Purpose | Notes |
|---|---|---|---|---|---|
| Financial info > Other financial info | Yes | No | Yes (only if the user turns on Drive backup) | App functionality (backup) | Transactions and balances inside the backup file the user uploads to their own Drive |
| Files and docs > Files and docs | Yes | No | Yes | App functionality (backup) | The backup file itself |
| Personal info > Email address | Yes | No | Yes | App functionality (choosing the Google Drive account) | Google account chosen for backup; used only to sign in to Google Drive |

Everything else (location, contacts, photos, app activity, web history, device or other IDs, diagnostics, messages, health, etc.): **not collected**, **not shared**.

Why declare these at all: the optional Drive backup sends the user's backup file to Google Drive through Google's API, which is observable network traffic. The developer never receives it. If you prefer the strict reading ("data the user sends to their own account is not collection by the developer"), answer **"No data collected"** and **"No data shared"**, and keep the explanation in the privacy policy. Either is defensible; the first avoids any mismatch with what Play can see.

Security practices section:
- Data encrypted in transit: **Yes**.
- You can request that data be deleted: **Yes** (as above).
- Committed to the Google Play Families Policy: **No** (not child-directed).
- Independent security review: **No**.

Privacy policy link: the URL above. It must state that the app stores data on the device, that Google Drive backup is optional and goes to the user's own Drive, and that exchange-rate download sends only currency codes.

### 1.6 Government apps
**No.**

### 1.7 Financial features
The app only records and reports the user's own entries. It does not move money, lend, hold funds, offer credit, trade, insure or give financial advice. Choose **"My app doesn't provide any financial features"** or, if only the list of categories is shown, tick none of them. If a separate "personal finance management / budgeting" option exists, that is the accurate one.

### 1.8 Health apps
**My app does not have any health features.**

### 1.9 News apps
**No, my app is not a news app.**

### 1.10 COVID-19 contact tracing and status
**No** (not a public-health authority app).

### 1.11 Advertising ID
**No, my app does not use the advertising ID.** The merged manifest contains no `AD_ID` permission.

### 1.12 Account deletion
Not applicable: the app has no accounts of its own (no sign-up). If asked, state that there are no accounts and all data stays on the device.

### 1.13 Sensitive permission and API declarations
Nothing to declare, because the app uses none of the restricted permissions:

| Declaration | Status |
|---|---|
| SMS and Call Log permissions | Not used. (`SmsReceiver` exists in the manifest but the app has no SMS permission, so it never receives messages; see section 7.) |
| Photo and video permissions (`READ_MEDIA_*`) | Not used: pictures are chosen with the system photo picker and taken with the system camera app. |
| All files access (`MANAGE_EXTERNAL_STORAGE`) | Not used. |
| Exact alarms (`SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`) | Not declared. Reminders use exact alarms when allowed and an inexact alarm otherwise. |
| Foreground services, full-screen intents, accessibility, VPN, location, `QUERY_ALL_PACKAGES` | Not used. |

---

## 2. Store settings

| Field | Value |
|---|---|
| App or game | App |
| Category | **Finance** (alternative: Productivity) |
| Tags | Personal finance, Budgeting (choose from the offered list) |
| Email | the contact email in `docs/play-store-listing.md` |
| Phone | optional, leave empty |
| Website | https://agappsproduction.com/finanziere/ |
| External marketing | Allow, if you want Google to promote the app outside Play |

---

## 3. Main store listing

Source files are in `fastlane/metadata/android/en-US/`.

| Field | Value |
|---|---|
| App name (30 max) | `title.txt` = "Finanziere: Money Tracker" (25 characters) |
| Short description (80 max) | `short_description.txt` = "Private, offline personal finance tracker: accounts, budgets, reports, backup." (78) |
| Full description (4000 max) | `full_description.txt` (about 1,800 characters) |
| App icon | `images/icon.png`, 512 x 512 |
| Feature graphic | `images/featureGraphic.png`, 1024 x 500 |
| Phone screenshots (2 to 8) | `images/phoneScreenshots/1_en-US.png` to `6_en-US.png`, 1080 x 2340, sample data only |
| Tablet screenshots | Optional. Skip for now, or add 7-inch and 10-inch captures later. |
| Video | Optional, skip. |

Note on the screenshots: Play's published rule is that the longer side may be at most twice the shorter side. These are 2.17:1. Aleksandr's other apps were accepted at full screen; if Play Console rejects them, crop or pad to 1080 x 1920 as described in the project notes.

Translations: the app UI is translated into about 20 languages, but the store listing is English only. Add more languages later if wanted.

---

## 4. Pricing and distribution (Release > Setup > ... / Production > Countries)

| Question | Answer |
|---|---|
| Price | **Free** |
| Contains ads | **No** |
| In-app purchases | **No** (the donate menu item is disabled in the code) |
| Countries | All countries, or your choice. No country-specific legal blocks apply to a personal finance tracker. |
| Primarily child-directed | **No** |
| US export laws | Complies. The app only uses standard HTTPS encryption provided by Android. |
| Content guidelines and Developer Program Policies | Tick both confirmations |

---

## 5. App signing and first release

- Enrol in **Play App Signing** (default). Google holds the app signing key; the key made by `scripts/create-signing-key.ps1` is the **upload key**.
- Upload key certificate: SHA-1 `04:85:F0:BA:B7:D8:56:58:1B:6B:4F:62:B0:69:3E:71:2E:21:12:F6`, SHA-256 `DA:2E:84:99:FB:1C:CC:61:D3:C9:FC:29:4B:A3:4E:39:A3:36:48:35:A4:9F:79:1B:D0:B8:95:22:63:BE:8D:55`.
- After the app exists in Play Console, copy the **App signing key certificate** SHA-1 from *Test and release > App integrity* and add it as one more Android OAuth client in Google Cloud (see `docs/release-and-oauth.md`), otherwise Google Drive backup will fail for people who install from Play.
- Bundle to upload: `app/build/outputs/bundle/googleplayRelease/app-googleplay-release.aab`. Rebuild it from the final commit right before uploading.
- Release name: `1.0.0 (1)`.
- Release notes (en-US), max 500 characters:

```
First release of Finanziere, an open-source personal finance tracker based on Financier and Financisto.
- Private by design: no ads, no analytics, no crash reporting
- Optional backup to your own Google Drive
- New app icon
```

---

## 6. Testing requirement for new developer accounts

A newly created personal developer account usually has to run a **closed test** (a minimum number of testers opted in for a minimum number of days) before it can apply for production access. Check the Play Console dashboard for the current numbers. Plan: create a closed testing track, upload the bundle, invite the testers by Google group or email list, and let the test run before applying for production.

---

## 7. Things to know or tidy before submitting

These are not blockers, but a reviewer or a user might notice them:

1. **`SmsReceiver` is still declared in the manifest** (with the `SMS_RECEIVED` filter) in the Play flavour although the app has no SMS permission. It never fires, and the Permissions Declaration form only triggers on SMS permissions. Removing it from the Play flavour is cleaner and avoids any question.
2. **Preferences still show an SMS section** (Transaction status, Saving SMS text) that does nothing in the Play build. Hide it or leave it.
3. **`CAMERA` permission:** the picture feature uses the system camera app, which does not need the permission. Removing `CAMERA` from the manifest would remove the camera permission prompt and the "camera" entry from the permissions screen. The code already copes with it either way.
4. **`allowBackup="true"`:** Android's automatic backup may copy the app's database to the user's Google account (a system feature). It is covered by Google's own privacy terms; mention it in the privacy policy if you want to be exact, or set `allowBackup="false"` if you prefer.
5. **Donations:** your original goal included a donate option through Google. It is not implemented (the menu item is commented out). Adding it would mean Play Billing in-app products, a payments profile, and changing the "No in-app purchases" answers above.
6. **Exchange-rate provider with plain `http://`:** `WebserviceXConversionRateDownloader` uses an `http` URL. On target SDK 36 cleartext traffic is blocked by default, so it simply fails; the other providers use HTTPS. Consider removing that provider so the "encrypted in transit" answer is clearly true.
7. **Unit tests** run in GitHub Actions (`.github/workflows/unit-tests.yml`); check that the latest run is green before you promote the build to production.
