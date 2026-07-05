CREATE TABLE IF NOT EXISTS prompt_optimization_history (
  id TEXT PRIMARY KEY,
  repository_id TEXT,
  task TEXT NOT NULL,
  spec_path TEXT,
  target_agent TEXT NOT NULL,
  size_mode TEXT NOT NULL,
  prompt_text TEXT NOT NULL,
  used_context_recommendations INTEGER NOT NULL,
  context_recommendation_mode TEXT,
  estimated_token_reduction INTEGER NOT NULL,
  metadata_json TEXT,
  created_at_ms INTEGER NOT NULL
);

