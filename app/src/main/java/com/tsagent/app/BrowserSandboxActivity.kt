package com.tsagent.app

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Browser sandbox (step 4). A separate browser inside the app for research the owner allows.
 * Rules: only sites on the allowed list open; no file access, no downloads, no cookies kept after the page closes,
 * no typing into forms. Reading the page text is shown to the owner.
 */
class BrowserSandboxActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var out: TextView
    private lateinit var addr: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8)); setBackgroundColor(Theme.BG) }
        addr = EditText(this).apply { hint = "https://... (শুধু অনুমোদিত সাইট)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@BrowserSandboxActivity, radius = 14) }
        root.addView(addr, LinearLayout.LayoutParams(-1, -2))
        root.addView(AppUi.button(this, "খুলুন", Theme.G) { go(addr.text.toString().trim()) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            setDownloadListener { _, _, _, _, _ -> Toast.makeText(this@BrowserSandboxActivity, "ডাউনলোড বন্ধ আছে।", Toast.LENGTH_SHORT).show() }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(v: WebView?, r: WebResourceRequest?): Boolean {
                    val host = r?.url?.host ?: return true
                    return !allowed(host).also { if (!it) out.text = "এই সাইট অনুমোদিত নয়: $host" }
                }
            }
        }
        root.addView(FrameLayout(this).apply { addView(web, FrameLayout.LayoutParams(-1, dp(360))) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        root.addView(AppUi.button(this, "পাতার লেখা পড়ো", Theme.C) {
            web.evaluateJavascript("(function(){return document.body ? document.body.innerText.slice(0,4000) : ''})()") { s ->
                out.text = (s ?: "").trim('"').replace("\\n", "\n")
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); gravity = Gravity.START; setPadding(dp(8), dp(8), dp(8), dp(8)) }
        root.addView(out, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
        CookieManager.getInstance().setAcceptCookie(false)
    }

    private fun allowed(host: String): Boolean {
        val list = Profiles.prefs(this).getStringSet("sandbox_domains", emptySet()) ?: emptySet()
        return list.any { host == it || host.endsWith(".$it") }
    }

    private fun go(url: String) {
        if (!url.startsWith("https://")) { out.text = "নিরাপদ https:// ঠিকানা দিন।"; return }
        val host = android.net.Uri.parse(url).host ?: ""
        if (!allowed(host)) { out.text = "এই সাইট অনুমোদিত তালিকায় নেই। প্রথমে তালিকায় যোগ করুন।"; return }
        web.loadUrl(url)
    }

    override fun onDestroy() {
        CookieManager.getInstance().removeAllCookies(null)
        web.destroy()
        super.onDestroy()
    }
}
