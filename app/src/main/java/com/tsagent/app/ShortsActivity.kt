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
import java.io.File

/**
 * Shorts maker. Works on videos you own and have on the phone. Pasting a YouTube link is not supported:
 * downloading other people's YouTube videos breaks YouTube's terms, so the app does not do it.
 */
class ShortsActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private val amber = Theme.A
    private lateinit var col: LinearLayout
    private var video: ByteArray? = null
    private var mime = "video/mp4"
    private var videoUri: android.net.Uri? = null
    private var segments: List<ShortsMaker.Segment> = emptyList()
    private var status = ""
    private lateinit var count: EditText
    private lateinit var secs: EditText
    private lateinit var lang: EditText
    private lateinit var link: EditText
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Shorts Maker")
        if (!Entitlements.can(this, PlanRights.Feature.AI_TOOLS)) { finish(); return }
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Shorts Maker", "Neon tools for your phone.", { finish() }))
        col.addView(text("Make several short clips from a long video of yours. Gemini finds the best parts; the phone cuts them without re-encoding. Up to about 18 MB per video.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })

        col.addView(label("LINK (not supported)"))
        link = field("YouTube link", "")
        col.addView(link)
        col.addView(button("CHECK LINK", amber) {
            status = "Downloading YouTube videos is against YouTube's terms, so this app does not do it. Download your own video from YouTube Studio, then choose it below."
            draw()
        })

        // the two tabs from the sheet: Select Clips and Record
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.addView(AppUi.pill(this, "SELECT CLIPS", true) { }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(4), 0) })
        tabs.addView(AppUi.pill(this, "RECORD", false) { startActivity(Intent(this, ScreenRecorderActivity::class.java)) }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(tabs, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(label("1  YOUR VIDEO"))
        col.addView(button(if (video == null) "CHOOSE A VIDEO FROM THE PHONE" else "VIDEO CHOSEN (tap to change)", cyan) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*"), 101)
        })

        col.addView(label("2  HOW MANY, HOW LONG"))
        col.addView(DesignStrip.build(this, listOf("shorts_style_city.png","shorts_style_mountain.png","shorts_style_neon_city.png", "shorts_maker_film_icon.png")) { }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        count = field("how many shorts, e.g. 5", "5")
        secs = field("seconds each (15 to 60), e.g. 30", "30")
        lang = field("language for titles, e.g. English or Bangla", "English")
        col.addView(count); col.addView(secs); col.addView(lang)
        col.addView(AppUi.solid(this, "GENERATE SHORT") { plan() })

        if (segments.isNotEmpty()) {
            col.addView(label("3  CLIPS PLANNED (${segments.size})"))
            for ((i, s) in segments.withIndex()) {
                col.addView(card("${i + 1}. ${s.title}\n${fmt(s.start)} to ${fmt(s.end)}  (${(s.end - s.start).toInt()} s)\n${s.hashtags.joinToString(" ")}"))
            }
            col.addView(button("CUT ALL CLIPS AND SAVE", green) { cutAll() })
        }
        if (status.isNotEmpty()) col.addView(card(status))
    }

    private fun fmt(sec: Double): String { val t = sec.toInt(); return "%02d:%02d".format(t / 60, t % 60) }

    private fun plan() {
        val v = video ?: return run { status = "Choose a video first."; draw() }
        val n = count.text.toString().toIntOrNull()?.coerceIn(1, 20) ?: 5
        val s = secs.text.toString().toIntOrNull()?.coerceIn(10, 90) ?: 30
        status = "Watching the video to find the best parts..."; draw()
        val language = lang.text.toString().trim().ifBlank { "English" }
        Thread {
            val res = try { ShortsMaker.plan(this, v, mime, n, s, language) to "" } catch (e: Exception) { null to (e.message ?: "Failed") }
            runOnUiThread {
                if (res.first != null) { segments = res.first!!; status = "Found ${segments.size} parts. Check them, then cut." }
                else { segments = emptyList(); status = res.second }
                draw()
            }
        }.start()
    }

    private fun cutAll() {
        val uri = videoUri ?: return run { status = "Choose the video again."; draw() }
        val list = segments
        status = "Cutting ${list.size} clips..."; draw()
        Thread {
            val done = ArrayList<String>()
            var error = ""
            for ((i, s) in list.withIndex()) {
                try {
                    val tmp = File(cacheDir, "short-$i.mp4")
                    ShortsMaker.cut(this, uri, s.start, s.end, tmp)
                    val name = "short-${System.currentTimeMillis() / 1000}-${i + 1}.mp4"
                    if (FileOut.save(this, name, tmp.readBytes()) != null) done += name
                    tmp.delete()
                } catch (e: Exception) { error = e.message ?: "cut failed" }
            }
            runOnUiThread {
                status = (if (done.isNotEmpty()) "Saved ${done.size} clip(s) to Downloads/TS Agent." else "No clip was saved.") +
                    (if (error.isNotEmpty()) " Last error: $error" else "")
                draw()
            }
        }.start()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 101 || res != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw Exception("cannot open")
            if (bytes.size > 18_000_000) { status = "This video is too big for Gemini (limit about 18 MB). Use a shorter or smaller video."; draw(); return }
            video = bytes; videoUri = uri; mime = contentResolver.getType(uri) ?: "video/mp4"; segments = emptyList()
            status = "Video chosen."
        } catch (e: Exception) { status = "Could not open the video." }
        draw()
    }

    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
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
