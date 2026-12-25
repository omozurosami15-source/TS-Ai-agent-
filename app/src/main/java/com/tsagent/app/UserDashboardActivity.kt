package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * User dashboard: my apps (open or download), my orders and their status, and the support contact.
 * Builds of new apps are not started from here yet (see the saved plan): this page only shows what you have.
 */
class UserDashboardActivity : Activity() {
    private lateinit var col: LinearLayout
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "আমার ড্যাশবোর্ড", "আমার অ্যাপ, অর্ডার ও সহায়তা।", { finish() }))
        col.addView(TextView(this).apply { text = "লোড হচ্ছে..."; textSize = 13f; setTextColor(Theme.DIM) })
        Thread {
            val apps = PublishedApps.fetch()
            val orders = fetchOrders()
            main.post { render(apps, orders) }
        }.start()
    }

    private fun token(): String? = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }

    private fun fetchOrders(): List<JSONObject>? {
        val t = token() ?: return null
        return try {
            val c = URL(Config.AUTH_BASE.trimEnd('/') + "/orders.php").openConnection() as HttpURLConnection
            c.setRequestProperty("Authorization", "Bearer $t"); c.connectTimeout = 15000; c.readTimeout = 20000
            val arr = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optJSONArray("orders")
            if (arr == null) emptyList() else (0 until arr.length()).map { arr.getJSONObject(it) }
        } catch (e: Exception) { null }
    }

    private fun render(apps: List<JSONObject>, orders: List<JSONObject>?) {
        col.removeAllViews()
        col.addView(AppUi.header(this, "আমার ড্যাশবোর্ড", "আমার অ্যাপ, অর্ডার ও সহায়তা।", { finish() }))
        if (token() == null) {
            col.addView(TextView(this).apply { text = "অর্ডার ও কেনা অ্যাপ দেখতে আগে লগইন করুন।"; textSize = 13f; setTextColor(Theme.A); setPadding(0, dp(10), 0, dp(6)) })
        }
        col.addView(TextView(this).apply { text = "আমার অ্যাপ (খুলুন / ডাউনলোড)"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(10), 0, dp(4)) })
        if (apps.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো অ্যাপ নেই।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (app in apps) col.addView(PublishedApps.card(this, app, token(), { dp(it) }), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "আমার অর্ডার ও সাবস্ক্রিপশন"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
        when {
            orders == null -> col.addView(TextView(this).apply { text = "অর্ডার দেখা যায়নি (লগইন বা ইন্টারনেট দেখুন)।"; textSize = 13f; setTextColor(Theme.DIM) })
            orders.isEmpty() -> col.addView(TextView(this).apply { text = "এখনো কোনো অর্ডার নেই।"; textSize = 13f; setTextColor(Theme.DIM) })
            else -> for (o in orders) col.addView(TextView(this).apply {
                val st = when (o.optString("status")) { "approved" -> "অনুমোদিত"; "rejected" -> "বাতিল"; else -> "অনুমোদনের অপেক্ষায়" }
                text = "অর্ডার ${o.optInt("id")} · ${o.optString("app_id").take(8)} · মূল্য ${o.optString("price")}\n$st"
                textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8)); background = AppUi.card(this@UserDashboardActivity, radius = 12)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        }

        col.addView(TextView(this).apply { text = "সহায়তা ও AI সহকারী"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
        col.addView(AppUi.button(this, "AI সহকারীকে জিজ্ঞেস করুন", Theme.C) { startActivity(Intent(this, ChatPageActivity::class.java)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(AppUi.button(this, "অ্যাপ স্টোর", Theme.G) { startActivity(Intent(this, StoreActivity::class.java)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(TextView(this).apply { text = "পেমেন্ট, রিফান্ড বা সমস্যার জন্য অ্যাডমিনকে লিখুন। টাকা ও অ্যাক্সেসের সিদ্ধান্ত অ্যাডমিন দেয়।"; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(8), 0, 0) })
    }
}
