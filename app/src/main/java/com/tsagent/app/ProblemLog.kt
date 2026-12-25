package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * A short log of real problems (AI or server errors, backup errors). The assistant reads it during a chat
 * and tells the owner what went wrong and where, so the owner can fix it quickly.
 */
object ProblemLog {
    private const val KEY = "problem_log"
    private const val MAX = 20

    fun add(ctx: Context, where: String, message: String) {
        val p = Profiles.prefs(ctx)
        val arr = try { JSONArray(p.getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
        arr.put(JSONObject().put("t", System.currentTimeMillis()).put("where", where).put("msg", message.take(200)))
        val keep = JSONArray()
        for (i in maxOf(0, arr.length() - MAX) until arr.length()) keep.put(arr.getJSONObject(i))
        p.edit().putString(KEY, keep.toString()).apply()
    }

    /** The recent problems as one short text for the assistant, or empty if none. */
    fun summary(ctx: Context): String {
        val arr = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { return "" }
        if (arr.length() == 0) return ""
        return (0 until arr.length()).joinToString("\n") { i ->
            val o = arr.getJSONObject(i); "- ${o.optString("where")}: ${o.optString("msg")}"
        }
    }

    fun clear(ctx: Context) = Profiles.prefs(ctx).edit().remove(KEY).apply()

    /** Added to the assistant's instructions: if problems are logged, it reports them to the owner in Bangla when relevant. */
    fun promptBlock(ctx: Context): String {
        val s = summary(ctx)
        if (s.isEmpty()) return ""
        return "\n\nRECENT PROBLEMS IN THE APP (report them to the owner in the owner's own language, briefly, when they are relevant or the owner asks about errors; say where it went wrong and what to check):\n" + s
    }
}
