# Multi Manager

Android app for using multiple Muse and Claude accounts in one app.

- Dashboard segment switch: **Multi Muse | Multi Claude**
- Account cards (2 per row), unlimited add, rename/delete, search
- Tap an account to open it inside the app; sessions are saved per account
- Left drawer: chat history for the same account. Right drawer: account switch + add
- Split view for two Muse accounts
- Claude login offers **Continue with Google** — choose a Gmail account on the phone
- Updates arrive via a persistent bottom banner; no repeated APK downloads

## Build & publish (standalone, no LMS connection)

GitHub Actions workflow `.github/workflows/build-multi-manager-apk.yml` builds the
release APK on push to `main` (app paths) or manual dispatch, then publishes:

- `public/app-update/multi-manager.apk`
- `public/app-update/multi-manager.json` (update manifest the app checks)

Stable release signing is required so updates install over the existing app and
sessions survive. The workflow reads two repository secrets (values never in code):

- `ATLAS_KEYSTORE_B64`
- `ATLAS_KEYSTORE_PASSWORD`

Owner: Amir Hamza Rafi
