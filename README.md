# BandFeel — বাজনার অ্যাপ

Developer: **Niyon Islam Sohag**

## Direct Downloads (APK & Play Store AAB)
- **Latest APK (Direct Install):** https://github.com/nihonislamsohag-ctrl/BandFeel/releases/latest/download/BandFeel.apk
- **Latest AAB (Google Play Store):** https://github.com/nihonislamsohag-ctrl/BandFeel/releases/latest/download/BandFeel.aab
- **Releases Page:** https://github.com/nihonislamsohag-ctrl/BandFeel/releases
- **Auto-Build Actions:** https://github.com/nihonislamsohag-ctrl/BandFeel/actions

Every push to `main` automatically builds both `BandFeel.apk` and `BandFeel.aab` via GitHub Actions.

## Play Store Signing (Optional for Production Updates)
For consistent Google Play Store updates, add these secrets in GitHub **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64` — Base64-encoded upload keystore (key alias must be `upload`)
- `STORE_PASSWORD` — Keystore password
- `KEY_PASSWORD` — Key password

If those secrets are not yet configured, the workflow still builds `BandFeel.aab` using a temporary upload key so the artifact is always available.
