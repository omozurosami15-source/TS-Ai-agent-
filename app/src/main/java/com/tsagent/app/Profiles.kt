package com.tsagent.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Several profiles on one phone. Each profile keeps its own settings, notes, chats, business data and accounts.
 * The first profile ("main") uses the same file as before, so nothing you already have is lost.
 */
object Profiles {
    private const val INDEX = "ts_profiles"
    private const val MAIN = "main"

    private fun index(ctx: Context): SharedPreferences = ctx.getSharedPreferences(INDEX, Context.MODE_PRIVATE)

    fun list(ctx: Context): List<JSONObject> {
        val arr = try { JSONArray(index(ctx).getString("list", "[]")) } catch (e: Exception) { JSONArray() }
        val out = (0 until arr.length()).map { arr.getJSONObject(it) }.toMutableList()
        if (out.none { it.optString("id") == MAIN }) out.add(0, JSONObject().put("id", MAIN).put("name", "Main"))
        return out
    }

    private fun saveList(ctx: Context, items: List<JSONObject>) {
        val arr = JSONArray(); items.forEach { arr.put(it) }
        index(ctx).edit().putString("list", arr.toString()).apply()
    }

    fun currentId(ctx: Context): String = index(ctx).getString("current", MAIN) ?: MAIN

    fun currentName(ctx: Context): String = list(ctx).firstOrNull { it.optString("id") == currentId(ctx) }?.optString("name") ?: "Main"

    /** The settings file of the current profile. Main keeps the original name "cfg". */
    fun prefs(ctx: Context): SharedPreferences {
        val id = currentId(ctx)
        val file = if (id == MAIN) "cfg" else "cfg_$id"
        return ctx.getSharedPreferences(file, Context.MODE_PRIVATE)
    }

    /** The settings file of a given profile id (for backup and restore). */
    fun fileFor(id: String): String = if (id == MAIN) "cfg" else "cfg_$id"

    fun prefsFor(ctx: Context, id: String): SharedPreferences = ctx.getSharedPreferences(fileFor(id), Context.MODE_PRIVATE)

    /** Writes the profile list, so a restored backup brings back every profile. */
    fun restoreList(ctx: Context, items: List<JSONObject>, current: String) {
        saveList(ctx, items)
        index(ctx).edit().putString("current", current).apply()
    }

    fun add(ctx: Context, name: String): String {
        val clean = name.trim().take(30).ifBlank { "Profile" }
        val id = "p" + System.currentTimeMillis().toString(36)
        saveList(ctx, list(ctx) + JSONObject().put("id", id).put("name", clean))
        return id
    }

    fun switchTo(ctx: Context, id: String) {
        index(ctx).edit().putString("current", id).apply()
    }

    /** Deletes a profile and its data. The main profile cannot be deleted. */
    fun delete(ctx: Context, id: String): Boolean {
        if (id == MAIN) return false
        ctx.getSharedPreferences("cfg_$id", Context.MODE_PRIVATE).edit().clear().commit()
        saveList(ctx, list(ctx).filter { it.optString("id") != id })
        if (currentId(ctx) == id) switchTo(ctx, MAIN)
        return true
    }
}
