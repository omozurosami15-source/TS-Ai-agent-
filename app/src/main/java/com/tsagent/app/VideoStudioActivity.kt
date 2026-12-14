package com.tsagent.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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

/**
 * Video studio: picks a gallery video (the newest, or by its number), reads its frames, writes the title,
 * description and hashtags, and hands the video with the caption to YouTube or TikTok. The final tap to post is yours.
 */
class VideoStudioActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private lateinit var col: LinearLayout
    private var clips: List<VideoStudio.Clip> = emptyList()
    private var chosen: VideoStudio.Clip? = null
    private var caption: VideoStudio.Caption? = null
    private var busy = ""
    private lateinit var pick: EditText
    private lateinit var title: EditText
    private lateinit var desc: EditText
    private lateinit var tags: EditText
    private lateinit var lang: EditText
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Entitlements.can(this, PlanRights.Feature.AI_TOOLS)) { finish(); return }
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        if (checkSelfPermission(android.Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED && android.os.Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.READ_MEDIA_VIDEO), 61)
        }
        draw()
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 61) { clips = VideoStudio.clips(this); draw() }
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(text("VIDEO STUDIO", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Pick a gallery video. The newest is used when you leave the number empty. The AI looks at the video and writes the title, description and hashtags. You check them, then send the video to YouTube or TikTok and press publish there.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(12)) })

        col.addView(label("1  WHICH VIDEO"))
        pick = field("number from the list, or empty for the newest", "")
        col.addView(pick)
        col.addView(button("LOAD MY GALLERY VIDEOS", cyan) {
            if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.READ_MEDIA_VIDEO), 61); return@button
            }
            clips = VideoStudio.clips(this); draw()
        })
        if (clips.isNotEmpty()) {
            col.addView(label("NEWEST FIRST"))
            for ((i, c) in clips.take(12).withIndex()) col.addView(card("${i + 1}.  ${c.name}  (${c.seconds}s)") { pick.setText((i + 1).toString()) })
        }

        col.addView(label("2  LANGUAGE OF THE CAPTION"))
        lang = field("English or Bangla", "English")
        col.addView(lang)
        col.addView(button("ANALYSE VIDEO AND WRITE THE CAPTION", green) { analyse() })
        if (busy.isNotEmpty()) col.addView(text(busy, 13f, cyan, true).apply { setPadding(0, dp(8), 0, 0) })

        val c = caption
        col.addView(label("3  CHECK AND EDIT"))
        title = field("title", c?.title ?: "")
        desc = field("description", c?.description ?: "", 6)
        tags = field("hashtags", c?.hashtags?.joinToString(" ") ?: "")
        col.addView(title); col.addView(desc); col.addView(tags)
        if (c != null) col.addView(text("Kind of video: ${c.kind}", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(6), 0, 0) })

        col.addView(label("4  SEND TO A PLATFORM"))
        col.addView(button("COPY TITLE, DESCRIPTION AND HASHTAGS", green) { copy() })
        col.addView(button("SHARE VIDEO TO YOUTUBE", 0xFFFF3B5C.toInt()) { share("com.google.android.youtube") })
        col.addView(button("SHARE VIDEO TO TIKTOK", cyan) { share("com.zhiliaoapp.musically") })
        col.addView(text("The video and the caption are handed to the app. Press publish in that app yourself. Direct upload with no tap needs the YouTube or TikTok developer connection, which is not set up in this version.", 11f, 0xFF6F8577.toInt()).apply { setPadding(0, dp(10), 0, 0) })
    }

    private fun chosenClip(): VideoStudio.Clip? {
        val list = clips.ifEmpty { VideoStudio.clips(this).also { clips = it } }
        if (list.isEmpty()) return null
        val n = pick.text.toString().trim().toIntOrNull()
        return if (n == null) list.first() else list.getOrNull(n - 1)
    }

    private fun analyse() {
        val clip = chosenClip() ?: return toast("No video found. Allow video access and try again.")
        chosen = clip
        busy = "Looking at the video..."; draw()
        val language = lang.text.toString().trim().ifBlank { "English" }
        Thread {
            val res = try {
                val fr = VideoStudio.frames(this, clip.uri)
                if (fr.isEmpty()) throw Exception("Could not read frames from this video.")
                VideoStudio.writeCaption(this, clip.name, clip.seconds, fr, "YouTube and TikTok", language)
            } catch (e: Exception) { null to (e.message ?: "Failed") }
            runOnUiThread {
                val cap = (res as? Pair<*, *>)?.first as? VideoStudio.Caption
                if (cap != null) { caption = cap; busy = "Caption ready. Check it below."; }
                else { busy = "Could not write the caption: " + (res.second as? String ?: "") }
                draw()
            }
        }.start()
    }

    private fun copy() {
        val text = listOf(title.text.toString().trim(), desc.text.toString().trim(), tags.text.toString().trim()).filter { it.isNotEmpty() }.joinToString("\n\n")
        if (text.isEmpty()) return toast("Write the caption first")
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("caption", text))
        toast("Copied")
    }

    private fun share(pkg: String) {
        val clip = chosen ?: chosenClip() ?: return toast("Pick a video first")
        val i = Intent(Intent.ACTION_SEND).setType("video/*").putExtra(Intent.EXTRA_STREAM, clip.uri)
            .putExtra(Intent.EXTRA_TEXT, listOf(title.text.toString().trim(), desc.text.toString().trim(), tags.text.toString().trim()).filter { it.isNotEmpty() }.joinToString("\n\n"))
            .setPackage(pkg).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { startActivity(i) } catch (e: Exception) { toast("This app is not installed") }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String, onTap: () -> Unit) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        setOnClickListener { onTap() }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun field(hint: String, value: String, lines: Int = 1) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f; minLines = lines
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
}
