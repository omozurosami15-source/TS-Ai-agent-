package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Source check page: paste a text with links, get each link checked (opens, kind of site, title, warnings). */
class SourceCheckActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var input: EditText
    private lateinit var out: TextView
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "সোর্স যাচাই", "লেখায় থাকা লিংকগুলো খুলে দেখা হয়: খুলছে কিনা, কোন ধরনের সাইট, শিরোনাম, সতর্কতা।", { finish() }))
        input = EditText(this).apply { hint = "লেখা বা লিংক পেস্ট করুন"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 4; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@SourceCheckActivity, radius = 16) }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "যাচাই করো") {
            out.text = "যাচাই চলছে..."
            val t = input.text.toString()
            Thread { val r = SourceCheck.report(t); main.post { out.text = r } }.start()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@SourceCheckActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
