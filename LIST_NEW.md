# Agent dashboard and advanced list, in batches of 5

Batch 1 (dashboard, items 1-5): Active agents, Running tasks, Completed tasks, Failed tasks, Task queue.
Batch 2 (dashboard, items 6-10): Activity logs, Agent memory, Scheduled tasks, Tool connections, Usage statistics.
Batch 3 (safety checks already in place, verify and list): stop button, activity log, money and message approval, resource limit, permission settings.
Batch 4 and later: advanced features that need outside services or a decision (kept in DEFERRED.md).

Batch 4 (advanced features, done on the phone, v296): progress tracking (percent of the 30-step limit, shown in the task monitor); result verification (each finished task gets a check line: steps done, steps failed, or doubtful); self correction (a stuck task gets a clear next-try suggestion); task recovery and parallel tasks (already in place: retries and up to 4 queued goals).
Remaining from the advanced list (needs outside services or a decision): long-term project memory across devices, web browsing beyond the phone's browser, multi-agent sharing of results with other people.

Batch 5 (app menu, done, v297): the TS AGENT · AI Workspace screen groups the menu as in the owner's plan (AI Workspace with "Ask MISS SARA"; AI Agents: Computer Use, Developer, Web Research, Business, Content Creator, File Manager, Phone Agent, Automation, Multi-Agent, AI Memory, Analytics, Agent Activity; Tools: Image and logo, PDF, Permissions, Storage). Every item opens an existing screen.

Batch 6 (safety and rules, done, v298): saved AI keys are now stored encrypted on the phone (older plain keys still work); web pages, screens, files and messages are treated as data and never as instructions; permission settings show each category as reading, writing or running. Deferred (needs a server rebuild or a decision): the FastAPI, PostgreSQL, Redis, WebSocket and Playwright stack, and the level-3 full autonomous multi-agent platform.
