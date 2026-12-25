package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Several chats (blueprint 2.2): each conversation has its own id, title, pin, folder and log.
 * NEW starts a new chat and keeps the old one. The first chat keeps the old single log (migration).
 */
object ChatHistory {
    private const val INDEX = "chat_index"
    private const val CURRENT = "chat_current"

    private fun p(ctx: Context) = Profiles.prefs(ctx)

    fun list(ctx: Context): MutableList<JSONObject> {
        ensure(ctx)
        val a = try { JSONArray(p(ctx).getString(INDEX, "[]")) } catch (e: Exception) { JSONArray() }
        return (0 until a.length()).map { a.getJSONObject(it) }.toMutableList()
    }

    private fun saveList(ctx: Context, items: List<JSONObject>) {
        val a = JSONArray(); items.forEach { a.put(it) }
        p(ctx).edit().putString(INDEX, a.toString()).apply()
    }

    /** First run: the old single chat becomes chat "main". */
    private fun ensure(ctx: Context) {
        if (p(ctx).contains(INDEX)) return
        val main = JSONObject().put("id", "main").put("title", "চ্যাট ১").put("pinned", false).put("folder", "").put("t", System.currentTimeMillis())
        saveList(ctx, listOf(main))
        p(ctx).edit().putString(CURRENT, "main").apply()
    }

    fun current(ctx: Context): String { ensure(ctx); return p(ctx).getString(CURRENT, "main") ?: "main" }

    fun logKey(ctx: Context): String = if (current(ctx) == "main") "chatpage_log" else "chatlog_" + current(ctx)

    /** Starts a new chat; the current chat's log stays saved. */
    fun newChat(ctx: Context): String {
        val items = list(ctx)
        val id = "c" + System.currentTimeMillis().toString(36)
        items.add(JSONObject().put("id", id).put("title", "চ্যাট " + (items.size + 1)).put("pinned", false).put("folder", "").put("t", System.currentTimeMillis()))
        saveList(ctx, items)
        p(ctx).edit().putString(CURRENT, id).apply()
        return id
    }

    fun open(ctx: Context, id: String) { p(ctx).edit().putString(CURRENT, id).apply() }

    fun update(ctx: Context, id: String, edit: (JSONObject) -> Unit) {
        val items = list(ctx)
        items.firstOrNull { it.optString("id") == id }?.let { edit(it) }
        saveList(ctx, items)
    }

    fun delete(ctx: Context, id: String) {
        saveList(ctx, list(ctx).filter { it.optString("id") != id })
        p(ctx).edit().remove(if (id == "main") "chatpage_log" else "chatlog_$id").apply()
        if (current(ctx) == id) p(ctx).edit().putString(CURRENT, list(ctx).firstOrNull()?.optString("id") ?: "main").apply()
    }

    /** Search every chat's text (not only the current one). Returns chat id to a short matching line. */
    fun searchAll(ctx: Context, q: String): List<Pair<String, String>> {
        val w = q.trim().lowercase()
        if (w.isEmpty()) return emptyList()
        val out = mutableListOf<Pair<String, String>>()
        for (c in list(ctx)) {
            val id = c.optString("id")
            val key = if (id == "main") "chatpage_log" else "chatlog_$id"
            val a = try { JSONArray(p(ctx).getString(key, "[]")) } catch (e: Exception) { JSONArray() }
            for (i in 0 until a.length()) {
                val t = a.getJSONObject(i).optString("t")
                if (t.lowercase().contains(w)) out += c.optString("title") to t.take(120)
            }
        }
        return out.take(60)
    }

    /** Pinned first, then newest. */
    fun ordered(ctx: Context): List<JSONObject> = list(ctx).sortedWith(compareByDescending<JSONObject> { it.optBoolean("pinned") }.thenByDescending { it.optLong("t") })
}
