package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Video and voice to text: pick a video or an audio file (up to 24 MB); the server writes down the spoken words.
 * Needs the owner's server key for speech to text (set on the website); you need to be logged in.
 */
class TranscribeActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private val pick = 731
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ভিডিও ও ভয়েসের লেখা", "ভিডিও বা অডিও দিন, কী বলা হচ্ছে তা লিখে দেওয়া হবে (২৪ MB পর্যন্ত)।", { finish() }))
        col.addView(AppUi.solid(this, "ভিডিও বা অডিও বাছাই করো") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("video/*", "audio/*")), pick)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@TranscribeActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "লেখা কপি করো", Theme.C) {
            getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("text", out.text))
            Toast.makeText(this, "কপি হয়েছে", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != pick || res != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        val mime = contentResolver.getType(uri) ?: "video/mp4"
        val name = (uri.lastPathSegment ?: "media").substringAfterLast('/')
        out.text = "লেখা তৈরি হচ্ছে... ভিডিওর দৈর্ঘ্য অনুযায়ী কিছুক্ষণ লাগতে পারে।"
        Thread {
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw Exception("ফাইলটি পড়া যায়নি")
                if (bytes.size > 24 * 1024 * 1024) throw Exception("ফাইলটি ২৪ MB-র বেশি। ছোট ফাইল দিন বা শুধু অডিও।")
                val token = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }
                if (token.isNullOrBlank() || Config.AI_SERVER.isBlank()) throw Exception("আগে লগইন করুন এবং AI সার্ভার সেট থাকতে হবে।")
                val body = JSONObject().put("action", "transcribe")
                    .put("name", name).put("mime", mime).put("data", android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP))
                val c = URL(Config.AI_SERVER.trimEnd('/') + "/api.php").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 600000
                c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $token")
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val j = JSONObject(if (text.isBlank()) "{}" else text)
                if (code >= 400) throw Exception(j.optString("error", "সার্ভার সাড়া দেয়নি ($code)"))
                runOnUiThread { out.text = j.optString("text").ifBlank { "এই ফাইলে কোনো কথা পাওয়া যায়নি।" } }
            } catch (e: Exception) { runOnUiThread { out.text = "হয়নি: " + (e.message ?: "") } }
        }.start()
    }
}
