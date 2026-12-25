package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Content pipeline, the way the reference video describes it: a researcher finds the topic, a writer writes the
 * script, an editor adds the caption and hashtags, and the voice studio makes the voice. Each step is one AI call.
 * The video itself and the upload to a platform are not done here: they need a video service and the platform's API approval.
 */
class ContentPipelineActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var topic: EditText
    private lateinit var out: TextView
    private val main = Handler(Looper.getMainLooper())
    private var script = ""
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "কনটেন্ট পাইপলাইন", "বিষয় লিখুন: গবেষক, লেখক, এডিটর ও ভয়েস ধাপে ধাপে কাজ করবে।", { finish() }))
        topic = EditText(this).apply { hint = "যেমন: এআই এজেন্ট দিয়ে সোশ্যাল মিডিয়া কনটেন্ট"; minLines = 2; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ContentPipelineActivity, radius = 16) }
        col.addView(topic, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "ধাপগুলো চালাও") { run() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ContentPipelineActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "স্ক্রিপ্ট দিয়ে ভয়েস বানাও", Theme.G) {
            if (script.isBlank()) Toast.makeText(this, "আগে ধাপগুলো চালান", Toast.LENGTH_SHORT).show()
            else startActivity(Intent(this, VoiceStudioActivity::class.java).putExtra("prefill", script))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun run() {
        val t = topic.text.toString().trim()
        if (t.isEmpty()) { Toast.makeText(this, "বিষয় লিখুন", Toast.LENGTH_SHORT).show(); return }
        out.text = "গবেষক কাজ করছে..."
        Thread {
            val steps = StringBuilder()
            fun step(title: String, system: String, prompt: String, tokens: Int): String {
                main.post { out.text = steps.toString() + "\n[$title] কাজ চলছে..." }
                val r = try { Llm.complete(this, system, prompt, tokens, false) } catch (e: Exception) { "হয়নি: " + (e.message ?: "") }
                steps.append("\n== ").append(title).append(" ==\n").append(r.trim()).append("\n")
                main.post { out.text = steps.toString() }
                return r
            }
            val research = step("১. গবেষক", "You are a researcher. List 5 key facts or angles about the topic, with a short note on how sure each one is. Use only well-known facts; say when unsure.", t, 700)
            val scriptText = step("২. লেখক (স্ক্রিপ্ট)", "You are a short-video writer. Write a 45-second script in the owner's language: a 3-second hook, then 4 to 5 scenes, each with the spoken line and the on-screen text, then one call to action.", "বিষয়: $t\n\nতথ্য:\n$research", 900)
            script = scriptText
            step("৩. এডিটর (ক্যাপশন ও হ্যাশট্যাগ)", "You are a social media editor. Write one short caption and 5 hashtags for this script. No claims that are not in the script.", scriptText, 300)
            main.post { out.text = steps.toString() + "\n\nভিডিও তৈরি ও প্ল্যাটফর্মে আপলোড: এখনো যুক্ত নয় (ভিডিও সেবার কী ও প্ল্যাটফর্মের API অনুমোদন দরকার)।" }
        }.start()
    }
}
