package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * AI Builder, in the same layout as the reference: a prompt-first home ("Start with one prompt"),
 * a left drawer (New Task, Published Apps, Recent Tasks), and a project chat with agent steps,
 * a Thinking line, and a settings sheet (model, plan mode, upload, database, zip).
 * Files are written in the app's project folder; upload to cPanel asks for approval first.
 */
class BuilderActivity : Activity() {
    private val ink = 0xFF1A1A1A.toInt()
    private val soft = 0xFF6B7280.toInt()
    private val blue = 0xFF2563EB.toInt()
    private val paleBlue = 0xFFDCEAFB.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private lateinit var root: FrameLayout
    private lateinit var home: ScrollView
    private lateinit var project: LinearLayout
    private lateinit var drawer: LinearLayout
    private lateinit var prompt: EditText
    private lateinit var chat: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var msg: EditText
    private lateinit var title: TextView
    private lateinit var modelChip: TextView
    private lateinit var recent: LinearLayout
    private lateinit var drawerRecent: LinearLayout
    private lateinit var chipRow: LinearLayout
    private var current: String? = null
    private var mode = "Website"
    private var thinking: LinearLayout? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val prefs by lazy { getSharedPreferences("cfg", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Entitlements.can(this, PlanRights.Feature.BUILDER)) { finish(); return }
        root = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF9CC9F2.toInt(), 0xFFF7FAFD.toInt()))
        }
        home = buildHome()
        project = buildProject()
        root.addView(home, FrameLayout.LayoutParams(-1, -1))
        root.addView(project, FrameLayout.LayoutParams(-1, -1))
        project.visibility = View.GONE
        drawer = buildDrawer()
        root.addView(drawer, FrameLayout.LayoutParams((resources.displayMetrics.widthPixels * 0.8f).toInt(), -1, Gravity.START))
        drawer.visibility = View.GONE
        setContentView(root)
        intent.getStringExtra("project")?.let { openProject(it) }
        refreshLists()
    }

    // ---------- home ----------

    private fun buildHome(): ScrollView {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(28)) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(circle("≡", white, ink) { toggleDrawer(true) }, LinearLayout.LayoutParams(dp(44), dp(44)))
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        top.addView(text(Entitlements.label(this), 13f, ink).apply { background = pill(white, 0xFFE5E7EB.toInt()); setPadding(dp(14), dp(8), dp(14), dp(8)) })
        col.addView(top)

        col.addView(text("Start with one prompt. You can change everything later.", 24f, ink, true).apply {
            gravity = Gravity.CENTER; setPadding(dp(6), dp(44), dp(6), dp(22))
        })

        chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        col.addView(chipRow)
        drawChips()

        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = pill(white, 0xFFE5E7EB.toInt()); setPadding(dp(16), dp(14), dp(16), dp(12)) }
        prompt = EditText(this).apply {
            hint = "Describe your idea, we will bring it to life..."; setHintTextColor(soft); setTextColor(ink)
            textSize = 16f; minLines = 4; gravity = Gravity.TOP or Gravity.START; background = null
        }
        box.addView(prompt)
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(10), 0, 0) }
        bar.addView(circle("+", white, soft) { Toast.makeText(this, "Describe the project in words, or add files from Downloads later.", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(dp(40), dp(40)))
        bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        bar.addView(circle("🎙", white, soft) { speak() }, LinearLayout.LayoutParams(dp(40), dp(40)))
        bar.addView(circle("↑", 0xFFE5E7EB.toInt(), white) { startFromPrompt() }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { leftMargin = dp(8) })
        box.addView(bar)
        col.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })

        col.addView(text("Continue working", 16f, ink, true).apply { setPadding(dp(4), dp(28), 0, dp(8)) })
        recent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(recent)
        return ScrollView(this).apply { addView(col) }
    }

    private fun drawChips() {
        chipRow.removeAllViews()
        for (m in listOf("Website", "Mobile app", "Other")) {
            val on = m == mode
            chipRow.addView(text(m, 13f, if (on) white else ink).apply {
                background = pill(if (on) ink else white, 0xFFE5E7EB.toInt()); setPadding(dp(14), dp(8), dp(14), dp(8))
                setOnClickListener { mode = m; drawChips() }
            }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(4), 0, dp(4), 0) })
        }
    }

    private fun startFromPrompt() {
        val what = prompt.text.toString().trim()
        if (what.isEmpty()) { Toast.makeText(this, "Describe the idea first", Toast.LENGTH_SHORT).show(); return }
        val name = uniqueName(what)
        prompt.setText("")
        openProject(name)
        startBuild("Build a ${mode.lowercase()}: $what", name)
    }

    private fun speak() {
        try {
            startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM), 77)
        } catch (e: Exception) { Toast.makeText(this, "Speech input is not available", Toast.LENGTH_SHORT).show() }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 77 && res == RESULT_OK) data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { if (::prompt.isInitialized) prompt.setText(it) }
    }

    // ---------- project ----------

    private fun buildProject(): LinearLayout {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFFF7FAFD.toInt()); setPadding(dp(14), dp(10), dp(14), dp(14)) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(circle("‹", white, ink) { showHome() }, LinearLayout.LayoutParams(dp(40), dp(40)))
        title = text("", 16f, ink, true).apply { setPadding(dp(10), 0, dp(6), 0); maxLines = 1 }
        top.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("UPLOAD", 12f, white, true).apply { background = pill(ink, ink); setPadding(dp(12), dp(7), dp(12), dp(7)); setOnClickListener { deployNow() } })
        top.addView(circle("⋯", white, ink) { settingsSheet() }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { leftMargin = dp(6) })
        col.addView(top)

        chatScroll = ScrollView(this)
        chat = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(12)) }
        chatScroll.addView(chat)
        col.addView(chatScroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = pill(white, 0xFFE5E7EB.toInt()); setPadding(dp(14), dp(10), dp(10), dp(8)) }
        msg = EditText(this).apply { hint = "Ask for changes..."; setHintTextColor(soft); setTextColor(ink); textSize = 15f; background = null; maxLines = 4 }
        box.addView(msg)
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(6), 0, 0) }
        modelChip = text(modelName(), 12f, soft).apply { background = pill(0xFFF3F4F6.toInt(), 0xFFE5E7EB.toInt()); setPadding(dp(10), dp(6), dp(10), dp(6)); setOnClickListener { pickModel() } }
        bar.addView(modelChip)
        bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        bar.addView(circle("🎙", white, soft) { speak() }, LinearLayout.LayoutParams(dp(38), dp(38)))
        bar.addView(circle("↑", ink, white) { sendChange() }, LinearLayout.LayoutParams(dp(38), dp(38)).apply { leftMargin = dp(6) })
        box.addView(bar)
        col.addView(box)
        return col
    }

    private fun openProject(name: String) {
        current = name
        title.text = name
        chat.removeAllViews()
        val dir = projectDir(name)
        val files = dir.walkTopDown().filter { it.isFile }.map { it.relativeTo(dir).path }.toList()
        if (files.isNotEmpty()) addStep("Project files (" + files.size + ")", files.joinToString("\n") { "• $it" })
        else addSystem("Describe what to build. The files are saved on this phone.")
        showProject()
    }

    private fun sendChange() {
        val what = msg.text.toString().trim()
        if (what.isEmpty()) return
        msg.setText("")
        val name = current ?: uniqueName(what).also { current = it; title.text = it }
        startBuild(what, name)
    }

    /** One build: the user bubble, a Thinking line, the AI reply, then the files as an agent step. */
    private fun startBuild(what: String, name: String) {
        addUser(what)
        prefs.edit().putString("builder_last", name).apply()
        val wait = addThinking("Thinking...")
        Thread {
            var plan = ""
            if (prefs.getBoolean("builder_plan", false)) {
                plan = try { withBuilderModel { Llm.complete(this, PLAN_SYSTEM, what, 800, false) } } catch (e: Exception) { "" }
            }
            val reply = try {
                withBuilderModel { Llm.complete(this, SYSTEM + OwnerInfo.block(this), what + (if (plan.isBlank()) "" else "\n\nPlan:\n$plan"), 6000, false) }
            } catch (e: Exception) { "ERROR: " + (e.message ?: "") }
            runOnUiThread {
                removeThinking(wait)
                if (plan.isNotBlank()) addStep("Plan", Md.plain(plan.trim()))
                if (reply.startsWith("ERROR")) { addSystem("Build failed. " + reply.removePrefix("ERROR: ")); return@runOnUiThread }
                val written = writeFiles(name, reply)
                if (written.isEmpty()) addSystem("The AI reply had no files. Try again with more detail.")
                else addStep("Created " + written.size + " file" + (if (written.size == 1) "" else "s"), written.joinToString("\n") { "• $it" })
                refreshLists()
            }
        }.start()
    }

    // ---------- drawer ----------

    private fun buildDrawer(): LinearLayout {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFFF7FAFD.toInt()); setPadding(dp(18), dp(18), dp(18), dp(18)) }
        col.addView(text("TS Agent", 22f, ink, true))
        col.addView(text("New Task", 16f, blue, true).apply { setPadding(0, dp(22), 0, dp(10)); setOnClickListener { showHome(); toggleDrawer(false) } })
        col.addView(text("Published Apps", 16f, ink, true).apply { setPadding(0, dp(8), 0, dp(10)) })
        val sites = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (s in try { CpanelClient.sites(this) } catch (e: Exception) { emptyList() }) {
            sites.addView(text(s.name, 14f, soft).apply { setPadding(0, dp(4), 0, dp(4)) })
        }
        if (sites.childCount == 0) sites.addView(text("No cPanel site set in Settings yet.", 13f, soft))
        col.addView(sites)
        col.addView(text("Recent Tasks", 16f, ink, true).apply { setPadding(0, dp(22), 0, dp(8)) })
        drawerRecent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(drawerRecent)
        col.addView(View(this), LinearLayout.LayoutParams(-1, 0, 1f))
        col.addView(text(Entitlements.label(this), 13f, soft).apply { background = pill(white, 0xFFE5E7EB.toInt()); setPadding(dp(12), dp(10), dp(12), dp(10)) })
        return col
    }

    private fun toggleDrawer(open: Boolean) {
        refreshLists()
        drawer.visibility = if (open) View.VISIBLE else View.GONE
    }

    // ---------- lists ----------

    private fun refreshLists() {
        val items = projectNames()
        if (::recent.isInitialized) {
            recent.removeAllViews()
            if (items.isEmpty()) recent.addView(text("Your projects will appear here after the first build.", 13f, soft).apply { setPadding(dp(4), 0, dp(4), 0) })
            for (n in items) recent.addView(projectRow(n))
        }
        if (::drawerRecent.isInitialized) {
            drawerRecent.removeAllViews()
            for (n in items) drawerRecent.addView(text(n, 14f, ink).apply { setPadding(0, dp(6), 0, dp(6)); setOnClickListener { openProject(n); toggleDrawer(false) } })
        }
    }

    private fun projectRow(n: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        background = pill(white, 0xFFE5E7EB.toInt()); setPadding(dp(14), dp(12), dp(14), dp(12))
        setOnClickListener { openProject(n) }
        addView(LinearLayout(this@BuilderActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(text(n, 15f, ink, true))
            addView(text("Updated " + ago(projectDir(n).lastModified()), 12f, soft))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(text("›", 22f, soft))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
    }

    private fun ago(t: Long): String {
        val m = (System.currentTimeMillis() - t) / 60000
        return when { m < 1 -> "just now"; m < 60 -> "$m min ago"; m < 1440 -> "${m / 60} h ago"; else -> "${m / 1440} d ago" }
    }

    private fun projectNames(): List<String> =
        (File(filesDir, "projects").listFiles() ?: emptyArray()).filter { it.isDirectory }.sortedByDescending { it.lastModified() }.map { it.name }

    private fun showHome() { project.visibility = View.GONE; home.visibility = View.VISIBLE; refreshLists() }
    private fun showProject() { home.visibility = View.GONE; project.visibility = View.VISIBLE }

    // ---------- chat bubbles ----------

    private fun addUser(s: String) {
        val row = LinearLayout(this).apply { gravity = Gravity.END; setPadding(0, dp(4), 0, dp(4)) }
        row.addView(text(s, 15f, ink).apply { background = pill(paleBlue, paleBlue); setPadding(dp(14), dp(10), dp(14), dp(10)); maxWidth = dp(280) })
        chat.addView(row); scrollDown()
    }

    private fun addSystem(s: String) {
        chat.addView(text(s, 14f, soft).apply { setPadding(dp(6), dp(8), dp(6), dp(8)) }); scrollDown()
    }

    private fun addStep(head: String, body: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = pill(white, 0xFFE5E7EB.toInt()); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        card.addView(text("✔ " + head, 14f, ink, true))
        card.addView(text(body, 13f, soft).apply { typeface = android.graphics.Typeface.MONOSPACE; setPadding(0, dp(6), 0, 0) })
        chat.addView(card, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(6), 0, dp(6)) })
        scrollDown()
    }

    private fun addThinking(s: String): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(6), dp(8), dp(6), dp(8)) }
        row.addView(text(s, 14f, blue, true))
        chat.addView(row); scrollDown()
        return row
    }

    private fun removeThinking(v: LinearLayout) { chat.removeView(v) }
    private fun scrollDown() { chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) } }

    // ---------- settings sheet ----------

    private fun settingsSheet() {
        val items = arrayOf(
            "Model: " + modelName(),
            "Plan mode: " + (if (prefs.getBoolean("builder_plan", false)) "ON" else "OFF") + " (a plan first, then the files)",
            "Upload to cPanel",
            "Create a database",
            "Save ZIP",
            "Preview the website on this phone"
        )
        AlertDialog.Builder(this).setTitle("Settings").setItems(items) { _, i ->
            when (i) {
                0 -> pickModel()
                1 -> prefs.edit().putBoolean("builder_plan", !prefs.getBoolean("builder_plan", false)).apply()
                2 -> deployNow()
                3 -> databaseNow()
                4 -> zipNow()
                5 -> startActivity(Intent(this, PreviewActivity::class.java).putExtra("project", currentName()))
            }
        }.setNegativeButton("CLOSE", null).show()
    }

    private fun modelName(): String = prefs.getString("builder_model", "")?.ifBlank { "Auto" } ?: "Auto"

    private fun pickModel() {
        val box = EditText(this).apply { hint = "Model name, or empty for Auto"; setText(prefs.getString("builder_model", "") ?: "") }
        AlertDialog.Builder(this).setTitle("Builder model").setView(box)
            .setPositiveButton("SAVE") { _, _ ->
                prefs.edit().putString("builder_model", box.text.toString().trim()).apply()
                if (::modelChip.isInitialized) modelChip.text = modelName()
            }
            .setNegativeButton("CANCEL", null).show()
    }

    // ---------- files, zip, cPanel ----------

    private fun currentName(): String = current ?: "project"

    private fun zipNow() {
        val name = currentName()
        val dir = projectDir(name)
        if (dir.walkTopDown().none { it.isFile }) { addSystem("Build the project first."); return }
        val zip = File(File(filesDir, "projects"), "$name.zip")
        ZipOutputStream(zip.outputStream().buffered()).use { z ->
            dir.walkTopDown().filter { it.isFile }.forEach { f ->
                z.putNextEntry(ZipEntry(f.relativeTo(dir).path.replace('\\', '/')))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
        addSystem("Zipped: " + zip.absolutePath)
    }

    private fun deployNow() {
        val name = currentName()
        val dir = projectDir(name)
        if (dir.walkTopDown().none { it.isFile }) { addSystem("Build the project first."); return }
        val site = CpanelClient.sites(this).firstOrNull()
        if (site == null) { addSystem("No cPanel site is set up in Settings yet."); return }
        AlertDialog.Builder(this).setTitle("Upload to cPanel?")
            .setMessage("Upload ${dir.walkTopDown().count { it.isFile }} files to ${site.name} and check the site. Nothing is uploaded until you tap UPLOAD.")
            .setPositiveButton("UPLOAD") { _, _ ->
                val wait = addThinking("Uploading to " + site.name + "...")
                Thread {
                    var round = 0
                    var last: String
                    var result: String
                    try {
                        while (true) {
                            dir.walkTopDown().filter { it.isFile }.forEach { f ->
                                CpanelClient.write(this, site.name, f.relativeTo(dir).path.replace('\\', '/'), f.readText())
                            }
                            val url = "https://" + site.host.trim().removePrefix("https://").removePrefix("http://").trimEnd('/') + "/"
                            val res = siteCheck(url)
                            last = res.second
                            if (res.first || round >= 2) break
                            round++
                            runOnUiThread { removeThinking(wait); addThinking("Site check failed. Fixing (round $round)...") }
                            val fix = withBuilderModel { Llm.complete(this, SYSTEM_FIX, "Site check result: $last\n\nCurrent files:\n" + dumpFiles(dir), 4000, false) }
                            writeFiles(name, fix)
                        }
                        result = "Uploaded to ${site.name}. Site check: " + last.take(200)
                    } catch (e: Exception) { result = "Upload failed: " + (e.message ?: "") }
                    runOnUiThread { removeThinking(wait); addSystem(result) }
                }.start()
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private fun databaseNow() {
        val name = currentName()
        val site = CpanelClient.sites(this).firstOrNull()
        if (site == null) { addSystem("No cPanel site is set up in Settings yet."); return }
        AlertDialog.Builder(this).setTitle("Create a database?")
            .setMessage("Create database ${name.take(8)} on ${site.name}. The password is stored only on this phone.")
            .setPositiveButton("CREATE") { _, _ ->
                Thread {
                    val res = try { CpanelClient.createDb(this, site.name, name.take(8)) } catch (e: Exception) { "Error: " + (e.message ?: "") }
                    runOnUiThread { addSystem("Database: " + res.take(300)) }
                }.start()
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private fun siteCheck(url: String): Pair<Boolean, String> = try {
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 10000; c.instanceFollowRedirects = true
        val code = c.responseCode
        val stream = if (code < 400) c.inputStream else c.errorStream
        val body = stream?.bufferedReader()?.use { it.readText().take(4000) } ?: ""
        val bad = code >= 400 || Regex("(?i)(fatal error|parse error|warning:|notice:|undefined (variable|index|function)|mysql.*error)").containsMatchIn(body)
        Pair(!bad, "HTTP $code" + if (bad) ". Page errors: " + body.take(800) else ". No errors on the page.")
    } catch (e: Exception) {
        Pair(false, "Site did not answer: " + (e.message ?: ""))
    }

    private fun dumpFiles(dir: File): String {
        val sb = StringBuilder()
        dir.walkTopDown().filter { it.isFile }.forEach { f ->
            if (sb.length < 60_000) sb.append("--- ").append(f.relativeTo(dir).path).append('\n').append(f.readText().take(12_000)).append('\n')
        }
        return sb.toString()
    }

    /** Reads the files from the AI reply and writes them inside the project folder. Returns the paths written. */
    private fun writeFiles(name: String, reply: String): List<String> {
        val start = reply.indexOf('{'); val end = reply.lastIndexOf('}')
        if (start < 0 || end <= start) return emptyList()
        val arr = try { JSONObject(reply.substring(start, end + 1)).optJSONArray("files") } catch (e: Exception) { null } ?: return emptyList()
        val root = projectDir(name)
        val out = mutableListOf<String>()
        for (i in 0 until minOf(arr.length(), 40)) {
            val f = arr.optJSONObject(i) ?: continue
            val path = f.optString("path").trim().trimStart('/')
            val content = f.optString("content")
            if (path.isBlank() || path.contains("..") || content.length > 300_000) continue
            val target = File(root, path)
            if (!target.canonicalPath.startsWith(root.canonicalPath)) continue
            target.parentFile?.mkdirs()
            target.writeText(content)
            out += path
        }
        return out
    }

    /** Runs the call with the builder model, then puts the normal model back. */
    private fun <T> withBuilderModel(block: () -> T): T {
        val provider = Llm.provider(this)
        val key = "model_$provider"
        val saved = prefs.getString(key, null)
        val builder = prefs.getString("builder_model", "")?.trim().orEmpty()
        if (builder.isNotEmpty()) prefs.edit().putString(key, builder).apply()
        try { return block() } finally {
            if (builder.isNotEmpty()) {
                if (saved == null) prefs.edit().remove(key).apply() else prefs.edit().putString(key, saved).apply()
            }
        }
    }

    private fun projectDir(name: String) = File(File(filesDir, "projects"), name).apply { mkdirs() }

    private fun safeName(s: String) = s.lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-').ifBlank { "project" }

    private fun uniqueName(what: String): String {
        val base = safeName(what.split(' ').take(4).joinToString(" "))
        var n = base; var i = 2
        while (File(File(filesDir, "projects"), n).exists()) { n = base + "-" + i; i++ }
        return n
    }

    // ---------- small views ----------

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun pill(fill: Int, stroke: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(1), stroke); cornerRadius = dp(22).toFloat() }

    private fun circle(label: String, fill: Int, textColor: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 18f; setTextColor(textColor); gravity = Gravity.CENTER
        background = GradientDrawable().apply { setColor(fill); shape = GradientDrawable.OVAL; setStroke(dp(1), 0xFFE5E7EB.toInt()) }
        setOnClickListener { onTap() }
    }

    companion object {
        private const val SYSTEM = """You are an expert software builder. Create the complete, working project the user describes.
Reply with ONLY one JSON object, no markdown, no code fences, no other text:
{"files":[{"path":"index.html","content":"...full file content..."}]}
Rules: relative paths only (no leading slash, no ..). Put every file the project needs (HTML, CSS, JS, PHP, config, README). Keep each file complete. Use clear, modern, responsive design."""
        private const val SYSTEM_FIX = """You fix a website project that failed its check. Find the cause from the check result and the files, and fix it.
Reply with ONLY one JSON object, no markdown: {"files":[{"path":"...","content":"...full corrected file..."}]}. Include only the files you change."""
        private const val PLAN_SYSTEM = """Write a short plan for the project the user describes: the pages or screens, the files, and the main features. Plain text, a short list, no code."""
    }
}
