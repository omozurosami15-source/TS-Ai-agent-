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
        col.addView(AppUi.titleBar(this, "APP LOCK", "Lock any app with your PIN. Locked apps open only after the PIN is right."))

        val accOn = isAccessibilityOn()
        col.addView(card(if (accOn) "Accessibility: ON" else "Accessibility: OFF. Needed to see which app opens."))
        if (!accOn) col.addView(AppUi.button(this, "TURN ON ACCESSIBILITY", Theme.C) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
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
        col.addView(pin, LinearLayout.LayoutParams(-1, -2))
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
            col.addView(AppUi.pill(this, (if (on) "LOCKED   " else "open       ") + name, on) {
                AppLock.setLocked(this, pkg, !on); show()
            }.apply { gravity = Gravity.START; textSize = 13f }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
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
