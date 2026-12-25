package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Server address: your website (https) and the AI server address, saved on this phone. */
class ServerSettingsActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "সার্ভার ঠিকানা", "আপনার ওয়েবসাইটের https ঠিকানা। ডোমেইন বদলালে এখানে বদলান।", { finish() }))
        val auth = EditText(this).apply { hint = "https://আপনার-ডোমেইন/tsagent"; setSingleLine(true); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ServerSettingsActivity, radius = 16) }
        auth.setText(Profiles.prefs(this).getString("server_auth_base", "") ?: "")
        col.addView(TextView(this).apply { text = "ওয়েবসাইট (সাইন-ইন, অর্ডার, কানেক্টর)"; textSize = 13f; setTextColor(Theme.C); setPadding(0, dp(12), 0, dp(4)) })
        col.addView(auth, LinearLayout.LayoutParams(-1, -2))
        val ai = EditText(this).apply { hint = "https://আপনার-ডোমেইন/tsagent (ভয়েস ও লেখা ও ভিডিওর জন্য, ঐচ্ছিক)"; setSingleLine(true); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ServerSettingsActivity, radius = 16) }
        ai.setText(Profiles.prefs(this).getString("server_ai", "") ?: "")
        col.addView(TextView(this).apply { text = "AI সার্ভার (ঐচ্ছিক)"; textSize = 13f; setTextColor(Theme.C); setPadding(0, dp(12), 0, dp(4)) })
        col.addView(ai, LinearLayout.LayoutParams(-1, -2))
        col.addView(AppUi.solid(this, "সেভ করো") {
            val a = auth.text.toString().trim().trimEnd('/')
            if (a.isNotEmpty() && !a.startsWith("https://")) { Toast.makeText(this, "https:// দিয়ে শুরু হতে হবে", Toast.LENGTH_LONG).show(); return@solid }
            Profiles.prefs(this).edit().putString("server_auth_base", a).putString("server_ai", ai.text.toString().trim().trimEnd('/')).apply()
            Config.authBaseOverride = a
            Config.aiServerOverride = ai.text.toString().trim().trimEnd('/')
            Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
