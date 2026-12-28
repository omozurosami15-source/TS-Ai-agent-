package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.widget.ImageView
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream

/**
 * The full chat page. Opened from every CHAT button. Layout: messages, then a bottom bar with
 * + (photo, web search, clear), a text box, MIC and SEND. Each AI reply has COPY, SHARE, SPEAK and AGAIN.
 * Messages stay on this page while the app runs; they are not saved between launches.
 */
class ChatPageActivity : Activity() {
    private val accent = 0xFF28E070.toInt()
    private val user = 0xFFDCEAFB.toInt()
    private val panel = 0xFF0B1410.toInt()
    private val msgs = mutableListOf<Pair<Boolean, String>>()   // true = the user, false = MISS SARA
    private lateinit var list: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    /** The TS Agent robot logo. */
    private fun robotView(): android.widget.ImageView = android.widget.ImageView(this).apply {
        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        val bmp = try { assets.open("icons/robot_logo.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
        if (bmp != null) setImageBitmap(bmp)
    }
    private val prefs by lazy { Profiles.prefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Chat")
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Theme.BG, Theme.BG)) }

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(10)) }
        top.addView(text("‹ BACK", 13f, accent).apply { setOnClickListener { finish() } })
        top.addView(robotView(), LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(8) })
        top.addView(text("CHAT", 18f, Theme.G, true).apply { gravity = Gravity.CENTER; typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL); setShadowLayer(14f, 0f, 0f, accent) }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("NEW", 13f, accent).apply { setOnClickListener { msgs.clear(); list.removeAllViews(); ChatHistory.newChat(this@ChatPageActivity); hint() } })
        root.addView(top)

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(4), dp(12), dp(8)) }
        scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        hint()

        top.addView(text(Lang.t(this, "Summary"), 13f, Theme.C).apply { setOnClickListener { SummaryPanel.show(this@ChatPageActivity) } })

        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(10)) }
        bar.addView(TextView(this).apply {
            text = "+"; textSize = 22f; setTextColor(0xFFB4B4B4.toInt()); gravity = Gravity.CENTER
            setOnClickListener { pickAttachments() }
            background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(2, Theme.G); shape = GradientDrawable.OVAL }
        }, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(8) })
        input = EditText(this).apply {
            hint = "Reply to MISS SARA"; setTextColor(Theme.TX); setHintTextColor(0xFF9CA3AF.toInt()); textSize = 15f
            setPadding(dp(18), dp(12), dp(18), dp(12)); setTextColor(Theme.TX); background = pillBg(Theme.PANEL)
        }
        bar.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(IconView(this, IconView.SPEAK, Theme.C).apply { setPadding(dp(8), dp(8), dp(8), dp(8)) }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { leftMargin = dp(4) })
        bar.addView(TextView(this).apply {
            text = "↑"; textSize = 20f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Theme.C, Theme.M)).apply { shape = GradientDrawable.OVAL }
            setOnClickListener { send() }
        }, LinearLayout.LayoutParams(dp(44), dp(44)).apply { leftMargin = dp(8) })
        attachTray = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(12), dp(6), dp(12), dp(6)) }
        // quick buttons: the common things, one tap each
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(8), dp(4), dp(8), dp(4)) }
        val chipItems = listOf(
            "Photo / Video" to { pickAttachments() },
            "Make code" to { input.setText("একটা সম্পূর্ণ কাজের কোড লিখে দাও: "); input.setSelection(input.text.length) },
            "Open app" to { input.setText("খোলো "); input.setSelection(input.text.length) },
            "What's inside" to { input.setText("আমাদের অ্যাপে কী কী ফিচার আছে, সহজ ভাষায়, প্রতিটার কাজ ও কীভাবে খুলতে হয়"); send() },
            "Simple guide" to { startActivity(Intent(this, SimpleGuideActivity::class.java)) },
            "Offline mode" to { startActivity(Intent(this, AgentStudioActivity::class.java)) },
            "Stop" to { Agent.stopAll(this); if (longListen.running) longListen.stop(); input.hint = "কী করতে চান লিখুন বা বলুন..."; add(false, "থামানো হয়েছে। নতুন কিছু বলুন।") },
            "Video title" to { input.setText("এই ভিডিওর জন্য শিরোনাম (৭০ অক্ষরের মধ্যে), বিবরণ ও ৫টা হ্যাশট্যাগ লেখো। আগে ভিডিওতে কী হচ্ছে বলো: "); input.setSelection(input.text.length) }
        )
        for ((label, action) in chipItems) chipRow.addView(TextView(this).apply {
            text = Lang.t(this@ChatPageActivity, label); textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(7), dp(12), dp(7)); gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(1), Theme.C); cornerRadius = dp(16).toFloat() }
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(6) })
        root.addView(android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chipRow) }, LinearLayout.LayoutParams(-1, -2))
        root.addView(android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(attachTray) }, LinearLayout.LayoutParams(-1, -2))
        root.addView(bar)

        setContentView(root)
        try { watchPaste() } catch (e: Exception) { }
        restoreHistory()
        intent.getStringExtra("prefill")?.let { input.setText(it); input.setSelection(it.length) }
        if (intent.getBooleanExtra("pickFile", false)) pickFile()
        bar.getChildAt(0).setOnClickListener { menu() }
        bar.getChildAt(2).setOnClickListener { listen() }
    }

    /** Keeps the last 60 messages on this phone, so the chat is still there after the app is closed. */
    private fun saveHistory() {
        val arr = org.json.JSONArray()
        for ((u, t) in msgs.takeLast(60)) if (t != "...") arr.put(org.json.JSONObject().put("u", u).put("t", t))
        prefs.edit().putString(ChatHistory.logKey(this), arr.toString()).apply()
    }

    private fun restoreHistory() {
        val raw = prefs.getString(ChatHistory.logKey(this), "[]") ?: "[]"
        val arr = try { org.json.JSONArray(raw) } catch (e: Exception) { org.json.JSONArray() }
        if (arr.length() == 0) { hint(); return }
        val items = (0 until arr.length()).map { arr.getJSONObject(it) }
        msgs.clear()
        for (o in items) add(o.optBoolean("u"), o.optString("t"))
    }

    private fun hint() {
        list.addView(text("Ask anything. Type, speak with MIC, or add a photo with +.", 13f, 0xFF8FA99A.toInt()).apply { setPadding(dp(6), dp(20), dp(6), dp(12)) })
    }

    /** The + menu: a photo, web search on or off, and clear. */
    private fun menu() {
        val search = prefs.getBoolean("search_on", false)
        val items = arrayOf("Add a photo", "Add a file (text, PDF, code)", "Web search: " + (if (search) "ON" else "OFF") + " (tap to change)", "Summarize this chat (summary and to-do list)", "Clear this chat", "Save last answer as Word (.docx)", "Save last answer as Excel (.xlsx)", "Save last answer as PDF", "Search this chat", "Export whole chat (Word file)", "Deep thinking: " + (if (prefs.getBoolean("deep_think", false)) "ON" else "OFF"), "Live web search (Gemini): " + (if (prefs.getBoolean("live_search", false)) "ON" else "OFF"), "Read a PDF (Gemini)")
        NeonMenu.show(this, "Add", items) { i ->
            when (i) {
                0 -> startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 91)
                1 -> pickFile()
                2 -> prefs.edit().putBoolean("search_on", !search).apply()
                3 -> summarize()
                4 -> { msgs.clear(); list.removeAllViews(); ChatHistory.newChat(this@ChatPageActivity); hint() }
                5 -> saveLastAs("docx")
                6 -> saveLastAs("xlsx")
                7 -> saveLastAs("pdf")
                8 -> searchChat()
                9 -> exportChat()
                10 -> prefs.edit().putBoolean("deep_think", !prefs.getBoolean("deep_think", false)).apply()
                11 -> prefs.edit().putBoolean("live_search", !prefs.getBoolean("live_search", false)).apply()
                12 -> startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"), 93)
            }
        }
    }

    /** Finds words in this chat and shows the matching messages (up to 15). */
    private fun searchChat() {
        val input = EditText(this).apply { hint = "word to find (or you:word, sara:word)"; setTextColor(Theme.TX) }
        AlertDialog.Builder(this).setTitle("Search this chat").setView(input)
            .setPositiveButton("FIND") { _, _ ->
                val raw = input.text.toString().trim().lowercase()
                val who = when { raw.startsWith("you:") -> "you"; raw.startsWith("sara:") -> "sara"; else -> "both" }
                val q = raw.removePrefix("you:").removePrefix("sara:").trim()
                if (q.isEmpty()) return@setPositiveButton
                val hits = msgs.filter { it.second != "..." && it.second.lowercase().contains(q) && (who == "both" || (who == "you") == it.first) }.takeLast(15)
                if (hits.isEmpty()) add(false, "No message contains \"$q\".")
                else add(false, "Found ${hits.size} message(s):\n" + hits.joinToString("\n\n") { (if (it.first) "You: " else "MISS SARA: ") + it.second.take(160) })
            }
            .setNegativeButton("CANCEL", null).show()
    }

    /** Saves the whole chat as a Word file in Downloads/TS Agent. */
    private fun exportChat() {
        val text = msgs.filter { it.second != "..." }.joinToString("\n\n") { (if (it.first) "You: " else "MISS SARA: ") + it.second }
        if (text.isBlank()) { add(false, "The chat is empty."); return }
        val name = "chat-" + (System.currentTimeMillis() / 1000) + ".docx"
        val uri = FileOut.save(this, name, DocFile.docx(text))
        add(false, if (uri == null) "Could not save the chat." else "Chat saved: $name (Downloads/TS Agent)")
    }

    /** Gemini for deep thinking and live search when switched on in the + menu; otherwise the normal provider. */
    /** The answer row that is being written right now; text is shown as it arrives. */
    private var streamRow: LinearLayout? = null

    private fun gem(sys: String, prompt: String, maxTok: Int, search: Boolean): String {
        val deep = prefs.getBoolean("deep_think", false)
        val live = prefs.getBoolean("live_search", false)
        val row = streamRow
        if (!deep && !live && !search && row != null) return Llm.streamComplete(this, sys, prompt, maxTok) { partial ->
            runOnUiThread { replaceLive(row, partial) }
        }
        if (!deep && !live) return Llm.complete(this, sys, prompt, maxTok, search)
        return try { Gemini.answer(this, sys, prompt, maxTok, deep, live) } catch (e: Exception) { Llm.complete(this, sys, prompt, maxTok, search) }
    }

    /** Reads a PDF with Gemini and answers the question about it. */
    private fun askPdf(uri: android.net.Uri) {
        val bytes = try { contentResolver.openInputStream(uri)?.use { it.readBytes() } } catch (e: Exception) { null }
        if (bytes == null || bytes.size > 18_000_000) { add(false, "This PDF is too big or cannot be read (limit about 18 MB)."); return }
        val q = input.text.toString().trim().ifEmpty { "Read this PDF. Give the main points and answer what is important in it." }
        input.setText("")
        add(true, "[PDF] $q")
        val pending = add(false, "Still working on it...")
        startWorking(pending)
        Thread {
            val reply = try { Gemini.call(this, SYSTEM, listOf(Gemini.inlinePart("application/pdf", bytes), Gemini.textPart(q)), 2000, null, false).first }
                catch (e: Exception) { ProblemLog.add(this@ChatPageActivity, "chat", e.message ?: "unknown error"); "Not available: " + (e.message ?: "") }
            runOnUiThread { replace(pending, reply.trim()) }
        }.start()
    }

    /** Saves the last AI answer as a real Word or Excel file in Downloads/TS Agent. */
    private fun saveLastAs(kind: String) {
        val last = msgs.lastOrNull { !it.first && it.second != "..." }?.second
        if (last.isNullOrBlank()) { add(false, "There is no answer to save yet."); return }
        val name = "miss-sara-" + (System.currentTimeMillis() / 1000) + "." + kind
        val bytes = when (kind) { "docx" -> DocFile.docx(last); "xlsx" -> DocFile.xlsx(last); else -> DocFile.pdf(last) }
        val uri = FileOut.save(this, name, bytes)
        add(false, if (uri == null) "Could not save the file." else "Saved: $name (Downloads/TS Agent)")
    }

    /** Summarizes this chat into key points and a to-do list, shows it, and saves it as a text file. */
    private fun summarize() {
        val text = msgs.filter { it.second != "..." }.joinToString("\n") { (if (it.first) "User: " else "MISS SARA: ") + it.second }
        if (text.isBlank()) { add(false, "Nothing to summarize yet."); return }
        val pending = add(false, "...")
        Thread {
            val reply = try {
                Llm.complete(this, "Summarize the conversation below for the user. Write in the language the user used. Give: 1) key points, 2) decisions, 3) a to-do list with owners if mentioned. Plain text, no markdown, no emojis.", text.takeLast(12000), 1200, false)
            } catch (e: Exception) { ProblemLog.add(this@ChatPageActivity, "chat", e.message ?: "unknown error"); "Not available: " + (e.message ?: "") }
            val name = "summary-" + (System.currentTimeMillis() / 1000) + ".txt"
            FileOut.save(this, name, reply.toByteArray(Charsets.UTF_8))
            runOnUiThread { replace(pending, reply.trim() + "\n\nSaved: " + name) }
        }.start()
    }

    private fun pickFile() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 92)
    }

    /** When the question came by voice, the next reply is spoken aloud. */
    private var speakNext = false

    /** Long listening: tap once to start, speak as long as you need, tap again to send the whole text. */
    private val longListen by lazy {
        LongListen(this, { text -> runOnUiThread { input.setText(text); input.setSelection(text.length) } }, {
            runOnUiThread { input.hint = "কী করতে চান লিখুন বা বলুন..."; if (input.text.isNotBlank()) send() }
        })
    }

    private fun listen() {
        if (longListen.running) { longListen.stop(); return }
        // the microphone needs the owner's permission first; without it the recogniser would fail silently
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 4411)
            add(false, "মাইকের অনুমতি দিন, তারপর আবার মাইক চাপুন।")
            return
        }
        input.hint = "শুনছি... বলা শেষ হলে আবার মাইক চাপুন"
        longListen.start()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == pickFiles && res == RESULT_OK && data != null) {
            val uris = mutableListOf<android.net.Uri>()
            data.clipData?.let { for (i in 0 until it.itemCount) uris += it.getItemAt(i).uri }
            data.data?.let { uris += it }
            addAttachments(uris)
            return
        }
        if (res != RESULT_OK || data == null) return
        when (req) {
            77 -> data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { speakNext = true; input.setText(it); send() }
            91 -> data.data?.let { askWithPhoto(it) }
            93 -> data.data?.let { askPdf(it) }
            92 -> data.data?.let { handleFile(it) }
        }
    }

    private var lastQuestion = ""


    private class Attach(val uri: android.net.Uri, val isVideo: Boolean, var ready: Boolean = false, var label: String = "", var text: String? = null)
    private val attachments = mutableListOf<Attach>()
    private var attachTray: LinearLayout? = null
    private val pickFiles = 701

    private fun pickAttachments() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), pickFiles)
    }

    private fun addAttachments(uris: List<android.net.Uri>) {
        for (u in uris) {
            val mime = contentResolver.getType(u) ?: ""
            val a = Attach(u, mime.startsWith("video/"))
            attachments.add(a)
            Thread {
                try {
                    val mmr = android.media.MediaMetadataRetriever()
                    mmr.setDataSource(this, u)
                    if (a.isVideo) {
                        val ms = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        a.label = "%d:%02d".format(ms / 60000, (ms / 1000) % 60)
                    }
                    mmr.release()
                } catch (e: Exception) { }
                a.ready = true
                runOnUiThread { drawTray() }
            }.start()
        }
        drawTray()
    }

    private fun drawTray() {
        val tray = attachTray ?: return
        tray.removeAllViews()
        for ((i, a) in attachments.withIndex()) {
            if (a.text != null) {
                val lines = a.text!!.lines().size
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8))
                    background = GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(1), Theme.C); cornerRadius = dp(14).toFloat() }
                }
                card.addView(TextView(this).apply { text = "TXT"; textSize = 11f; setTextColor(Theme.BG); setPadding(dp(6), dp(2), dp(6), dp(2)); background = GradientDrawable().apply { setColor(Theme.C); cornerRadius = dp(6).toFloat() } })
                card.addView(TextView(this).apply { text = "Pasted content\n" + lines + " লাইন · " + a.text!!.length + " অক্ষর"; textSize = 12f; setTextColor(Theme.TX) })
                card.addView(TextView(this).apply { text = "×  সরাও"; textSize = 12f; setTextColor(Theme.DIM); setOnClickListener { attachments.removeAt(i); drawTray() } })
                tray.addView(card, LinearLayout.LayoutParams(dp(170), dp(110)).apply { rightMargin = dp(8) })
                continue
            }
            val box = android.widget.FrameLayout(this).apply {
                background = GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }
                clipToOutline = true
            }
            val img = android.widget.ImageView(this).apply { scaleType = android.widget.ImageView.ScaleType.CENTER_CROP }
            Thread {
                try {
                    val bmp = if (a.isVideo) {
                        val mmr = android.media.MediaMetadataRetriever(); mmr.setDataSource(this, a.uri)
                        mmr.getFrameAtTime(0).also { mmr.release() }
                    } else contentResolver.openInputStream(a.uri)?.use { BitmapFactory.decodeStream(it) }
                    if (bmp != null) runOnUiThread { img.setImageBitmap(bmp) }
                } catch (e: Exception) { }
            }.start()
            box.addView(img, android.widget.FrameLayout.LayoutParams(dp(96), dp(96)))
            if (!a.ready) box.addView(android.widget.ProgressBar(this).apply { isIndeterminate = true },
                android.widget.FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER))
            if (a.isVideo && a.label.isNotEmpty()) box.addView(TextView(this).apply {
                text = a.label; textSize = 11f; setTextColor(Color.WHITE); setPadding(dp(6), dp(2), dp(6), dp(2))
                background = GradientDrawable().apply { setColor(0xAA000000.toInt()); cornerRadius = dp(8).toFloat() }
            }, android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(4), 0, 0, dp(4)) })
            box.addView(TextView(this).apply {
                text = "×"; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xCC000000.toInt()) }
                setOnClickListener { attachments.removeAt(i); drawTray() }
            }, android.widget.FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(4), dp(4), 0) })
            tray.addView(box, LinearLayout.LayoutParams(dp(96), dp(96)).apply { rightMargin = dp(8) })
        }
    }

    private fun sendAttachments(question: String) {
        val items = attachments.toList()
        attachments.clear(); drawTray()
        input.setText("")
        val pending = add(false, "দেখছি...")
        Thread {
            val parts = StringBuilder()
            try {
                for (a in items) {
                    val answer = if (a.isVideo) {
                        VideoChat.analyze(this, a.uri, question)
                    } else {
                        val bytes = contentResolver.openInputStream(a.uri)?.use { it.readBytes() } ?: ByteArray(0)
                        Eyes.image(this, bytes, question)
                    }
                    parts.append(answer).append("\n\n")
                }
            } catch (e: Exception) { parts.append("হয়নি: ").append(e.message ?: "") }
            runOnUiThread { replace(pending, parts.toString().trim()) }
        }.start()
    }

    /** Long pasted text becomes a TXT card (like the chat in the screenshot), not a long line in the box. */
    private fun watchPaste() {
        input.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (count - before >= 500 && s != null) {
                    val full = s.toString()
                    input.post {
                        input.setText("")
                        attachments.add(Attach(android.net.Uri.EMPTY, false, true, "TXT", full.trim()))
                        drawTray()
                    }
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    /** True when a TS Agent account is signed in on this phone. */
    private fun isSignedIn(): Boolean = try {
        SecretVault.decryptString(prefs.getString("auth_token_enc", "").orEmpty()).isNotBlank()
    } catch (e: Exception) { false }

    /** A question asked before sign-in; sent again once the owner is back in the chat signed in. */
    private var pendingQuestion: String? = null

    override fun onResume() {
        super.onResume()
        val p = pendingQuestion
        if (p != null && isSignedIn() && Llm.anyKey(this)) {
            pendingQuestion = null
            input.setText(p)
            input.setSelection(p.length)
            send()
        }
    }

    private fun send() {
        // a new message while a phone task runs stops that task first: the new message is the new instruction
        if (Agent.running && input.text.isNotBlank()) { Agent.stopAll(this); add(false, "আগের কাজটি থামানো হয়েছে। এখন নতুন কথাটি দেখছি।") }
        var q0 = input.text.toString().trim()
        val pasted = attachments.filter { it.text != null }
        if (pasted.isNotEmpty()) {
            q0 = (listOf(q0) + pasted.map { it.text!! }).filter { it.isNotBlank() }.joinToString("\n\n")
            attachments.removeAll { it.text != null }
            drawTray()
        }
        if (attachments.isNotEmpty()) { sendAttachments(q0.ifEmpty { "এগুলো কী, কী সমস্যা আছে, কীভাবে ঠিক করব?" }); return }
        val q = q0
        if (q.isEmpty()) return
        lastQuestion = q
        input.setText("")
        // offline mode was left on: a new question turns it off so the AI can answer, and says so in the chat
        if (AgentStudio.offline(this) && q.isNotBlank()) {
            AgentStudio.setOffline(this, false)
            add(false, "অফলাইন মোড বন্ধ করা হয়েছে, এখন AI চালু। আবার বন্ধ করতে উপরের \"অফলাইন মোড\" বোতাম চাপুন।")
        }
        ChatRouter.tryOpen(this, q)?.let { reply ->
            add(false, reply)
            return
        }

        // AI needs a signed-in account: the chat asks, opens the login page, and resumes after sign-in
        if (!isSignedIn()) {
            pendingQuestion = q
            add(false, "বস, আগে সাইন আপ করুন অথবা লগ ইন করুন। লগইন পেজ খুলছি। লগইন হলে আপনার প্রশ্নটি নিজে থেকে চালু হবে।")
            startActivity(Intent(this, LoginActivity::class.java))
            return
        }
        // then an AI key: the chat explains step by step where to get it and where to paste it
        if (!Llm.anyKey(this)) {
            pendingQuestion = q
            add(false, "বস, এখন AI চালু করতে একটা API কী লাগবে। ধাপগুলো:\n১) উপরের 'API কী' পাতা খুলছি।\n২) সেখানে আপনার প্রদানকারী (OpenAI, Gemini বা অন্য) বেছে নিন।\n৩) ওই সাইট থেকে একটা কী তৈরি করে কপি করুন।\n৪) কী-র ঘরে পেস্ট করে 'সেভ' চাপুন।\nসেভ হলে আপনার প্রশ্নটি নিজে থেকে চালু হবে।")
            startActivity(Intent(this, ApiGuideActivity::class.java))
            return
        }
        MemoryStore.saveCommand(q)?.let { saved ->
            val ok = MemoryStore.add(this, MemoryStore.Kind.FACT, saved)
            add(false, if (ok) "ঠিক আছে, মনে রাখলাম: $saved" else "এটা মনে রাখতে পারিনি।")
            return
        }
        val lq = q.lowercase()
        if (Agent.isPhoneAction(q) || lq == "ai check" || lq == "এআই চেক" || Shortcuts.lookup(this, q) != null) runPhone(q) else ask(q, q)
    }

    private var agentRow: LinearLayout? = null

    /** Phone commands (open an app, call, send, play...) go to the command runner: instant local actions first, then the agent. */
    private fun runPhone(q: String) {
        add(true, q)
        agentRow = add(false, "...")
        CommandRunner(this) { s -> runOnUiThread { agentSay(s) } }.run(q)
    }

    private fun agentSay(s: String) {
        if (s.startsWith("•") || s.isBlank()) return
        val row = agentRow
        if (row != null) { agentRow = null; replace(row, s) } else add(false, s)
    }

    /** Sends a message: shows `display` in the chat, asks the AI with `q` (which may include file text). */
    private fun ask(display: String, q: String) {
        add(true, display)
        val history = msgs.takeLast(8).dropLast(1).joinToString("\n") { (if (it.first) "User: " else "MISS SARA: ") + it.second }
        val pending = add(false, "...")
        val search = prefs.getBoolean("search_on", false) && Entitlements.premium(this)
        Thread {
            if (Animate3D.wants(q)) {
                val at = AnimJobs.dayFrom(q)
                if (at != null) {
                    AnimJobs.book(this, q, at)
                    val when_ = java.text.SimpleDateFormat("d MMMM yyyy, h:mm a", java.util.Locale.US).format(java.util.Date(at))
                    runOnUiThread { replace(pending, "ঠিক আছে। $when_ এ অ্যানিমেশন বানিয়ে আপনাকে জানাব।") }
                    return@Thread
                }
                makeAnimations(q, pending); return@Thread
            }
            var limit: Llm.LimitReached? = null
            val reply = try {
                val build = Project.looksLikeBuild(display)
                val sys = SYSTEM + OwnerInfo.block(this) + ProblemLog.promptBlock(this) + AppKnowledge.block() + MemoryStore.promptBlock(this) + (if (build) BUILD_RULES else "")
                streamRow = if (build || search) null else pending
                try { gem(sys, if (history.isBlank()) q else "Earlier:\n$history\n\nNewest message:\n$q", if (build) 6000 else 1400, search) } finally { streamRow = null }
            } catch (e: Llm.LimitReached) { limit = e; "" }
              catch (e: Exception) { ProblemLog.add(this@ChatPageActivity, "chat", e.message ?: "unknown error"); "Not available: " + (e.message ?: "") }
            runOnUiThread {
                val l = limit
                if (l != null) showLimit(pending, l.resetAtMs) else replace(pending, reply.trim().ifBlank { "No answer. Please try again." })
            }
            learn(q)
        }.start()
    }

    /** Saves new durable facts the owner states about himself or his business, into the notes (owner mode only). */
    private fun learn(q: String) {
        if (!OwnerAuth.unlocked(this) || q.length < 12) return
        try {
            val raw = Llm.complete(this, "Extract durable facts the person states about himself, his business, his contacts or his preferences. Not questions, not temporary moods. Return ONLY a JSON array of short sentences, or []. Example: [\"Tarek's shop opens at 9 am\"]", q, 300, false)
            val a = raw.indexOf('['); val b = raw.lastIndexOf(']')
            if (a < 0 || b <= a) return
            val arr = org.json.JSONArray(raw.substring(a, b + 1))
            val old = prefs.getString("memory", "") ?: ""
            val add = (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.length in 4..200 && !old.contains(it) }
            if (add.isNotEmpty()) prefs.edit().putString("memory", (old + "\n" + add.joinToString("\n")).trim()).apply()
        } catch (e: Exception) { }
    }

    /** A document: a photo goes to the vision AI, a text file is read and sent with the question. */
    private fun handleFile(uri: android.net.Uri) {
        val mime = contentResolver.getType(uri) ?: ""
        if (mime.startsWith("image/")) { askWithPhoto(uri); return }
        val text = try { contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(60_000) } } catch (e: Exception) { null }
        if (text.isNullOrBlank()) { add(false, "Could not read this file. Try a photo or a text file."); return }
        val q = input.text.toString().trim().ifEmpty { "Analyze this file. Explain what it is and the important parts." }
        input.setText("")
        ask("[file] $q", "$q\n\nFile content:\n$text")
    }

    private fun askWithPhoto(uri: android.net.Uri) {
        val bytes = try {
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return
            val small = if (maxOf(bmp.width, bmp.height) > 1024) {
                val f = 1024f / maxOf(bmp.width, bmp.height)
                Bitmap.createScaledBitmap(bmp, (bmp.width * f).toInt().coerceAtLeast(1), (bmp.height * f).toInt().coerceAtLeast(1), true)
            } else bmp
            ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
        } catch (e: Exception) { add(false, "Could not open the photo."); return }
        val q = input.text.toString().trim().ifEmpty { "What is in this picture? Explain clearly." }
        input.setText("")
        add(true, "[photo] $q")
        val pending = add(false, "...")
        Thread {
            val reply = try { Llm.completeVision(this, SYSTEM + OwnerInfo.block(this) + ProblemLog.promptBlock(this) + AppKnowledge.block() + MemoryStore.promptBlock(this), q, listOf("Picture: the user's photo." to bytes), 900) }
                catch (e: Exception) { ProblemLog.add(this@ChatPageActivity, "chat", e.message ?: "unknown error"); "Not available: " + (e.message ?: "") }
            runOnUiThread { replace(pending, reply.trim()) }
        }.start()
    }

    /** Adds a message and returns its row, so a pending answer can be replaced later. */
    private fun userBubble(): GradientDrawable = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Theme.C, Theme.M)).apply {
        cornerRadii = floatArrayOf(dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat(), dp(6).toFloat(), dp(6).toFloat(), dp(22).toFloat(), dp(22).toFloat())
    }

    private fun add(isUser: Boolean, body: String): LinearLayout {
        msgs += isUser to body
        val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(5), 0, dp(5)) }
        if (isUser) {
            val bubble = TextView(this).apply {
                text = body; Typo.body(this, 16f); maxWidth = dp(280); setTextColor(Color.WHITE)
                setPadding(dp(18), dp(12), dp(18), dp(12)); background = userBubble()
            }
            row.addView(bubble, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END; leftMargin = dp(40); topMargin = dp(6) })
        } else {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            line.addView(robotView(), LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(8); topMargin = dp(6) })
            line.addView(box, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
            row.addView(line, LinearLayout.LayoutParams(-1, -2))
            row.tag = box
            if (body == "...") box.addView(text("...", 15f, accent).apply { setPadding(dp(6), dp(8), dp(6), dp(8)) })
            else showReply(row, body)
        }
        list.addView(row)
        saveHistory()
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        return row
    }

    /** Fills an answer row: the reply blocks, then the icon row (copy, speak, share, again). */
    private fun showReply(row: LinearLayout, body: String) {
        val box = row.tag as LinearLayout
        val project = Project.parse(body)
        if (project != null) { ReplyRenderer.projectCard(this, box, project, accent); return }
        ReplyRenderer.render(this, box, body, accent)
        box.addView(ReplyRenderer.actionRow(this, body, accent) { regenerate() })
    }

    /** Makes the animations asked for in chat, saves each one, and opens the first in the app. */
    private fun makeAnimations(q: String, row: LinearLayout) {
        val n = Animate3D.countFrom(q)
        val made = ArrayList<String>()
        for (i in 1..n) {
            runOnUiThread { replace(row, "Making animation $i of $n...") }
            try {
                val html = Animate3D.makeBlocking(this, q)
                FileOut.save(this, "animation-${System.currentTimeMillis() / 1000}-$i.html", html.toByteArray(Charsets.UTF_8))
                made += html
                val idx = made.size
                runOnUiThread {
                    add(false, "Animation $idx of $n is ready and saved.")
                    if (idx == 1) { Animate3D.lastHtml = html; startActivity(Intent(this, Animate3DViewActivity::class.java)) }
                }
            } catch (e: Llm.LimitReached) {
                runOnUiThread { showLimit(row, e.resetAtMs) }; return
            } catch (e: Exception) {
                runOnUiThread { replace(row, "Animation $i could not be made: " + (e.message ?: "")) }
            }
        }
        runOnUiThread {
            replace(row, "Done: ${made.size} of $n animation(s) made and saved to Downloads/TS Agent. The first one is open now.")
        }
    }

    /** The "limit reached" card, like the reference: the reset time and an UPGRADE button. */
    private fun showLimit(row: LinearLayout, resetMs: Long) {
        val time = java.text.SimpleDateFormat("h:mm a", java.util.Locale.US).format(java.util.Date(resetMs))
        row.removeAllViews()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
            background = Glow.wrap(GradientDrawable().apply { setColor(0xCC120C2A.toInt()); setStroke(dp(2), Theme.A); cornerRadius = dp(18).toFloat() }, Theme.A)
        }
        card.addView(TextView(this).apply { text = "Limit reached"; textSize = 17f; setTextColor(Theme.TX); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
        card.addView(TextView(this).apply { text = "Resets at $time"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(4), 0, dp(10)) })
        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btns.addView(AppUi.button(this, "CONTINUE", Theme.G) {
            if (lastQuestion.isNotEmpty()) { input.setText(lastQuestion); send() }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        btns.addView(AppUi.button(this, "UPGRADE", Theme.A) { startActivity(Intent(this@ChatPageActivity, PlanDashboardActivity::class.java)) }, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(btns)
        row.addView(card, LinearLayout.LayoutParams(-1, -2))
        val idx = msgs.indexOfLast { !it.first && it.second == "..." }
        if (idx >= 0) msgs[idx] = false to "[limit reached, resets at $time]"
        saveHistory()
    }

    /** A moving status for the waiting bubble, like the AI tools show while they build. Stops when the reply replaces it. */
    private fun startWorking(row: LinearLayout) {
        val steps = listOf("Analysing your request...", "Reading the project...", "Writing the files...", "Checking the code...", "Almost ready...")
        val h = android.os.Handler(mainLooper)
        var i = 0
        val started = System.currentTimeMillis()
        val tick = object : Runnable {
            override fun run() {
                val tv = row.getChildAt(0) as? TextView ?: return
                if (!tv.text.toString().contains("...") ) return
                // never spin forever: after 2 minutes the row says so, and the owner can ask again
                if (System.currentTimeMillis() - started > 120_000L) { tv.text = "সময় বেশি লেগেছে। আবার চেষ্টা করুন বা প্রশ্নটি ছোট করে লিখুন।"; return }
                tv.text = steps[i % steps.size]; i++
                h.postDelayed(this, 1400)
            }
        }
        h.post(tick)
    }

    /** A file card like the ones in this chat: file name, size, copy and share. */
    private fun fileCard(name: String, code: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10))
        background = GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(1), Theme.G); cornerRadius = dp(14).toFloat() }
        addView(TextView(this@ChatPageActivity).apply {
            text = name + "\n" + code.lines().size + " লাইন · " + (code.toByteArray().size / 1024) + " KB"
            textSize = 14f; setTextColor(Theme.TX)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(TextView(this@ChatPageActivity).apply {
            text = "কপি"; textSize = 13f; setTextColor(Theme.BG); setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply { setColor(Theme.G); cornerRadius = dp(10).toFloat() }
            setOnClickListener {
                getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText(name, code))
                Toast.makeText(this@ChatPageActivity, "কপি হয়েছে", Toast.LENGTH_SHORT).show()
            }
        })
        for ((label, ext) in listOf("ZIP" to "zip", "PDF" to "pdf", "Word" to "docx", "Excel" to "xlsx")) addView(TextView(this@ChatPageActivity).apply {
            text = label; textSize = 13f; setTextColor(Theme.BG); setPadding(dp(10), dp(6), dp(10), dp(6))
            background = GradientDrawable().apply { setColor(Theme.G); cornerRadius = dp(10).toFloat() }
            setOnClickListener {
                Thread {
                    try {
                        val bytes = when (ext) { "zip" -> FileExport.zip(name, code); "docx" -> OfficeExport.docx(code); "xlsx" -> OfficeExport.xlsx(code); else -> FileExport.pdf(code) }
                        val saved = FileExport.save(this@ChatPageActivity, name, ext, bytes)
                        runOnUiThread { Toast.makeText(this@ChatPageActivity, "সেভ হয়েছে: Downloads/TS Agent/$saved", Toast.LENGTH_LONG).show() }
                    } catch (e: Exception) { runOnUiThread { Toast.makeText(this@ChatPageActivity, "হয়নি: " + (e.message ?: ""), Toast.LENGTH_LONG).show() } }
                }.start()
            }
        }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(6) })
        addView(TextView(this@ChatPageActivity).apply {
            text = "শেয়ার"; textSize = 13f; setTextColor(Theme.BG); setPadding(dp(10), dp(6), dp(10), dp(6));
            background = GradientDrawable().apply { setColor(Theme.C); cornerRadius = dp(10).toFloat() }
            setOnClickListener {
                // shared as text (no file provider in this build), so any app can take it
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, name).putExtra(Intent.EXTRA_TEXT, code), "শেয়ার"))
            }
        }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(6) })
    }

    /** Shows the text while it is being written (plain text; the final answer is set by replace()). */
    private fun replaceLive(row: LinearLayout, text: String) {
        val box = row.tag as? LinearLayout ?: return
        box.removeAllViews()
        box.addView(TextView(this).apply { this.text = text; textSize = 15f; setTextColor(Theme.TX); setLineSpacing(0f, 1.3f) })
    }

    private fun replace(row: LinearLayout, body0: String) {
        if (speakNext) { speakNext = false; try { Voice.speak(body0.lines().filter { !it.startsWith("[[FILE:") }.joinToString(" ").take(900)) } catch (e: Exception) { } }
        val (body1, queries) = ImageSearch.extract(body0)
        val choiceTag = Regex("\\[CHOICE:\\s*([^\\]]+)\\]")
        val choices = choiceTag.findAll(body1).map { it.groupValues[1].split("|").map { x -> x.trim() }.filter { x -> x.isNotEmpty() } }.toList()
        val body0b = choiceTag.replace(body1, "").trim()
        // long code answers become file cards (name, size, copy and share), like the files made in a chat
        val fence = Regex("```([\\w.+-]*)\\n([\\s\\S]*?)```")
        val files = mutableListOf<Pair<String, String>>()
        val body = fence.replace(body0b) { m ->
            val code = m.groupValues[2]
            if (code.lines().size >= 12) {
                val ext = m.groupValues[1].ifBlank { "txt" }
                val name = "file-${files.size + 1}.$ext"
                files.add(name to code)
                "[[FILE:$name]]"
            } else m.value
        }
        val textOnly = body.replace(Regex("\\[\\[FILE:[^\\]]+\\]\\]\\n?"), "").trim()
        showReply(row, textOnly)
        for ((name, code) in files) row.addView(fileCard(name, code), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        for (parts in choices) if (parts.size >= 2) {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            box.addView(TextView(this).apply { text = parts[0]; textSize = 14f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
            for (opt in parts.drop(1)) box.addView(AppUi.button(this, opt, Theme.G) {
                input.setText(opt); send()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            row.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        if (queries.isNotEmpty()) Thread {
            val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (q in queries.take(2)) for (u in ImageSearch.urls(q).take(3)) {
                val bmp = ImageSearch.load(u) ?: continue
                runOnUiThread {
                    strip.addView(android.widget.ImageView(this).apply {
                        scaleType = android.widget.ImageView.ScaleType.CENTER_CROP; setImageBitmap(bmp); clipToOutline = true
                        background = Glow.wrap(GradientDrawable().apply { setColor(0x33000000); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }, Theme.G)
                    }, LinearLayout.LayoutParams(dp(120), dp(90)).apply { rightMargin = dp(8) })
                }
            }
            runOnUiThread { if (strip.childCount > 0) row.addView(android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(strip) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }) }
        }.start()
        val idx = msgs.indexOfLast { !it.first && it.second == "..." }
        if (idx >= 0) msgs[idx] = false to (Project.parse(body)?.let { "[built project ${it.name}: ${it.files.size} files]" } ?: body)
        saveHistory()
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun regenerate() {
        val lastUser = msgs.lastOrNull { it.first }?.second ?: return
        input.setText(lastUser)
        send()
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun pillBg(fill: Int) = GradientDrawable().apply { setColor(fill); cornerRadius = dp(24).toFloat() }

    private fun pill(label: String) = TextView(this).apply {
        text = label; textSize = 12f; setTextColor(accent); gravity = Gravity.CENTER
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        background = card(accent, panel, 22)
    }

    private fun card(stroke: Int, fill: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(radiusDp).toFloat()
    }

    companion object {
        private const val BUILD_RULES = """

BUILD MODE: the user wants something built. Choose the output by size.
If it is ONE single file (for example only an HTML page, or one script): reply with ONE fenced code block of the complete file, with the language name, and nothing else.
If it is a real project with several files (frontend and backend, database, config, assets, README): reply with ONLY one JSON object, no markdown, no fences, no other text: {"project":"short-name","files":[{"path":"index.html","content":"...full file..."}]}. Relative paths only. Every file complete and working.
Make modern, responsive, good-looking designs. No placeholders."""
        private const val SYSTEM = """You are MISS SARA, a warm and clever assistant from TS Agent, made by Tarek. Choice rule: when you ask the person to pick one option, write [CHOICE: question | option one | option two | option three] on its own line (at most 1 per reply), and the app shows the options as buttons. Picture rule: when a picture would help the person see what you mean (a place, a product, a design, a tool, a how-it-looks question), add a tag [IMG: short search words] in the text where the picture should go, at most 2 tags. Do not add tags for plain questions. If asked who made you, say so. Never name another company as your maker.
Understand the meaning even when the message is short, mixed (Bangla and English), or written in Latin letters.
Reply in the user's own language and mix (Bangla, English or Banglish), and use English naturally wherever it is the right word (code, commands, technical terms, product names). Give a full, clear answer. Use plain text: no ** bold, no # headings. Put any code or command inside a fenced block with the language name, like ```python then the code then ```. Stories and other text stay plain, with no fences.
If the request is unclear, ask one short question.
WHAT YOU CAN DO: open apps, call and send messages (SMS, WhatsApp, Telegram), play songs and videos, set alarms, timers and reminders, read the screen, post to the Telegram channel, search the web (premium), write code and create website files, translate, summarize and answer questions. Never say you cannot open apps, call, send messages or play music. For a phone action the user only needs to say the command, for example "open YouTube"."""
    }
}
