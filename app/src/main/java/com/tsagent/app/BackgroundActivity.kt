package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Background mode page: turn it on, allow it to run without battery limits, and allow notifications. */
class BackgroundActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private val amber = Theme.A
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
        col.addView(AppUi.header(this, "Background Mode", "Neon tools for your phone.", { finish() }))
        col.addView(text("Keeps scheduled posts, calls, emails, the morning briefing and auto reply running when the app is closed. A notification stays on while it runs.", 13f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(12)) })

        val on = BackgroundMode.enabled(this)
        // the big power ring from the sheet, with a glow; tap it to turn on or off
        val ring = TextView(this).apply {
            text = "\u23FB"; textSize = 60f; gravity = android.view.Gravity.CENTER
            setTextColor(if (on) Theme.G else Theme.DIM); setShadowLayer(if (on) 26f else 0f, 0f, 0f, Theme.G)
            background = Glow.wrap(GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x66120C2A); setStroke(dp(4), if (on) Theme.G else Theme.DIM) }, if (on) Theme.G else Theme.DIM)
            setOnClickListener {
                if (!on && !notificationsAllowed()) { askNotifications(); return@setOnClickListener }
                BackgroundMode.setEnabled(this@BackgroundActivity, !on); draw()
            }
        }
        col.addView(ring, LinearLayout.LayoutParams(dp(170), dp(170)).apply { gravity = android.view.Gravity.CENTER_HORIZONTAL; topMargin = dp(12) })
        val service = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(18).toFloat() }, Theme.G)
            addView(TextView(this@BackgroundActivity).apply { text = "\u266A"; textSize = 26f; setTextColor(Theme.G); gravity = android.view.Gravity.CENTER }, LinearLayout.LayoutParams(dp(44), dp(44)))
            addView(LinearLayout(this@BackgroundActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(this@BackgroundActivity).apply { text = if (on) "Service Active" else "Service Off"; textSize = 16f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD) })
                addView(TextView(this@BackgroundActivity).apply { text = "A notification stays on while it runs."; textSize = 12f; setTextColor(Theme.DIM) })
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        col.addView(service, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        // the status pill under it, like the sheet
        col.addView(TextView(this).apply {
            text = if (on) "BACKGROUND MODE: ON (tap the ring to turn off)" else "BACKGROUND MODE: OFF (tap the ring to turn on)"
            textSize = 13f; gravity = android.view.Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setTextColor(Theme.G)
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(26).toFloat() }, Theme.G)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })

        val pm = getSystemService(PowerManager::class.java)
        // the sheet's Auto Features: three switches, saved as settings
        col.addView(text("Auto Features", 15f, Theme.TX, true).apply { setPadding(0, dp(14), 0, dp(6)) })
        val autoPrefs = Profiles.prefs(this)
        for ((label, key) in listOf("Auto Reply" to "auto_reply_on", "Auto Post" to "auto_post_on", "Auto Action" to "auto_action_on")) {
            col.addView(AppUi.toggle(this, label, autoPrefs.getBoolean(key, key != "auto_action_on")) { next ->
                autoPrefs.edit().putBoolean(key, next).apply(); draw()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        val unrestricted = pm.isIgnoringBatteryOptimizations(packageName)
        col.addView(text(if (unrestricted) "Battery: unrestricted (good)" else "Battery: limited. Phones may stop background work. Allow it below.", 13f, if (unrestricted) green else amber).apply { setPadding(0, dp(10), 0, 0) })
        col.addView(button("ALLOW UNRESTRICTED BATTERY USE", cyan) {
            try {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            } catch (e: Exception) { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        })

        col.addView(text(if (notificationsAllowed()) "Notifications: allowed" else "Notifications: not allowed. They are needed to show the background notice.", 13f, if (notificationsAllowed()) green else amber).apply { setPadding(0, dp(10), 0, 0) })
        if (!notificationsAllowed()) col.addView(button("ALLOW NOTIFICATIONS", cyan) { askNotifications() })

        col.addView(text("Some phone makers (for example Xiaomi, Oppo, Vivo, Samsung) also have an auto-start or 'never sleep' setting. Turn that on for TS Agent too, or background work can stop.", 12f, 0xFF6F8577.toInt()).apply { setPadding(0, dp(14), 0, 0) })
    }

    private fun notificationsAllowed() = Build.VERSION.SDK_INT < 33 || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 88)
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 88) { if (res.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) toast("Allowed. Tap BACKGROUND MODE again.") else toast("Notifications are needed"); draw() }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
}
