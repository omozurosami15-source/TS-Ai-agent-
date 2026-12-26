package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Agent dashboard: the ten items of the dashboard table, from the phone's own records. */
class AgentDashboardActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun row(label: String, value: String) {
        col.addView(TextView(this).apply {
            text = label + "\n" + value; textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(10), dp(14), dp(10))
            background = AppUi.card(this@AgentDashboardActivity, radius = 14)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "এজেন্ট ড্যাশবোর্ড", "কাজ, সারি, ইতিহাস, মেমোরি ও ব্যবহার এক জায়গায়।", { finish() }))
        val tasks = TaskEngine.list(this)
        val by = tasks.groupingBy { it.optString("state") }.eachCount()
        val hourAgo = System.currentTimeMillis() - 3600_000L
        val activeRoles = AgentBus.list(this).filter { it.optLong("t") >= hourAgo }.map { it.optString("from") }.filter { it in AgentRoles.roles.map { r -> r.id } }.toSet().size
        // batch 3 (safety): emergency stop for everything the agent is doing
        col.addView(AppUi.button(this, "Stop all tasks now", Theme.RED) { Agent.stopAll(this); show() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(TextView(this).apply {
            text = "নিরাপত্তা: টাকা, কেনাকাটা ও পাসওয়ার্ড কখনো নয় · মেসেজ পাঠানো, মোছা ও কল আগে জিজ্ঞেস · এজেন্ট নিজে অনুমতি বদলাতে পারে না · সর্বোচ্চ ৩০ ধাপ ও ৫ মিনিট প্রতি কাজে · একসাথে সর্বোচ্চ ৪টা কাজ · প্রতিটা সিদ্ধান্ত ইতিহাসে লেখা থাকে।"
            textSize = 12f; setTextColor(Theme.DIM); setLineSpacing(0f, 1.3f); setPadding(dp(4), dp(10), dp(4), 0)
        })
        // batch 1: items 1 to 5
        row("১. চালু এজেন্ট", "$activeRoles / ${AgentRoles.roles.size} (গত এক ঘণ্টায় কাজ করেছে)")
        row("২. চলমান কাজ", (by["RUNNING"] ?: 0).toString())
        row("৩. সম্পন্ন কাজ", (by["DONE"] ?: 0).toString())
        row("৪. ব্যর্থ কাজ", ((by["FAILED"] ?: 0) + (by["STUCK"] ?: 0)).toString() + " (আটকে যাওয়াসহ)")
        row("৫. অপেক্ষমাণ কাজ (সারি)", TaskQueue.list(this).size.toString())
        // batch 2: items 6 to 10
        val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.US)
        val logs = tasks.take(5).joinToString("\n") { t -> fmt.format(Date(t.optLong("updated"))) + "  " + t.optString("goal").take(50) + "  [" + t.optString("state") + "]" }
        row("৬. কাজের ইতিহাস", if (logs.isBlank()) "এখনো নেই" else logs)
        row("৭. সংরক্ষিত তথ্য (মেমোরি)", MemoryStore.list(this).size.toString())
        row("৮. নির্ধারিত কাজ", TaskScheduler.list(this).size.toString())
        row("৯. সংযুক্ত টুল", ExternalServices.all.count { it.isSet() }.toString() + " / " + ExternalServices.all.size + " সংযুক্ত")
        row("১০. ব্যবহারের পরিসংখ্যান", "অনুমতির সিদ্ধান্ত: ${PermissionEngine.auditLog(this).size} · এজেন্ট বার্তা: ${AgentBus.list(this).size} · শেখা কাজ: ${Playbook.size(this)}")
    }
}
