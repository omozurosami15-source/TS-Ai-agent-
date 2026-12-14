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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg.startsWith("com.android.systemui")) return
        if (!AppLock.isLocked(this, pkg) || AppLock.recentlyUnlocked(pkg)) return
        if (showingFor == pkg) return
        main.post { show(pkg) }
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
            background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }
        }
        box.addView(pin, LinearLayout.LayoutParams(-1, -2))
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
