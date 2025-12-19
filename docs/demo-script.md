# Demo Script (10-12 minutes)

## 0. Prep (2 min)
- Start backend: `./scripts/demo-up.sh`
- Start dashboard:
  - `cd apps/dashboard`
  - `npm install`
  - `npm run dev`
- Open `http://localhost:5173`

## 1. Problem (1 min)
- Financial inclusion requires decisions that are fast, explainable, and auditable.
- Traditional bureaus miss alternative data that reflects real cash flow behavior.

## 2. Live scoring (3 min)
- Click a demo profile (Tier 1 / Tier 3 / Tier 5).
- Run assessment and narrate:
  - risk score, confidence, tier, decision, credit limit
  - top contributing factors
  - explainability box + AI insights

## 3. Guardrails (2 min)
- Show that prohibited attributes are blocked:
  - `curl -s http://localhost:8080/score -H 'Content-Type: application/json' -d @data/sample_requests/score_guardrail_violation.json`
- Call out protected attributes are rejected by design.

## 4. API credibility (2 min)
- Show `POST /score` and `GET /meta`:
  - `curl -s http://localhost:8080/meta`
  - `curl -s http://localhost:8080/score -H 'Content-Type: application/json' -d @data/sample_requests/score_demo_tier3.json`

## 5. Close (1 min)
- Deterministic tiering, auditable guardrails, explainable outcomes.
- Ready for human-in-the-loop review, portfolio monitoring, and scale.
