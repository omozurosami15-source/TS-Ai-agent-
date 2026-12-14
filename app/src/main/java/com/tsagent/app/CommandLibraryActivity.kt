package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Command library: your own phrases and the commands they run. Works offline, no AI needed.
 * Stored in the same place as the shortcuts in Settings, so both show the same list.
 */
class CommandLibraryActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private lateinit var col: LinearLayout
    private var editing: String? = null
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(text("COMMAND LIBRARY", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Save a phrase and the command it runs. Say or type the phrase to run it, offline. Example: kaj shuru = open youtube", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(12)) })

        val phrase = field("phrase, e.g. kaj shuru", editing ?: "")
        val command = field("command, e.g. open youtube", editing?.let { p -> CommandLibrary.list(this).firstOrNull { it.first == p.trim().lowercase() }?.second } ?: "")
        col.addView(phrase); col.addView(command)
        col.addView(button(if (editing == null) "SAVE NEW COMMAND" else "SAVE CHANGES", green) {
            if (CommandLibrary.save(this, phrase.text.toString(), command.text.toString())) {
                editing = null; toast("Saved"); draw()
            } else toast("Write a phrase and a command (they must be different)")
        })
        if (editing != null) col.addView(button("CANCEL EDIT", 0xFF6F8577.toInt()) { editing = null; draw() })

        col.addView(label("YOUR COMMANDS (${CommandLibrary.list(this).size})"))
        val items = CommandLibrary.list(this)
        if (items.isEmpty()) col.addView(text("No commands yet.", 12f, 0xFF6F8577.toInt()))
        for ((p, c) in items) {
            col.addView(text("\"$p\"  →  $c", 13f, Color.WHITE).apply {
                background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
            })
            col.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(smallButton("RUN", green) { run(c) }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(4) })
                addView(smallButton("EDIT", cyan) { editing = p; draw() }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
                addView(smallButton("DELETE", 0xFFFF3B5C.toInt()) { CommandLibrary.remove(this@CommandLibraryActivity, p); toast("Deleted"); draw() }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(4) })
            })
        }
    }

    /** Runs a saved command through the command runner (the same path as a spoken command). */
    private fun run(command: String) {
        CommandRunner(this) { s -> runOnUiThread { if (!s.startsWith("•") && s.isNotBlank()) toast(s.take(160)) } }.run(command)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun smallButton(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 12f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER
        setPadding(dp(6), dp(10), dp(6), dp(10)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
    }
    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
}
