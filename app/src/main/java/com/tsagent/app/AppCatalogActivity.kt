package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** App list by category: each app with its logo, and Open. */
class AppCatalogActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "App List", "All apps by category. Tap a card to open.", { finish() }))
        val all = AppCatalog.all(this)
        for ((key, label) in AppCatalog.categories) {
            val items = all.filter { it.optString("category") == key }
            if (items.isEmpty()) continue
            col.addView(TextView(this).apply { text = "$label  (${items.size})"; textSize = 16f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
            for (o in items) col.addView(card(o), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
    }

    private fun card(o: org.json.JSONObject): LinearLayout {
        val id = o.optString("id")
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@AppCatalogActivity, radius = 16) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val logo = AppCatalog.logoPath(o)
        val iv = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            if (logo != null) try { setImageBitmap(assets.open(logo).use { android.graphics.BitmapFactory.decodeStream(it) }) } catch (e: Exception) { }
        }
        top.addView(iv, LinearLayout.LayoutParams(dp(52), dp(52)).apply { rightMargin = dp(12) })
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        info.addView(TextView(this).apply { text = o.optString("title"); textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD) })
        info.addView(TextView(this).apply { text = kindLabel(o) + (if (o.optBoolean("review")) "  ·  পর্যালোচনা চলছে" else ""); textSize = 12f; setTextColor(Theme.DIM) })
        top.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        box.addView(top)
        box.addView(TextView(this).apply { text = "Price: " + AppCatalog.PRICE + " Tk"; textSize = 14f; setTextColor(Theme.G); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(6), 0, 0) })
        box.addView(AppUi.button(this, "Buy (" + AppCatalog.PRICE + " Tk)", Theme.G) { buy(id) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        box.addView(AppUi.button(this, openLabel(id, o), Theme.C) { open(id, o) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        return box
    }

    private fun kindLabel(o: org.json.JSONObject): String = when {
        o.optString("kind").startsWith("desktop") -> "Computer only"
        o.optString("kind").startsWith("native") -> "Android app · needs an APK"
        o.optBoolean("local") -> "App · runs inside" + (if (o.optString("category") == "ai_agents") " · uses the main AI" else "")
        else -> "App"
    }

    private fun openLabel(id: String, o: org.json.JSONObject): String = when {
        o.optBoolean("local") -> "Open"
        o.optString("kind").startsWith("native") -> "Download APK"
        else -> "Open"
    }

    /** True when the owner has approved a paid order for this app (checked on the server). */
    private fun checkAccess(id: String, done: (Boolean) -> Unit) {
        if (OwnerAuth.unlocked(this)) { done(true); return }
        val t = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }
        if (t.isNullOrBlank()) { Toast.makeText(this, "Log in first", Toast.LENGTH_LONG).show(); return }
        Thread {
            // the website may be down: then the last approved list kept on this phone is used
            val ok = try {
                val c = java.net.URL(Config.AUTH_BASE.trimEnd('/') + "/orders.php").openConnection() as java.net.HttpURLConnection
                c.setRequestProperty("Authorization", "Bearer $t"); c.connectTimeout = 8000; c.readTimeout = 10000
                val arr = org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optJSONArray("orders")
                val approved = (0 until (arr?.length() ?: 0)).map { arr!!.getJSONObject(it) }.filter { it.optString("status") == "approved" }.map { it.optString("app_id") }
                ServerHealth.saveList(this, "approved_apps", approved)
                approved.contains(id)
            } catch (e: Exception) { ServerHealth.loadList(this, "approved_apps").contains(id) }
            runOnUiThread { done(ok) }
        }.start()
    }

    /** Creates an order for this app (the owner approves it in the owner panel). */
    private fun buy(id: String) {
        val t = try { SecretVault.decryptString(Profiles.prefs(this).getString("auth_token_enc", "").orEmpty()) } catch (e: Exception) { null }
        if (t.isNullOrBlank()) { Toast.makeText(this, "Log in first", Toast.LENGTH_LONG).show(); return }
        Thread {
            val msg = try {
                val c = java.net.URL(Config.AUTH_BASE.trimEnd('/') + "/orders.php").openConnection() as java.net.HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 20000
                c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $t")
                c.outputStream.use { it.write(org.json.JSONObject().put("app_id", id).toString().toByteArray(Charsets.UTF_8)) }
                org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() }).let { j -> j.optString("payment_url").takeIf { it.isNotBlank() }?.let { url -> runOnUiThread { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) } }; j.optString("message", "Done") }
            } catch (e: Exception) { "Order failed: " + (e.message ?: "") }
            runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }
        }.start()
    }

    private fun open(id: String, o: org.json.JSONObject) {
        // the owner (unlocked) opens any app directly: no login and no purchase
        if (OwnerAuth.unlocked(this) && o.optBoolean("local")) {
            startActivity(Intent(this, AppHostActivity::class.java).putExtra("id", id))
            return
        }
        when {
            o.optBoolean("local") -> checkAccess(id) { ok ->
                if (ok) startActivity(Intent(this, AppHostActivity::class.java).putExtra("id", id))
                else Toast.makeText(this, "Buy first (500 Tk). It opens after approval.", Toast.LENGTH_LONG).show()
            }
            o.optString("kind").startsWith("desktop") -> Toast.makeText(this, "This is a computer app and does not run on the phone.", Toast.LENGTH_LONG).show()
            else -> {
                // native apps: the APK is uploaded on the website (Apps page); the phone opens that page to download it
                try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Config.AUTH_BASE.trimEnd('/') + "/apps.php"))) }
                catch (e: Exception) { Toast.makeText(this, "Could not open the download page.", Toast.LENGTH_LONG).show() }
            }
        }
    }
}
