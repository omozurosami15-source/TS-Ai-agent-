package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject

/**
 * AI chart page: the AI turns a topic into a title, labelled numbers and a short script.
 * The chart is drawn on the phone and saved as a PNG. The script can go to the voice studio.
 * A video from this is not made here yet: that needs a video-generation service and its key.
 */
class ChartStudioActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var topic: EditText
    private lateinit var out: TextView
    private lateinit var chartView: ImageView
    private var script = ""
    private var chartBitmap: Bitmap? = null
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "AI চার্ট", "একটা বিষয় লিখুন: AI চার্টের তথ্য, চার্ট ও ভিডিওর স্ক্রিপ্ট বানাবে।", { finish() }))
        topic = EditText(this).apply { hint = "যেমন: ২০২৫ সালে বাংলাদেশে মোবাইল ব্যবহার বৃদ্ধি"; minLines = 2; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ChartStudioActivity, radius = 16) }
        col.addView(topic, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "চার্ট ও স্ক্রিপ্ট বানাও") { build() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        chartView = ImageView(this).apply { adjustViewBounds = true }
        col.addView(chartView, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ChartStudioActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "চার্ট ছবি সেভ করো", Theme.C) { saveChart() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "স্ক্রিপ্ট দিয়ে ভয়েস বানাও", Theme.G) {
            if (script.isBlank()) Toast.makeText(this, "আগে চার্ট ও স্ক্রিপ্ট বানান", Toast.LENGTH_SHORT).show()
            else startActivity(Intent(this, VoiceStudioActivity::class.java).putExtra("prefill", script))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }

    private fun build() {
        val t = topic.text.toString().trim()
        if (t.isEmpty()) { Toast.makeText(this, "বিষয় লিখুন", Toast.LENGTH_SHORT).show(); return }
        out.text = "AI তথ্য বানাচ্ছে..."
        Thread {
            val res = try {
                Llm.complete(this, "Reply with ONLY one JSON object, no other text: {\"title\":\"...\",\"labels\":[\"...\"],\"values\":[number,...],\"script\":\"...\"}. Labels and values must have the same length (4 to 6). Use real, known figures only; if a figure is not known, say so in the script and keep it out of values.", t, 1200, false)
            } catch (e: Exception) { "" }
            val j = try { JSONObject(res.substringAfter("{").let { "{" + it.substringBeforeLast("}") + "}" }) } catch (e: Exception) { null }
            main.post {
                if (j == null) { out.text = "AI থেকে ঠিক তথ্য আসেনি। আবার চেষ্টা করুন বা বিষয়টি আরও স্পষ্ট করে লিখুন।"; return@post }
                val labels = j.optJSONArray("labels"); val values = j.optJSONArray("values")
                val n = minOf(labels?.length() ?: 0, values?.length() ?: 0)
                if (n < 2) { out.text = "চার্টের তথ্য পূর্ণ আসেনি।"; return@post }
                val ls = (0 until n).map { labels!!.optString(it) }
                val vs = (0 until n).map { values!!.optDouble(it, 0.0).toFloat() }
                chartBitmap = drawBars(j.optString("title"), ls, vs)
                chartView.setImageBitmap(chartBitmap)
                script = j.optString("script")
                out.text = j.optString("title") + "\n\n" + script
            }
        }.start()
    }

    private fun drawBars(title: String, labels: List<String>, values: List<Float>): Bitmap {
        val w = 1080; val h = 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(0xFF101416.toInt())
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF00FF9C.toInt(); textSize = 56f; isFakeBoldText = true }
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 36f; textAlign = Paint.Align.CENTER }
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF22D3EE.toInt() }
        c.drawText(title.take(40), 60f, 120f, tp)
        val max = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val top = 220f; val bottom = 950f; val slot = (w - 120f) / labels.size
        for ((i, v) in values.withIndex()) {
            val barH = (bottom - top) * v / max
            val x = 60f + i * slot + slot * 0.2f
            c.drawRoundRect(RectF(x, bottom - barH, x + slot * 0.6f, bottom), 18f, 18f, bp)
            c.drawText(String.format("%.0f", v), x + slot * 0.3f, bottom - barH - 12f, lp)
            c.drawText(labels[i].take(12), x + slot * 0.3f, bottom + 50f, lp)
        }
        return bmp
    }

    private fun saveChart() {
        val b = chartBitmap ?: run { Toast.makeText(this, "আগে চার্ট বানান", Toast.LENGTH_SHORT).show(); return }
        val bos = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, bos)
        val name = "chart-${System.currentTimeMillis() / 1000}.png"
        FileOut.save(this, name, bos.toByteArray())
        Toast.makeText(this, "সেভ হয়েছে: Downloads/TS Agent/$name", Toast.LENGTH_LONG).show()
    }
}
