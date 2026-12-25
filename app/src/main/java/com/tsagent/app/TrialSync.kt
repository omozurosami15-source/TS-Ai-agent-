package com.tsagent.app

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * The 3-day free trial belongs to the Google account. Sign in with Gmail; the server records the start once per account.
 * Removing and reinstalling the app, or using another phone with the same Gmail, does not restart the trial.
 */
object TrialSync {
    private const val START = "trial_started_ms"

    /** Asks the server for this account's trial start. Runs on a background thread; safe to call on every start. */
    fun sync(ctx: Context) {
        Thread {
            try {
                val acc = DriveBackup.signedIn(ctx) ?: return@Thread
                val idToken = acc.idToken ?: return@Thread
                val c = URL(Config.AUTH_BASE.trimEnd('/') + "/trial.php").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 20000
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(JSONObject().put("id_token", idToken).toString().toByteArray(Charsets.UTF_8)) }
                if (c.responseCode != 200) return@Thread
                val started = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optLong("trial_started")
                if (started > 0) Profiles.prefs(ctx).edit().putLong(START, started * 1000L).apply()
            } catch (e: Exception) { }
        }.start()
    }

    /** The trial's start in milliseconds, or 0 if this account has not signed in yet. */
    fun startMs(ctx: Context): Long = Profiles.prefs(ctx).getLong(START, 0L)
}
