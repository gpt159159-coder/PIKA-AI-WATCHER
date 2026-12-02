import os
from fastapi.testclient import TestClient

os.environ["PIKA_API_KEY"] = "test-key"
os.environ["PIKA_DATABASE_PATH"] = "/tmp/pika-test.db"

from app.main import app  # noqa: E402

client = TestClient(app)


def test_health():
    assert client.get("/health").status_code == 200


def test_api_requires_key():
    assert client.get("/api/v1/accounts").status_code == 401


def test_add_facebook_url():
    r = client.post("/api/v1/accounts", headers={"X-API-Key": "test-key"}, json={"url": "https://www.facebook.com/share/example/"})
    assert r.status_code == 200
    assert r.json()["platform"] == "facebook"
