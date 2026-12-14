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
