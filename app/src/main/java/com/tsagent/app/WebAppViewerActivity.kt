package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import android.view.Gravity

/**
 * Opens an app made by the owner (a web app) inside TS Agent, like the other in-app tools.
 * The login cookie is sent so the owner's files open only for a logged-in user.
 */
class WebAppViewerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("url") ?: ""
        val title = intent.getStringExtra("title") ?: "App"
        val token = intent.getStringExtra("token") ?: ""
        val box = FrameLayout(this)
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
        if (token.isNotBlank()) {
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setCookie(url, "ts_token=$token; Path=/; Secure; HttpOnly")
            CookieManager.getInstance().flush()
        }
        box.addView(web, FrameLayout.LayoutParams(-1, -1))
        box.addView(TextView(this).apply {
            text = "‹  $title"; textSize = 14f; setTextColor(0xFF00FF9C.toInt()); setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(0xCC03100A.toInt()); gravity = Gravity.CENTER_VERTICAL
            setOnClickListener { finish() }
        }, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        setContentView(box)
        if (url.isNotBlank()) web.loadUrl(url)
    }

    private fun dp(v: Int) = AppUi.dp(this, v)
}
