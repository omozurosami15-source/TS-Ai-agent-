package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

/**
 * Task queue (step 4): goals wait in order and run one after another on a single background worker.
 * Each goal runs through the same path as a scheduled task (ScheduledRunner), so it gets the same
 * monitoring and retries. The queue survives a restart: anything not finished is started again.
 */
object TaskQueue {
    private const val KEY = "run_queue"
    private val lock = Any()
    /** How many queued goals run at the same time (owner setting "parallel_work", default 2, at least 1). */
    private val pool = Executors.newFixedThreadPool(4)
    @Volatile private var active = 0

    private fun load(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(ctx: Context, a: JSONArray) = Profiles.prefs(ctx).edit().putString(KEY, a.toString()).apply()

    /** Adds a goal. If dependsOn is an id of a queued goal, this goal waits until that one finishes successfully. */
    fun add(ctx: Context, goal: String, dependsOn: String = ""): String = synchronized(lock) {
        val id = "q" + System.currentTimeMillis().toString(36)
        val a = load(ctx)
        a.put(JSONObject().put("id", id).put("goal", goal.take(200)).put("state", "WAITING").put("dep", dependsOn))
        save(ctx, a)
        kick(ctx)
        id
    }

    fun list(ctx: Context): List<JSONObject> { val a = load(ctx); return (0 until a.length()).map { a.getJSONObject(it) } }

    fun remove(ctx: Context, id: String) = synchronized(lock) {
        val a = load(ctx); val keep = JSONArray()
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") != id) keep.put(a.getJSONObject(i))
        save(ctx, keep)
    }

    /** On app start: anything left in the queue starts again, in order. */
    fun restore(ctx: Context) { if (list(ctx).isNotEmpty()) kick(ctx) }

    private fun kick(ctx: Context) {
        if (paused(ctx)) return
        val limit = Profiles.prefs(ctx).getInt("parallel_work", 2).coerceIn(1, 4)
        while (true) {
            val next = synchronized(lock) {
                if (active >= limit) return
                val waiting = list(ctx).filter { it.optString("state") == "WAITING" }
                val doneIds = Profiles.prefs(ctx).getStringSet("queue_done", emptySet()) ?: emptySet()
                val failedIds = Profiles.prefs(ctx).getStringSet("queue_failed", emptySet()) ?: emptySet()
                // a goal whose dependency failed is blocked and removed, with a note in the task list
                for (b in waiting.filter { deps(it).any { d -> d in failedIds } }) {
                    remove(ctx, b.optString("id")); markFailed(ctx, b.optString("id"))
                }
                val w = list(ctx).filter { it.optString("state") == "WAITING" }
                    .firstOrNull { deps(it).all { d -> d in doneIds } } ?: return
                update(ctx, w.optString("id"), "RUNNING")
                active++
                w
            }
            pool.execute {
                val id = next.optString("id"); val goal = next.optString("goal")
                val ok = try { ScheduledRunner.runOnce(ctx, goal) } catch (e: Exception) { false }
                synchronized(lock) {
                    remove(ctx, id); active--
                    val key = if (ok) "queue_done" else "queue_failed"
                    val set = (Profiles.prefs(ctx).getStringSet(key, emptySet()) ?: emptySet()).toMutableSet()
                    set.add(id); Profiles.prefs(ctx).edit().putStringSet(key, set).apply()
                }
                if (!ok) TaskScheduler.retryLater(ctx, goal)
                kick(ctx)
            }
        }
    }

    fun paused(ctx: Context): Boolean = Profiles.prefs(ctx).getBoolean("queue_paused", false)

    /** Pause: no new queued goal starts until resumed. Running goals finish. */
    fun setPaused(ctx: Context, on: Boolean) {
        Profiles.prefs(ctx).edit().putBoolean("queue_paused", on).apply()
        if (!on) kick(ctx)
    }

    /** The ids this goal waits for (may be empty). */
    fun deps(task: JSONObject): List<String> = task.optString("dep").split(",").map { it.trim() }.filter { it.isNotEmpty() }

    private fun markFailed(ctx: Context, id: String) {
        val set = (Profiles.prefs(ctx).getStringSet("queue_failed", emptySet()) ?: emptySet()).toMutableSet()
        set.add(id); Profiles.prefs(ctx).edit().putStringSet("queue_failed", set).apply()
    }

    private fun update(ctx: Context, id: String, state: String) {
        val a = load(ctx)
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") == id) a.getJSONObject(i).put("state", state)
        save(ctx, a)
    }
}
