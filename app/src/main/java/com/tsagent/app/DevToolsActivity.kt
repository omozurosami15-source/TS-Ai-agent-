package com.tsagent.app

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** Developer tools, offline: JSON format and check, SHA-256 and MD5 hash, and a regex tester. */
class DevToolsActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var input: EditText
    private lateinit var extra: EditText
    private lateinit var out: TextView
    private var tool = "json"
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Developer Tools")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Developer Tools", "অফলাইন: JSON, Hash, Regex। ইন্টারনেট লাগে না।", { finish() }))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in listOf("json" to "JSON", "hash" to "HASH", "regex" to "REGEX")) row.addView(AppUi.pill(this, label, tool == k) { tool = k; show() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), dp(12), dp(3), 0) })
        col.addView(row, LinearLayout.LayoutParams(-1, -2))
        input = EditText(this).apply { hint = when (tool) { "json" -> "JSON লিখুন বা পেস্ট করুন"; "hash" -> "যে লেখার হ্যাশ চান"; else -> "লেখা (টেস্ট করার জন্য)" }
            setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 4; setPadding(dp(14), dp(12), dp(14), dp(12))
            background = AppUi.card(this@DevToolsActivity, radius = 16) }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        if (tool == "regex") {
            extra = EditText(this).apply { hint = "Regex, যেমন [0-9]+"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12))
                background = AppUi.card(this@DevToolsActivity, radius = 16) }
            col.addView(extra, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        val label = when (tool) { "json" -> "FORMAT / CHECK"; "hash" -> "SHA-256 ও MD5 দেখাও"; else -> "মিল খোঁজো" }
        col.addView(AppUi.solid(this, label) { out.text = run() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); typeface = Typeface.MONOSPACE; setTextIsSelectable(true); setPadding(dp(12), dp(12), dp(12), dp(12)); minHeight = dp(80)
            background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.C); cornerRadius = dp(14).toFloat() } }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun run(): String {
        val t = input.text.toString()
        return try {
            when (tool) {
                "json" -> {
                    val s = t.trim()
                    if (s.startsWith("[")) JSONArray(s).toString(2) else JSONObject(s).toString(2)
                }.let { "✔ ঠিক আছে\n$it" }
                "hash" -> {
                    fun hex(alg: String) = MessageDigest.getInstance(alg).digest(t.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
                    "SHA-256: ${hex("SHA-256")}\nMD5: ${hex("MD5")}"
                }
                else -> {
                    val m = Regex(extra.text.toString()).findAll(t).map { it.value }.toList()
                    if (m.isEmpty()) "কোনো মিল নেই" else "${m.size} টা মিল:\n" + m.joinToString("\n")
                }
            }
        } catch (e: Exception) { "✖ ভুল: " + (e.message ?: "এই লেখা চেক করা যায়নি") }
    }
}
