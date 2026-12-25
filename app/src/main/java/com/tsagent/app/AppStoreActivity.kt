package com.tsagent.app

import android.app.Activity
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * App store: every TS Agent app with its logo, a short description, and INSTALL or REMOVE.
 * Installed apps show in the Apps hub. Removing an app only hides it; its data is kept.
 */
class AppStoreActivity : Activity() {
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
        col.addView(AppUi.header(this, "App Store", "Install the apps you want. Remove the ones you do not use.", { finish() }))
        for (app in AppRegistry.apps) {
            val on = AppRegistry.isInstalled(this, app.id)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@AppStoreActivity)
            }
            val bmp = try { assets.open("icons/${app.icon}.png").use { BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
            if (bmp != null) card.addView(ImageView(this).apply { setImageBitmap(bmp) }, LinearLayout.LayoutParams(dp(60), dp(60)).apply { rightMargin = dp(12) })
            val text = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            text.addView(TextView(this).apply { this.text = app.name; textSize = 16f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD) })
            text.addView(TextView(this).apply { this.text = app.desc; textSize = 12f; setTextColor(Theme.TX); setPadding(0, dp(3), 0, dp(6)) })
            text.addView(AppUi.pill(this@AppStoreActivity, if (on) "REMOVE" else "INSTALL", !on) {
                AppRegistry.setInstalled(this@AppStoreActivity, app.id, !on)
                Toast.makeText(this@AppStoreActivity, if (on) "Removed. Data is kept." else "Installed. Find it in Apps.", Toast.LENGTH_SHORT).show()
                show()
            })
            card.addView(text, LinearLayout.LayoutParams(0, -2, 1f))
            col.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        col.addView(TextView(this).apply {
            text = "More apps will be added to the store over time. A new app arrives with a TS Agent update."
            textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(8), 0, 0)
        })
    }
}
