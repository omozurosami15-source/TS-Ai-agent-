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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** My orders: each order with its app name, price, status, and a pay button while it is waiting for payment. */
class MyOrdersActivity : Activity() {
    private lateinit var col: LinearLayout
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "আমার অর্ডার", "অর্ডারের অবস্থা। অপেক্ষমাণ অর্ডারে পেমেন্ট পেজ খোলা যাবে।", { finish() }))
        load()
    }

    private fun token(): String? = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }

    private fun load() {
        val t = token()
        if (t.isNullOrBlank()) { col.addView(TextView(this).apply { text = "অর্ডার দেখতে আগে লগইন করুন।"; setTextColor(Theme.DIM) }); return }
        Thread {
            val fresh = try {
                val c = URL(Config.AUTH_BASE.trimEnd('/') + "/orders.php").openConnection() as HttpURLConnection
                c.setRequestProperty("Authorization", "Bearer $t"); c.connectTimeout = 8000; c.readTimeout = 10000
                val arr = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optJSONArray("orders")
                (0 until (arr?.length() ?: 0)).map { arr!!.getJSONObject(it) }
            } catch (e: Exception) { null }
            // when the website is down, the last orders seen on this phone are shown
            if (fresh != null) ServerHealth.saveList(this, "orders", fresh.map { it.toString() })
            val orders = fresh ?: ServerHealth.loadList(this, "orders").mapNotNull { try { JSONObject(it) } catch (e: Exception) { null } }
            val names = AppCatalog.all(this).associate { it.optString("id") to it.optString("title") }
            main.post {
                if (fresh == null) col.addView(TextView(this).apply { text = "ওয়েবসাইট এখন বন্ধ। " + ServerHealth.cacheAgeText(this@MyOrdersActivity, "orders"); setTextColor(Theme.DIM) })
                render(orders, names)
            }
        }.start()
    }

    private fun render(orders: List<JSONObject>?, names: Map<String, String>) {
        if (orders.isNullOrEmpty()) { col.addView(TextView(this).apply { text = "এখনো কোনো অর্ডার নেই।"; setTextColor(Theme.DIM) }); return }
        val fmt = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US)
        for (o in orders) {
            val status = o.optString("status")
            val label = when (status) { "approved" -> "অনুমোদিত · অ্যাপ খোলা যাবে"; "rejected" -> "বাতিল"; else -> "পেমেন্টের অপেক্ষায়" }
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@MyOrdersActivity, radius = 16) }
            box.addView(TextView(this).apply { text = names[o.optString("app_id")] ?: o.optString("app_id"); textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD) })
            box.addView(TextView(this).apply { text = "অর্ডার ${o.optInt("id")} · মূল্য ${o.optString("price")} টাকা · " + fmt.format(Date(o.optLong("created") * 1000)); textSize = 12f; setTextColor(Theme.DIM) })
            box.addView(TextView(this).apply { text = label; textSize = 13f; setTextColor(if (status == "approved") Theme.G else Theme.TX); setPadding(0, dp(4), 0, 0) })
            if (status == "pending") box.addView(AppUi.button(this, "পেমেন্ট পেজ খুলুন", Theme.G) { payAgain(o.optString("app_id")) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            col.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        col.addView(AppUi.button(this, "সব অ্যাপ (অ্যাপ লিস্ট)", Theme.C) { startActivity(Intent(this, AppCatalogActivity::class.java)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    /** Asks the server for the payment page of this app's open order, then opens it. */
    private fun payAgain(appId: String) {
        val t = token() ?: return
        Thread {
            val res = try {
                val c = URL(Config.AUTH_BASE.trimEnd('/') + "/orders.php").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 25000
                c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $t")
                c.outputStream.use { it.write(JSONObject().put("app_id", appId).toString().toByteArray(Charsets.UTF_8)) }
                JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            } catch (e: Exception) { null }
            main.post {
                val url = res?.optString("payment_url").orEmpty()
                if (url.isNotBlank()) startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                else Toast.makeText(this, res?.optString("message") ?: "পেমেন্ট পেজ পাওয়া যায়নি। আবার চেষ্টা করুন।", Toast.LENGTH_LONG).show()
            }
        }.start()
    }
}
