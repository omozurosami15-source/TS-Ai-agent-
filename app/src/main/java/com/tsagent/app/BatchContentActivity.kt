package com.tsagent.app

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Batch content: up to 10 topics (one per line). For each topic, in turn: a researcher's notes, a script, a caption
 * with hashtags, a chart (AI figures, drawn on the phone), and optionally a voice (OpenAI text to speech).
 * Each topic's files go to Downloads/TS Agent. Results are kept and listed, with the status of every topic.
 */
class BatchContentActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var topics: EditText
    private lateinit var out: TextView
    private val main = Handler(Looper.getMainLooper())
    private var withVoice = false
    private var withChart = true
    private val lines = mutableListOf<String>()
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "ব্যাচ কনটেন্ট", "একসাথে ১০টা বিষয় পর্যন্ত: স্ক্রিপ্ট, ক্যাপশন, চার্ট ও ভয়েস।", { finish() }))
        topics = EditText(this).apply { hint = "প্রতি লাইনে একটা বিষয় (সর্বোচ্চ ১০টি)"; minLines = 6; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@BatchContentActivity, radius = 16) }
        col.addView(topics, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.toggle(this, "Make chart", withChart) { _ -> withChart = !withChart; draw() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.toggle(this, "Also make voice (needs OpenAI key)", withVoice) { _ -> withVoice = !withVoice; draw() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.solid(this, "Start batch") { start() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@BatchContentActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(TextView(this).apply { text = "আগের ফল"; textSize = 15f; setTextColor(Theme.C); setPadding(0, dp(14), 0, dp(4)) })
        col.addView(TextView(this).apply { text = results(); textSize = 12f; setTextColor(Theme.TX); setTextIsSelectable(true); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@BatchContentActivity, radius = 14) })
    }

    private fun results(): String {
        val a = try { JSONArray(Profiles.prefs(this).getString("batch_results", "[]")) } catch (e: Exception) { JSONArray() }
        if (a.length() == 0) return "এখনো কোনো ব্যাচ চালানো হয়নি।"
        return (a.length() - 1 downTo 0).joinToString("\n\n") { i ->
            val r = a.getJSONObject(i)
            "[" + r.optString("status") + "] " + r.optString("topic") + "\n" + r.optString("files")
        }
    }

    private fun saveResult(topic: String, status: String, files: String) {
        val a = try { JSONArray(Profiles.prefs(this).getString("batch_results", "[]")) } catch (e: Exception) { JSONArray() }
        a.put(JSONObject().put("topic", topic).put("status", status).put("files", files).put("t", System.currentTimeMillis()))
        val keep = JSONArray(); for (i in maxOf(0, a.length() - 100) until a.length()) keep.put(a.getJSONObject(i))
        Profiles.prefs(this).edit().putString("batch_results", keep.toString()).apply()
    }

    private fun start() {
        val list = topics.text.toString().lines().map { it.trim() }.filter { it.isNotEmpty() }.take(10)
        if (list.isEmpty()) { Toast.makeText(this, "অন্তত একটি বিষয় লিখুন", Toast.LENGTH_SHORT).show(); return }
        out.text = "শুরু হচ্ছে... ${list.size}টি বিষয়"
        Thread {
            val log = StringBuilder()
            for ((i, topic) in list.withIndex()) {
                main.post { out.text = "বিষয় ${i + 1}/${list.size}: $topic" }
                val files = mutableListOf<String>()
                try {
                    val stamp = System.currentTimeMillis() / 1000 + i
                    val script = Llm.complete(this, "You are a short-video writer. Write a 45-second script in the owner's language: a 3-second hook, 4 to 5 scenes with the spoken line and the on-screen text, and a call to action.", topic, 900, false)
                    val caption = Llm.complete(this, "Write one short caption and 5 hashtags for this script. No claims that are not in the script.", script, 300, false)
                    val name = "batch-$stamp"
                    FileOut.save(this, "$name-script.txt", script.toByteArray(Charsets.UTF_8)).also { files += "$name-script.txt" }
                    FileOut.save(this, "$name-caption.txt", caption.toByteArray(Charsets.UTF_8)).also { files += "$name-caption.txt" }
                    if (withChart) chartFor(topic)?.let { bmp ->
                        val bos = java.io.ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
                        FileOut.save(this, "$name-chart.png", bos.toByteArray()); files += "$name-chart.png"
                    }
                    if (withVoice) voiceFor(script)?.let { bytes ->
                        FileOut.save(this, "$name-voice.mp3", bytes); files += "$name-voice.mp3"
                    }
                    saveResult(topic, "done", files.joinToString(", "))
                    log.append("✔ ").append(topic).append("\n")
                } catch (e: Exception) {
                    saveResult(topic, "failed", e.message ?: "")
                    log.append("✖ ").append(topic).append(" (").append(e.message ?: "").append(")\n")
                }
            }
            main.post { out.text = "শেষ। \n" + log.toString(); draw() }
        }.start()
    }

    /** AI figures for a bar chart, then drawn on the phone. Null when the figures are not usable. */
    private fun chartFor(topic: String): Bitmap? {
        val res = try { Llm.complete(this, "Reply with ONLY one JSON object: {\"title\":\"...\",\"labels\":[...],\"values\":[...]}. Use only known figures; 4 to 6 items.", topic, 500, false) } catch (e: Exception) { return null }
        val j = try { JSONObject(res.substringAfter("{").let { "{" + it.substringBeforeLast("}") + "}" }) } catch (e: Exception) { return null }
        val l = j.optJSONArray("labels") ?: return null; val v = j.optJSONArray("values") ?: return null
        val n = minOf(l.length(), v.length()); if (n < 2) return null
        return drawBars(j.optString("title"), (0 until n).map { l.optString(it) }, (0 until n).map { v.optDouble(it, 0.0).toFloat() })
    }

    private fun drawBars(title: String, labels: List<String>, values: List<Float>): Bitmap {
        val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFF101416.toInt())
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF00FF9C.toInt(); textSize = 56f; isFakeBoldText = true }
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 36f; textAlign = Paint.Align.CENTER }
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF22D3EE.toInt() }
        c.drawText(title.take(40), 60f, 120f, tp)
        val max = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val top = 220f; val bottom = 950f; val slot = (1080 - 120f) / labels.size
        for ((i, v) in values.withIndex()) {
            val barH = (bottom - top) * v / max
            val x = 60f + i * slot + slot * 0.2f
            c.drawRoundRect(RectF(x, bottom - barH, x + slot * 0.6f, bottom), 18f, 18f, bp)
            c.drawText(String.format("%.0f", v), x + slot * 0.3f, bottom - barH - 12f, lp)
            c.drawText(labels[i].take(12), x + slot * 0.3f, bottom + 50f, lp)
        }
        return bmp
    }

    /** Voice for the script with the owner's OpenAI key. Null if no key or the call fails. */
    private fun voiceFor(script: String): ByteArray? {
        val key = Llm.openaiKey(this); if (key.isBlank()) return null
        return try {
            val c = URL("https://api.openai.com/v1/audio/speech").openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 120000
            c.setRequestProperty("Authorization", "Bearer $key"); c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(JSONObject().put("model", "tts-1").put("input", script.take(4000)).put("voice", "alloy").put("response_format", "mp3").toString().toByteArray(Charsets.UTF_8)) }
            if (c.responseCode in 200..299) c.inputStream.use { it.readBytes() } else null
        } catch (e: Exception) { null }
    }
}
