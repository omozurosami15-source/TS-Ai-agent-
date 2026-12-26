package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Memory (step 3 of the agent plan). Only what the owner saves is kept: a preference, a project note, or a fact.
 * Saved with "মনে রাখো ..." in the chat, or by the owner on the memory page. The owner can see and delete every item.
 * The assistant uses the saved items as background, and only when they help the answer.
 */
object MemoryStore {
    enum class Kind(val label: String) { PREFERENCE("পছন্দ"), PROJECT("প্রজেক্ট"), FACT("তথ্য") }

    private const val KEY = "memory_items"
    private const val MAX = 200
    private val lock = Any()

    private fun load(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(ctx: Context, a: JSONArray) = Profiles.prefs(ctx).edit().putString(KEY, a.toString()).apply()

    fun add(ctx: Context, kind: Kind, text: String): Boolean = synchronized(lock) {
        val clean = text.trim().take(300)
        if (clean.isEmpty()) return false
        val a = load(ctx)
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("text").equals(clean, ignoreCase = true)) return true
        a.put(JSONObject().put("id", "m" + System.currentTimeMillis().toString(36)).put("kind", kind.name).put("text", clean).put("t", System.currentTimeMillis()))
        val keep = JSONArray()
        for (i in maxOf(0, a.length() - MAX) until a.length()) keep.put(a.getJSONObject(i))
        save(ctx, keep); true
    }

    fun delete(ctx: Context, id: String) = synchronized(lock) {
        val a = load(ctx); val keep = JSONArray()
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") != id) keep.put(a.getJSONObject(i))
        save(ctx, keep)
    }

    fun clear(ctx: Context) = save(ctx, JSONArray())

    /** Newest first. */
    fun list(ctx: Context): List<JSONObject> {
        val a = load(ctx)
        return (a.length() - 1 downTo 0).map { a.getJSONObject(it) }
    }

    /** Words that start a save: "মনে রাখো ...", "remember ...". Returns the text to save, or null. */
    fun saveCommand(message: String): String? {
        val m = message.trim()
        for (p in listOf("Remember", "মনে রাখো:", "remember that", "remember")) {
            if (m.lowercase().startsWith(p.lowercase())) return m.substring(p.length).trim(' ', ':', ',').ifBlank { null }
        }
        return null
    }

    /** Added to the assistant's instructions: the saved items, if any. */
    fun promptBlock(ctx: Context): String {
        val items = list(ctx).take(30)
        if (items.isEmpty()) return ""
        return "\n\nTHINGS THE OWNER ASKED YOU TO REMEMBER (use them only when they help the answer; do not list them unless asked):\n" +
            items.joinToString("\n") { "- (${Kind.values().firstOrNull { k -> k.name == it.optString("kind") }?.label ?: "তথ্য"}) ${it.optString("text")}" }
    }
}
