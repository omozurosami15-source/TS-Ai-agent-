package com.tsagent.app

import android.app.Activity
import android.app.DownloadManager
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Apps the owner published from the website owner panel. Loaded from the website; APK downloads need the login. */
object PublishedApps {
    fun base(): String = Config.AUTH_BASE.substringBeforeLast("/")

    /** The list of published apps: name, logo URL, APK URL. Empty on any error. */
    fun fetch(): List<JSONObject> = try {
        val c = URL(base() + "/apps_list.php").openConnection() as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 20000
        val arr = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONArray("apps")
        (0 until arr.length()).map { arr.getJSONObject(it) }
    } catch (e: Exception) { emptyList() }

    /** The source ZIP of an app, for a buyer whose order was approved. */
    fun downloadSource(a: Activity, app: JSONObject, sessionToken: String?) {
        if (sessionToken.isNullOrBlank()) { Toast.makeText(a, "আগে লগইন করুন।", Toast.LENGTH_LONG).show(); return }
        val req = DownloadManager.Request(Uri.parse(base() + "/asset.php?id=" + app.optString("id") + "&type=source"))
            .addRequestHeader("Cookie", "ts_token=$sessionToken")
            .setTitle(app.optString("name") + " (source)").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(a, android.os.Environment.DIRECTORY_DOWNLOADS, app.optString("name") + "-source.zip")
        a.getSystemService(DownloadManager::class.java).enqueue(req)
        Toast.makeText(a, "সোর্স ডাউনলোড শুরু হয়েছে।", Toast.LENGTH_SHORT).show()
    }

    fun fullUrl(rel: String): String = if (rel.startsWith("http")) rel else base() + "/" + rel.removePrefix("/")

    fun download(a: Activity, app: JSONObject, sessionToken: String?) {
        if (sessionToken.isNullOrBlank()) { Toast.makeText(a, "আগে লগইন করুন।", Toast.LENGTH_LONG).show(); return }
        val req = DownloadManager.Request(Uri.parse(fullUrl(app.optString("apk"))))
            .addRequestHeader("Cookie", "ts_token=$sessionToken")
            .setTitle(app.optString("name")).setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(a, android.os.Environment.DIRECTORY_DOWNLOADS, app.optString("name") + ".apk")
        a.getSystemService(DownloadManager::class.java).enqueue(req)
        Toast.makeText(a, "ডাউনলোড শুরু হয়েছে।", Toast.LENGTH_SHORT).show()
    }

    /** A card for one published app: logo, name, and one or two buttons: open inside TS Agent, and download the APK. */
    fun card(a: Activity, app: JSONObject, token: String?, dp: (Int) -> Int): LinearLayout =
        LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
            if (app.optString("logo").isNotBlank()) addView(ImageView(a).apply {
                Thread {
                    val bmp = try { URL(fullUrl(app.optString("logo"))).openStream().use { BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
                    if (bmp != null) post { setImageBitmap(bmp) }
                }.start()
            }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(12) })
            addView(TextView(a).apply { text = app.optString("name"); textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD) },
                LinearLayout.LayoutParams(0, -2, 1f))
            val btns = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
            fun pill(label: String, action: () -> Unit) = addPill(btns, label, dp, action)
            val canOpen = app.optBoolean("can_open") || app.optBoolean("web")
            val canDownload = app.optBoolean("can_download") || app.optString("apk").isNotBlank()
            if (canOpen) pill("খুলুন") {
                val target = fullUrl(app.optString("open"))
                // the login is sent only to our own server, never to another website
                val safeToken = if (target.startsWith(base())) token ?: "" else ""
                a.startActivity(android.content.Intent(a, WebAppViewerActivity::class.java)
                    .putExtra("url", target).putExtra("title", app.optString("name")).putExtra("token", safeToken))
            }
            if (canDownload) pill("ডাউনলোড") { download(a, app, token) }
            if (app.optBoolean("has_source")) pill("সোর্স কোড") { downloadSource(a, app, token) }
            addView(btns)
        }

    private fun addPill(parent: LinearLayout, label: String, dp: (Int) -> Int, action: () -> Unit) {
        parent.addView(TextView(parent.context).apply {
            text = label; textSize = 13f; setTextColor(Theme.BG); setPadding(dp(12), dp(8), dp(12), dp(8)); gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(Theme.G); cornerRadius = dp(14).toFloat() }
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = dp(4) })
    }
}
