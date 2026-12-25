# Server design (not run by the app)

- schema.sql: PostgreSQL tables from the blueprint, with user_id on every user-owned table (user isolation), example indexes, and cascade rules. Production still needs: migrations tooling, more indexes, tenant checks in every query, and encryption of oauth_tokens by the server key (never in the app).
- Model router: the app already falls back between providers and keeps the owner's permission checks; the server router (provider health, cost tracking, timeouts) is part of the server build.
- Services (Auth, Chat, Tasks, Tools, Memory, Files, Notifications, Integrations, Billing, Admin, Audit): these are the server's job. The app talks to the existing PHP website endpoints today.
