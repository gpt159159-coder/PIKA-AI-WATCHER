import json
import subprocess
from urllib.parse import urlparse


SUPPORTED = {"tiktok", "facebook", "youtube", "instagram", "x", "reddit"}


def detect_platform(url: str) -> str:
    host = urlparse(url).netloc.lower().split(":")[0]
    if host.startswith("www."):
        host = host[4:]
    if host.endswith("tiktok.com"): return "tiktok"
    if host.endswith("facebook.com") or host.endswith("fb.watch"): return "facebook"
    if host.endswith("youtube.com") or host == "youtu.be": return "youtube"
    if host.endswith("instagram.com"): return "instagram"
    if host.endswith("twitter.com") or host.endswith("x.com"): return "x"
    if host.endswith("reddit.com") or host == "redd.it": return "reddit"
    return "unknown"


def normalize_posts(value) -> list[dict]:
    if isinstance(value, list):
        return [x for x in value if isinstance(x, dict)]
    if isinstance(value, dict):
        for key in ("posts", "items", "results", "data"):
            if isinstance(value.get(key), list):
                return [x for x in value[key] if isinstance(x, dict)]
    return []


class AgentReach:
    def __init__(self, command: str = "agent-reach"):
        self.command = command

    def read(self, url: str, timeout: int = 90) -> tuple[str, str, list[dict]]:
        platform = detect_platform(url)
        if platform not in SUPPORTED:
            return "error", "Nền tảng chưa được hỗ trợ", []
        try:
            proc = subprocess.run(
                [self.command, "read", url], capture_output=True, text=True,
                timeout=timeout, check=False,
            )
        except FileNotFoundError:
            return "pending", "Agent-Reach chưa được cài trên backend", []
        except subprocess.TimeoutExpired:
            return "error", "Agent-Reach timeout khi đọc URL", []
        raw = (proc.stdout or "").strip()
        if proc.returncode != 0:
            return "pending", (proc.stderr or raw or "Agent-Reach không đọc được URL")[-1000:], []
        try:
            payload = json.loads(raw.splitlines()[-1])
        except (json.JSONDecodeError, IndexError):
            return "pending", "Agent-Reach trả về dữ liệu không phải JSON hợp lệ", []
        if not payload.get("ok", True):
            error = payload.get("error", {})
            return "pending", str(error.get("hint") or error.get("message") or "Cần xác thực Agent-Reach"), []
        posts = normalize_posts(payload.get("result", payload))
        return "active", "Kiểm thử Agent-Reach thành công", posts
