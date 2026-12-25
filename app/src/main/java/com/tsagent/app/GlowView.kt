package com.tsagent.app

import android.content.Context
import android.view.View

/** The moving layer over the brain: a pulsing light and two orbit rings that turn in opposite directions. */
class GlowView(ctx: Context, private val accent: Int, private val cx: Float, private val cy: Float) : View(ctx) {
    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private val anim = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 4200; repeatCount = android.animation.ValueAnimator.INFINITE
        interpolator = android.view.animation.LinearInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(c: android.graphics.Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val x = w * cx; val y = h * cy
        val pulse = 0.5f + 0.5f * kotlin.math.sin(t * 2f * Math.PI.toFloat())
        val r = w * 0.20f * (0.94f + 0.06f * pulse)
        p.style = android.graphics.Paint.Style.FILL
        p.shader = android.graphics.RadialGradient(x, y, r,
            intArrayOf(withA(accent, (60 + 60 * pulse).toInt()), withA(accent, 0)), null, android.graphics.Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p)
        p.shader = null
        p.style = android.graphics.Paint.Style.STROKE
        p.strokeWidth = dp(1.6f)
        for (k in 0 until 2) {
            val rx = w * (0.30f + k * 0.03f); val ry = rx * 0.24f
            p.color = withA(accent, 210 - k * 90)
            c.save()
            c.rotate((if (k == 0) -14f else 10f) + t * 360f * (if (k == 0) 1f else -1f) * 0.35f, x, y)
            c.drawOval(android.graphics.RectF(x - rx, y - ry, x + rx, y + ry), p)
            c.restore()
        }
    }

    private fun dp(v: Float) = v * resources.displayMetrics.density
    private fun withA(c: Int, a: Int) = (c and 0xFFFFFF) or (a.coerceIn(0, 255) shl 24)
}
