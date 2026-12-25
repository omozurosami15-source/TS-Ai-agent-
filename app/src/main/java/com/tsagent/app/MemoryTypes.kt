package com.tsagent.app

import android.content.Context

/** Blueprint Part 5 memory types, counted from what the phone keeps. Nothing is stored here; it only reports. */
object MemoryTypes {
    fun report(ctx: Context): List<Pair<String, String>> {
        val prefs = Profiles.prefs(ctx)
        fun count(key: String): Int = try { org.json.JSONArray(prefs.getString(key, "[]")).length() } catch (e: Exception) { 0 }
        return listOf(
            "পছন্দের তথ্য (User Preference)" to MemoryStore.list(ctx).count { it.optString("kind") == "PREFERENCE" }.toString(),
            "প্রজেক্টের তথ্য (Project Memory)" to MemoryStore.list(ctx).count { it.optString("kind") == "PROJECT" }.toString(),
            "সাধারণ তথ্য (Facts)" to MemoryStore.list(ctx).count { it.optString("kind") == "FACT" }.toString(),
            "কথোপকথন (Conversation)" to ChatHistory.list(ctx).size.toString() + " টি চ্যাট",
            "কাজের ইতিহাস (Task History)" to TaskEngine.list(ctx).size.toString(),
            "যা কাজ করেছে (Learned Playbook)" to Playbook.size(ctx).toString(),
            "এজেন্টদের বার্তা (Agent Messages)" to AgentBus.list(ctx).size.toString(),
            "অনুমতির সিদ্ধান্ত (Permission Log)" to PermissionEngine.auditLog(ctx).size.toString()
        )
    }
}
