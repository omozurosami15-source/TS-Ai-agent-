package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Plan 3 page: Command Center. Gold and cyan, a 3 by 3 command grid, and a status strip. */
class PlanThreeActivity : Activity() {
    private val gold = 0xFFFFC857.toInt()
    private val cyan = 0xFF3EE6FF.toInt()
    private lateinit var answer: TextView
    private lateinit var input: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Entitlements.can(this, PlanRights.Feature.BUILDER)) { finish(); return }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(24)) }
        root.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF1C1505.toInt(), Theme.BG))

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(btn("‹", gold) { finish() }, LinearLayout.LayoutParams(dp(40), dp(40)))
        head.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0)
            addView(TextView(this@PlanThreeActivity).apply { text = "Command Center"; textSize = 24f; setTextColor(gold); typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); setShadowLayer(14f, 0f, 0f, gold) })
            addView(TextView(this@PlanThreeActivity).apply { text = "PLAN 3  ·  Everything unlocked"; textSize = 12f; setTextColor(Theme.DIM) })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(head)

        // status strip
        val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; background = card(gold); setPadding(dp(12), dp(10), dp(12), dp(10)) }
        for ((k, v) in listOf("PLAN" to Entitlements.label(this), "BUILDER" to "ON", "AUTO REPLY" to "ON")) {
            strip.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                addView(TextView(this@PlanThreeActivity).apply { text = k; textSize = 10f; setTextColor(Theme.DIM); gravity = Gravity.CENTER })
                addView(TextView(this@PlanThreeActivity).apply { text = v; textSize = 14f; setTextColor(gold); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD) })
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(strip, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })

        // 3 by 3 command grid
        val items = listOf(
            "Builder" to ToolsHubActivity::class.java, "Video studio" to VideoStudioActivity::class.java, "Shorts" to ShortsActivity::class.java,
            "Auto reply" to AutoReplyActivity::class.java, "Business" to BizManagerActivity::class.java, "Agents" to AgentStudioActivity::class.java,
            "Backup" to BackupActivity::class.java, "Live voice" to LiveVoiceActivity::class.java, "Apps" to AppsHubActivity::class.java
        )
        for (r in 0 until 3) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0 until 3) {
                val (label, cls) = items[r * 3 + c]
                row.addView(TextView(this).apply {
                    text = label; textSize = 13f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setTextColor(Theme.TX)
                    background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(1), if ((r + c) % 2 == 0) gold else cyan); cornerRadius = dp(14).toFloat() }, if ((r + c) % 2 == 0) gold else cyan)
                    setOnClickListener { startActivity(Intent(this@PlanThreeActivity, cls)) }
                }, LinearLayout.LayoutParams(0, dp(84), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            }
            root.addView(row)
        }

        // answer and question
        answer = TextView(this).apply { text = "Command Center is ready. Ask for anything."; textSize = 15f; setTextColor(Theme.TX); setLineSpacing(0f, 1.35f); background = card(cyan); setPadding(dp(14), dp(12), dp(14), dp(12)) }
        root.addView(answer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = card(gold); setPadding(dp(14), dp(4), dp(6), dp(4)) }
        input = EditText(this).apply { hint = "Command the center"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f; background = null }
        bar.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(btn("➤", gold) { ask(input.text.toString().trim()) }, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun ask(q: String) {
        if (q.isEmpty()) return
        input.setText("")
        answer.text = "Working..."
        Thread {
            val reply = try {
                Llm.complete(this, "You are Command Center, the Plan 3 assistant of TS Agent. Reply in the user's language, clear and complete.", q, 1400, false)
            } catch (e: Exception) { "Not available: " + (e.message ?: "") }
            runOnUiThread { answer.text = Md.plain(reply) }
        }.start()
    }

    private fun btn(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 18f; gravity = Gravity.CENTER; setTextColor(Color.WHITE); setTypeface(typeface, Typeface.BOLD)
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(color, if (color == Theme.G) Theme.C else Theme.M)).apply { cornerRadius = dp(26).toFloat() }; setTextColor(Theme.BG)
        setOnClickListener { onTap() }
    }

    private fun card(color: Int) = GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(1), color); cornerRadius = dp(18).toFloat() }
}
