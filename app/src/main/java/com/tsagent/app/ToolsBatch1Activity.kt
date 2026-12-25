package com.tsagent.app

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/** First batch of local tools: daily summary, calendar (next 7 days and a new event), file search and rename. */
class ToolsBatch1Activity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private val askCal = 751
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun folder(): File = File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), "TS Agent").apply { mkdirs() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "সরঞ্জাম (১ম ব্যাচ)", "সারসংক্ষেপ, ক্যালেন্ডার, ফাইল খোঁজা ও নাম বদল।", { finish() }))
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@ToolsBatch1Activity, radius = 14) }
        col.addView(AppUi.solid(this, "১. দৈনিক সারসংক্ষেপ") { out.text = DailySummary.text(this) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "২. পরের ৭ দিনের ক্যালেন্ডার", Theme.C) {
            if (!CalendarTools.hasPermission(this)) requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), askCal)
            else { val l = CalendarTools.nextWeek(this); out.text = if (l.isEmpty()) "এই ৭ দিনে কোনো ইভেন্ট নেই।" else l.joinToString("\n") }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "৩. নতুন ইভেন্ট (ক্যালেন্ডার অ্যাপে খুলুন)", Theme.C) {
            val now = System.currentTimeMillis()
            startActivity(CalendarTools.newEventIntent("TS Agent ইভেন্ট", now + 3600_000L, now + 7200_000L))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val search = EditText(this).apply { hint = "৪. ফাইল খোঁজো (নামের অংশ, TS Agent ফোল্ডারে)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ToolsBatch1Activity, radius = 16) }
        col.addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "খোঁজো", Theme.C) {
            val q = search.text.toString().trim().lowercase()
            val hits = folder().walkTopDown().filter { it.isFile && it.name.lowercase().contains(q) }.take(40).map { it.relativeTo(folder()).path }.toList()
            out.text = if (hits.isEmpty()) "কিছু পাওয়া যায়নি।" else hits.joinToString("\n")
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        val from = EditText(this).apply { hint = "৫. নাম বদল: আগের নাম (TS Agent ফোল্ডারে)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ToolsBatch1Activity, radius = 16) }
        val to = EditText(this).apply { hint = "নতুন নাম"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ToolsBatch1Activity, radius = 16) }
        col.addView(from, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(to, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "নাম বদলাও", Theme.G) {
            val src = File(folder(), from.text.toString().trim()); val dst = File(folder(), to.text.toString().trim())
            val ok = src.isFile && dst.name.isNotBlank() && !dst.exists() && !dst.name.contains("/") && src.renameTo(dst)
            Toast.makeText(this, if (ok) "নাম বদলানো হয়েছে" else "নাম বদলানো গেল না (নাম ঠিক আছে কিনা দেখুন)", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r)
        if (code == askCal) out.text = if (CalendarTools.hasPermission(this)) CalendarTools.nextWeek(this).joinToString("\n").ifEmpty { "এই ৭ দিনে কোনো ইভেন্ট নেই।" } else "ক্যালেন্ডার অনুমতি দেওয়া হয়নি।"
    }
}
