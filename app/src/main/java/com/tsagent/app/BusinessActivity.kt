package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Business tools: the morning briefing and scheduled Telegram channel posts. */
class BusinessActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private val prefs by lazy { getSharedPreferences("cfg", Context.MODE_PRIVATE) }
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Business.ensureChannel(this)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(text("BUSINESS", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("A morning briefing and posts that go out at a set time.", 13f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(14)) })

        // 1. morning briefing
        col.addView(label("MORNING BRIEFING"))
        val on = prefs.getBoolean("brief_on", false)
        col.addView(button("BRIEFING: " + (if (on) "ON" else "OFF") + "  (tap to change)", if (on) green else 0xFFFF3B5C.toInt()) {
            prefs.edit().putBoolean("brief_on", !on).apply(); Business.scheduleBriefing(this); draw()
        })
        val hour = field("hour, 0-23, e.g. 8", prefs.getString("brief_hour", "") ?: "", 1)
        col.addView(hour)
        col.addView(button("SAVE HOUR", cyan) {
            prefs.edit().putString("brief_hour", hour.text.toString().trim()).apply()
            Business.scheduleBriefing(this); Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show(); draw()
        })
        col.addView(button("SEND A TEST BRIEFING NOW", cyan) { Business.showBriefing(this) })
        col.addView(text("The briefing lists today's open tasks (from TODAY.TASKS), today's messages and replies, and customers who asked about price.", 12f, 0xFF6F8577.toInt()))

        // 2. scheduled posts
        col.addView(label("SCHEDULED TELEGRAM CHANNEL POST"))
        val msg = field("Post text (the channel must be set up in Settings)", "", 3)
        col.addView(msg)
        val h = field("hour, 0-23", "", 1)
        val m = field("minute, 0-59", "", 1)
        col.addView(h); col.addView(m)
        col.addView(button("SCHEDULE POST", green) {
            val text = msg.text.toString().trim()
            val hh = h.text.toString().toIntOrNull(); val mm = m.text.toString().toIntOrNull()
            if (text.isEmpty() || hh == null || mm == null || hh !in 0..23 || mm !in 0..59) {
                Toast.makeText(this, "Write the text and a valid time", Toast.LENGTH_SHORT).show(); return@button
            }
            val c = Calendar.getInstance(); c.set(Calendar.HOUR_OF_DAY, hh); c.set(Calendar.MINUTE, mm); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
            if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
            Business.addPost(this, c.timeInMillis, text)
            Toast.makeText(this, "Scheduled", Toast.LENGTH_SHORT).show(); draw()
        })

        // 3. scheduled call or email (a notification at the time; you tap it to call or send)
        col.addView(label("SCHEDULED CALL OR EMAIL (you tap the notification to call or send)"))
        val kind = field("type: call or email", "", 1)
        val to = field("phone number or email address", "", 1)
        val subj = field("email subject (email only)", "", 1)
        val body = field("email text (email only)", "", 2)
        val hh2 = field("hour, 0-23", "", 1)
        val mm2 = field("minute, 0-59", "", 1)
        col.addView(kind); col.addView(to); col.addView(subj); col.addView(body); col.addView(hh2); col.addView(mm2)
        col.addView(button("SCHEDULE", cyan) {
            val k = kind.text.toString().trim().lowercase()
            val h2 = hh2.text.toString().toIntOrNull(); val m2 = mm2.text.toString().toIntOrNull()
            if ((k != "call" && k != "email") || to.text.toString().isBlank() || h2 == null || m2 == null || h2 !in 0..23 || m2 !in 0..59) {
                Toast.makeText(this, "Type call or email, the address or number, and a valid time", Toast.LENGTH_SHORT).show(); return@button
            }
            val c = Calendar.getInstance(); c.set(Calendar.HOUR_OF_DAY, h2); c.set(Calendar.MINUTE, m2); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
            if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
            Business.addAction(this, c.timeInMillis, k, to.text.toString().trim(), subj.text.toString().trim(), body.text.toString().trim())
            Toast.makeText(this, "Scheduled", Toast.LENGTH_SHORT).show(); draw()
        })
        val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)
        val arr = Business.posts(this)
        if (arr.length() == 0) col.addView(text("No scheduled posts.", 12f, 0xFF6F8577.toInt()))
        for (i in arr.length() - 1 downTo maxOf(0, arr.length() - 15)) {
            val o: JSONObject = arr.getJSONObject(i)
            val state = if (o.optBoolean("done")) "sent: " + o.optString("result") else "waiting"
            col.addView(text("${fmt.format(Date(o.optLong("at")))} · $state\n${o.optString("text").take(120)}", 12f, Color.WHITE).apply {
                background = box(if (o.optBoolean("done")) 0xFF6F8577.toInt() else green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }

    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }

    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13.5f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }

    private fun field(hint: String, value: String, lines: Int) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f; minLines = lines
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
    }
}
