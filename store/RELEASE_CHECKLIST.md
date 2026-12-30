# Release checklist

## Blockers (not ready until all are done)
- [ ] The app builds and runs: the code was never compiled or run during development. Build, install, open real DWG files.
- [ ] Licence: LibreDWG (GPL-3.0) + Google ads SDK in a distributed app is legally risky. Replace the engine (e.g. ODA Drawings SDK) or publish without ads and as open source.
- [ ] Replace AdMob TEST ids and add UMP consent.
- [ ] Fill placeholders in docs/privacy.html and docs/terms.html, publish via GitHub Pages.
- [ ] Take real screenshots on your phone (see below).

## Google Play requirements (checked Dec 2026)
- New apps and updates must target Android 16 (API 36): done (targetSdk 36).
- Native libraries must support 16 KB pages: link flag added, verify on a 16 KB device or emulator.
- Upload an **AAB** (not an APK), signed with an upload key.
- New personal developer accounts (created after 13 Nov 2023): closed test with at least 12 opted-in testers for 14 continuous days before applying for production. Organisation accounts do not need this.
- Complete: Data safety, Content rating, Ads declaration, Target audience, Privacy policy.

## Create the upload key (once, keep it safe, never commit it)
    keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 upload.jks     # paste into the GitHub secret KEYSTORE_B64
GitHub > Settings > Secrets > Actions: KEYSTORE_B64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD.
The workflow then produces `cad-viewer-release-aab`.

## Screenshots (take on your phone, do not fake them)
Phone, PNG/JPEG, 2 to 8 images, 16:9 or 9:16, each side 320 to 3840 px. Suggested shots:
1. Welcome screen with samples  2. Floor plan sample  3. Measure area  4. Layers sheet  5. A real drawing of yours (no confidential data)  6. Share / Print menu

## Before choosing the package name
`com.cadview.app` is permanent once uploaded. Change `applicationId` and `namespace` now if you want your own (e.g. com.yourname.cadviewer), and pick a unique app name.
