package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** A plain guide to AI keys (API): what each key is for, where to get it, and where to paste it in TS Agent. */
class ApiGuideActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "API কী: সহজ গাইড", "ফ্রি ট্রায়ালে AI আপনার নিজের API কী দিয়ে চলে। এখানে জানুন কোথা থেকে কী নেবেন।", { finish() }))
        text("ধাপ ১: কী নিন", "নিচের যেকোনো একটা সেবার ওয়েবসাইটে অ্যাকাউন্ট খুলুন, তারপর API key (কী) তৈরি করুন। কী একটা লম্বা লেখা, এটা কেবল আপনার।")
        for ((name, what, link) in listOf(
            Triple("Google Gemini", "লেখা, ছবি, বিশ্লেষণ (অনেক ক্ষেত্রে বিনামূল্যের সীমা আছে)", "https://aistudio.google.com/apikey"),
            Triple("OpenAI", "লেখা ও ছবি তৈরি (বিনামূল্যে নয়, ব্যবহার অনুযায়ী খরচ)", "https://platform.openai.com/api-keys"),
            Triple("Anthropic (Claude)", "লেখা ও বিশ্লেষণ (ব্যবহার অনুযায়ী খরচ)", "https://console.anthropic.com/settings/keys"),
            Triple("xAI (Grok)", "লেখা (ব্যবহার অনুযায়ী খরচ)", "https://console.x.ai/")
        )) {
            col.addView(AppUi.button(this, "$name: $what", Theme.C) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        text("ধাপ ২: কী বসান", "TS Agent-এ কী বসাতে: সেটিংস খুলুন, তারপর AI কী-এর ঘরে কপি করা কী বসিয়ে সেভ করুন। অথবা নিচের বোতামে সরাসরি সেটিংস খুলুন।")
        col.addView(AppUi.solid(this, "Open settings and add the key") {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("open_settings", true))
            finish()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        text("কোন কাজে কী লাগে", "চ্যাট ও প্রশ্নোত্তর: যেকোনো একটা লেখার কী। ছবি বিশ্লেষণ ও ছবি তৈরি: ছবি সক্ষম কী (Gemini বা OpenAI)। ভয়েস: ফোনের নিজের ভয়েস, কী লাগে না। ছবির পেছন সরানো ও স্পিচ-টু-টেক্সট: কী লাগে না, ফোনে চলে। API Tester: কী লাগে না, আপনি যে API-তে পাঠাবেন তার নিজের কী লাগবে।")
        text("নিরাপত্তা", "কী কাউকে দেবেন না। TS Agent কী নিজের সার্ভারে পাঠায় না; ফোনেই সেভ থাকে (এনক্রিপ্টেড)। কী হারালে বা কারো কাছে গেলে সেবার ওয়েবসাইট থেকে সেটি বাতিল করে নতুন তৈরি করুন।")
        text("ফ্রি ট্রায়াল", "৩ দিনের ট্রায়ালে সব ফিচার চলে, তবে AI-র জন্য আপনার নিজের কী লাগে। পেইড প্ল্যানে TS Agent-এর সার্ভারের AI-ও ব্যবহার করা যাবে।")
    }

    private fun text(title: String, body: String) {
        col.addView(TextView(this).apply { text = title; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(16), 0, dp(4)) })
        col.addView(TextView(this).apply { text = body; textSize = 13f; setTextColor(Theme.TX); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ApiGuideActivity, radius = 14) })
    }
}
