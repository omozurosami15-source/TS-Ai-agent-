package com.tsagent.app

import android.content.Context
import org.json.JSONObject

/**
 * Batch 4 of the advanced list, done on the phone:
 * - Progress tracking: steps taken out of the 30-step limit, as a percentage.
 * - Result verification: a finished task is checked for at least one successful step; if none, it is marked doubtful.
 * - Self correction: a stuck task gets a clear next-try suggestion in its steps.
 */
object AdvancedFeatures {
    const val MAX_STEPS = 30

    /** Steps taken so far (result lines) for a task. */
    fun stepsOf(task: JSONObject): Int {
        val ev = task.optJSONArray("events") ?: return 0
        var n = 0
        for (i in 0 until ev.length()) if (ev.getJSONObject(i).optString("text").startsWith("result:")) n++
        return n
    }

    fun progressPercent(task: JSONObject): Int {
        if (task.optString("state") == "DONE") return 100
        return (stepsOf(task) * 100 / MAX_STEPS).coerceIn(0, 99)
    }

    /** After a finished run: verify it. Writes one line into the task's steps. */
    fun verify(ctx: Context, taskId: String) {
        val t = TaskEngine.list(ctx).firstOrNull { it.optString("id") == taskId } ?: return
        val ev = t.optJSONArray("events") ?: return
        var ok = 0; var fail = 0
        for (i in 0 until ev.length()) {
            val s = ev.getJSONObject(i).optString("text")
            if (s == "result: true") ok++ else if (s == "result: false") fail++
        }
        val note = when {
            ok == 0 && fail == 0 -> "যাচাই: কোনো ধাপ করা হয়নি, ফল নিশ্চিত নয়"
            ok == 0 -> "যাচাই: কোনো ধাপ সফল হয়নি, ফল সন্দেহজনক"
            else -> "যাচাই: $ok টি ধাপ সফল, $fail টি ব্যর্থ"
        }
        TaskEngine.event(ctx, taskId, note)
    }

    /** A stuck task gets a suggestion for the next try. */
    fun correctionNote(ctx: Context, taskId: String) {
        TaskEngine.event(ctx, taskId, "সংশোধন: অন্য কোনো উপাদান বেছে নিন, অথবা লক্ষ্যটি ছোট করে আবার চেষ্টা করুন")
    }
}
