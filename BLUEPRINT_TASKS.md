# Blueprint 2.3 task features: status after this step

Done (v303):
- Unique task id: TASK-YYYY-NNNNN (for example TASK-2026-00001), shown on every task.
- Status flow named as in the blueprint: Pending, Planning, Running, Waiting Approval, Verifying, Completed, Failed, Cancelled.
- While the owner is asked to approve an action, the task shows Waiting Approval, then goes back to Running.
- Final report per task (id, goal, status, progress, retries, every step), opened from the task monitor.
- Approval requests list (what was asked, approved or refused) at the top of the task monitor.
- Cancel button for a running task (it stops the agent at the next step and clears the queue).

Still open: the Verifying state is named but the check itself is the result-verification line; a real task history search across days.

## Blueprint 2.9 File manager, batch A (v304)
Done: file metadata (name, size, date, type); classification counts by type; organise into type folders (asks first); ZIP of several chosen files; delete with confirmation. All inside Downloads/TS Agent only.
Still open in 2.9: reading file contents into a summary (text files only for now), and Word/Excel reading (needs a parser).

## Blueprint 2.10 Personal assistant, batch B (v305)
Done: weekly summary (last 7 days of tasks and notes); email draft that opens the owner's mail app (the app does not send mail itself, so no mail account or API is needed); meeting notes saved as notes. Already in place: reminders list, personal notes, daily summary, voice command, schedule management, routine through scheduled goals.
Still open in 2.10: a routine automation builder (repeating daily goals with their own times) and sending mail from the app (needs the owner's mail account and permission).

## Blueprint 2.11 Phone agent, batch C (v306)
Done: find an app by name and open it (one match opens it, several are listed); set a timer (asks the clock app); daily routines (a goal at a set time; it goes to the scheduler, tomorrow's alarm is set again; routines come back after a restart).
Already in place: alarm, calendar, clipboard, notes, phone file search, voice input, screen understanding, app navigation, accessibility automation, text entry.
Still open in 2.11: reading notifications (needs the notification-access grant on the phone and a privacy decision on what is stored).

## Blueprint 2.5 Developer, batch D (v307)
Done on the phone: XML pretty-print, Markdown to HTML, SQL formatting (keywords in capitals, main clauses on new lines), CSS gradient maker, CSS minify, and a simple JS minify (check the result: it only removes comments and blank lines).
Already in place: JSON format and check, regex tester, hash, Base64 and URL encode, project ZIP, code and HTML running, Git and deployment are server-side (still open).

## Telegram automation (v308)
Done: Telegram Business bot connection (token saved encrypted; checked with Telegram); auto-reply to PRIVATE messages only (not groups or channels); voice messages are downloaded and transcribed on the AI server, then answered; a foreground service keeps it listening (with a small notice); a log of what was answered; a switch to turn it off and an option to remove the bot.
Limits: the bot only sees messages sent to the owner's account through the Business chatbot connection (needs Telegram Premium). It cannot read the owner's personal chats otherwise. Replies are text only. It never shares passwords or payment details, and never agrees to pay.

## Chat fixes (v310)
- Open by chat: "খোলো / open / যাও" followed by a screen name opens that screen at once (about 50 screens, in Bangla and English). A phone app name opens the app; if several match, the chat lists them.
- Chat behaviour rules: no bare "I cannot"; when asked to build or fix code, the full code is written at once in fenced blocks (shown as a file card); one question only when essential; open requests are done, not described.

## Fixes from the screenshots (v311)
- Voice: when a question comes by voice, the reply is also spoken aloud.
- Notices: the floating assistant alerts use a sound-and-vibration channel (new channel id, because Android keeps an old channel's silence).
- Apps not on the phone: the chat opens the Play Store search for that name and asks to try again after installing.
- Photos and videos: the flow is pick from gallery first, type the message, then send (nothing uploads on pick). Each photo or video is described by the vision tools; a video is read by frames (and its sound text needs the transcription page, v277).
- Note: the screenshots show the old v16 interface. The current build is v311; install it to see these changes.

## Chat opens the app's own pages (v312)
- "প্রোফাইলে যাও", "সেটিংস খোলো", "ভয়েস মোড", "এআই টুলস", "হিস্ট্রি" now open those pages of the main screen directly from the chat (they are pages of the home screen, not separate screens).
- Ordinary words (প্রোফাইল, পেজ, স্ক্রিন, মেনু, এটা, ইত্যাদি) are never sent to the Play Store search.
- The assistant knows the home buttons and says the exact button to press when it cannot route.
