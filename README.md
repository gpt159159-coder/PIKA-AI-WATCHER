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
