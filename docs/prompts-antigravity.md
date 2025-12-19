# Antigravity Prompts

## Mission Control prompt
Build Credit Tier AI monorepo with decisioning-api, model-service, and ai-service.
Constraints:
- LLM must not decide approve or reject. LLM is for explanation and guidance only.
- /score must be idempotent using request_id.
- Decisions must store model_version and policy_version.
Deliverables:
- docker-compose up works
- demo UI can score a case and show tier, similar cases, and explanation
- tests and docs included

## Backend prompt
Implement decisioning-api endpoints:
POST /score, GET /decisions, GET /review/queue, POST /agent/actions, POST /outcomes, GET /meta.
Validate agent reason codes against docs/reason-catalog-v1.yaml required fields schema.
Implement policy engine from docs/policy-v1.yaml.

## Model prompt
Implement model-service /infer and /evaluate.
Return risk_score, confidence, top_factors, model_version.
Use data/synthetic/train.csv for evaluation.

## AI prompt
Implement ai-service /embed, /similar, /explain.
Store embeddings in pgvector and return top 3 similar cases.
RAG corpus should include policy YAML and reason catalog YAML.
