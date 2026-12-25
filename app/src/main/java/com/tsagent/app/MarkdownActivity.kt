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
    private val green = Theme.G
    private val cyan = Theme.C
    private lateinit var editor: EditText
    private lateinit var preview: TextView
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Markdown Editor")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "Markdown Editor", "Write and preview markdown.", { finish() }))
        // the toolbar from the sheet: bold, italic, strike, code
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        for (t in listOf("B", "I", "S", "</>")) bar.addView(TextView(this).apply {
            text = t; textSize = 15f; gravity = Gravity.CENTER; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(12).toFloat() }, Theme.G)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        col.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(text("Headings (#), bold (**text**), italic (*text*), code (`code`), bullets (- item), numbered (1. item).", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(8)) })
        editor = EditText(this).apply {
            setText("# My document\n\nWrite **bold**, *italic* and `code` here.\n\n- first point\n- second point")
            setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f; minLines = 8; typeface = Typeface.MONOSPACE
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
            setTextIsSelectable(true)
        }
        col.addView(editor)
        col.addView(AppUi.solid(this, "PREVIEW") { preview.text = render(editor.text.toString()) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(button("COPY TEXT", cyan) { copy() })
        col.addView(AppUi.solid(this, "SAVE FILE") { save() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        // the sheet's tabs: Preview and My Document
        val mdTabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        mdTabs.addView(AppUi.pill(this, "PREVIEW", true) { }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(4), 0) })
        mdTabs.addView(AppUi.pill(this, "MY DOCUMENT", false) { editor.requestFocus() }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(mdTabs, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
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
