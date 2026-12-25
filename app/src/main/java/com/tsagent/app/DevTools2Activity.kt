package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Developer tools (blueprint 2.5), on the phone: XML, Markdown to HTML, SQL, CSS gradient, minify. */
class DevTools2Activity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var input: EditText
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ডেভেলপার সরঞ্জাম ২", "XML, Markdown, SQL, CSS গ্রেডিয়েন্ট ও ছোট করা (ফোনে)।", { finish() }))
        input = EditText(this).apply { hint = "এখানে কোড বা লেখা দিন"; minLines = 5; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@DevTools2Activity, radius = 16) }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@DevTools2Activity, radius = 14) }
        col.addView(AppUi.button(this, "XML সুন্দর করে সাজাও", Theme.C) { out.text = run { try { DevTools2.formatXml(input.text.toString()) } catch (e: Exception) { "XML ঠিক নয়: " + (e.message ?: "") } } }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Markdown থেকে HTML", Theme.C) { out.text = DevTools2.markdownToHtml(input.text.toString()) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "SQL সাজাও", Theme.C) { out.text = DevTools2.formatSql(input.text.toString()) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "CSS ছোট করো", Theme.G) { out.text = DevTools2.minify(input.text.toString(), css = true) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "JS ছোট করো (সাবধানে, ফল যাচাই করুন)", Theme.G) { out.text = DevTools2.minify(input.text.toString(), css = false) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "CSS গ্রেডিয়েন্ট (প্রথম দুটো রং, প্রথম লাইনে)", Theme.G) {
            val parts = input.text.toString().trim().split(Regex("\\s+"))
            out.text = if (parts.size >= 2) DevTools2.cssGradient(parts[0], parts[1], "to right") else "দুটো রং লিখুন, যেমন #00ff9c #00e5ff"
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
