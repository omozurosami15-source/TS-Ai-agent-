package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Productivity: a daily planner with dates and priority, a notes manager, and voice notes (recorded on this phone). */
class ProductivityActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private var tab = "planner"
    private var recorder: MediaRecorder? = null
    private var recording: File? = null
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun prefs() = getSharedPreferences("cfg", Context.MODE_PRIVATE)
    private fun arr(key: String) = try { JSONArray(prefs().getString(key, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(key: String, a: JSONArray) = prefs().edit().putString(key, a.toString()).apply()
    private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    override fun onDestroy() { try { recorder?.release() } catch (e: Exception) { }; super.onDestroy() }

    private fun draw() {
        col.removeAllViews()
        col.addView(text("PRODUCTIVITY", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in listOf("planner" to "PLANNER", "notes" to "NOTES", "voice" to "VOICE NOTES")) {
            row.addView(text(label, 11f, if (tab == k) Color.BLACK else green, true).apply {
                gravity = Gravity.CENTER; setPadding(dp(4), dp(10), dp(4), dp(10)); background = box(green, if (tab == k) green else Theme.PANEL)
                setOnClickListener { tab = k; draw() }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(10), dp(2), 0) })
        }
        col.addView(row)
        when (tab) { "planner" -> planner(); "notes" -> notes(); "voice" -> voice() }
    }

    // ---- planner: tasks with a date, priority (1 high, 2 normal, 3 low) and done ----
    private fun planner() {
        col.addView(label("NEW TASK"))
        val title = field("task", ""); val date = field("date, yyyy-mm-dd (empty = today)", ""); val prio = field("priority: 1 high, 2 normal, 3 low", "2")
        col.addView(title); col.addView(date); col.addView(prio)
        col.addView(button("ADD TASK", green) {
            if (title.text.toString().isBlank()) { toast("Write the task"); return@button }
            val d = date.text.toString().trim().ifBlank { today() }
            val a = arr("planner"); a.put(JSONObject().put("title", title.text.toString().trim()).put("date", d)
                .put("prio", prio.text.toString().toIntOrNull()?.coerceIn(1, 3) ?: 2).put("done", false))
            save("planner", a); draw()
        })
        val all = (0 until arr("planner").length()).map { arr("planner").getJSONObject(it) }
        val week = (0 until 7).map { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() + it * 86_400_000L)) }
        col.addView(label("TODAY AND NEXT 7 DAYS (tap a task to mark it done)"))
        val shown = all.filter { it.optString("date") in week && !it.optBoolean("done") }.sortedWith(compareBy({ it.optString("date") }, { it.optInt("prio") }))
        if (shown.isEmpty()) col.addView(text("Nothing planned for the next 7 days.", 12f, 0xFF6F8577.toInt()))
        for (t in shown) col.addView(card("[${t.optInt("prio")}] ${t.optString("date")}  ${t.optString("title")}") { mark("planner", t) })
        col.addView(label("DONE (tap to reopen)"))
        for (t in all.filter { it.optBoolean("done") }.takeLast(10)) col.addView(card("✓ ${t.optString("title")}  (${t.optString("date")})") { mark("planner", t) })
        col.addView(text("Weekly summary: ${all.count { it.optBoolean("done") && it.optString("date") in week }} done, ${all.count { !it.optBoolean("done") && it.optString("date") in week }} still open this week.", 12f, cyan).apply { setPadding(0, dp(12), 0, 0) })
    }

    private fun mark(key: String, target: JSONObject) {
        val a = arr(key)
        for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.toString() == target.toString()) o.put("done", !o.optBoolean("done")) }
        save(key, a); draw()
    }

    // ---- notes: title and text, edit, delete ----
    private fun notes() {
        col.addView(label("NEW NOTE"))
        val t = field("title", ""); val body = field("note", "")
        col.addView(t); col.addView(body)
        col.addView(button("SAVE NOTE", green) {
            if (body.text.toString().isBlank()) { toast("Write the note"); return@button }
            val a = arr("notes_v2"); a.put(JSONObject().put("title", t.text.toString().trim().ifBlank { "Note" }).put("body", body.text.toString().trim()).put("at", System.currentTimeMillis()))
            save("notes_v2", a); draw()
        })
        col.addView(label("SEARCH"))
        val q = field("search your notes", "")
        col.addView(q)
        col.addView(button("SHOW", cyan) { draw(); showNotes(q.text.toString().trim()) })
        showNotes("")
    }

    private fun showNotes(query: String) {
        val a = arr("notes_v2")
        val items = (0 until a.length()).map { a.getJSONObject(it) }.reversed().filter { query.isBlank() || it.optString("body").contains(query, true) || it.optString("title").contains(query, true) }
        if (items.isEmpty()) col.addView(text("No notes.", 12f, 0xFF6F8577.toInt()))
        for (n in items.take(40)) col.addView(card("${n.optString("title")}\n${n.optString("body").take(200)}") { editNote(n) })
    }

    private fun editNote(n: JSONObject) {
        val box = EditText(this).apply { setText(n.optString("body")); setTextColor(Color.WHITE) }
        android.app.AlertDialog.Builder(this).setTitle(n.optString("title")).setView(box)
            .setPositiveButton("SAVE") { _, _ ->
                val a = arr("notes_v2")
                for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.optLong("at") == n.optLong("at")) o.put("body", box.text.toString().trim()) }
                save("notes_v2", a); draw()
            }
            .setNeutralButton("DELETE") { _, _ ->
                val a = arr("notes_v2"); val keep = JSONArray()
                for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.optLong("at") != n.optLong("at")) keep.put(o) }
                save("notes_v2", keep); draw()
            }
            .setNegativeButton("CLOSE", null).show()
    }

    // ---- voice notes: record on this phone, play back, delete ----
    private fun voice() {
        val dir = File(filesDir, "voice").apply { mkdirs() }
        col.addView(button(if (recorder == null) "RECORD A VOICE NOTE" else "STOP AND SAVE", if (recorder == null) green else 0xFFFF3B5C.toInt()) {
            if (recorder == null) startRecording(dir) else stopRecording()
        })
        col.addView(text(if (recorder != null) "Recording... tap to stop." else "Voice notes are kept on this phone only.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(6), 0, 0) })
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) col.addView(text("No voice notes yet.", 12f, 0xFF6F8577.toInt()))
        for (f in files) col.addView(card(SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date(f.lastModified())) + "  (tap to play, long tap to delete)") {
            try { MediaPlayer().apply { setDataSource(f.absolutePath); prepare(); start(); setOnCompletionListener { release() } } }
            catch (e: Exception) { toast("Could not play this note") }
        }.also { it.setOnLongClickListener { f.delete(); draw(); true } })
    }

    private fun startRecording(dir: File) {
        try {
            val f = File(dir, "note-" + System.currentTimeMillis() + ".m4a")
            @Suppress("DEPRECATION")
            val r = MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(f.absolutePath)
            r.prepare(); r.start()
            recorder = r; recording = f
            draw()
        } catch (e: Exception) { toast("Microphone is not available. Allow it in settings."); recorder = null }
    }

    private fun stopRecording() {
        try { recorder?.stop() } catch (e: Exception) { recording?.delete(); toast("Recording was too short") }
        try { recorder?.release() } catch (e: Exception) { }
        recorder = null; recording = null
        draw()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String, onTap: () -> Unit) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
    }
}
