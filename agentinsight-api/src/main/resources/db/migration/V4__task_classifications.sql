CREATE TABLE IF NOT EXISTS task_classifications (
  id TEXT PRIMARY KEY,
  repository_id TEXT,
  raw_task TEXT NOT NULL,
  task_type TEXT NOT NULL,
  task_type_confidence REAL NOT NULL,
  domain_candidates_json TEXT NOT NULL,
  extracted_keywords_json TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_task_classifications_repository_created
ON task_classifications(repository_id, created_at_ms DESC);
