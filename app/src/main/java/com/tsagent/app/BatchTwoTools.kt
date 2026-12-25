package com.tsagent.app

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Batch 2 of the codeable list: alarm, clipboard search and clear, notes export, reminders, task list CSV. */
object BatchTwoTools {
    private fun arr(ctx: Context, key: String): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString(key, "[]")) } catch (e: Exception) { JSONArray() }

    /** An intent that sets an alarm in the phone's clock app. Hour and minute are 0-23 and 0-59. */
    fun alarmIntent(hour: Int, minute: Int, label: String): Intent =
        Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, hour).putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label.take(60)).putExtra(AlarmClock.EXTRA_SKIP_UI, false)

    /** Clipboard items that contain the words (newest first). */
    fun clipSearch(ctx: Context, q: String): List<String> {
        val w = q.trim().lowercase()
        val a = arr(ctx, "clip_hist")
        return (a.length() - 1 downTo 0).map { a.opt(it).toString() }.filter { w.isEmpty() || it.lowercase().contains(w) }.take(40)
    }

    fun clipClear(ctx: Context) = Profiles.prefs(ctx).edit().putString("clip_hist", "[]").apply()

    /** All notes as one text file in Downloads/TS Agent. Returns the file name. */
    fun exportNotes(ctx: Context): String {
        val a = arr(ctx, "notes_v2")
        val text = buildString {
            for (i in 0 until a.length()) {
                val n = a.getJSONObject(i)
                appendLine("== " + n.optString("title").ifBlank { "Note" })
                appendLine(n.optString("body"))
                appendLine()
            }
        }
        val name = "notes-${System.currentTimeMillis() / 1000}.txt"
        FileOut.save(ctx, name, text.toByteArray(Charsets.UTF_8))
        return name
    }

    /** Upcoming reminders from the scheduled tasks (next first). */
    fun upcomingReminders(ctx: Context): List<String> {
        val fmt = java.text.SimpleDateFormat("d MMM, h:mm a", java.util.Locale.US)
        return TaskScheduler.list(ctx).sortedBy { it.optLong("runAt") }.map { fmt.format(java.util.Date(it.optLong("runAt"))) + "  " + it.optString("goal") }
    }

    /** The task list as CSV (task text and done). Returns the file name. */
    fun exportTasksCsv(ctx: Context): String {
        val a = arr(ctx, "task_list")
        val sb = StringBuilder("\uFEFFtask,done\n")
        for (i in 0 until a.length()) {
            val t = a.getJSONObject(i)
            sb.append('"').append(t.optString("t").replace("\"", "\"\"")).append("\",").append(t.optBoolean("done")).append('\n')
        }
        val name = "tasks-${System.currentTimeMillis() / 1000}.csv"
        FileOut.save(ctx, name, sb.toString().toByteArray(Charsets.UTF_8))
        return name
    }
}
