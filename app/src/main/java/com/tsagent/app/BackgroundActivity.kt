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
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private val amber = 0xFFFFB02E.toInt()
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
        col.addView(text("BACKGROUND MODE", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Keeps scheduled posts, calls, emails, the morning briefing and auto reply running when the app is closed. A notification stays on while it runs.", 13f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(12)) })

        val on = BackgroundMode.enabled(this)
        col.addView(button(if (on) "BACKGROUND MODE: ON (tap to turn off)" else "BACKGROUND MODE: OFF (tap to turn on)", if (on) green else 0xFFFF3B5C.toInt()) {
            if (!on && !notificationsAllowed()) { askNotifications(); return@button }
            BackgroundMode.setEnabled(this, !on); draw()
        })

        val pm = getSystemService(PowerManager::class.java)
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
