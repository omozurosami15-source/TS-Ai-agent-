package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Voice guide page: turn it on or off (on by default), check the accessibility permission, and hear a test in Bangla. */
class NarratorActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Voice.init(this)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    override fun onResume() { super.onResume(); if (::col.isInitialized) show() }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "ভয়েস গাইড", "বাটনে ক্লিক করলে ফোন বাংলায় বলে দেবে এটা কী।", { finish() }))
        val on = Profiles.prefs(this).getBoolean("voice_guide_on", true)
        col.addView(TextView(this).apply {
            text = if (on) "ভয়েস গাইড চালু আছে" else "ভয়েস গাইড বন্ধ আছে"
            textSize = 17f; setTextColor(Theme.TX); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), if (on) Theme.G else Theme.RED); cornerRadius = dp(16).toFloat() }, if (on) Theme.G else Theme.RED)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }, LinearLayout.LayoutParams(-1, -2))
        col.addView(AppUi.button(this, if (on) "বন্ধ করুন" else "চালু করুন", if (on) Theme.RED else Theme.G) {
            Profiles.prefs(this).edit().putBoolean("voice_guide_on", !on).apply(); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Open accessibility settings", Theme.C) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Check call answering question", Theme.G) {
            VoiceConfirm.ask(this, "কলটা কি ধরবো?", 8000L,
                onYes = { Voice.speak("ঠিক আছে, ধরছি।") },
                onNo = { Voice.speak("ঠিক আছে, ধরছি না।") })
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Listen to a sample", Theme.C) {
            Voice.speak("আসসালামু আলাইকুম। আমি আপনার ফোনের ভয়েস গাইড। কোনো বাটনে ক্লিক করলে আমি বলে দেব এটা কী।")
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(TextView(this).apply {
            text = "ভয়েস গাইড চালাতে অ্যাক্সেসিবিলিটিতে TS Agent চালু রাখতে হবে। ইন্টারনেট বা কোনো API লাগে না। ফোনে বাংলা ভয়েস না থাকলে ইংরেজিতে শোনাবে।"
            textSize = 12f; setTextColor(Theme.DIM); gravity = Gravity.START; setPadding(0, dp(12), 0, 0)
        })
    }
}
