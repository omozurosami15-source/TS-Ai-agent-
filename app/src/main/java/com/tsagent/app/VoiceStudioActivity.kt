package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Voice studio: turns a script (Bangla or English) into an MP3 with the owner's OpenAI key (text to speech). */
class VoiceStudioActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private lateinit var input: EditText
    private val main = Handler(Looper.getMainLooper())
    private val voices = listOf("alloy", "nova", "onyx", "shimmer")
    private var voice = "alloy"
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ভয়েস স্টুডিও", "স্ক্রিপ্ট লিখুন, MP3 ভয়েস বানাবে (OpenAI API কী দিয়ে)।", { finish() }))
        input = EditText(this).apply { hint = "স্ক্রিপ্ট লিখুন..."; minLines = 6; setText(intent?.getStringExtra("prefill") ?: ""); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@VoiceStudioActivity, radius = 16) }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "কণ্ঠ: " + voice + " (বদলাতে চাপুন)", Theme.C) {
            voice = voices[(voices.indexOf(voice) + 1) % voices.size]; recreate()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "ভয়েস বানাও ও সেভ করো") { generate() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@VoiceStudioActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun generate() {
        val text = input.text.toString().trim()
        val key = Llm.openaiKey(this)
        if (text.isEmpty()) { Toast.makeText(this, "আগে স্ক্রিপ্ট লিখুন", Toast.LENGTH_SHORT).show(); return }
        if (key.isBlank()) { out.text = "আগে সেটিংসে OpenAI API কী বসান।"; return }
        out.text = "ভয়েস তৈরি হচ্ছে..."
        Thread {
            val result = try {
                val c = URL("https://api.openai.com/v1/audio/speech").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 120000
                c.setRequestProperty("Authorization", "Bearer $key"); c.setRequestProperty("Content-Type", "application/json")
                val body = JSONObject().put("model", "tts-1").put("input", text.take(4000)).put("voice", voice).put("response_format", "mp3")
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                if (c.responseCode !in 200..299) {
                    "ভয়েস হয়নি (সার্ভার ${c.responseCode}): " + (c.errorStream?.bufferedReader()?.use { it.readText() }?.take(160) ?: "")
                } else {
                    val bytes = c.inputStream.use { it.readBytes() }
                    val name = "voice-${System.currentTimeMillis() / 1000}.mp3"
                    FileOut.save(this, name, bytes)
                    "সেভ হয়েছে: Downloads/TS Agent/$name"
                }
            } catch (e: Exception) { "ভয়েস হয়নি: " + (e.message ?: "") }
            main.post { out.text = result }
        }.start()
    }
}
