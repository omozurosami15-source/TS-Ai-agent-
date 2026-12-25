# Saved for later (needs the owner's decision or material; not to be done now)

1. TS Chat calls and groups: which calls library, the signalling setup, who may call and who may create groups.
2. Notifications when the app is fully closed: Firebase Cloud Messaging server key from the owner's Firebase project.
3. Theme centre, widget centre, plugin centre, plugin marketplace: which themes and widgets, and whether outside plugins are allowed (needs a safety review first).
4. Payment automation and paid plan prices: the payment provider account and the prices.
5. Research claim checking: which trusted fact-check source the owner chooses.
6. Exact design match per screen: one reference picture per screen (see DESIGN-MATCH.md).
7. Live setup and device testing: Google client IDs, Drive API, Firebase rules, OWNER_EMAIL, server keys, and TEST-CHECKLIST.md run by the owner.

## Saved for later: external servers and APIs (not to be done now, even if asked)
8. Any work that needs an outside server, a paid API, or a new API key: image generation providers beyond the current one, speech or video services, Pexels or similar, Google Drive and Firebase changes, payment providers, social-media or app-store APIs, and any cloud service the app would call.
9. Server-side changes that need the owner's hosting access or keys (config.php values, new endpoints on the live site).
These are kept here and are not built until the owner asks for them again after reading this list.

## Saved from the latest list (sections 6 to 14): needs outside services, accounts or decisions
- Email reading and drafting (needs the mail service account).
- Calendar sync with online calendars (needs the account and its API); device calendar stays a later item.
- Social media and Telegram posting, scheduling, analytics, customer message replies (needs platform APIs and tokens).
- Content creator: publishing to Facebook, YouTube or TikTok (needs platform APIs); writing the text itself is done by the AI.
- Weekly and condition-based automation reports that run outside the phone (needs the server side).
- Agent dashboard for many agents (needs a decision on what to show and where).
- Multi-agent orchestrator with a separate verification agent for every task (needs a decision on cost and time).
