# Demo Checklist

## Pre-demo
- Backend running: `./scripts/demo-up.sh`
- Dashboard running: `cd apps/dashboard && npm install && npm run dev`
- Logo present: `apps/dashboard/public/kifiya-logo.png`

## Health checks
- Model service: `curl -s http://localhost:8000/health`
- Decisioning API: `curl -s http://localhost:8080/meta`
- AI service: `curl -s http://localhost:8010/health`

## Live flow
- Open `http://localhost:5173`
- Run Tier 1, Tier 3, Tier 5 demo profiles
- Show top factors and explanation
- Optional guardrail demo:
  - `curl -s http://localhost:8000/infer -H 'Content-Type: application/json' -d @data/sample_requests/guardrail_violation.json`

## Recovery tips
- If model service is slow: `docker compose restart model-service` from `infra/`
- If ports are busy: update `infra/docker-compose.yml` and restart
