package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Admin dashboard for the owner: phone status, tasks, queue, schedules, permissions, memory, agents, services, problems. */
class AdminDashboardActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun card(title: String, body: String) {
        col.addView(TextView(this).apply { text = title; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
        col.addView(TextView(this).apply { text = body; textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@AdminDashboardActivity, radius = 14) })
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "অ্যাডমিন ড্যাশবোর্ড", "এক জায়গায় পুরো সিস্টেমের অবস্থা।", { finish() }))
        card("ফোনের অবস্থা", PhoneInfo.summary(this))
        val tasks = TaskEngine.list(this)
        val byState = tasks.groupingBy { it.optString("state") }.eachCount()
        card("এজেন্টের কাজ", "মোট: ${tasks.size}\nশেষ: ${byState["DONE"] ?: 0}  ·  ব্যর্থ: ${byState["FAILED"] ?: 0}  ·  আটকেছে: ${byState["STUCK"] ?: 0}  ·  চলছে: ${byState["RUNNING"] ?: 0}")
        card("সারি ও নির্ধারিত কাজ", "সারিতে অপেক্ষায়: ${TaskQueue.list(this).size}\nনির্ধারিত: ${TaskScheduler.list(this).size}")
        val audit = PermissionEngine.auditLog(this)
        val denied = audit.count { !it.optBoolean("allowed") }
        card("নিরাপত্তা ও অনুমতি", "মোট সিদ্ধান্ত: ${audit.size}  ·  বাতিল: $denied")
        card("মেমোরি ও এজেন্ট", "সেভ করা তথ্য: ${MemoryStore.list(this).size}\nএজেন্ট বার্তা: ${AgentBus.list(this).size}")
        card("বাইরের সেবা", ExternalServices.all.joinToString("\n") { (if (it.isSet()) "✔ " else "✖ ") + it.name + " — " + it.purpose })
        val problems = ProblemLog.summary(this)
        card("সমস্যার লগ", if (problems.isEmpty()) "কোনো সমস্যা জমা নেই।" else problems.take(1500))
        col.addView(AppUi.button(this, "Clear problem log", Theme.RED) { ProblemLog.clear(this); show() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
