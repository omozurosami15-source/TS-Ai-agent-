package com.tsagent.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The voice orb from the reference design: a sphere of glowing cyan dots that turns slowly,
 * with thin orbit rings. Pulses faster while the app is listening or speaking.
 */
class VoiceOrbView(ctx: Context) : View(ctx) {
    var active = false
    private var angle = 0f
    private val pts = ArrayList<DoubleArray>()
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    private val anim = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 12000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { angle = it.animatedValue as Float; invalidate() }
    }

    init {
        // golden-angle spiral on a sphere gives an even dot pattern
        val n = 260
        for (i in 0 until n) {
            val y = 1 - (i / (n - 1.0)) * 2
            val r = sqrt(1 - y * y)
            val theta = i * Math.PI * (3 - sqrt(5.0))
            pts.add(doubleArrayOf(cos(theta) * r, y, sin(theta) * r))
        }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f) return
        val cx = w / 2f; val cy = h / 2f
        val radius = minOf(w, h) * 0.36f
        val cyan = Theme.C
        ring.color = Color.argb(120, Color.red(Theme.G), Color.green(Theme.G), Color.blue(Theme.G))
        c.drawOval(cx - radius * 1.45f, cy - radius * 0.45f, cx + radius * 1.45f, cy + radius * 0.45f, ring)
        c.save(); c.rotate(-20f, cx, cy)
        c.drawOval(cx - radius * 1.2f, cy - radius * 0.3f, cx + radius * 1.2f, cy + radius * 0.3f, ring)
        c.restore()
        val rad = Math.toRadians(angle.toDouble())
        val pulse = if (active) 1.0 + 0.05 * sin(rad * 6) else 1.0
        val ca = cos(rad); val sa = sin(rad)
        for (p in pts) {
            // turn around the vertical axis
            val x = p[0] * ca + p[2] * sa
            val z = -p[0] * sa + p[2] * ca
            val y = p[1]
            val depth = (z + 1) / 2
            dot.color = Color.argb((80 + 175 * depth).toInt(), Color.red(cyan), Color.green(cyan), Color.blue(cyan))
            val px = cx + (x * radius * pulse).toFloat()
            val py = cy + (y * radius * pulse).toFloat()
            c.drawCircle(px, py, (2.5f + 2.5f * depth).toFloat(), dot)
        }
    }
}
