package com.tsagent.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Automatic restore from the owner's Google Drive backup (the same backup as "Drive backup").
 * - Sign in with Google, give the backup passphrase once, and turn on "নিজে থেকে পুনরুদ্ধার".
 * - On every start the app checks Drive; if the backup changed, it restores settings, saved files and photos/videos.
 * - The passphrase is stored only encrypted on this phone (Android Keystore), and only if you turn the option on.
 * - Apps: Android does not allow installing other apps silently. The backup's app list is shown with a button that
 *   opens each app's Play Store page; you confirm each install yourself.
 */
object AutoRestore {
    private const val ON = "auto_restore"
    private const val PASS = "auto_pass_enc"
    private const val LAST = "auto_restore_hash"
    private const val MODE = "auto_mode"          // "pass" (passphrase) or "gmail" (server key)
    private const val KEY_ENC = "auto_key_enc"    // the server key, encrypted on this phone
    private const val BACKED_AT = "auto_backup_at"

    fun mode(ctx: Context): String = Profiles.prefs(ctx).getString(MODE, "pass") ?: "pass"

    /** Gmail-only: asks the server for this account's backup key (once), and keeps it encrypted on the phone. */
    fun turnOnGmail(ctx: Context): Boolean {
        val acc = DriveBackup.signedIn(ctx) ?: return false
        val key = fetchKey(ctx, acc) ?: return false
        Profiles.prefs(ctx).edit().putBoolean(ON, true).putString(MODE, "gmail").putString(KEY_ENC, SecretVault.encryptString(key)).remove(PASS).apply()
        return true
    }

    /** The recovery key (Gmail mode only): save it offline. It restores the backup without the server. */
    fun recoveryKey(ctx: Context): String? {
        if (mode(ctx) != "gmail") return null
        val enc = Profiles.prefs(ctx).getString(KEY_ENC, "") ?: ""
        return if (enc.isBlank()) null else SecretVault.decryptString(enc)
    }

    /** Restores from a saved recovery key: it becomes the key of this phone (no server call needed). */
    fun useRecoveryKey(ctx: Context, key: String): Boolean {
        val k = key.trim()
        if (!Regex("[0-9a-f]{64}").matches(k)) return false
        Profiles.prefs(ctx).edit().putBoolean(ON, true).putString(MODE, "gmail").putString(KEY_ENC, SecretVault.encryptString(k)).remove(PASS).apply()
        return true
    }

    /** The key used for the backup in the current mode. */
    private fun keyFor(ctx: Context): String? {
        if (mode(ctx) == "pass") return SecretVault.decryptString(Profiles.prefs(ctx).getString(PASS, "") ?: "").ifBlank { null }
        val enc = Profiles.prefs(ctx).getString(KEY_ENC, "") ?: ""
        if (enc.isNotBlank()) return SecretVault.decryptString(enc)
        return DriveBackup.signedIn(ctx)?.let { fetchKey(ctx, it) }
    }

    /** Calls backup_key.php with the Google ID token. Returns the account key, or null. */
    private fun fetchKey(ctx: Context, acc: com.google.android.gms.auth.api.signin.GoogleSignInAccount): String? {
        val idToken = acc.idToken ?: return null
        return try {
            val c = java.net.URL(Config.AUTH_BASE.trimEnd('/') + "/backup_key.php").openConnection() as java.net.HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 20000
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(JSONObject().put("id_token", idToken).toString().toByteArray(Charsets.UTF_8)) }
            if (c.responseCode != 200) return null
            JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optString("key").ifBlank { null }
        } catch (e: Exception) { null }
    }

    fun enabled(ctx: Context): Boolean = Profiles.prefs(ctx).getBoolean(ON, false)

    fun turnOn(ctx: Context, pass: String) {
        Profiles.prefs(ctx).edit().putBoolean(ON, true).putString(PASS, SecretVault.encryptString(pass)).apply()
    }

    fun turnOff(ctx: Context) {
        Profiles.prefs(ctx).edit().putBoolean(ON, false).remove(PASS).remove(KEY_ENC).remove(MODE).remove(LAST).apply()
    }

    /** Runs in the background on app start. Safe to call often: it does nothing if the backup has not changed. */
    fun startIfDue(ctx: Context) {
        if (!enabled(ctx)) return
        Thread {
            try {
                val acc = DriveBackup.signedIn(ctx) ?: return@Thread
                val pass = keyFor(ctx) ?: return@Thread
                // back up on start, at most once a day (Gmail mode keeps it automatic)
                val last = Profiles.prefs(ctx).getLong(BACKED_AT, 0L)
                if (mode(ctx) == "gmail" && System.currentTimeMillis() - last > 24L * 3600_000L) {
                    DriveBackup.upload(ctx, acc, Backup.export(ctx, pass))
                    MediaBackup.upload(ctx, acc, pass) { }
                    Profiles.prefs(ctx).edit().putLong(BACKED_AT, System.currentTimeMillis()).apply()
                }
                val bytes = DriveBackup.download(ctx, acc)
                val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
                if (hash == Profiles.prefs(ctx).getString(LAST, "")) return@Thread
                Backup.restore(ctx, bytes, pass)
                MediaBackup.restore(ctx, acc, pass) { }
                Profiles.prefs(ctx).edit().putString(LAST, hash).apply()
                Notices.show(ctx, "ব্যাকআপ থেকে পুনরুদ্ধার হয়েছে। অ্যাপ তালিকা: ${appsToInstall(ctx).size} টা বাকি।")
            } catch (e: Exception) { /* no backup yet, or offline: try again next start */ }
        }.start()
    }

    /** The apps in the backup that are not on this phone yet. */
    fun appsToInstall(ctx: Context): List<JSONObject> {
        val list = try { JSONArray(Profiles.prefs(ctx).getString("restore_apps", "[]")) } catch (e: Exception) { JSONArray() }
        val pm = ctx.packageManager
        return (0 until list.length()).map { list.getJSONObject(it) }.filter { o ->
            try { pm.getPackageInfo(o.optString("pkg"), 0); false } catch (e: Exception) { true }
        }
    }

    /** Opens the Play Store page of an app; the owner confirms the install there. */
    fun openStore(ctx: Context, pkg: String) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(market) } catch (e: Exception) {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
