CREATE TABLE IF NOT EXISTS schema_version (version INTEGER PRIMARY KEY, applied_at TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS accounts (
  id TEXT PRIMARY KEY,
  email TEXT NOT NULL UNIQUE,
  display_name TEXT NOT NULL,
  password_hash TEXT NOT NULL,
  created_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS auth_sessions (
  token_hash TEXT PRIMARY KEY,
  account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  expires_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_auth_sessions_expiry ON auth_sessions(expires_at);
CREATE TABLE IF NOT EXISTS password_reset_codes (
  account_id TEXT PRIMARY KEY REFERENCES accounts(id) ON DELETE CASCADE,
  code_hash TEXT NOT NULL,
  expires_at INTEGER NOT NULL,
  attempts INTEGER NOT NULL DEFAULT 0,
  requested_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS planner_items (
  id TEXT PRIMARY KEY,
  owner_id TEXT REFERENCES accounts(id) ON DELETE CASCADE,
  item_type TEXT NOT NULL,
  title TEXT NOT NULL,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  sync_version INTEGER NOT NULL DEFAULT 1,
  payload TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_planner_items_type ON planner_items(item_type);
CREATE INDEX IF NOT EXISTS idx_planner_items_updated ON planner_items(updated_at);
CREATE TABLE IF NOT EXISTS task_tags (task_id TEXT NOT NULL REFERENCES planner_items(id) ON DELETE CASCADE, tag TEXT NOT NULL, PRIMARY KEY(task_id, tag));
CREATE INDEX IF NOT EXISTS idx_task_tags_tag ON task_tags(tag);
CREATE TABLE IF NOT EXISTS earned_badges (
  account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  badge_id TEXT NOT NULL,
  earned_at TEXT NOT NULL,
  PRIMARY KEY(account_id, badge_id)
);
CREATE TABLE IF NOT EXISTS booster_uses (
  id TEXT PRIMARY KEY,
  account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
  booster_id TEXT NOT NULL,
  used_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_booster_uses_account ON booster_uses(account_id, used_at);
