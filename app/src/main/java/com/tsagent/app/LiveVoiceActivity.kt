package com.tsagent.app

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Live voice page: one button to start a natural voice conversation with Gemini, and a button to end it. */
class LiveVoiceActivity : Activity() {
    private var orb: VoiceOrbView? = null
    private var orbHolder: VoiceOrbView? = null
    private var abortBtn: TextView? = null
    private var stopPill: TextView? = null
    private val green = Theme.G
    private val cyan = Theme.C
    private lateinit var status: TextView
    private lateinit var action: TextView
    private var live: LiveVoice? = null
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Live Voice")
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(20), dp(20), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "Live Voice", "Talk naturally, like a phone call.", { finish() }))
        orb = VoiceOrbView(this)
        col.addView(orb, LinearLayout.LayoutParams(-1, dp(300)).apply { topMargin = dp(8) })
        col.addView(text("Talk naturally, like a phone call. You can interrupt the answer by speaking. Uses your Gemini key.", 13f, 0xFF9BB5A8.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(18)) })
        status = text("READY", 15f, Theme.C, true).apply { gravity = Gravity.CENTER; letterSpacing = 0.18f; setShadowLayer(12f, 0f, 0f, Theme.C) }
        orbHolder = orb
        abortBtn = TextView(this).apply {
            text = "ABORT"; textSize = 13f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setTextColor(Theme.RED)
            setPadding(dp(16), dp(8), dp(16), dp(8)); visibility = View.GONE
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.RED); cornerRadius = dp(20).toFloat() }, Theme.RED)
            setOnClickListener { live?.stop(); live = null; render(false); visibility = View.GONE }
        }
        col.addView(abortBtn, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(10); gravity = Gravity.CENTER_HORIZONTAL })
        val cards = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((title, value) in listOf("SIGNAL SCAN" to "Status: OK", "TODAY'S TASKS" to "0% Completed")) cards.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(12), dp(12), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
            addView(TextView(this@LiveVoiceActivity).apply { text = title; textSize = 11f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD) })
            addView(TextView(this@LiveVoiceActivity).apply { text = value; textSize = 12f; setTextColor(Theme.TX); setPadding(0, dp(6), 0, 0) })
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
        col.addView(cards, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        // the four provider chips from the sheet (Gemini, ChatGPT, Claude, Grok)
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (name in listOf("Gemini", "ChatGPT", "Claude", "Grok")) chips.addView(TextView(this).apply {
            text = name; textSize = 12f; gravity = Gravity.CENTER; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(6), dp(12), dp(6), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }, Theme.G)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        col.addView(chips, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        col.addView(status, LinearLayout.LayoutParams(-1, -2))
        action = text("START LIVE VOICE", 15f, Color.BLACK, true).apply {
            gravity = Gravity.CENTER; setPadding(dp(18), dp(22), dp(18), dp(22))
            setTextColor(Theme.G)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Theme.PANEL, Theme.BG)).apply {
                shape = GradientDrawable.OVAL; setStroke(dp(4), Theme.G)
            }
            setOnClickListener { onTap() }
        }
        col.addView(action, LinearLayout.LayoutParams(dp(200), dp(200)).apply { topMargin = dp(24); gravity = Gravity.CENTER_HORIZONTAL })
        // the wide Stop pill from the sheet, shown while listening
        stopPill = TextView(this).apply {
            textSize = 15f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setTextColor(Theme.G)
            setPadding(dp(18), dp(14), dp(18), dp(14)); visibility = View.GONE
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(30).toFloat() }, Theme.G)
            setOnClickListener { onTap() }
        }
        col.addView(stopPill, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        // neon sound bars under the orb (static shape; they show the voice is ready)
        val wave = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val heights = intArrayOf(10, 18, 28, 40, 52, 34, 62, 44, 70, 46, 60, 36, 52, 30, 42, 24, 34, 16, 26, 12)
        for (h in heights) wave.addView(View(this).apply {
            background = GradientDrawable().apply { setColor(Theme.C); cornerRadius = dp(3).toFloat() }
        }, LinearLayout.LayoutParams(dp(5), dp(h)).apply { setMargins(dp(2), 0, dp(2), 0) })
        col.addView(wave, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(16); gravity = Gravity.CENTER_HORIZONTAL })
        col.addView(text("Needs: microphone permission, an internet connection, and a Gemini key in Settings. Long conversations use Gemini usage.", 12f, 0xFF6F8577.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0) })
    }

    private fun onTap() {
        orb?.active = !(orb?.active ?: false)
        val l = live
        if (l != null && l.isRunning) { l.stop(); live = null; render(false); abortBtn?.visibility = View.GONE; return }
        abortBtn?.visibility = View.VISIBLE
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 77); return
        }
        val nl = LiveVoice(this) { s -> runOnUiThread { status.text = s.uppercase(); if (s.startsWith("Ended") || s.startsWith("Live voice stopped")) render(false) } }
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
        stopPill?.visibility = if (on) View.VISIBLE else View.GONE
        stopPill?.text = "\u25A0  STOP"
        action.visibility = if (on) View.GONE else View.VISIBLE
        action.text = if (on) "END" else "START LIVE VOICE"
        action.setTextColor(if (on) Color.WHITE else Color.BLACK)
        (action.background as GradientDrawable).setColor(if (on) Theme.RED else green)
        if (!on) status.text = "READY"
    }

    override fun onDestroy() { live?.stop(); super.onDestroy() }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
}
