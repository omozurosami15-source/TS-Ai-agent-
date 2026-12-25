package com.tsagent.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Watches which app comes to the front. If the app is locked, a PIN screen is shown over it.
 * The app stays closed until the PIN is right. Needs the Accessibility and "display over other apps" permissions.
 */
class AppLockService : AccessibilityService() {
    private var overlay: LinearLayout? = null
    private var showingFor: String? = null
    private val main = Handler(Looper.getMainLooper())

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { try {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg.startsWith("com.android.systemui")) return
        if (!AppLock.isLocked(this, pkg) || AppLock.recentlyUnlocked(pkg)) return
        if (showingFor == pkg) return
        main.post { show(pkg) }
    
        } catch (e: Throwable) { try { ProblemLog.add(this, "accessibility", (e.message ?: e.javaClass.simpleName)) } catch (x: Throwable) {} }
    }

    override fun onInterrupt() { removeOverlay() }

    private fun label(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    private fun show(pkg: String) {
        removeOverlay()
        if (!Lock.enabled(this)) return
        showingFor = pkg
        val dp = { v: Int -> (v * resources.displayMetrics.density).toInt() }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Theme.BG)
        }
        box.addView(TextView(this).apply { text = "LOCKED"; textSize = 22f; setTextColor(Theme.G); typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER })
        box.addView(TextView(this).apply { text = label(pkg); textSize = 16f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(20)) })
        val pin = EditText(this).apply {
            hint = "PIN"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 22f; gravity = Gravity.CENTER
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
        }
        val shield = android.widget.ImageView(this).apply {
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            val bmp = try { assets.open("icons/security.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
            if (bmp != null) setImageBitmap(bmp)
        }
        box.addView(shield, LinearLayout.LayoutParams(dp(110), dp(110)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        val dots = TextView(this).apply {
            textSize = 20f; setTextColor(Theme.G); gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
        }
        fun refreshDots() { dots.text = (0 until 4).joinToString("  ") { if (it < pin.text.length) "●" else "○" } }
        box.addView(dots, LinearLayout.LayoutParams(-1, -2))
        // pin stays as the text holder (hidden); the keypad types into it
        pin.visibility = View.GONE
        box.addView(pin, LinearLayout.LayoutParams(-1, -2))
        val pad = android.widget.GridLayout(this).apply { columnCount = 3 }
        for (k in listOf("1","2","3","4","5","6","7","8","9","","0","⌫")) {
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
        box.addView(pad, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        refreshDots()
        val unlock = TextView(this).apply {
            text = "UNLOCK"; textSize = 16f; setTextColor(Theme.BG); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(14), dp(14), dp(14), dp(14)); background = GradientDrawable().apply { setColor(Theme.G); cornerRadius = dp(26).toFloat() }
            setOnClickListener {
                if (Lock.check(this@AppLockService, pin.text.toString())) {
                    removeOverlay(); showingFor = null
                    if (AppLock.voiceEnabled(this@AppLockService)) {
                        startActivity(android.content.Intent(this@AppLockService, VoiceChallengeActivity::class.java)
                            .putExtra("pkg", pkg).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else AppLock.markUnlocked(pkg)
                } else { Toast.makeText(this@AppLockService, "Wrong PIN", Toast.LENGTH_SHORT).show(); pin.setText("") }
            }
        }
        box.addView(unlock, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        val cancel = TextView(this).apply {
            text = "BACK TO HOME"; textSize = 13f; setTextColor(Theme.C); gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0)
            setOnClickListener { removeOverlay(); showingFor = null; performGlobalAction(GLOBAL_ACTION_HOME) }
        }
        box.addView(cancel)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE)
        try {
            (getSystemService(WINDOW_SERVICE) as WindowManager).addView(box, params)
            overlay = box
        } catch (e: Exception) { showingFor = null }
    }

    private fun removeOverlay() {
        overlay?.let { try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (e: Exception) { } }
        overlay = null
    }

    override fun onDestroy() { removeOverlay(); super.onDestroy() }
}
