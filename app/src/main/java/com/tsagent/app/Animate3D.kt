package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Makes a 3D animation page from a description (the AI writes one HTML file with Three.js), and shows it inside the app. */
object Animate3D {
    /** The last animation made, kept in memory so the viewer can open it. */
    @Volatile var lastHtml: String = ""
    @Volatile var lastUri: android.net.Uri? = null

    /** Keeps the last animation in a file, so a scheduled job can prepare it and the viewer can open it later. */
    fun saveLast(ctx: Context, html: String, name: String) {
        lastHtml = html
        java.io.File(ctx.filesDir, "anim_last.html").writeText(html, Charsets.UTF_8)
        lastUri = FileOut.save(ctx, name, html.toByteArray(Charsets.UTF_8))
    }

    fun loadLast(ctx: Context): String {
        if (lastHtml.isNotEmpty()) return lastHtml
        val f = java.io.File(ctx.filesDir, "anim_last.html")
        return if (f.exists()) f.readText(Charsets.UTF_8).also { lastHtml = it } else ""
    }

    /** Sends the last animation file to another app (for example a messaging app). */
    fun share(ctx: Context) {
        val u = lastUri ?: return
        FileOut.share(ctx, u, "animation.html")
    }

    private const val SYSTEM = """You write one complete, self-contained HTML page with a 3D animation, using Three.js.
Rules:
- Output ONLY the HTML, from <!doctype html> to </html>. No markdown, no explanation.
- Load three.js only from https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js (version r128) in a script tag.
- No other external files or images. Everything is drawn with three.js geometry, lights and text (use canvas textures if needed).
- Full screen, dark background, smooth animation with requestAnimationFrame, responsive to window size.
- Show the words the user asks for, in the same language the user wrote in (Bangla or English), clearly readable.
- Keep it light: under 200 lines of code."""

    private val makeWords = Regex("(তৈরি|বানাও|বানা|বানিয়ে|করো|create|make|build|generate|দাও)", RegexOption.IGNORE_CASE)
    private val animWords = Regex("(অ্যানিমেশন|এনিমেশন|অ্যানিমেট|animation|animate|3d|3 d|থ্রিডি|থ্রি ডি|থ্রি-ডি)", RegexOption.IGNORE_CASE)

    /** True when a chat message asks for animations to be made. */
    fun wants(q: String): Boolean = animWords.containsMatchIn(q) && makeWords.containsMatchIn(q)

