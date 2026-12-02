# PIKA AI WATCHER Backend

FastAPI + SQLite backend. API yêu cầu header `X-API-Key`; secret chỉ lấy từ biến môi trường `PIKA_API_KEY`.

## Local run

```bash
cd backend
python -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
export PIKA_API_KEY='use-a-long-random-value'
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Agent-Reach được gọi bằng subprocess `agent-reach read <url>`. Backend chỉ chuyển trạng thái sang `active` khi lệnh trả JSON hợp lệ; nếu Agent-Reach thiếu login/tool thì trạng thái vẫn là `pending` hoặc `error`.

## API

- `GET /health`
- `GET /api/v1/accounts`
- `POST /api/v1/accounts` body `{ "url": "https://..." }`
- `POST /api/v1/accounts/{id}/check`
- `PATCH /api/v1/accounts/{id}/enabled` body `{ "enabled": true }`
- `DELETE /api/v1/accounts/{id}`
- `GET /api/v1/posts`

The backend Dockerfile is ready for a cloud host with a persistent `/data` volume. A real public HTTPS endpoint and secret must be supplied by the chosen cloud provider before Android can use live monitoring.

## GitHub-only mode

GitHub Actions runs `backend/github_watcher.py` on a schedule and stores its state in an AES-GCM encrypted `data/state.enc` committed by the workflow. Configure the repository secret `PIKA_STATE_PASSPHRASE` before running `.github/workflows/watcher.yml`. This mode is batch-only: GitHub Actions does not provide a permanent HTTPS REST endpoint for the Android app.
