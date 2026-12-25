package com.tsagent.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AgentService : AccessibilityService() {
    companion object { var instance: AgentService? = null }

    private var nodes: List<AccessibilityNodeInfo> = emptyList()
    /** The label each numbered element had when the screen was read, so a stale number is never clicked. */
    private var labels: List<String> = emptyList()
    val hud by lazy { HudController(this) }

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: Intent?): Boolean {
        instance = null; hud.hide()
        Profiles.prefs(this).edit().putBoolean("acc_lost", true).apply()
        return super.onUnbind(intent)
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { try {
        } catch (e: Throwable) { try { ProblemLog.add(this, "accessibility", (e.message ?: e.javaClass.simpleName)) } catch (x: Throwable) {} }
    }
    override fun onInterrupt() {}

    /** Numbered list of what is on screen, for the AI to read. */
    /** Package name of the app on screen now (null if unknown). Used to wait until a launched app is up. */
    fun labelAt(i: Int): String = labels.getOrNull(i) ?: ""
    fun labelCount(): Int = labels.size

    /** Long press on an item from the last screen list. */
    fun longPressIndex(i: Int): Boolean {
        val n = nodes.getOrNull(i) ?: return false
        val rect = android.graphics.Rect(); n.getBoundsInScreen(rect)
        return gesture(rect.centerX().toFloat(), rect.centerY().toFloat(), rect.centerX().toFloat(), rect.centerY().toFloat(), 700L)
    }

    /** Swipe: "up", "down", "left" or "right" across the middle of the screen. */
    fun swipe(dir: String): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat(); val h = dm.heightPixels.toFloat()
        val cx = w / 2; val cy = h / 2
        return when (dir) {
            "up" -> gesture(cx, h * 0.8f, cx, h * 0.25f, 350L)
            "down" -> gesture(cx, h * 0.25f, cx, h * 0.8f, 350L)
            "left" -> gesture(w * 0.85f, cy, w * 0.15f, cy, 350L)
            "right" -> gesture(w * 0.15f, cy, w * 0.85f, cy, 350L)
            else -> false
        }
    }

    fun recents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun notifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    /** Opens an installed app by its package name (for example com.whatsapp). */
    fun openApp(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { startActivity(intent); true } catch (e: Exception) { false }
    }

    private fun gesture(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long): Boolean {
        val path = android.graphics.Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val stroke = android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, ms)
        return dispatchGesture(android.accessibilityservice.GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    /** The screen as a picture (Android 11 and later). Blocks up to 5 seconds. Null if not possible. */
    fun captureBitmap(): android.graphics.Bitmap? {
        if (android.os.Build.VERSION.SDK_INT < 30) return null
        val latch = java.util.concurrent.CountDownLatch(1)
        var result: android.graphics.Bitmap? = null
        try {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
                override fun onSuccess(r: ScreenshotResult) {
                    try {
                        val hb = r.hardwareBuffer
                        val bmp = android.graphics.Bitmap.wrapHardwareBuffer(hb, r.colorSpace)
                        result = bmp?.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                        hb.close()
                    } catch (e: Exception) { }
                    latch.countDown()
                }
                override fun onFailure(code: Int) { latch.countDown() }
            })
            latch.await(5, java.util.concurrent.TimeUnit.SECONDS)
        } catch (e: Exception) { }
        return result
    }

    fun currentPackage(): String? = rootInActiveWindow?.packageName?.toString()

    fun dumpScreen(): String {
        val root = rootInActiveWindow ?: return "(screen unavailable)"
        // While TS Agent itself is on screen, the agent must not tap or type into it or press Home/Back.
        if (root.packageName == packageName) { nodes = emptyList(); labels = emptyList(); return "(TS Agent is on screen. Do not act on it.)" }
        val list = mutableListOf<AccessibilityNodeInfo>()
        val labelList = mutableListOf<String>()
        val sb = StringBuilder("app: ${root.packageName}\n")
        val screenH = resources.displayMetrics.heightPixels.coerceAtLeast(1)
        val rect = android.graphics.Rect()
        var scrollable = false
        fun walk(n: AccessibilityNodeInfo?) {
            if (n == null || list.size >= 60 || !n.isVisibleToUser) return
            val label = if (n.isPassword) "(hidden)" else (n.text ?: n.contentDescription)?.toString()?.take(80) ?: ""
            if (n.isScrollable) scrollable = true
            if (label.isNotBlank() || n.isClickable || n.isEditable) {
                val kind = when { n.isEditable -> "input"; n.isClickable -> "button"; else -> "text" }
                n.getBoundsInScreen(rect)
                val mid = (rect.top + rect.bottom) / 2
                val where = when { mid < screenH / 3 -> "top"; mid > screenH * 2 / 3 -> "bottom"; else -> "middle" }
                val cls = (n.className?.toString() ?: "").substringAfterLast('.')
                sb.append("[${list.size}] $kind ($where, $cls): $label\n")
                list.add(n)
                labelList.add(label)
            }
            for (i in 0 until n.childCount) walk(n.getChild(i))
        }
        walk(root)
        if (scrollable) sb.append("(this screen scrolls: use scroll down to see more items)\n")
        if (labelList.size < 3) sb.append("(very few items can be read here; if the goal is not clear, say so instead of guessing)\n")
        nodes = list
        labels = labelList
        return sb.toString()
    }

    /** Sara Watch: true when this screen must not be sent to the AI (a password field is visible, or the app is on the block list). */
    fun isPrivateScreen(blocked: Set<String>): Boolean {
        val root = rootInActiveWindow ?: return false
        if (root.packageName?.toString() in blocked) return true
        var found = false
        fun walk(n: AccessibilityNodeInfo?, depth: Int) {
            if (n == null || found || depth > 30) return
            if (n.isPassword && n.isVisibleToUser) { found = true; return }
            for (i in 0 until n.childCount) walk(n.getChild(i), depth + 1)
        }
        walk(root, 0)
        return found
    }

    /** Sara Watch: short plain text of what is on screen. Does not touch the numbered list the agent taps from. */
    fun watchText(): String {
        val root = rootInActiveWindow ?: return "(screen unavailable)"
        val sb = StringBuilder("app: ${root.packageName}\n")
        var count = 0
        fun walk(n: AccessibilityNodeInfo?) {
            if (n == null || count >= 60 || sb.length > 900 || !n.isVisibleToUser) return
            if (!n.isPassword) {
                val t = (n.text ?: n.contentDescription)?.toString()?.take(80).orEmpty()
                if (t.isNotBlank()) { sb.append(t).append('\n'); count++ }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i))
        }
        walk(root)
        return sb.toString()
    }

    /** Sara Watch: blocking (call from a background thread). A small JPEG of the screen, or null (Android 11+ only; secure screens fail or come out black). */
    fun screenshotJpeg(): ByteArray? {
        if (Build.VERSION.SDK_INT < 30) return null
        val latch = CountDownLatch(1)
        var out: ByteArray? = null
        try {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY, mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                    try {
                        val hw = Bitmap.wrapHardwareBuffer(r.hardwareBuffer, r.colorSpace)
                        val soft = hw?.copy(Bitmap.Config.ARGB_8888, false)
                        r.hardwareBuffer.close()
                        if (soft != null) out = Snap.jpeg(soft, 1024, 65)
                    } catch (e: Exception) {}
                    latch.countDown()
                }
                override fun onFailure(errorCode: Int) { latch.countDown() }
            })
        } catch (e: Exception) { return null }
        latch.await(4, TimeUnit.SECONDS)
        return out
    }

    /** True when the element with this number still has the same label as when the screen was read. */
    private fun stillSame(i: Int, n: AccessibilityNodeInfo): Boolean {
        val was = labels.getOrNull(i) ?: return true
        if (was.isBlank()) return true
        val now = (n.text ?: n.contentDescription)?.toString()?.take(60) ?: ""
        return now == was
    }

    fun tapIndex(i: Int): Boolean {
        val n = nodes.getOrNull(i) ?: return false
        if (!stillSame(i, n)) return false
        val r = Rect()
        n.getBoundsInScreen(r)
        hud.ripple(r.centerX().toFloat(), r.centerY().toFloat())
        var c: AccessibilityNodeInfo? = n
        while (c != null && !c.isClickable) c = c.parent
        if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        return gesture(r.centerX().toFloat(), r.centerY().toFloat())
    }

    fun typeIndex(i: Int, text: String): Boolean {
        val n = nodes.getOrNull(i) ?: return false
        if (!stillSame(i, n)) return false
        n.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        return setText(n, text)
    }

    private fun setText(n: AccessibilityNodeInfo, text: String): Boolean {
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun clickByText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        for (n in root.findAccessibilityNodeInfosByText(text)) {
            var c: AccessibilityNodeInfo? = n
            while (c != null && !c.isClickable) c = c.parent
            if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        }
        return false
    }

    fun typeText(text: String): Boolean {
        val f = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        return setText(f, text)
    }

    fun tapAt(x: Float, y: Float): Boolean {
        hud.ripple(x, y)
        return gesture(x, y)
    }

    private fun gesture(x: Float, y: Float): Boolean {
        val p = Path().apply { moveTo(x, y) }
        return dispatchGesture(
            GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(p, 0, 50)).build(),
            null, null
        )
    }

    fun back() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home() = performGlobalAction(GLOBAL_ACTION_HOME)

    fun scrollDown() {
        val m = resources.displayMetrics
        hud.ripple(m.widthPixels / 2f, m.heightPixels * 0.7f)
        val p = Path().apply {
            moveTo(m.widthPixels / 2f, m.heightPixels * 0.7f)
            lineTo(m.widthPixels / 2f, m.heightPixels * 0.3f)
        }
        dispatchGesture(
            GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(p, 0, 300)).build(),
            null, null
        )
    }

    fun global(action: Int) = performGlobalAction(action)

    fun pressEnter(): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        val f = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        return f.performAction(android.R.id.accessibilityActionImeEnter)
    }

    fun scrollUp() {
        val m = resources.displayMetrics
        hud.ripple(m.widthPixels / 2f, m.heightPixels * 0.3f)
        val p = Path().apply {
            moveTo(m.widthPixels / 2f, m.heightPixels * 0.3f)
            lineTo(m.widthPixels / 2f, m.heightPixels * 0.7f)
        }
        dispatchGesture(
            GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(p, 0, 300)).build(),
            null, null
        )
    }

    /** Yes/No box drawn over whatever app is open. */
    fun confirm(msg: String, onResult: (Boolean) -> Unit) {
        Handler(Looper.getMainLooper()).post {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(0xEE020C07.toInt())
                setPadding(40, 40, 40, 40)
            }
            box.addView(TextView(this).apply { text = "[CONFIRM] " + msg; setTextColor(Theme.G); textSize = 15f; typeface = android.graphics.Typeface.MONOSPACE })
            val row = LinearLayout(this)
            fun b(label: String, r: Boolean) = Button(this).apply {
                text = label
                setOnClickListener { wm.removeView(box); onResult(r) }
            }
            row.addView(b("Yes", true))
            row.addView(b("No", false))
            box.addView(row)
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.BOTTOM }
            wm.addView(box, lp)
        }
    }
    /** Takes a screenshot with the accessibility service (Android 11 and newer) and saves it as a PNG. */
    fun takeShotToFile(ctx: android.content.Context, onDone: (Boolean) -> Unit) {
        if (android.os.Build.VERSION.SDK_INT < 31) { onDone(false); return }
        takeScreenshot(android.view.Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
            override fun onSuccess(result: ScreenshotResult) {
                try {
                    val buf = result.hardwareBuffer
                    val hw = android.graphics.Bitmap.wrapHardwareBuffer(buf, result.colorSpace)
                    val soft = hw?.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                    buf.close()
                    if (soft == null) { onDone(false); return }
                    val bos = java.io.ByteArrayOutputStream(); soft.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, bos)
                    val ok = FileOut.save(ctx, "shot-${System.currentTimeMillis() / 1000}.png", bos.toByteArray()) != null
                    onDone(ok)
                } catch (e: Exception) { onDone(false) }
            }
            override fun onFailure(errorCode: Int) { onDone(false) }
        })
    }

    /** A screenshot as PNG bytes, for the AI to look at (Android 12 and newer). */
    fun takeShotBytes(onDone: (ByteArray?) -> Unit) {
        if (android.os.Build.VERSION.SDK_INT < 31) { onDone(null); return }
        takeScreenshot(android.view.Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
            override fun onSuccess(result: ScreenshotResult) {
                try {
                    val hw = android.graphics.Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)
                    val soft = hw?.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                    result.hardwareBuffer.close()
                    if (soft == null) { onDone(null); return }
                    val bos = java.io.ByteArrayOutputStream(); soft.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, bos)
                    onDone(bos.toByteArray())
                } catch (e: Exception) { onDone(null) }
            }
            override fun onFailure(errorCode: Int) { onDone(null) }
        })
    }
}
