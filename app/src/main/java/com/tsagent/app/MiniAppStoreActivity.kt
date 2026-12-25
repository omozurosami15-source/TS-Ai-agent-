package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Mini App Store: turn each mini app on or off. An off mini app is hidden from the menu. */
class MiniAppStoreActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Mini App Store")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Mini App Store", "TS Agent-এর ছোট ছোট অ্যাপ। যেটা চান চালু বা বন্ধ করুন।", { finish() }))
        col.addView(AppUi.toggle(this, "Offline Tools Mode", MiniAppStore.offlineMode(this)) { next ->
            MiniAppStore.setOfflineMode(this, next); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(TextView(this).apply { text = "চালু থাকলে ইন্টারনেট বা বাইরের সেবা লাগে এমন টুল (API Tester, AI Document Analyzer, Social & YouTube) বন্ধ থাকবে। ইন্টারনেট ছাড়া বাকি সব চলবে।"; textSize = 12f; setTextColor(Theme.DIM); setPadding(dp(4), dp(6), dp(4), 0) })
        for (m in MiniAppStore.all) {
            col.addView(AppUi.toggle(this, m.title, MiniAppStore.isOn(this, m.id)) { next ->
                MiniAppStore.setOn(this, m.id, next); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            val off = MiniAppStore.offlineMode(this) && m.id in MiniAppStore.onlineOnly
            col.addView(TextView(this).apply { text = m.what + if (off) "  (অফলাইন মোডে বন্ধ)" else ""; textSize = 12f; setTextColor(if (off) Theme.A else Theme.DIM); setPadding(dp(14), 0, 0, 0) })
        }
        col.addView(TextView(this).apply {
            text = "তৃতীয় পক্ষের প্লাগইন এখনো যুক্ত নয়। বাইরের কোড চালানোর আগে নিরাপত্তা যাচাই লাগবে।"
            textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(14), 0, 0)
        })
    }
}
