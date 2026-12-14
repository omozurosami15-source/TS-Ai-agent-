package com.tsagent.app

/** TS Chat: messages and calls. It is its own app (com.tschat.app), so this opens it when installed. */
class TsChatActivity : ExternalAppActivity() {
    override val packageId: String = "com.tschat.app"
    override val appName: String = "TS Chat"
    override val howToInstall: String = "Build its APK from the TS Chat project (GitHub Actions: Build TS Chat APK) and install it. Then open it from here."
}
