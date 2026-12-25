# Security review (code reading, not a full audit)

Date: this review. Scope: website PHP files and the Android app source, checked by reading and by scans.
This is NOT a replacement for an external security audit.

## Found and fixed
1. Owner panel PIN could be bypassed: any non-empty `owner_ok` cookie unlocked the panel.
   Fixed (website v23): the cookie must match this owner and the current PIN (HMAC, constant-time compare), and it is sent as secure, http-only, strict.

## Checked and found safe
- SQL: the raw queries in admin.php use fixed text only (no user input). Other queries use prepared statements.
- Output: no unescaped echo of user input was found in the scanned files.
- Shell commands: `exec`/`escapeshellarg` is used only for the PHP syntax check, with fixed program names.
- Session cookies: http-only, same-site, and expire on logout.
- Downloads and files: the web-app and APK server checks file types and blocks `..` paths; the data folder is blocked from direct access.
- Upload checks: APK extension and size limit; logo images checked with getimagesize.

## To check or decide (not changed)
- Admin login: login is off unless ADMIN_HASH is set; the admin session check should be reviewed by hand.
- Firebase API key is in the app (FirebaseHub). Firebase keys identify a project and are not secret by design; restrict it in Google Cloud to the package name com.tsagent.app and its SHA-1, and keep Realtime Database rules strict.
- AI key and image key are only on the server (config.php). Never put them in the app or in a public repository.
- Rate limits: login and the AI daily limit exist; add limits on other public endpoints if traffic grows.
- Dependencies and the Android build should be updated regularly.

## Recommended next steps
- A manual review of admin.php and google_callback.php by a developer.
- An external security audit before a public launch.
