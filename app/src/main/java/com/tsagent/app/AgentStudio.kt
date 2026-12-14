package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Agent Studio data: your custom agents (a name and instructions), skills (ordered steps), teams (agents run one after another),
 * the offline switch, and a built-in marketplace of ready agents you can add with one tap. Everything is stored on this phone.
 */
object AgentStudio {
    private fun p(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    fun list(ctx: Context, key: String): JSONArray = try { JSONArray(p(ctx).getString(key, "[]")) } catch (e: Exception) { JSONArray() }
    fun save(ctx: Context, key: String, a: JSONArray) { p(ctx).edit().putString(key, a.toString()).apply() }
    fun objs(ctx: Context, key: String): List<JSONObject> { val a = list(ctx, key); return (0 until a.length()).map { a.getJSONObject(it) } }

    fun offline(ctx: Context) = p(ctx).getBoolean("offline_mode", false)
    fun setOffline(ctx: Context, on: Boolean) { p(ctx).edit().putBoolean("offline_mode", on).apply() }

    /** Built-in ready agents. Adding one copies it into your custom agents. */
    val marketplace = listOf(
        "Translator" to "Translate the user's text between Bangla and English. Keep the meaning, return only the translation.",
        "Summarizer" to "Summarize the text in the same language as the text: key points, then a short conclusion. Plain text.",
        "Sales writer" to "Write a short, friendly sales message for the product described. Include price only if given. Two to four sentences.",
        "Customer support" to "Answer the customer politely using only the facts given. If unsure, say the owner will reply soon.",
        "Code helper" to "Write clean, working code for the request. Give the code in one fenced block, then two short lines of explanation.",
        "Social post writer" to "Write a short social media post for the topic. Friendly tone, one call to action, up to three hashtags."
    )

    /** Runs the agents one after another. Each agent gets the previous agent's output. Returns the final output. */
    fun runChain(ctx: Context, agents: List<Pair<String, String>>, input: String): String {
        if (offline(ctx)) return "Offline mode is on. Turn it off to use AI agents."
        var text = input
        for ((name, instructions) in agents) {
            text = Llm.complete(ctx, "[AGENT: $name]\n$instructions\nWrite only the result.", text, 1200, false).trim()
            if (text.startsWith("Not available") || text.startsWith("ERROR")) return "$name failed: $text"
        }
        return text
    }

    fun agentByName(ctx: Context, name: String): Pair<String, String>? =
        objs(ctx, "ag_agents").firstOrNull { it.optString("name") == name }?.let { it.optString("name") to it.optString("instructions") }
}
