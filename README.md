# PulseOps

API uptime monitoring — projects, HTTP checks, incidents, and alerts.

## Stack

React, Spring Boot 3, Java 21, PostgreSQL, Redis Streams, Docker, Prometheus, Grafana.

## Run

```bash
git clone https://github.com/lakshikasharma09/api-monitoring-platform.git
cd api-monitoring-platform
docker compose up --build
```

| Service | URL |
|---|---|
| App | http://localhost:5173 |
| API | http://localhost:8080 |
| Swagger | http://localhost:8080/swagger-ui.html |

Login: `demo@pulseops.dev` / `demo123`

Without Docker: Postgres + Redis on localhost, then `mvn spring-boot:run` in `backend` and `npm install && npm run dev` in `frontend`.

Optional: `DATABASE_URL` in a root `.env` points the backend at an external Postgres.

## Deploy

Render Blueprint (`render.yaml`). Set `DATABASE_URL` on the backend and `VITE_API_BASE_URL` on the frontend after the API is live.
