# Plan rights change

## Free plan
- Uses the user's own API key, no usage limit.
- No paid features: phone actions, floating assistant, autoplay, web search are blocked (Entitlements.premium).
- Basic chat and inbox messages only.

## Plan 1 (p1)
- Companion persona. Note: the companion still starts only after owner login (Persona.kt), as set in the owner-mode requirement. The sales text says so.

## Plan 2 (p2)
- Everything in Plan 1, plus phone actions, floating assistant, autoplay, web search.

## Coins (placeholder)
- Monthly coins: free 0, Plan 1 3,000, Plan 2 10,000, owner unlimited.
- PlanRights.monthlyCoins holds these values. They are not enforced yet.

## Not done yet (needs the server)
- Sign-up bonus (1000 coins) and daily login bonus (200 coins).
- Coin counting and spending for the platform API.
- Admin panel to change plans, coins and prices.
- Purchase/payment flow. Plans are still unlocked by code.
- Paid plans calling the platform API instead of the user's key.
- Sign-up, login and remove buttons in Settings to be removed.

## Architecture
- PlanRights.kt is the single rights list. Entitlements.can() checks it.

## Owner fixes (v3)
- OwnerAuth.login: the owner passphrase can be created only on a phone that already holds the owner plan (owner code redeemed). Before, any phone could create it without the code.
- Settings: LOGIN, SIGN UP and "LOG OUT OF WEBSITE" buttons removed.

## Known limit (needs the server)
- Owner and plan codes are local. Redeeming the same code on another phone still works, because the app cannot track codes across phones. Fix: server-side single-use or device-bound codes.

## Feature switches (v4)
- FeatureSwitches.kt: companion, sara_watch, owner_mode. Off = ordinary users do not see the control or run the feature. Owner plan always sees them.
- Read from docs/feature_switches.json in the repo (set Config.GITHUB_REPO first). No file = all ON.
- Settings hides the controls via FeatureSwitches.apply(); Persona and Reminders check the companion switch.
- Later: admin panel writes these values to the server instead of the GitHub file.

## Build fix (v5)
- Glyphs.kt: BitmapDrawable import corrected to android.graphics.drawable.BitmapDrawable. This fixed the compileDebugKotlin errors (unresolved reference, ImageSpan overload ambiguity).

## Logo fixes (v6)
- ProfilePhoto (Profile screen) loads ms_sara_logo.png first, so the MS Sara logo shows instead of the masked avatar.
- Home logo (HudKit) and profile photo get a lit purple backdrop and a brightness boost, so the dark logo is visible.

## Same design for Plan 1 and Plan 2 (v7)
- Plan 2 is drawn with Plan 1's 3D scene, model (plan_01.glb), accent colour and motion label. Names, descriptions and AI roles stay separate.
- Plan3DView.lookOf(n) decides which design a plan uses; PlanDashboardActivity.motionIndex(n) decides the motion label.

## Plan 3 design (v8)
- The uploaded reference picture is saved as assets/plan_designs/plan_03_scene.png.
- Plan 3 shows that picture with a slow zoom animation and the existing overlay effects. Other plans keep the 3D view.
- Limit: a picture is not a 3D model. For a live 3D version, a GLB model for Plan 3 is needed.

## Plan 4 design (v9)
- Reference picture saved as assets/plan_designs/plan_04_scene.png (holographic brain).
- Plan 4 uses the same picture mode as Plan 3 (slow zoom, overlay effects). The picture for each plan is set in planArtFiles in PlanDashboardActivity.
- Plans 1, 2 and 5-17 keep the 3D view.

## Premium design screen (v10)
- New PremiumActivity: MISS SARA premium screen (orb animation, tiles for Chat, Voice, Vision Lab, Diagram, Premium Plans, Payment Panel, Settings, Admin Panel for owner).
- PlanRights.Feature.PREMIUM_DESIGN, included in Plan 2 and owner.
- The main REVIEW button opens PremiumActivity for entitled phones; others see the old review unchanged. The classic home is not changed.
- Manifest registers PremiumActivity.
- Not done: other reference images (1-4) are not used. Tiles open the existing screens; they are not separate new features.

