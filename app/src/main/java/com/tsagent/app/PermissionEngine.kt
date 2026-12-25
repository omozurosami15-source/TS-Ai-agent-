package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Permission engine (step 1 of the agent plan).
 * Every phone action is put in a category. Each category has one level:
 *   AUTO  = the agent may do it on its own
 *   ASK   = the agent asks the owner first (a yes/no on screen); no answer = not done
 *   NEVER = the agent never does it
 * Every decision is written to an audit log (last 200), which the owner can read.
 */
object PermissionEngine {
    enum class Level { AUTO, ASK, NEVER }

    /** The categories the owner can set. */
    val categories = listOf(
        "READ" to "স্ক্রিন দেখা ও পড়া",
        "NAVIGATE" to "স্ক্রল, পেছনে যাওয়া, হোম",
        "INPUT" to "ট্যাপ করা",
        "TYPE" to "লেখা লেখা",
        "CHANGE" to "পাঠানো, মোছা, জমা দেওয়া, কল",
        "PHOTO" to "ছবি তোলা",
        "MONEY" to "টাকা, কেনাকাটা, পেমেন্ট",
        "SECURITY" to "পাসওয়ার্ড, OTP, অনুমতি বদলানো"
    )

    private val defaults = mapOf(
        "READ" to Level.AUTO, "NAVIGATE" to Level.AUTO, "INPUT" to Level.AUTO, "TYPE" to Level.ASK,
        "CHANGE" to Level.ASK, "PHOTO" to Level.ASK, "MONEY" to Level.NEVER, "SECURITY" to Level.NEVER
    )
    private const val POLICY = "perm_policy"
    private const val AUDIT = "perm_audit"

    fun level(ctx: Context, category: String): Level {
        val saved = try { JSONObject(Profiles.prefs(ctx).getString(POLICY, "{}")).optString(category) } catch (e: Exception) { "" }
        return saved.let { s -> Level.values().firstOrNull { it.name == s } } ?: defaults[category] ?: Level.ASK
    }

    fun setLevel(ctx: Context, category: String, level: Level) {
        val o = try { JSONObject(Profiles.prefs(ctx).getString(POLICY, "{}")) } catch (e: Exception) { JSONObject() }
        o.put(category, level.name)
        Profiles.prefs(ctx).edit().putString(POLICY, o.toString()).apply()
    }

    /** Puts an action into a category, using the action name and the words on the target. */
    fun classify(action: String, targetLabel: String): String {
        val t = targetLabel.lowercase()
        val money = listOf("pay", "buy", "checkout", "purchase", "bkash", "nagad", "rocket", "transfer", "send money", "কিনুন", "পেমেন্ট", "টাকা", "কেনা")
        val security = listOf("password", "otp", "pin", "passcode", "পাসওয়ার্ড", "ওটিপি", "পিন", "permission", "allow")
        val change = listOf("send", "submit", "delete", "remove", "call", "post", "save", "confirm", "পাঠাও", "পাঠান", "মুছ", "কল", "জমা", "সেভ")
        return when {
            money.any { t.contains(it) } -> "MONEY"
            security.any { t.contains(it) } -> "SECURITY"
            action == "type" -> "TYPE"
            change.any { t.contains(it) } -> "CHANGE"
            action == "tap" -> "INPUT"
            action == "take_photo" -> "PHOTO"
            action == "look_screen" -> "READ"
            action == "scroll" || action == "back" || action == "home" -> "NAVIGATE"
            else -> "INPUT"
        }
    }

    /**
     * Decide whether an action may run. ASK shows a yes/no on the screen and waits up to 45 seconds.
     * Runs on a background thread (the agent loop). Returns true only when the action is allowed.
     */
    /** Blueprint 10.1 autonomy level chosen by the owner: 0 chat only, 1 assisted, 2 supervised, 3 trusted, 4 scheduled. */
    /** True while a scheduled or queued run is acting (set by the scheduler, cleared after). */
    @Volatile var scheduledRun = false

    /** Blueprint 10.3 risk level of a category: low (auto), medium (review), high (explicit approval). */
    fun risk(category: String): String = when (category) {
        "READ", "NAVIGATE", "PHOTO" -> "কম (নিজে)"
        "INPUT", "TYPE" -> "মাঝারি (যাচাই)"
        "CHANGE", "MONEY", "SECURITY" -> "উচ্চ (স্পষ্ট অনুমতি)"
        else -> "মাঝারি"
    }

    fun autonomy(ctx: Context): Int = Profiles.prefs(ctx).getInt("autonomy_level", 2).coerceIn(0, 4)

    fun setAutonomy(ctx: Context, level: Int) = Profiles.prefs(ctx).edit().putInt("autonomy_level", level.coerceIn(0, 4)).apply()

    fun allow(ctx: Context, action: String, targetLabel: String, ask: (String, (Boolean) -> Unit) -> Unit): Boolean {
        val cat = classify(action, targetLabel)
        // level 0 and 1: no phone action at all (chat and planning only)
        if (autonomy(ctx) <= 1) { log(ctx, action, cat, Level.NEVER, false, targetLabel); return false }
        // level 4: only scheduled runs may act (with the category rules); an interactive run asks first
        if (autonomy(ctx) == 4 && !scheduledRun) { /* falls to the ASK branch below */ }
        // level 2 (and level 4 for interactive runs): every action is asked first, whatever its category
        val lvl = if (autonomy(ctx) == 2 || (autonomy(ctx) == 4 && !scheduledRun) || risk(cat).startsWith("উচ্চ")) (if (level(ctx, cat) == Level.NEVER) Level.NEVER else Level.ASK) else level(ctx, cat)
        val result: Boolean = when (lvl) {
            Level.AUTO -> true
            Level.NEVER -> false
            Level.ASK -> {
                val latch = CountDownLatch(1)
                var answer = false
                val task = Agent.currentTask
                if (task.isNotBlank()) TaskEngine.set(ctx, task, TaskEngine.State.WAITING_APPROVAL, note = "waiting for approval: $action $targetLabel")
                Notices.show(ctx, "অনুমোদন দরকার: $action $targetLabel")
                ask("এই কাজটি করবো? ($action: $targetLabel)") { yes -> answer = yes; latch.countDown() }
                val got = latch.await(45, TimeUnit.SECONDS) && answer
                if (task.isNotBlank()) TaskEngine.set(ctx, task, TaskEngine.State.RUNNING, note = if (got) "approved" else "not approved")
                got
            }
        }
        log(ctx, action, cat, lvl, result, targetLabel)
        return result
    }

    private fun log(ctx: Context, action: String, cat: String, lvl: Level, allowed: Boolean, target: String) {
        val a = try { JSONArray(Profiles.prefs(ctx).getString(AUDIT, "[]")) } catch (e: Exception) { JSONArray() }
        a.put(JSONObject().put("t", System.currentTimeMillis()).put("action", action).put("category", cat)
            .put("level", lvl.name).put("allowed", allowed).put("target", target.take(60)))
        val keep = JSONArray()
        for (i in maxOf(0, a.length() - 200) until a.length()) keep.put(a.getJSONObject(i))
        Profiles.prefs(ctx).edit().putString(AUDIT, keep.toString()).apply()
    }

    /** Newest first. */
    fun auditLog(ctx: Context): List<JSONObject> {
        val a = try { JSONArray(Profiles.prefs(ctx).getString(AUDIT, "[]")) } catch (e: Exception) { JSONArray() }
        return (a.length() - 1 downTo 0).map { a.getJSONObject(it) }
    }
}
