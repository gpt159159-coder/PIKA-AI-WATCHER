# PIKA AI WATCHER

Android Java application, package `com.pika.aiwatcher`, minimum Android 8.0 (API 26).

## Build APK

```bash
./gradlew assembleDebug
```

APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The repository also contains `.github/workflows/android-build.yml`, which builds and uploads the APK as the `pika-ai-watcher-debug-apk` artifact on GitHub Actions.

## Security

- `accounts.json` is preserved as the local watcher configuration.
- No social-media password or API token is stored in source code.
- Backend endpoint and secrets must be injected through environment variables or GitHub Secrets.
- Do not print `accounts.json` in CI logs.

## Current app behavior

The Android shell and Vietnamese dark AI interface are build-ready. Live platform detection, backend synchronization, notifications, history and AI summarization must be connected to the FastAPI backend before being marked operational; the app does not fabricate platform data.

## Backend

The FastAPI backend is in `backend/`. It uses SQLite, an API key from `PIKA_API_KEY`, and the official Agent-Reach CLI through `agent-reach read <url>`. The Android app accepts the HTTPS backend URL and API key from **Cài đặt**; neither value is compiled into the APK.

Agent-Reach results are treated as authoritative: a platform becomes `active` only after a real JSON read succeeds. Facebook, Instagram and X may remain `pending` when Agent-Reach requires login or the upstream platform blocks automation.

The backend Dockerfile is ready for a cloud host with a persistent `/data` volume. This repository does not include a provider credential or public endpoint, so no cloud URL or secret is committed.

## GitHub-only operation

The scheduled workflow `.github/workflows/watcher.yml` is the no-external-service option. It runs every 30 minutes, installs Agent-Reach, checks URLs from `accounts.json`, uploads a short run report, and commits an AES-GCM encrypted state file. Add the repository secret `PIKA_STATE_PASSPHRASE` before enabling it. GitHub Actions is not an always-on HTTPS API, so it cannot receive live Android requests or provide native push notifications; the APK's backend URL field stays optional until a real HTTPS host is selected.
