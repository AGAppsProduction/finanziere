# Building, signing and Google Drive sign-in

## What needs what

- **Building the app does not need the OAuth client.** Nothing from Google Cloud is compiled in.
- **Google Drive backup needs it at run time.** Without a matching OAuth client, sign-in fails with error 10 (`DEVELOPER_ERROR`). Everything else in the app works.

## Build

Requirements: JDK 17 (`C:\Users\agrin\.jdks\jdk-17.0.21.0.3`), Android SDK with platform 36 and build-tools 36 (`C:\Users\agrin\Android`).

```powershell
$env:JAVA_HOME = "C:\Users\agrin\.jdks\jdk-17.0.21.0.3"
.\gradlew.bat assembleGoogleplayDebug      # debug APK, for screenshots and testing
.\gradlew.bat bundleGoogleplayRelease      # signed .aab for Play (needs the key below)
```

Outputs: `app\build\outputs\apk\googleplay\debug\` and `app\build\outputs\bundle\googleplayRelease\`.
The wrapper uses Gradle 8.11.1, the same as easy-vocabulary. `local.properties` must contain `sdk.dir=C\:\\Users\\agrin\\Android` (Android Studio creates it).

## Release checklist (do this before every `bundleGoogleplayRelease`)

1. Raise `versionCode` (and `versionName` if needed) in `app/build.gradle`. Play rejects a versionCode it has already seen.
2. Update the in-app notes in `app/src/main/assets/whatsnew.htm`. The file has one section per release, newest first: a `<p><b>version, date</b></p>` heading followed by a `<p>` with one `[*]` line per change. Add a new section on top for this release that lists only the changes since the previous release, and leave the older sections as they are. If the versionName does not change (a code-only rebuild), add the changes to the top section instead. Do this first, because the file is packaged into the bundle.
3. Write the Play notes into `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (max 500 characters, plain text, one `•` bullet per line). Keep the same facts as `whatsnew.htm`.
4. Build the bundle, then give the owner the Play text ready to paste: the contents of that file wrapped in `<en-US>` and `</en-US>` tags, in a code block, with its character count.
5. Commit all three changes together and do not build from a tree where they differ.

## OAuth clients and the Play signing certificates

Register one Android OAuth client per certificate, all with package `com.agappsproduction.finanziere`: the debug key, the upload key (builds you install yourself) and the Play App Signing key (installs from Play). The APK installed from Play can carry several certificates; on the tested phone (Android 17) the original Play certificate (the "App signing key certificate" read from the installed APK) was the one that made sign-in work. If sign-in fails with error 10 after a Play install, read the certificates of the installed APK (`apksigner verify --print-certs`) and register the missing one.

The OAuth consent screen needs the home page `https://agappsproduction.com/finanziere/`, the privacy policy and, optionally, `https://agappsproduction.com/finanziere/terms.html`.

## Language splits are disabled

`app/build.gradle` sets `bundle { language { enableSplit = false } }`. The app has its own language setting
(Preferences, Locale), but Google Play builds a language split only for the languages a device is set to, so
with the default the setting did nothing for other languages (the UI stayed English). With splits off the
bundle contains all 19 translations and the setting works on every device. Do not remove it. Density and ABI
splits are unchanged.

## Signing key

Same layout as the other apps, outside git, in `C:\Users\agrin\.android-keys\`:

- `finanziere-release.jks`
- `finanziere-signing.properties` (`storeFile`, `storePassword`, `keyAlias=finanziere`, `keyPassword`)

Create both with `scripts\create-signing-key.ps1`. It generates the passwords itself and prints only the SHA-1 and SHA-256 fingerprints. `app/build.gradle` finds it automatically, or you can point at another file with `finanziere.signing=C:/path/to/file.properties` in `~/.gradle/gradle.properties` (the way easy-vocabulary does it). Without a key file the release build is simply unsigned.

This is the **upload key**. Enrol the app in Play App Signing when you create it in Play Console, so Google holds the real signing key and a lost upload key can be reset. Back up the `.jks` and the properties file.

## Sample data for screenshots

Open the menu and choose **Load sample data**. It adds three accounts, categories, about 40 transactions, transfers, one upcoming payment and a food budget, without touching existing data. Use a fresh install for clean screenshots.

## OAuth client for Google Drive backup

Do this in [Google Cloud Console](https://console.cloud.google.com/) with the Google account that owns the developer identity.

1. **Project.** Create a project (for example "Finanziere") or pick an existing AG Apps Production one.
2. **Enable the API.** APIs & Services > Library > search "Google Drive API" > Enable.
3. **Consent screen** (Google Auth Platform > Branding / Audience / Data access):
   - App name `Finanziere`, a support email and developer contact email.
   - Authorized domain `agappsproduction.com`; home page `https://agappsproduction.com/`; privacy policy `https://agappsproduction.com/finanziere/privacy.html`.
   - Audience: **External**. While testing, keep it in **Testing** and add your own Google account under Test users.
   - Data access: add the scope `.../auth/drive.file` (see, edit, create and delete only the files this app created). It is a non-sensitive scope, so it does not need Google's verification review.
4. **Create the Android OAuth clients** (Clients > Create client > Application type **Android**). You need one client per signing certificate, all with package name `com.agappsproduction.finanziere`:
   - **Debug build**: SHA-1 of your debug keystore:
     `& "$env:JAVA_HOME\bin\keytool.exe" -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android`
   - **Upload key** (for locally built release APKs): the SHA-1 printed by `create-signing-key.ps1`.
   - **Play app signing key** (for installs from Google Play): Play Console > your app > Test and release > App integrity > App signing > "App signing key certificate" SHA-1. Create this client after the app exists in Play Console.
5. **Publish the consent screen.** Before release, set the publishing status to **In production** (non-sensitive scope, so it publishes without review). Otherwise only the listed test users can sign in.
6. No client ID or secret goes into the app or the repo. Android matches package name and SHA-1. Changes can take a few minutes to take effect.

Test: install a build whose SHA-1 you registered, open Settings, enable Google Drive backup, choose your account, then run backup and restore.
