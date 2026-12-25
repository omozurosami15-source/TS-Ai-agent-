package com.tsagent.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Runs one of the owner's app projects inside TS Agent (files in assets/apps/<id>).
 * The page can ask TS Agent's main AI through window.TSAgent.ask (the owner's own API setting).
 * A crash of the page never closes TS Agent: it shows a message and a back button instead.
 */
class AppHostActivity : Activity() {
    private var web: WebView? = null
    private val main = Handler(Looper.getMainLooper())

    /** Bridge used by the page: ask(prompt, id). The answer goes back by _done(id, text, failed). */
    inner class Bridge {
        @JavascriptInterface
        fun ask(prompt: String, id: String) {
            Thread {
                val result = try {
                    Llm.complete(this@AppHostActivity, SYSTEM_FOR_APPS + AppKnowledge.block(), prompt.take(4000), 1200, false) to false
                } catch (e: Exception) { (e.message ?: "উত্তর আসেনি") to true }
                val safe = org.json.JSONObject.quote(result.first)
                main.post { web?.evaluateJavascript("window.TSAgent._done(" + org.json.JSONObject.quote(id) + ", " + safe + ", " + result.second + ");", null) }
            }.start()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra("id")
        val exists = id != null && try { assets.list("apps/$id")?.contains("index.html") == true } catch (e: Exception) { false }
        if (!exists) { showMessage("এই অ্যাপের ফাইল পাওয়া যায়নি।"); return }
        try {
            val w = WebView(this)
            web = w
            w.settings.javaScriptEnabled = true
            w.settings.domStorageEnabled = true
            w.settings.allowFileAccess = true
            w.settings.mediaPlaybackRequiresUserGesture = false
            w.addJavascriptInterface(Bridge(), "TSAgentBridge")
            w.webChromeClient = WebChromeClient()
            w.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (request.url.toString().startsWith("file:///android_asset/")) return false
                    try { startActivity(Intent(Intent.ACTION_VIEW, request.url)) } catch (e: Exception) { Toast.makeText(this@AppHostActivity, "খোলা যায়নি", Toast.LENGTH_SHORT).show() }
                    return true
                }
                override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                    showMessage("এই অ্যাপের পাতা বন্ধ হয়ে গেছে। আবার খুলুন।")
                    return true
                }
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                    if (request.isForMainFrame) showMessage("পাতা খুলতে সমস্যা হয়েছে।")
                }
            }
            setContentView(w)
            w.loadUrl("file:///android_asset/apps/$id/index.html")
        } catch (e: Throwable) {
            showMessage("অ্যাপ খুলতে সমস্যা: " + (e.message ?: ""))
        }
    }

    /** A plain screen with a message and a back button (used when the page cannot open). */
    private fun showMessage(text: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(48, 48, 48, 48); setBackgroundColor(0xFF101416.toInt()) }
        box.addView(TextView(this).apply { this.text = text; textSize = 16f; setTextColor(0xFFEAF6F1.toInt()); gravity = Gravity.CENTER })
        box.addView(android.widget.Button(this).apply { this.text = "ফিরে যাও"; setOnClickListener { finish() } })
        setContentView(box)
    }

    override fun onBackPressed() {
        val w = web
        if (w != null && w.canGoBack()) w.goBack() else super.onBackPressed()
    }

    override fun onDestroy() { try { web?.destroy() } catch (e: Exception) { }; super.onDestroy() }

    companion object {
        const val SYSTEM_FOR_APPS = "You are the AI of this app, working for the owner. Answer in the owner's language, clearly and briefly. Do not invent facts."
    }
}
