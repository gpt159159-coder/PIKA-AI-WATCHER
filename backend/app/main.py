import asyncio
import logging
from contextlib import asynccontextmanager
from typing import Any

from fastapi import Depends, FastAPI, Header, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from pydantic import AnyHttpUrl, BaseModel, Field

from .agent_reach import AgentReach, detect_platform
from .config import get_settings
from .db import Database

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("pika")
settings = get_settings()
db = Database(settings.database_path)
reader = AgentReach(settings.agent_reach_command)


class AccountIn(BaseModel):
    url: AnyHttpUrl


class EnableIn(BaseModel):
    enabled: bool


def require_api_key(x_api_key: str | None = Header(default=None)):
    if not settings.api_key:
        raise HTTPException(503, "Backend chưa cấu hình PIKA_API_KEY")
    if x_api_key != settings.api_key:
        raise HTTPException(401, "API key không hợp lệ")


async def check_account(account: dict[str, Any]):
    status, message, posts = await asyncio.to_thread(reader.read, account["url"])
    db.set_account_status(account["id"], status, message)
    new_count = db.insert_posts(account["id"], posts) if status == "active" else 0
    log.info("checked account_id=%s status=%s new_posts=%s", account["id"], status, new_count)
    return {"status": status, "message": message, "new_posts": new_count}


async def scheduler_loop():
    while True:
        try:
            for account in db.list_accounts():
                if account["enabled"]:
                    await check_account(account)
        except Exception:
            log.exception("watcher cycle failed; will retry")
        await asyncio.sleep(max(60, settings.check_interval_minutes * 60))


@asynccontextmanager
async def lifespan(app: FastAPI):
    task = asyncio.create_task(scheduler_loop())
    yield
    task.cancel()
    try:
        await task
    except asyncio.CancelledError:
        pass


app = FastAPI(title="PIKA AI WATCHER API", version="1.0.0", lifespan=lifespan)
if settings.cors_origin_list:
    app.add_middleware(CORSMiddleware, allow_origins=settings.cors_origin_list, allow_methods=["*"], allow_headers=["*"])


@app.get("/health")
def health():
    return {"ok": True, "service": "pika-ai-watcher", "agent_reach_command": settings.agent_reach_command}


@app.get("/api/v1/accounts", dependencies=[Depends(require_api_key)])
def accounts():
    return {"accounts": db.list_accounts()}


@app.post("/api/v1/accounts", dependencies=[Depends(require_api_key)])
def add_account(body: AccountIn):
    url = str(body.url)
    platform = detect_platform(url)
    if platform == "unknown":
        raise HTTPException(422, "Chưa nhận diện được nền tảng từ URL")
    return db.add_account(url, platform)


@app.post("/api/v1/accounts/{account_id}/check", dependencies=[Depends(require_api_key)])
async def check(account_id: int):
    account = db.get_account(account_id)
    if not account:
        raise HTTPException(404, "Không tìm thấy tài khoản")
    return await check_account(account)


@app.patch("/api/v1/accounts/{account_id}/enabled", dependencies=[Depends(require_api_key)])
def enable(account_id: int, body: EnableIn):
    if not db.get_account(account_id):
        raise HTTPException(404, "Không tìm thấy tài khoản")
    db.set_enabled(account_id, body.enabled)
    return db.get_account(account_id)


@app.delete("/api/v1/accounts/{account_id}", dependencies=[Depends(require_api_key)])
def delete(account_id: int):
    if not db.get_account(account_id):
        raise HTTPException(404, "Không tìm thấy tài khoản")
    db.delete_account(account_id)
    return {"deleted": True}


@app.get("/api/v1/posts", dependencies=[Depends(require_api_key)])
def posts(account_id: int | None = Query(default=None), limit: int = Query(default=100, ge=1, le=500)):
    return {"posts": db.list_posts(account_id, limit)}