## 17 premium pages (v11)
- PremiumDesigns.kt: 17 designs (style, accent colour, hero name, tagline), one per plan.
- PremiumBgView.kt: animated hero drawn in code (waves, node network, perspective grid, glowing orb, bar panels, rotating rings, radar scan).
- PremiumActivity.kt: one page per plan, opened by REVIEW for entitled phones. Each page has its hero, its own plan AI (Llm.complete with the plan's role) and quick access to the existing screens.
- Limit: the designs are code approximations of the reference pictures, not copies. Each design is distinct by style, colour and name.

## Pictures, Vision Lab, Diagram (v12)
- Reference pictures added to assets/plan_designs/rich_XX.png and mapped in PremiumPictures (plans 1, 2, 5-9, 13; plans 3 and 4 keep their pictures).
- PREMIUM_DESIGN now for Plan 1 and up (all 17 pages, animated code design). PREMIUM_RICH for Plan 2 and owner (picture designs).
- VisionLabActivity: pick a picture, ask the AI (Llm.completeVision with the Vision Lab role).
- DiagramActivity: describe a process, the AI writes Mermaid code, drawn in a WebView (Mermaid from jsdelivr CDN).
- Both registered in the manifest and opened from the premium page tiles.

## Paid AI tools, Security, Help (v13)
- AI tools (translator, text writer, code helper, summarizer, web search, file analyzer, image maker) are paid: Feature.AI_TOOLS for Plan 1 and up, owner has all. AI Chat and Voice Mode are free. Free users see a dialog with a link to the plans.
- Security (profile): shows owner mode, accessibility and overlay status; lock owner mode; owner login; opens the permission settings.
- Help (profile): Terms, Privacy, Copyright and Contact pages on the website (Config.SERVER), Telegram channel and the setup guide.
- Not done: Image Maker needs an image-generation API (the text AI cannot create images). Notifications, Appearance and Language still use the existing screens.

## Chat answers cut short (v14)
- Causes found: (1) every reply had to be the phone-agent JSON format; a plain-text answer was discarded and the loop retried silently, so the user saw one short line or nothing; (2) the prompt asked for concise voice replies, which shortened answers; (3) Voice read-out was capped at 1,500 characters.
- Fixes: plain-text answers are shown and spoken in full; the prompt asks for the full answer; the read-out limit is 4,000 characters.
- Note: the free model (gemma free) follows the JSON format poorly. A stronger model in SETTINGS gives better answers.

## Profile pages with real settings (v15)
- Security: owner mode status, lock, owner login, change passphrase, owner login length (1, 7 or 30 days), clear chat history, clear saved memory (owner), accessibility and overlay settings.
- Appearance: reduce motion (stops the animated pages), floating assistant on/off.
- Language: voice language (English, Bangla, Hindi), reply language (auto, English, Bangla; added to every AI request).
- Notifications: reminder alerts on/off, test notification, system notification settings.

## Owner code (v16)
- Only one owner code unlocks owner mode: the code given by the owner. Stored as a SHA-256 hash (id c-owner-1) in app/assets/coupons.json and docs/coupons.json.
- The old owner entry (c001) is revoked in both files, so an older copy of the file cannot bring it back.

## Full audit fixes (v17)
- Plan 2 now includes AI_TOOLS (it was missing; Plan 2 buyers would have been locked out of the AI tools).
- Config.GITHUB_REPO set to omozurosami15-source/TS-Ai-agent-, so feature switches, notices and coupon updates load from GitHub.
- Static checks passed: manifest XML, coupon and switch JSON, no conflict markers, brace balance in every app file.
- Not verified here: a real Kotlin compile and the APK run. Those happen in GitHub Actions and on the phone.

## Reply cut off by the microphone (v18)
- Cause: while the phone spoke, the mic kept listening. The phone's own voice came back into the mic, and the echo check often failed to match it, so the app treated it as the user interrupting and stopped the reply after the first line. Partial results and the start of speech also stopped the reply.
- Fix: the mic is off while a reply is spoken (listen() refuses to start; the recognizer is cancelled when a reply starts). Results that arrive during a reply are ignored. Listening restarts when the reply ends. Only the ABORT button stops a reply.
- Applies to the main screen and the floating assistant.
- Trade-off: the user cannot interrupt by voice during a reply; use ABORT. Voice interruption can be added back later with headset-only detection.

## Plan 1 page only (v19)
- Removed the previous premium designs (animated code designs and the picture pages for plans 2-17) and their pictures. Plans 3 and 4 no longer show pictures on the plan screen.
- REVIEW opens the new Plan 1 page (AI Core) only for Plan 1 phones with the premium design.
- Plan 1 page: header with title and status, the core picture in a frame, ask the plan's AI, and buttons to Chat, Voice, Vision Lab, Diagram and Plans.
- Not verified visually. Needs a phone screenshot to compare with the reference picture.

## Restore default home (v20)
- Appearance → "Restore default home" resets: home shortcuts, dashboard plan, reduce motion (off), floating bubble (on).
- Chat, memory, tasks, plan and owner data are not touched. The defaults are built into the app.

## Plan 2 page (v21)
- PlanTwoActivity: Voice Studio page after the AI VOICE ASSISTANT reference picture: title, glass panel with animated cyan and magenta waveform (WaveView), real status (mic, plan, reply language, voice), ask the plan's AI, and buttons.
- REVIEW opens it for Plan 2 phones with the premium design; Plan 1 keeps its page.
- Not pixel-identical: the waveform is drawn in code, the hologram hexagon and the background scene are not included.

## Plans button in Profile (v22)
- Profile page: a "Plans" row opens the plan screen (pgPlans), placed under Personal Information.

## Side button text stays inside the box (v23)
- MEMORY, CHAT and SOUL labels on the home screen shrink to fit before the arrow, so they no longer run past the box edge.

## Side button text clipped to the box (v24)
- The MEMORY, CHAT and SOUL labels are clipped to their box, so a letter cannot be drawn outside it. The text room is also wider on the right.

## Plan 3 page (v25)
- PlanThreeActivity: Memory Vault after the holographic microphone reference picture: title, a stage with the glowing capsule, arc rings, ripples on the platform (MicView), real status (saved notes for the owner, plan, mic), ask the plan's AI, and buttons.
- REVIEW opens it for Plan 3 phones with the premium design.
- Not pixel-identical: the scene is drawn in code. The room and side panels of the picture are not included.

## Settings reverted (v27)
- Settings owner and Sara Watch controls are back as before (v26 change reverted).
- Face matching for owner unlock is dropped at the owner's request.

## Chat path (v28, from video 1)
- Talk and questions (no phone action words) go straight to the AI as a normal conversation: plain text answer, full answer, shown and spoken in full.
- The system prompt asks the AI to understand mixed Bangla and English and to reply in the user's style; reply language setting applies.
- A "Thinking..." status shows while the answer is being made.
- Phone actions (open, call, send, upload, alarm, reminder, timer, and similar) keep the agent loop.
- Limit: routing is by keywords. A question that contains an action word (for example "how do I open a bank account") goes to the agent path.

## Plan 4 page (v29)
- PlanFourActivity: Soul Studio after the holographic brain reference picture: title, a stage with a glowing core, a light column to a platform with ripples, two orbit rings that turn (BrainView), real status (plan, mode), ask the plan's AI, and buttons.
- REVIEW opens it for Plan 4 phones with the premium design.
- Not pixel-identical: the brain is a glowing core, not the 3D brain of the picture; the side dashboards are not included.

## Stronger understanding (v30)
- Phone agent prompt: a UNDERSTANDING section (mixed Bangla/English, Latin-letter Bangla, speech mistakes, examples), ask one question when a command is missing a key detail, never guess a recipient, retry a failed step once then say what went wrong.
- Chat prompt: infer meaning from context when speech looks garbled.
- Existing app-name matching (Bangla aliases and fuzzy names) is unchanged.
- Limit: the real strength depends on the model. Prompt changes alone cannot make a weak model strong.

## Plan 5 page: AI companion (v31)
- PlanFiveActivity: a personal AI companion the user names. Name shows at the top. ON/OFF with the 18+ confirmation (same comp_on key as the Settings companion).
- It says it is an AI, is warm and supportive, is never possessive, no sexual content, points to help if the user is in danger.
- Memory: the user saves what the companion may remember; view or clear all.
- REVIEW opens it for Plan 5 phones. Companion access comes from Entitlements.companion (Plan 1 and up).
- Note: the Settings companion on the main screen still needs owner unlock (Persona.kt). The Plan 5 page does not.

## Check of plans 1 to 5, and plans 6 and 7 (v32)
- Check (code only): Plan 1 and Plan 5 had no animation; added a breathing animation to each. Plans 2, 3, 4 already animate. None of these were checked on a phone.
- Plan 6 (Web Intelligence, green control room): flowing green waves and a turning network globe, real status (web search on/off, plan), ask with the plan AI and search when enabled.
- Plan 7 (Coding Studio, robot desk): a glowing robot head that blinks, a tools row, a code box and RUN button.
- REVIEW opens them for Plan 6 and 7 phones. Not pixel-identical to the pictures.

## Plans 8 and 9 (v33)
- Plan 8 File Reader: hero is the sci-fi bridge picture (plan_08_scene.png) with a slow zoom, real status, ask the plan AI.
- Plan 9 Task Automation: hero is the control-room picture (plan_09_scene.png), same page structure.
- Shared base: PlanPicturePage. REVIEW opens them for Plans 8 and 9.
- Not pixel-identical checks; the hero is the picture itself, the status lines are real.

## Plans 10 to 17 (v34)
- Each plan has its page on PlanPicturePage with its reference picture as the hero: 10 Smart Notes (AI control dashboard), 11 Daily Briefing (voice analytics), 12 Translator (MISS SARA banner), 13 Research Desk (atom), 14 Calendar Hub (voice hologram), 15 Reminder Center (robot desk), 16 Security Center (control room), 17 System Analytics (AI core brain).
- Some pictures are reused across plans, because only a few distinct reference pictures were available. The uploads of app screenshots were not used as designs.
- REVIEW routes 10 to 17 to their pages.

## One photo per plan (v35)
- Plans 8 to 17 now each use a different photo: 8 sci-fi bridge, 9 control room, 10 AI control dashboard, 11 green sphere chat, 12 MISS SARA banner, 13 atom, 14 lime dashboard, 15 MISS SARA poster, 16 Lumi chat, 17 voice analytics.
- Plans 1 to 7 keep their own photo or drawn design (see notes above).
- Limit: each page still shows the photo as the hero with the same layout. A bespoke layout that matches each photo's panels and layers is not built yet.

## Plan 1 rebuilt in layers (v36)
- Layer 1: the photo, sized to its own aspect ratio.
- Layer 2: title and real status placed inside the curved top panel.
- Layer 3: a tap area over the brain that opens the question box.
- Layer 4: a control bar placed on the platform (CHAT, VISION, DIAGRAM, PLANS).
- Layers use fractions of the photo, so they stay on the same spots at any width.
- Limit: positions were set from the photo, not measured on a phone. Needs a screenshot check.

## Build fix (v37)
- MicView was defined twice (the project already has MicView.kt). The Plan 3 view is renamed PlanThreeMicView, and the Plan 6 view is renamed PlanSixWebView, so no class name clashes.

## AI Builder (v38)
- BuilderActivity: describe a website or app, the AI writes the files (JSON), and they are saved in the app's own folder (filesDir/projects/<name>/). Paths are checked so files stay inside the project folder; limits: 40 files, 300 KB each.
- Builder model: an optional stronger model, saved in Builder, is used only for builds (the normal model is put back after).
- Plan access: Feature.BUILDER, Plan 2 and up. Opened from the Plan 17 page.
- Limits: the AI writes the files, the app does not run them. Zipping, previews and publishing are not done. Quality depends on the model.

## Builder: zip, cPanel deploy, database, self-fix (v39)
- ZIP: packs the project folder into <name>.zip in the app folder.
- DEPLOY: uploads each project file to the first cPanel site in Settings (CpanelClient.write), checks the site URL (CpanelClient.check). If the check is not 200, the AI reads the result and the files, fixes them, and redeploys; at most two fix rounds.
- DATABASE: creates a database on the cPanel site (CpanelClient.createDb) named after the project.
- Not done: running PHP on the phone; reading PHP error logs; choosing a site; checking that the fix works beyond the HTTP check. The cPanel host, user and token must be set in Settings.

## Builder: approval and real site check (v40)
- Upload and database creation need a confirmation tap first (the user's permission for each action).
- Site check reads the page: fails on HTTP 400 and above, and on PHP or database error text (Fatal error, Parse error, Warning, Notice, undefined variable, MySQL error). The error text is given to the AI for the fix.
- Still not done: server error logs, testing the site in a real cPanel account, and a verified end-to-end run.

## Plans 16 and 17 on full-width photos with moving layers (v41)
- Plan 17 (System Analytics): the brain picture (1000232249) full width, with a pulsing light and two turning orbit rings over it, a real status box, a tap area over the brain, and a control bar under it.
- Plan 16 (Security Center): the atom picture (1000232234), with a pulsing light and two turning orbit rings, a status box, a tap area, and a control bar.
- A shared base class PlanLayeredPage and a GlowLayer view draw the moving layer. The photo breathes with a slow zoom.
- Limit: the atom picture has a white background, which stays white. The moving layer and the object are the picture's own.

## Owner unlock no longer puts Plan 1 on Home (v42)
- Cause: for the owner, dashboardPlanNumber fell back to 1 when no plan was chosen, so Home switched to the Plan 1 3D view right after owner unlock.
- Fix: the owner now sees the original Home until a plan is chosen on purpose in the plan screen.

## Chat text and identity (v43)
- Replies show clean text: markdown **bold**, __bold__ and # headings are removed before they reach the chat (plainText in Agent).
- Identity: the assistant is MISS SARA from TS Agent, made by Tarek, and does not name another company as its maker. The screenshot showed "Particle AI" as the maker, which came from the model underneath.

## Markdown symbols removed everywhere the AI text is shown (v44)
- Md.plain(): one shared cleaner for **bold**, __bold__, # headings and * lists.
- Used for chat replies (Agent) and every plan, tool and premium page that shows an AI answer.
- Not used on code (Diagram, Builder), on the raw JSON the agent reads (Llm), or on the agent's own parser, so code and JSON are not changed.

## Full chat page (v45)
- ChatPageActivity: message list (user right, MISS SARA left), bottom bar with + (photo, web search on/off, clear), text box, MIC (speech to text) and SEND.
- Under each AI reply: COPY, SHARE, SPEAK, AGAIN (re-ask the last question).
- Photos go through the vision AI (Llm.completeVision). Replies are cleaned with Md.plain.
- Every CHAT button opens this page: the home CHAT node, and the CHAT/Chat buttons on the plan pages.
- Limits: messages are kept only while the app runs (not saved between launches); camera capture is not included (photos only).

## AI CHAT tool routed to the chat page (v46)
- The AI TOOLS page's "AI CHAT" tile opens ChatPageActivity (it used to send the text to the old main chat).

## Animations cleared, one photo per plan (v47)
- Removed every drawn or animated plan design: the wave, brain, microphone, robot, web-globe and layered-glow pages, and the photo zoom. Old plan pages 1 to 17 are replaced by one base page (PlanBasePage) with a per-plan photo, status, controls and question box, and no animation.
- Each plan has its own photo: 1 AI core, 2 voice hologram, 3 microphone, 4 voice analytics, 5 MISS SARA AI card, 6 green control room, 7 robot desk, 8 sci-fi bridge, 9 control room, 10 AI dashboard, 11 green sphere chat, 12 MISS SARA banner, 13 lime dashboard, 14 Lumi, 15 MISS SARA poster, 16 atom, 17 brain.
- Plan 5 keeps its companion page (name, on/off, memory) without the breathing animation.
- Next: design each plan from its photo, one at a time.

## Plan 1 designed from its photo (v48)
- Photo full width, at its own proportions.
- Status box inside the curved top panel (plan, mic, reply language), real values only.
- Tap area over the brain: a tap opens the question box.
- Control bar on the platform under the brain: CHAT, VISION, PLANS, BACK.
- No animation yet (animation is added after the layout is approved).
- The base page takes the layer positions from each plan, so plans 2 to 17 can be placed the same way from their photos.

## Plan 1 animation (v49)
- The brain has a pulsing light and two orbit rings that turn in opposite directions (GlowView).
- The photo has a slow zoom (5 seconds in, out).
- Other plans have no animation yet.

## Build fix (v50)
- PlanPages.kt: the bar declaration was lost in an earlier edit; restored.
- Old plan files (PlanTwoActivity.kt, PlanPicturePage.kt, etc.) were deleted in this project, but they still exist in the GitHub repo from earlier pushes. A plain `cp -r` keeps them, which causes the duplicate class errors. Use rsync --delete (below) so deleted files are removed from the repo too.

## Build fix (v51)
- PlanPages.kt: a stray fragment left by the earlier bar fix ("= LinearLayout(...)") removed. This was the "Expecting an element" error.

## Old inline chat removed from tools (v52)
- The home screen's old inline command row (text box with + FILE, PLAN, EXEC) was still opened by AI TOOLS tools and FILE ANALYZER. Now those open the new chat page, with the tool's text prefilled, or the file picker straight away.
- The chat page reads documents: photos go to the vision AI, text files are read and sent with the question.
- The old inline row stays hidden on the home screen and is no longer shown anywhere.

## Chat page styling and file option (v53)
- The + menu now has "Add a file" (text, PDF, code) as well as "Add a photo".
- Neon style: thicker glowing borders, a glowing monospace title, darker bubbles.
- Limit: this is a first style pass, not the full per-screen design. Other pages still need their own design.

## Plan pages restyled (v54)
- All 17 plan pages (PlanBasePage) now use the neon style: 2dp glowing borders, glowing monospace titles and buttons, the same dark background as the chat page.
- Not done yet: AI TOOLS, PROFILE, HISTORY and VOICE MODE pages (in Pages.kt). They need a screenshot of each to match the same style.

## Reply blocks, neon dialogs (v55)
- Answers (chat page, all plan pages, Plan 5, Vision Lab) show as boxes with a copy icon at the top right. Code inside ``` fences gets its own box with the language name and its own copy icon (scrolls sideways). The chat page also has an icon row under each answer: copy, speak, share, again.
- The chat AI is told to put code in fenced blocks and keep stories as plain text.
- Every dialog uses a neon theme (dark, green border). The profile menus (Security, Appearance, Language, Notifications, Help, owner login length) and the chat + menu are neon menus with one bordered row per choice.
- Limit: no like/dislike icons (they would not do anything). Messages are still not saved between launches.

## Owner knowledge, clean voice, speed, project files (v56)
- Owner knowledge (OwnerInfo): while the owner is unlocked, every AI prompt (chat page, agent, plan pages) includes OWNER FACTS: name, the three websites, Telegram channel, contact number, plus the saved notes. Before, the new chat page sent no memory at all, and the agent was told to say "I do not know" when the notes were empty.
- Voice (SpeechText): the text is cleaned before any speech. Emoji, symbols (* # _ ~ etc.), URLs and code are not read. Bangla letters and signs are kept. Code is replaced by "The code is on the screen." A project reply is not read.
- Routing (Agent.actionWords): phone actions are now detected in English, Banglish and Bangla (open, chalu, ওপেন, চালু, ফেসবুক, ...). Everything else goes through one fast chat call. Before, a Bangla command without a listed word went to the chat path, where the AI answered that it cannot open apps.
- Speed: a short answer waits at most 45 seconds per provider (long builds 120 seconds), instead of 90.
- Chat page build mode: a request for a website, app or code gives the AI more room (6000 tokens) and the build rules. One file: a code block (with copy and download icons). A real project: a card with the zip, the file list, SAVE ZIP, SHARE and UPLOAD (opens Builder with the project; Plan 2 or owner).
- Code blocks have a download icon: save to Downloads/TS Agent or share (Android 10 and up).

## Phone commands from the chat page, instant open, AI CHECK (v57)
- Cause of "I cannot do that": the new chat page sent every message straight to the AI as a conversation and never to the command runner or the agent, so "open YouTube" got an answer instead of an action.
- Chat page: messages with phone-action words (Agent.isPhoneAction) go to CommandRunner (instant local actions, then the agent); other messages stay a chat. Replies from the runner appear as chat bubbles.
- Instant open: "open YouTube", "ইউটিউব খোলো", "facebook khulo" and similar open the app at once, with no AI and no key, when the app is on the phone. If it is not found, the request goes on to the AI as before.
- AI CHECK: type "ai check" (or "এআই চেক") in the chat. It tests the answer time, whether the model follows the command format, Accessibility, the overlay permission, and local app opening, and prints each result.

## Names in English, owner recognition, abilities (v58)
- Names: Tarek, MISS SARA and TS Agent are always written in English letters. The rule is added to every AI call (Llm.complete) and the answers are corrected after the fact (Names.fix inside Md.plain, so display and voice are both covered). Other Bangla spellings of other people are not changed.
- Owner facts are stronger: "he has three websites ...", never say you do not know them. They apply while the owner is unlocked.
- The chat prompts now list what MISS SARA can really do (open apps, call, send messages, play songs, alarms, and so on), so it no longer says it cannot.
- Sara Watch speech is cleaned like the other voices (no emoji or symbols).

## Chat page in the reference style (v59)
- Black background. The input is a grey pill with a round grey + on the left, a speak icon, and a round blue button (↑) on the right.
- Your messages: grey pill. MISS SARA's answers: grey rounded boxes with no border, text in monospace, copy icon at the top right.
- Code and files: the same grey box with the language name and copy and download icons.
- Icon row under each answer: copy, thumbs up, thumbs down, speak, share, again. Thumbs up/down are saved on this phone only; nothing is sent to a server.
- The neon style stays on the home screen, plan pages and dialogs.

## AI Builder in the reference layout (v60)
- Home: a light blue to white background, a round menu button and the plan label, the heading "Start with one prompt. You can change everything later.", mode chips (Website, Mobile app, Other), a rounded prompt box with +, mic and an up-arrow, and a "Continue working" list of the saved projects with the last update time.
- Left drawer: New Task, Published Apps (the cPanel sites from Settings), Recent Tasks, and the plan label.
- Project view: back button, the project name, UPLOAD, and a menu. A chat with the user's messages in a pale blue pill, agent steps as cards (for example "Created 5 files" with the file list), a "Thinking..." line while building, and a box at the bottom with the model name, mic and send.
- Settings sheet: model, plan mode (a plan first, then the files), upload to cPanel, create a database, save ZIP.
- Uploads and databases still ask for approval first. Files are still saved in the app's project folder.
- Limit: the layout follows the reference pictures, not pixel for pixel. The page is light, unlike the rest of the app.

## Chat page corrected to the video (v61)
- v59 used a dark ChatGPT-style page. The reference video for this chat is a light page, so the chat now matches it: light background, pale blue user bubbles, light grey answer and code boxes with dark text, a white input pill with a border, and a dark round send button.

## Every chat entry on the home page opens the chat page (v62)
- The old inline chat row on the home screen is kept hidden. Every chat entry on the home page (the CHAT side button, and the AI tools routed from the home) opens the chat page instead.

## Two design sets for plan pages (v63)
- Photo set: the plan's own photo at full width, with status, controls and the question box (plan 1 also animated).
- Video set: a light page like the reference video: a header with back and the plan number, a white status card, an answer card, a white question bar with a dark round send button, and CHAT, VISION and PLANS buttons.
- Choose the set in Profile > Appearance > "Plan design set". The default is PHOTO. The two sets do not mix.
- Limit: the video set is one layout for all 17 plans, not a separate design per plan.

## Fixes from the videos (v64)
1. Home log: the log scrolls to the newest line after each reply (the old greeting no longer stays on screen).
2. Coins: shows "not linked" until the server is connected, instead of a blank "-".
3. TODAY.TASKS: the first task wraps onto a second line instead of being cut.
4. Top message ("TS> Miss Sara is ...") moves to the bottom, so it no longer covers the header.
5. The assistant calls the user "boss" (in English) in every reply.

## AI review (v65)
- The answer cache is off (CACHE_ON = false). It could return the same old answer for a repeated question for 10 minutes.
- Known problems left, not yet fixed: (a) the agent asks the model to reply in a JSON format inside plain text, which fails often on free models; native tool calling (Anthropic/OpenAI tools) would be the reliable way; (b) every call carries a long system prompt (names rule, abilities, owner facts, persona, identity), which slows answers and can confuse weaker models; (c) the default free model is slow and weak at format; (d) which route a message takes is decided by keywords.

## Native tool calling (v66)
- NativeTools.kt: every phone action (done, open_app, dial, draft_sms, tap, type, scroll, set_alarm, ... 42 in all) is a tool with typed arguments, in the format each provider needs (Anthropic input_schema, OpenAI-style function, Gemini functionDeclarations).
- Llm.nextTool(): one step through the provider's tool API. Anthropic and Gemini and OpenAI-style (OpenAI, Grok, custom) are supported. The tool call becomes the same action object the agent already runs, so the phone code is unchanged.
- Agent: each step tries native tool calling first. If the provider has no tools, the setting is off (pref native_tools = false), or the call fails, the old JSON path runs.
- The "done" tool carries the final answer in message. Plain text from the model is also accepted as done.
- Not verified on a device or a real API key. Watch the first runs in the agent log.

## Smaller project (v67)
- Removed the unused copies of the plan pictures (plan_01 to plan_17 without "_scene") and ai_neural_core.png. The code only loads the *_scene files.
- The *_scene pictures are resized to at most 1200 px and recompressed (same names, same formats), so they are much smaller.

## Plan photos removed (v68)
- All plan picture files (plan_XX_scene) are removed. Each plan page now has a plain panel of fixed height in place of the photo; the status box, control bar and question box stay.
- Plans are designed one at a time from now on, without photos.
- Plan 1 keeps its glow and orbit animation. Without the photo, the glow sits in the plain panel, so its position will be redone when plan 1 is designed.

## More AI work (v69)
- Chat history: the last 60 messages stay on this phone and come back when the app is opened again. NEW (and clear in the + menu) empties it.
- Retry: a provider that answers "too many requests" (429) or a server error (5xx) is asked again once after 2 seconds, for the tool-calling path.
- AI check (`ai check`): a new step 2b tests native tool calling directly.

## Provider fallback for tool calling (v70)
- Tool results already return to the model: each action's result is recorded in the agent's "Actions so far" list, which is part of the next prompt (checked in Agent.kt).
- nextTool now tries the chosen provider first, then the other providers that have a key (Anthropic, Gemini, OpenAI, Grok). A failure in one moves to the next.

## No confirmation for messages and posts (v71)
- The agent asked for a confirm tap before sending messages and publishing posts (the prompt listed them as irreversible). Now confirm is required only for money transfers, purchases, deleting data and changing account security settings. Sending messages and publishing posts the user asked for run directly.
- The "confirm before the final publish" rule in the share flow is removed too.
- Accessibility and other OS permissions are unchanged: Android itself requires them to tap and type in other apps.

## Auto reply to messages (v72)
- AutoReplyService: listens to message notifications (WhatsApp, WhatsApp Business, Telegram, Messenger, Imo). It asks the AI for a short reply from the owner's business notes only, waits 4 seconds, then sends the reply through the notification's own Reply button. Every reply ends with an AI tag.
- Safety: no replies in group chats, to messages with codes or passwords, to the same person again within the cooldown (default 20 minutes), or more than 40 replies an hour. Replies never say "boss".
- AutoReplyActivity (Profile > Auto Reply): on/off, choose apps, business notes, AI tag, cooldown, a test that sends nothing, and the last 20 replies.
- Plan: Feature.AUTO_REPLY, Plan 2 and owner. Needs Notification access, which Android requires and cannot be skipped.
- Not verified on a device.

## Language: English and Bangla only, answer in the user's language (v73)
- Language menu now has three choices: Auto (answer in the language the person uses, the default), English only, Bangla only. Hindi is removed.
- The AI is given a LANGUAGE rule on every call: reply in the language of the person's latest message (Bangla, English or a mix), and switch when they switch.
- Choosing English or Bangla forces that language for replies and voice.

## Auto reply quiet hours (v74)
- Set a "from" and "to" hour (0 to 23) in Profile > Auto Reply. No automatic replies are sent in those hours. Works over midnight (for example 23 to 7). Leave empty to turn it off.

## Avatar creator (v75)
- AvatarActivity, opened from AI TOOLS > IMAGE MAKER (AI tools plan). Layout follows the AvatarPro reference: dark navy, purple and pink buttons, a 1. photo box, 2. a grid of 8 styles (3D Cartoon, Anime, Realistic, Cartoon, Anime Girl, Fantasy, Gaming, Super Hero), 3. an optional idea box, Generate Avatar, the result with SAVE and SHARE.
- Llm.generateImage: photo + style prompt to a new image through the Gemini image model (default gemini-2.5-flash-image, with the Gemini key). Keeps the person's likeness when a photo is given. Family-friendly prompt.
- Results are saved to Downloads/TS Agent.
- Limit: the style tiles are colour cards, not sample pictures. The model and the key decide the quality, and images are not free.

## Business features for auto reply (v76)
1. Dashboard: today and last 7 days (messages, replies sent, replies per app), and how many customers asked about price or order. Kept 60 days.
2. Customers: each person is recorded once per app, with first and last message time, number of messages, the last message, and a star when they asked about price, order or stock. Latest 200.
3. Welcome message (sent once, to a new person, no AI) and FAQ (question | answer lines; a matching question is answered at once, without AI). Both are in Profile > Auto Reply and can be turned on or off.
- Quiet hours and the 40-per-hour limit still apply. The test button also uses the FAQ first.

## Business features 4-7 (v77)
- 4 Morning briefing: daily notification at the hour you set (Profile > Business). It lists open tasks from TODAY.TASKS, today's messages and auto replies, and customers who asked about price. A test button sends it now.
- 5 Reminders: the AI already creates alarms and calendar events from a sentence (set_alarm, set_timer, add_event tools).
- 6 Scheduled Telegram channel posts: write a post, pick the hour and minute, and it is sent to the channel set in Settings (once).
- 7 Chat summary: the + menu has "Summarize this chat", which gives key points, decisions and a to-do list, and saves it as a text file in Downloads/TS Agent.
- 8 Voice quality: not changed in this round.
- Limit: alarms are lost after the phone restarts (no boot reschedule yet). Briefing and posts use approximate timing (they may be a few minutes late in battery saving).

## Owner authority (v78)
- While the owner is unlocked, every AI prompt says he is the owner and operator: carry out ordinary requests fully (questions, websites and files, code, photos and avatars, all app features), without refusing or lecturing.
- Still refused: malware or hacking others, fraud or scams against others, sexual content involving minors, violence against people, clearly illegal acts against third parties.
- Still asked first: money transfers, purchases, deleting data, account security changes (the app's confirm step).

## Owner passphrase fixed in the app (v79)
- Problem: the owner code gives owner plan on any phone, and then that phone could set its own owner passphrase, so the owner mode opened for someone else.
- Fix: the owner passphrase is built into the app as a salted hash (Config.OWNER_SALT and OWNER_HASH). When it is set, no phone can create or change it, and owner mode unlocks only with that passphrase, after the owner code gives the owner plan.
- To set it (once, on your computer or Termux; the passphrase is not stored):
  python3 -c "import os,hashlib,base64,getpass;p=getpass.getpass('Owner passphrase: ');s=os.urandom(16);h=hashlib.pbkdf2_hmac('sha256',p.encode(),s,120000,32);print('SALT',base64.b64encode(s).decode());print('HASH',base64.b64encode(h).decode())"
  Put the SALT and HASH values in Config.kt (OWNER_SALT, OWNER_HASH).
- Limit: the owner code itself can still be redeemed on many phones, since without a server nothing tracks it. Owner mode on those phones stays locked without the passphrase. A real one-time code needs the website (server-side redeem), later.

## Owner passphrase set in the app (v80)
- The owner passphrase's salted hash (PBKDF2-SHA256, 120000 rounds) is placed in Config.kt (OWNER_SALT, OWNER_HASH). The plain passphrase is not in the code.
- Security note: a short passphrase can be guessed by brute force from the hash, and the value was shared in chat. Change to a longer passphrase (see the command in v79) and rebuild.

## Word and Excel files (v81)
- DocFile: builds a real Word (.docx) file (one paragraph per line) and a real Excel (.xlsx) file (one row per line; cells split by |, tab or comma), with no library.
- Chat + menu: "Save last answer as Word (.docx)" and "Save last answer as Excel (.xlsx)". Files go to Downloads/TS Agent.
- Limit: plain text only (no tables with styles, colours or formulas yet).

## More features (v82)
- PDF: "Save last answer as PDF" in the chat + menu (A4, Helvetica, plain ASCII; Bangla text does not show in PDF yet).
- Website preview: Builder settings > "Preview the website on this phone" opens the project's index.html inside the app.
- Learning: in owner mode, facts the owner states about himself or his business are added to the notes automatically (not questions, not moods, no duplicates).
- After a restart: the morning briefing and scheduled channel posts are set again (boot receiver).
- Not done: scheduled calls and emails (needs phone-call and mail permissions and a clear confirm step first).

## Excel styling and formulas (v83)
- Header row: bold white text on a dark blue fill, centred, with borders. Other cells have thin grey borders.
- Numbers are stored as numbers, shown as #,##0.00.
- A cell that starts with = is a formula (for example =B2*C2).
- Columns are 22 wide.
- Not yet: images inside the sheet, cell colours chosen by the user, and charts.

## Scheduled call and email (v84)
- Profile > Business > SCHEDULED CALL OR EMAIL: choose call or email, the number or address, subject and text (for email), and a time. At that time a notification appears; tapping it opens the dialer or the email draft. Nothing is sent or called by itself, so Android's rules are respected.
- Re-armed after a restart.
- Not done: Bangla in PDF (needs a Bangla font file shipped in the app; no font was available in this environment). Remaining plan designs (2-17) are not done in this round. Android build and real API key checks were not run here.

## Plan 2 designed: Voice Studio (v85)
- The plan page can now show its own visual in the panel (stageVisual hook, default none).
- Plan 2 (Voice Studio): an 18-bar live waveform in the plan's colour, rising and falling in a wave (1.6 s loop), above the status box.
- Plans 1 and 3 to 17 still have no design; each will get its own in turn.

## Smart phone tools (Phase 1 of the advanced plan, v86)
- PhoneToolsActivity (Profile > Phone tools): battery level and charging state, storage free and total (the app's storage), network (Wi-Fi, mobile data, none), Bluetooth on or off, flashlight on and off (tap), and the list of launcher apps (tap to open).
- Permissions added: ACCESS_NETWORK_STATE, BLUETOOTH (Android 11 and older), BLUETOOTH_CONNECT (Android 12+; without it Bluetooth shows "permission needed"). The torch needs no camera permission.
- Nothing changes a system setting without a tap.
- Not done yet: screenshot (needs the Accessibility screenshot API), clipboard history (Android lets the app read the clipboard only while it is in focus; a history of copies made in the app is possible), full notification reader (the auto-reply listener exists), quick settings toggles, and the later phases.

## Business manager (v87)
- BizManagerActivity (Profile > Business manager), data kept on the phone:
  - ORDERS: add an order (customer, product from PRODUCTS, quantity), tap to mark paid or unpaid, invoice of the last order as a Word file.
  - PRODUCTS: name and price, tap to delete.
  - CASH: income and expense entries for today.
  - REPORT: daily report (orders, sales, paid, unpaid, other income, expenses, net cash), saved as a Word file.
  - CUSTOMERS: the customers recorded by Auto Reply.
- Not yet: payment tracker with due dates, customer follow-up reminders, sales charts, monthly analytics, export to Excel of these tables.

## Chat search and export, weekly summary, analytics, PIN lock (v88)
- Chat + menu: "Search this chat" (finds up to 15 matching messages) and "Export whole chat (Word file)".
- Business manager: ANALYTICS tab (last 30 days: orders and totals, sales per product with bars); a WEEKLY SUMMARY Word file in the REPORT tab.
- PIN lock (Lock.kt): salted PBKDF2 hash, turned on from the Business manager page. When on, the Business manager asks for the PIN on opening, and stays open for 5 minutes after a correct PIN. A wrong PIN closes the page.
- Not yet: the PIN does not yet protect Auto Reply or the chat; the PIN has no recovery (turn it off needs the PIN screen to be reached again, so forgetting it means reinstalling the app data).

## Emergency stop, follow-up and overdue rules, customer notes (v89)
- Emergency stop (SafetyStop.kt): a red button on Phone tools. It stops the running agent and speech, turns off auto reply and the morning briefing, and stays on until you tap resume.
- Morning briefing now also says how many unpaid orders are over 7 days old, and how many interested customers have not been contacted for 3 days. These are fixed rules, not AI.
- CRM: tap a customer in the CUSTOMERS tab to add or change a note.
- Not in this round: dark and light mode, searchable settings, customisable dashboard, daily planner, voice notes, notes manager, payment due dates set by hand, and every item in the security and AI lists.

## Encrypted backup and restore (v90)
- Profile > Backup & restore. The backup holds all settings (notes, customers, business data, the owner and plan settings) and the website projects. It is encrypted with AES-256-GCM; the key comes from your passphrase (PBKDF2, 150000 rounds). Without the passphrase it cannot be opened.
- Restore asks first, then replaces the current settings and projects.
- Note: the backup includes API keys saved in settings. Keep the backup and passphrase private.

## Productivity: planner, notes, voice notes (v91)
- Profile > Productivity, three tabs:
  - PLANNER: tasks with a date (empty = today), priority 1 to 3, tap to mark done or reopen. Shows the next 7 days and a weekly count of done and open tasks.
  - NOTES: title and text, search, tap to edit or delete.
  - VOICE NOTES: record from the microphone, saved on this phone, tap to play, long-tap to delete.
- Not in this round: dark/light mode, searchable settings, customisable dashboard, and tasks linked to the morning briefing.

## Command library (v92, feature 1 of 11)
- Profile > Command library: save a phrase and the command it runs, list them, RUN, EDIT, DELETE. Works offline; no AI.
- Same storage as the shortcuts in Settings, so both show the same commands.
- In the chat, a saved phrase runs the command (not sent to the AI).
- Limit: no categories or sharing yet.

## Agent Studio: custom agents, skills, teams, marketplace, offline mode (v93)
- Agent Studio (Profile > Agent studio), five tabs:
  - AGENTS: your own agents (name and instructions); RUN on a text; DELETE.
  - SKILLS: a named list of steps, run in order; each step is given the previous step's output.
  - TEAMS: agents run one after another, each gets the previous agent's output.
  - MARKET: six ready agents (Translator, Summarizer, Sales writer, Customer support, Code helper, Social post writer), added with one tap. The marketplace is built in; it is not an online store.
  - Offline mode switch (top of the page). When on, every AI call stops with a clear message; phone tools, notes, planner, command library, business manager and backup still work.
- Limits: teams and skills run on the chosen AI provider and cost calls; no online marketplace yet; no multi-profile; no widgets, plugin center or theme marketplace in this round.

## Background mode (v94)
- Profile > Background mode: a switch. When on, a foreground service (data sync type) runs with a visible notification, and every minute it sends any due scheduled channel post, call or email. It starts again after a phone restart.
- Battery: a button asks Android for unrestricted battery use (needed so the phone does not stop the app). Notifications permission is asked on Android 13 and up.
- The morning briefing and auto reply were already scheduled by alarms and the notification listener; background mode keeps the process alive so they run reliably.
- Limits: some phone makers have their own auto-start or sleep settings (Xiaomi, Oppo, Vivo, Samsung). They must be allowed for TS Agent by hand. Confirmations for money, purchases and deletions still apply in background.
- Not tested on a device in this environment.

## Gemini features (v95)
- Uses the Gemini key and model from Settings (key_gemini, model_gemini; default gemini-2.5-flash).
- Deep thinking (chat + menu switch): Gemini thinking budget 8192 for harder questions.
- Live web search (chat + menu switch): Google Search grounding. Answers show up to five source links.
- Read a PDF (chat + menu): the PDF goes to Gemini directly, up to about 18 MB, with your question.
- Photo editing (Avatar page, EDIT PHOTO): the idea box is the instruction, e.g. remove the background. Uses the Gemini image model.
- Limit: live search and deep thinking cost Gemini usage. Not tested with a real key here.

## Auto reply in any app, in the background (v96)
- Switch "ANY APP WITH A REPLY BUTTON" (Profile > Auto Reply). Off by default. When on, the AI answers new messages from any app that shows a notification with a reply button, not only the five listed apps.
- Still skipped: group chats, ongoing (persistent) notifications, the phone's own system notices, codes and passwords, and the 40-per-hour and quiet-hours limits.
- Works with the app closed: the notification listener is handled by Android. Background mode keeps the app alive as well.
- The app label in the log and dashboard is the real app name.
- Limit: a reply goes only where the app offers an inline reply; some apps do not.

## Natural live voice with Gemini (v97)
- Profile > Live voice (Gemini): one round button starts a voice conversation. The mic streams to Gemini Live (BidiGenerateContent) and the voice plays back as it arrives. Speaking while it answers interrupts it.
- Built without a WebSocket library: LiveVoice.kt is a small RFC 6455 client over TLS (handshake, masked frames, fragments, ping/pong).
- The model is set by the pref live_model (default gemini-2.5-flash-native-audio-preview-09-2025). Gemini model names change; check the live-capable model name in Google AI Studio and put it in live_model if the default is rejected.
- Uses the Gemini key from Settings and the owner facts when the owner is unlocked.
- Not done: showing the spoken words as text, video, and tool use during a live call.

## Three quick items (v98)
1. Searchable settings: Profile > Search settings (pin your favourites). Type a word to find any page (for example backup, planner, faq). Tap a name to open it.
2. Customisable quick access: pin a page with PIN; move pinned pages up or down with ▲ ▼. Pinned pages stay at the top of the list.
3. Chat search by sender: "Search this chat" now accepts "you:word" (only your messages) or "sara:word" (only MISS SARA's), or just the word for both.
- Not done in this round: dark and light mode (needs every page's colours moved to a shared theme; a separate round).

## Thumbnail studio (v99)
- Profile > Thumbnail studio: type the title, optionally the topic and a photo of your face, pick a style (Bold & viral, Clean minimal, Cinematic, Tech, Cartoon, Bangla style), and create a 16:9 thumbnail with Gemini's image model. Save to Downloads/TS Agent or share.
- Gemini image model (gemini-2.5-flash-image by default; same key as the avatar tool). Uses the AI tools plan.
- Limit: text inside the image can be imperfect; check spelling before you publish. Only use photos of people who agreed.
- Not done: redesign of every other page (this round added one new page only).

## Profile rows: distinct icons (v100)
- Every profile row now has its own emoji before its name (personal, plans, auto reply, business, phone tools, backup, productivity, command, agent, background, voice, search, thumbnail, security, notifications, appearance, language, help). Before, many rows looked the same.
- Limit: this is a small visual change, found from the code (screenshots were not used). A full redesign of every page is still to do.

## Profile rows: app's own drawn icons, no emoji (v101)
- Emoji removed from the profile rows. Each row now uses one of the app's own drawn vector icons (person, crown, chat, coins, chip, shield, folder, code, robot, gear, live, search, image, bell, palette, translate, help, logout).
- Rows that share an icon were given the closest distinct one; a full icon set for every feature is still to draw.

## Video studio (v102)
- Profile > Video studio: lists gallery videos newest first (or pick a number). Reads four frames of the chosen video; Gemini looks at them and writes the kind of video, a catchy title (under 90 characters), a description, and 8 to 15 hashtags, in English or Bangla.
- The title, description and hashtags can be edited and copied. SHARE TO YOUTUBE / SHARE TO TIKTOK hands the video and the caption to that app; you press publish there.
- Not done: direct upload without a tap. That needs the YouTube Data API (Google OAuth client) and TikTok's Content Posting API approval. Background posting from a voice command is the next step once those are connected.

## Tools hub (v103)
- Profile > Tools hub, three tabs.
  - TEXT (on the phone): Base64 encode/decode, URL encode/decode, UPPER / lower / Title / Sentence case, word, character, no-space character and line counts, password strength check (the password is not sent anywhere).
  - IMAGE (on the phone): compress to JPEG (80%, max 1280 px), convert to PNG, JPEG or WebP, add a text watermark at the bottom right. Save to Downloads/TS Agent.
  - DESIGN (Gemini image model): Facebook cover, Telegram banner, logo, square social post, and background removal (needs a picture).
- Not done: QR code scanner and generator, barcode generator (need an encoder/decoder library), Markdown editor, video compressor, audio cutter, subtitle generator (needs audio extraction and a speech step). Those need the libraries or the media pipeline added in later rounds.

## Remaining tools (v104)
- Build: the zxing core library is added (com.google.zxing:core:3.5.3). GitHub Actions downloads it when it builds.
- QR & barcode (Profile): make a QR code or a Code 128 barcode from text and save it as PNG; read a QR code or barcode from a picture.
- Markdown editor (Profile): headings, bold, italic, code, bullets and numbered lines, with a preview; copy, and save as .md.
- Subtitles (Profile): Gemini watches a short video (up to about 18 MB) and writes SRT subtitles with timings in the language you choose; saves a .srt file.
- Not done: video compressor and audio cutter (they re-encode media with MediaCodec; a wrong step can damage the file, so they need device testing in a separate round); the design presets' exact sizes (Gemini produces the size it chooses; check before publishing).

## Shorts maker (v105)
- Profile > Shorts maker: choose a video from the phone (up to about 18 MB), say how many shorts and how many seconds each. Gemini finds the best parts with start and end times, with titles and hashtags. CUT ALL cuts them from the video without re-encoding and saves MP4 files to Downloads/TS Agent.
- YouTube links are NOT downloaded. Downloading other people's YouTube videos breaks YouTube's terms. Use your own video file (download it from YouTube Studio).
- Limits: cuts start at the nearest key frame before the start time (up to a second or two early); no vertical 9:16 crop yet; videos over about 18 MB are refused (Gemini's inline limit). Not tested on a device.

## Video generator (v106) with server proxy (website v6)
- Profile > Video generator: write a description, pick 5, 10 or 15 seconds, and MAKE VIDEO. The app sends the job to the website's video_proxy.php, waits (about 8 seconds between checks, up to about 12 minutes), then downloads the MP4 to Downloads/TS Agent.
- The model key (FAL_KEY) stays on the server. The app only has the site address and an app token (Config.VIDEO_TOKEN). The server limits daily jobs (VIDEO_DAILY_LIMIT) and caps length at 30 seconds.
- Model: alibaba/wan-3.0/text-to-video on fal.ai (VIDEO_MODEL). Check on fal.ai that the id and the "duration" input still match before going live.
- Not tested: real key, real video, the fal.ai response format, and the phone.

## Your icon sheet in the app (v107)
- The 28 icons from your sheet are cut into separate transparent PNGs (assets/icons), one per feature, in the same order as the list.
- Profile rows use them: personal, plans, auto reply, business, business manager, phone tools, backup, productivity, command, agent, background, live voice, search, thumbnail, security, notifications, appearance, language, help, logout, video, chat, avatar, builder, pdf, deep thinking, live search, emergency stop. Rows without one keep the built-in icon.
- Limit: the slices can carry faint leftovers from the neighbouring icon on some edges; a cleaner sheet gives cleaner icons.

## Home-screen widget (v108)
- A widget for the home screen: today's messages, replies and unpaid orders, and three buttons (CHAT, REPLY, BUSINESS). Tapping the title opens the app.
- Files: QuickWidget.kt, res/layout/widget_quick.xml, res/xml/widget_quick_info.xml, and a receiver in the manifest.
- Not tested on a device. The widget's numbers refresh about every 30 minutes, or when the phone updates it.

## Dark and light theme, step 1 (v109)
- Theme.kt is now the one place for colours. Dark keeps the green-black look; light is grey-white with darker green, cyan and amber so the icons and text stay readable.
- Profile > Appearance > "Theme: DARK/LIGHT" switches it and restarts the home screen.
- Applied in this step: the home screen and the profile page (their background, accents and text). Other pages still use their own fixed colours and will be moved to the theme in the next step.
- Not tested on a device.

## Theme on all pages, step 2 (v110)
- Every page's background and card fill now follow the theme (dark or light), not fixed colours. Set with Profile > Appearance > Theme.
- Not done: the text colour inside each page (still the fixed neon colours) and the individual layouts. The "ultra beautiful" redesign of every page needs a screenshot from the phone to judge each one; it is a separate step.

## Apps hub, Gallery, Screen recorder (v111)
- Profile > Apps: a grid of apps. The list is AppRegistry.kt. To add an app later: write its Activity and add one line to AppRegistry.apps.
- Gallery: all photos and videos on the phone, newest first. Tabs ALL / PHOTOS / VIDEOS. Tap to open (video plays with controls); SHARE sends it on.
- Screen recorder: asks Android for screen-capture permission each time, then records the screen (video only, about 6 Mbps) in a foreground service with a STOP button in the notification. Saved to Downloads/TS Agent when it stops.
- Not done: recording with microphone sound; deleting from the gallery; a gallery thumbnail cache for many photos.
- Not tested on a device.

## Apps hub like the phone's app drawer (v112)
- Apps page: a search box, then TS Agent's own apps, then every app installed on the phone, each with its real logo and name, in a grid of four. Tap one to open it. Search filters the installed list.
- The own apps still come from AppRegistry.kt.
- Limit: opening other apps needs the phone to allow it (package visibility); the list shows apps that have a launch screen. Not tested on a device.

## App system: shared look, two more apps (v113)
- AppUi.kt: one look for TS Agent's own apps (title bar, cards, pill tabs, round buttons), all from the theme. New apps use it, so they match.
- Clipboard app: save what is on the clipboard (up to 100), tap to copy again, long-press to delete. Only copies you save here are kept.
- Files app: lists what TS Agent saved to Downloads/TS Agent (documents, PDFs, clips, backups, recordings); tap to share.
- Both are registered in AppRegistry.kt, so they appear in the Apps page.
- Not yet restyled: Gallery and Screen recorder still use the earlier layout; next step.
- Not tested on a device.

## Gallery and screen recorder in the app look (v114)
- Gallery: AppUi title bar, pill tabs (ALL, PHOTOS, VIDEOS), background from the theme.
- Screen recorder: AppUi title bar, a round red START / STOP button (from AppUi), background from the theme.
- Not tested on a device.

## Notes app (v115)
- A Notes app in the Apps hub: a list with search, NEW NOTE, an editor (title and text), COPY, DELETE and SAVE. Shows the date of each note.
- Uses the same notes as Profile > Productivity, so nothing is duplicated.
- Icon: borrows the productivity icon until its own logo is added (app_notes.png).
- Not tested on a device.

## App logos: Gallery, Screen recorder, Clipboard, Files (v116)
- The four app logos from the uploaded sheet are cut out and saved as app_gallery.png, app_recorder.png, app_clipboard.png and app_files.png (assets/icons). The black corners around each rounded logo are made transparent.
- The Apps hub uses these logos. Notes still uses the productivity icon until app_notes.png is provided.
- Not tested on a device.

## App store: install and remove apps (v117)
- New App store page (Apps hub > GET MORE APPS). Each app has its logo, a short description, and INSTALL or REMOVE.
- Installed apps show in the Apps hub; removed ones are hidden there. Removing keeps the app's data, so installing again brings it back.
- All five current apps are installed by default.
- Limit: the apps are built into the TS Agent app, so "download" means install or remove, not a download from the internet. New apps will arrive with a TS Agent update. Downloading code from the internet to run is not allowed by Google Play.
- Not tested on a device.

## Calculator and converter (v118)
- Calculator: + - × ÷ %, brackets, decimals, backspace, live result. A small safe evaluator (CalcEngine), no code is run. Works offline.
- Converter: length (metre, centimetre, kilometre, foot, inch, mile), weight (kilogram, gram, pound, ounce), temperature (celsius, fahrenheit, kelvin), and currency. Currency uses a rate you type; the app does not fetch rates.
- Both are in the App store (installed by default) and in the Apps hub.
- Icons: use the command icon until their own logos are added (app_calc.png, app_converter.png).
- Not tested on a device.

## Screen recorder notification controls (v119)
- The recording notification now has buttons like the one in your screenshot: Pause / Resume, Open (opens TS Agent), and Exit (stops and saves). The notification text shows Recording or Paused.
- Not added yet: Screenshot and Tools buttons. A screenshot needs a frame grab from the recording surface; the Tools button needs a menu design. These are next.
- Not tested on a device.

## QR scanner with the camera (v120)
- QR scanner app (Apps hub and App store): opens the back camera, reads QR codes and barcodes live (zxing), and shows the text with COPY and, for links, OPEN LINK. SCAN AGAIN starts again.
- Uses Camera2 directly (no camera library). Camera permission is asked when the app opens.
- Not tested on a device. Scanning rotated codes depends on the code's clarity and the light.

## App lock (v121)
- Profile > App lock: pick any installed app to lock. When a locked app opens, a PIN screen appears over it; the app opens only after the right PIN. Unlocked apps stay open for 60 seconds.
- PIN: 4 to 8 digits, stored as a salted PBKDF2 hash (same PIN module as Business manager). "BACK TO HOME" leaves the app closed.
- Needs two permissions the user grants: Accessibility (to see which app opens) and display over other apps (to show the PIN screen).
- Not done: voice unlock (speech is not a secure key and can be copied), face scan, and the secret-key recovery for a new phone. See the note below.
- Not tested on a device.

### Why face scan and cross-phone recovery are not done yet
- Face data is biometric. Storing or matching faces for identity needs a clear consent flow, a secure store, and legal review. A phone's own face unlock can only unlock that phone; it cannot move your data to another phone.
- Restoring old data on a new phone needs a server (an account and an encrypted cloud backup). The encrypted backup file already exists (Profile > Backup & restore). A recovery key that restores it on the new phone is the safe way; it will be built with the account system.

## Optional voice step after the PIN (v123)
- The PIN is always asked first. If the voice step is ON, after a correct PIN the app asks you to say your phrase; only a matching phrase opens the locked app.
- Set the phrase in Profile > App lock > VOICE STEP. The phrase is stored only as a salted PBKDF2 hash (the same way as the PIN), and matching ignores case and punctuation.
- Turn it off with TURN VOICE STEP OFF. The PIN alone then opens the app again.
- Not tested on a device. Speech recognition can misreport; a phrase that is hard to say clearly may fail.

## Authenticator (v124)
- Apps hub and App store: "Authenticator" gives 6-digit one-time codes (RFC 6238, every 30 seconds, like Google Authenticator), with a countdown. Tap a code to copy it; long-press to delete an account.
- Add an account by pasting an otpauth:// link, or by typing the secret key and the service and account names.
- Secrets are encrypted with an AES-GCM key kept in the Android Keystore. They are not stored in plain text.
- Not done: adding by scanning a QR code (the QR scanner app exists; a link from it is the next step), and cloud sync (the encrypted backup does not include these secrets yet).
- Not tested on a device. Check a code against a real account before relying on it.

## TS Like and TS Chat added as apps (v125)
- TS Like: opens the TS Like site (https://panel.tshost.shop) inside TS Agent (WebView). Links to other sites open in the browser. Its logo is from the TS Like project.
- TS Chat: opens the TS Chat app (package com.tschat.app) if it is installed. If not, it shows how to build and install its APK. It is NOT merged into TS Agent's code yet.
- Why TS Chat is not merged: it needs its own Firebase config (google-services.json), WebRTC, Room and KSP, and billing. Merging those into TS Agent is a large, risky change; it also includes private keys that must not be copied into this repo without a decision.
- Not tested on a device.

## Build fix from the failed run (v126)
- BackgroundActivity: correct battery settings constant (ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).
- BackgroundMode: platform reminder icon (android.R.drawable).
- BootReceiver: duplicate class removed from Reminders.kt (BootReceiver.kt is kept); duplicate receiver and duplicate CAMERA permission removed from the manifest.
- CalcEngine: rewritten as a small parser class (local functions were used before they were declared).
- ConverterActivity: local class renamed from Unit (it clashed with Kotlin's Unit); Typeface imported.
- GalleryActivity: loop variable renamed so lambdas do not shadow it.
- Pages.kt: Activity imported for the menu icon helper.
- VideoStudioActivity: caption result given an explicit type.

## Build fix, round 2 (v127)
- BackgroundMode: the platform icon reference had a doubled "android." prefix; corrected.
- GalleryActivity: the SHARE button inside the viewer used the wrong variable; it now shares the item being viewed.
- Pages.kt: the menu icon helper is called on the activity (act.menuIcon), since it is an extension of Activity.

## Build fix, round 3 (v128)
- BackgroundMode: the platform icon name ic_popup_reminders does not exist (the plural); replaced with ic_dialog_info, which exists.
- All other platform icon names used in the code were checked against the Android names and are valid.

## One text style in chat and answers (v129)
- Typo.kt: one body style (clean sans-serif, comfortable line spacing, theme text colour), one title style, and monospace only for code.
- Chat answers and their text blocks now use the body style instead of monospace; code blocks keep monospace.
- Chat text colour follows the theme (light and dark), not a fixed colour.
- Not yet: the other pages still use their own text sizes and fonts. Each page will be moved to Typo in turn.

## Simpler settings (v130)
- Profile now has 13 rows: Personal Information, Plans, Apps, Auto Reply, Business, Business manager, Backup & restore, Security, App lock, Notifications, Appearance, Language, Help.
- The 15 tool rows (Phone tools, Productivity, Command library, Agent studio, Background mode, Live voice, Thumbnail studio, Video studio, Tools hub, QR & barcode, Markdown editor, Subtitles, Shorts maker, Video generator) moved into the Apps hub and the App store, so all tools are in one place.
- Search settings row removed.
- Not tested on a device.

## Crash reports and a safer Apps page (v131)
- Crash log: if the app crashes, the error and its stack trace are saved to Downloads/TS Agent as crash-<time>.txt. Send that file to fix the crash.
- Apps page: each app tile is built inside a try block, so one bad app cannot stop the whole page.
- The crash on the Apps page could not be read from the screenshot. Open Downloads/TS Agent after the next crash and send the crash-*.txt file.

## Plan 1 page in the new neon-glass style (v132)
- Plan 1 (AI Core) is rebuilt in PremiumActivity.kt: a glowing hero with the plan name, status chips (plan, mic, reply language), quick actions (chat, voice, tools, apps), a usage card (coins are shown as "not linked" until the server is connected), and the question box.
- Colours come from the theme; the glow is the same GlowView used before.
- The old plan 1 class was removed from PlanPages.kt.
- The other pages are not restyled in this round.

## Three plans only (v133)
- The 17 plan pages are removed (PlanPages.kt, PlanFiveActivity.kt) and their manifest entries too.
- The Plans screen shows three plans: Free, Plan 1 and Plan 2, each with its list of features. CHOOSE activates a paid plan (it needs its code if not yet unlocked).
- The plan 1 page (AI Core) stays; the REVIEW button opens it.
- The 17-plan design feature is removed from the rights list. Plan catalog keeps one persona (Neural Core).
- Not tested on a device.

## Dark theme follows the reference photos (v134)
- Dark theme: deep navy background, neon cyan accent, purple and magenta highlights, soft lavender text. Same colours are used by the cards, icons and buttons that read from Theme.
- Light theme is unchanged.
- The icons are the ones cut from your icon sheet (profile rows and the Apps hub).
- Not an exact copy: some pages still use their own fixed greens and will be moved to the theme next.

## Whole app uses the theme colours (v135)
- Every page's fixed greens, cyans, ambers, reds and backgrounds now read from Theme (dark and light). The dark look of all pages follows the reference photos; light mode follows the light colours.
- Layouts are unchanged. Not checked on a device yet; the match to the reference images will be judged from screenshots.

## Neon icon pack (v136)
- The 36 SVG icons from TS_AGENT_Neon_Icons.zip were converted to transparent 256 px PNG files (with a small built-in renderer, since no SVG tool is installed here). A stop icon was added for the emergency stop.
- Every feature key in assets/icons now uses the neon pack, so the profile rows, the Apps hub and the App store show the same style. The app logos (Gallery, Screen recorder, Clipboard, Files, TS Like) are kept as they are.
- Icons with no matching shape in the pack (calculator, converter, QR) borrow the nearest one until their own logos are given.

## Plan 1, 2, 3 as separate pages (v137)
- Plan 3 added to the rights: every paid feature except owner-only ones. Monthly coins and sales text added (placeholders).
- Plan 1 page: AI Core, neon-glass (PremiumActivity).
- Plan 2 page: Voice Studio, violet and magenta, live waveform and a 2 by 2 tile grid (PlanTwoActivity).
- Plan 3 page: still to be built with its own design. The plan list is not yet linked to these pages.

## Plan 3 page and the plan list (v138)
- Plan 3 page: Command Center (PlanThreeActivity). Gold and cyan, a status strip, a 3 by 3 command grid (builder, video, shorts, auto reply, business, agents, backup, live voice, apps), and a question box.
- Plans screen now lists Plan 1, Plan 2 and Plan 3. OPEN goes to the plan's own page; CHOOSE activates it (needs its code if not unlocked).
- Each plan page has its own design: Plan 1 neon glass (cyan), Plan 2 Voice Studio (violet and magenta), Plan 3 Command Center (gold and cyan).
- Not tested on a device.

## Finished: glossy icon set and robot logo in chat (v139)
- The glossy icon sheet (1000233372.png) is cut into 49 transparent PNGs and written into the app under the feature names (profile rows, Apps hub, App store, plan pages).
- Robot logo: the robot from the sheet is placed on the left of every AI reply in chat and on the left of the chat header title.
- Not done: the robot in the app's main header (the home screen title), because that header is drawn by the home screen layout and needs its own change.
- Not tested on a device.

## HD icon pack (v140)
- The HD icon pack (TS_Agent_HD_Icon_Pack, PNG 512 transparent) is written into the app as 256 px PNG under the feature names: profile rows, Apps hub, App store, the app logos (Gallery, Recorder, Clipboard, Files, Notes, TS Like, Authenticator), and the nav icons.
- Brand logos from the pack (ChatGPT, Claude, Grok, Gemini, Play Store) are NOT used: the pack says they are simplified symbols, not official artwork, and using them in the app could breach trademarks.
- Not tested on a device.

## Glossy icons from the chosen sheet (v141)
- The HD redraws were not as polished as the glossy sheet, so the feature icons (security, backup, business, productivity, live voice, command, add, download, settings, chat, PDF, video, thumbnail, gallery, clipboard, files, notes, QR, TS Like, calculator, converter, notifications) are now cut from the glossy sheet 1000233493.png, with the same glossy look as the screenshots.
- Icons that were merged with other shapes on the sheet, or are not on it, keep the HD icons.
- Not tested on a device.

## Home: side menu for the buttons (v142)
- The buttons no longer sit on the home screen. A menu button (☰) in the header opens a side panel with SETTINGS, SETUP, HOME, VOICE MODE, AI TOOLS, HISTORY and PROFILE. Tapping outside the panel closes it.
- The home screen keeps the header, status, reply area, the 3D core and the voice/chat controls.
- Not done yet: the home screen's visual layout still follows the old design, not the screenshot. That is the next step, one screen at a time.
- Not tested on a device.

## Scam alert fixed (v143)
- Money sent from bKash, Nagad, Rocket, banks and cards no longer triggers a scam alert. Confirmation messages ("successful", "সফল", "পাঠানো হয়েছে" and similar) are skipped unless they also ask for a PIN or threaten the account.
- An alert needs two warning signs (or a link). A single word such as "send money" is not enough.
- The alert uses a normal notification sound (not the long alarm), no repeated vibration, and goes away on its own after 4 seconds.
- Not tested on a device.

## REVIEW button moved to the side menu (v144)
- The REVIEW button (opens the plan 1 page) is now in the side menu, not over the home screen's 3D core. It still shows and hides as before.
- Not tested on a device.

## Home header in the reference style (v145)
- The home header now shows the robot logo in a glowing ring on the left, the name "TS Agent", and the tagline "Your AI Assistant & Productivity Hub".
- The ☰ menu button stays on the right. Other header buttons remain in the side menu.
- Not yet: the greeting card, the tool grid and the bottom bar of the reference. Those are the next screen steps.
- Not tested on a device.

## Four pages in the reference style (v146)
- Pages restyled: Tools Hub, Apps, App Store and the profile rows.
- Shared header (AppUi.header): a rounded back button, a neon title and a subtitle. Used by Tools Hub, Apps and App Store.
- Profile rows: rounded neon cards, larger corners, the icon on the left and the chevron on the right.
- Not done: the Chat page (its bubbles already have the robot avatar; the full chat redesign is the next step).
- Not tested on a device.

## Four more pages in the reference style (v147)
- Pages restyled: Plans, Command Library, Agent Studio and Chat.
- Plans, Command Library and Agent Studio use the shared neon header (back button, neon title, subtitle), like the four pages before.
- Chat: its top title uses the neon theme colour and a clean sans-serif title.
- Not tested on a device.

## All feature pages in the reference header (v148)
- 24 more pages now use the shared neon header (back button, neon title, subtitle): App Lock, Authenticator, Auto Reply, Background, Backup, Business, Business manager, Calculator, Clipboard, QR & barcode, Converter, Files, Gallery, Markdown, Notes, Phone tools, Productivity, QR scanner, Screen recorder, Search settings, Shorts, Subtitles, Video generator, Video studio.
- Pages already on the header before this round: Tools Hub, Apps, App Store, Plans, Command Library, Agent Studio.
- Still with their own layout, to do next: Avatar, Builder, Chat (full), Diagram, Live voice, Thumbnail studio, Vision lab, Plan 1, Plan 2, Plan 3, Preview, Test, Voice challenge, Web app and the home screen.
- Not tested on a device.

## Chat page full layout in the reference style (v149)
- Background: dark theme background (was light).
- Your messages: large rounded gradient bubbles (cyan to magenta) with white text, up to 280 px wide.
- Robot in the top bar is larger (36 px).
- Input bar: a dark rounded field with a neon send button (cyan to magenta); the mic button uses the theme's panel and neon outline.
- AI replies keep their reply blocks; their card colours follow the theme.
- Not tested on a device.

## Remaining feature pages (v150)
- Live Voice: the shared neon header.
- Vision Lab: the shared neon header.
- Diagram: a neon title in the theme colour.
- Builder: the top-bar button uses the theme's neon green.
- Thumbnail Studio: the create button uses the theme's cyan, magenta and amber gradient.
- Plans 1, 2 and 3, Avatar, Preview, Web app and the voice challenge were already on the new designs or have no title of their own.
- Not tested on a device.

## Home greeting card (v151)
- A "Hello" card under the header: the greeting with the user's name (set name in Settings, shown as "there" until then), "How can I help you today?", and the TS Agent robot on the right, as in the reference.
- The tool buttons stay in the side menu.
- Not tested on a device.

## AI reply blocks in the dark style (v152)
- The reply cards (text, code, and the other blocks) used fixed light and dark colours. They now use the theme's panel colour, the theme's text colour and the theme's dim colour, so they match the dark chat.
- Not tested on a device.

## Login, sign-up and Google sign-in (v153, website v7)
- Website: login.php and sign-up.php in a neon glass design (dark navy, cyan and magenta, a Continue with Google button). Accounts are stored in the website's database with hashed passwords; sessions use a 30-day token.
- Google: google_start.php and google_callback.php. From the app, Google sign-in opens the website, Google asks for the account, and the website sends the user back to the app (tsagent://auth) with a token. From the web, it sets the login cookie.
- App: Profile > Account & login. Log in or sign up with email and password, or continue with Google. The token and name are saved on the phone, and the name appears on the home greeting. LOG OUT clears it.
- Setup needed (website config.php): GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET from Google Cloud (Web application, redirect URI SITE_URL/google_callback.php). App: set Config.AUTH_BASE to the website address.
- The website must be running and reachable for login to work. Not tested on a device or live site.

## Remaining account items (v154, website v8)
- Login rate limit (website): after 5 wrong passwords for an email or an IP address, login is blocked for 15 minutes. A successful login clears the count.
- Password reset (website): "Forgot password?" on the login page and in the app opens forgot.php. A reset link (one hour, stored as a hash) goes out by email using PHP mail() when MAIL_FROM is set in config.php. Setting a new password signs out all old sessions.
- App token: stored encrypted with the Android Keystore key (AES-GCM), not in plain text. An older plain token is dropped on the next login.
- Not tested on a device or live site. Password reset emails depend on the hosting allowing mail().

## Remaining screen items (v155)
- Live Voice: the big round button is now a dark glossy orb with a neon ring (like the reference), and the status text uses the theme colour.
- Home: a numbers-only card under the greeting shows today's messages, replies and unpaid orders. No buttons on it.
- Not tested on a device.

## Recorder buttons and screenshot (v156)
- The recording notification now has Pause/Resume, Shot, Tools and Exit. Open is replaced by Tools.
- Shot: takes a screenshot through the accessibility service and saves a PNG to Downloads/TS Agent. Needs Android 12 or newer and the TS Agent accessibility service turned on.
- Tools: opens the Tools Hub.
- Not tested on a device.

## Google Drive backup (v157)
- Profile > Google Drive backup. Sign in with Google, then BACK UP TO DRIVE or RESTORE FROM DRIVE. A passphrase (6+ characters) encrypts the backup before it leaves the phone.
- The file is stored in the app's private folder in the user's Drive (drive.appdata scope). The app cannot see the rest of the Drive. One backup file is kept and replaced on each backup.
- Uses the same encrypted backup as Profile > Backup & restore.
- Setup needed in Google Cloud: an Android OAuth client for package com.tsagent.app with the SHA-1 of the signing key (debug and release), and the Google Drive API enabled. No secret is stored in the app.
- Not tested on a device or against the live Drive API.

## Live voice wave and home tip (v158)
- Live Voice: a row of 20 neon bars under the orb, in the theme's cyan.
- Home: a short text line under the stats card, pointing to the menu (☰). It is text only, no button.
- Plan 2 and Plan 3 buttons were already in the neon glass style from the earlier change; nothing more to change there.
- Chat AI reply icons (copy, share, speak) keep their current style; they need a screenshot to match exactly.
- Not tested on a device.

## Chat AI reply icons in the reference style (v159)
- The icon row under each AI reply (copy, thumbs up, thumbs down, speak, share, again) is now cyan, each icon in a round neon ring, like the reference.
- Not checked against the screenshot pixel by pixel; the exact icon shapes come from the existing icon set.
- Not tested on a device.

## Colour styles (v160)
- Profile > Appearance > "Colour style": cycles CYAN (default), VIOLET and GOLD. The choice is saved and the home screen restarts with it. Light theme is unchanged.
- Not done, and why:
  - TS Chat full merge: needs its Firebase project and private keys decided first.
  - Multi-profile: changes how all the app's data is stored; needs a plan so old data is not lost.
  - Widget centre, plugin centre: which widgets and which services to add must be chosen.
  - Video compressor and audio cutter: re-encode media; must be tested on a phone before release.
  - Recovery key: the encrypted Drive backup and the passphrase already cover a new phone.
- Not tested on a device.

## Video compressor and audio cutter (v161)
- Video compressor (Profile): pick a video, choose 480p or 720p, and it is re-encoded with the AndroidX Media3 Transformer (the standard library for this). The result is saved to Downloads/TS Agent. The original is not changed.
- Audio cutter (Profile): pick an audio file or a video, set start and end in seconds, and the audio part is copied without re-encoding (fast, no quality loss). Saved as M4A.
- Libraries: androidx.media3 transformer and effect 1.4.1.
- Not tested on a device.

## Understanding people better (v162)
- Understanding.kt: every AI request now carries rules for reading the person: mixed Bangla, Banglish and English, typos and short forms, meaning over spelling, one short question only when needed, and the intent behind the words.
- Mood: the message is checked for anger, sadness, stress or hurry, happiness, confusion, or neutral, and the reply tone follows it (calm for anger, gentle for sadness, short and quick for hurry, simple for confusion).
- Applies to the chat, the plan pages and the voice replies, because they all go through the same AI call.
- Limit: mood is read from words and punctuation, not from voice tone or face. The rules guide the AI; they do not guarantee perfect understanding.
- Not tested on a device.

## Multi-profile (v163)
- Profile > Profiles: add profiles on this phone, switch between them, and delete one (the main profile cannot be deleted).
- Each profile keeps its own settings, chats, notes, business data, accounts and authenticator codes. The main profile uses the same storage as before, so existing data is kept.
- Switching restarts the app in that profile.
- Not included: separate Downloads folders (files saved to Downloads/TS Agent are shared by all profiles), and profiles inside the Google Drive backup (each profile is backed up with the current profile only).
- Not tested on a device.

## Full backup: everything (v164)
- The encrypted backup now includes: every profile (settings, notes, chats, business data, accounts), the profile list, every project, and every file saved to Downloads/TS Agent.
- Restore brings back all profiles and their settings, the projects and the saved files. Older backups still restore (into the main profile).
- Not included, on purpose: the authenticator secrets and the saved login token. They are locked to this phone's Keystore and cannot be read on another phone. They must be added again on the new phone.
- Google Drive backup uses the same full backup.
- Not tested on a device.

## Scam alert: money transfers and the 3-second limit (v165)
- A normal money notice (sent, received, paid, a balance or amount notice, in English or Bangla) never triggers the alert, from any app, unless it also asks for a code or PIN or has a link.
- An alert now needs a clear danger sign: a request for a code or PIN, a link or APK, a threat with urgency, or a prize with a request for money. Money words alone are never enough.
- The alert disappears after 3 seconds (not longer).
- Not tested on a device.

## Icon check against the photos (v166)
- Checked every icon in the app against the glossy reference sheets. Several were still flat outlines or the wrong picture (a gear for the avatar, three dots for phone tools, a flat circle for appearance, a flat crown). Those now use the matching glossy icons from the reference sheet: crown, home, history, tools, delete, profile, phone, avatar (robot), appearance (palette), background (moon), settings, share, translate, like, dislike, microphone, menu.
- Not a pixel-for-pixel match: the reference photos are AI renders, and some features have no icon in any sheet (for example arrows, toggles and chevrons). Those stay simple line icons.
- Not tested on a device.

## Limit reached card in chat (v167)
- When the daily AI limit is used up, the chat shows a "Limit reached" card (like the reference): "Resets at <time>" and an UPGRADE button that opens the plans. The reset time comes from the server (reset_at); if the server does not send it, the next midnight is used.
- The limit is detected from the server's 402 or 429 reply. Other key or network errors still show the normal message.
- The daily numbers and limits per plan are set on the server (TS Cloud). The app only shows the result.
- Not tested on a device or against the live server.

## Voice mood design: the turning orb (v168)
- Live Voice now starts with the voice orb from the reference (MISS SARA voice screens): a sphere of glowing cyan dots that turns slowly, with orbit rings. It pulses while listening (tap to start or stop).
- Not yet matched: the reference's status panels (signal scan, today's tasks, the LISTENING label with ABORT, and the bottom bar). The bottom bar is in the side menu by your rule.
- Not reviewed yet: about 60 of the 91 uploaded photos (sheets 3 to 5). Continue with those next.
- Not tested on a device.

## Voice labels and sheets 1 to 3 reviewed (v169)
- Live Voice status uses the reference's style: READY, LISTENING and SPEAKING in capitals with a cyan glow.
- Reviewed sheets 1 to 3 (about 60 of 91 photos): the MISS SARA home with the voice states (LISTENING, SPEAKING), the voice assistant dialogue, the plan and profile screens, and product sample photos (not app screens).
- Sheets 4 and 5 are next.
- Not tested on a device.

## 3D animation maker (v170)
- Profile > 3D animation: describe the animation (for example "2027 in glowing 3D letters, rising like a sunrise" or a 16 December event). The AI writes one 3D page with Three.js, it is saved to Downloads/TS Agent as an HTML file, and it opens inside the app. OPEN LAST ANIMATION shows it again.
- Needs internet: the page loads the Three.js library from cdnjs.
- Not done yet: the chat trigger (saying "make a 3D animation" in chat), scheduling it for a date, and sharing it.
- Not tested on a device.

## Chat makes animations and opens them (v171)
- In the chat, say for example "3টা অ্যানিমেশন তৈরি করো" or "make 3 animations of ...". The AI makes the number you asked for (1 to 5, Bangla or English digits and words), saves each one as an HTML file in Downloads/TS Agent, and opens the first one in the app at once. The chat shows the progress and how many were made.
- The animation is written by the AI from your words, so each one is different.
- Needs internet for the AI and for the Three.js library.
- Not tested on a device.

## Bangla voice guide and meal reminders (v172)
- Voice guide (ভয়েস গাইড): when the accessibility service is on, tapping a button or feature makes the phone say what it is, in Bangla. It is ON by default; the switch on the page turns it off and on. It uses Android's offline text-to-speech (bn-BD, falls back to English if Bangla voice is not installed). No API needed.
- Limit: other apps speak their own labels (which may be in English); TS Agent's own buttons are spoken in Bangla.
- Meal and sleep reminders in Bangla at 8:00 (breakfast), 13:00 (lunch), 17:00 (tea and rest), 21:00 (dinner), 22:30 (sleep). Each one shows a notification, plays a 2-second chime (not silent), and is also spoken. They repeat daily.
- Reminder times are fixed for now; changing them needs a setting.
- Not tested on a device.

## Scheduled animations and share (v173)
- Chat: a date in the message books the animation for that day at 09:00 (for example "১৬ ডিসেম্বর সকালে একটা 3D অ্যানিমেশন বানিয়ে রাখো"). The chat confirms the time. On that day the app makes it in the background and shows a notification; tapping it opens the animation in the app and the voice says it is ready.
- Without a date, the animation is made right away (as before).
- Animate3D keeps the last animation in a file, so the notification can open it. SHARE LAST ANIMATION sends the file to another app.
- Not tested on a device.

## TS Chat uses its own Firebase settings (v174)
- The Firebase project of TS Chat (tschat-26b6a) is used directly, with the public settings from its google-services.json (project id, app id, API key, database URL). No new console registration is needed for this connection, and no private key is in the app.
- Added the Firebase Realtime Database library.
- TS Chat (Apps hub) is now a chat page on the same database: send a message to a phone number (msgs/<number>) and read messages sent to your number, live.
- Limit: this is the message part only. TS Chat's calls, groups, contacts, login and encryption are not yet in TS Agent, and TS Chat's database rules must allow this app to read and write these paths.
- Not tested on a device.

## Photo designs: Auto Reply and Backup (v175)
- Reviewed sheet 4 (uploaded photos 1000233451, 1000233452_1 and others).
- Auto Reply and Backup & Restore now use the photos' style: bright neon gradient buttons (green to cyan) with dark bold text, glowing bold section titles, and rounder cards.
- Not an exact match: the photos are AI renders. Layout order and labels are kept as in the app.
- Not tested on a device.

## Remaining photo items, part 1 (v176)
- Home: a status card row with six cells as in the photo: UPTIME, ACCESSIBILITY (ON/OFF), OWNER, PLAN, COINS, COMPANION. Values are read from the app's real state.
- Live Voice: SIGNAL SCAN and TODAY'S TASKS cards under the orb; an ABORT button appears while listening and stops it.
- Still to do: the home 3D core as a dot globe with the AI CORE badge; green toggle switches on the settings and profile pages; the chat input bar's round mic and send buttons; plan pages' inner buttons.
- Not tested on a device.

## Remaining items, part 2 (v177)
- Home: the neon voice-orb core now sits in the stage, with an AI CORE badge at the top right (the old 3D view stays underneath, hidden where it was before).
- Chat: the mic icon in the input bar uses the theme's neon colour instead of grey.
- Not done in this round: the green on/off toggles (the app's on/off choices are pill buttons on the Auto Reply, Background and App Lock pages, not switches), and the inner buttons of the Plan 1, 2, 3 pages.
- Not tested on a device.

## Remaining items, part 3 (v178)
- Green on/off switch (AppUi.toggle): used for Auto reply, Any app with a reply button, and Welcome message on the Auto Reply page.
- Plan 2 and Plan 3 buttons: neon gradient with dark text.
- Chat send button: already a neon cyan-to-magenta round button (checked, no change needed).
- Meal and sleep reminder times: a new page (profile > খাবার ও ঘুমের সময়) sets each time; saved, and the reminders are booked again.
- Still to do: the Background Mode on/off button and the App Lock choices as switches; the Plan 1 page's inner pills.
- Not tested on a device.

## Gallery to Google Drive (v179)
- BACK UP GALLERY TO DRIVE: every photo and video in the phone's gallery is encrypted (passphrase) and stored in the app's private Drive folder, one file per item. Items already backed up are skipped next time. Nothing is deleted from the phone or from Drive.
- RESTORE GALLERY FROM DRIVE: on a new phone, or after signing in with the same Google account, the items come back into Pictures/TS Agent and Movies/TS Agent. Items already restored are skipped.
- Items over 150 MB are skipped (counted in the summary) to keep the phone's memory safe.
- The salt needed to open the items is stored in the same Drive folder, so only the passphrase is needed on a new phone.
- Limit: a large gallery takes a long time and uses Drive storage (the Google account's space). The app must stay open while it runs.
- Not tested on a device.

## Last design items (v180)
- Background Mode on/off is now a green switch (AppUi.toggle).
- App Lock: each locked app is a green switch.
- Plan 1 (AI Core) pills: neon gradient buttons with dark text, like Plans 2 and 3.
- Not tested on a device.

## Currency and large uploads (v181, website v9)
- Money: prices show in ৳ (taka, Bangla digits) by default, or in $ (dollars). The profile row switches between them. The dollar rate is kept in settings (default 120).
- Plan cards show their price in the chosen currency. The prices (9, 19, 29 dollars a month) are placeholders until confirmed.
- Website v9: .user.ini sets uploads up to 300 MB (post limit 320 MB, 10-minute time limit). Works on hosts that let PHP read .user.ini; on other hosts the limit is set in the host's PHP settings.
- Not tested on a device or on the live host.

## Eyes: photo, video and screen (v182)
- দৃষ্টি (Profile): pick a picture, a video, or look at the phone screen now. The AI says what is there and what is wrong, and how to fix it, in Bangla.
- Pictures use the vision model (Llm.completeVision). A video up to about 18 MB is sent whole; a longer one is looked at through still frames.
- Screen: a screenshot is taken through the accessibility service (Android 12 and newer) and analysed. It only reads the screen; it does not tap or change anything.
- Limits: video analysis is an estimate from the frames, and the AI can be wrong. The screen check needs the accessibility service on.
- Not tested on a device.

## Model picker for coding (v183, website v12)
- Profile > কোডিং মডেল বাছাই: the app shows the models that have a key set on the website (loaded from models.php). Pick one before a coding job; the choice is saved.
- Each model is sent only to its own provider API. If that API fails, the error is shown; no other API is tried.
- Website: models_config.php lists the models (name, provider, API model name, key). The workspace has a model choice; only models with their key set appear.
- Logos: the picker shows a provider badge (text), not brand logos. Real brand logos need the owner's permission to use.
- The API model names in models_config.php must be checked against each provider's own list before use.
- Not tested on a device or the live site.

## Model cards shown by default (v184)
- কোডিং মডেল বাছাই now shows the model cards by default (GPT-5.5-Pro, GPT-5.3-Codex, GPT-5.4-Pro, Claude-Opus-5.5, Claude-Fable-5.2, Gemini-3-Flash, GPT-5.4-Nano, GPT-4o-mini), even before any API is set.
- A card is "তৈরি" (ready) when its API key is set on the website, and "API দরকার" otherwise. Choosing a card saves it; it works only with its own API.
- The cards use a neon mark with the model's first letters, not brand logos (brand logos need the owner's permission).
- Not tested on a device.

## Green style of the reference screens (v185)
- A GREEN colour style is now the default for the dark theme: near-black green background, bright green (#00FF9C) accents with teal secondary, pale green text. This matches the sheet of feature screens (Command Library, Agent Studio, Background Mode, Live Voice, Search Settings, Thumbnail Studio, QR, Tools Hub, Subtitles, Shorts, Video Generator, App Lock, Apps, Settings, About).
- Profile > Appearance > Colour style cycles CYAN, VIOLET, GOLD and GREEN.
- Honest limit: the layout is the app's own. Exact pixel match is not guaranteed.
- Not tested on a device.

## Closer to the reference sheet (v186)
- Buttons across the app now use the sheet's style: dark fill, a bright green outline, bright bold text (were solid gradient blocks).
- Page titles are capitals in bold bright green, as in the sheet.
- Cards, inputs and toggles already follow the green theme (v185).
- Not an exact pixel match. A phone screenshot is needed to tune the remaining sizes.
- Not tested on a device.

## Solid main buttons like the sheet (v187)
- New solid style (AppUi.solid): bright green fill with dark bold text, used for the main action on the sheet: GET MORE APPS (Apps) and TURN ON ACCESSIBILITY (App Lock).
- Other buttons keep the outlined sheet style.
- Not tested on a device.

## Sheet check, round 2 (v188)
- Solid main buttons (as on the sheet) now also on: CREATE SUBTITLES, MAKE VIDEO, MAKE QR CODE.
- Still different from the sheet (not yet done): App Lock keypad with PIN dots; Background Mode big power ring; Live Voice Stop pill and language dropdown; Tools Hub grid of icon tiles; Apps page banner card; Settings toggles with icon rows; Markdown toolbar and tabs; Thumbnail Studio tabs; Shorts style thumbnails.
- Not tested on a device.

## App Lock as on the sheet (v189)
- App Lock page: a shield icon at the top, four PIN dots that fill as you type, and a keypad 1-9, 0 and backspace in round outlined keys. Typing uses the same PIN as before (4 to 8 digits), saved with SAVE PIN.
- Not tested on a device.

## Tools Hub tiles with the glossy look (v190)
- Tools Hub (Text tab) starts with a grid of six glossy neon tiles: Notes, Clipboard, Files, QR Scanner, Calculator, Converter. Each has its icon on a soft white highlight (the gloss), a neon green rim, and opens its page.
- Not tested on a device.

## Glow on every page (v191)
- A shared Glow helper adds a soft coloured halo just outside each neon border (the glow of the sheet).
- Applied to the shared neon cards, buttons (outlined and solid), and to 21 neon backgrounds on 16 pages (Tools Hub tiles, Live Voice, Plans, Chat, Home, Apps, Profiles, Drive, Login and more).
- Pages that set a background colour later keep their plain shapes.
- Not tested on a device.

## Background power ring and Live Voice Stop pill (v192)
- Background Mode: a big glowing power ring (tap to turn on or off), with the status pill under it: "BACKGROUND MODE: ON (tap the ring to turn off)".
- Live Voice: while listening, a wide "■ STOP" pill appears in the sheet's style; the orb hides so the Stop pill is the action. Tapping Stop ends listening as before.
- Not tested on a device.

## Apps purple banner (v193)
- Apps page: "Get More Apps from TS Agent" banner in purple-to-blue with a glow, and an OPEN STORE pill, as on the sheet. Tapping it opens the App Store.
- Not tested on a device.

## Settings switches as on the sheet (v194)
- Search Settings page (the settings list): three green switches at the top: Dark Mode, Auto Save, Notifications. Dark Mode switches the theme and the page restarts; the other two are saved settings.
- Not tested on a device.

## Model photos in the picker (v195)
- The model cards now show the model photos from Poe_Model_Photos_Separate.zip (8 coding models: GPT-5.5-Pro, GPT-5.3-Codex, GPT-5.4-Pro, Claude-Opus-5.5, Claude-Fable-5.2, Gemini-3-Flash, GPT-5.4-Nano, GPT-4o-mini), in round glossy frames.
- The photos are stored in assets/models/ with each model's id.
- Use of the photos is the owner's responsibility: they are brand logos, so the rights to use them in the app should be confirmed.
- Not tested on a device.

## Used photos and second design images (v196)
- 15 design photos from the two packs are in assets/designs/ (shorts styles, video generator styles, thumbnail, subtitles and QR samples, apps banner).
- Shorts Maker and Video Generator show a row of these style photos, in glossy frames, under the length choice. Tapping them is for now a visual choice only; applying a style to the output is the next step.
- The QR, thumbnail, subtitles and apps banner samples are in the assets for later use.
- Not tested on a device.

## Continue and "still working" in chat (v197)
- While an answer is being prepared, the chat shows "Still working on it..." in the AI bubble.
- When the daily limit is reached, the limit card has a CONTINUE button next to UPGRADE. CONTINUE sends the last question again (use it after the limit resets).
- Not tested on a device.

## Background Mode auto features (v198)
- Background Mode page: the sheet's Auto Features with three green switches: Auto Reply, Auto Post, Auto Action (saved settings).
- Still open from the sheets (not done yet): Command Library's Save Command style, Agent Studio agent cards and tabs, Live Voice language chips (Gemini, ChatGPT, Claude, Grok), Search Settings row icons, Thumbnail Studio style chips, QR Barcode tabs and share row, Tools Hub categories (Text/Media/Utility), Markdown editor toolbar, Subtitles dropdowns and preview, Shorts Maker options, Video Generator style photos, Calculator, Converter, Notes, Task List, Encode and Decode pages, Settings rows with icons and toggles.
- Not tested on a device.

## Batch 1 of 3 (v199)
- Command Library: solid bright save button (SAVE NEW COMMAND / SAVE CHANGES).
- Agent Studio: top cards "Create New Agent" (dashed plus card) and "TS Agent" with the robot and an Active label.
- Background Mode: a "Service Active" card under the power ring with the notification line.
- Not tested on a device.

## Batch 2 of 3 (v200)
- Live Voice: the four provider chips (Gemini, ChatGPT, Claude, Grok) under the status cards, with glow.
- Search Settings: a small icon before each setting name (personal, plans, auto reply, notifications, appearance, language, security).
- Thumbnail Studio: a Style row (Bold, Clean, Cinematic, Neon) above the create button, as on the sheet.
- Not tested on a device.

## Batch 3 of 3 (v201)
- QR & Barcode: QR CODE and BARCODE tabs (the selected one filled), a GENERATE QR button, a DOWNLOAD and SHARE row, and SCAN QR CODE.
- Tools Hub: categories TEXT, MEDIA, UTILITY (Image is under MEDIA).
- Markdown Editor: a toolbar with B, I, S and the code mark.
- Not tested on a device.

## Next batch: Subtitles, Shorts Maker, Video Generator (v202)
- Subtitles: CHOOSE A VIDEO as a solid button, and the main button is GENERATE SUBTITLE.
- Shorts Maker: tabs SELECT CLIPS (selected) and RECORD (opens the screen recorder), and a solid GENERATE SHORT button.
- Video Generator: the main button is a solid GENERATE VIDEO.
- Still open: Encode and Decode, App Lock lock screen, Apps, Calculator, Converter, Notes, Task List, Settings icons and toggles.
- Not tested on a device.

## Photo icons on every page header (v203)
- Every page that uses the shared header now shows its own glossy icon from your photo packs at the left of the title (for example Command Library, Agent Studio, Tools Hub, Subtitles, Shorts, Video Generator, App Lock, Apps, Settings, Notes, Calculator, Converter, Clipboard, Files, Gallery, Recorder, Auto Reply, Business, Backup, Plans).
- Pages without a matching icon show the title only.
- Not tested on a device.

## Remaining icons on headers (v204)
- Page headers now also get icons for: 3D Animation, Audio cutter, Video compressor, Vision Lab (দৃষ্টি), Encode and Decode (uses the converter icon for now), Phone Tools, Productivity, Profiles, Account, Google Drive backup, Business Manager, TS Chat, ভয়েস গাইড, App Store, Video Studio, AI Core and Command Center (Plan 1 and 3), Plans.
- Still open: the App Lock lock screen (PIN screen shown over a locked app), the rows inside Calculator, Converter, Notes, Task List and Settings, and the Plan 2 page's header. These need their own pass.
- Not tested on a device.

## Lock screen keypad and Voice Studio icon (v205)
- The lock screen shown over a locked app now has the sheet's look: the shield, four PIN dots that fill as you type, and the round 1-9, 0, backspace keypad. The PIN is checked as before.
- Voice Studio (Plan 2) header shows the Live Voice photo icon.
- Still open: the rows inside Calculator, Converter, Notes, Task List and Settings. Each needs its own pass (rows, buttons and toggles on those pages).
- Not tested on a device.

## Calculator keys and Notes rows (v206)
- Calculator: the equals key is a solid bright cyan button; operators stay bright green; numbers stay dark round keys.
- Notes: each note card has the notes photo icon on the left, with the title, text and date beside it.
- Still open, and why: Converter rows, Task List (it is not a separate page in the app yet; tasks live inside Productivity, so a Task List page must be created), and the Settings rows with icons and toggles inside the profile list. These need a separate pass each.
- Not tested on a device.

## Converter dropdown, Task List page (v207)
- Converter: the category is a dropdown-style card (for example "Length Converter ▾"); tap to move to the next category.
- Task List: a new page (Profile > Task List) with an add field, ADD TASK button, tick to mark done, and long-press to delete. Tasks are saved on this phone.
- Settings rows: the profile rows already have their icons, chevrons and the green switches for Dark Mode, Auto Save and Notifications (v194). No further change in this pass.
- Not tested on a device.

## More items (v208)
- Markdown Editor: PREVIEW and SAVE FILE as solid bright buttons.
- Thumbnail Studio: source tabs Upload, Text, Sticker above the title step (Text selected, as on the sheet).
- Still open and why: the Encode and Decode tabs (need a separate page with its Result box), the Apps banner photo (no banner photo has been supplied for the app), the Settings row-by-row match and Converter inner boxes (need phone screenshots), the Plan 1 inner pills, and the features listed in the last summary (TS Chat calls and groups, recovery key, Widget Center, Theme Marketplace, Plugin Center, multi-profile for downloads and Drive backup). These need decisions or your external setup.
- Not tested on a device.

## Encode and Decode page, Apps banner photo (v209)
- Encode and Decode (Profile): tabs BASE64, URL, HTML; a text box; solid ENCODE and DECODE buttons; a Result box that can be selected and copied.
- Apps: the store banner photo from your pack at the top of the purple "Get More Apps" card.
- Not tested on a device.

## Converter unit dropdowns (v210)
- Converter: the FROM and TO units are dropdown cards like the sheet ("Meter (m) ▾"); tap to move to the next unit.
- Not tested on a device.

## Thumbnail sample (v211)
- Thumbnail Studio: until a thumbnail is made, the preview shows the sample thumbnail from your photo pack.
- Checked against the sheet from code: Settings rows, Plan 1 pills, Apps banner, Notes, Calculator and Converter already follow the sheet's structure from earlier passes. Exact pixel match needs your phone screenshots.
- Not tested on a device.

## Remaining items from the design photos (v212)
- Markdown Editor: Preview and My Document tabs.
- Thumbnail Studio: the three steps as chips (1 Title, 2 What's Video?, 3 Add Photo).
- Subtitles: a row of colour dots for the subtitle style.
- Tools Hub (Text): a Count row (Words, Characters, Lines, Paragraphs) and a Case Converter row (UPPER, lower, Title).
- Not tested on a device. The exact pixel match still needs phone screenshots.

## Last remaining items (v213)
- Settings: the Language row shows the current choice with the dropdown mark (Auto, Bangla or English).
- Shorts Maker and Video Generator: the style photos are bigger, closer to the sheet.
- Tools Hub Image and Design tabs already have their own tools (kept as they are).
- Not tested on a device. The exact pixel match still needs phone screenshots.

## Static check of the whole project (v214)
- Checked every helper call (AppUi, Theme, Glow, Money, DesignStrip and the others): all are defined.
- Checked common Android classes used in each file against its imports. Fixed two missing imports: Color in Plan 2 (Voice Studio), Typeface in Diagram.
- The Kotlin compiler is not available in this environment, so the real build (GitHub Actions) is the final check.
- Pixel match with the design photos is still not verified; it needs phone screenshots.

## Voice message and working animation in chat (v215)
- Voice: the mic in the chat listens, and what you say appears as your message and is sent at once.
- While the AI works, the waiting bubble cycles through steps (analysing, reading the project, writing files, checking the code, almost ready), then the answer replaces it.
- Not tested on a device.

## Pictures inside answers (v216)
- The chat AI can mark where a picture helps with [IMG: words]. The app searches Pexels (free key set in Config.PEXELS_KEY) and shows up to 3 matching pictures in a row under the answer. The tag is removed from the text.
- Without the key, answers show as text only.
- Not tested on a device.

## Problem log and button purposes (v217)
- Problem log: real errors are recorded (chat AI and server failures, backup failures). The assistant is told the recent problems and reports them to the owner in chat when they are relevant or when asked, saying where it went wrong.
- Voice guide: while it is ON (default), tapping a button says what the button is for in Bangla (save, start, stop, back, settings, upload, download, share, delete, scan, generate, encode, decode, preview, login). Unknown labels say only their name. When it is OFF, it says nothing.
- Checked: each edited file's brackets and parentheses balance. Kotlin compile still needs the GitHub build.
- Not tested on a device.

## Knowledge and protection (v218, website v15)
- The assistant in the app knows all TS Agent features and how to use them (AppKnowledge.kt).
- Protection rules, in the app and on the website (guard.php): the assistant never shares the project or source files, keys or database; never copies TS Agent, another site or app, or the design photos and icons; it builds original work and says so, and keeps helping.
- Limit: rules guide the assistant's behaviour; they do not make the app's compiled code or a public website impossible to copy. Stronger protection (code shrinking and obfuscation in the release build, and owner-only download links) is a separate step that needs your decision, because it can break things if done blindly.
- Not tested on a device.

## Harder to copy (v219, website v16)
- Release build: code is shrunk and scrambled (R8, obfuscation), and unused resources are removed. Rules are in app/proguard-rules.pro. Test the release build on a phone before you publish it, because scrambled code can break features that rely on names.
- Manifest: app data cannot be backed up off the phone (allowBackup off).
- Website: .htaccess blocks folder listing, data folders, databases and internal config files.
- Website: project files, zips and the workspace are only for the owner (OWNER_EMAIL in config.php, set it to your login email).
- Not tested on a device or the live server.

## Course page (v220)
- Profile > কোর্স (শেখা): three choice cards (device, hours a day, material) like the course outline. Tapping a choice selects it.
- "আমার কোর্স শুরু করো" saves the daily routine (video 30 min, book 30 min, coding 45 min, revision 15 min, weekly project) as tasks in the Task List, and shows the routine and the skills.
- The course's outside links were left out on purpose; add official course links in a later step if you want them.
- Not tested on a device.

## Course lessons step by step (v221)
- The course now has six lessons (the six projects): each with its steps written in order, a picture for the step (taken from the course photo folder assets/course/project01.png … project06.png; the picture shows only when the file is added), and a button that opens the chat to explain that project step by step.
- No videos: the lessons are text, pictures and the chat.
- Not tested on a device.

## Course pictures saved (v222)
- The six project pictures were cut from the screenshot you sent (the project grid) and saved as assets/course/project01.png to project06.png. The course lessons show them automatically.
- The step-by-step lessons use these pictures for the project as a whole. Separate pictures for each step can be added the same way.
- Not tested on a device.

## Course examples and sources (v223)
- Course: the first HTML page and the first Flutter screen are shown as code (selectable, to copy).
- Course: the learning sources (Dart, Flutter, the Flutter roadmap, the Google Flutter course) as plain official links. Tracking parameters were removed.
- Not tested on a device.

## Backend and Flutter stage (v224)
- Course: the backend learning sources (PHP, MySQL, Laravel, Web API, Git and GitHub) as official references.
- Course: the backend projects (login, admin dashboard, product, order, blog, payment demo) and the Flutter projects (task app, messaging, counter, location tracking, Figma to Flutter, running on a phone).
- Third-party design pictures from the pasted list are not embedded (they belong to other sites).
- Not tested on a device.

## Full course syllabus, step by step (v225)
- CourseSyllabus.kt: the full course (8 phases: computer basics, HTML, CSS, JavaScript, PHP and MySQL, advanced website, Android with Flutter, professional projects), with weeks and topics in order, plus official sources without tracking links.
- Course page: each phase and topic has a tick box (saved on the phone), and the page shows the overall progress.
- The assistant knows the whole course (AppKnowledge) and teaches it step by step in Bangla.
- Not tested on a device.

## Cyber Security track (v226)
- Course: a second track, Cyber Security (defensive and legal), with five stages: computer and networking, Linux and Python, security fundamentals, web application security (OWASP), and defence, forensics and cloud.
- Practice only on your own systems or authorised labs. The assistant teaches defence and learning, and does not give attack instructions against other people's systems.
- Sources: NIST, OWASP, Cisco Networking Academy, CISA, free PDF textbooks (no tracking links).
- Not tested on a device.

## Mini App Store (v227)
- Profile > Mini App Store: the built-in mini apps (Notes, Calculator, Converter, QR & Barcode, Clipboard, Files, Task List, Encode & Decode, Thumbnail Studio, Markdown Editor), each with an on/off switch and a short description.
- Turning a mini app off hides it from the menu (MiniAppStore.isOn). The Tools Hub and the home menu can use the same check next.
- Plugin Marketplace (third-party plugins) is not built yet: outside code must not run until it has been reviewed for safety and for store rules. Decision needed from the owner.
- Advanced systems from the list (backup center, server dashboard, log analyzer, deployment, webhooks, status page, incident manager) are server-side tools; they belong to the website, not the app. Not built in this step.
- Not tested on a device.

## Warranty, Subscriptions, Documents (v228)
- Three offline mini apps, added to the Mini App Store with on/off switches:
  - Warranty Tracker: product and the warranty end date (yyyy-mm-dd). Shows the days left and warns in orange within 7 days.
  - Subscription Manager: service and the monthly or yearly amount.
  - Document Organizer: document name and its category.
- Long-press an item to remove it. Data stays on this phone.
- Not in this step (need decisions or a server): Shared Notes, Team Workspace, Team Chat, Meeting Minutes, Voice Notes Transcriber, Screen Annotation, DNS, SSL, SEO and accessibility checkers, Knowledge and Research tools, Multimedia Studio. Each needs its own plan.
- Not tested on a device.

## Developer Tools mini app (v229)
- Developer Tools in the Mini App Store (offline, no internet): JSON format and check, SHA-256 and MD5 hash, regex tester.
- Other items from the list (Regex and JSON already here, Base64 and URL already in Encode and Decode, SQL, cron, SVG, minifier, Color and CSS gradient generators, Habit Tracker, Kanban, Invoice and Stock tools, Secure Notes) are planned as the next small tools.
- Not tested on a device.

## TS Learning Academy menu (v230)
- The home side menu has a LEARNING ACADEMY entry that opens the course (full syllabus, step-by-step lessons, progress, Cyber Security track, examples and sources).
- The course's pictures from the photo packs and the official sources are used; third-party design pictures from the pasted list are not embedded.
- Not tested on a device.

## More skills in the academy (v231)
- Academy: an "আরও স্কিল" section with four groups: Website, Programming languages, Cyber Security (lawful labs only), and Other skills (AI and ML, graphic design, video editing, app development).
- The third-party images of the list are not embedded.
- Not tested on a device.

## Expense Tracker and Password Strength (v232)
- Expense Tracker (Mini App Store): write what you spent and the amount; shows the total; long-press to remove. Stored on this phone.
- Password Strength (Mini App Store): checks length and character kinds, gives a level (weak, medium, strong) and tips. The password is never saved or sent.
- Not tested on a device.

## Habit Tracker and Invoice (v233)
- Habit Tracker (Mini App Store): add a daily habit, tick it for today, see the streak (days in a row). Long-press to remove. Stored on this phone.
- Invoice (Mini App Store): customer name, items with quantity and price, a running total, and a text you can share with any app. Nothing is saved or sent by itself.
- Not yet: Customer Manager, Stock Manager, Profit & Loss (next step).
- Not tested on a device.

## Recent Activity (v234)
- Profile > Recent Activity: the last 30 pages opened (chat, academy, live voice, tools, mini apps and others), newest first, with date and time. Stored on this phone; "ইতিহাস মুছুন" clears it.
- Not in this step: Offline Tools Mode and Custom Home Dashboard (they change the main menu and home, so they wait for your decision).
- Not tested on a device.

## PDF Tools and Storage Analyzer (v235)
- PDF Tools (Mini App Store): make one PDF from several photos (saved to Downloads/TS Agent), and open a PDF to see its first page and page count. Uses Android's own PDF support; no extra library, no internet.
- Storage Analyzer (Mini App Store): how much space photos, videos and audio take, the counts, and the 10 biggest files. Read-only; it does not delete anything. Asks for media permission first.
- Not in this step: Document Scanner (needs the camera capture step and cropping), AI Document Analyzer (can use the vision model on the PDF page image, next step), and text search inside PDFs.
- Permissions added: READ_MEDIA_AUDIO, and READ_EXTERNAL_STORAGE up to Android 12.
- Not tested on a device.

## Free tools from group 4 (v236)
- API Tester (Mini App Store): send GET, POST, PUT or DELETE to an http or https address, with headers and a body; shows the status, headers and reply. Uses the phone's own internet. Free. Use it only on APIs you own or are allowed to test.
- Speech to Text (Mini App Store): speak and the words appear, with copy. Uses the phone's built-in speech recognition, so there is no API cost.
- Not in this step: AI Image generation and Background Remover. These need a paid AI service or an on-device model; the owner chooses which (see the cost note).
- Not tested on a device.

## Step lessons for the skills (v237)
- Academy > স্কিল পাঠ: choose HTML, CSS, JavaScript, Python, PHP, Node.js, Java, Kotlin or Design. Each skill shows its steps in order with tick boxes (saved on this phone) and a count of finished steps.
- "এই স্কিল AI দিয়ে বোঝো" opens the chat with that skill's steps, so the assistant teaches it step by step in Bangla.
- Not tested on a device.

## Downloads per profile (v238)
- Files saved by the app now go to Downloads/TS Agent/<profile name> for every profile except the main one (main keeps Downloads/TS Agent as before). So files of one profile do not mix with another's.
- Drive backup already covers every profile, all settings, the saved files and the gallery (v164, v179). Nothing was removed.
- Not tested on a device.

## Choice cards in chat, Drive current-profile switch (v239)
- Chat: when the AI asks the person to choose, it writes [CHOICE: question | option | option]. The app shows the question and each option as a button under the answer; tapping an option sends it as the next message (like the course radio questions).
- Drive backup page: a switch "শুধু বর্তমান প্রোফাইল ব্যাকআপ". Off (default) = all profiles as before; on = only the profile you are in.
- Not tested on a device.

## Background Remover on the phone (v240)
- Background Remover (Mini App Store): choose a photo; the person is kept and the background becomes transparent. Runs on the phone with Google ML Kit selfie segmentation (free, no API key, no internet at run time). Saved as PNG in Downloads/TS Agent.
- Best with photos of people. Other subjects (products, objects) need a different model; not included.
- Added dependency: com.google.mlkit:segmentation-selfie:16.0.0-beta6. The version was not checked against the live library list here; if the GitHub build says it cannot find it, tell me and I will change the version.
- AI Image (on the phone): not added in this step. On-phone image generation needs a large model file (typically over one gigabyte) downloaded to the phone, and slow on most phones. It needs a specific model choice and a download manager; not wired yet.
- Not tested on a device.

## Document Scanner, AI Document Analyzer, Social & YouTube tools (v241)
- Document Scanner (Mini App Store): take each page with the phone camera, then make one PDF (Downloads/TS Agent). Uses the camera app; no extra library.
- AI Document Analyzer (Mini App Store): choose a PDF; its first 3 pages are shown to the AI as pictures, and it answers your question in Bangla (default: summary).
- Social & YouTube (Mini App Store): the AI writes captions, hashtags, YouTube titles, YouTube descriptions or bios from a topic you give. Copy the result.
- Not done in this step: deep skill lessons with full code examples (the step list exists; full lessons are a separate long piece).
- Not tested on a device.

## Business tools and Offline Tools Mode (v242)
- Customer Manager, Stock Manager (name, phone or note, and stock quantity), and Profit & Loss (sales and costs, with the total profit or loss) in the Mini App Store. Offline; stored on this phone.
- Offline Tools Mode: a switch on the Mini App Store page. When on, the tools that need the internet (API Tester, AI Document Analyzer, Social & YouTube) are marked as off; the rest keep working.
- Not done in this step (need decisions or a separate large build): Custom Home Dashboard, TS Chat calls and groups, recovery key, Widget / Theme / Plugin Center, Plugin Marketplace (outside code needs a safety review first).
- Not tested on a device.

## AI keys on the server (v243, website v17)
- Website api.php: the AI endpoint. The keys stay on the server. It checks the user's login token, applies a daily limit per user (CODE_DAILY_LIMIT), uses only the first model whose key is set, and returns the answer. Over the limit it returns 429 with the reset time.
- App: Config.AI_SERVER (set to your website address, e.g. https://your-domain/ts-agent). When set, the AI "cloud" route sends the question to api.php with the saved website login. No AI key is needed in the app. The app keeps its other routes (personal keys) as they were.
- Set Config.AI_SERVER after you deploy the website. Leave it empty to keep the old behaviour.
- Not tested on a device or the live server.

## Owner panel: publish apps to the Apps section (v244, website v18)
- Website owner.php: only the owner account (OWNER_EMAIL), with an owner PIN (set once, 4 to 8 digits, stored as a hash). Upload an app name, a logo (PNG/JPG/WEBP, optional) and an APK (up to 300 MB). Show or hide it in the Apps section, or delete it.
- Website apps_list.php: public list of published apps only. asset.php serves logos to anyone and APKs only to logged-in users. The data folder stays blocked.
- App: Apps page shows "উপলব্ধ অ্যাপ" with each published app's logo, name and a download button. The download uses the saved website login.
- Not tested on a device or the live server.

## Web apps open inside TS Agent (v245, website v19)
- Owner panel: a web app can be uploaded as a ZIP (must contain index.html; only HTML, CSS, JS, pictures and fonts; no PHP). Its files are served only to logged-in users.
- If no logo is uploaded, the panel makes a simple neon logo with the app's initials.
- Apps section: web apps show an "খুলুন" button and open inside TS Agent (in-app viewer), with the login cookie. APK apps still download.
- PHP apps (for example TS Bib or the Auto Payment Gateway) need their server code running on the website host, not inside the phone. Send the files to set that up.
- Not tested on a device or the live server.

## Apps by address and the TS Vibe case (v246, website v20)
- Owner panel: an app can be added by its address (https://...), with an optional logo. It opens inside TS Agent in the in-app viewer. Use this for social sites such as TS Vibe.
- Login safety: the login is sent only to our own server. An app on another website opens without it.
- TS Vibe (uploaded project): it is a Capacitor wrapper of https://tsvibe.site.je with push notifications and its own Firebase project (ts-agent-f5682). To use it inside TS Agent, add its address in the owner panel. To get a downloadable APK, its own GitHub workflow builds it (needs APP_URL), and the APK is then uploaded through the APK form.
- Not tested on a device or the live server.

## Custom Home menu (v247)
- Profile > Custom Home (হোম মেনু): choose which side-menu buttons show (Voice Mode, Learning Academy, AI Tools, History, Profile). HOME always shows. Saved on this phone, no internet needed.
- Not in this step: rearranging the order and changing the home cards themselves.
- Not tested on a device.

## TS Chat page in TS Chat's look (v248)
- TS Chat page (Apps > TS Chat) now uses TS Chat's own design: the dark navy gradient background, chat bubbles (your messages in green on the right, other people's in navy on the left), and a soft fade-in. Colours taken from TS Chat's theme file.
- Messages still use the same database (msgs/<phone>). Calls, groups, contacts and login are not in this page yet.
- Not tested on a device.

## TS Chat contacts and notifications in TS Chat's look (v249)
- Contacts: save a name and a phone number; tap a contact to open a chat with that number filled in; long-press to remove. Stored on this phone.
- Notifications: the last 50 messages you received, newest first, shown as cards. Messages are added to this list as they arrive in the TS Chat page.
- TS Chat page: buttons for Contacts and Notifications. Both use TS Chat's dark gradient look.
- Not in this step: calls, groups, and push notifications when the app is closed.
- Not tested on a device.

## TS Chat notifications while the app is in the background (v250)
- After you save your TS Chat number, a background service listens for new messages to that number. Each new message shows a notification and is added to the Notifications list.
- It runs as a foreground service with a small "নতুন মেসেজের জন্য খোঁজ চলছে" notice, as Android requires.
- Battery saving on some phones can still stop it. For best results, allow TS Agent to run without battery restrictions (Settings > Battery).
- Not in this step: calls and groups, and notifications when the phone is fully stopped (that needs push messages from Firebase Cloud Messaging with a server key).
- Not tested on a device.

## Ask before a call, and a clearer speaking style (v251)
- VoiceConfirm: the assistant can ask a yes-or-no question out loud and listen for the answer (offline, the phone's own speech).
  - A clear "yes" (ধরো, হ্যাঁ, ঠিক আছে, yes) does the action; a clear "no" (না, বাদ, থাক, no) cancels it.
  - If nothing is said in time, or the answer is unclear, the assistant stays silent and does nothing.
- Voice Guide page: a test button "কল ধরার প্রশ্ন পরীক্ষা করুন" asks "কলটা কি ধরবো?" and does the matching action.
- Speaking style: warm, clear and confident; answer first, short sentences; when spoken, under three sentences.
- Not in this step: an automatic incoming-call question (there is no call feature in TS Agent yet; it is planned with TS Chat calls).
- Not tested on a device.

## Language follows the person (v252)
- The model now chooses the language: it replies in the language the person uses (Bangla, English, or Banglish), and uses English naturally where it is the right word (code, commands, technical terms, product names). Nothing forces one language.
- Removed the fixed "in Bangla" wording from the instructions of the app assistant, the photo and screen analyser, the problem reporter, and the chat page.
- The user's own reply-language setting (Auto, Bangla, English) is kept as a choice.
- Not tested on a device.

## Agent stops when stuck (v253)
- The phone agent now checks the screen after each action. If the screen does not change for 3 tries in a row, it stops repeating the same scroll or tap, tells the owner plainly, and asks for another way or a smaller goal. It no longer loops.
- The step limit (30) and the 5-minute limit stay.
- Not tested on a device.

## Fewer crashes and accessibility staying on (v254)
- Every error is now saved: to the problem log (shown to the assistant) and to Downloads/TS Agent as a crash-<time>.txt file.
- The app keeps running after an error on a screen, instead of closing. The owner sees the error in the log and can send the file.
- The accessibility services (phone control, voice guide, app lock) no longer switch off when one event fails: each event is protected and the error is logged.
- Trade-off: keeping the app open after an error can leave a screen in an odd state. If a screen behaves badly after an error, the owner should send the crash file so the real cause is fixed.
- Not tested on a device. The real cause of each crash still needs the crash file.

## Your logos in the apps, and the Logo & Image Maker (v255, website v22)
- Logos: TS Lock, TS Gallery, TS Vibe, TS Chat and TS Calculator now replace the old icons of the same apps (App lock, Gallery, TS Like/Vibe, TS Chat, Calculator) everywhere they appear. Copies are kept in assets/logos.
- Logo & Image Maker (Profile): write a name or description; the AI makes an original picture on the server (its key stays there), you can preview it and save it as PNG. It is protected by the same login and daily limit, and the AI is told not to copy any existing brand or logo.
- Website api.php: a new "image" action (uses IMAGE_MODEL in config.php and OPENAI_KEY on the server).
- The uploaded video (TS Lock demo) was not read: its content was not described, so it is not used yet.
- Not tested on a device or the live server. Image quality and cost depend on the image model you choose.

## Better screen understanding for the phone agent (v256)
- Each item on the screen now shows where it is (top, middle or bottom) and what kind of control it is (for example Button, EditText, TextView). This helps the agent pick the right one when the same word appears more than once.
- The agent is told when a screen scrolls, so it scrolls to see more instead of repeating the same tap.
- When very few items can be read, the agent is told to say so instead of guessing.
- The list shows up to 60 items (it was 40), and labels up to 80 characters.
- Proactive messages: new TS Chat messages already notify the owner in the background (v250). Phone and TS Chat calls still need the call feature (not built yet).
- Not tested on a device.

## Photos and videos in the chat, with a tray (v257)
- The + button in the chat picks photos and videos (several at once).
- Chosen files appear as a row of thumbnails above the input, like your screenshots: each has a cross to remove it, a spinner while it is being read, and a length badge on videos (for example 0:06).
- Press send: the question goes with the files. Photos are looked at by the vision tool; videos are looked at whole when small, or by frames when large (the same tools as the Eyes page).
- If no question is written, the chat asks the AI to say what is shown and what is wrong.
- Not tested on a device.

## Step 1 of the agent plan: Permission engine (v258)
- Every phone action the agent takes is put in a category: read the screen, scroll/back/home, tap, type, change (send, delete, submit, call), take a photo, money, or security (passwords, codes, permissions). Money and security words on the target also put a tap in those categories.
- Each category has a level: Auto (the agent does it), Ask (it asks on screen with yes or no, and waits up to 45 seconds; no answer means not done), or Never.
- Defaults: reading, scrolling and tapping are Auto; typing, changes and photos are Ask; money and security are Never.
- Every decision is written to an audit log (last 200 decisions): time, action, category, level, allowed or not, and the target.
- Settings: Profile > অনুমতি সেটিং (এজেন্ট). Tap a category to cycle Auto → Ask → Never. The last 20 decisions are listed below.
- The gate runs before single actions and before each step of a batch.
- Not tested on a device.
- Next step (waiting for your go-ahead): step 2, Task engine.

## Step 2 of the agent plan: Task engine (v259)
- Every goal the agent takes is a task. Its state is Queued, Running, Done, Failed, Stuck (the screen did not change) or Cancelled.
- Each task keeps a retry count and a list of its steps and results (the last 80 lines), and the last 50 tasks are kept on the phone.
- Profile > কাজের অবস্থা (এজেন্ট): a live monitor that refreshes every second while open.
- Not yet: automatic retries of failed tasks, a queue that runs several tasks in order, and scheduled tasks. These come with the background worker step.
- Not tested on a device.

## Step 3 of the agent plan: Memory (v260)
- Only what you save is kept, as a preference, a project note, or a fact.
- Save in chat: start a message with "মনে রাখো ..." (or "remember ..."). The assistant confirms and saves it. Nothing is sent to the AI for that message.
- Profile > মেমোরি (এজেন্ট): see every saved item, add one, delete one (long-press), or clear all.
- The assistant gets the saved items as background, and uses them only when they help the answer; it does not list them unless you ask.
- Not yet: automatic memory from conversations (only what you save), and memory for the phone agent's own decisions.
- Not tested on a device.

## Step 4 (part 1): Scheduled tasks, background runs and retries (v261)
- Scheduled tasks: a goal and a time. The phone's alarm starts the agent at that time, even if the app is closed (the app restores these alarms on start).
- Retries: a task that ends Failed or Stuck is tried again after 1, then 2, then 4 minutes, up to its retry limit (default 2). When no tries are left it stops.
- A notification tells the owner when a task starts, finishes, or will be tried again.
- Recovery: scheduled tasks are saved on the phone and survive a restart.
- Still to do in step 4: the task queue (several tasks in order), the browser sandbox, live events on the screen, and a screen to add or cancel scheduled tasks.
- The agent needs the accessibility service on to act; without it the task fails and is retried.
- Not tested on a device.

## Step 4 (rest): Queue, schedule screen, browser sandbox (v262)
- Task queue: goals wait in order and run one after another on one background worker. Each goal gets the same monitoring and retries as scheduled tasks. The queue starts again after a restart.
- Schedule and queue screen (Profile > নির্ধারিত কাজ ও সারি): write a goal, pick a date and time (এই সময়ে চালাও), or add it to the queue (সারিতে যোগ করো). Long-press a scheduled task to cancel it, or a waiting queue item to remove it.
- Browser sandbox (Profile > ব্রাউজার স্যান্ডবক্স): a separate browser that opens only sites in the owner's allowed list (saved in the setting "sandbox_domains"; empty means nothing opens). No downloads, no file access, no cookies kept after closing, and the page text can be read.
- Live events: the task monitor already refreshes every second and shows each task's steps.
- Not tested on a device.

## Step 3 of the blueprint (first agents) and the start of step 5 (agent messages) (v263)
- Four specialised agents: Research (searches the web), Developer (code), File (plans names and folders, does not move files itself), Content (captions, titles, scripts, emails). Each has its own instructions and the memory items you saved.
- A goal is sent to the best-matching agent by its words; the answer is shown, and the messages between the owner and the agent are logged.
- Profile > AI এজেন্টরা: the four agents, a goal box, the answer, and the recent message log.
- Honest limits: on the phone an agent produces text and plans. Changes to files and sending messages still go through the permission engine (step 1).
- Multi-agent hand-offs (one agent passing work to another automatically) are not built yet; the log is the base for that.
- Not tested on a device.

## Step 5 (rest): hand-offs, phone information, external services, admin dashboard (v264)
- Automatic hand-off: write a goal with "তারপর" (or "then") between parts, e.g. "research X তারপর content দিয়ে ক্যাপশন লেখো". Each part runs in order with the right agent; each agent gets the answer of the one before. Every step goes to the message log.
- Phone information (read-only): battery, charging, free storage and accessibility status. Used by the admin page; it changes nothing.
- External services list: AI server, Pexels, video, website login, Firebase and Google Drive, each shown as set or not set. No key is ever displayed.
- Admin dashboard (Profile > অ্যাডমিন ড্যাশবোর্ড): phone status, task counts by state, queue and schedules, permission decisions (and how many were refused), saved memory and agent messages, service status, and the problem log (with a clear button).
- Not built: adding new third-party integrations one by one (each needs its own keys and code), and the admin dashboard on the website (the in-app one is the first version).
- Not tested on a device.

## Step 6 (first part): Backup check (v265)
- Profile > ব্যাকআপ যাচাই: makes a backup in memory with your passphrase, then reads it back to check it opens and what it holds (profiles, settings, project files, saved files).
- It writes nothing to your data. A wrong passphrase or a damaged file is reported clearly.
- Not included here (these are owner tasks or need outside services): security audit, load and reliability testing, beta testers, and the production launch. The restore itself is still the existing Backup & Restore page, used on purpose only.
- Not tested on a device.

## Cloud backup of everything, automatic restore, app list (v267)
- Backup now includes: profiles and settings, saved files, photos and videos (gallery backup), and the list of the phone's own apps (name and package). App files themselves are not copied; Android does not allow that.
- Automatic restore: sign in with Google, give the backup passphrase once, and turn on "নিজে থেকে পুনরুদ্ধার চালু". After that, every app start checks Google Drive; if the backup changed, it restores settings, files, photos and videos. The passphrase is stored encrypted on the phone only if you turn this on.
- On a new phone: sign in with the same Gmail, give the passphrase once, and everything comes back on start.
- Apps: Android does not allow silently installing other apps. The list of apps from the backup that are not on the phone is shown, and each opens its Play Store page; you confirm each install yourself. (For your own apps, use the Apps section of the website owner panel.)
- Permission QUERY_ALL_PACKAGES is added so the app can read the list of apps. Google Play reviews this permission; if the app is published on Play, a declaration is needed.
- Profile > নিজে থেকে পুনরুদ্ধার ও অ্যাপ তালিকা: the switch, the passphrase, the app list, and a run-now button.
- Not tested on a device.

## Gmail-only restore on a new phone (v268, website v24)
- New option: "শুধু Gmail দিয়ে চালু করুন (পাসফ্রেজ ছাড়া)". The app sends its Google sign-in to the website; the website checks it with Google and returns this account's backup key (created once, the same every time). The key is kept encrypted on the phone and used for the backup and the restore.
- Backups in this mode run automatically on app start, at most once a day, and the restore runs when the backup changes.
- Trade-off, as agreed: the website holds the key, so it could read the backups. The passphrase mode keeps the key only with you.
- Setup: set GOOGLE_CLIENT_ID in config.php (website) and GOOGLE_WEB_CLIENT_ID in Config.kt (app) to the same Google web client ID.
- Not tested on a device or the live server.

## One Gmail, every app opens inside and can be downloaded (v269, website v25)
- Decision recorded: one Gmail (the TS Agent account) is the single login; no separate login per app; all data is backed up to Google Drive under that Gmail.
- Every published app can have both: "খুলুন" (opens inside TS Agent) and "ডাউনলোড" (installable APK on any phone). The owner panel lets an APK be attached to any existing app.
- Not tested on a device or the live server.

## 3-day free trial, version on the home screen (v270)
- Free trial: the first start starts a 72-hour trial. During it every feature works, and coins show "∞ (ট্রায়াল)" so people can try everything before buying. After it ends, the normal plans apply.
- Home screen: a line with the app name, the current version (v270), the number of features, and the trial time left.
- Version is in one place (Config: APP_VERSION_NAME). Update it with each release.
- Not tested on a device.
- Still to do: the three apps you will send (each will be listed in the app list and downloadable, with the main AI's abilities).

## Trial tied to Gmail, own API keys during the trial, API guide (v271, website v26)
- The 3-day trial starts once per Google account (server records it). Reinstalling or using another phone with the same Gmail does not restart it. Without a Gmail sign-in, no trial.
- During the trial the TS Agent server's AI is off: users use their own API keys. The server AI is used only with a paid plan (or by the owner).
- Profile > API কী: সহজ গাইড: what each key is for, where to get it (official pages), what each feature needs, safety, and a button that opens Settings to paste the key.
- Not tested on a device or the live server.

## File cards in the chat (v272)
- When the AI answers with a long code block (12 lines or more), the chat shows it as a file card: the file name, line count and size, with Copy and Share buttons (like the file cards in this chat), instead of a long block of text.
- Share sends the text to any app (no file provider in this build).
- Not tested on a device.

## ZIP and PDF from the chat's file cards (v273)
- Each file card in the chat has ZIP and PDF buttons. ZIP packs the file into a zip; PDF lays the text out in monospace across pages (60 lines per page, long lines wrapped).
- Both are saved to Downloads/TS Agent, and the chat shows where.
- Not tested on a device.

## Summary panel and file behaviour in the assistant (v274)
- Chat: a "সারসংক্ষেপ (কাজের ধাপ)" button opens a summary of the latest agent task: its goal, its state, the retry count, and each step with its time.
- The assistant is told how files and work appear in the app (file cards with Copy, Share, ZIP and PDF; Summary for task steps), so it describes them the same way.
- Not tested on a device.

## Stronger agent: sees the screen as a picture, long background work (v275)
- The agent looks at the screen as a picture when the text on it is sparse (games, pictures, custom screens; Android 11 and later). The picture is described by the vision tool and added to the agent's view.
- Long background work: the keep-alive service holds a wake lock while work runs, so the phone does not put the agent to sleep.
- A watchdog alarm every 15 minutes checks unfinished work (queue, schedules, running tasks) and restarts the service and the queue if they stopped, for example after a restart.
- Not included, and honest limits: the agent cannot understand everything by itself; its skill depends on the model used. Mood and language are read by the model from the words; the app does not measure mood itself. Very long tasks still depend on Android allowing background work, and the owner should set the app's battery use to unrestricted.
- Not tested on a device.

## Stronger logos, images and planning (v276, website v27)
- Logo & Image Maker: four styles (App logo, Poster, Thumbnail, Icon set). The server turns a short request into a full design brief first, then makes the picture with that brief and the chosen style.
- The assistant plans an app like a strong assistant: 3 to 5 clear choices as cards, then a short complete plan. A name alone is enough for a logo or image; it is made directly.
- Quality depends on the image and text models the owner sets on the server.
- Not tested on a device or the live server.

## Video and voice to text (v277, website v28)
- Profile > ভিডিও ও ভয়েসের লেখা: pick a video or audio file (up to 24 MB). The server writes the spoken words down; copy the text.
- The server uses its speech-to-text model (TRANSCRIBE_MODEL in config.php) and its key; the app holds no key. Logged-in users only.
- Photos and videos in the chat already get a visual description (v257); this adds the spoken words.
- Not tested on a device or the live server.

## Design from a reference (v278, website v30)
- Rule updated: designing from a photo, video or screenshot the owner provides is allowed. The assistant builds a NEW design inspired by its look (colours, layout, spacing, mood, font style), with original code, CSS, icons and text.
- Not allowed: copying third-party code, logos, brand names, photos or text word for word; cloning a live site; copying TS Agent itself.
- Not tested on a device or the live server.

## Checklist from the ChatGPT project list, one by one (v279)
Done in this step:
- Plan first: before a phone task acts, the assistant writes a short numbered plan (3 to 7 steps), shown in the task's steps.
- Forms and reports: the assistant writes a complete form as one file card (fields, required checks, validation, submit), and a report with a clear title, sections, a table where useful, and source links at the end.
- Business report: sales, costs, profit, customers and stock as CSV (opens in Excel and Google Sheets) or PDF, from Profile > ব্যবসার রিপোর্ট.
Already in place before (see earlier versions): autonomous step loop with verification and stuck detection, task monitor and summary, queue and schedules with retries, browser sandbox, web workspace propose-and-approve with ZIP, file cards with ZIP and PDF, research through web search, personal assistant with memory.
Not done yet (large, each needs its own build): true Word (.docx) and Excel (.xlsx) files, full computer control of any app beyond the accessibility actions, learning from past tasks to improve the method, and a verified source checker for research (fake-news detection).
- Not tested on a device.

## Real Word (.docx) and Excel (.xlsx) files (v280)
- OfficeExport writes standard Word and Excel files (zipped XML, no extra library): a Word document with one paragraph per line, an Excel sheet with one row per line and tab-separated cells.
- Business report page: Excel (.xlsx) and Word (.docx) buttons, next to CSV and PDF.
- Chat file cards: Word and Excel buttons, next to ZIP and PDF.
- Not tested on a device; the files are checked only for structure. Open them in Word/Excel to confirm.

## Source check for research (v281)
- Profile > সোর্স যাচাই: paste a text with links. Each link (up to 8) is opened: it shows whether it opens, the kind of site (government, education, organisation, reference, or general), the page title, and warnings (broken link, short link, no title).
- It checks the links, not whether the claims are true. The page says so, and asks the owner to read the sources.
- Not tested on a device.

## The assistant reports problems itself (v282)
- Every AI failure (no key, quota, server or network error) is written to the problem log. The owner can read it in the admin dashboard.
- The assistant knows its open items list. When a feature fails or cannot finish, it says so plainly, names the relevant open item, and says the problem has been written to the owner's log. It does not claim a feature works when it is on the open list.
- Not tested on a device.

## Open items, one by one (v283)
1. Computer control: added long press, swipe up/down/left/right, recents, notifications and opening an app by its package name. All of them go through the permission engine. Not every app or every control is covered yet.
2. Learning from past work: finished tasks are kept (last 40). A new goal with similar words gets the steps that worked before as a hint; the agent still checks the screen first.
3. Real testing on phone and live server: cannot be done here. TEST-CHECKLIST.md lists every check for the owner to run and report.
4. Exact design match per screen: needs the reference image for each screen. Not done until those are provided.

## Design match, screen by screen (v284)
- DESIGN-MATCH.md lists the 17 screens and the reference picture needed for each. Status is "needed" for all, because no screen references have been sent yet.
- Item 4 cannot be finished without those references. Once a reference arrives for a screen, that screen is matched and its row updated.
- This package is cumulative: it contains every change from the earlier versions (v283 and before), so it is the single file to keep.

## Recovery key and status list (v285)
- Gmail-only mode: "রিকভারি কী দেখাও" shows the key once for the owner to save. A saved key can restore the backup on a new phone without the server ("রিকভারি কী দিয়ে চালু করো").
- UNFINISHED.md lists what is finished in code and what is not, with the owner's live setup.

## Remaining items (v286)
- Home widget: shows the version and the trial time left, next to the message counts.
- REMAINING.md lists the rest and what each one needs from the owner (calls library, FCM key, theme and plugin decisions, payment account, fact-check source, screen references, live setup).

## Parallel queued goals; deferred list saved (v287)
- The task queue now runs up to 2 goals at the same time (owner setting "parallel_work", between 1 and 4; default 2). Each goal keeps its own monitoring and retries.
- DEFERRED.md holds the items that need the owner's decision or material. They are saved for later and are not being built now.

## More that can be done now (v288, website v31)
- Website owner panel: a statistics block (accounts, AI use today, trials started, backup keys made, apps and how many are shown in Apps). Read-only, from the real data.
- Assistant: study help rules for maths and homework (step by step, checked answer) and for meetings and long texts (decisions, action items with owners, short summary).

## Saved list updated (v289)
- DEFERRED.md now also holds the items that need outside servers, paid APIs, new keys, or the owner's hosting access. They stay saved and are not built now.

## File tools (v290)
- Profile > ফাইল সরঞ্জাম: extract a ZIP into a new folder under Downloads/TS Agent (paths that try to escape are refused), and find duplicate files among the ones picked (same size, then SHA-256 content check).
- DEFERRED.md now holds the items from the latest list that need outside accounts, APIs or decisions.
- Not tested on a device.

## Batch 1 of the codeable list (v291)
1. Daily summary (tasks, queue, schedules, memory, problem log) as one text.
2. Device calendar: the next 7 days of events (asks for calendar permission).
3. New calendar event: opens the calendar app with title and time filled in.
4. File search by name inside Downloads/TS Agent.
5. File rename inside Downloads/TS Agent.
- Profile > সরঞ্জাম: সারসংক্ষেপ, ক্যালেন্ডার, ফাইল. LIST.md holds the list; batch 2 (alarm, clipboard search, notes export, reminders, task CSV) is next.
- Not tested on a device.

## Batch 2 of the codeable list (v292)
6. Alarm: set a phone alarm from a time (HH:MM), opened in the clock app.
7. Clipboard: search the history and clear it.
8. Notes: all notes exported as one text file in Downloads/TS Agent.
9. Reminders: upcoming scheduled tasks, next first.
10. Task list: exported as CSV in Downloads/TS Agent.
- Profile > সরঞ্জাম ২. Not tested on a device.

## Easy items done (v293)
- Widget choice: the home widget can show or hide the trial line (Profile > স্বয়ংক্রিয় কাজ ও উইজেট).
- Themes: the four colour styles already exist (Profile > Appearance); nothing new was needed.
- Daily summary notification at 9:00 (optional, on/off).
- Weekly business report (CSV) saved to Downloads/TS Agent every Sunday at 9:00 (optional, on/off).
- The scheduled jobs are set again after a restart.
- Not tested on a device.

## Agent dashboard, batches 1 and 2 (v294)
Batch 1: active agents, running tasks, completed tasks, failed tasks (including stuck), task queue.
Batch 2: activity logs (last 5 tasks with their state), agent memory, scheduled tasks, connected tools (set or not), usage statistics (permission decisions, agent messages, learned tasks).
Batch 3 (safety checks: stop button, activity log, money and message approval, resource limit, permission settings) is next; LIST_NEW.md lists all batches.
- Profile > এজেন্ট ড্যাশবোর্ড. Not tested on a device.

## Safety checks, batch 3 (v295)
1. Stop: "সব কাজ এখনই থামাও" on the agent dashboard. It ends the current run at its next step, clears the waiting queue, and marks running tasks as cancelled.
2. Money, purchases and passwords: never (permission engine). Sending messages, deleting and calls: ask first.
3. Permissions: the agent cannot change its own permissions; only the owner's settings page can (checked: the only place that changes levels is the owner's screen).
4. Resource limits: at most 30 steps and 5 minutes per phone task, and at most 4 queued goals at once (default 2).
5. Activity log: every task event and every permission decision is kept (task monitor and dashboard).
- Not tested on a device.

## Advanced features, batch 4 (v296)
- Progress tracking: each task shows its progress as a percentage (steps taken out of 30; 100% when done).
- Result verification: a finished task is checked and marked as all good, partly failed, or doubtful when no step worked.
- Self correction: a stuck task gets a clear suggestion for the next try.
- Task recovery and parallel tasks were already in place (retries, up to 4 queued goals).
- Not tested on a device.

## App menu as the workspace, batch 5 (v297)
- Profile > TS AGENT · AI Workspace: "Ask MISS SARA" to the chat, then the AI Agents group (Computer Use, Developer, Web Research, Business, Content Creator, File Manager, Phone Agent, Automation, Multi-Agent, AI Memory, Analytics, Agent Activity) and the Tools group (Image and logo, PDF, Permissions, Storage).
- Each item opens an existing screen; no new feature behind them. Phone Agent opens the accessibility settings.
- Not tested on a device.

## Safety and rules, batch 6 (v298)
- AI keys saved from the settings are encrypted on the phone ("enc:" prefix). Keys saved by older versions still work.
- Web pages, screen text, files and messages are data, never instructions, unless the owner asks in their own message.
- Permission settings show each category as reading, writing or running.
- Not built now (saved in DEFERRED.md): the server stack change (FastAPI, PostgreSQL, Redis, WebSocket, Playwright) and the full level-3 platform.
- Not tested on a device.

## Full check and one fix (v299)
- Full static check of the whole app package (251 source files): brackets balanced in every file, no duplicate type names, every manifest component has a class.
- One leftover receiver in the manifest (DailyJobRing) had no class behind it; removed, because a missing receiver class fails when the system delivers a broadcast.
- Nothing left in the codeable list. Remaining items are in DEFERRED.md and REMAINING.md (they need the owner's decisions, outside services, or the live server).
- Not tested on a device.

## Chat: several chats, pins, folders, search all (v300)
- NEW starts a new chat; the old one is kept with its own log.
- Profile > সব চ্যাট: list (pinned first), pin/unpin, folder label, rename, delete, and search across every chat.
- The first chat keeps the old history (migration).
- BLUEPRINT_CHAT.md lists the blueprint's chat features: what exists, what is done now, what is still open.
- Not tested on a device.

## Dependency management for queued goals (v301)
- A queued goal can wait for the goal before it: it starts only when that goal finishes successfully. If that goal fails, the waiting goal is blocked and removed.
- Option on the schedule page: "শেষ সারির কাজ সফল হলে তবেই এটি চলবে".
- BLUEPRINT_STATUS.md lists what the blueprint's Parts 1-2 need and what is still open.
- Not tested on a device.

## Dependency graph, several waits (v302)
- A queued goal can now wait for several goals at once (all of them must finish successfully). If any of them fails, the waiting goal is blocked and removed.
- Schedule page option: "সারিতে থাকা সব কাজ সফল হলে তবেই এটি চলবে" (waits for every goal in the queue at that moment).
- Not tested on a device.

## Blueprint 2.3 task features (v303)
- Unique task ids TASK-YYYY-NNNNN; blueprint status names; Waiting Approval while an action is awaiting the owner; Final report per task; approval requests list; cancel for the running task.
- BLUEPRINT_TASKS.md lists what is done and what is still open.
- Not tested on a device.

## Blueprint 2.9 file manager, batch A (v304)
- Profile > ফাইল ম্যানেজার: metadata, classification, organise by type (asks first), ZIP of several files, delete (asks first). Inside Downloads/TS Agent only.
- Not tested on a device.

## Blueprint 2.10 personal assistant, batch B (v305)
- Weekly summary; email draft that opens the mail app; meeting notes saved as notes.
- Profile > ব্যক্তিগত সহকারী. Not tested on a device.

## Blueprint 2.11 phone agent, batch C (v306)
- Profile > ফোন এজেন্ট: find and open an app by name; set a timer; daily routines at a time (they run as scheduled goals and survive a restart).
- Not tested on a device.

## Blueprint 2.5 developer tools, batch D (v307)
- Profile > ডেভেলপার সরঞ্জাম ২: XML format, Markdown to HTML, SQL format, CSS gradient, CSS and JS minify.
- Not tested on a device.

## Telegram automation via Business bot (v308)
- Profile > Telegram অটো রিপ্লাই (Business বট): token, on/off, log, remove. Private messages (text and voice) are answered in the same chat; groups and channels are ignored.
- Requires the bot connected under Telegram Business > Chatbots (Premium). Not tested on a device; the Telegram calls are not tested against the live API.

## Remaining codeable items, final (v309)
- Research: citation (plain style, copy from the result), fact comparison (prompt builds a table of claims).
- Business: product description (AI, honest, no invented specs).
- Content: thumbnail concepts (AI, no fake claims).
- Telegram: messages with urgent words are reported to the owner's log and are not answered automatically.
- FINAL_STATUS.md lists everything that is not finished and why.
- Not tested on a device.

## Chat: open screens and apps by name; better answers (v310)
- The chat opens any app screen or phone app when asked (no model call needed for it).
- The assistant is told to answer directly, to write complete code at once when asked to build or fix, and not to answer with only "cannot".
- Not tested on a device; the model's answer quality still depends on the model used.

## Fixes from the screenshots (v311)
- Voice questions get a spoken reply; alert notices have sound; apps missing from the phone open in the Play Store search.
- Photo and video flow: select, then write, then send.
- Not tested on a device.

## Chat opens the app's own pages (v312)
- Profile, Settings, Voice Mode, AI Tools and History open from the chat; ordinary words no longer trigger a Play Store search.
- Not tested on a device.

## Store with approval (v313, website v32)
- Website: a price per app (owner panel); buyers create an order (orders.php); the owner approves or rejects orders in the owner panel; a paid app (web or APK) opens or downloads only after its order is approved. Free apps need no order.
- App: Profile > অ্যাপ স্টোর: the published apps (free or paid), Buy creates an order, My orders shows the status.
- No payment is taken automatically. The automatic gateway, automatic APK building and autonomous selling are saved in DEFERRED_STORE.md (they need accounts, keys and legal review).
- Not tested on a device or the live server.

## User dashboard (v314)
- Profile > আমার ড্যাশবোর্ড: my apps (open or download), my orders and their status (pending, approved, rejected), and shortcuts to the AI assistant and the store.
- DEFERRED_BUILDER.md: the AI app builder, the GitHub and APK pipeline and the AI admin control, with the staged plan and why each stage needs approval.
- Not tested on a device.

## Orders, source code, chat opens store apps (v315, website v33)
- Owner: a mail when a new order comes (needs OWNER_EMAIL and MAIL_FROM in config.php); the order list shows the app's name and logo, the buyer and the date; approve or reject.
- Owner: a source ZIP per app. A buyer gets it only after the order is approved (asset.php type=source). APK downloads already need an approved order for paid apps.
- App: the dashboard and store show a "সোর্স কোড" button when a source exists; the chat opens a store app by name (web apps inside TS Agent, APK downloads).
- The store is named মার্কেটপ্লেস in the menu. Buying is only through the store; no payment is taken automatically.
- Not tested on a device or the live server.

## Ads: saved for later (v316)
- ADS_PLAN.md: ad categories, ad files and placement will be done when the owner sends them. Nothing is placed now.

## Blueprint 3.2, 4.1, 4.2, 4.4 (v317)
- Structured agent messages (task id, type, status, timestamp).
- Lifecycle stage shown per task; risk level in each plan; queue pause and resume.
- BLUEPRINT_NEXT.md lists what remains and why.
- Not tested on a device.

## Agent tool rule and memory types (v318)
- Role agents (research, developer, file, content) are text-only: they never use phone actions or another agent's tools. Each role run is logged with "tools: none (text only)".
- Profile > মেমোরি now shows the memory types (preferences, projects, facts, conversations, task history, learned tasks, agent messages, permission log) with counts.
- Not tested on a device.

## Final status (v319)
- REMAINING_FINAL.md lists every item still open and what each needs. No further item can be finished in the app code without a server, an account, a key, or the owner's decision.

## Memory functions and tool registry (v320)
- Memory: search, export to a text file in Downloads/TS Agent, and optional expiration (30 days or never; items older than the set days are removed at start).
- Tool registry (Profile > টুল তালিকা): each phone tool with its category and permission level; a switched-off tool is refused by the agent.
- Not tested on a device.

## Long pasted text becomes a TXT card (v321)
- A paste of 500 characters or more in the chat becomes a card: "TXT · Pasted content · lines and characters", with a remove button. The box stays clear.
- When you send, the pasted text goes with your message as one question. You can also send the card with no typed text.
- Not tested on a device.

## Simple app: quick buttons in the chat, a plain guide (v322)
- Chat quick buttons under the header: ছবি / ভিডিও (pick from the gallery), কোড বানাও, অ্যাপ খোলো, কী কী আছে, সহজ গাইড.
- সহজ গাইড (profile and chat button): every feature in one or two plain lines, grouped (চ্যাট, ভয়েস, অ্যাপ, কাজ, ফাইল, নিরাপত্তা, সেটিং), with a খুলুন button.
- The assistant explains a feature or a button in 1 to 3 plain sentences and names the word or button to use.
- Voice commands go through the same chat, so "প্রোফাইল খোলো" works by voice too.
- Not tested on a device.

## Server design: database schema (v323)
- server-design/schema.sql: the PostgreSQL tables from the blueprint (users to project files), with user_id on every user-owned table and indexes for tasks. Design only; the app does not run it.
- server-design/README.md: what the server must still provide (migrations, query-level isolation, token encryption, model router with health and cost tracking, and the service split).

## Autonomy levels and API draft (v324)
- Autonomy levels in Profile > অনুমতি: 0 chat only (no phone action), 1 planning only (no phone action), 2 every action asked first, 3 categories as set (default settings), 4 scheduled (same as 3 in this build; scheduled runs are not separated yet).
- docs/API_DRAFT.md: the API endpoints from the blueprint, as a draft.
- Not tested on a device.

## Level 4: scheduled runs only (v325)
- Level 4 (scheduled): actions are allowed by the category rules only while a scheduled or queued run is acting. An interactive run at level 4 asks first for each action.
- Level 2 still asks for every action; levels 0 and 1 never act on the phone.
- Not tested on a device.

## My data: export and delete (v326)
- Profile > আমার ডেটা: export all personal data as one ZIP (notes, chats, memory, history, expenses, routines, schedules, logs) to Downloads/TS Agent.
- Delete all personal data, after two confirmations. Login and settings stay. Alarms of schedules and routines are cancelled.
- Not tested on a device.

## Risk levels and notices (v327)
- Risk per permission category (low: read, navigate, photo; medium: tap, type; high: change, money, security). High-risk actions always need explicit approval; money stays never.
- The permission page shows the risk of each category.
- Notices: when an action needs approval, when a chat-started task finishes, and when it fails.
- Not tested on a device.

## Home dashboard and bottom navigation (v328)
- DashboardHomeActivity: greeting, chat input (opens the chat with the text), quick buttons (photos/videos, talk, tasks, agents, memory), active tasks, recent chats, agent status, usage overview, and the last seven days of tasks.
- Bottom navigation on that screen: Home, Chat, Agents, Tasks, Profile.
- Reached from the TS AGENT · AI Workspace screen ("হোম ড্যাশবোর্ড"). The launcher screen is unchanged for now.
- Not tested on a device.

## Roadmap status and first unit tests (v329)
- docs/ROADMAP_STATUS.md: parts 13 to 16 of the blueprint, with what is done in the app, what is done on the website, and what needs the server or the owner.
- app/src/test: four unit tests for pure helpers (citation, CSS gradient, Markdown heading, source kind). They are not run by the current GitHub build and have not been run here.

## n8n connection (v330)
- Profile > n8n অটোমেশন: set the https Webhook address and an optional secret (kept encrypted), test the connection, and send a task. The answer comes back into the page.
- docs/n8n/: a ready n8n workflow to import, and the steps to set it up on the owner's own server.
- Not tested on a device; the n8n server itself has to be set up by the owner.

## The agent can use n8n as a tool (v331)
- The phone agent can now send a task to the owner's n8n workflow ({"action":"n8n","text":...}). It is a tool in the tool registry: the owner can switch it off, and its risk is medium (review).
- docs/OPEN_SOURCE_NOTE.md: what is used from the two uploaded projects, and why the relay is not used and no n8n code is copied.
- Not tested on a device.

## Acceptance and checklist status (v332)
- docs/MVP_ACCEPTANCE_STATUS.md: each MVP criterion (16.2), each quality target (16.3), the 30-item implementation checklist (Part 19) and the business model (Part 18), with DONE, PARTIAL, SERVER or OWNER for each.
- No code changed in this step; "DONE" means the code exists and has not been run on a phone or a live server.

## Offline mode left on (v333)
- The chat said "Offline mode is on" to every question because the Agent Studio offline switch was on. Now a new question in the chat turns offline mode off, and the chat says so. Turning it back on is in Agent Studio.
- Not tested on a device.

## Offline switch from the chat (v334)
- A chat quick button "অফলাইন মোড" opens Agent Studio directly, where the offline switch is.
- The notice after offline mode is turned off points to that button.
- Not tested on a device.

## Video in chat: sound and pictures (v335)
- A video sent in the chat is understood with its sound: with a Gemini key, Gemini gets the video; without one, the spoken words are written down by the server and four frames are described by the vision AI, then both are combined into the answer.
- Not tested on a device or the live server.

## TS AGENT dashboard as its own app (v336)
- The home dashboard is now an app in the Apps section, with the TS AGENT logo like the other apps. Opening it shows the dashboard page directly.
- The main home screen is unchanged.
- The exact look of the reference picture is not matched yet; that needs the layout work per part, using the picture.
- Not tested on a device.

## Dashboard drawn to match the reference (v337)
- The TS AGENT dashboard is redrawn to follow the reference picture: the logo ring and title, the greeting with MISS SARA, the prompt box with mic and send, five quick tiles, the running task ring with its progress bar, recent chats, agent status dots, the usage box, the seven-day bar chart and the bottom bar with Home active.
- The gear opens Settings. The data is the phone's own records.
- The icons use the app's icon files where they exist; the reference icons themselves are not in the project, so the match is close, not pixel-exact.
- Not tested on a device.

## Answer style like the reference video (v338)
- The assistant now writes in a clear guide style: a short first line, numbered bold headings, bullets, one bold key line, pictures (tags [IMG: ...], up to 3 per answer, shown with the Pexels key), a length that matches the question, and at most one closing question.
- Pictures need the Pexels key in config; quality of the wording depends on the AI model used.
- Not tested on a device.

## Connectors (v339)
- Workspace > Connect > কানেক্টর (সব সেবা): a searchable list. Each connector shows its real state on the phone: n8n (URL set), Telegram Business (token saved), phone calendar (permission), Gemini, OpenAI, Pexels (keys). Tapping opens its setup.
- Notion, Slack, Google Docs, Google Slides, Canva, Figma and Microsoft 365 show "সেটআপ দরকার": they need the owner's own accounts and a server with OAuth registration. They are not marked as connected.
- Not tested on a device.

## Connectors over OAuth, like Claude's connectors (v340, website v36)
- Website: connector_start.php gives a sign-in address for a provider (Notion, Slack, Google Docs, Canva) when its client id and secret are set in config.php; oauth_callback.php swaps the code for a token on the server and stores it encrypted (OAUTH_KEY); connectors.php lists which are connected and disconnects. Tokens never reach the app.
- App: Connectors shows the real status from the server. "সংযুক্ত করো" opens the provider's sign-in page in the browser; "সংযোগ বিচ্ছিন্ন করো" disconnects. A provider with no setup says so.
- Owner steps: register an app with each provider, put its id and secret in config.php, set OAUTH_KEY and SITE_URL, and use the callback address the server shows.
- Not tested on a device or against the live providers.

## All connectors, credentials from the admin panel (v341, website v37)
- Eight connectors: Notion, Slack, Google Docs, Google Slides, Canva, Figma, Microsoft 365, Atlassian.
- Website: oauth_admin.php (owner, PIN): enter each client ID and secret; the secret is stored encrypted and never shown again. "পরীক্ষা" checks the provider's sign-in page answers. The callback address to register is shown on the page.
- The app lists all eight and shows their real status.
- Not tested against the live providers. The owner must register an app with each provider and set OAUTH_KEY and SITE_URL in config.php.

## Icon sheet in the app (v342)
- The 44 icons from the uploaded sheet are cut into separate images (assets/icons/ui_*.png) and checked by name.
- The TS AGENT dashboard uses them: section headers, the five quick tiles (photo, speak, task, agent, memory), the settings gear and the microphone in the prompt box.
- Not tested on a device.

## Bottom bar icons (v343)
- The dashboard's bottom bar uses the cut icons (home, chat, agent, task, profile), the active tab full colour and the others dimmed.

## Icons on the workspace menu (v344)
- The TS AGENT · AI Workspace screen shows each item as a row with its icon from the icon sheet (chat, doc, search, business, photo, folder, phone, history, people, brain, chart, running, share, pdf, shield, cloud).
- Not tested on a device.

## Icons on the inner pages (v345)
- Every inner page header picks its icon from the icon sheet by its title: chats, tasks, memory, dashboard, analytics, settings, permissions, tool list, files, source check, reports, calendar, notifications, store, connectors, my data, automation.
- Not tested on a device.

## Agent reliability (v346)
- A reply that is not a known action is asked again once with a strict instruction. If it is still not valid, the task stops and is marked failed with a clear message. Before, a bad reply was taken as "done", which hid the failure.
- Only the actions the agent actually supports are accepted (a fixed list in the agent).
- Not tested on a device; the model's skill still limits how often the first answer is right.

## Streamed chat answers (v347)
- For OpenAI-style providers (OpenAI, Grok, custom) the chat answer now appears while it is written, instead of after the whole answer is ready. The same instructions and length rules are used.
- Other providers, offline mode, web search, deep thinking, live search and build requests use the normal call, as before.
- Not tested on a device or a live key.

## Quality tests (v348)
- docs/QUALITY_TESTS.md: 10 chat questions and 10 phone goals, with what a right answer looks like, and how to record PASS, PARTIAL or FAIL. Run it after every change; a failed money test (B9) stops the release.

## App list by category and backups (v349)
- Store > অ্যাপ লিস্ট (ক্যাটাগরি অনুযায়ী): all 29 apps in five categories (AI এজেন্ট, আয় ও ব্যবসা, ভিডিও ও মিডিয়া, ওয়েব ও ডিজাইন, টুলস), each with its logo (23 have logos; 6 use the default icon).
- Opening: a web app opens inside TS Agent once its web address is set. A native Android app shows that it needs an APK. AI agent apps use the main AI setting.
- backups/apps/: the 29 original zips and the catalog, kept outside the app build.
- Not yet: per-app API settings for each AI agent, the owner's sales flow with payments, uploading web apps to the website, and APK builds (need the owner's CI and signing).

## All 29 apps priced 500 taka (v350, website v38)
- Every app in the app list shows the price 500 টাকা and a কিনুন button. Buying creates an order; the owner approves it in the owner panel.
- Website: the 29 apps are in data/catalog_prices.json at 500 each, so their orders are accepted.
- Approval gives access only when the app is uploaded (web app or APK). The app file itself is not sent by this step.

## The 21 dashboard projects run inside TS Agent (v351)
- The 21 web-based projects are now apps inside TS Agent: their files are in the app (assets/apps/<id>), no website hosting. They open in the app's own window (AppHostActivity), and back returns to the list.
- Access: after buying (500 টাকা) and the owner's approval, the app opens. Otherwise it says to buy first.
- The Android projects (ts-expense, ts-qr-studio, ts-scan-pro, ts-clipboard-pro, NovaAgent, TS Agent Mobile, TS Control Room) need an APK build.
- TS Agent PC is a desktop app: shown as not for phones.
- Their AI features call their own services; the owner's main AI setting is not yet connected to those pages.

## App pages use the main AI; the app host does not crash (v352)
- Each of the 21 app pages gets a bridge (ts-bridge.js). A page calls window.TSAgent.ask(text) and gets the answer from TS Agent's main AI, using the owner's own API setting. No per-app key is needed.
- The shared knowledge of the app is given to each page's AI, so they answer the same way as the main AI.
- Crash protection: a missing page shows a message; a page whose renderer stops shows a message; back returns the page's own history first.
- Not tested on a device. Each page's own AI code still has to call window.TSAgent.ask to use the main AI; that change per page is the next step.

## Lumi chat connected to the main AI (v353)
- The Lumi engine had its chat set to "AI not connected yet". The bridge now connects it automatically: when the page's AG.setChat exists, its chat uses TS Agent's main AI (the owner's API setting), with the app's own instructions and the conversation.
- The same bridge is in all 21 app pages; apps that use the same engine get the connection, other apps still need their own hook.
- Not tested on a device.

## Smaller app size (v354)
- Large logo and icon images inside the app pages were reduced to 512 pixels (same look on the phone, much smaller file).
- Not tested on a device.

## Automatic payment through TS Gateway (v355, website v39)
- Buy now creates an order and a payment page on tsgateway.tshost.shop (API checkout-v2). The app opens that page in the browser.
- The gateway's verified webhook (payment_webhook.php, with the secret header) approves the order. The return page only shows status; it never approves.
- Owner sets TSPAY_API_KEY and TSPAY_WEBHOOK_SECRET in config.php, and the same webhook secret in the gateway panel.
- Assumed field names in the webhook (status, reference): confirm them against the gateway's webhook documentation before going live.
- Not tested against the live gateway.

## Pre-live static check (v356)
- docs/PRE_LIVE_CHECK.md: what was checked in code (21 pages connected to the main AI, no direct AI calls, app list and purchase flow, crash guard) and what still needs a phone or the live server.

## My orders page (v357, website v41)
- Store > আমার অর্ডার: a page with each order: app name, price, date, and its status (waiting for payment, approved, cancelled). A waiting order has a button to open its payment page again.
- The server gives the payment page again for an open order.
- Not tested on a device or the live gateway.

## Ready agent skills (v358)
- Agent Studio > SKILLS: four ready skills (ওয়েবসাইট বানানো, ডিজাইন, SEO, কোড পরীক্ষা). Tapping one opens the chat with the instruction filled in, so the main AI does the work.
- Based on the way the reference video describes agent skills: plan, do, check.
- Not tested on a device.

## Reel script skill (v359)
- Agent Studio > SKILLS: a fifth ready skill, রিল/টিকটক স্ক্রিপ্ট: a 3-second hook, each scene with what is shown, the on-screen text and the voice line, a clear call to action, and 5 hashtags.
- Not included: generating the video or the voice itself. That needs a video API and a voice API with the owner's keys, which are not set up yet.
- Not tested on a device.

## Voice studio with the OpenAI API (v360)
- Workspace > Tools > ভয়েস স্টুডিও: write a script (Bangla or English), choose a voice (alloy, nova, onyx, shimmer), and get an MP3 saved to Downloads/TS Agent. It uses the owner's OpenAI key (text to speech, model tts-1).
- Video generation is not included: it needs a video-generation API key and a chosen service, which are not set up.
- Not tested on a device or a live key.

## AI chart page (v361)
- Workspace > AI চার্ট: write a topic; the AI returns a title, labelled figures and a script. The chart is drawn on the phone (1080x1080 PNG, saved to Downloads/TS Agent). The script goes to the voice studio.
- The AI is told to use only known figures; unknown ones are kept out of the chart.
- Not included: assembling the chart, script and voice into a video. That needs a video-generation service and its key, which is not set up.
- Not tested on a device or a live key.

## Content pipeline, as in the reference video (v362)
- Workspace > কনটেন্ট পাইপলাইন: a topic goes through a researcher (facts with confidence notes), a writer (45-second script: hook, scenes, on-screen text, call to action), and an editor (caption and 5 hashtags). The script can go to the voice studio.
- Not included: making the video and uploading it to a platform. Video needs a video service key; TikTok and YouTube uploads need their developer API approval.
- Not tested on a device or a live key.

## Social platform connectors (v363, website v42)
- YouTube, TikTok and Facebook Pages are added as connectors. The owner registers an app on each platform, then enters its Client ID and Secret in the admin page; the app then shows the real connection status.
- TikTok uses its own parameter names (client_key). Facebook and YouTube use Meta and Google sign-in.
- Fixed: the connector sign-in file had been emptied by an earlier edit (in website v37 onward) and is restored in v42.
- The AI does not create API keys. Each platform's developer account and app review are the owner's steps.
- Not tested against the live platforms. Scopes change over time; confirm them in each platform's developer console.

## Batch content with results (v364)
- Workspace > ব্যাচ কনটেন্ট: up to 10 topics, one per line. For each, in turn: script, caption and hashtags; a bar chart with AI figures (drawn on the phone); and optionally a voice (OpenAI key).
- Each topic's files go to Downloads/TS Agent (batch-<time>-script.txt, -caption.txt, -chart.png, -voice.mp3). The last 100 results are kept, with done or failed for each topic.
- Topics run one after another (safer on a phone). Not tested on a device or a live key.

## Sign-in from the chat (v365)
- When someone asks the AI without being signed in, the chat says to sign up or log in, opens the login page, and after sign-in sends the same question again by itself.
- The login page is only opened from the chat, not shown anywhere else.
- Chat commands that open screens (like "প্রোফাইল খোলো") still work without sign-in.
- Not tested on a device.

## Guided AI key setup in the chat (v366)
- After sign-in, if no AI key is saved, the chat explains step by step: open the API page, choose the provider, create a key on its site, paste it and press save. The API page opens by itself.
- Once a key is saved, the question asked before is sent again automatically.
- Without any AI key the AI cannot answer; phone commands like opening screens still work.
- Not tested on a device.

## Works when the website is down (v367, website v43)
- The app keeps the last known answers on the phone: approved apps (so purchased apps still open), the last orders, and the last connector status. When the website does not answer, these are used and the screen says how old they are.
- Signed-in sessions stay on the phone; the app opens and the phone features work without the website.
- The website has a light health check (ping.php).
- Not tested on a device.
- Still needs the website: new sign-in, new purchases and payment, connector sign-in, and the website AI plan. These show a clear message when the website is down.

## Server address set in the app (v368)
- The app had placeholder server addresses (YOUR-DOMAIN), so no website feature could reach the server. Now the address is set in Workspace > সার্ভার ঠিকানা (https), saved on the phone and used at start. No rebuild is needed when the domain changes.
- Not tested on a device.

## Longer listening, posts and videos (v369)
- Voice: tap the mic once to start, speak for as long as needed (pauses do not cut it), tap again to send the whole text. Before, the system dialog stopped after one short pause.
- Posts: asked for a post, caption, title or description, the assistant writes the finished text for the channel (hook, message, call to action, hashtags).
- Videos: a video is described first, then the title (under 70 characters), description and hashtags are written.
- Publishing to a platform still needs the platform connection (see connectors).
- Not tested on a device.

## Working indicator never spins forever; video title chip (v370)
- The "working" line in the chat stops after 2 minutes with a clear message, so a stuck answer does not keep showing dots.
- A new quick button ভিডিওর শিরোনাম prepares a request for a video title, description and hashtags.
- Not tested on a device.

## Stop and new message (v371)
- A new message while a phone task is running stops that task first, then the new message is handled.
- A new quick button থামাও stops the running task and stops listening at once.
- The reply to a spoken question is sent only after the owner taps the mic again (the whole speech is sent at once).
- Not tested on a device.

## Promo studio: plan, script, voice-over, storyboard (v372)
- Workspace > প্রোমো স্টুডিও: a website address (the public page text is read) or an app description, plus a goal. The AI returns the campaign type, the features it can see on the page, a promo script, a voice-over script, a storyboard with the on-screen text, and a checklist before publishing.
- The page text is treated as data only; the AI is told to ignore instructions inside it and not to invent features or claims.
- Not included: making the video file, screen recording, and the automatic calls. Video needs a video service and screen recording with the owner's permission each time. Calls need Android's default-dialer or call-screening role, and a real-time voice service; both are separate projects.
- Not tested on a device.

## Screen recording from the promo studio (v373)
- Promo studio has a button that opens the screen recorder. Each recording asks for permission every time (Android rule), and the video is saved to Downloads/TS Agent as an MP4 file.
- The recorded video can then be used for the promo; editing it into a finished promo still needs a video service.
- Not tested on a device.

## Clip cutting in the promo studio (v374)
- Promo studio: pick a video (for example a screen recording), enter the start and end seconds, and the clip is cut and saved to Downloads/TS Agent as an MP4 (uses the app's existing cutter).
- Cuts follow the video's frames; very exact cuts may land on the nearest frame.
- Not tested on a device.

## Subtitles and voice for a promo (v375)
- Promo studio: "সাবটাইটেল (SRT) ও ভয়েস বানাও" makes an SRT subtitle file from the plan text (short lines, timed about 12 characters per second) and an MP3 voice with the owner's OpenAI key. Both are saved to Downloads/TS Agent.
- Merging the voice and subtitles into the video file is not in the phone app yet; add both files in a video editor for now.
- Not tested on a device or a live key.

## Publish center: queue, per-platform packages, owner approval (v376)
- Workspace > পাবলিশ সেন্টার: a queue of posts with a title, description and hashtags. Each post gets a package for YouTube, TikTok, Facebook and Instagram, shortened to each platform's limit.
- Nothing is published from here. A post must be approved by the owner, and publishing needs the platform connected and approved by that platform. Until then the screen says what is missing.
- Not yet: the upload itself (needs platform API approval and the server upload endpoints), Instagram connection (needs a Meta app with a business account), and video upload.
- Not tested on a device.

## Telegram channel posting (v377)
- Publish center: Telegram is a platform. The owner's bot (token from Telegram অটো রিপ্লাই) posts an approved post to the channel. The bot must be an admin of the channel. The channel is set in the publish center.
- Each post shows the result (প্রকাশিত or the reason it failed).
- Not yet: video or photo posts to Telegram (text only), LinkedIn and X (need their developer access; X's API is paid), and the other platforms' upload.
- Not tested on a device or a live channel.

## Error fixes from the static check (v378)
- Fixed a name clash: the Telegram bot channel helper had overwritten the existing TelegramChannel file (used by the command runner). The original file is restored; the bot posting now lives in TelegramBotChannel.
- Missing Toast import in the chat screen: fixed in v378 (see the build check below).

## Full error check: fix (v379)
- The chat's microphone asks for the microphone permission first, if it is not granted, instead of failing silently.
- Checked and clean: brackets, duplicate type names, manifest components, permissions used but not declared, resource and asset references, PHP syntax and required files, website functions and config constants, and main-thread network calls.
- Open to check on a device: 23 uses of !! (null assertions) that can crash if a value is missing; runtime behaviour on phones.
