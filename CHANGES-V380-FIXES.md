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
