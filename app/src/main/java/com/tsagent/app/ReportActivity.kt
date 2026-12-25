package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Business report: the summary of sales, costs, customers and stock, saved as CSV (Excel) or PDF. */
class ReportActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ব্যবসার রিপোর্ট", "বিক্রি, খরচ, লাভ, গ্রাহক ও স্টকের সারসংক্ষেপ। Excel (CSV) বা PDF হিসেবে সেভ হবে।", { finish() }))
        val rows = ReportExport.businessRows(this)
        col.addView(TextView(this).apply { text = rows.joinToString("\n") { it.joinToString("  ·  ") }; textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ReportActivity, radius = 14) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "CSV (Excel) হিসেবে সেভ করো") {
            val name = "business-report-${System.currentTimeMillis() / 1000}.csv"
            FileOut.save(this, name, ReportExport.csv(rows))
            Toast.makeText(this, "সেভ হয়েছে: Downloads/TS Agent/$name", Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.button(this, "Excel (.xlsx) হিসেবে সেভ করো", Theme.G) {
            val text = rows.joinToString("\n") { it.joinToString("\t") }
            val name = FileExport.save(this, "business-report", "xlsx", OfficeExport.xlsx(text))
            Toast.makeText(this, "সেভ হয়েছে: Downloads/TS Agent/$name", Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Word (.docx) হিসেবে সেভ করো", Theme.G) {
            val text = rows.joinToString("\n") { it.joinToString("   ") }
            val name = FileExport.save(this, "business-report", "docx", OfficeExport.docx(text))
            Toast.makeText(this, "সেভ হয়েছে: Downloads/TS Agent/$name", Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "PDF হিসেবে সেভ করো", Theme.C) {
            val text = rows.joinToString("\n") { it.joinToString("   ") }
            Thread {
                val bytes = FileExport.pdf(text)
                val name = FileExport.save(this, "business-report", "pdf", bytes)
                runOnUiThread { Toast.makeText(this, "সেভ হয়েছে: Downloads/TS Agent/$name", Toast.LENGTH_LONG).show() }
            }.start()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }
}
