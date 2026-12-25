package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Video generator: write a prompt, pick 5, 10 or 15 seconds, and the server makes the video (the model key stays on the server).
 * The app waits for the job, downloads the MP4 and saves it to Downloads/TS Agent.
 */
class VideoGenActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private val amber = Theme.A
    private val main = Handler(Looper.getMainLooper())
    private lateinit var col: LinearLayout
    private lateinit var prompt: EditText
    private var seconds = 5
    private var status = ""
    private var busy = false
    private var cancel = false
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Video Generator")
        if (!Entitlements.can(this, PlanRights.Feature.AI_TOOLS)) { finish(); return }
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    override fun onDestroy() { cancel = true; super.onDestroy() }

    private fun draw() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Video Generator", "Neon tools for your phone.", { finish() }))
        col.addView(text("Describe the video. It is made on the server, takes a few minutes, and is saved to Downloads/TS Agent. Each video costs about the rate of the model per second, so start with 5 seconds.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })
        prompt = EditText(this).apply {
            hint = "e.g. a cup of tea steaming on a wooden table, soft morning light, slow camera push-in"
            setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f; minLines = 4
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
        }
        col.addView(prompt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(label("LENGTH"))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (s in listOf(5, 10, 15)) {
            row.addView(text("$s s", 14f, if (seconds == s) Color.BLACK else green, true).apply {
                gravity = Gravity.CENTER; setPadding(dp(4), dp(12), dp(4), dp(12))
                background = box(green, if (seconds == s) green else Theme.PANEL)
                setOnClickListener { seconds = s; draw() }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        col.addView(row)
        col.addView(DesignStrip.build(this, listOf("video_generator_style_1.png","video_generator_style_2.png","video_generator_style_3.png","video_generator_style_4.png")) { }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(solidBtn(if (busy) "MAKING YOUR VIDEO..." else "GENERATE VIDEO") { if (!busy) start() })
        if (busy) col.addView(button("STOP WAITING", amber) { cancel = true; busy = false; status = "Stopped. The job may still finish on the server."; draw() })
        if (status.isNotEmpty()) col.addView(card(status))
    }

    private fun start() {
        val text = prompt.text.toString().trim()
        if (text.length < 5) { status = "Write a clear description first."; draw(); return }
        busy = true; cancel = false; status = "Sending the job..."; draw()
        val len = seconds
        Thread {
            try {
                val id = post(text, len)
                main.post { status = "Making the video. This can take a few minutes."; draw() }
                var tries = 0
                while (!cancel && tries < 90) {
                    Thread.sleep(8000)
                    tries++
                    val st = get(id)
                    if (st.optString("status") == "COMPLETED") {
                        val url = st.getString("url")
                        val bytes = download(url)
                        val name = "video-${System.currentTimeMillis() / 1000}.mp4"
                        val uri = FileOut.save(this, name, bytes)
                        main.post { busy = false; status = if (uri == null) "Could not save the video." else "Video saved to Downloads/TS Agent ($name)."; draw() }
                        return@Thread
                    }
                    if (st.optString("status") == "FAILED") throw Exception("The video model could not make this video. Try another description.")
                }
                if (!cancel) throw Exception("Took too long. Try again later.")
            } catch (e: Exception) {
                main.post { busy = false; status = e.message ?: "Something went wrong."; draw() }
            }
        }.start()
    }

    private fun post(text: String, len: Int): String {
        val body = JSONObject().put("prompt", text).put("duration", len).toString()
        val (code, res) = call("POST", "submit", body)
        if (code !in 200..299) throw Exception(res.optString("error", "Server error $code"))
        return res.getString("id")
    }

    private fun get(id: String): JSONObject {
        val (code, res) = call("GET", "status&id=" + java.net.URLEncoder.encode(id, "UTF-8"), null)
        if (code !in 200..299) throw Exception(res.optString("error", "Status error $code"))
        return res
    }

    private fun call(method: String, query: String, body: String?): Pair<Int, JSONObject> {
        val url = URL(Config.VIDEO_PROXY + "?action=" + query)
        val c = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 20000; readTimeout = 60000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-App-Token", Config.VIDEO_TOKEN)
            if (body != null) { doOutput = true; outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) } }
        }
        val code = c.responseCode
        val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: "{}"
        return code to (try { JSONObject(text) } catch (e: Exception) { JSONObject().put("error", "bad reply") })
    }

    private fun download(u: String): ByteArray {
        val c = (URL(u).openConnection() as HttpURLConnection).apply { connectTimeout = 20000; readTimeout = 120000 }
        return c.inputStream.use { it.readBytes() }
    }

    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
    }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }

    /** The solid bright main button from the sheet. */
    private fun solidBtn(label: String, onTap: () -> Unit = {}): TextView = AppUi.solid(this, label) { onTap() }
}
