package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

/** Agent Studio: custom agents, skills, agent teams, the marketplace, and the offline switch. */
class AgentStudioActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private val amber = Theme.A
    private var tab = "agents"
    private var result: String? = null
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Agent Studio", "Build your own AI agent and add skills.", { finish() }))
        val cards = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        cards.addView(TextView(this).apply {
            text = "+\nCreate\nNew Agent"; textSize = 15f; gravity = android.view.Gravity.CENTER; setTextColor(Theme.G); setTypeface(typeface, android.graphics.Typeface.BOLD)
            background = AppUi.card(this@AgentStudioActivity, radius = 18)
        }, LinearLayout.LayoutParams(0, dp(150), 1f).apply { setMargins(0, 0, dp(8), 0) })
        val robot = android.widget.ImageView(this).apply {
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            val bmp = try { assets.open("icons/agent.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
            if (bmp != null) setImageBitmap(bmp)
        }
        cards.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER
            background = AppUi.card(this@AgentStudioActivity, radius = 18)
            addView(robot, LinearLayout.LayoutParams(dp(70), dp(70)))
            addView(TextView(this@AgentStudioActivity).apply { text = "TS Agent"; textSize = 14f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD); gravity = android.view.Gravity.CENTER })
            addView(TextView(this@AgentStudioActivity).apply { text = "● Active"; textSize = 11f; setTextColor(Theme.G); gravity = android.view.Gravity.CENTER })
        }, LinearLayout.LayoutParams(0, dp(150), 1f))
        col.addView(cards, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(text("Build your own agents and skills, chain them into teams, or add a ready agent. Everything is saved on this phone.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })
        col.addView(button(if (AgentStudio.offline(this)) "OFFLINE MODE: ON (AI paused, phone tools still work) — tap to turn off" else "OFFLINE MODE: OFF — tap to pause AI", if (AgentStudio.offline(this)) amber else green) {
            AgentStudio.setOffline(this, !AgentStudio.offline(this)); draw()
        })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in listOf("agents" to "AGENTS", "skills" to "SKILLS", "teams" to "TEAMS", "market" to "MARKET")) {
            row.addView(text(label, 11f, if (tab == k) Color.BLACK else green, true).apply {
                gravity = Gravity.CENTER; setPadding(dp(4), dp(10), dp(4), dp(10)); background = box(green, if (tab == k) green else Theme.PANEL)
                setOnClickListener { tab = k; result = null; draw() }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(10), dp(2), 0) })
        }
        col.addView(row)
        when (tab) { "agents" -> agents(); "skills" -> skills(); "teams" -> teams(); "market" -> market() }
        result?.let { r -> col.addView(label("RESULT")); col.addView(card(r) { }) }
    }

    private fun agents() {
        col.addView(label("NEW AGENT"))
        val name = field("agent name", ""); val ins = field("what this agent does (its instructions)", "", 3)
        col.addView(name); col.addView(ins)
        col.addView(button("SAVE AGENT", green) { save("ag_agents", name, ins) })
        col.addView(label("YOUR AGENTS (tap to test)"))
        val list = AgentStudio.objs(this, "ag_agents")
        if (list.isEmpty()) col.addView(text("No agents yet. Add one above or from MARKET.", 12f, 0xFF6F8577.toInt()))
        for (a in list) {
            col.addView(card("${a.optString("name")}\n${a.optString("instructions").take(160)}") { testAgent(a.optString("name")) })
            col.addView(button("DELETE " + a.optString("name"), Theme.RED) { deleteNamed("ag_agents", a.optString("name")) })
        }
        col.addView(label("TEST INPUT"))
        val input = field("text to give the agent", "", 2)
        col.addView(input)
        col.addView(button("RUN ON THIS TEXT (first agent in the list)", cyan) {
            val first = AgentStudio.objs(this, "ag_agents").firstOrNull() ?: return@button toast("Add an agent first")
            runAsync(listOf(first.optString("name") to first.optString("instructions")), input.text.toString())
        })
    }

    private var testName: String? = null
    private fun testAgent(name: String) { testName = name; toast("Give the text in the box above, then tap RUN") }

    /** Ready skills, written the way the main AI works: plan, do, check, then the result in plain steps. */
    private val presetSkills = listOf(
        "ওয়েবসাইট বানানো" to "একটি সম্পূর্ণ, রেসপন্সিভ ওয়েবসাইট বানাও। ধাপ: ১) প্রয়োজন বুঝে নাও ২) পেজের তালিকা দাও ৩) প্রতিটি ফাইল সম্পূর্ণ কোডে লেখো ৪) শেষে একটি পরীক্ষার তালিকা দাও।",
        "ডিজাইন" to "একটি ডিজাইন তৈরি করো: রং, ফন্ট, স্পেসিং ও পেজের গঠন দাও। শেষে কেন এই ডিজাইন কাজ করবে তা দুই লাইনে বলো।",
        "SEO" to "দেওয়া লেখার জন্য SEO করো: একটি শিরোনাম, মেটা বর্ণনা, মূল শব্দ ৫টি, এবং উন্নতির ৩টি পরামর্শ দাও।",
        "কোড পরীক্ষা" to "দেওয়া কোডের ভুল খুঁজে বের করো। প্রতিটা ভুলের কারণ ও ঠিক করা কোড দাও। শেষে একটি ছোট পরীক্ষার ধাপ লেখো।",
        "রিল/টিকটক স্ক্রিপ্ট" to "একটি ছোট ভিডিওর স্ক্রিপ্ট লেখো: ১) প্রথম ৩ সেকেন্ডের আকর্ষণীয় হুক ২) প্রতিটা দৃশ্যের জন্য: কী দেখাবে, স্ক্রিনের লেখা (ছোট, বড় অক্ষরে), ভয়েসের কথা ৩) শেষে একটি পরিষ্কার কল-টু-অ্যাকশন (যেমন: কমেন্ট করুন, সেভ করে রাখুন) ৪) ৫টি হ্যাশট্যাগ। ভাষা বাংলা, সংখ্যাগুলো বড় ও স্পষ্ট করে লেখো।"
    )

    private fun presetRow() {
        col.addView(label("READY SKILLS (tap to send to the chat)"))
        for ((name, prompt) in presetSkills) col.addView(button(name, Theme.G) {
            startActivity(android.content.Intent(this, ChatPageActivity::class.java).putExtra("prefill", prompt))
        })
    }

    private fun skills() {
        presetRow()
        col.addView(label("NEW SKILL (steps run in order)"))
        val name = field("skill name", ""); val steps = field("one step per line, e.g. summarize the text\\ntranslate it to Bangla", "", 4)
        col.addView(name); col.addView(steps)
        col.addView(button("SAVE SKILL", green) {
            val lines = steps.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (name.text.toString().isBlank() || lines.isEmpty()) return@button toast("Write a name and at least one step")
            val a = AgentStudio.list(this, "ag_skills")
            a.put(JSONObject().put("name", name.text.toString().trim()).put("steps", JSONArray(lines)))
            AgentStudio.save(this, "ag_skills", a); toast("Saved"); draw()
        })
        col.addView(label("YOUR SKILLS"))
        val list = AgentStudio.objs(this, "ag_skills")
        if (list.isEmpty()) col.addView(text("No skills yet.", 12f, 0xFF6F8577.toInt()))
        for (s in list) {
            col.addView(card("${s.optString("name")}  (${s.optJSONArray("steps")?.length() ?: 0} steps)") { runSkill(s) })
            col.addView(button("DELETE " + s.optString("name"), Theme.RED) { deleteNamed("ag_skills", s.optString("name")) })
        }
        col.addView(label("TEST INPUT (tap a skill above to run it on this text)"))
        skillInput = field("text to give the skill", "", 2)
        col.addView(skillInput)
    }

    private var skillInput: EditText? = null
    private fun runSkill(s: JSONObject) {
        val text = skillInput?.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return toast("Type the text in the box first")
        val steps = s.optJSONArray("steps") ?: return
        // a step is run as an agent with that instruction
        val agents = (0 until steps.length()).map { "Step ${it + 1}" to steps.getString(it) }
        runAsync(agents, text)
    }

    private fun teams() {
        col.addView(label("NEW TEAM (agents run one after another)"))
        val name = field("team name", ""); val members = field("agent names, one per line, in order", "", 3)
        col.addView(name); col.addView(members)
        col.addView(button("SAVE TEAM", green) {
            val lines = members.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (name.text.toString().isBlank() || lines.isEmpty()) return@button toast("Write a name and at least one agent")
            val missing = lines.filter { AgentStudio.agentByName(this, it) == null }
            if (missing.isNotEmpty()) return@button toast("Unknown agent: " + missing.first())
            val a = AgentStudio.list(this, "ag_teams")
            a.put(JSONObject().put("name", name.text.toString().trim()).put("agents", JSONArray(lines)))
            AgentStudio.save(this, "ag_teams", a); toast("Saved"); draw()
        })
        col.addView(label("YOUR TEAMS"))
        val list = AgentStudio.objs(this, "ag_teams")
        if (list.isEmpty()) col.addView(text("No teams yet.", 12f, 0xFF6F8577.toInt()))
        for (t in list) {
            col.addView(card("${t.optString("name")}  (${t.optJSONArray("agents")?.length() ?: 0} agents)") { runTeam(t) })
            col.addView(button("DELETE " + t.optString("name"), Theme.RED) { deleteNamed("ag_teams", t.optString("name")) })
        }
        col.addView(label("TEST INPUT (tap a team above to run it on this text)"))
        teamInput = field("text to give the team", "", 2)
        col.addView(teamInput)
    }

    private var teamInput: EditText? = null
    private fun runTeam(t: JSONObject) {
        val text = teamInput?.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return toast("Type the text in the box first")
        val arr = t.optJSONArray("agents") ?: return
        val agents = (0 until arr.length()).mapNotNull { AgentStudio.agentByName(this, arr.getString(it)) }
        runAsync(agents, text)
    }

    private fun market() {
        col.addView(label("READY AGENTS (add with one tap)"))
        for ((name, ins) in AgentStudio.marketplace) {
            col.addView(card("$name\n${ins.take(140)}") {})
            col.addView(button("ADD $name", cyan) {
                val a = AgentStudio.list(this, "ag_agents")
                for (i in 0 until a.length()) if (a.getJSONObject(i).optString("name") == name) return@button toast("Already added")
                a.put(JSONObject().put("name", name).put("instructions", ins)); AgentStudio.save(this, "ag_agents", a)
                toast("Added: $name"); tab = "agents"; draw()
            })
        }
    }

    /** Runs a chain on a background thread and shows the result on this page. */
    private fun runAsync(agents: List<Pair<String, String>>, input: String) {
        if (agents.isEmpty()) return toast("Nothing to run")
        result = "Running..."; draw()
        Thread {
            val out = try { AgentStudio.runChain(this, agents, input) } catch (e: Exception) { "Failed: " + (e.message ?: "") }
            runOnUiThread { result = out; draw() }
        }.start()
    }

    private fun save(key: String, name: EditText, ins: EditText) {
        if (name.text.toString().isBlank() || ins.text.toString().isBlank()) return toast("Write a name and the instructions")
        val a = AgentStudio.list(this, key)
        a.put(JSONObject().put("name", name.text.toString().trim()).put("instructions", ins.text.toString().trim()))
        AgentStudio.save(this, key, a); toast("Saved"); draw()
    }

    private fun deleteNamed(key: String, name: String) {
        val a = AgentStudio.list(this, key); val keep = JSONArray()
        for (i in 0 until a.length()) if (a.getJSONObject(i).optString("name") != name) keep.put(a.getJSONObject(i))
        AgentStudio.save(this, key, keep); toast("Deleted"); draw()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String, onTap: () -> Unit) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun field(hint: String, value: String, lines: Int = 1) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f; minLines = lines
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
}
