package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Subtitle generator: pick a short video (up to about 18 MB), get SRT subtitles from Gemini, save the .srt file. */
class SubtitleActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private lateinit var col: LinearLayout
    private var video: ByteArray? = null
    private var mime = "video/mp4"
    private var srt: String? = null
    private var status = ""
    private lateinit var lang: EditText
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(text("SUBTITLES", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Gemini listens to the video and writes timed subtitles (SRT). Works best with short videos under about 18 MB.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })
        col.addView(button(if (video == null) "CHOOSE A VIDEO" else "VIDEO CHOSEN (tap to change)", cyan) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*"), 91)
        })
        lang = field("subtitle language, e.g. English or Bangla", "English")
        col.addView(lang)
        col.addView(button("CREATE SUBTITLES", green) { create() })
        srt?.let { s ->
            col.addView(text(s.take(1500), 12f, Color.WHITE).apply { background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10)); typeface = Typeface.MONOSPACE })
            col.addView(button("SAVE .srt FILE TO DOWNLOADS", cyan) {
                val uri = FileOut.save(this, "subtitles-${System.currentTimeMillis() / 1000}.srt", s.toByteArray(Charsets.UTF_8))
                Toast.makeText(this, if (uri == null) "Could not save" else "Saved to Downloads/TS Agent", Toast.LENGTH_SHORT).show()
            })
        }
        if (status.isNotEmpty()) col.addView(text(status, 13f, cyan, true).apply { setPadding(0, dp(12), 0, 0) })
    }

    private fun create() {
        val v = video ?: return run { status = "Choose a video first."; draw() }
        status = "Listening and writing the subtitles... this can take a minute."; draw()
        val language = lang.text.toString().trim().ifBlank { "English" }
        Thread {
            val res = try { MediaTools.subtitles(this, v, mime, language) to "" } catch (e: Exception) { null to (e.message ?: "Failed") }
            runOnUiThread { srt = res.first; status = if (res.first != null) "Subtitles ready." else res.second; draw() }
        }.start()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 91 || res != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw Exception("cannot open")
            if (bytes.size > 18_000_000) { status = "This video is too big (limit about 18 MB). Choose a shorter one."; draw(); return }
            video = bytes; mime = contentResolver.getType(uri) ?: "video/mp4"; srt = null
            status = "Video chosen."
        } catch (e: Exception) { status = "Could not open the video." }
        draw()
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
}
