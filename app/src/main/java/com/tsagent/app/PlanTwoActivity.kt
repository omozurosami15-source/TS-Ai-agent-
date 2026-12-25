package com.tsagent.app

import android.graphics.Color

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Plan 2 page: Voice Studio. Violet and magenta, a live waveform, and a 2 by 2 tile grid. */
class PlanTwoActivity : Activity() {
    private val accent = 0xFFB66DFF.toInt()
    private val pink = 0xFFFF3DA8.toInt()
    private lateinit var answer: TextView
    private lateinit var input: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Entitlements.can(this, PlanRights.Feature.NATURAL_VOICE)) { finish(); return }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(24)) }
        root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF1A0B33.toInt(), Theme.BG))

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(btn("‹", accent) { finish() }, LinearLayout.LayoutParams(dp(40), dp(40)))
        head.addView(android.widget.ImageView(this).apply {
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            val bmp = try { assets.open("icons/live_voice.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
            if (bmp != null) setImageBitmap(bmp)
        }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginStart = dp(8) })
        head.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0)
            addView(TextView(this@PlanTwoActivity).apply { text = "Voice Studio"; textSize = 24f; setTextColor(pink); typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); setShadowLayer(14f, 0f, 0f, pink) })
            addView(TextView(this@PlanTwoActivity).apply { text = "PLAN 2  ·  Voice and phone"; textSize = 12f; setTextColor(Theme.DIM) })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(head)

        // live waveform
        root.addView(WaveformView(this, accent, pink), LinearLayout.LayoutParams(-1, dp(150)).apply { topMargin = dp(16) })

        // 2 by 2 tiles
        val grid1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        grid1.addView(tile("Live voice", accent) { startActivity(Intent(this@PlanTwoActivity, LiveVoiceActivity::class.java)) }, LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(0, 0, dp(6), dp(6)) })
        grid1.addView(tile("Phone actions", pink) { startActivity(Intent(this@PlanTwoActivity, ToolsHubActivity::class.java)) }, LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(6), 0, 0, dp(6)) })
        root.addView(grid1)
        val grid2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        grid2.addView(tile("Auto reply", pink) { startActivity(Intent(this@PlanTwoActivity, AutoReplyActivity::class.java)) }, LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(0, 0, dp(6), 0) })
        grid2.addView(tile("Web search", accent) { ask("Search the web and summarise the latest news on the topic I give you.") }, LinearLayout.LayoutParams(0, dp(96), 1f).apply { setMargins(dp(6), 0, 0, 0) })
        root.addView(grid2)

        // answer and question
        answer = TextView(this).apply { text = "Speak or type. Voice Studio answers in your language."; textSize = 15f; setTextColor(Theme.TX); setLineSpacing(0f, 1.35f); background = card(accent); setPadding(dp(14), dp(12), dp(14), dp(12)) }
        root.addView(answer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = card(pink); setPadding(dp(14), dp(4), dp(6), dp(4)) }
        input = EditText(this).apply { hint = "Message Voice Studio"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f; background = null }
        bar.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(btn("➤", pink) { ask(input.text.toString().trim()) }, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun ask(q: String) {
        if (q.isEmpty()) return
        input.setText("")
        answer.text = "Thinking..."
        Thread {
            val reply = try {
                Llm.complete(this, "You are Voice Studio, a warm voice assistant from TS Agent. Reply in the user's language, short and natural.", q, 900, false)
            } catch (e: Exception) { "Not available: " + (e.message ?: "") }
            runOnUiThread { answer.text = Md.plain(reply) }
        }.start()
    }

    private fun tile(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 15f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setTextColor(Theme.TX)
        background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), color); cornerRadius = dp(18).toFloat() }, color)
        setOnClickListener { onTap() }
    }

    private fun btn(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 18f; gravity = Gravity.CENTER; setTextColor(Color.WHITE); setTypeface(typeface, Typeface.BOLD)
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(color, if (color == Theme.G) Theme.C else Theme.M)).apply { cornerRadius = dp(26).toFloat() }; setTextColor(Theme.BG)
        setOnClickListener { onTap() }
    }

    private fun card(color: Int) = GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(1), color); cornerRadius = dp(18).toFloat() }

    /** A live waveform: 24 bars in two colours, moving like sound. */
    private class WaveformView(ctx: Context, private val c1: Int, private val c2: Int) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var t = 0f
        private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1400; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
        }
        override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
        override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            if (w <= 0f) return
            val n = 24; val step = w / n; val bw = step * 0.55f
            for (i in 0 until n) {
                val amp = 0.2f + 0.8f * (0.5f + 0.5f * Math.sin((t * 2 * Math.PI + i * 0.5).toDouble()).toFloat())
                val bh = h * 0.85f * amp
                val x = i * step + (step - bw) / 2
                p.color = if (i % 2 == 0) c1 else c2
                c.drawRoundRect(RectF(x, (h - bh) / 2, x + bw, (h + bh) / 2), bw / 2, bw / 2, p)
            }
        }
    }
}
