package com.tsagent.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

/**
 * Step 4: background work and scheduling.
 * - Scheduled tasks: a goal and a time. Android alarms wake the app at that time and the agent runs the goal.
 * - Retries: a task that ends FAILED or STUCK is tried again later (1, 2, 4 minutes ...), up to its retry limit.
 * - Recovery: scheduled tasks are saved on the phone, so they survive a restart (the alarms are set again on start).
 * The agent needs the accessibility service on; without it the task fails and is retried later.
 */
object TaskScheduler {
    private const val KEY = "sched_tasks"
    private val lock = Any()

    private fun load(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(ctx: Context, a: JSONArray) = Profiles.prefs(ctx).edit().putString(KEY, a.toString()).apply()

    fun schedule(ctx: Context, goal: String, runAt: Long, maxRetries: Int = 2): String = synchronized(lock) {
        val id = "s" + System.currentTimeMillis().toString(36)
        val a = load(ctx)
        a.put(JSONObject().put("id", id).put("goal", goal.take(200)).put("runAt", runAt).put("retries", 0).put("max", maxRetries).put("state", "WAITING"))
        save(ctx, a)
        alarm(ctx, id, runAt)
        id
    }

    fun cancel(ctx: Context, id: String) = synchronized(lock) {
        val a = load(ctx); val keep = JSONArray()
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") != id) keep.put(a.getJSONObject(i))
        save(ctx, keep)
        ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, id))
    }

    fun list(ctx: Context): List<JSONObject> { val a = load(ctx); return (0 until a.length()).map { a.getJSONObject(it) } }

    /** Called on app start: sets the alarms again for everything still waiting (recovery after a restart). */
    fun restore(ctx: Context) {
        val now = System.currentTimeMillis()
        for (o in list(ctx)) if (o.optString("state") == "WAITING") alarm(ctx, o.optString("id"), maxOf(now + 5000, o.optLong("runAt")))
    }

    /** Called by the alarm: the task is due. Returns the goal to run, or null. */
    fun due(ctx: Context, id: String): JSONObject? = synchronized(lock) {
        val a = load(ctx)
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") == id) {
            val o = a.getJSONObject(i); o.put("state", "RUNNING"); save(ctx, a); return o
        }
        null
    }

    /** After a run: retry later if it failed and there are tries left. */
    fun afterRun(ctx: Context, id: String, goal: String, ok: Boolean) = synchronized(lock) {
        val a = load(ctx); val keep = JSONArray()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            if (o.optString("id") == id) {
                if (ok) { /* done: drop it */ }
                else if (o.optInt("retries") < o.optInt("max")) {
                    val n = o.optInt("retries") + 1
                    val next = System.currentTimeMillis() + 60_000L * (1L shl (n - 1))
                    o.put("retries", n).put("runAt", next).put("state", "WAITING")
                    keep.put(o); alarm(ctx, id, next)
                }
                // no tries left: the task stays out of the list; the task monitor still shows its final state
            } else keep.put(o)
        }
        save(ctx, keep)
    }

    /** A failed queued goal is scheduled again after one minute, with the same retry rule. */
    fun retryLater(ctx: Context, goal: String) { schedule(ctx, goal, System.currentTimeMillis() + 60_000L, maxRetries = 2) }

    private fun pending(ctx: Context, id: String): PendingIntent =
        PendingIntent.getBroadcast(ctx, id.hashCode(), Intent(ctx, ScheduledRunReceiver::class.java).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun alarm(ctx: Context, id: String, at: Long) {
        ctx.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx, id))
    }
}

/** Runs when a scheduled time arrives: starts the agent on the goal and watches the result. */
class ScheduledRunReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val task = TaskScheduler.due(ctx, id) ?: return
        val goal = task.optString("goal")
        Thread { ScheduledRunner.run(ctx, id, goal) }.start()
    }
}

/** Starts the agent for a scheduled goal, waits for its result, then retries or finishes. */
object ScheduledRunner {
    fun run(ctx: Context, id: String, goal: String) {
        val startedAt = System.currentTimeMillis()
        notify(ctx, "কাজ শুরু: " + goal.take(60))
        try {
            Agent(ctx.applicationContext) { msg -> notify(ctx, msg) }.start(goal)
        } catch (e: Exception) {
            TaskScheduler.afterRun(ctx, id, goal, ok = false); return
        }
        // wait for the agent's task to finish (up to 15 minutes)
        val deadline = System.currentTimeMillis() + 15 * 60_000L
        var state = ""
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(5000)
            val mine = TaskEngine.list(ctx).firstOrNull { it.optString("goal") == goal && it.optLong("created") >= startedAt }
            state = mine?.optString("state") ?: ""
            if (state == "DONE" || state == "FAILED" || state == "STUCK" || state == "CANCELLED") break
        }
        val ok = state == "DONE"
        notify(ctx, if (ok) "কাজ শেষ: " + goal.take(60) else "কাজটি হয়নি, আবার চেষ্টা হবে: " + goal.take(60))
        TaskScheduler.afterRun(ctx, id, goal, ok)
    }

    /** Runs one goal now and waits for its result. True when the agent finished it. */
    fun runOnce(ctx: Context, goal: String): Boolean {
        PermissionEngine.scheduledRun = true
        try { return runOnceInner(ctx, goal) } finally { PermissionEngine.scheduledRun = false }
    }

    private fun runOnceInner(ctx: Context, goal: String): Boolean {
        val startedAt = System.currentTimeMillis()
        notify(ctx, "কাজ শুরু: " + goal.take(60))
        try { Agent(ctx.applicationContext) { msg -> notify(ctx, msg) }.start(goal) } catch (e: Exception) { return false }
        val deadline = System.currentTimeMillis() + 15 * 60_000L
        var state = ""
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(5000)
            val mine = TaskEngine.list(ctx).firstOrNull { it.optString("goal") == goal && it.optLong("created") >= startedAt }
            state = mine?.optString("state") ?: ""
            if (state == "DONE" || state == "FAILED" || state == "STUCK" || state == "CANCELLED") break
        }
        val ok = state == "DONE"
        notify(ctx, if (ok) "কাজ শেষ: " + goal.take(60) else "কাজটি হয়নি: " + goal.take(60))
        return ok
    }

    private fun notify(ctx: Context, text: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("ts_tasks", "এজেন্টের কাজ", NotificationManager.IMPORTANCE_DEFAULT))
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, "ts_tasks") else Notification.Builder(ctx))
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("TS Agent").setContentText(text).setAutoCancel(true).build()
        nm.notify((System.currentTimeMillis() % 100000).toInt(), n)
    }
}
