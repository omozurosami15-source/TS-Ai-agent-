package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Live task monitor: the agent's tasks, their state, retries and events. Refreshes every second while open. */
class TaskMonitorActivity : Activity() {
    private lateinit var col: LinearLayout
    private val main = Handler(Looper.getMainLooper())
    private val tick = object : Runnable { override fun run() { show(); main.postDelayed(this, 1000) } }
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
    }

    override fun onResume() { super.onResume(); main.post(tick) }
    override fun onPause() { super.onPause(); main.removeCallbacks(tick) }

    private fun labelOld(state: String) = when (state) {
        "QUEUED" -> "পালার অপেক্ষায়"; "RUNNING" -> "চলছে"; "DONE" -> "শেষ"; "FAILED" -> "ব্যর্থ"; "STUCK" -> "আটকেছে"; "CANCELLED" -> "বাতিল"; else -> state
    }

    private fun label(state: String) = TaskEngine.statusLabel(state)

    private fun show() {
        col.removeAllViews()
        // approval requests (blueprint 2.3): what the agent asked and what the owner answered
        col.addView(AppUi.button(this, if (TaskQueue.paused(this)) "সারি চালু করো (Resume)" else "সারি থামাও (Pause)", Theme.C) {
            TaskQueue.setPaused(this, !TaskQueue.paused(this)); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val asks = PermissionEngine.auditLog(this).filter { it.optString("level") == "ASK" }.take(10)
        if (asks.isNotEmpty()) {
            col.addView(TextView(this).apply { text = "অনুমোদনের অনুরোধ"; textSize = 15f; setTextColor(Theme.A); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
            for (a in asks) col.addView(TextView(this).apply {
                text = (if (a.optBoolean("allowed")) "✔ অনুমোদন " else "✖ বাতিল ") + a.optString("action") + " · " + a.optString("target") + "  ·  " + SimpleDateFormat("h:mm a", Locale.US).format(Date(a.optLong("t")))
                textSize = 12f; setTextColor(Theme.TX); setPadding(dp(10), dp(6), dp(10), dp(6)); background = AppUi.card(this@TaskMonitorActivity, radius = 12)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        }
        col.addView(AppUi.header(this, "কাজের অবস্থা", "এজেন্টের কাজ, অবস্থা ও ধাপগুলো। নিজে থেকে হালনাগাদ হয়।", { finish() }))
        val tasks = TaskEngine.list(this)
        if (tasks.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো কাজ নেই।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(18), 0, 0) })
        for (t in tasks) {
            val state = t.optString("state")
            val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@TaskMonitorActivity, radius = 16) }
            card.addView(TextView(this).apply { text = TaskEngine.displayId(t) + "  ·  " + t.optString("goal"); textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD) })
            card.addView(TextView(this).apply {
                text = "ধাপ: " + TaskEngine.lifecycleStage(t) + "  ·  " + label(state) + "  ·  অগ্রগতি: " + AdvancedFeatures.progressPercent(t) + "%  ·  চেষ্টা: " + t.optInt("retries") + "  ·  " + SimpleDateFormat("d MMM, h:mm a", Locale.US).format(Date(t.optLong("updated")))
                textSize = 12f; setTextColor(if (state == "DONE") Theme.G else if (state == "FAILED" || state == "STUCK") Theme.A else Theme.C)
            })
            val ev = t.optJSONArray("events")
            if (ev != null) for (i in maxOf(0, ev.length() - 6) until ev.length()) card.addView(TextView(this).apply {
                text = "• " + ev.getJSONObject(i).optString("text"); textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(2), 0, 0)
            })
            card.addView(AppUi.button(this, "চূড়ান্ত রিপোর্ট", Theme.C) {
                android.app.AlertDialog.Builder(this, R.style.NeonDialog).setTitle("রিপোর্ট").setMessage(TaskEngine.finalReport(t)).setPositiveButton("বন্ধ", null).show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            if (state == "RUNNING" || state == "WAITING_APPROVAL" || state == "PLANNING") card.addView(AppUi.button(this, "এই কাজ বাতিল করো", Theme.RED) {
                Agent.stopAll(this); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            col.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
    }
}
