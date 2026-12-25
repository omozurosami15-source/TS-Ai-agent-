package com.tsagent.app

import android.content.Context

/** Blueprint 6.1 tool registry for the phone's actions. A switched-off tool is never used by the agent. */
object ToolRegistry {
    data class Tool(val id: String, val name: String, val category: String, val level: String)

    val tools = listOf(
        Tool("tap", "ট্যাপ", "Phone", "INPUT"),
        Tool("type", "লেখা", "Phone", "TYPE"),
        Tool("long_press", "লম্বা চাপ", "Phone", "INPUT"),
        Tool("scroll", "স্ক্রল", "Browser", "NAVIGATE"),
        Tool("swipe", "স্বাইপ", "Browser", "NAVIGATE"),
        Tool("back", "পেছনে যাওয়া", "Phone", "NAVIGATE"),
        Tool("home", "হোম", "Phone", "NAVIGATE"),
        Tool("recents", "সাম্প্রতিক অ্যাপ", "Phone", "NAVIGATE"),
        Tool("notifications", "নোটিফিকেশন প্যানেল", "Phone", "NAVIGATE"),
        Tool("open_app", "অ্যাপ খোলা", "Phone", "INPUT"),
        Tool("n8n", "n8n অটোমেশন (বাইরের ওয়ার্কফ্লো)", "Integration", "CHANGE")
    )

    fun enabled(ctx: Context, id: String): Boolean = Profiles.prefs(ctx).getBoolean("tool_on_$id", true)

    fun setEnabled(ctx: Context, id: String, on: Boolean) = Profiles.prefs(ctx).edit().putBoolean("tool_on_$id", on).apply()
}
