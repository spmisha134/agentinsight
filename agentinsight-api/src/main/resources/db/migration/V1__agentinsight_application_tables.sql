CREATE TABLE IF NOT EXISTS provider_instances (
  id TEXT PRIMARY KEY,
  provider_type TEXT NOT NULL,
  display_name TEXT NOT NULL,
  home_path TEXT NOT NULL,
  active INTEGER NOT NULL DEFAULT 0,
  health_status TEXT NOT NULL,
  support_status TEXT NOT NULL,
  last_validated_at_ms INTEGER,
  created_at_ms INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS provider_health_checks (
  id TEXT PRIMARY KEY,
  provider_instance_id TEXT NOT NULL,
  status TEXT NOT NULL,
  sessions_found INTEGER NOT NULL DEFAULT 0,
  warnings_json TEXT,
  errors_json TEXT,
  checked_at_ms INTEGER NOT NULL,
  FOREIGN KEY (provider_instance_id) REFERENCES provider_instances(id)
);

CREATE TABLE IF NOT EXISTS context_recommendation_cache (
  id TEXT PRIMARY KEY,
  repository_id TEXT,
  task_hash TEXT,
  spec_path TEXT,
  mode TEXT NOT NULL,
  response_json TEXT NOT NULL,
  generated_at_ms INTEGER NOT NULL,
  expires_at_ms INTEGER NOT NULL
);

