# v380: build and repo fixes (from the v379 build log)

## Build error fixed
- Error: checkDebugAarMetadata failed. Libraries use AndroidX (play-services-auth, ML Kit,
  Firebase, Media3) but android.useAndroidX was not set.
- Fix: gradle.properties now sets android.useAndroidX=true and android.enableJetifier=true.

## Repo cleanup
- Removed app/src/build.gradle.kts.tmp.txt (stray file in the source folder).
- Moved the old duplicate project TS-Agent-Merged to backups/old-versions/ (it was not built;
  its Agent.kt and AgentService.kt differed from the live code and could cause confusion).
- .gitignore now excludes: local.properties, keystores, google-services.json, APK/AAB,
  backups/ and zip files, so secrets and large archives are not pushed.

## Workflow
- Build job has a 40-minute limit; Gradle runs with --stacktrace so the next error is readable.

## Known items, not changed here
- FirebaseHub.kt holds the TS Chat Firebase Web API key. Google treats it as a public identifier,
  but restrict it in Google Cloud Console (Android app + package com.tsagent.app) and set
  Firebase Realtime Database rules so only the intended paths are readable/writable.
- Config.kt holds the owner passphrase salt and hash. The passphrase is in chat history
  (see CHANGES-PLAN-RIGHTS v80), so change it to a longer passphrase and update OWNER_SALT/OWNER_HASH.
- 22 uses of !! remain (possible null crashes). Review them on a device.
- Not compiled here: the build environment has no javac/kotlinc/Gradle. Run GitHub Actions to verify.

## Kotlin compile errors fixed (from the GitHub log of the AndroidX-fixed build)
- AppUi.kt: the toggle() function was never closed, so solid() and pageIcon() were nested inside it. Restructured: solid, pageIcon and button in the object; toggle as an extension after it. This removed ~50 "Unresolved reference: solid" errors.
- Voice.kt: callers used the ElevenLabs API (configured, speak(ctx,...), femaleVoices, shareToApp), but the live file had only the phone voice. Merged both: phone voice (init, speak(text), stop) and the ElevenLabs API.
- Agent.kt: the tap/type/scroll branch used `a`, which is not in scope; now uses `action`.
- ChatPageActivity.kt: `this` inside a click lambda was the TextView (now this@ChatPageActivity); LimitReached is nested in object Llm (now Llm.LimitReached); the summary button referenced an undefined `col` (moved to the top bar).
- DevToolsActivity.kt: a when-branch block cannot be followed by .let; rewritten.
- BackgroundRemoverActivity.kt: the ML Kit mask is bytes holding floats; read as a FloatBuffer.
- ListManagerActivity.kt: expression-body function used return; now throws inside try and returns null from catch.
- MainActivity.kt: `this` inside the greeting FrameLayout; now this@MainActivity.
- MealTimesActivity.kt: AppUi.button needs a colour argument.
- MyOrdersActivity.kt: nullable list; isNullOrEmpty smart-casts.
- SkillLessons.kt: "$_POST" / "$_GET" in a string were templates; escaped.
- SummaryPanel.kt: dp() needs the context argument.
- ToolsHubActivity.kt: duplicate `val words` in one scope; renamed the second.
- MemoryActivity.kt: field() does not exist here; uses an EditText.
- DailyJobs.kt: added on() and off() used by CommandRunner.
- DashboardHomeActivity.kt: loop variable `it` shadowed by the click lambda's `it`; renamed to item.

## Status
- Not compiled here (no javac/kotlinc/Gradle in this environment). The next GitHub run is the real check; errors beyond these will show there.

## v383 (from the user's fixed v381)
- The classic MISS SARA home (the one in the earlier screenshot) is restored as the launcher: ClassicHomeActivity, with its own ClassicStageView and ClassicRadarPanel, copied from the old version. The current home (MainActivity) stays in the project and is no longer the launcher.
- Apps section: the 29 uploaded projects with their logos (from v382).
- Not yet: English button labels (151 still in Bangla); the 29 projects as separate installed app icons.
- Not compiled or tested on a device.

## v384 (logo check)
- Real logos added for 5 more projects from their own files: TS Agent Android, TS Control Room, TS Agent PC (desktop), TS Expense, TS QR Studio.
- Still without a logo: Nova Agent (its icon is only a vector drawable inside the project; a PNG is needed from the owner).
- Apps section shows the logo of each project; the 23 earlier logos were checked in the catalog.

## v385 (opening inside the app)
- Four more projects now open inside TS Agent like the dashboards: Nova Agent, TS Agent Android, TS Control Room, TS Agent PC (its web part runs in the app window).
- The four Kotlin Android projects (TS Expense, TS QR Studio, TS Scan Pro, TS Clipboard Pro) cannot run inside the app: they are native code. They need an APK build and install.
- The page bridge (main AI) is added to these four too.
- Not tested on a device.

