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

        col.addView(AppUi.header(this, "Apps", "Your tools and apps. Get more from the store.", { finish() }))
        search = EditText(this).apply {
            hint = "search apps"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(22).toFloat() }, Theme.G)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { showInstalled() }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        col.addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10); bottomMargin = dp(12) })

        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16))
            background = Glow.wrap(GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF2B1B6B.toInt(), 0xFF0B2A6B.toInt(), 0xFF140B3A.toInt())).apply { cornerRadius = dp(20).toFloat() }, 0xFF8A5CFF.toInt())
            setOnClickListener { startActivity(Intent(this@AppsHubActivity, AppStoreActivity::class.java)) }
            addView(android.widget.ImageView(this@AppsHubActivity).apply {
                scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                val bmp = try { assets.open("designs/06_apps_store_banner.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
                if (bmp != null) setImageBitmap(bmp)
            }, LinearLayout.LayoutParams(-1, dp(110)).apply { bottomMargin = dp(10) })
            addView(TextView(this@AppsHubActivity).apply { text = "Get More Apps"; textSize = 18f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD) })
            addView(TextView(this@AppsHubActivity).apply { text = "from TS Agent"; textSize = 14f; setTextColor(0xFFD9CCFF.toInt()); setPadding(0, dp(2), 0, dp(10)) })
            addView(TextView(this@AppsHubActivity).apply {
                text = "OPEN STORE  \u2192"; textSize = 12f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(20).toFloat() }, Theme.G)
            }, LinearLayout.LayoutParams(-2, -2))
        }
        col.addView(banner, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        if (false) col.addView(AppUi.solid(this, "GET MORE APPS  (App store)") { startActivity(Intent(this, AppStoreActivity::class.java)) }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        // apps published by the owner from the website (loads in the background)
        val publishedBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(publishedBox, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        Thread {
            val list = PublishedApps.fetch()
            if (list.isEmpty()) return@Thread
            val token = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }
            runOnUiThread {
                publishedBox.addView(label("Available apps"))
                for (app in list) publishedBox.addView(PublishedApps.card(this, app, token, { dp(it) }), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            }
        }.start()
        // our apps (the 29 projects): logo, name, and open. Buying and approval are handled in the catalog screen.
        col.addView(label("OUR APPS"))
        val ourRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val catalog = try { AppCatalog.all(this) } catch (e: Exception) { emptyList() }
        catalog.chunked(3).forEach { chunk ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; weightSum = 3f }
            chunk.forEach { o ->
                val logoPath = AppCatalog.logoPath(o)
                row.addView(tile(o.optString("title", o.optString("name")), {
                    try { if (logoPath != null) android.graphics.drawable.BitmapDrawable(resources, assets.open(logoPath).use { android.graphics.BitmapFactory.decodeStream(it) }) else null } catch (e: Exception) { null }
                }, { startActivity(Intent(this@AppsHubActivity, AppCatalogActivity::class.java)) }), LinearLayout.LayoutParams(0, -2, 1f))
            }
            ourRows.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        col.addView(ourRows, LinearLayout.LayoutParams(-1, -2))
        col.addView(label("TS AGENT"))
        val own = GridLayout(this).apply { columnCount = 4 }
        for (app in AppRegistry.installed(this)) {
            try { own.addView(tile(app.name, { icon(app.icon) }, { startActivity(Intent(this@AppsHubActivity, app.open)) })) } catch (e: Exception) { }
        }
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
            try { installedGrid.addView(tile(name, { info.loadIcon(pm) }, {
                val pkg = info.activityInfo.packageName
                val intent = pm.getLaunchIntentForPackage(pkg)
                if (intent != null) startActivity(intent) else Toast.makeText(this, "Cannot open $name", Toast.LENGTH_SHORT).show()
            })) } catch (e: Exception) { }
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
