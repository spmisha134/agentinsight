CREATE TABLE IF NOT EXISTS session_context_usage (
  id TEXT PRIMARY KEY,
  session_id TEXT NOT NULL UNIQUE,
  repository_id TEXT NOT NULL,
  provider_name TEXT NOT NULL,
  model_name TEXT,
  task_type TEXT NOT NULL,
  prompt TEXT,
  prompt_keywords_json TEXT NOT NULL,
  files_read_json TEXT NOT NULL,
  files_modified_json TEXT NOT NULL,
  files_searched_json TEXT NOT NULL,
  commands_json TEXT NOT NULL,
  total_input_tokens INTEGER NOT NULL DEFAULT 0,
  total_output_tokens INTEGER NOT NULL DEFAULT 0,
  cached_tokens INTEGER NOT NULL DEFAULT 0,
  estimated_cost REAL,
  outcome TEXT NOT NULL,
  source_created_at_ms INTEGER NOT NULL DEFAULT 0,
  source_updated_at_ms INTEGER NOT NULL DEFAULT 0,
  created_at_ms INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_context_usage_repository_task_type
ON session_context_usage(repository_id, task_type, created_at_ms DESC);

CREATE INDEX IF NOT EXISTS idx_context_usage_source_updated
ON session_context_usage(source_updated_at_ms DESC);
