CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS decisions (
  decision_id UUID PRIMARY KEY,
  customer_ref TEXT NOT NULL,
  request_id TEXT NOT NULL,
  product_type TEXT NOT NULL,
  as_of TIMESTAMPTZ NOT NULL,
  score DOUBLE PRECISION NOT NULL,
  confidence DOUBLE PRECISION NOT NULL,
  tier INT NOT NULL,
  decision TEXT NOT NULL,
  limit_amount INT NOT NULL,
  currency TEXT NOT NULL,
  reasons_json JSONB NOT NULL,
  top_factors_json JSONB NOT NULL,
  explanation_text TEXT,
  model_version TEXT NOT NULL,
  policy_version TEXT NOT NULL,
  trace_id TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE(request_id)
);

CREATE TABLE IF NOT EXISTS feature_snapshots (
  id UUID PRIMARY KEY,
  decision_id UUID NOT NULL REFERENCES decisions(decision_id) ON DELETE CASCADE,
  features_json JSONB NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS agent_actions (
  action_id UUID PRIMARY KEY,
  decision_id UUID NOT NULL REFERENCES decisions(decision_id) ON DELETE CASCADE,
  agent_id TEXT NOT NULL,
  action_type TEXT NOT NULL,
  override_to_tier INT,
  reason_codes JSONB NOT NULL,
  evidence_json JSONB NOT NULL,
  notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS outcomes (
  outcome_id UUID PRIMARY KEY,
  decision_id UUID NOT NULL REFERENCES decisions(decision_id) ON DELETE CASCADE,
  status TEXT NOT NULL,
  days_late INT,
  observed_at TIMESTAMPTZ NOT NULL,
  recorded_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS case_embeddings (
  id UUID PRIMARY KEY,
  decision_id UUID NOT NULL REFERENCES decisions(decision_id) ON DELETE CASCADE,
  embedding vector(384),
  summary_text TEXT,
  metadata_json JSONB,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_case_embeddings_vector ON case_embeddings USING ivfflat (embedding vector_cosine_ops);
