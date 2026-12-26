package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Second batch of local tools: alarm, clipboard search and clear, notes export, reminders, task CSV. */
class ToolsBatch2Activity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "সরঞ্জাম (২য় ব্যাচ)", "অ্যালার্ম, ক্লিপবোর্ড, নোট ও টাস্ক এক্সপোর্ট, রিমাইন্ডার।", { finish() }))
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@ToolsBatch2Activity, radius = 14) }
        val time = EditText(this).apply { hint = "৬. অ্যালার্ম সময় (যেমন 07:30)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ToolsBatch2Activity, radius = 16) }
        col.addView(time, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "Set alarm (opens the clock app)") {
            val m = Regex("(\\d{1,2}):(\\d{2})").find(time.text.toString().trim())
            if (m == null) Toast.makeText(this, "সময় লিখুন যেমন 07:30", Toast.LENGTH_SHORT).show()
            else startActivity(BatchTwoTools.alarmIntent(m.groupValues[1].toInt().coerceIn(0, 23), m.groupValues[2].toInt().coerceIn(0, 59), "TS Agent"))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        val q = EditText(this).apply { hint = "৭. ক্লিপবোর্ড ইতিহাসে খোঁজো (খালি রাখলে সব)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ToolsBatch2Activity, radius = 16) }
        col.addView(q, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Search", Theme.C) {
            val l = BatchTwoTools.clipSearch(this, q.text.toString())
            out.text = if (l.isEmpty()) "কিছু পাওয়া যায়নি।" else l.joinToString("\n\n")
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "Clear clipboard history", Theme.RED) { BatchTwoTools.clipClear(this); out.text = "মুছে ফেলা হয়েছে।" }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "8. Save all notes as text file", Theme.G) {
            out.text = "সেভ হয়েছে: Downloads/TS Agent/" + BatchTwoTools.exportNotes(this)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "9. Show upcoming reminders", Theme.C) {
            val l = BatchTwoTools.upcomingReminders(this)
            out.text = if (l.isEmpty()) "কোনো রিমাইন্ডার নেই।" else l.joinToString("\n")
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "10. Save task list as CSV", Theme.G) {
            out.text = "সেভ হয়েছে: Downloads/TS Agent/" + BatchTwoTools.exportTasksCsv(this)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
