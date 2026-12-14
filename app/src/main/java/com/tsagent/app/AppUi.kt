package com.tsagent.app

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Shared look for TS Agent's own apps: a title bar, cards, and round pill buttons, all from the theme. */
object AppUi {
    fun dp(a: Activity, v: Int) = (v * a.resources.displayMetrics.density).toInt()

    fun titleBar(a: Activity, title: String, subtitle: String): LinearLayout = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(a, 4), dp(a, 6), dp(a, 4), dp(a, 14))
        addView(TextView(a).apply { text = title; textSize = 22f; setTextColor(Theme.G); typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD) })
        addView(TextView(a).apply { text = subtitle; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(a, 4), 0, 0) })
    }

    fun card(a: Activity, fill: Int = Theme.PANEL, stroke: Int = Theme.G, radius: Int = 18): GradientDrawable =
        GradientDrawable().apply { setColor(fill); setStroke(dp(a, 1), stroke); cornerRadius = dp(a, radius).toFloat() }

    fun pill(a: Activity, label: String, selected: Boolean, onTap: () -> Unit): TextView = TextView(a).apply {
        text = label; textSize = 12f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (selected) Theme.BG else Theme.G); setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8))
        background = GradientDrawable().apply { setColor(if (selected) Theme.G else Theme.PANEL); setStroke(dp(a, 1), Theme.G); cornerRadius = dp(a, 20).toFloat() }
        setOnClickListener { onTap() }
    }

    fun button(a: Activity, label: String, color: Int, onTap: () -> Unit): TextView = TextView(a).apply {
        text = label; textSize = 14f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
        setTextColor(Theme.BG); setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14))
        background = GradientDrawable().apply { setColor(color); cornerRadius = dp(a, 26).toFloat() }
        setOnClickListener { onTap() }
    }
}
