# Blueprint Parts 2.12 to 5: status after this step (v317)

Done now:
- Agent messages carry a task id, a message type, a status and a timestamp (structured fields, blueprint 3.2).
- Each task shows its lifecycle stage (Input, Plan, Execute, Monitor, Verify, Retry, Deliver, Archive; blueprint 4.1).
- Each plan records a risk level (low, medium, high), from the goal's words (blueprint 4.2).
- The task queue can be paused and resumed; a paused queue starts nothing new (blueprint 4.4).

Already in place: task retries, queue, schedules, memory, agent roles, task monitor, approvals.

Still open (need a server, accounts, or a decision):
- Server-side background tasks that run after the app is closed (needs a server).
- Telegram channel posting, group management, analytics (needs platform APIs and accounts). Bot code generation and reply drafts are done through the AI.
- Agents using only their own tools (a per-role tool policy inside the loop; a design decision for the owner).
- Part 5 memory types beyond the current memory store (decision on the memory design).
