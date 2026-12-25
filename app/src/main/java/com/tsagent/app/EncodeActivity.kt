package com.tsagent.app

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.URLDecoder
import java.net.URLEncoder

/** Encode and Decode: Base64, URL and HTML, with a result box. */
class EncodeActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var input: EditText
    private lateinit var result: TextView
    private var mode = "Base64"
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Encode and Decode")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Encode and Decode", "Base64, URL and HTML.", { finish() }))
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (m in listOf("Base64", "URL", "HTML")) tabs.addView(AppUi.pill(this, m.uppercase(), mode == m) { mode = m; show() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        col.addView(tabs, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        input = EditText(this).apply {
            hint = "Enter text..."; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f; minLines = 4
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
        }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(AppUi.solid(this, "ENCODE") { result.text = run(true) }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(6), 0) })
        row.addView(AppUi.solid(this, "DECODE") { result.text = run(false) }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(TextView(this).apply { text = "Result:"; textSize = 13f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(14), 0, dp(6)) })
        result = TextView(this).apply {
            text = "Your result will appear here..."; textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true)
            minHeight = dp(90); setPadding(dp(14), dp(12), dp(14), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.C); cornerRadius = dp(16).toFloat() }, Theme.C)
        }
        col.addView(result, LinearLayout.LayoutParams(-1, -2))
    }

    private fun run(encode: Boolean): String {
        val t = input.text.toString()
        if (t.isEmpty()) return "Type something first."
        return try {
            when (mode) {
                "Base64" -> if (encode) android.util.Base64.encodeToString(t.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
                            else String(android.util.Base64.decode(t.trim(), android.util.Base64.DEFAULT), Charsets.UTF_8)
                "URL" -> if (encode) URLEncoder.encode(t, "UTF-8") else URLDecoder.decode(t, "UTF-8")
                else -> if (encode) t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
                        else t.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&amp;", "&")
            }
        } catch (e: Exception) { "Could not convert this text. Check the input." }
    }
}
