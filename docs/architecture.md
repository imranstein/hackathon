# Credit Tier AI
AI heavy credit tiering and decisioning platform with agent workflow, audit, similarity search, and RAG explanations.

## Components
- decisioning-api (Spring Boot)
- model-service (FastAPI)
- ai-service (LLM, embeddings, pgvector similarity, RAG)
- Postgres with pgvector

## Core idea
- Model produces a risk score and confidence.
- Policy maps score to Tier 1 to 5 plus a decision and limit.
- Agents can adjust only via structured reason codes with evidence.
- AI explains decisions and recommends next steps but never changes the tier or decision.

## Request flow
1. Client calls POST /score with request_id, customer_ref, product_type, as_of, and features.
2. decisioning-api calls model-service /infer.
3. decisioning-api applies policy rules from docs/policy-v1.yaml.
4. decisioning-api calls ai-service for embeddings, similar cases, and RAG explanation.
5. decision is stored with model_version and policy_version and returned.

## Agent workflow
- Low confidence or borderline score routes to REVIEW.
- Agent logs actions via POST /agent/actions with reason codes and evidence.
- System can rescore and store a full audit trail.

## Learning loop
- Outcomes are ingested via POST /outcomes.
- Nightly retrain job builds a dataset from features, reasons, and outcomes.
- Model registry increments model_version and drift metrics are tracked.
