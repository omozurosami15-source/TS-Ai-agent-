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
