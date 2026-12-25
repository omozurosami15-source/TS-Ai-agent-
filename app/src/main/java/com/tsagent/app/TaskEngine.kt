package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Task engine (step 2 of the agent plan).
 * Every goal the agent takes is a task. A task has a state (QUEUED, RUNNING, DONE, FAILED, STUCK, CANCELLED),
 * a retry count, and a short list of events (start, each step, result). The last 50 tasks are kept on this phone.
 * The task page reads this list and refreshes while a task runs.
 */
object TaskEngine {
    enum class State { QUEUED, PLANNING, RUNNING, WAITING_APPROVAL, VERIFYING, DONE, FAILED, STUCK, CANCELLED }

    private const val KEY = "task_engine"
    private const val MAX = 50
    private val lock = Any()

    private fun load(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(ctx: Context, a: JSONArray) = Profiles.prefs(ctx).edit().putString(KEY, a.toString()).apply()

    /** Starts a new task and returns its id. */
    fun begin(ctx: Context, goal: String): String = synchronized(lock) {
        val id = "t" + System.currentTimeMillis().toString(36)
        val a = load(ctx)
        val seq = Profiles.prefs(ctx).getInt("task_seq", 0) + 1
        Profiles.prefs(ctx).edit().putInt("task_seq", seq).apply()
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        a.put(JSONObject().put("id", id).put("display", "TASK-%d-%05d".format(year, seq)).put("goal", goal.take(200)).put("state", State.RUNNING.name)
            .put("retries", 0).put("created", System.currentTimeMillis()).put("updated", System.currentTimeMillis())
            .put("events", JSONArray().put(event("started"))))
        trim(a); save(ctx, a); id
    }

    /** Adds a line to the task's event list (for example: a step, a retry, a result). */
    fun event(ctx: Context, id: String, text: String) = synchronized(lock) {
        val a = load(ctx)
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") == id) {
            val o = a.getJSONObject(i)
            val ev = o.optJSONArray("events") ?: JSONArray()
            ev.put(event(text)); if (ev.length() > 80) { val k = JSONArray(); for (j in ev.length() - 80 until ev.length()) k.put(ev.getJSONObject(j)); o.put("events", k) } else o.put("events", ev)
            o.put("updated", System.currentTimeMillis())
        }
        save(ctx, a)
    }

    /** Changes the state of a task, and counts a retry when asked. */
    fun set(ctx: Context, id: String, state: State, retry: Boolean = false, note: String = "") = synchronized(lock) {
        val a = load(ctx)
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("id") == id) {
            val o = a.getJSONObject(i)
            o.put("state", state.name).put("updated", System.currentTimeMillis())
            if (retry) o.put("retries", o.optInt("retries") + 1)
            if (note.isNotBlank()) { val ev = o.optJSONArray("events") ?: JSONArray(); ev.put(event(note)); o.put("events", ev) }
        }
        save(ctx, a)
    }

    /** Newest first. */
    fun list(ctx: Context): List<JSONObject> {
        val a = load(ctx)
        return (a.length() - 1 downTo 0).map { a.getJSONObject(it) }
    }

    fun clear(ctx: Context) = save(ctx, JSONArray())

    /** Blueprint 4.1 lifecycle stage of a task, from its state and steps. */
    fun lifecycleStage(task: JSONObject): String {
        val s = task.optString("state")
        val hasSteps = AdvancedFeatures.stepsOf(task) > 0
        return when (s) {
            "QUEUED" -> "Input"
            "PLANNING" -> "Plan"
            "WAITING_APPROVAL" -> "Monitor (অনুমোদনের অপেক্ষায়)"
            "RUNNING" -> if (hasSteps) "Execute" else "Plan"
            "VERIFYING" -> "Verify"
            "DONE" -> "Deliver"
            "FAILED", "STUCK" -> "Retry"
            "CANCELLED" -> "Archive"
            else -> s
        }
    }

    /** Blueprint 2.3: the task's display id, e.g. TASK-2026-00001 (older tasks show TASK-LEGACY). */
    fun displayId(task: JSONObject): String = task.optString("display").ifBlank { "TASK-LEGACY" }

    /** The state as shown to the owner (blueprint names). */
    fun statusLabel(state: String): String = when (state) {
        "QUEUED" -> "Pending"; "PLANNING" -> "Planning"; "RUNNING" -> "Running"; "WAITING_APPROVAL" -> "Waiting Approval"
        "VERIFYING" -> "Verifying"; "DONE" -> "Completed"; "FAILED" -> "Failed"; "STUCK" -> "Failed (stuck)"; "CANCELLED" -> "Cancelled"; else -> state
    }

    /** Final report for one task: id, goal, status, every step and the verification line. */
    fun finalReport(task: JSONObject): String = buildString {
        appendLine(displayId(task))
        appendLine("Goal: " + task.optString("goal"))
        appendLine("Status: " + statusLabel(task.optString("state")) + " (" + AdvancedFeatures.progressPercent(task) + "%)")
        appendLine("Retries: " + task.optInt("retries"))
        appendLine("Steps:")
        val ev = task.optJSONArray("events")
        if (ev != null) for (i in 0 until ev.length()) appendLine("  - " + ev.getJSONObject(i).optString("text"))
    }

    private fun event(text: String): JSONObject = JSONObject().put("t", System.currentTimeMillis()).put("text", text.take(160))

    private fun trim(a: JSONArray) {
        if (a.length() <= MAX) return
        val k = JSONArray(); for (i in a.length() - MAX until a.length()) k.put(a.getJSONObject(i))
        while (a.length() > 0) a.remove(0)
        for (i in 0 until k.length()) a.put(k.getJSONObject(i))
    }
}
