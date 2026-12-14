package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Auto Reply: dashboard, customers, welcome message, FAQ, settings, test and recent replies. */
class AutoReplyActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private val amber = 0xFFFFB02E.toInt()
    private val prefs by lazy { getSharedPreferences("cfg", Context.MODE_PRIVATE) }
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    override fun onResume() { super.onResume(); if (::col.isInitialized) draw() }

    private fun draw() {
        col.removeAllViews()
        col.addView(text("AUTO REPLY", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Answers messages in WhatsApp, Telegram, Messenger and Imo. Every reply ends with an AI tag.", 13f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(14)) })

        if (!Entitlements.can(this, PlanRights.Feature.AUTO_REPLY)) {
            col.addView(button("Auto Reply needs Plan 2 or the owner. Tap to see plans.", cyan) { startActivity(Intent(this, PlanDashboardActivity::class.java)) })
            return
        }

        // 1. dashboard
        col.addView(label("DASHBOARD"))
        val (tIn, tOut, tApps) = AutoReplyService.totals(this, 1)
        val (wIn, wOut, wApps) = AutoReplyService.totals(this, 7)
        col.addView(card("Today: $tIn messages, $tOut replies sent"))
        col.addView(card("Last 7 days: $wIn messages, $wOut replies sent"))
        val perApp = wApps.entries.sortedByDescending { it.value }
        if (perApp.isEmpty()) col.addView(text("No replies sent in the last 7 days yet.", 12f, 0xFF6F8577.toInt()))
        for ((app, n) in perApp) col.addView(text("$app: $n replies (7 days)", 12f, Color.WHITE).apply { setPadding(dp(6), dp(2), 0, dp(2)) })
        val interested = AutoReplyService.customers(this).count { it.optBoolean("interested") }
        col.addView(card("Customers asking about price or order: $interested"))

        // 2. customers
        col.addView(label("CUSTOMERS (latest 15)"))
        val customers = AutoReplyService.customers(this).take(15)
        if (customers.isEmpty()) col.addView(text("None yet.", 12f, 0xFF6F8577.toInt()))
        val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
        for (c in customers) {
            val mark = if (c.optBoolean("interested")) "  ★ interested" else ""
            col.addView(text("${c.optString("who")} · ${c.optString("app")}$mark\nlast: ${fmt.format(Date(c.optLong("last")))} · ${c.optInt("count")} messages\n\"${c.optString("last_msg")}\"", 12f, Color.WHITE).apply {
                background = box(if (c.optBoolean("interested")) amber else green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }

        // 3. on / off, apps
        val access = AutoReplyService.accessOn(this)
        col.addView(label("SETUP"))
        col.addView(text(if (access) "Notification access: ON" else "Notification access: OFF. Android needs your permission to read message notifications.", 14f, if (access) green else amber))
        col.addView(button("OPEN NOTIFICATION ACCESS SETTINGS", cyan) { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) })
        val on = prefs.getBoolean("autoreply_on", false)
        col.addView(button("AUTO REPLY: " + (if (on) "ON" else "OFF") + "  (tap to change)", if (on) green else 0xFFFF3B5C.toInt()) {
            prefs.edit().putBoolean("autoreply_on", !on).apply(); draw()
        })
        val anyOn = AutoReplyService.anyApp(this)
        col.addView(button("ANY APP WITH A REPLY BUTTON: " + (if (anyOn) "ON" else "OFF") + "  (tap to change)", if (anyOn) amber else 0xFF6F8577.toInt()) {
            prefs.edit().putBoolean("ar_any_app", !anyOn).apply(); draw()
        })
        col.addView(text("When ON, the AI answers new messages from any app that offers a reply button (not only the five apps above). Group chats, codes and passwords are still skipped. Messages from banks or email may get a reply too, so keep it OFF unless you want that.", 11f, 0xFF6F8577.toInt()).apply { setPadding(0, dp(4), 0, dp(6)) })
        val enabled = AutoReplyService.enabledApps(this)
        for ((name, pkg) in AutoReplyService.apps) {
            val sel = pkg in enabled
            col.addView(button((if (sel) "[x]  " else "[  ]  ") + name, if (sel) green else 0xFF6F8577.toInt()) {
                val now = AutoReplyService.enabledApps(this).toMutableList()
                if (sel) now.remove(pkg) else now.add(pkg)
                prefs.edit().putString("ar_apps", now.joinToString(",")).apply(); draw()
            })
        }

        // 4. welcome message and FAQ
        col.addView(label("WELCOME MESSAGE (sent once, to a person who writes for the first time)"))
        val welcomeOn = prefs.getBoolean("ar_welcome_on", true)
        col.addView(button("WELCOME: " + (if (welcomeOn) "ON" else "OFF") + "  (tap to change)", if (welcomeOn) green else 0xFF6F8577.toInt()) {
            prefs.edit().putBoolean("ar_welcome_on", !welcomeOn).apply(); draw()
        })
        val welcome = field(AutoReplyService.WELCOME_DEFAULT, prefs.getString("ar_welcome", AutoReplyService.WELCOME_DEFAULT) ?: "", 2)
        col.addView(welcome)
        col.addView(label("FAQ (one per line: question | answer). The answer is sent at once, without AI."))
        val faq = field("opening hours? | We are open 9 am to 9 pm every day.", prefs.getString("ar_faq", "") ?: "", 5)
        col.addView(faq)

        // 5. business notes, tag, cooldown, quiet hours
        col.addView(label("YOUR BUSINESS NOTES (the AI uses only these facts)"))
        val notes = field("Business name, what you sell, prices, opening hours, address...", prefs.getString("ar_prompt", "") ?: "", 5)
        col.addView(notes)
        col.addView(label("AI TAG under every reply"))
        val tag = field(AutoReplyService.TAG_DEFAULT, prefs.getString("ar_tag", AutoReplyService.TAG_DEFAULT) ?: "", 1)
        col.addView(tag)
        col.addView(label("MINUTES before replying again to the same person"))
        val cool = field("20", prefs.getString("ar_cooldown", "20") ?: "20", 1)
        col.addView(cool)
        col.addView(button("SAVE", green) {
            prefs.edit().putString("ar_prompt", notes.text.toString().trim()).putString("ar_tag", tag.text.toString().trim())
                .putString("ar_cooldown", cool.text.toString().trim()).putString("ar_welcome", welcome.text.toString().trim())
                .putString("ar_faq", faq.text.toString().trim()).apply()
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        })

        col.addView(label("QUIET HOURS: no automatic replies from hour FROM to hour TO (0-23). Empty = off."))
        val qFrom = field("from, e.g. 23", prefs.getString("ar_quiet_from", "") ?: "", 1)
        val qTo = field("to, e.g. 7", prefs.getString("ar_quiet_to", "") ?: "", 1)
        col.addView(qFrom); col.addView(qTo)
        col.addView(button("SAVE QUIET HOURS", cyan) {
            prefs.edit().putString("ar_quiet_from", qFrom.text.toString().trim()).putString("ar_quiet_to", qTo.text.toString().trim()).apply()
            Toast.makeText(this, "Quiet hours saved", Toast.LENGTH_SHORT).show(); draw()
        })
        if (AutoReplyService.inQuietHours(this)) col.addView(text("Quiet hours are on now: no automatic replies.", 12f, amber))

        // 6. test
        col.addView(label("TEST (nothing is sent to anyone)"))
        val sample = field("Type a customer message, for example: How much is it?", "", 2)
        col.addView(sample)
        val out = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(button("TEST REPLY", cyan) {
            val q = sample.text.toString().trim()
            if (q.isEmpty()) return@button
            prefs.edit().putString("ar_prompt", notes.text.toString().trim()).putString("ar_tag", tag.text.toString().trim())
                .putString("ar_faq", faq.text.toString().trim()).apply()
            out.removeAllViews(); out.addView(text("Thinking...", 14f, cyan))
            Thread {
                val r = AutoReplyService.faqAnswer(this, q) ?: AutoReplyService.makeReply(this, "Test", q) ?: "No answer. Check your AI key."
                runOnUiThread { out.removeAllViews(); out.addView(card(r)) }
            }.start()
        })
        col.addView(out)

        // 7. recent replies
        col.addView(label("RECENT REPLIES"))
        val log = try { JSONArray(prefs.getString("ar_log", "[]")) } catch (e: Exception) { JSONArray() }
        if (log.length() == 0) col.addView(text("None yet.", 13f, 0xFF6F8577.toInt()))
        for (i in 0 until log.length()) {
            val o = log.getJSONObject(i)
            col.addView(text("${o.optString("app")} · ${o.optString("who")}\n${o.optString("msg")}\n→ ${o.optString("reply")}", 12f, Color.WHITE).apply {
                background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        col.addView(text("Replies are not sent in groups, to codes or passwords, during quiet hours, or more than 40 times an hour.", 11f, 0xFF6F8577.toInt()).apply { setPadding(0, dp(14), 0, 0) })
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun card(s: String) = text(s, 14f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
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
