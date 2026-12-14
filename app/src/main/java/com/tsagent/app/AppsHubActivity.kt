package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Apps hub, laid out like the phone's app drawer: a search box, then a grid of logos with names.
 * Top: TS Agent's own apps (gallery, screen recorder, and the ones added later).
 * Below: every app installed on the phone; tap one to open it.
 */
class AppsHubActivity : Activity() {
    private lateinit var installedGrid: GridLayout
    private lateinit var search: EditText
    private var installed: List<Pair<String, ResolveInfo>> = emptyList()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })

        col.addView(TextView(this).apply { text = "APPS"; textSize = 22f; setTextColor(Theme.G); typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD) })
        search = EditText(this).apply {
            hint = "search apps"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(22).toFloat() }
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { showInstalled() }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        col.addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10); bottomMargin = dp(12) })

        col.addView(AppUi.button(this, "GET MORE APPS  (App store)", Theme.C) { startActivity(Intent(this, AppStoreActivity::class.java)) }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        col.addView(label("TS AGENT"))
        val own = GridLayout(this).apply { columnCount = 4 }
        for (app in AppRegistry.installed(this)) own.addView(tile(app.name, { icon(app.icon) }, { startActivity(Intent(this@AppsHubActivity, app.open)) }))
        col.addView(own)

        col.addView(label("INSTALLED ON THIS PHONE"))
        installedGrid = GridLayout(this).apply { columnCount = 4 }
        col.addView(installedGrid)
        Thread {
            val pm = packageManager
            val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(launch, 0)
                .filter { it.activityInfo.packageName != packageName }
                .map { (it.loadLabel(pm)?.toString() ?: it.activityInfo.packageName) to it }
                .sortedBy { it.first.lowercase() }
            runOnUiThread { installed = list; showInstalled() }
        }.start()
    }

    private fun showInstalled() {
        installedGrid.removeAllViews()
        val q = search.text.toString().trim().lowercase()
        val pm = packageManager
        for ((name, info) in installed.filter { q.isEmpty() || it.first.lowercase().contains(q) }) {
            installedGrid.addView(tile(name, { info.loadIcon(pm) }, {
                val pkg = info.activityInfo.packageName
                val intent = pm.getLaunchIntentForPackage(pkg)
                if (intent != null) startActivity(intent) else Toast.makeText(this, "Cannot open $name", Toast.LENGTH_SHORT).show()
            }))
        }
    }

    /** One app: the logo, then the name, like the phone's app drawer. */
    private fun tile(name: String, logo: () -> android.graphics.drawable.Drawable?, onTap: () -> Unit): LinearLayout {
        val t = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(4), dp(8), dp(4), dp(8))
            setOnClickListener { onTap() }
        }
        val img = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageDrawable(runCatching { logo() }.getOrNull()) }
        t.addView(img, LinearLayout.LayoutParams(dp(56), dp(56)))
        t.addView(TextView(this).apply { text = name; textSize = 11f; setTextColor(Theme.TX); gravity = Gravity.CENTER; maxLines = 2; setPadding(0, dp(6), 0, 0) },
            LinearLayout.LayoutParams(dp(78), -2))
        t.layoutParams = GridLayout.LayoutParams().apply { width = dp(84); setMargins(dp(2), dp(4), dp(2), dp(4)) }
        return t
    }

    /** For TS Agent's own apps: the drawn icon from assets, if there is one. */
    private fun icon(key: String): android.graphics.drawable.Drawable? {
        val bmp = try { assets.open("icons/$key.png").use { BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
        return if (bmp == null) null else android.graphics.drawable.BitmapDrawable(resources, bmp)
    }

    private fun label(s: String) = TextView(this).apply { text = s; textSize = 12f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(12), 0, dp(8)) }
}
