# What remains and what it needs

Done in this step: the home-screen widget (QuickWidget) now shows the app version and the trial time left.

Remaining, with what is needed from the owner:
1. TS Chat calls and groups: a calls library (WebRTC), a signalling setup (Firebase rules), and the owner's decisions on who can call and create groups.
2. Notifications when the app is fully closed: Firebase Cloud Messaging server key (owner's Firebase project).
3. Widget centre, theme centre, plugin centre, plugin marketplace: owner's decisions on which themes, which widgets, and whether outside plugins are allowed (outside code needs a safety review first).
4. Several agents working at the same time: an owner decision on limits (cost, phone battery).
5. Payment automation and paid plan prices: owner decision and the payment provider's account.
6. Research claim checking: needs a fact-check source the owner chooses (cannot be done by links alone).
7. Exact design match per screen: one reference picture per screen (DESIGN-MATCH.md).
8. Live setup by the owner: Google client IDs, Drive API, Firebase rules, OWNER_EMAIL, server keys, and the real device test (TEST-CHECKLIST.md).
