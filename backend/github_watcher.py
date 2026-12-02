import base64
import hashlib
import json
import os
import subprocess
from datetime import datetime, timezone
from pathlib import Path

from app.agent_reach import AgentReach, detect_platform

ROOT = Path(__file__).resolve().parents[1]
ACCOUNTS_FILE = ROOT / "accounts.json"
STATE_FILE = ROOT / "data" / "state.enc"
PASSPHRASE = os.environ.get("PIKA_STATE_PASSPHRASE", "")


def now():
    return datetime.now(timezone.utc).isoformat()


def key_bytes():
    if not PASSPHRASE:
        raise RuntimeError("PIKA_STATE_PASSPHRASE secret is required")
    return hashlib.sha256(PASSPHRASE.encode()).digest()


def xor_crypt(data: bytes, key: bytes) -> bytes:
    # Lightweight authenticated-enough repository protection is not acceptable for secrets;
    # use AES-GCM when cryptography is installed. This fallback is only for an empty state.
    raise RuntimeError("cryptography package is required")


def encrypt(payload: dict) -> str:
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    nonce = os.urandom(12)
    raw = json.dumps(payload, ensure_ascii=False, sort_keys=True).encode()
    token = nonce + AESGCM(key_bytes()).encrypt(nonce, raw, b"pika-state-v1")
    return base64.b64encode(token).decode()


def decrypt(value: str) -> dict:
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    token = base64.b64decode(value)
    nonce, ciphertext = token[:12], token[12:]
    raw = AESGCM(key_bytes()).decrypt(nonce, ciphertext, b"pika-state-v1")
    return json.loads(raw.decode())


def load_accounts():
    data = json.loads(ACCOUNTS_FILE.read_text(encoding="utf-8"))
    return data.get("accounts", [])


def load_state():
    if not STATE_FILE.exists() or not STATE_FILE.read_text(encoding="utf-8").strip():
        return {"version": 1, "accounts": {}, "last_run_at": None}
    return decrypt(STATE_FILE.read_text(encoding="utf-8").strip())


def account_url(entry):
    if isinstance(entry, str):
        return entry.strip()
    if isinstance(entry, dict):
        return str(entry.get("url", "")).strip()
    return ""


def run():
    state = load_state()
    reader = AgentReach(os.environ.get("PIKA_AGENT_REACH_COMMAND", "agent-reach"))
    report = []
    for entry in load_accounts():
        url = account_url(entry)
        if not url:
            continue
        if isinstance(entry, dict) and entry.get("enabled") is False:
            continue
        try:
            status, message, posts = reader.read(url)
        except Exception as exc:
            status, message, posts = "error", str(exc), []
        old = state["accounts"].setdefault(url, {"seen_ids": []})
        seen = set(old.get("seen_ids", []))
        new_posts = []
        for post in posts:
            post_id = str(post.get("id") or post.get("url") or post.get("title") or "")
            if post_id and post_id not in seen:
                new_posts.append(post)
                seen.add(post_id)
        old.update({"platform": detect_platform(url), "status": status, "message": message, "seen_ids": list(seen)[-500:], "last_checked_at": now()})
        report.append({"url": url, "platform": detect_platform(url), "status": status, "message": message, "new_posts": new_posts})
    state["last_run_at"] = now()
    STATE_FILE.parent.mkdir(parents=True, exist_ok=True)
    STATE_FILE.write_text(encrypt(state) + "\n", encoding="utf-8")
    output = {"checked_at": state["last_run_at"], "accounts": report}
    print(json.dumps(output, ensure_ascii=False, indent=2))
    Path(os.environ.get("GITHUB_STEP_SUMMARY", "/tmp/pika-summary.md")).write_text(
        "# PIKA AI WATCHER\n\n" + "\n".join(
            f"- `{x['platform']}` — `{x['status']}` — new posts: **{len(x['new_posts'])}** — {x['message']}" for x in report
        ) + "\n", encoding="utf-8")
    Path("watcher-report.json").write_text(json.dumps(output, ensure_ascii=False, indent=2), encoding="utf-8")


if __name__ == "__main__":
    run()
