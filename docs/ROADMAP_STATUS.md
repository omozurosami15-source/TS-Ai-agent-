# Roadmap and acceptance status (parts 13-16 of the blueprint)

## Part 13 Admin panel (web, separate project)
- Done in the website owner panel: order approval, prices, source ZIP, APK and web app management, basic counts.
- Not done: the full web admin (user list, provider and model configuration, agent and tool management, system health). Needs the server project.

## Part 14 Performance and reliability
- In the app: retries with a delay, task timeouts (30 steps, 5 minutes), queue limits, graceful stop, checkpoints through the task events.
- Not done: caching at scale, connection pooling, server monitoring. Need the server.

## Part 15 Roadmap
- Phase 1 (chat, settings): done in the app. Server auth and database: schema written only.
- Phase 2 (agent core): planning, tasks, tool registry, verification: done in the app.
- Phase 3 (essential agents): research, developer, file, content: done (text role agents). Business: partly (reports, customers, stock, P&L).
- Phase 4 (computer and automation): browser sandbox, background work, scheduler, queue: partly on the phone.
- Phase 5 (advanced): parallel tasks and recovery: done. Long-term memory: done on the phone. Multi-agent collaboration: hand-offs only.
- Phase 6 (Android): done in part (voice, accessibility phone agent, notifications).
- Phase 7 (admin and integrations): store, orders, approval done; plugins and integrations not done.
- Phase 8 (launch): security review (done, basic), load tests, backup tests, beta, production: owner steps.

## Part 16 Testing
- Unit tests: a few pure functions can be tested (see app/src/test). They are not run by the current build.
- Android, browser and API tests: need the owner's device and the live server.
