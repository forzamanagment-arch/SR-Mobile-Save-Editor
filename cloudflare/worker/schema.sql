CREATE TABLE IF NOT EXISTS saves (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  version TEXT NOT NULL,
  tags_json TEXT NOT NULL,
  sha256 TEXT NOT NULL UNIQUE,
  object_key TEXT NOT NULL UNIQUE,
  photo_key TEXT,
  delete_token_hash TEXT NOT NULL,
  created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_saves_created_at ON saves(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_saves_version ON saves(version);
