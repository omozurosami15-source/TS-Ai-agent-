package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Bundle
import android.os.StatFs
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Phone tools: battery, storage, Wi-Fi, Bluetooth, flashlight, and the app list. Reads only what it needs; nothing is changed without a tap. */
class PhoneToolsActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private var torchOn = false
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
        col.addView(text("PHONE TOOLS", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Live status of this phone. Nothing here changes a setting without your tap.", 13f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })
        val stopped = SafetyStop.active(this)
        col.addView(button(if (stopped) "EMERGENCY STOP IS ON: tap to resume" else "EMERGENCY STOP: stop the agent, speech, auto reply and briefing now", 0xFFFF3B5C.toInt()) {
            if (stopped) SafetyStop.resume(this) else SafetyStop.stop(this)
            Toast.makeText(this, if (SafetyStop.active(this)) "Stopped" else "Resumed", Toast.LENGTH_SHORT).show(); draw()
        })

        // battery (sticky broadcast: no permission needed)
        val batt = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batt?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batt?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batt?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        col.addView(card("Battery: ${if (level >= 0) (level * 100 / scale) else "?"}% ${if (charging) "(charging)" else "(not charging)"}"))

        // storage (app's own storage, no permission needed)
        val stat = StatFs(filesDir.absolutePath)
        val total = stat.totalBytes; val free = stat.availableBytes
        col.addView(card("Storage: ${gb(free)} free of ${gb(total)}"))

        // Wi-Fi and network (ACCESS_NETWORK_STATE)
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val net = when {
            caps == null -> "no connection"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile data"
            else -> "other network"
        }
        col.addView(card("Network: $net"))

        // Bluetooth (BLUETOOTH on older phones, BLUETOOTH_CONNECT on Android 12+)
        val bt = try {
            (getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter
        } catch (e: SecurityException) { null }
        val btText = when {
            bt == null -> "Bluetooth: not available or permission needed"
            bt.isEnabled -> "Bluetooth: on"
            else -> "Bluetooth: off"
        }
        col.addView(card(btText))

        // flashlight (no camera permission needed for the torch)
        val hasFlash = try {
            val cam = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cam.cameraIdList.any { id -> cam.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        } catch (e: Exception) { false }
        col.addView(button(if (!hasFlash) "Flashlight: not available on this phone" else "FLASHLIGHT: " + (if (torchOn) "ON (tap to turn off)" else "OFF (tap to turn on)"), if (torchOn) green else cyan) {
            if (!hasFlash) return@button
            try {
                val cam = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cam.cameraIdList.first { cam.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                torchOn = !torchOn
                cam.setTorchMode(id, torchOn)
            } catch (e: Exception) { Toast.makeText(this, "Could not change the flashlight", Toast.LENGTH_SHORT).show() }
            draw()
        })

        // apps you can open (launcher apps)
        col.addView(label("APPS (tap to open)"))
        val pm = packageManager
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launch, 0).map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .sortedBy { it.first.lowercase() }
        for ((name, pkg) in apps.take(60)) {
            col.addView(button(name, 0xFF6F8577.toInt()) {
                pm.getLaunchIntentForPackage(pkg)?.let { startActivity(it) } ?: Toast.makeText(this, "Cannot open $name", Toast.LENGTH_SHORT).show()
            })
        }
        if (apps.size > 60) col.addView(text("Showing 60 of ${apps.size} apps.", 12f, 0xFF6F8577.toInt()))
    }

    private fun gb(b: Long) = "%.1f GB".format(b / 1_073_741_824.0)

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }

    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }

    private fun card(s: String) = text(s, 14f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }

    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13.5f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
}
