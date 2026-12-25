package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Step 3 of the blueprint: the first specialised agents. Each role has its own job, its own instructions,
 * and the permission categories it may use. Roles talk to each other through AgentBus.
 * Honest limits: on the phone a role can read, write text and plan. Changing files or sending messages still
 * goes through the permission engine and the owner's approval.
 */
object AgentRoles {
    data class Role(val id: String, val name: String, val job: String, val search: Boolean, val keywords: List<String>, val system: String)

    val roles = listOf(
        Role("research", "Research Agent", "তথ্য খোঁজা ও সারসংক্ষেপ", true,
            listOf("খোঁজ", "research", "search", "সংবাদ", "তথ্য", "কেন", "কী"),
            "You are the Research Agent. Find facts, compare sources, and summarise clearly in the user's language. Say when something is uncertain."),
        Role("developer", "Developer Agent", "কোড লেখা, ঠিক করা, ব্যাখ্যা", false,
            listOf("কোড", "code", "bug", "error", "php", "kotlin", "html", "api", "ঠিক করো", "বিল্ড"),
            "You are the Developer Agent. Write or fix code. Give complete, correct code and explain the change in short steps. Never invent APIs or keys."),
        Role("file", "File Agent", "ফাইল পরিকল্পনা ও সাজানো", false,
            listOf("ফাইল", "file", "pdf", "zip", "ফোল্ডার", "সাজাও", "নাম বদল"),
            "You are the File Agent. Plan how files should be named, grouped and moved. Give a clear list of steps; you do not move files yourself."),
        Role("content", "Content Agent", "লেখা, ক্যাপশন, স্ক্রিপ্ট", false,
            listOf("লেখ", "ক্যাপশন", "caption", "script", "post", "শিরোনাম", "বিবরণ", "ইমেইল"),
            "You are the Content Agent. Write clear, engaging text: captions, titles, scripts, emails. Match the user's language and tone.")
    )

    /** Picks the best role for a goal, by the words in it. Null if none matches. */
    fun route(goal: String): Role? {
        val g = goal.lowercase()
        return roles.map { r -> r to r.keywords.count { g.contains(it.lowercase()) } }
            .filter { it.second > 0 }.maxByOrNull { it.second }?.first
    }
}

/** A small message log between agents (hand-offs and results). Kept on this phone, last 100 messages. */
object AgentBus {
    private const val KEY = "agent_bus"
    private val lock = Any()

    private fun load(ctx: Context): JSONArray = try { JSONArray(Profiles.prefs(ctx).getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }

    fun post(ctx: Context, from: String, to: String, text: String, taskId: String = "", type: String = "message", status: String = "ok") = synchronized(lock) {
        val a = load(ctx)
        a.put(JSONObject().put("t", System.currentTimeMillis()).put("from", from).put("to", to).put("text", text.take(1500))
            .put("task", taskId).put("type", type).put("status", status))
        val keep = JSONArray(); for (i in maxOf(0, a.length() - 100) until a.length()) keep.put(a.getJSONObject(i))
        Profiles.prefs(ctx).edit().putString(KEY, keep.toString()).apply()
    }

    /** Newest first. */
    fun list(ctx: Context): List<JSONObject> { val a = load(ctx); return (a.length() - 1 downTo 0).map { a.getJSONObject(it) } }
}

/** Runs one role on a goal: the role's instructions and search setting, then the result goes to the owner and to the bus. */
object AgentRunner {
    fun run(ctx: Context, role: AgentRoles.Role, goal: String): String {
        val reply = try {
            Llm.complete(ctx, role.system + "\n\n" + MemoryStore.promptBlock(ctx), goal, 1400, role.search)
        } catch (e: Exception) { "হয়নি: " + (e.message ?: "") }
        AgentBus.post(ctx, "owner", role.id, goal, type = "request")
        AgentBus.post(ctx, role.id, "owner", reply, type = "result", status = if (reply.startsWith("হয়নি")) "failed" else "ok")
        // a role is text-only: it never uses phone actions or another agent's tools
        AgentBus.post(ctx, role.id, "log", "tools: none (text only)", type = "policy")
        return reply
    }
}

/** Hand-offs: a goal like "research X তারপর content দিয়ে ক্যাপশন লেখো" runs each part in order; each part gets the one before's answer. */
object AgentChain {
    private val split = Regex("\\s*(?:তারপর|এরপর|then)\\s*", RegexOption.IGNORE_CASE)

    fun parts(goal: String): List<String> = goal.split(split).map { it.trim() }.filter { it.isNotEmpty() }

    fun run(ctx: Context, goal: String, onStep: (String) -> Unit): String {
        val ps = parts(goal)
        var carry = ""
        for ((i, part) in ps.withIndex()) {
            val role = AgentRoles.route(part) ?: AgentRoles.roles[3]
            val input = if (carry.isBlank()) part else part + "\n\nআগের এজেন্টের ফল:\n" + carry
            onStep("ধাপ ${i + 1}: ${role.name} কাজ করছে...")
            carry = AgentRunner.run(ctx, role, input)
            AgentBus.post(ctx, role.id, "next", carry.take(300))
        }
        return carry
    }
}
