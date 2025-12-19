#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

cd "${ROOT_DIR}/infra"

docker compose up -d

cat <<'INFO'

Demo stack is starting.

Services:
- Postgres:         localhost:5434
- Decisioning API:  http://localhost:8080
- Model Service:    http://localhost:8000
- AI Service:       http://localhost:8010

Next:
- Start the dashboard:
  cd apps/dashboard
  npm install
  npm run dev

Open: http://localhost:5173
INFO
