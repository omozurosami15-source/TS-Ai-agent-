package com.tsagent.app

import android.content.Context

/** Blueprint 5.2 memory functions: search, export, and expiration (off unless the owner sets days). */
object MemoryTools {
    fun search(ctx: Context, q: String): List<org.json.JSONObject> {
        val w = q.trim().lowercase()
        return MemoryStore.list(ctx).filter { w.isEmpty() || it.optString("text").lowercase().contains(w) }
    }

    /** Writes every saved item to Downloads/TS Agent as a text file. Returns the file name. */
    fun export(ctx: Context): String {
        val text = MemoryStore.list(ctx).joinToString("\n") { "[" + it.optString("kind") + "] " + it.optString("text") }
        val name = "memory-${System.currentTimeMillis() / 1000}.txt"
        FileOut.save(ctx, name, text.toByteArray(Charsets.UTF_8))
        return name
    }

    /** Expiration: the owner sets "memory_expire_days" (0 = never). Older items are removed. */
    fun expire(ctx: Context) {
        val days = Profiles.prefs(ctx).getInt("memory_expire_days", 0)
        if (days <= 0) return
        val cutoff = System.currentTimeMillis() - days * 86_400_000L
        for (o in MemoryStore.list(ctx)) if (o.optLong("t") in 1 until cutoff) MemoryStore.delete(ctx, o.optString("id"))
    }
}
