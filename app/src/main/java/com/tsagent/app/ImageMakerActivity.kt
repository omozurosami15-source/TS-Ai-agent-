package com.tsagent.app

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.ByteArrayOutputStream

/**
 * Logo and image maker: write a name or a description, the AI makes an original picture (logo, poster, thumbnail).
 * The AI runs on the server with the server's key; you need to be logged in. The result can be saved as PNG.
 */
class ImageMakerActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var prompt: EditText
    private lateinit var status: TextView
    private lateinit var preview: ImageView
    private var last: Bitmap? = null
    private var style = "app_logo"
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "Logo & Image Maker", "নাম বা বর্ণনা লিখুন। AI একটা নতুন, নিজস্ব ছবি বানিয়ে দেবে।", { finish() }))
        prompt = EditText(this).apply { hint = "যেমন: TS Shop, সবুজ-কালো নিয়ন, শপিং ব্যাগ আর তারা"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 3
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ImageMakerActivity, radius = 16) }
        col.addView(prompt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val styles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in listOf("app_logo" to "অ্যাপ লোগো", "poster" to "পোস্টার", "thumbnail" to "থাম্বনেইল", "icon_set" to "আইকন সেট")) styles.addView(AppUi.pill(this, label, style == k) { style = k; recreate() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(8), dp(2), 0) })
        col.addView(styles, LinearLayout.LayoutParams(-1, -2))
        col.addView(AppUi.solid(this, "ছবি বানাও") { make() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        status = TextView(this).apply { textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, dp(8)) }
        col.addView(status)
        preview = ImageView(this).apply { adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER }
        col.addView(preview, LinearLayout.LayoutParams(-1, -2))
        col.addView(AppUi.button(this, "PNG হিসেবে সেভ করো", Theme.C) {
            val b = last ?: run { status.text = "আগে একটা ছবি বানাও।"; return@button }
            val bos = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, bos)
            FileOut.save(this, "image-${System.currentTimeMillis() / 1000}.png", bos.toByteArray())
            status.text = "সেভ হয়েছে: Downloads/TS Agent"
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun make() {
        val text = prompt.text.toString().trim()
        if (text.isEmpty()) { status.text = "আগে লিখুন কী বানাবেন।"; return }
        val token = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }
        if (token.isNullOrBlank() || Config.AI_SERVER.isBlank()) { status.text = "আগে লগইন করুন এবং AI সার্ভার সেট থাকতে হবে।"; return }
        status.text = "ছবি বানানো হচ্ছে... কিছুক্ষণ লাগতে পারে।"
        Thread {
            try {
                val c = URL(Config.AI_SERVER.trimEnd('/') + "/api.php").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 180000
                c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $token")
                c.outputStream.use { it.write(JSONObject().put("action", "image").put("prompt", text).put("style", style).toString().toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                val body = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val j = JSONObject(if (body.isBlank()) "{}" else body)
                if (code >= 400) throw Exception(j.optString("error", "সার্ভার সাড়া দেয়নি ($code)"))
                val bytes = android.util.Base64.decode(j.getString("image"), android.util.Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                runOnUiThread { last = bmp; preview.setImageBitmap(bmp); status.text = "হয়েছে। সেভ করতে নিচের বোতাম চাপুন।" }
            } catch (e: Exception) { runOnUiThread { status.text = "হয়নি: " + (e.message ?: "") } }
        }.start()
    }
}
