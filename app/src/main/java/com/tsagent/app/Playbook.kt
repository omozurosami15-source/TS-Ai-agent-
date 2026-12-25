package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Learning from past work: when a task finishes (DONE), its goal and short list of steps are kept (last 40).
 * When a new goal is similar (shared words), the steps of the best past match are given to the agent as a hint.
 * It learns only what worked, and only on this phone.
 */
object Playbook {
    private const val KEY = "playbook"
    private val lock = Any()

    private fun load(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }

    fun saveSuccess(ctx: Context, goal: String, steps: List<String>) = synchronized(lock) {
        if (steps.isEmpty()) return
        val a = load(ctx)
        a.put(JSONObject().put("goal", goal.take(200)).put("steps", JSONArray(steps.take(8))).put("t", System.currentTimeMillis()))
        val keep = JSONArray(); for (i in maxOf(0, a.length() - 40) until a.length()) keep.put(a.getJSONObject(i))
        Profiles.prefs(ctx).edit().putString(KEY, keep.toString()).apply()
    }

    fun size(ctx: Context): Int = load(ctx).length()

    private fun words(s: String): Set<String> = s.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.toSet()

    /** A hint for the agent, or empty when nothing similar worked before. */
    fun hint(ctx: Context, goal: String): String {
        val g = words(goal)
        if (g.isEmpty()) return ""
        var best: JSONObject? = null; var bestScore = 0
        val a = load(ctx)
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val score = words(o.optString("goal")).intersect(g).size
            if (score > bestScore) { bestScore = score; best = o }
        }
        if (best == null || bestScore < 2) return ""
        val steps = best.optJSONArray("steps") ?: return ""
        return "\nSIMILAR PAST TASK THAT WORKED: " + best.optString("goal") + " -> " +
            (0 until steps.length()).joinToString(" ; ") { steps.getString(it) } + "\n(use it as a hint only; check the screen first)"
    }
}
