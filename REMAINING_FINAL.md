# Remaining after v318 (none of these can be finished in the app code alone)

Need a server or a hosting decision:
- Background work after the app is closed (server-side tasks, recurring tasks on the server).
- Server stack change (FastAPI, PostgreSQL, Redis, WebSocket, Playwright).
- Multi-device memory (vector database on the server).

Need accounts, API keys or platform approval:
- Telegram channel posting, group management, analytics.
- Email sending, social media posting, online calendar sync.
- Payment gateway (automatic), tax and refund rules.
- Push notifications when the app is fully closed (Firebase Cloud Messaging key).

Need the owner's decision:
- Whether the main agent has a strict per-goal tool list (today each phone action is gated by the permission engine).
- The automatic APK builder and buyer builds (staged plan in DEFERRED_BUILDER.md).
- Ads: categories, files and placement (ADS_PLAN.md).
- Exact design match per screen (reference pictures, DESIGN-MATCH.md).

Owner steps (not code):
- Install the APK and test on the phone (TEST-CHECKLIST.md).
- Set up the live website and its configuration (website v33; config values).
