# Testing Parameters

## Reliability
- Success rate >= 95% for 200 /score requests
- Idempotency: same request_id returns same decision_id

## Performance
- /score p95 <= 2s
- /infer p95 <= 300ms

## Model quality
- F1 >= 0.70 on synthetic dataset
- Tier monotonicity sanity check:
  Tier 1 default rate < Tier 2 < Tier 3 < Tier 4 < Tier 5

## AI quality
- Tier and reasons must not change due to LLM output.
- Explanation should reference reason codes and top factors.

## Security
- No raw PII in logs
- RBAC basic enforcement for agent endpoints
