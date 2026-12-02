# GitHub-only deployment

## Configure the encrypted state secret

In the repository, open **Settings → Secrets and variables → Actions → New repository secret** and create:

```text
PIKA_STATE_PASSPHRASE
```

Use a long random value. Do not put it in `accounts.json`, source code, or workflow YAML.

## Add watched accounts

`accounts.json` remains the source of watched URLs. It accepts either strings or objects with a `url` field. The existing file is preserved and is not overwritten by the workflow.

## Schedule

`.github/workflows/watcher.yml` runs at `*/30 * * * *`, can also be started with **Run workflow**, installs the official Agent-Reach release, reads each URL, and stores only an AES-GCM encrypted state file at `data/state.enc`. The workflow uploads a short report artifact for 14 days and never prints `accounts.json`.

## Hard limits

GitHub Actions is a scheduled batch runner, not an always-on HTTPS API server. The schedule can be delayed, a job cannot accept Android REST requests, and the Android app cannot safely contain a GitHub write token. GitHub Actions also cannot deliver a native Android push notification by itself. The APK therefore keeps local URLs and the FastAPI source remains available for a later HTTPS host, but GitHub-only mode does not provide live Android-to-backend synchronization.

For a free alternative with a real HTTPS API, use a free serverless/container platform or a user's always-on computer. Any such option needs a separate deployment decision; this repository does not silently provision one.
