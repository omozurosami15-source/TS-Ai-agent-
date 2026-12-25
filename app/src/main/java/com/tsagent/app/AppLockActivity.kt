package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** App lock settings: the PIN, the permissions it needs, and which apps are locked. */
class AppLockActivity : Activity() {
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
        col.addView(AppUi.header(this, "APP LOCK", "Lock any app with your PIN. Locked apps open only after the PIN is right.", { finish() }))

        val accOn = isAccessibilityOn()
        col.addView(card(if (accOn) "Accessibility: ON" else "Accessibility: OFF. Needed to see which app opens."))
        if (!accOn) col.addView(AppUi.solid(this, "TURN ON ACCESSIBILITY") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val overlayOn = Settings.canDrawOverlays(this)
        col.addView(card(if (overlayOn) "Display over other apps: ON" else "Display over other apps: OFF. Needed to show the PIN screen."))
        if (!overlayOn) col.addView(AppUi.button(this, "ALLOW DISPLAY OVER APPS", Theme.C) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        col.addView(label("PIN"))
        if (Lock.enabled(this)) {
            col.addView(card("A PIN is set. Enter it to change it."))
        }
        val pin = EditText(this).apply {
            hint = "new PIN (4 to 8 digits)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 18f
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setPadding(dp(14), dp(10), dp(14), dp(10)); background = AppUi.card(this@AppLockActivity, radius = 16)
        }
        // the sheet's App Lock: a shield, four PIN dots, and a 1-9, 0, backspace keypad
        val shield = android.widget.ImageView(this).apply {
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            val bmp = try { assets.open("icons/security.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
            if (bmp != null) setImageBitmap(bmp)
        }
        col.addView(shield, LinearLayout.LayoutParams(dp(120), dp(120)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(12) })
        val dots = TextView(this).apply {
            text = "● ● ● ●"; textSize = 20f; setTextColor(Theme.G); gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(12))
            background = AppUi.card(this@AppLockActivity, radius = 16)
        }
        fun refreshDots() {
            val n = pin.text.length.coerceAtLeast(4).coerceAtMost(8)
            dots.text = (0 until n).joinToString("  ") { if (it < pin.text.length) "●" else "○" }
        }
        col.addView(dots, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val pad = android.widget.GridLayout(this).apply { columnCount = 3 }
        val keys = listOf("1","2","3","4","5","6","7","8","9","","0","⌫")
        for (k in keys) {
            val key = TextView(this).apply {
                text = k; textSize = 22f; gravity = Gravity.CENTER; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD)
                background = if (k.isEmpty()) null else GradientDrawable().apply { shape = GradientDrawable.OVAL; setStroke(dp(2), Theme.G); setColor(Theme.PANEL) }
                setOnClickListener {
                    when {
                        k == "⌫" -> if (pin.text.isNotEmpty()) pin.setText(pin.text.dropLast(1))
                        k.isNotEmpty() && pin.text.length < 8 -> pin.setText(pin.text.toString() + k)
                    }
                    refreshDots()
                }
            }
            pad.addView(key, android.widget.GridLayout.LayoutParams().apply { width = dp(84); height = dp(64); setMargins(dp(8), dp(6), dp(8), dp(6)) })
        }
        col.addView(pad, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        refreshDots()
        col.addView(AppUi.button(this, "SAVE PIN", Theme.G) {
            val v = pin.text.toString().trim()
            Toast.makeText(this, Lock.set(this, v), Toast.LENGTH_SHORT).show()
            if (v.length in 4..8) show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        col.addView(label("VOICE STEP (optional, after the PIN)"))
        col.addView(card(if (AppLock.voiceEnabled(this)) "Voice step: ON. The PIN is still asked first." else "Voice step: OFF. The PIN alone opens locked apps."))
        val phrase = EditText(this).apply {
            hint = "a phrase you will say, e.g. blue river nine"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 16f
            setPadding(dp(14), dp(10), dp(14), dp(10)); background = AppUi.card(this@AppLockActivity, radius = 16)
        }
        col.addView(phrase, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "SAVE VOICE PHRASE (turns voice step ON)", Theme.G) {
            Toast.makeText(this, AppLock.setVoicePhrase(this, phrase.text.toString()), Toast.LENGTH_SHORT).show(); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        if (AppLock.voiceEnabled(this)) col.addView(AppUi.button(this, "TURN VOICE STEP OFF", Theme.RED) { AppLock.setVoiceOn(this, false); show() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        col.addView(label("LOCKED APPS"))
        val locked = AppLock.locked(this)
        val pm = packageManager
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launch, 0).map { (it.loadLabel(pm)?.toString() ?: it.activityInfo.packageName) to it.activityInfo.packageName }
            .filter { it.second != packageName }.distinctBy { it.second }.sortedBy { it.first.lowercase() }
        for ((name, pkg) in apps) {
            val on = pkg in locked
            col.addView(AppUi.toggle(this, name, on) { _ ->
                AppLock.setLocked(this, pkg, !on); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        col.addView(TextView(this).apply {
            text = "Tap an app to lock or unlock it. Force-stopping TS Agent or removing its permissions turns the lock off."
            textSize = 11f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, 0)
        })
    }

    private fun isAccessibilityOn(): Boolean {
        val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return s.contains("$packageName/${AppLockService::class.java.name}") || s.contains("$packageName/.AppLockService")
    }

    private fun card(s: String) = TextView(this).apply {
        text = s; textSize = 13f; setTextColor(Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12))
        background = AppUi.card(this@AppLockActivity); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }

    private fun label(s: String) = TextView(this).apply { text = s; textSize = 12f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) }
}
