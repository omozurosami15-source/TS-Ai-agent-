# Pre-live static check (done in code, not on a phone)

Checked now:
- 21 app pages: each has the bridge (ts-bridge.js) and the main AI connection. None calls an AI service directly.
- App list: 29 apps in 5 categories, 500 টাকা each, buy creates an order and opens the TS Gateway payment page.
- App host: a missing page or a stopped page shows a message; it never closes TS Agent.
- Bracket and structure checks pass on every changed file.

Not checked (needs a phone or the live server):
- Each app page opens and runs on a real phone.
- Chat answers from the main AI in each app (needs the owner's API key).
- Purchase to approval to access, with the real gateway and webhook fields.
- Android projects (7): APK builds through CI.
- Icons and layouts on different screen sizes.

Owner steps before going live: see the checklist in TEST-CHECKLIST.md and the list in REMAINING_FINAL.md.
