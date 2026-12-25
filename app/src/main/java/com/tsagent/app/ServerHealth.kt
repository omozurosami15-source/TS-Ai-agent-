package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * The website is not always up. The app keeps working on its own: a short check tells whether the server answers,
 * and the last known answers (approved apps, connector status, orders) are kept on the phone and used when it does not.
 * Nothing here is ever required for the app to open.
 */
object ServerHealth {
    @Volatile private var lastCheck = 0L
    @Volatile private var lastUp = false

    /** True when the website answered in the last minute. Checks at most once a minute, on the calling thread. */
    fun isUp(ctx: Context): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastCheck < 60_000L) return lastUp
        lastUp = try {
            val c = URL(Config.AUTH_BASE.trimEnd('/') + "/ping.php").openConnection() as HttpURLConnection
            c.connectTimeout = 5000; c.readTimeout = 5000
            c.responseCode == 200
        } catch (e: Exception) { false }
        lastCheck = now
        return lastUp
    }

    /** Keeps a list of ids (for example the apps the owner has approved) from the last successful answer. */
    fun saveList(ctx: Context, key: String, ids: List<String>) {
        val a = JSONArray(); ids.forEach { a.put(it) }
        Profiles.prefs(ctx).edit().putString("cache_$key", a.toString()).putLong("cache_${key}_t", System.currentTimeMillis()).apply()
    }

    fun loadList(ctx: Context, key: String): List<String> = try {
        val a = JSONArray(Profiles.prefs(ctx).getString("cache_$key", "[]"))
        (0 until a.length()).map { a.getString(it) }
    } catch (e: Exception) { emptyList() }

    fun cacheAgeText(ctx: Context, key: String): String {
        val t = Profiles.prefs(ctx).getLong("cache_${key}_t", 0L)
        if (t == 0L) return "আগে কখনো পাওয়া যায়নি"
        val mins = (System.currentTimeMillis() - t) / 60_000L
        return if (mins < 60) "$mins মিনিট আগের তথ্য" else "${mins / 60} ঘণ্টা আগের তথ্য"
    }
}
