package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Phone agent tools (blueprint 2.11): app launcher, timer, and daily routines. */
class PhoneToolsActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun field(hint: String): EditText = EditText(this).apply { this.hint = hint; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@PhoneToolsActivity, radius = 16) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ফোন এজেন্ট", "অ্যাপ খোঁজা ও খোলা, টাইমার, রুটিন।", { finish() }))
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@PhoneToolsActivity, radius = 14) }

        val app = field("অ্যাপের নাম (যেমন WhatsApp)")
        col.addView(app, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "অ্যাপ খোঁজো / খোলো", Theme.C) {
            val list = PhoneToolsC.findApps(this, app.text.toString())
            if (list.size == 1 && app.text.isNotBlank()) {
                packageManager.getLaunchIntentForPackage(list[0].second)?.let { startActivity(it) }
                out.text = "খোলা হচ্ছে: " + list[0].first
            } else out.text = if (list.isEmpty()) "কোনো অ্যাপ পাওয়া যায়নি।" else list.joinToString("\n") { it.first + "  (" + it.second + ")" }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        val secs = field("টাইমার (সেকেন্ড, যেমন 300)")
        col.addView(secs, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "টাইমার সেট করো (ঘড়ি অ্যাপে খুলবে)", Theme.C) {
            val s = secs.text.toString().toIntOrNull()
            if (s == null) Toast.makeText(this, "সেকেন্ড লিখুন", Toast.LENGTH_SHORT).show()
            else startActivity(PhoneToolsC.timerIntent(s, "TS Agent"))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "রুটিন (প্রতিদিন নির্দিষ্ট সময়ে কাজ)"; textSize = 15f; setTextColor(Theme.C); setPadding(0, dp(14), 0, dp(4)) })
        val goal = field("রুটিনের কাজ (যেমন অর্ডার তালিকা খুলে দেখো)")
        val time = field("সময় (HH:MM, যেমন 09:00)")
        col.addView(goal, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(time, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.solid(this, "রুটিন যোগ করো") {
            val m = Regex("(\\d{1,2}):(\\d{2})").find(time.text.toString().trim())
            if (goal.text.isBlank() || m == null) Toast.makeText(this, "কাজ ও সময় (HH:MM) দিন", Toast.LENGTH_SHORT).show()
            else { PhoneToolsC.addRoutine(this, goal.text.toString().trim(), m.groupValues[1].toInt().coerceIn(0, 23), m.groupValues[2].toInt().coerceIn(0, 59)); show() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        for (r in PhoneToolsC.listRoutines(this)) col.addView(TextView(this).apply {
            text = String.format("%02d:%02d  ", r.optInt("h"), r.optInt("m")) + r.optString("goal") + "\n— লম্বা চাপে মুছুন"
            textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@PhoneToolsActivity, radius = 14)
            setOnLongClickListener { PhoneToolsC.removeRoutine(this@PhoneToolsActivity, r.optString("id")); show(); true }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun show() { startActivity(Intent(this, PhoneToolsActivity::class.java)); finish() }
}