## v386 (native apps through the website download)
- The four Android projects (TS Expense, TS QR Studio, TS Scan Pro, TS Clipboard Pro) stay in the apps section with their logos. Tapping one opens the Apps page on the website, where the owner's uploaded APK is downloaded.
- Flow: owner builds the APK (GitHub, with the signing key) → uploads it in the owner panel and publishes it → the app's Apps page lists it with its logo → user downloads.
- Not tested on a device.

## v387 (home restored correctly)
- The launcher is the MainActivity home again (the design with MEMORY-less bottom bar: HOME, VOICE MODE, AI TOOLS, HISTORY, PROFILE, and SIGNAL SCAN / TODAY.TASKS).
- The classic home from the backup is kept in the project but is not the launcher.
- Apps section, logos and the native-app download page from v382-v386 are kept.

## v388 (main home: MISS SARA design)
- Header: MISS SARA logo (ms_sara_logo.png), typed MISS SARA title, tagline "Your AI Assistant". SETTINGS and SETUP buttons on the right, in the header (they were in the side menu).
- Robot logo, "TS Agent" glitch title and the Hello greeting card removed from the home screen.
- Kept: side menu (hamburger) with all pages, UPTIME / ACCESSIBILITY / OWNER / PLAN / COINS / COMPANION row, MEMORY / CHAT / SOUL buttons, AI CORE, terminal text, SIGNAL SCAN, TODAY.TASKS, sphere, ABORT, mic, footer.
- Not yet: the bottom bar with HOME / VOICE MODE / AI TOOLS / HISTORY / PROFILE is still in the side menu, not at the bottom of the screen as in the target.
- Not compiled or tested on a device.

## v389 (owner opens apps without login)
- When the owner is unlocked, an app in the list opens directly: no login prompt and no purchase check.
- Other users still need to log in and buy as before.
- Not tested on a device.

## v390 (bottom bar on the home screen)
- The bottom bar HOME / VOICE MODE / AI TOOLS / HISTORY / PROFILE is back at the bottom of the main screen, above the footer, as in the design. The side menu keeps its copies, so nothing is removed.
- Not tested on a device.

## v391 (home closer to the design)
- MISS SARA title on one line in the header.
- Hidden on the home screen (kept in code, not deleted): the version and feature line, the MESSAGES / REPLIES / UNPAID box, and the "Open the menu" hint.
- Still different from the design: the status cards layout (two grids), the MEMORY / CHAT / SOUL buttons and the speaking sphere position, the AI CORE and terminal layout.
- Not tested on a device.

## v392 (home: the rest of the design)
- The icon strip (UPTIME, ACCESSIBILITY, OWNER, PLAN, COINS, COMPANION) sits right under the header; the plain grid above it is hidden (kept in code).
- The chat text box is taller and the AI CORE is larger, as in the design.
- SIGNAL SCAN and TODAY.TASKS are a little shorter, so the MEMORY / CHAT / SOUL buttons and the speaking sphere have room.
- Not tested on a device: the exact positions and sizes still need a check on the phone.

## v393 (matching the design)
- The menu button at the top right is hidden (kept in code), as in the design.
- The heart is added after "Your AI Assistant", as in the design.
- Pages stay reachable from the bottom bar, MEMORY / CHAT / SOUL, SETTINGS and the chat.
- Not tested on a device.

## v394 (home as in the design)
- Added the gold "dev Tarek4x" button under SOUL, and the SPEAKING label under the sphere, as in the design.
- Placement is approximate; check the position on the phone.
- Not tested on a device.

## v395 (English buttons and labels)
- App list: buttons and labels are English (Open, Buy (500 Tk), Price, category names, messages). Menu button stays hidden on the home screen.
- Apps section title is English.
- Other screens still have some Bangla labels; the list is in the earlier check and can be done next.
- Not tested on a device.

## v396 (English buttons across the app)
- All button labels that were in Bangla are now English (about 150 labels in about 67 screen files), e.g. Save, Open, Send, Add, Delete, Start batch, Make voice and save.
- Messages and words used by the chat filter stay as they are, because they are matched against the owner's text.
- Not tested on a device; the text on some screens may now be longer than before, so check the layout.

## v397 (language: English or Bangla)
- Workspace > Language: switches the buttons and labels between English (default) and Bangla. The choice is kept on the phone.
- The shared buttons, the bottom bar and the workspace labels follow the choice; about 140 labels have a Bangla text.
- Not yet: the home-screen labels (SETTINGS, SETUP, MEMORY, CHAT, SOUL) and the page titles stay in English in Bangla mode.
- Not tested on a device.

## v398 (matching the design, round 2)
- The extra AI CORE pill beside the sphere is hidden (kept in code); the AI CORE in the chat area stays.
- Our own SPEAKING label is hidden, because the sphere already shows its state label.
- TODAY.TASKS title is a little smaller, so it no longer touches the plus button.
- Not tested on a device. Not changed yet: the HOME icon in the bottom bar, the title animation, and the status text sizes.

