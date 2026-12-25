package com.tsagent.app

import android.app.Activity
import android.content.Context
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

/**
 * Search settings: find any feature page by name, and pin the ones you use most to the top.
 * Pins are kept on this phone; you can move pinned pages up or down.
 */
class SettingsSearchActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private lateinit var col: LinearLayout
    private lateinit var query: EditText
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun prefs() = Profiles.prefs(this)

    companion object {
        /** Every page you can open from the profile, with its name and the words people search for. */
        val entries: List<Triple<String, String, Class<out Activity>>> = listOf(
            Triple("Personal information", "profile name account", PlanDashboardActivity::class.java),
            Triple("Plans", "plan subscription buy coins", PlanDashboardActivity::class.java),
            Triple("Auto Reply", "reply message whatsapp telegram messenger imo faq welcome", AutoReplyActivity::class.java),
            Triple("Business manager", "orders products cash report customers invoice pin", BizManagerActivity::class.java),
            Triple("Phone tools", "battery storage wifi bluetooth torch flashlight apps emergency stop", PhoneToolsActivity::class.java),
            Triple("Productivity", "planner notes voice notes tasks", ProductivityActivity::class.java),
            Triple("Command library", "shortcut command phrase run", CommandLibraryActivity::class.java),
            Triple("Agent studio", "agents skills teams marketplace offline mode", AgentStudioActivity::class.java),
            Triple("Background mode", "background battery notification keep alive", BackgroundActivity::class.java),
            Triple("Live voice (Gemini)", "voice call talk live gemini", LiveVoiceActivity::class.java),
            Triple("Backup & restore", "backup restore encrypted passphrase", BackupActivity::class.java),
            Triple("Avatar generator", "avatar photo image style edit", AvatarActivity::class.java),
            Triple("AI builder", "website build project zip cpanel", BuilderActivity::class.java),
            Triple("Chat", "chat ask question search export summary", ChatPageActivity::class.java),
            Triple("Security", "owner passphrase lock", PlanDashboardActivity::class.java),
            Triple("Notifications", "notification reminder", PlanDashboardActivity::class.java),
            Triple("Appearance", "appearance motion bubble home", PlanDashboardActivity::class.java),
            Triple("Language", "language bangla english reply voice", PlanDashboardActivity::class.java),
            Triple("Help", "help telegram guide terms privacy contact", PlanDashboardActivity::class.java)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        query = EditText(this).apply {
            hint = "search settings (e.g. backup, planner, faq)"; setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 15f
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(green, Theme.PANEL)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { rows() }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        col.addView(AppUi.header(this, "Search Settings", "Neon tools for your phone.", { finish() }))
        col.addView(query, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        rowsHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        // the sheet's switches at the top: Dark Mode, Auto Save, Notifications
        val prefs = Profiles.prefs(this)
        val switches = listOf(
            Triple("Dark Mode", !Theme.light, { _: Boolean -> Theme.toggle(this); recreate() }),
            Triple("Auto Save", prefs.getBoolean("auto_save", true), { on: Boolean -> prefs.edit().putBoolean("auto_save", on).apply(); recreate() }),
            Triple("Notifications", prefs.getBoolean("notify_all", true), { on: Boolean -> prefs.edit().putBoolean("notify_all", on).apply(); recreate() })
        )
        for ((label, on, change) in switches) {
            col.addView(AppUi.toggle(this, label, on) { next -> change(next) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        col.addView(rowsHolder)
        rows()
    }

    private lateinit var rowsHolder: LinearLayout

    private fun pins(): MutableList<String> =
        (prefs().getString("pins", "") ?: "").split("|").filter { it.isNotBlank() }.toMutableList()

    private fun savePins(p: List<String>) { prefs().edit().putString("pins", p.joinToString("|")).apply() }

    private fun rows() {
        rowsHolder.removeAllViews()
        val q = query.text.toString().trim().lowercase()
        val pinned = pins()
        val all = entries.distinctBy { it.first }
        val matching = all.filter { q.isEmpty() || it.first.lowercase().contains(q) || it.second.contains(q) }
        val ordered = pinned.mapNotNull { name -> matching.firstOrNull { it.first == name } } +
            matching.filter { it.first !in pinned }
        if (ordered.isEmpty()) rowsHolder.addView(text("No setting matches \"$q\".", 13f, 0xFF6F8577.toInt()).apply { setPadding(0, dp(12), 0, 0) })
        for ((i, e) in ordered.withIndex()) {
            val isPinned = e.first in pinned
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = box(if (isPinned) cyan else green, Theme.PANEL); setPadding(dp(12), dp(10), dp(8), dp(10)) }
            val rowIcon = android.widget.ImageView(this).apply {
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER; setPadding(dp(2), dp(2), dp(2), dp(2))
                val key = when (e.first) { "Personal Information" -> "personal"; "Plans" -> "plans"; "Auto Reply" -> "auto_reply"; "Notifications" -> "notifications"; "Appearance" -> "appearance"; "Language" -> "language"; "Privacy & Security" -> "security"; else -> "settings" }
                val bmp = try { assets.open("icons/$key.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (x: Exception) { null }
                if (bmp != null) setImageBitmap(bmp)
            }
            line.addView(rowIcon, LinearLayout.LayoutParams(dp(26), dp(26)).apply { marginEnd = dp(10) })
            line.addView(text((if (isPinned) "★ " else "") + e.first, 14f, Color.WHITE, true).apply { setOnClickListener { startActivity(Intent(this@SettingsSearchActivity, e.third)) } }, LinearLayout.LayoutParams(0, -2, 1f))
            if (isPinned) {
                line.addView(small("▲") { if (i > 0) move(pinned, i, -1) })
                line.addView(small("▼") { if (i < pinned.size - 1) move(pinned, i, 1) })
            }
            line.addView(small(if (isPinned) "UNPIN" else "PIN") { togglePin(e.first) })
            rowsHolder.addView(line, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
    }

    private fun togglePin(name: String) {
        val p = pins()
        if (name in p) p.remove(name) else p.add(name)
        savePins(p); rows()
    }

    private fun move(p: MutableList<String>, index: Int, delta: Int) {
        val target = index + delta
        if (index !in p.indices || target !in p.indices) return
        val tmp = p[index]; p[index] = p[target]; p[target] = tmp
        savePins(p); rows()
    }

    private fun small(label: String, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 12f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        setPadding(dp(8), dp(6), dp(8), dp(6)); background = box(green, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(4) }
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
}
