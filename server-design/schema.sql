-- TS Agent server schema (PostgreSQL). Design only: it is not run by the app.
-- Every user-owned table carries user_id, and every query must filter by it (user isolation).

CREATE TABLE users (
  id UUID PRIMARY KEY,
  email VARCHAR(255) UNIQUE NOT NULL,
  password_hash TEXT,
  display_name VARCHAR(120),
  status VARCHAR(30) NOT NULL DEFAULT 'active',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE user_profiles (user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE, bio TEXT, avatar_url TEXT);
CREATE TABLE user_settings (user_id UUID REFERENCES users(id) ON DELETE CASCADE, key VARCHAR(80) NOT NULL, value JSONB, PRIMARY KEY (user_id, key));

CREATE TABLE ai_providers (id UUID PRIMARY KEY, name VARCHAR(60) NOT NULL, enabled BOOLEAN NOT NULL DEFAULT true);
CREATE TABLE ai_models (id UUID PRIMARY KEY, provider_id UUID REFERENCES ai_providers(id), model_name VARCHAR(120) NOT NULL, purpose VARCHAR(40), enabled BOOLEAN NOT NULL DEFAULT true);

CREATE TABLE conversations (id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, title TEXT, pinned BOOLEAN NOT NULL DEFAULT false, folder VARCHAR(40), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE messages (id UUID PRIMARY KEY, conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE, role VARCHAR(20) NOT NULL, content TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE attachments (id UUID PRIMARY KEY, conversation_id UUID REFERENCES conversations(id) ON DELETE CASCADE, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, kind VARCHAR(20), storage_key TEXT NOT NULL, size_bytes BIGINT, created_at TIMESTAMPTZ NOT NULL DEFAULT now());

CREATE TABLE agents (id UUID PRIMARY KEY, name VARCHAR(100) NOT NULL, description TEXT, agent_type VARCHAR(50), model_id UUID REFERENCES ai_models(id), status VARCHAR(30) NOT NULL DEFAULT 'active', version VARCHAR(30), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE agent_versions (id UUID PRIMARY KEY, agent_id UUID NOT NULL REFERENCES agents(id) ON DELETE CASCADE, version VARCHAR(30) NOT NULL, notes TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE agent_permissions (agent_id UUID REFERENCES agents(id) ON DELETE CASCADE, user_id UUID REFERENCES users(id) ON DELETE CASCADE, permission VARCHAR(40) NOT NULL, PRIMARY KEY (agent_id, user_id, permission));

CREATE TABLE tasks (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  display_id VARCHAR(30) UNIQUE,
  title TEXT,
  description TEXT,
  status VARCHAR(40) NOT NULL,
  priority VARCHAR(20),
  risk_level VARCHAR(20),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  started_at TIMESTAMPTZ,
  completed_at TIMESTAMPTZ
);
CREATE INDEX tasks_user_status ON tasks(user_id, status);

CREATE TABLE task_steps (
  id UUID PRIMARY KEY,
  task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
  agent_id UUID REFERENCES agents(id),
  step_order INTEGER NOT NULL,
  title TEXT,
  input_data JSONB,
  output_data JSONB,
  status VARCHAR(40) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  completed_at TIMESTAMPTZ
);
CREATE TABLE task_dependencies (step_id UUID REFERENCES task_steps(id) ON DELETE CASCADE, depends_on UUID REFERENCES task_steps(id) ON DELETE CASCADE, PRIMARY KEY (step_id, depends_on));
CREATE TABLE task_runs (id UUID PRIMARY KEY, task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE, started_at TIMESTAMPTZ NOT NULL DEFAULT now(), ended_at TIMESTAMPTZ, result TEXT);
CREATE TABLE task_events (id BIGSERIAL PRIMARY KEY, task_id UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE, text TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE agent_messages (id BIGSERIAL PRIMARY KEY, task_id UUID REFERENCES tasks(id) ON DELETE CASCADE, sender_agent_id UUID REFERENCES agents(id), receiver_agent_id UUID REFERENCES agents(id), message_type VARCHAR(30), status VARCHAR(30), input_data JSONB, output_data JSONB, created_at TIMESTAMPTZ NOT NULL DEFAULT now());

CREATE TABLE tools (id VARCHAR(60) PRIMARY KEY, name VARCHAR(100), category VARCHAR(40), permission_level VARCHAR(20), enabled BOOLEAN NOT NULL DEFAULT true, version VARCHAR(20), timeout_seconds INTEGER, rate_limit_per_min INTEGER);
CREATE TABLE tool_runs (id UUID PRIMARY KEY, tool_id VARCHAR(60) REFERENCES tools(id), task_run_id UUID REFERENCES task_runs(id) ON DELETE CASCADE, status VARCHAR(30), started_at TIMESTAMPTZ NOT NULL DEFAULT now(), ended_at TIMESTAMPTZ);

CREATE TABLE integrations (id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, provider VARCHAR(60) NOT NULL, account_label VARCHAR(120), status VARCHAR(30), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE oauth_tokens (integration_id UUID PRIMARY KEY REFERENCES integrations(id) ON DELETE CASCADE, encrypted_token BYTEA NOT NULL, expires_at TIMESTAMPTZ);

CREATE TABLE memories (id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, memory_type VARCHAR(30) NOT NULL, content TEXT NOT NULL, expires_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE memory_embeddings (memory_id UUID PRIMARY KEY REFERENCES memories(id) ON DELETE CASCADE, embedding VECTOR(1536));

CREATE TABLE scheduled_tasks (id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, goal TEXT NOT NULL, run_at TIMESTAMPTZ, recurrence VARCHAR(60), enabled BOOLEAN NOT NULL DEFAULT true);
CREATE TABLE notifications (id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, text TEXT, read_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE usage_logs (id BIGSERIAL PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, provider VARCHAR(40), model VARCHAR(120), tokens_in INTEGER, tokens_out INTEGER, cost_usd NUMERIC(10,4), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE subscriptions (id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, plan VARCHAR(40), status VARCHAR(30), starts_at TIMESTAMPTZ, ends_at TIMESTAMPTZ);
CREATE TABLE audit_logs (id BIGSERIAL PRIMARY KEY, user_id UUID REFERENCES users(id) ON DELETE SET NULL, action VARCHAR(80) NOT NULL, detail JSONB, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE feedback (id UUID PRIMARY KEY, user_id UUID REFERENCES users(id) ON DELETE SET NULL, message_id UUID REFERENCES messages(id) ON DELETE CASCADE, rating SMALLINT, comment TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE projects (id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, name VARCHAR(120), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE project_files (id UUID PRIMARY KEY, project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE, path TEXT NOT NULL, storage_key TEXT, size_bytes BIGINT, updated_at TIMESTAMPTZ NOT NULL DEFAULT now());
