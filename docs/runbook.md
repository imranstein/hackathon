# Runbook

## Prereqs
- Docker and Docker Compose
- Python 3.10+ if running services locally
- Java 21 or Java 17 for Spring Boot if running locally

## Quick start (containers)
1. cd infra
2. docker compose up -d
3. Verify:
   - Postgres: localhost:5434
   - decisioning-api: localhost:8080
   - model-service: localhost:8000
   - ai-service: localhost:8010

## Quick start (demo)
- `./scripts/demo-up.sh`

## Demo checklist
- `docs/demo-checklist.md`

## Health checks
- Model service: `http://localhost:8000/health`
- Decisioning API: `http://localhost:8080/meta`
- AI service: `http://localhost:8010/health`

## Seed data
- Synthetic training data: data/synthetic/train.csv
- Sample score requests: data/sample_requests/*.json

## Notes
- LLM is optional. You can run ai-service in stub mode for hackathon speed.
- Do not store raw PII in logs or embeddings text.
