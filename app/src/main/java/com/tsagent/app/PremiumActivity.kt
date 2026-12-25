package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Plan 1 page: AI Core. Same neon-glass style as the rest of the app:
 * a glowing hero, status chips, quick actions, a usage bar, and the question box.
 */
class PremiumActivity : Activity() {
    private val accent = 0xFF5CF2D6.toInt()
    private lateinit var answer: TextView
    private lateinit var input: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun prefs() = Profiles.prefs(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Entitlements.can(this, PlanRights.Feature.COMPANION)) { finish(); return }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(24)) }
        root.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF0B1A24.toInt(), Theme.BG))

        // header
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(pill("‹", false) { finish() }, LinearLayout.LayoutParams(dp(40), dp(40)))
        head.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0)
            addView(TextView(this@PremiumActivity).apply { text = "AI Core"; textSize = 22f; setTextColor(accent); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); setShadowLayer(14f, 0f, 0f, accent) })
            addView(TextView(this@PremiumActivity).apply { text = "PLAN 1  ·  Companion"; textSize = 12f; setTextColor(Theme.DIM) })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(head)

        // hero: a glowing core with the plan name
        val hero = FrameLayout(this).apply {
            background = card(accent, 0x66101A24, 26)
            addView(GlowView(this@PremiumActivity, accent, 0.5f, 0.5f), FrameLayout.LayoutParams(-1, -1))
            addView(LinearLayout(this@PremiumActivity).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                addView(TextView(this@PremiumActivity).apply { text = "AI CORE"; textSize = 26f; setTextColor(Color.WHITE); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); gravity = Gravity.CENTER; setShadowLayer(12f, 0f, 0f, accent) })
                addView(TextView(this@PremiumActivity).apply { text = "Your companion, always ready"; textSize = 13f; setTextColor(Theme.TX); gravity = Gravity.CENTER })
            }, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
        }
        root.addView(hero, LinearLayout.LayoutParams(-1, dp(210)).apply { topMargin = dp(14) })

        // status chips
        val mic = if (prefs().getBoolean("auto_listen", false)) "ON" else "OFF"
        val reply = when (prefs().getString("reply_lang", "auto")) { "en" -> "English"; "bn" -> "Bangla"; else -> "Auto" }
        val statusRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, v) in listOf("PLAN" to Entitlements.label(this), "MIC" to mic, "REPLY" to reply)) statusRow.addView(chip(k, v), LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        root.addView(statusRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })

        // quick actions
        root.addView(section("Quick actions"))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((label, cls) in listOf("CHAT" to ChatPageActivity::class.java, "VOICE" to LiveVoiceActivity::class.java, "TOOLS" to ToolsHubActivity::class.java, "APPS" to AppsHubActivity::class.java)) {
            actions.addView(pill(label, true) { startActivity(Intent(this@PremiumActivity, cls)) }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        root.addView(actions)

        // usage bar (coins are not linked to a server yet, so it shows that honestly)
        root.addView(section("Usage"))
        val usage = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = card(accent, 0x66101A24, 18); setPadding(dp(14), dp(12), dp(14), dp(12)) }
        usage.addView(TextView(this).apply { text = "Coins: " + (prefs().getString("coins_text", "not linked") ?: "not linked"); textSize = 13f; setTextColor(Theme.TX) })
        usage.addView(View(this).apply { background = GradientDrawable().apply { setColor(accent); cornerRadius = dp(6).toFloat() } },
            LinearLayout.LayoutParams(dp(12), dp(8)).apply { topMargin = dp(8) })
        root.addView(usage, LinearLayout.LayoutParams(-1, -2))

        // answer and question
        root.addView(section("Ask AI Core"))
        answer = TextView(this).apply { text = "Ask anything. Replies use your AI key."; textSize = 15f; setTextColor(Theme.TX); setLineSpacing(0f, 1.35f); background = card(accent, 0x66101A24, 18); setPadding(dp(14), dp(12), dp(14), dp(12)) }
        root.addView(answer, LinearLayout.LayoutParams(-1, -2))
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = card(accent, 0x66101A24, 26); setPadding(dp(14), dp(4), dp(6), dp(4)) }
        input = EditText(this).apply { hint = "Message AI Core"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f; background = null }
        bar.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(pill("➤", true) { ask() }, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun ask() {
        val q = input.text.toString().trim()
        if (q.isEmpty()) return
        input.setText("")
        answer.text = "Thinking..."
        Thread {
            val reply = try {
                PlanAi.forced = 1
                Llm.complete(this, PlanCatalog.get(1).role + OwnerInfo.block(this), q, PlanAi.tokens(this, 900), false)
            } catch (e: Exception) { "Not available: " + (e.message ?: "") } finally { PlanAi.forced = 0 }
            runOnUiThread { answer.text = Md.plain(reply) }
        }.start()
    }

    private fun chip(k: String, v: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(8), dp(10), dp(8), dp(10))
        background = card(accent, 0x66101A24, 16)
        addView(TextView(this@PremiumActivity).apply { text = k; textSize = 10f; setTextColor(Theme.DIM); gravity = Gravity.CENTER })
        addView(TextView(this@PremiumActivity).apply { text = v; textSize = 13f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD) })
    }

    private fun pill(label: String, glow: Boolean, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (glow) Theme.BG else accent)
        setPadding(dp(10), dp(10), dp(10), dp(10))
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, if (glow) intArrayOf(Theme.G, Theme.C) else intArrayOf(0x66101A24, 0x66101A24)).apply { setStroke(dp(1), accent); cornerRadius = dp(22).toFloat() }
        setOnClickListener { onTap() }
    }

    private fun section(s: String) = TextView(this).apply { text = s; textSize = 12f; setTextColor(accent); setTypeface(typeface, Typeface.BOLD); setPadding(dp(2), dp(16), 0, dp(8)) }

    private fun card(stroke: Int, fill: Int, radius: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(1), stroke); cornerRadius = dp(radius).toFloat() }
}
