package com.tsagent.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BulletSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Markdown editor: write on the left-hand box, see the formatted preview below. Saves as a .md file. */
class MarkdownActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF00E5FF.toInt()
    private lateinit var editor: EditText
    private lateinit var preview: TextView
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(text("MARKDOWN EDITOR", 20f, green, true).apply { typeface = Typeface.MONOSPACE })
        col.addView(text("Headings (#), bold (**text**), italic (*text*), code (`code`), bullets (- item), numbered (1. item).", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(8)) })
        editor = EditText(this).apply {
            setText("# My document\n\nWrite **bold**, *italic* and `code` here.\n\n- first point\n- second point")
            setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f; minLines = 8; typeface = Typeface.MONOSPACE
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
            setTextIsSelectable(true)
        }
        col.addView(editor)
        col.addView(button("PREVIEW", green) { preview.text = render(editor.text.toString()) })
        col.addView(button("COPY TEXT", cyan) { copy() })
        col.addView(button("SAVE AS .md FILE", cyan) { save() })
        preview = TextView(this).apply {
            setTextColor(Color.WHITE); textSize = 15f; setPadding(dp(14), dp(14), dp(14), dp(14))
            background = box(cyan, Theme.PANEL)
        }
        col.addView(preview, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        preview.text = render(editor.text.toString())
    }

    /** Turns the markdown subset into styled text. Plain text stays plain. */
    fun render(src: String): CharSequence {
        val sb = SpannableStringBuilder()
        for (raw in src.lines()) {
            var line = raw
            var heading = 0
            while (line.startsWith("#") && heading < 6) { heading++; line = line.substring(1) }
            line = line.trimStart()
            val isBullet = line.startsWith("- ") || line.startsWith("* ")
            if (isBullet) line = line.substring(2)
            val start = sb.length
            sb.append(inline(line))
            val end = sb.length
            if (heading > 0) {
                sb.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(RelativeSizeSpan(1.6f - 0.1f * heading), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (isBullet) sb.setSpan(BulletSpan(18), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append('\n')
        }
        return sb
    }

    /** Bold, italic and code inside one line. */
    private fun inline(s: String): CharSequence {
        val out = SpannableStringBuilder(s)
        applyPattern(out, Regex("\\*\\*(.+?)\\*\\*")) { span, st, en -> out.setSpan(StyleSpan(Typeface.BOLD), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        applyPattern(out, Regex("(?<!\\*)\\*(?!\\*)(.+?)(?<!\\*)\\*(?!\\*)")) { _, st, en -> out.setSpan(StyleSpan(Typeface.ITALIC), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        applyPattern(out, Regex("`(.+?)`")) { _, st, en -> out.setSpan(TypefaceSpan("monospace"), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        return out
    }

    /** Removes the markers and marks the text between them; repeats until none is left. */
    private fun applyPattern(sb: SpannableStringBuilder, re: Regex, mark: (Any?, Int, Int) -> Unit) {
        while (true) {
            val m = re.find(sb) ?: break
            val inner = m.groupValues[1]
            sb.replace(m.range.first, m.range.last + 1, inner)
            mark(null, m.range.first, m.range.first + inner.length)
        }
    }

    private fun copy() {
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("markdown", editor.text.toString()))
        toast("Copied")
    }

    private fun save() {
        val name = "note-" + (System.currentTimeMillis() / 1000) + ".md"
        val uri = FileOut.save(this, name, editor.text.toString().toByteArray(Charsets.UTF_8))
        toast(if (uri == null) "Could not save" else "Saved: $name")
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
}
