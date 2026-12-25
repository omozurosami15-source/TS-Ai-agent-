package com.tsagent.app

object Config {
    /** Owner passphrase, fixed for this app: a salted PBKDF2 hash only (never the passphrase). Set with the command in CHANGES. */
    const val OWNER_SALT = "ifc2ouV1Vag0vVp9JaEapw=="
    const val OWNER_HASH = "Mk8XJ5hlD7g/sCF/UVQRB4gQGrggUtVgFzpbyyHFqls="
    // Your GitHub repository as OWNER/REPO. Used for update checks, announcements and feature requests.
    const val GITHUB_REPO = "omozurosami15-source/TS-Ai-agent-"
    // Optional backend. Leave empty to run fully on GitHub with no server and no login.
    const val APP_VERSION = "270"
    /** Version shown to people in the app (update this with every release). */
    const val APP_VERSION_NAME = "270"
    const val APP_LABEL = "TS Agent"
    /** Free trial length (every feature, unlimited coins shown). */
    const val TRIAL_HOURS = 72L
    const val SERVER = "https://tstsvibe.site.je"
    // Speech language for voice input and spoken replies, for example "en-US" or "hi-IN"
    const val VOICE_LOCALE = "en-US"
    // Owner details the app gives out when someone asks who owns it or how to contact the owner
    const val OWNER_NAME = "Tarek"
    const val OWNER_CONTACT = "+8801622058034"
    // Plans are unlocked with codes (see Entitlements.kt). Set ALL_FREE = true only to test every feature without a code.
    const val ALL_FREE = false
    // Where people get a plan or code
    const val BUY_URL = "https://t.me/ts_official_top"
    /** Video proxy on your website (the model key stays on the server). Set the real address and the same token as VIDEO_APP_TOKEN in config.php. */
    const val VIDEO_PROXY = "https://YOUR-DOMAIN/tsagent/video_proxy.php"
    const val VIDEO_TOKEN = ""
    /** Your own server that holds the AI keys (ts-agent-website api.php). Empty = not used. */
    @Volatile var aiServerOverride: String = ""
    val AI_SERVER: String get() = aiServerOverride
    /** Web client id from Google Cloud (same project). Needed for the Gmail-only restore key. */
    const val GOOGLE_WEB_CLIENT_ID = ""
    /** Free key from pexels.com (picture search for answers). Empty = no pictures are shown. */
    const val PEXELS_KEY = ""
    /** The website that handles accounts and Google sign-in. Set it to your real address. */
    /** The website address. Set it in the app (Workspace > সার্ভার ঠিকানা), so no rebuild is needed when the domain changes. */
    @Volatile var authBaseOverride: String = ""
    val AUTH_BASE: String get() = authBaseOverride.ifBlank { "https://YOUR-DOMAIN/tsagent" }
    const val TELEGRAM_URL = "https://t.me/ts_official_top"
    fun enabled() = SERVER.isNotBlank() && !SERVER.contains("YOUR-DOMAIN")
    fun githubReady() = !GITHUB_REPO.startsWith("OWNER")
}
