package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL

/**
 * API Tester: send a request (GET, POST, PUT, DELETE) and see the status, headers and body.
 * Free: it uses the phone's own internet, no paid service. Only http and https addresses are allowed.
 * Use it only on APIs you own or are allowed to test.
 */
class ApiTesterActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var url: EditText
    private lateinit var headers: EditText
    private lateinit var body: EditText
    private lateinit var out: TextView
    private var method = "GET"
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun field(hint: String, lines: Int = 1): EditText = EditText(this).apply {
        this.hint = hint; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = lines
        inputType = if (lines > 1) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE else InputType.TYPE_CLASS_TEXT
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ApiTesterActivity, radius = 16)
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "API Tester", "একটা API-তে অনুরোধ পাঠিয়ে উত্তর দেখুন। শুধু নিজের বা অনুমোদিত API-তে ব্যবহার করুন।", { finish() }))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (m in listOf("GET", "POST", "PUT", "DELETE")) row.addView(AppUi.pill(this, m, method == m) { method = m; show() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(12), dp(2), 0) })
        col.addView(row, LinearLayout.LayoutParams(-1, -2))
        url = field("https://example.com/api")
        headers = field("হেডার (প্রতি লাইনে: নাম: মান)", 2)
        body = field("বডি (POST/PUT-এর জন্য)", 3)
        col.addView(url, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(headers, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(body, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "অনুরোধ পাঠাও") { Thread { val r = send(); runOnUiThread { out.text = r } }.start() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        out = TextView(this).apply { textSize = 12f; setTextColor(Theme.TX); typeface = android.graphics.Typeface.MONOSPACE; setTextIsSelectable(true); setPadding(dp(12), dp(12), dp(12), dp(12)); minHeight = dp(80)
            background = AppUi.card(this@ApiTesterActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun send(): String {
        val u = url.text.toString().trim()
        if (!(u.startsWith("https://") || u.startsWith("http://"))) return "ঠিকানা http:// বা https:// দিয়ে শুরু হতে হবে।"
        return try {
            val c = URL(u).openConnection() as HttpURLConnection
            c.requestMethod = method; c.connectTimeout = 15000; c.readTimeout = 20000
            headers.text.toString().lines().forEach { line ->
                val i = line.indexOf(':'); if (i > 0) c.setRequestProperty(line.substring(0, i).trim(), line.substring(i + 1).trim())
            }
            val payload = body.text.toString()
            if (payload.isNotEmpty() && (method == "POST" || method == "PUT")) {
                c.doOutput = true; c.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val stream = if (code < 400) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            val hdr = c.headerFields.filterKeys { it != null }.entries.joinToString("\n") { "${it.key}: ${it.value.joinToString(", ")}" }
            "স্ট্যাটাস: $code ${c.responseMessage ?: ""}\n\n--- হেডার ---\n$hdr\n\n--- উত্তর ---\n${text.take(20000)}"
        } catch (e: Exception) { "অনুরোধ যায়নি: " + (e.message ?: "ইন্টারনেট বা ঠিকানা দেখুন") }
    }
}
