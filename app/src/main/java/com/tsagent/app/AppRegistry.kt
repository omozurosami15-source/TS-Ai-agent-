package com.tsagent.app

import android.app.Activity
import android.content.Context

/**
 * TS Agent's own apps. Each one can be installed or removed from the App store.
 * Installed apps appear in the Apps hub. To add a new app: write its Activity, add one line here, and add its logo (assets/icons).
 */
object AppRegistry {
    class App(val id: String, val name: String, val icon: String, val desc: String, val open: Class<out Activity>)

    val apps: List<App> = listOf(
        App("gallery", "Gallery", "app_gallery", "All your photos and videos, with a full view and share.", GalleryActivity::class.java),
        App("recorder", "Screen recorder", "app_recorder", "Record the screen to a video file. Stop from the notification.", ScreenRecorderActivity::class.java),
        App("clipboard", "Clipboard", "app_clipboard", "Keep the copies you save and copy them again with one tap.", ClipboardActivity::class.java),
        App("files", "Files", "app_files", "Everything TS Agent saved: documents, PDFs, clips and backups.", FilesActivity::class.java),
        App("notes", "Notes", "productivity", "Write and search notes. Same notes as Productivity.", NotesActivity::class.java),
        App("auth", "Authenticator", "security", "One-time sign-in codes for your accounts. Secrets are encrypted on this phone.", AuthenticatorActivity::class.java),
        App("qr", "QR scanner", "command", "Scan a QR code or barcode with the camera. Copy the text or open a link.", QrScannerActivity::class.java),
        App("tslike", "TS Like", "app_tslike", "The TS Like site, opened as an app. Updates show without a new APK.", TsLikeActivity::class.java),
        App("tschat", "TS Chat", "chat", "Messages and calls (its own app, opened when installed).", TsChatActivity::class.java),
        App("calc", "Calculator", "command", "Calculate with brackets, percent and decimals. Works offline.", CalcActivity::class.java),
        App("converter", "Converter", "command", "Length, weight, temperature and currency (you set the rate).", ConverterActivity::class.java)
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    /** Installed by default: all of them. The store can remove or add any of them. */
    fun isInstalled(ctx: Context, id: String): Boolean = prefs(ctx).getBoolean("app_installed_$id", true)

    fun setInstalled(ctx: Context, id: String, on: Boolean) { prefs(ctx).edit().putBoolean("app_installed_$id", on).apply() }

    fun installed(ctx: Context): List<App> = apps.filter { isInstalled(ctx, it.id) }
}
