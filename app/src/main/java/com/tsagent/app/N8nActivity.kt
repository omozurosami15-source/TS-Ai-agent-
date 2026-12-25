package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** n8n automation: set the webhook address and secret, test it, and send a task to a workflow. */
class N8nActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun field(hint: String, lines: Int = 1): EditText = EditText(this).apply {
        this.hint = hint; minLines = lines; setTextColor(Theme.TX); setHintTextColor(Theme.DIM)
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@N8nActivity, radius = 16)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "n8n অটোমেশন", "আপনার n8n সার্ভারের Webhook-এ কাজ পাঠান। সার্ভার আপনার নিজের, এখানে কোনো কী সংরক্ষিত হয় না।", { finish() }))
        val url = field("Webhook আদ্রেস (https://...)")
        url.setText(N8nBridge.url(this))
        val secret = field("গোপন কী (ঐচ্ছিক, n8n-এ একই মান দিন)")
        col.addView(url, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(secret, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "সেভ করো", Theme.C) {
            N8nBridge.save(this, url.text.toString(), secret.text.toString()); Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@N8nActivity, radius = 14) }
        col.addView(AppUi.button(this, "পরীক্ষা করো (test)", Theme.G) { run("test", "connection check") }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val task = field("n8n-কে কী করতে বলবেন (যেমন: আজকের অর্ডারের সারসংক্ষেপ টেলিগ্রামে পাঠাও)", 3)
        col.addView(task, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.solid(this, "কাজ পাঠাও") { run("task", task.text.toString()) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun run(event: String, text: String) {
        if (N8nBridge.url(this).isBlank()) { out.text = "আগে Webhook আদ্রেস সেভ করুন।"; return }
        out.text = "পাঠানো হচ্ছে..."
        Thread {
            val r = N8nBridge.trigger(this, event, text)
            main.post { out.text = r }
        }.start()
    }
}
