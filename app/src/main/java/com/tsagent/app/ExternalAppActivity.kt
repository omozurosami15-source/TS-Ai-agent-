package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Opens another installed app by its package name. If it is not installed, shows how to install it. */
open class ExternalAppActivity : Activity() {
    protected open val packageId: String = ""
    protected open val appName: String = ""
    protected open val howToInstall: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = packageManager.getLaunchIntentForPackage(packageId)
        if (intent != null) { startActivity(intent); finish(); return }
        val dp = { v: Int -> (v * resources.displayMetrics.density).toInt() }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(24)); gravity = Gravity.CENTER_HORIZONTAL }
        col.addView(TextView(this).apply { text = appName.uppercase(); textSize = 20f; setTextColor(Theme.G); typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD) })
        col.addView(TextView(this).apply { text = "$appName is not installed on this phone yet.\n\n$howToInstall"; textSize = 14f; setTextColor(Theme.TX); setPadding(0, dp(12), 0, dp(16)) })
        col.addView(TextView(this).apply {
            text = "INSTALL HELP"; textSize = 14f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setTextColor(Theme.BG)
            setPadding(dp(14), dp(14), dp(14), dp(14)); background = GradientDrawable().apply { setColor(Theme.G); cornerRadius = dp(26).toFloat() }
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com"))) }
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
    }
}
