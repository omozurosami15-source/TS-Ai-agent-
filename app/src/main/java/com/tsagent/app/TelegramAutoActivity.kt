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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Telegram automation settings: connect the bot token, turn auto-reply on or off, and see what was answered. */
class TelegramAutoActivity : Activity() {
    private lateinit var col: LinearLayout
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Telegram অটো রিপ্লাই", "Telegram Business-এ বটটি যুক্ত করুন। তখন ব্যক্তিগত মেসেজের উত্তর এআই দেবে (গ্রুপ ও চ্যানেল নয়)।", { finish() }))
        col.addView(TextView(this).apply {
            text = "ধাপ: (১) BotFather থেকে বট বানান ও টোকেন নিন। (২) Telegram → Settings → Business → Chatbots-এ বটটি যুক্ত করুন (Telegram Premium লাগে)। (৩) নিচে টোকেন দিয়ে সেভ করুন, তারপর অটো রিপ্লাই চালু করুন।"
            textSize = 13f; setTextColor(Theme.DIM); setLineSpacing(0f, 1.3f); setPadding(dp(4), dp(10), dp(4), dp(4))
        })
        val tok = EditText(this).apply { hint = "বট টোকেন (BotFather থেকে)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@TelegramAutoActivity, radius = 16) }
        col.addView(tok, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val status = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setPadding(0, dp(6), 0, dp(6)) }
        status.text = if (TelegramAuto.token(this) != null) "সংযুক্ত: টোকেন সেভ আছে (এনক্রিপ্টেড)" else "সংযুক্ত নেই"
        col.addView(status)
        col.addView(AppUi.button(this, "Verify and save token", Theme.C) {
            val raw = tok.text.toString()
            Thread {
                val name = TelegramAuto.saveToken(this, raw)
                main.post {
                    Toast.makeText(this, if (name != null) "সেভ হয়েছে: @$name" else "টোকেন ঠিক নয়", Toast.LENGTH_LONG).show()
                    show()
                }
            }.start()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.toggle(this, "Turn on auto-reply", TelegramAuto.enabled(this)) { _ ->
            val on = !TelegramAuto.enabled(this)
            if (on && TelegramAuto.token(this) == null) Toast.makeText(this, "আগে টোকেন সেভ করুন", Toast.LENGTH_SHORT).show()
            else {
                TelegramAuto.setEnabled(this, on)
                if (on) startForegroundService(Intent(this, TelegramService::class.java)) else stopService(Intent(this, TelegramService::class.java))
            }
            show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.button(this, "Remove bot (token will be deleted)", Theme.RED) {
            TelegramAuto.forget(this); stopService(Intent(this, TelegramService::class.java)); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(TextView(this).apply { text = "কী উত্তর দিয়েছে (সর্বশেষ)"; textSize = 15f; setTextColor(Theme.C); setPadding(0, dp(14), 0, dp(4)) })
        val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.US)
        val logs = TelegramAuto.logItems(this).take(20)
        if (logs.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো উত্তর নেই।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (o in logs) col.addView(TextView(this).apply {
            text = fmt.format(Date(o.optLong("t"))) + "  " + o.optString("from") + (if (o.optBoolean("sent")) "" else "  (পাঠানো যায়নি)") +
                "\nআপনাকে: " + o.optString("in") + "\nউত্তর: " + o.optString("out")
            textSize = 12f; setTextColor(Theme.TX); setTextIsSelectable(true); setPadding(dp(10), dp(8), dp(10), dp(8)); background = AppUi.card(this@TelegramAutoActivity, radius = 12)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }
}
