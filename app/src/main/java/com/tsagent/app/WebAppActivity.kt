package com.tsagent.app

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

/** Opens a website inside TS Agent as an app. Links to other sites open in the browser. */
open class WebAppActivity : Activity() {
    protected open val startUrl: String = ""
    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                    val host = android.net.Uri.parse(url).host ?: return false
                    val home = android.net.Uri.parse(startUrl).host ?: return false
                    return if (host == home || host.endsWith(".$home")) false
                    else { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))); true }
                }
            }
            webChromeClient = WebChromeClient()
        }
        setContentView(FrameLayout(this).apply { addView(web, FrameLayout.LayoutParams(-1, -1)) })
        web.loadUrl(startUrl)
    }

    @Deprecated("Use back for web history")
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else super.onBackPressed() }

    override fun onDestroy() { web.destroy(); super.onDestroy() }
}
