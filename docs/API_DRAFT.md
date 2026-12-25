# TS Agent API (draft, v1). Design only: the app uses the website's PHP endpoints today.

Base: https://api.tsagent.example/v1 (example domain; the real domain is decided later).

Auth: POST /auth/register, /auth/login, /auth/logout, /auth/refresh, /auth/forgot-password; GET /auth/me.
Chat: POST /chats; GET /chats; GET /chats/{id}; POST /chats/{id}/messages; PATCH /messages/{id}; DELETE /chats/{id}; GET /chats/{id}/export.
Agents: GET /agents; GET /agents/{id}; POST /agents; PATCH /agents/{id}; POST /agents/{id}/enable|disable; GET /agents/{id}/logs.
Tasks: POST /tasks; GET /tasks; GET /tasks/{id}; POST /tasks/{id}/start|pause|resume|cancel|approve; GET /tasks/{id}/events; GET /tasks/{id}/result.
Memory: GET /memory; POST /memory; GET /memory/search; PATCH /memory/{id}; DELETE /memory/{id}; POST /memory/export.
Tools: GET /tools; GET /tools/{id}; POST /tools/{id}/execute (server-side permission check); GET /tools/{id}/runs; POST /tools/{id}/enable|disable.
Automations: POST /automations; GET /automations; PATCH /automations/{id}; POST /automations/{id}/pause|resume; DELETE /automations/{id}.
Realtime: WebSocket /v1/ws/tasks/{task_id}; events: task.created, task.planning, task.started, agent.assigned, step.completed, approval.required, task.failed, task.completed.

Rules: versioned from day one; every tool execution checked on the server; approval needed for money, deletion and publishing.
