package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.ByteArrayOutputStream

/** দৃষ্টি: pick a photo or a video, or look at the screen, and get what is there and what is wrong. */
class EyesActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var question: EditText
    private lateinit var answer: TextView
    private var status = ""
    private var pendingKind = ""
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "দৃষ্টি", "ছবি বা ভিডিও দিন, অথবা স্ক্রিন দেখান। কী আছে আর কী সমস্যা, বলে দেবে।", { finish() }))
        question = EditText(this).apply {
            hint = "কী জানতে চান? (না লিখলে নিজে বুঝে বলবে)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f; minLines = 2
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = AppUi.card(this@EyesActivity, radius = 18)
        }
        col.addView(question, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Give photo", Theme.G) { pick("image/*", "img") }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Give video", Theme.C) { pick("video/*", "vid") }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "See screen (now)", Theme.A) { lookAtScreen() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        answer = TextView(this).apply { text = status; textSize = 15f; setTextColor(Theme.TX); setLineSpacing(0f, 1.35f); setPadding(0, dp(14), 0, 0) }
        col.addView(answer)
    }

    private fun pick(mime: String, kind: String) {
        pendingKind = kind
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime), 411)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 411 || res != RESULT_OK) return
        val uri = data?.data ?: return
        val q = question.text.toString().trim()
        status = "দেখছি..."; answer.text = status
        Thread {
            val msg = try {
                val mime = contentResolver.getType(uri) ?: ""
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw Exception("ফাইল পড়া যায়নি।")
                if (pendingKind == "img" || mime.startsWith("image/")) {
                    Eyes.image(this, bytes, q)
                } else {
                    val frames = if (bytes.size > 18_000_000) VideoStudio.frames(this, uri) else emptyList()
                    Eyes.video(this, bytes, if (mime.isBlank()) "video/mp4" else mime, q, frames)
                }
            } catch (e: Exception) { "দেখতে পারিনি: " + (e.message ?: "") }
            runOnUiThread { answer.text = msg }
        }.start()
    }

    private fun lookAtScreen() {
        answer.text = "স্ক্রিন দেখছি..."
        Eyes.screen(this, question.text.toString().trim()) { msg -> runOnUiThread { answer.text = msg } }
    }
}
