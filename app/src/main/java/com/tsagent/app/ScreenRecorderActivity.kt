package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Screen recorder page: asks Android for permission to record the screen, then starts the recording service. */
class ScreenRecorderActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var button: TextView
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(24), dp(20), dp(24)) }
        col.setBackgroundColor(Theme.BG)
        setContentView(col)
        col.addView(AppUi.header(this, "SCREEN RECORDER", "Records what is on the screen to Downloads/TS Agent. Android asks you to allow it each time.", { finish() }))
        col.addView(TextView(this).apply { text = "Records what is on the screen (video only) to Downloads/TS Agent. Android asks you to allow it each time. A notification with a STOP button stays on while it records."; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(6), 0, dp(18)) })
        status = TextView(this).apply { textSize = 15f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(12)) }
        col.addView(status)
        button = AppUi.button(this, "START RECORDING", Theme.RED) { onTap() }
        col.addView(button, LinearLayout.LayoutParams(-1, -2))
        refresh()
    }

    override fun onResume() { super.onResume(); if (::status.isInitialized) refresh() }

    private fun refresh() {
        val on = ScreenRecorderService.running
        status.text = if (on) "Recording..." else "Ready. Tap START."
        button.text = if (on) "STOP RECORDING" else "START RECORDING"
        (button.background as GradientDrawable).setColor(if (on) Theme.DIM else Theme.RED)
    }

    private fun onTap() {
        if (ScreenRecorderService.running) {
            startService(Intent(this, ScreenRecorderService::class.java).setAction(ScreenRecorderService.ACTION_STOP))
            refresh()
            return
        }
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), 301)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 301) return
        if (res == RESULT_OK && data != null) {
            val i = Intent(this, ScreenRecorderService::class.java).setAction(ScreenRecorderService.ACTION_START)
                .putExtra("code", res).putExtra("data", data)
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        } else status.text = "Permission was not given."
        window.decorView.postDelayed({ refresh() }, 400)
    }
}
