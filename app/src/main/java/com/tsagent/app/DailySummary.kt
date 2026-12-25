package com.tsagent.app

import android.content.Context

/** Daily summary: one text with the state of the agent's tasks, queue, schedules and saved memory. */
object DailySummary {
    /** Weekly summary: the last 7 days of agent tasks and notes, with the reminders still to come. */
    fun weekly(ctx: Context): String {
        val since = System.currentTimeMillis() - 7L * 86_400_000L
        val tasks = TaskEngine.list(ctx).filter { it.optLong("created") >= since }
        val done = tasks.count { it.optString("state") == "DONE" }
        val failed = tasks.count { it.optString("state") == "FAILED" || it.optString("state") == "STUCK" }
        val notes = try { org.json.JSONArray(Profiles.prefs(ctx).getString("notes_v2", "[]")) } catch (e: Exception) { org.json.JSONArray() }
        var newNotes = 0
        for (i in 0 until notes.length()) if (notes.getJSONObject(i).optLong("at") >= since) newNotes++
        return buildString {
            appendLine("এই সপ্তাহের সারসংক্ষেপ")
            appendLine("এজেন্টের কাজ: ${tasks.size} · শেষ $done · ব্যর্থ $failed")
            appendLine("নতুন নোট: $newNotes")
            appendLine("আসন্ন রিমাইন্ডার: ${TaskScheduler.list(ctx).size}")
        }
    }

    fun text(ctx: Context): String {
        val tasks = TaskEngine.list(ctx)
        val by = tasks.groupingBy { it.optString("state") }.eachCount()
        return buildString {
            appendLine("আজকের সারসংক্ষেপ")
            appendLine("এজেন্টের কাজ: মোট ${tasks.size} · শেষ ${by["DONE"] ?: 0} · ব্যর্থ ${by["FAILED"] ?: 0} · আটকেছে ${by["STUCK"] ?: 0} · চলছে ${by["RUNNING"] ?: 0}")
            appendLine("সারিতে অপেক্ষায়: ${TaskQueue.list(ctx).size}")
            appendLine("নির্ধারিত কাজ: ${TaskScheduler.list(ctx).size}")
            appendLine("সেভ করা মেমোরি: ${MemoryStore.list(ctx).size}")
            appendLine("সমস্যার লগ: " + (if (ProblemLog.summary(ctx).isBlank()) "কিছু নেই" else "আছে (অ্যাডমিন ড্যাশবোর্ডে দেখুন)"))
        }
    }
}