    /** How many animations were asked for (1 to 5). Digits, Bangla digits and simple words. */
    fun countFrom(q: String): Int {
        val bn = "০১২৩৪৫৬৭৮৯"
        val mapped = q.map { c -> val i = bn.indexOf(c); if (i >= 0) ('0' + i) else c }.joinToString("")
        Regex("\\b([1-9])\\b").find(mapped)?.let { return it.groupValues[1].toInt().coerceIn(1, 5) }
        val words = listOf("এক" to 1, "দুই" to 2, "দু'" to 2, "দুটো" to 2, "দুইটা" to 2, "তিন" to 3, "তিনটা" to 3, "তিনটি" to 3,
            "চার" to 4, "চারটা" to 4, "চারটি" to 4, "পাঁচ" to 5, "পাচ" to 5, "পাঁচটা" to 5, "পাঁচটি" to 5,
            "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5)
        val l = q.lowercase()
        for ((w, n) in words) if (l.contains(w)) return n
        return 1
    }

    /** Makes one animation and returns its HTML. Blocking: call from a background thread. */
    fun makeBlocking(ctx: Context, request: String): String {
        val raw = Llm.complete(ctx, SYSTEM, request, 6000, false)
        val start = raw.indexOf("<!doctype", ignoreCase = true).takeIf { it >= 0 } ?: raw.indexOf("<html", ignoreCase = true)
        val end = raw.lastIndexOf("</html>", ignoreCase = true)
        if (start < 0 || end < start) throw Exception("The AI did not return a 3D page.")
        return raw.substring(start, end + "</html>".length)
    }

    fun make(ctx: Context, request: String, done: (String?, String?) -> Unit) {
        Thread {
            try {
                val raw = Llm.complete(ctx, SYSTEM, request, 6000, false)
                val start = raw.indexOf("<!doctype", ignoreCase = true).takeIf { it >= 0 } ?: raw.indexOf("<html", ignoreCase = true)
                val end = raw.lastIndexOf("</html>", ignoreCase = true)
                if (start < 0 || end < start) throw Exception("The AI did not return a 3D page. Try a simpler description.")
                val html = raw.substring(start, end + "</html>".length)
                lastHtml = html
                done(html, null)
            } catch (e: Exception) { done(null, e.message ?: "Could not make the animation.") }
        }.start()
    }
}

/** Creates a 3D animation from a description, saves it, and opens it in the app. */
class Animate3DActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var prompt: EditText
    private var status = ""
    private var busy = false
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "3D Animation", "Describe it. TS Agent makes a 3D animation and opens it.", { finish() }))
        prompt = EditText(this).apply {
            hint = "e.g. 2027 written in glowing 3D letters, rising like a sunrise"
            setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f; minLines = 4
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }
        }
        col.addView(prompt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, if (busy) "MAKING..." else "CREATE 3D ANIMATION", Theme.G) { if (!busy) create() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        if (Animate3D.loadLast(this).isNotEmpty()) col.addView(AppUi.button(this, "SHARE LAST ANIMATION", Theme.G) { Animate3D.share(this) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        if (Animate3D.loadLast(this).isNotEmpty()) col.addView(AppUi.button(this, "OPEN LAST ANIMATION", Theme.C) { openViewer() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        if (status.isNotEmpty()) col.addView(TextView(this).apply { text = status; textSize = 14f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setPadding(0, dp(14), 0, 0) })
    }

    private fun create() {
        val req = prompt.text.toString().trim()
        if (req.length < 4) { status = "Describe the animation first."; show(); return }
        busy = true; status = "Making your 3D animation... this can take a minute."; show()
        Animate3D.make(this, req) { html, err ->
            runOnUiThread {
                busy = false
                if (html != null) {
                    val name = "animation-${System.currentTimeMillis() / 1000}.html"
                    Animate3D.saveLast(this, html, name)
                    status = "Done. Saved to Downloads/TS Agent ($name)."
                    openViewer()
                } else status = err ?: "Could not make it."
                show()
            }
        }
    }

    private fun openViewer() {
        startActivity(android.content.Intent(this, Animate3DViewActivity::class.java))
    }
}

/** Shows the last 3D animation inside the app. Needs internet for the Three.js library. */
class Animate3DViewActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            loadDataWithBaseURL("https://cdnjs.cloudflare.com/", Animate3D.loadLast(this@Animate3DViewActivity), "text/html", "utf-8", null)
        }
        val box = FrameLayout(this)
        box.addView(web, FrameLayout.LayoutParams(-1, -1))
        val close = TextView(this).apply {
            text = "‹ BACK"; textSize = 13f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD)
            setPadding(AppUi.dp(this@Animate3DViewActivity, 14), AppUi.dp(this@Animate3DViewActivity, 14), AppUi.dp(this@Animate3DViewActivity, 14), AppUi.dp(this@Animate3DViewActivity, 14))
            background = GradientDrawable().apply { setColor(0xCC120C2A.toInt()); setStroke(AppUi.dp(this@Animate3DViewActivity, 2), Theme.G); cornerRadius = AppUi.dp(this@Animate3DViewActivity, 16).toFloat() }
            setOnClickListener { finish() }
        }
        box.addView(close, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(AppUi.dp(this@Animate3DViewActivity, 12), AppUi.dp(this@Animate3DViewActivity, 12), 0, 0) })
        setContentView(box)
    }
}
