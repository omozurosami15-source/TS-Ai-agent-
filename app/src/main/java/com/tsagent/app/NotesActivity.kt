package com.tsagent.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Notes app: a list of notes with search, a full editor (title and text), copy, share and delete.
 * Notes are stored on this phone. They are the same notes as the Productivity page.
 */
class NotesActivity : Activity() {
    private lateinit var col: LinearLayout
    private var openAt: Long = -1L
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun prefs() = Profiles.prefs(this)
    private fun all(): JSONArray = try { JSONArray(prefs().getString("notes_v2", "[]")) } catch (e: Exception) { JSONArray() }
    private fun saveAll(a: JSONArray) = prefs().edit().putString("notes_v2", a.toString()).apply()
    private fun notes(): List<JSONObject> { val a = all(); return (0 until a.length()).map { a.getJSONObject(it) }.sortedByDescending { it.optLong("at") } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Notes")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        showList("")
    }

    private fun showList(query: String) {
        openAt = -1L
        col.removeAllViews()
        col.addView(AppUi.header(this, "NOTES", "${all().length()} notes on this phone", { finish() }))
        val search = EditText(this).apply {
            hint = "search notes"; setText(query); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f
            setPadding(dp(14), dp(10), dp(14), dp(10)); background = AppUi.card(this@NotesActivity, radius = 22)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { showListKeep(s?.toString().orEmpty()) }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        col.addView(search, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        col.addView(AppUi.button(this, "+  NEW NOTE", Theme.G) { showEditor(null) }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        val q = query.trim().lowercase()
        val items = notes().filter { q.isEmpty() || it.optString("title").lowercase().contains(q) || it.optString("body").lowercase().contains(q) }
        if (items.isEmpty()) col.addView(TextView(this).apply { text = if (q.isEmpty()) "No notes yet. Tap NEW NOTE." else "No note matches \"$q\"."; setTextColor(Theme.DIM); textSize = 13f })
        for (n in items) {
            val date = SimpleDateFormat("dd MMM, HH:mm", Locale.US).format(Date(n.optLong("at")))
            col.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@NotesActivity)
                addView(android.widget.ImageView(this@NotesActivity).apply {
                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                    val bmp = try { assets.open("icons/notes.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
                    if (bmp != null) setImageBitmap(bmp)
                }, LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(12) })
                val textCol = LinearLayout(this@NotesActivity).apply { orientation = LinearLayout.VERTICAL }
                addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
                setOnClickListener { showEditor(n) }
                textCol.addView(TextView(this@NotesActivity).apply { text = n.optString("title").ifBlank { "Note" }; textSize = 16f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD) })
                textCol.addView(TextView(this@NotesActivity).apply { text = n.optString("body").take(140); textSize = 13f; setTextColor(Theme.TX); setPadding(0, dp(4), 0, dp(4)) })
                textCol.addView(TextView(this@NotesActivity).apply { text = date; textSize = 11f; setTextColor(Theme.DIM) })
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
    }

    /** Refresh the list while typing in the search box, without losing the search text. */
    private fun showListKeep(q: String) {
        val keep = q
        showList(keep)
        (col.getChildAt(1) as? EditText)?.let { it.setText(keep); it.setSelection(keep.length) }
    }

    private fun showEditor(existing: JSONObject?) {
        openAt = existing?.optLong("at") ?: -1L
        col.removeAllViews()
        col.addView(AppUi.titleBar(this, if (existing == null) "NEW NOTE" else "EDIT NOTE", "Changes are saved when you tap SAVE."))
        val title = EditText(this).apply { hint = "title"; setText(existing?.optString("title").orEmpty()); setTextColor(Theme.G); setHintTextColor(Theme.DIM); textSize = 18f; setTypeface(typeface, Typeface.BOLD); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@NotesActivity, radius = 16) }
        val body = EditText(this).apply { hint = "write your note"; setText(existing?.optString("body").orEmpty()); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f; minLines = 10; gravity = Gravity.TOP; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@NotesActivity, radius = 16) }
        col.addView(title, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        col.addView(body, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        col.addView(AppUi.button(this, "SAVE", Theme.G) {
            val t = title.text.toString().trim(); val b = body.text.toString().trim()
            if (t.isEmpty() && b.isEmpty()) { Toast.makeText(this, "Write something first", Toast.LENGTH_SHORT).show(); return@button }
            saveNote(existing, t.ifBlank { "Note" }, b)
            showList("")
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(AppUi.button(this, "COPY", Theme.C) {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("note", body.text.toString()))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        row.addView(AppUi.button(this, "DELETE", Theme.RED) {
            if (existing != null) deleteNote(existing.optLong("at"))
            showList("")
        }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(row)
        col.addView(TextView(this).apply { text = "‹ Back to notes"; textSize = 13f; setTextColor(Theme.C); setPadding(0, dp(14), 0, 0); setOnClickListener { showList("") } })
    }

    private fun saveNote(existing: JSONObject?, title: String, body: String) {
        val a = all()
        if (existing != null) {
            for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.optLong("at") == existing.optLong("at")) { o.put("title", title).put("body", body).put("at", System.currentTimeMillis()) } }
        } else a.put(JSONObject().put("title", title).put("body", body).put("at", System.currentTimeMillis()))
        saveAll(a)
    }

    private fun deleteNote(at: Long) {
        val a = all(); val keep = JSONArray()
        for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.optLong("at") != at) keep.put(o) }
        saveAll(keep)
    }
}
