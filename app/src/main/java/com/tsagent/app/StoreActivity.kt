package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * App store: the published apps, free or paid. A paid app is opened or downloaded only after the owner approves the order.
 * Buying here creates an order; no payment is taken by the app itself.
 */
class StoreActivity : Activity() {
    private lateinit var col: LinearLayout
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "অ্যাপ স্টোর", "সব অ্যাপ এক জায়গায়। পেইড অ্যাপ অনুমোদনের পর চালু হবে।", { finish() }))
        Thread {
            val list = PublishedApps.fetch()
            main.post { render(list) }
        }.start()
    }

    private fun token(): String? = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }

    private fun render(list: List<JSONObject>) {
        if (list.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো অ্যাপ নেই।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (app in list) {
            val price = app.optDouble("price", 0.0)
            col.addView(TextView(this).apply {
                text = app.optString("name") + "\n" + (if (price <= 0) "বিনামূল্যে" else "মূল্য: " + "%.0f".format(price) + " (অনুমোদনের পর চালু)")
                textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@StoreActivity, radius = 16)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            col.addView(PublishedApps.card(this, app, token(), { dp(it) }), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
            if (price > 0) col.addView(AppUi.button(this, "কিনুন (অর্ডার তৈরি)", Theme.G) { buy(app.optString("id")) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        }
        col.addView(AppUi.button(this, "অ্যাপ লিস্ট (ক্যাটাগরি অনুযায়ী)", Theme.G) { startActivity(Intent(this, AppCatalogActivity::class.java)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        col.addView(AppUi.button(this, "আমার অর্ডার দেখুন", Theme.C) { startActivity(Intent(this, MyOrdersActivity::class.java)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
    }

    private fun buy(appId: String) {
        val t = token()
        if (t.isNullOrBlank()) { Toast.makeText(this, "আগে লগইন করুন", Toast.LENGTH_LONG).show(); return }
        Thread {
            val msg = try {
                val c = URL(Config.AUTH_BASE.trimEnd('/') + "/orders.php").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 20000
                c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $t")
                c.outputStream.use { it.write(JSONObject().put("app_id", appId).toString().toByteArray(Charsets.UTF_8)) }
                JSONObject(c.inputStream.bufferedReader().use { it.readText() }).let { j -> j.optString("payment_url").takeIf { it.isNotBlank() }?.let { url -> runOnUiThread { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) } }; j.optString("message", "হয়েছে") }
            } catch (e: Exception) { "অর্ডার হয়নি: " + (e.message ?: "") }
            main.post { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }
        }.start()
    }

    private fun myOrders() {
        val t = token()
        if (t.isNullOrBlank()) { Toast.makeText(this, "আগে লগইন করুন", Toast.LENGTH_LONG).show(); return }
        Thread {
            val text = try {
                val c = URL(Config.AUTH_BASE.trimEnd('/') + "/orders.php").openConnection() as HttpURLConnection
                c.setRequestProperty("Authorization", "Bearer $t"); c.connectTimeout = 15000; c.readTimeout = 20000
                val arr = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optJSONArray("orders")
                if (arr == null || arr.length() == 0) "কোনো অর্ডার নেই।" else (0 until arr.length()).joinToString("\n") {
                    val o = arr.getJSONObject(it)
                    val st = when (o.optString("status")) { "approved" -> "অনুমোদিত"; "rejected" -> "বাতিল"; else -> "অপেক্ষমাণ" }
                    "অর্ডার ${o.optInt("id")} · ${st} · মূল্য ${o.optString("price")}"
                }
            } catch (e: Exception) { "দেখা যায়নি: " + (e.message ?: "") }
            main.post { Toast.makeText(this, text, Toast.LENGTH_LONG).show() }
        }.start()
    }
}
