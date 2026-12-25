# TS Agent — test checklist (to run on your phone and on the live server)

Run these in order. Tick each one. Write down what happened for any that fail, and send the list (or the crash file from Downloads/TS Agent) back.

## A. Install and start
- [ ] Build on GitHub is green. If red, send the `e:` lines.
- [ ] App opens. Home shows "TS Agent v283" and the trial line.
- [ ] Sign in with Gmail. Trial shows about 72 hours left (not restarted after reinstall).
- [ ] Coins show "∞ (ট্রায়াল)" during the trial.

## B. Chat
- [ ] Type a short message in Bangla, English and Banglish. Replies match the language.
- [ ] "মনে রাখো ..." is saved (Profile > মেমোরি).
- [ ] Attach a photo with +, press send: the picture is described.
- [ ] A long code answer shows as a file card; Copy, Share, ZIP, PDF, Word and Excel each save or open.
- [ ] Summary button shows the steps of the last agent task.

## C. Phone agent (accessibility must be ON)
- [ ] Ask: "open Settings". It opens.
- [ ] Ask for something that asks permission (e.g. send a message). It asks first (Permission settings).
- [ ] Give a goal with "তারপর" (two parts). Both parts run in order.
- [ ] A stuck screen stops after 3 tries with a clear message.
- [ ] Profile > কাজের অবস্থা shows live steps.

## D. Background and schedule
- [ ] Schedule a goal for 5 minutes later (Profile > নির্ধারিত কাজ ও সারি). It runs.
- [ ] Close the app. The notification still appears at the time.
- [ ] Battery setting for TS Agent is "unrestricted".

## E. Backup and restore
- [ ] Profile > ব্যাকআপ যাচাই: "ব্যাকআপ ঠিক আছে" with counts.
- [ ] Turn on Gmail-only restore (server key set). A backup appears in Google Drive.
- [ ] On a second phone with the same Gmail: the data comes back and the app list shows.

## F. Server (website)
- [ ] owner.php: PIN works; a random cookie does not open it.
- [ ] Add a web app (ZIP) and a URL app; both show in Apps; "খুলুন" opens inside TS Agent.
- [ ] APK can be attached and downloaded from Apps.
- [ ] Image maker makes a logo from a name only (OPENAI_KEY set).
- [ ] Video/voice to text returns the spoken words (24 MB or less).
- [ ] Trial endpoint returns the same start time for the same Gmail.

## G. Things that are NOT finished (expected to fail or be limited)
- Full control of any app beyond tap, type, long press, swipe, scroll, back, home, recents, notifications and opening an app by package.
- Checking whether research claims are true (only the links are checked).
- Exact pixel match of every screen to the reference images.
- Learning from past tasks is only a hint from finished tasks on this phone.
