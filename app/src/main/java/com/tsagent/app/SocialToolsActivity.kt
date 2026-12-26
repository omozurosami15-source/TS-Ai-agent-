package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Social and YouTube writing: caption, hashtags, YouTube title, YouTube description, bio. The AI writes; you copy. */
class SocialToolsActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var topic: EditText
    private lateinit var out: TextView
    private var kind = "caption"
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val kinds = listOf("caption" to "ক্যাপশন", "hashtag" to "হ্যাশট্যাগ", "ytTitle" to "YouTube শিরোনাম", "ytDesc" to "YouTube বিবরণ", "bio" to "বায়ো")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Social & YouTube", "বিষয় লিখুন, AI ক্যাপশন, হ্যাশট্যাগ, শিরোনাম বা বিবরণ লিখে দেবে।", { finish() }))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in kinds.take(3)) row.addView(AppUi.pill(this, label, kind == k) { kind = k; show() }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(12), dp(2), 0) })
        col.addView(row, LinearLayout.LayoutParams(-1, -2))
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in kinds.drop(3)) row2.addView(AppUi.pill(this, label, kind == k) { kind = k; show() }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(6), dp(2), 0) })
        col.addView(row2, LinearLayout.LayoutParams(-1, -2))
        topic = EditText(this).apply { hint = "বিষয় বা ভিডিওর কথা লিখুন"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 3; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@SocialToolsActivity, radius = 16) }
        col.addView(topic, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.solid(this, "Write it") { Thread { val r = write(); runOnUiThread { out.text = r } }.start(); out.text = "লেখা হচ্ছে..." },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@SocialToolsActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun write(): String {
        val t = topic.text.toString().trim()
        if (t.isEmpty()) return "আগে বিষয় লিখুন।"
        val task = when (kind) {
            "caption" -> "একটা আকর্ষণীয় সোশ্যাল মিডিয়া ক্যাপশন লেখো (২-৩ লাইন, ইমোজিসহ)।"
            "hashtag" -> "১৫টা প্রাসঙ্গিক হ্যাশট্যাগ দাও, প্রথমে সবচেয়ে জনপ্রিয়, তারপর নির্দিষ্ট।"
            "ytTitle" -> "৩টা YouTube শিরোনাম দাও, প্রতিটা ৭০ অক্ষরের মধ্যে, কৌতূহল জাগানো।"
            "ytDesc" -> "একটা YouTube বিবরণ লেখো: প্রথম ২ লাইনে মূল কথা, তারপর সময়রেখা ও হ্যাশট্যাগ।"
            else -> "একটা ছোট, আকর্ষণীয় সোশ্যাল মিডিয়া বায়ো লেখো (১৫০ অক্ষরের মধ্যে)।"
        }
        return try {
            Llm.complete(this, "তুমি একজন সোশ্যাল মিডিয়া ও YouTube লেখক। সহজ বাংলায় লেখো, প্রয়োজনে ইংরেজি মিশিয়ে। শুধু ফলাফলটা দাও।", "$task\nবিষয়: $t", 1200, false)
        } catch (e: Exception) { "হয়নি: " + (e.message ?: "") }
    }
}
