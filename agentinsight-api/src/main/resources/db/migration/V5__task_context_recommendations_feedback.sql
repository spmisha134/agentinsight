CREATE TABLE IF NOT EXISTS context_recommendations (
  id TEXT PRIMARY KEY,
  repository_id TEXT,
  task TEXT NOT NULL,
  classification_json TEXT NOT NULL,
  recommended_files_json TEXT NOT NULL,
  avoided_paths_json TEXT NOT NULL,
  optimized_prompt_json TEXT NOT NULL,
  token_estimate_json TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_recommendations_repository_created
ON context_recommendations(repository_id, created_at_ms DESC);

CREATE TABLE IF NOT EXISTS recommendation_feedback (
  id TEXT PRIMARY KEY,
  recommendation_id TEXT NOT NULL,
  repository_id TEXT,
  file_path TEXT,
  feedback_type TEXT NOT NULL,
  comment TEXT,
  created_at_ms INTEGER NOT NULL,
  FOREIGN KEY (recommendation_id) REFERENCES context_recommendations(id)
);

CREATE INDEX IF NOT EXISTS idx_feedback_repository_file
ON recommendation_feedback(repository_id, file_path);
