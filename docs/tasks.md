# Task Plan

## P0 Must ship
- Monorepo scaffold and docker-compose
- decisioning-api endpoints: /score, /decisions, /review/queue, /agent/actions, /outcomes, /meta
- model-service endpoints: /infer, /evaluate
- Postgres schema and migrations
- Idempotency in /score using request_id
- Persist decision with model_version and policy_version
- Sample requests and synthetic seed dataset
- Basic tests: policy engine, reason validation, API smoke tests

## P1 AI heavy wins
- Embeddings store using pgvector
- Similarity search returns top 3 cases
- RAG explanation with policy, feature definitions, and reason catalog
- Agent copilot suggests required evidence and next action
- Guardrails against prompt injection in stored text

## P2 Learning and robustness
- Outcome ingestion and nightly dataset builder
- Retrain job that updates model_version
- Drift report: tier distribution, default rate by tier, approval rate
- Load test and latency measurement with p95 targets
