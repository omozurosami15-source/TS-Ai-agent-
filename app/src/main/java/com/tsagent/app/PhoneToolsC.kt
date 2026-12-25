package com.tsagent.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Blueprint 2.11 phone tools: launch an app by its name, set a timer, and daily routines (scheduled goals). */
object PhoneToolsC {
    /** Launchable apps whose name contains the text (case-insensitive). */
    fun findApps(ctx: Context, q: String): List<Pair<String, String>> {
        val w = q.trim().lowercase()
        val pm = ctx.packageManager
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launch, 0).map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .filter { w.isEmpty() || it.first.lowercase().contains(w) }.sortedBy { it.first }.take(40)
    }

    fun timerIntent(seconds: Int, label: String): Intent =
        Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceIn(1, 86400))
            .putExtra(AlarmClock.EXTRA_MESSAGE, label.take(60)).putExtra(AlarmClock.EXTRA_SKIP_UI, false)

    private fun routines(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString("routines", "[]")) } catch (e: Exception) { JSONArray() }
    private fun saveRoutines(ctx: Context, a: JSONArray) = Profiles.prefs(ctx).edit().putString("routines", a.toString()).apply()

    fun listRoutines(ctx: Context): List<JSONObject> = (0 until routines(ctx).length()).map { routines(ctx).getJSONObject(it) }

    /** Adds a daily routine at hour:minute that runs the goal. Arms its alarm. */
    fun addRoutine(ctx: Context, goal: String, hour: Int, minute: Int): String {
        val id = "r" + System.currentTimeMillis().toString(36)
        val a = routines(ctx)
        a.put(JSONObject().put("id", id).put("goal", goal.take(200)).put("h", hour).put("m", minute))
        saveRoutines(ctx, a)
        arm(ctx, id, hour, minute)
        return id
    }

    fun removeRoutine(ctx: Context, id: String) {
        val a = routines(ctx); val keep = JSONArray()
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") != id) keep.put(a.getJSONObject(i))
        saveRoutines(ctx, keep)
        ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, id))
    }

    /** On app start: every routine alarm is set again. */
    fun armAll(ctx: Context) { for (r in listRoutines(ctx)) arm(ctx, r.optString("id"), r.optInt("h"), r.optInt("m")) }

    private fun next(hour: Int, minute: Int): Long {
        val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    private fun pending(ctx: Context, id: String): PendingIntent =
        PendingIntent.getBroadcast(ctx, id.hashCode(), Intent(ctx, RoutineReceiver::class.java).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun arm(ctx: Context, id: String, h: Int, m: Int) {
        ctx.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(h, m), pending(ctx, id))
    }

    /** Runs a routine: its goal goes to the scheduler now, and tomorrow's alarm is set again. */
    fun fire(ctx: Context, id: String) {
        val r = listRoutines(ctx).firstOrNull { it.optString("id") == id } ?: return
        TaskScheduler.schedule(ctx, r.optString("goal"), System.currentTimeMillis() + 2000L, maxRetries = 2)
        arm(ctx, id, r.optInt("h"), r.optInt("m"))
    }
}

class RoutineReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        PhoneToolsC.fire(ctx, id)
    }
}
