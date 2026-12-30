# TwinDeck

TwinDeck is an Android multi-instance launcher, split-screen pair manager, and AFK guard timer for Roblox built with Kotlin, Jetpack Compose, and Room.

## Automated GitHub APKs

This repository includes two GitHub Actions workflows:

- **CI Debug APK (`.github/workflows/ci-apk.yml`):** Automatically runs unit tests and builds an installable `TwinDeck-debug-*.apk` artifact on every push to `main` or `master` (no secrets required—download from **Actions -> Build CI APK -> Artifacts**).
- **Signed Release APK (`.github/workflows/release-apk.yml`):** Runs unit tests, builds a signed release APK when signing secrets are configured (or falls back to a `-debug-signed.apk` if secrets are unset), generates a SHA-256 checksum, and attaches both files to a GitHub Release whenever a `v*` tag is pushed (or when triggered manually via **Actions -> Build & Release APK -> Run workflow**).

### 1. Generate a Release Keystore (One-Time)

The Gradle `release` signing config requires the key alias **`upload`**:

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

Keep `my-upload-key.jks` private and out of Git (`*.jks` is ignored in `.gitignore`).

### 2. Encode the Keystore as Base64

- **macOS:** `base64 -i my-upload-key.jks | pbcopy`
- **Linux:** `base64 -w 0 my-upload-key.jks`
- **Windows (PowerShell):** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Clipboard`

### 3. Add GitHub Repository Secrets

In your GitHub repository, open **Settings -> Secrets and variables -> Actions -> New repository secret** and add:

| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64 string of `my-upload-key.jks` |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for alias `upload` |

### 4. Publish a Release APK

Push a version tag matching `v*`:

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions will attach `TwinDeck-v1.0.0.apk` and `TwinDeck-v1.0.0.apk.sha256` to the GitHub Release.
