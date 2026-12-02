import json
import sqlite3
from datetime import datetime, timezone
from pathlib import Path
from typing import Any


def utc_now() -> str:
    return datetime.now(timezone.utc).isoformat()


class Database:
    def __init__(self, path: str):
        self.path = path
        Path(path).parent.mkdir(parents=True, exist_ok=True)
        self.init_schema()

    def connect(self):
        conn = sqlite3.connect(self.path)
        conn.row_factory = sqlite3.Row
        return conn

    def init_schema(self):
        with self.connect() as conn:
            conn.executescript("""
            CREATE TABLE IF NOT EXISTS accounts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url TEXT NOT NULL UNIQUE,
                platform TEXT NOT NULL,
                enabled INTEGER NOT NULL DEFAULT 1,
                status TEXT NOT NULL DEFAULT 'pending',
                status_message TEXT NOT NULL DEFAULT '',
                last_checked_at TEXT,
                created_at TEXT NOT NULL
            );
            CREATE TABLE IF NOT EXISTS posts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                account_id INTEGER NOT NULL REFERENCES accounts(id),
                external_id TEXT NOT NULL,
                title TEXT NOT NULL DEFAULT '',
                url TEXT NOT NULL DEFAULT '',
                content TEXT NOT NULL DEFAULT '',
                published_at TEXT,
                fetched_at TEXT NOT NULL,
                UNIQUE(account_id, external_id)
            );
            """)

    def list_accounts(self) -> list[dict[str, Any]]:
        with self.connect() as conn:
            return [dict(r) for r in conn.execute("SELECT * FROM accounts ORDER BY id DESC")]

    def get_account(self, account_id: int):
        with self.connect() as conn:
            row = conn.execute("SELECT * FROM accounts WHERE id = ?", (account_id,)).fetchone()
            return dict(row) if row else None

    def add_account(self, url: str, platform: str) -> dict[str, Any]:
        with self.connect() as conn:
            conn.execute(
                "INSERT OR IGNORE INTO accounts(url, platform, created_at) VALUES(?,?,?)",
                (url, platform, utc_now()),
            )
        return self.get_by_url(url)

    def get_by_url(self, url: str):
        with self.connect() as conn:
            row = conn.execute("SELECT * FROM accounts WHERE url = ?", (url,)).fetchone()
            return dict(row) if row else None

    def set_account_status(self, account_id: int, status: str, message: str):
        with self.connect() as conn:
            conn.execute(
                "UPDATE accounts SET status=?, status_message=?, last_checked_at=? WHERE id=?",
                (status, message[:1000], utc_now(), account_id),
            )

    def set_enabled(self, account_id: int, enabled: bool):
        with self.connect() as conn:
            conn.execute("UPDATE accounts SET enabled=? WHERE id=?", (int(enabled), account_id))

    def delete_account(self, account_id: int):
        with self.connect() as conn:
            conn.execute("DELETE FROM posts WHERE account_id=?", (account_id,))
            conn.execute("DELETE FROM accounts WHERE id=?", (account_id,))

    def insert_posts(self, account_id: int, posts: list[dict[str, Any]]) -> int:
        inserted = 0
        with self.connect() as conn:
            for post in posts:
                external_id = str(post.get("id") or post.get("url") or post.get("title") or "")
                if not external_id:
                    continue
                cur = conn.execute(
                    """INSERT OR IGNORE INTO posts(account_id, external_id, title, url, content, published_at, fetched_at)
                       VALUES(?,?,?,?,?,?,?)""",
                    (account_id, external_id, str(post.get("title", "")), str(post.get("url", "")),
                     str(post.get("content", "")), post.get("published_at"), utc_now()),
                )
                inserted += cur.rowcount
        return inserted

    def list_posts(self, account_id: int | None = None, limit: int = 100):
        with self.connect() as conn:
            if account_id:
                rows = conn.execute("SELECT * FROM posts WHERE account_id=? ORDER BY id DESC LIMIT ?", (account_id, limit))
            else:
                rows = conn.execute("SELECT * FROM posts ORDER BY id DESC LIMIT ?", (limit,))
            return [dict(r) for r in rows]
