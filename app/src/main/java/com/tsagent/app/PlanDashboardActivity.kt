package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Plans: Plan 1, Plan 2 and Plan 3. Each has its own page and design. Open a plan to see its page, or choose it. */
class PlanDashboardActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    override fun onResume() { super.onResume(); if (::col.isInitialized) show() }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Plans", "Your plan: " + Entitlements.label(this), { finish() }))
        planCard("p1", "PLAN 1", "AI Core. Companion persona and AI tools.", PremiumActivity::class.java)
        planCard("p2", "PLAN 2", "Voice Studio. Voice, phone actions, web search, builder, auto reply.", PlanTwoActivity::class.java)
        planCard("p3", "PLAN 3", "Command Center. Everything in Plan 2, plus all paid features.", PlanThreeActivity::class.java)
    }

    private fun planCard(id: String, title: String, summary: String, page: Class<out Activity>) {
        val current = Entitlements.label(this).equals(title, ignoreCase = true)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
            background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), if (current) Theme.C else Theme.G); cornerRadius = dp(20).toFloat() }, if (current) Theme.C else Theme.G)
        }
        box.addView(TextView(this).apply { text = title + if (current) "   ·   CURRENT" else ""; textSize = 18f; setTextColor(Theme.TX); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        box.addView(TextView(this).apply { text = summary; textSize = 14f; setTextColor(Theme.DIM); setLineSpacing(0f, 1.3f); setPadding(0, dp(6), 0, dp(4)) })
        val usd = when (id) { "p1" -> 9.0; "p2" -> 19.0; "p3" -> 29.0; else -> 0.0 }
        box.addView(TextView(this).apply { text = if (usd == 0.0) "বিনামূল্যে" else Money.format(this@PlanDashboardActivity, usd) + " / মাস (প্রাথমিক দাম, নিশ্চিত হবে)"; textSize = 13f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, 0, 0, dp(10)) })
        for (line in PlanRights.describe(id)) box.addView(TextView(this).apply { text = "•  $line"; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(1), 0, dp(1)) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(AppUi.button(this, "OPEN", Theme.C) { startActivity(Intent(this@PlanDashboardActivity, page)) },
            LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        row.addView(AppUi.button(this, "CHOOSE", Theme.G) {
            val ok = Entitlements.selectPlan(this@PlanDashboardActivity, id)
            Toast.makeText(this@PlanDashboardActivity, if (ok) "$title is now active" else "$title needs its code. Redeem the code first.", Toast.LENGTH_LONG).show()
            show()
        }, LinearLayout.LayoutParams(0, -2, 1f))
        box.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
    }
}
