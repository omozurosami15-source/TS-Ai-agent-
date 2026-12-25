package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The agents: four roles, a goal box that sends the goal to the right role, the answer, and the message log. */
class AgentRolesActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var goal: EditText
    private lateinit var out: TextView
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "AI এজেন্টরা", "একটা কাজ লিখুন, সবচেয়ে উপযুক্ত এজেন্ট উত্তর দেবে।", { finish() }))
        for (r in AgentRoles.roles) col.addView(TextView(this).apply {
            text = r.name + "  ·  " + r.job; textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8))
            background = AppUi.card(this@AgentRolesActivity, radius = 12)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        goal = EditText(this).apply { hint = "যেমন: এই বিষয়ে তথ্য খুঁজে সারসংক্ষেপ দাও"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 3; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@AgentRolesActivity, radius = 16) }
        col.addView(goal, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "পাঠাও") {
            val g = goal.text.toString().trim(); if (g.isEmpty()) return@solid
            if (AgentChain.parts(g).size > 1) {
                out.text = "চেইন চলছে..."
                Thread { val r = AgentChain.run(this, g) { s -> main.post { out.text = s } }; main.post { out.text = "শেষ ফল:\n\n" + r } }.start()
            } else {
                val role = AgentRoles.route(g) ?: AgentRoles.roles[3]
                out.text = role.name + " কাজ করছে..."
                Thread { val r = AgentRunner.run(this, role, g); main.post { out.text = role.name + ":\n\n" + r } }.start()
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@AgentRolesActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(TextView(this).apply { text = "এজেন্টদের মধ্যে বার্তা"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val bus = AgentBus.list(this)
        if (bus.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো বার্তা নেই।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (m in bus.take(30)) col.addView(TextView(this).apply {
            text = m.optString("from") + " → " + m.optString("to") + "  ·  " + SimpleDateFormat("h:mm a", Locale.US).format(Date(m.optLong("t"))) + "\n" + m.optString("text").take(200)
            textSize = 12f; setTextColor(Theme.TX); setPadding(dp(10), dp(8), dp(10), dp(8)); background = AppUi.card(this@AgentRolesActivity, radius = 12)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }
}
