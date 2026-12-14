package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import java.io.File

/** Opens a project's index.html inside the app, so a built site can be seen on the phone. */
class PreviewActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val name = intent.getStringExtra("project") ?: ""
        val index = File(File(filesDir, "projects"), name + "/index.html")
        if (name.isBlank() || !index.exists()) {
            setContentView(TextView(this).apply { text = "No index.html in this project yet. Build it first."; setPadding(48, 48, 48, 48) })
            return
        }
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            webViewClient = WebViewClient()
            loadUrl("file://" + index.absolutePath)
        }
        setContentView(web)
    }
}
