package com.tsagent.app

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Live voice page: one button to start a natural voice conversation with Gemini, and a button to end it. */
class LiveVoiceActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private lateinit var status: TextView
    private lateinit var action: TextView
    private var live: LiveVoice? = null
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(20), dp(20), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(text("LIVE VOICE", 20f, green, true).apply { typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER })
        col.addView(text("Talk naturally, like a phone call. You can interrupt the answer by speaking. Uses your Gemini key.", 13f, 0xFF9BB5A8.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(18)) })
        status = text("Ready.", 16f, cyan, true).apply { gravity = Gravity.CENTER }
        col.addView(status, LinearLayout.LayoutParams(-1, -2))
        action = text("START LIVE VOICE", 15f, Color.BLACK, true).apply {
            gravity = Gravity.CENTER; setPadding(dp(18), dp(22), dp(18), dp(22))
            background = GradientDrawable().apply { setColor(green); shape = GradientDrawable.OVAL }
            setOnClickListener { onTap() }
        }
        col.addView(action, LinearLayout.LayoutParams(dp(200), dp(200)).apply { topMargin = dp(24); gravity = Gravity.CENTER_HORIZONTAL })
        col.addView(text("Needs: microphone permission, an internet connection, and a Gemini key in Settings. Long conversations use Gemini usage.", 12f, 0xFF6F8577.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0) })
    }

    private fun onTap() {
        val l = live
        if (l != null && l.isRunning) { l.stop(); live = null; render(false); return }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 77); return
        }
        val nl = LiveVoice(this) { s -> runOnUiThread { status.text = s; if (s.startsWith("Ended") || s.startsWith("Live voice stopped")) render(false) } }
        live = nl
        render(true)
        nl.start(system())
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 77 && res.firstOrNull() == PackageManager.PERMISSION_GRANTED) onTap()
        else status.text = "Microphone permission is needed for live voice."
    }

    /** The assistant's identity and the owner facts, so the voice talks the same way as the chat. */
    private fun system(): String = "You are MISS SARA, a warm, quick voice assistant from TS Agent, made by Tarek. " +
        "Speak in the language the person uses (Bangla or English). Keep answers short and natural, like a phone call. " +
        "Use English letters for the names Tarek, MISS SARA and TS Agent. " + OwnerInfo.block(this)

    private fun render(on: Boolean) {
        action.text = if (on) "END" else "START LIVE VOICE"
        action.setTextColor(if (on) Color.WHITE else Color.BLACK)
        (action.background as GradientDrawable).setColor(if (on) 0xFFFF3B5C.toInt() else green)
        if (!on) status.text = "Ready."
    }

    override fun onDestroy() { live?.stop(); super.onDestroy() }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
}