## v399 (remaining differences)
- MISS SARA title is smaller (16 pt, tighter spacing) so the whole name fits next to the logo.
- SETTINGS / SETUP buttons are a little narrower, to leave room for the title.
- Bottom bar icons are a little smaller (28 dp), so the HOME icon sits inside its button.
- Status strip values are a little smaller, as in the design.
- Not tested on a device.

## v400 (text on top of the background)
- The cards are almost solid (the background code rain no longer shows through the text inside them). The rain still shows in the empty background around the cards, as in the design.
- Not tested on a device.

## v401 (background over the buttons and header)
- The MEMORY / CHAT / SOUL buttons and the header have a solid dark background, so the background code no longer shows over them.
- The sphere colour still follows the state (cyan = listening, magenta = speaking); not changed yet.
- Not tested on a device.

## v402 (text clear again)
- The scan overlay (scan lines, moving green light, corner marks) is behind the content, not on top. This was what made the text look white and washed out.
- Not tested on a device.

## v403 (photo size and header layout as in the reference)
- The MS SARA photo is about 66 dp and fills its frame (cropped to the square), as in the reference.
- SETTINGS / SETUP box is narrower (104 dp), as in the reference.
- Not tested on a device.

## v404 (chat box and AI CORE smaller, middle kept inside)
- Chat text box is shorter (96 dp), as in the reference.
- AI CORE is smaller (66 dp), as in the reference.
- The stage clips its children, so the sphere and its rings stay inside the middle area.
- Not tested on a device.

## v405 (text clear over the background)
- The background code rain is dimmer (30%), so it stays a background and does not wash over the text.
- AI CORE, SIGNAL SCAN and TODAY.TASKS sit on a solid dark background, so the rain does not show through their text.
- The sphere area has a dark backing behind its labels (LISTENING / SPEAKING).
- Not tested on a device.

## v406 (home taken from TS Agent 17)
- The home screen (MainActivity, StageView, RadarPanel, HudKit) is taken from the TS Agent 17 project (TS-Agent-3D-Reference-Matched-Full.zip), which matches the 8:42 design.
- All other screens and features are unchanged.
- Not compiled or tested on a device.

## v407 (build fix; TS Agent 17 home kept as its own screen)
- The build error came from the page functions (pgSecurity, pgAppearance, pgLanguage, pgHelp, pgLockedTool), which live in the full main screen. The full main screen is restored from the previous build.
- The TS Agent 17 home is kept as HomeV17Activity (with V17StageView, V17RadarPanel, V17HudKit) and is the launcher.
- Not compiled or tested on a device.
- The TS Agent 17 home's helper names are renamed (V17NeonBg, V17AiCoreBadge, V17StatusPanel and others) so they do not clash with the main screen's helpers.

## v408 (build fix)
- The TS Agent 17 home opens its pages through the full main screen (Profile, Voice, Tools, History) instead of its own page layer, which needs the main screen type.
- Not compiled or tested on a device.

## v409 (all six fixes in one batch, on the TS Agent 17 home)
- Background code rain is dimmer (30%) and sits behind the content.
- The scan overlay sits behind the content, so the text and the logo are no longer washed out.
- AI CORE is smaller (66 dp) on a solid dark disc, so the rain does not show through it.
- TODAY.TASKS title is smaller, so the plus button does not overlap it.
- MEMORY / CHAT / SOUL labels are smaller, so the arrows do not overlap them.
- Not changed yet: the ring text around the sphere.
- Not compiled or tested on a device.

## v410 (ring text)
- The ring text around the sphere is smaller and fainter, as in the reference: top "TS AGENT // ARTIFICIAL INTELLIGENCE", lower ring text smaller still.
- Not compiled or tested on a device.

## v411 (text not washed out, all panels)
- The status strip, the sphere stage, the TODAY.TASKS panel and the SIGNAL SCAN panel now have a solid dark background, so the background code does not show through their text.
- Earlier: the code rain is 30% and behind the content; the scan layer is behind the content; the AI CORE sits on a dark disc.
- Not compiled or tested on a device.

## v412 (MEMORY / CHAT / SOUL buttons)
- The button names start further left and are a little smaller, and the arrow is moved to the edge, so the names and arrows no longer overlap.
- Not compiled or tested on a device.

## v413 (chat and page layers)
- Chat quick buttons and the summary label are English (Photo / Video, Make code, Open app, What's inside, Simple guide, Offline mode, Stop, Video title, Summary); in Bangla mode they show in Bangla.
- Page layers (AI Tools and other pages opened from the home): the background code is at 30% at the very back, and the scan layer sits above it but under the content, so the text is clear.
- Not compiled or tested on a device.

## v414 (background text no longer white)
- The background code rain is green on every character, including the leading one, which was almost white before.
- Not compiled or tested on a device.
