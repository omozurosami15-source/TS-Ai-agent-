package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Recent activity: the last 30 places the owner opened. Kept on this phone only; the owner can clear it. */
object RecentLog {
    private const val KEY = "recent_log"
    private const val MAX = 30

    fun add(ctx: Context, title: String) {
        val p = Profiles.prefs(ctx)
        val arr = try { JSONArray(p.getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
        arr.put(JSONObject().put("t", System.currentTimeMillis()).put("n", title))
        val keep = JSONArray()
        for (i in maxOf(0, arr.length() - MAX) until arr.length()) keep.put(arr.getJSONObject(i))
        p.edit().putString(KEY, keep.toString()).apply()
    }

    /** Newest first. */
    fun items(ctx: Context): List<JSONObject> {
        val arr = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
        return (arr.length() - 1 downTo 0).map { arr.getJSONObject(it) }
    }

    fun clear(ctx: Context) = Profiles.prefs(ctx).edit().remove(KEY).apply()
}
