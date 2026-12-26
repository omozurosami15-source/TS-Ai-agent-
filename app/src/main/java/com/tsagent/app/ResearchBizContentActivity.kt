package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Research, business and content small tools (blueprint 2.6-2.8) and Telegram urgent-word alerts. */
class ResearchBizContentActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun field(hint: String, lines: Int = 1): EditText = EditText(this).apply { this.hint = hint; minLines = lines; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ResearchBizContentActivity, radius = 16) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "গবেষণা, ব্যবসা, কনটেন্ট", "সাইটেশন, তথ্য তুলনা, পণ্যের বর্ণনা, থাম্বনেইল ধারণা, আর জরুরি মেসেজের সতর্কতা।", { finish() }))
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ResearchBizContentActivity, radius = 14) }

        col.addView(TextView(this).apply { text = "১. সাইটেশন (ফোনে)"; textSize = 14f; setTextColor(Theme.C); setPadding(0, dp(10), 0, dp(4)) })
        val a1 = field("লেখক"); val t1 = field("শিরোনাম"); val s1 = field("সাইট বা প্রকাশক"); val d1 = field("প্রকাশের তারিখ"); val u1 = field("লিংক")
        listOf(a1, t1, s1, d1, u1).forEach { col.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) }) }
        col.addView(AppUi.button(this, "Make citation", Theme.C) {
            val acc = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.US).format(java.util.Date())
            out.text = ResearchBizContent.citation(a1.text.toString(), t1.text.toString(), s1.text.toString(), d1.text.toString(), u1.text.toString(), acc)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "২. তথ্য তুলনা (AI)"; textSize = 14f; setTextColor(Theme.C); setPadding(0, dp(10), 0, dp(4)) })
        val topic = field("বিষয়"); val sa = field("সোর্স A-এর কথা", 2); val sb = field("সোর্স B-এর কথা", 2)
        listOf(topic, sa, sb).forEach { col.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) }) }
        col.addView(AppUi.button(this, "Compare", Theme.G) { ask(ResearchBizContent.factPrompt(topic.text.toString(), sa.text.toString(), sb.text.toString())) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "৩. পণ্যের বর্ণনা (AI)"; textSize = 14f; setTextColor(Theme.C); setPadding(0, dp(10), 0, dp(4)) })
        val prod = field("পণ্যের নাম"); val feat = field("বৈশিষ্ট্য (কমা দিয়ে)", 2)
        listOf(prod, feat).forEach { col.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) }) }
        col.addView(AppUi.button(this, "Write description", Theme.G) { ask(ResearchBizContent.productPrompt(prod.text.toString(), feat.text.toString())) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "৪. থাম্বনেইল ধারণা (AI)"; textSize = 14f; setTextColor(Theme.C); setPadding(0, dp(10), 0, dp(4)) })
        val vt = field("ভিডিওর শিরোনাম")
        col.addView(vt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(AppUi.button(this, "Give thumbnail ideas", Theme.G) { ask(ResearchBizContent.thumbnailPrompt(vt.text.toString())) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "৫. টেলিগ্রাম জরুরি সতর্কতা (কমা দিয়ে শব্দ)"; textSize = 14f; setTextColor(Theme.C); setPadding(0, dp(10), 0, dp(4)) })
        val words = field("শব্দ, যেমন জরুরি,টাকা,পেমেন্ট")
        words.setText(ResearchBizContent.alertWords(this).joinToString(","))
        col.addView(words, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(AppUi.button(this, "Save the words", Theme.C) {
            ResearchBizContent.setAlertWords(this, words.text.toString()); out.text = "সেভ হয়েছে। এই শব্দ থাকলে আপনাকে জানানো হবে (নিজে উত্তর নয়)।"
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun ask(prompt: String) {
        out.text = "লেখা হচ্ছে..."
        Thread {
            val r = try { Llm.complete(this, "You are a careful assistant. Be accurate; do not invent facts.", prompt, 900, false) } catch (e: Exception) { "হয়নি: " + (e.message ?: "") }
            main.post { out.text = r }
        }.start()
    }
}
