package com.tsagent.app

import android.app.Activity
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Small line icons drawn in code: copy, speak, share, again (refresh). */
class IconView(ctx: Context, private val kind: Int, private val color: Int) : View(ctx) {
    companion object { const val COPY = 0; const val SPEAK = 1; const val SHARE = 2; const val AGAIN = 3; const val DOWNLOAD = 4; const val UP = 5; const val DOWN = 6 }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }

    override fun onDraw(c: Canvas) {
        val s = minOf(width, height).toFloat()
        if (s <= 0f) return
        val u = s / 24f
        p.color = color; p.strokeWidth = 1.9f * u; p.style = Paint.Style.STROKE
        c.save(); c.translate((width - s) / 2f, (height - s) / 2f)
        when (kind) {
            COPY -> {
                c.drawRoundRect(RectF(8 * u, 8 * u, 19 * u, 19 * u), 2.5f * u, 2.5f * u, p)
                val back = Path().apply { moveTo(15 * u, 5 * u); lineTo(7.5f * u, 5 * u); quadTo(5 * u, 5 * u, 5 * u, 7.5f * u); lineTo(5 * u, 15 * u) }
                c.drawPath(back, p)
            }
            SPEAK -> {
                val body = Path().apply { moveTo(4 * u, 9.5f * u); lineTo(8 * u, 9.5f * u); lineTo(13 * u, 5.5f * u); lineTo(13 * u, 18.5f * u); lineTo(8 * u, 14.5f * u); lineTo(4 * u, 14.5f * u); close() }
                c.drawPath(body, p)
                c.drawArc(RectF(11 * u, 8 * u, 18 * u, 16 * u), -50f, 100f, false, p)
                c.drawArc(RectF(11 * u, 4.5f * u, 22 * u, 19.5f * u), -50f, 100f, false, p)
            }
            SHARE -> {
                p.style = Paint.Style.STROKE
                c.drawLine(7 * u, 12 * u, 17 * u, 6.5f * u, p)
                c.drawLine(7 * u, 12 * u, 17 * u, 17.5f * u, p)
                p.style = Paint.Style.FILL
                c.drawCircle(6.5f * u, 12 * u, 2.6f * u, p); c.drawCircle(17.5f * u, 6 * u, 2.6f * u, p); c.drawCircle(17.5f * u, 18 * u, 2.6f * u, p)
            }
            DOWNLOAD -> {
                c.drawLine(12 * u, 4 * u, 12 * u, 15 * u, p)
                val head = Path().apply { moveTo(7.5f * u, 10.5f * u); lineTo(12 * u, 15 * u); lineTo(16.5f * u, 10.5f * u) }
                c.drawPath(head, p)
                c.drawLine(5 * u, 19.5f * u, 19 * u, 19.5f * u, p)
            }
            UP -> {
                val t = Path().apply { moveTo(3.5f * u, 10 * u); lineTo(7 * u, 10 * u); lineTo(7 * u, 20 * u); lineTo(3.5f * u, 20 * u); close() }
                c.drawPath(t, p)
                val hand = Path().apply { moveTo(7 * u, 10 * u); lineTo(11 * u, 3.5f * u); lineTo(12.5f * u, 4.5f * u); lineTo(11.5f * u, 9.5f * u); lineTo(19 * u, 9.5f * u); lineTo(20 * u, 11 * u); lineTo(18 * u, 19 * u); lineTo(7 * u, 20 * u) }
                c.drawPath(hand, p)
            }
            DOWN -> {
                c.save(); c.rotate(180f, 12 * u, 12 * u)
                val t = Path().apply { moveTo(3.5f * u, 10 * u); lineTo(7 * u, 10 * u); lineTo(7 * u, 20 * u); lineTo(3.5f * u, 20 * u); close() }
                c.drawPath(t, p)
                val hand = Path().apply { moveTo(7 * u, 10 * u); lineTo(11 * u, 3.5f * u); lineTo(12.5f * u, 4.5f * u); lineTo(11.5f * u, 9.5f * u); lineTo(19 * u, 9.5f * u); lineTo(20 * u, 11 * u); lineTo(18 * u, 19 * u); lineTo(7 * u, 20 * u) }
                c.drawPath(hand, p)
                c.restore()
            }
            AGAIN -> {
                c.drawArc(RectF(4.5f * u, 4.5f * u, 19.5f * u, 19.5f * u), 40f, 280f, false, p)
                val head = Path().apply { moveTo(15 * u, 2.5f * u); lineTo(18.6f * u, 5.6f * u); lineTo(14.2f * u, 7.4f * u) }
                c.drawPath(head, p)
            }
        }
        c.restore()
    }
}

/** Shows an AI answer as ChatGPT-style blocks: plain text in a box, code in its own box, each with a copy icon at the top right. */
object ReplyRenderer {
    private val fence = Regex("```([A-Za-z0-9_+#.-]*)[ \\t]*\\n?([\\s\\S]*?)```")

    fun copy(ctx: Context, text: String) {
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("MISS SARA", text))
        Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
    }

    fun render(ctx: Context, box: LinearLayout, body: String, accent: Int) {
        box.removeAllViews()
        val matches = fence.findAll(body).toList()
        if (matches.isEmpty()) { box.addView(textBlock(ctx, Md.plain(body.trim()), accent)); return }
        var pos = 0
        for (m in matches) {
            val before = body.substring(pos, m.range.first).trim()
            if (before.isNotEmpty()) box.addView(plain(ctx, Md.plain(before)))
            box.addView(codeBlock(ctx, m.groupValues[1], m.groupValues[2].trimEnd('\n'), accent))
            pos = m.range.last + 1
        }
        val after = body.substring(pos).trim()
        if (after.isNotEmpty()) box.addView(plain(ctx, Md.plain(after)))
    }

    private fun dp(ctx: Context, v: Int) = (v * ctx.resources.displayMetrics.density).toInt()

    private fun frame(ctx: Context, stroke: Int, fill: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(ctx, 18).toFloat()
    }

    private fun plain(ctx: Context, s: String) = TextView(ctx).apply {
        text = s; textSize = 15f; setTextColor(Color.WHITE); setTextIsSelectable(true)
        setPadding(dp(ctx, 4), dp(ctx, 8), dp(ctx, 4), dp(ctx, 8))
    }

    /** The whole text in one box, with a copy icon at the top right. */
    private fun textBlock(ctx: Context, s: String, accent: Int): View {
        val f = FrameLayout(ctx).apply { background = frame(ctx, accent, 0xFFEEF2F7.toInt()) }
        f.addView(TextView(ctx).apply {
            text = s; textSize = 14f; setTextColor(0xFF111827.toInt()); typeface = Typeface.MONOSPACE; setTextIsSelectable(true)
            setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 48), dp(ctx, 14))
        }, FrameLayout.LayoutParams(-1, -2))
        f.addView(copyIcon(ctx, accent) { copy(ctx, s) }, FrameLayout.LayoutParams(dp(ctx, 36), dp(ctx, 36), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(ctx, 6), dp(ctx, 6), 0) })
        return f
    }

    /** A code box: the language name at the left, a copy icon at the right, the code below (scrolls sideways). */
    private fun codeBlock(ctx: Context, lang: String, code: String, accent: Int): View {
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; background = frame(ctx, accent, 0xFFEEF2F7.toInt()) }
        val head = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(ctx, 14), dp(ctx, 4), dp(ctx, 6), 0) }
        head.addView(TextView(ctx).apply { text = lang.ifBlank { "code" }; textSize = 11f; setTextColor(0xFF8FB09F.toInt()); typeface = Typeface.MONOSPACE }, LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(IconView(ctx, IconView.DOWNLOAD, accent).apply {
            setPadding(dp(ctx, 7), dp(ctx, 7), dp(ctx, 7), dp(ctx, 7)); setOnClickListener { fileMenu(ctx, lang, code) }
        }, LinearLayout.LayoutParams(dp(ctx, 36), dp(ctx, 36)))
        head.addView(copyIcon(ctx, accent) { copy(ctx, code) }, LinearLayout.LayoutParams(dp(ctx, 36), dp(ctx, 36)))
        col.addView(head)
        val h = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        h.addView(TextView(ctx).apply {
            text = code; textSize = 12.5f; setTextColor(0xFFD9FFE9.toInt()); typeface = Typeface.MONOSPACE; setTextIsSelectable(true)
            setPadding(dp(ctx, 14), dp(ctx, 2), dp(ctx, 14), dp(ctx, 14))
        })
        col.addView(h)
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; setPadding(0, dp(ctx, 6), 0, dp(ctx, 6)); addView(col)
        }
    }

    /** Save a code block as a file in Downloads, or share it. */
    private fun fileMenu(ctx: Context, lang: String, code: String) {
        val name = "miss-sara-" + (System.currentTimeMillis() / 1000) + "." + Project.extFor(lang)
        val save: (Boolean) -> Unit = { share ->
            val uri = FileOut.save(ctx, name, code.toByteArray(Charsets.UTF_8))
            if (uri == null) Toast.makeText(ctx, "Could not save the file", Toast.LENGTH_SHORT).show()
            else if (share && android.os.Build.VERSION.SDK_INT >= 29) FileOut.share(ctx, uri, name)
            else Toast.makeText(ctx, "Saved: " + savedWhere(name), Toast.LENGTH_LONG).show()
        }
        val act = ctx as? Activity
        if (act == null) save(false) else NeonMenu.show(act, name, arrayOf("Save to Downloads", "Share file")) { i -> save(i == 1) }
    }

    private fun savedWhere(name: String) = if (android.os.Build.VERSION.SDK_INT >= 29) "Downloads/TS Agent/$name" else "app files folder, $name"

    /** A project from the AI: one card with the zip, the file list (tap a file to see its code) and SAVE ZIP, SHARE, UPLOAD. */
    fun projectCard(ctx: Context, box: LinearLayout, p: Project.Parsed, accent: Int) {
        box.removeAllViews()
        val bytes = Project.zip(p.files)
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; background = frame(ctx, accent, 0xFF0B1511.toInt())
            setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12))
        }
        card.addView(TextView(ctx).apply {
            text = p.name + ".zip"; textSize = 16f; setTextColor(accent); typeface = Typeface.MONOSPACE
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD); setShadowLayer(10f, 0f, 0f, accent)
        })
        card.addView(TextView(ctx).apply {
            text = "${p.files.size} files, ${bytes.size / 1024 + 1} KB. Tap a file to see its code."
            textSize = 12f; setTextColor(0xFF8FB09F.toInt()); setPadding(0, dp(ctx, 2), 0, dp(ctx, 8))
        })
        for ((path, content) in p.files) {
            val code = codeBlock(ctx, path.substringAfterLast('.', ""), content, accent)
            code.visibility = View.GONE
            card.addView(TextView(ctx).apply {
                text = "• $path"; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE
                setPadding(dp(ctx, 4), dp(ctx, 7), dp(ctx, 4), dp(ctx, 7))
                setOnClickListener { code.visibility = if (code.visibility == View.GONE) View.VISIBLE else View.GONE }
            })
            card.addView(code)
        }
        fun btn(label: String, color: Int, f: () -> Unit) = TextView(ctx).apply {
            text = label; textSize = 12.5f; setTextColor(color); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER
            setPadding(dp(ctx, 8), dp(ctx, 11), dp(ctx, 8), dp(ctx, 11))
            background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(ctx, 2), color); cornerRadius = dp(ctx, 12).toFloat() }
            setOnClickListener { f() }
        }
        fun zipOut(share: Boolean) {
            val file = p.name + ".zip"
            val uri = FileOut.save(ctx, file, bytes)
            if (uri == null) Toast.makeText(ctx, "Could not save the file", Toast.LENGTH_SHORT).show()
            else if (share && android.os.Build.VERSION.SDK_INT >= 29) FileOut.share(ctx, uri, file)
            else Toast.makeText(ctx, "Saved: " + savedWhere(file), Toast.LENGTH_LONG).show()
        }
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(ctx, 10), 0, 0) }
        row.addView(btn("SAVE ZIP", accent) { zipOut(false) }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(ctx, 6) })
        row.addView(btn("SHARE", 0xFF00E5FF.toInt()) { zipOut(true) }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(ctx, 6) })
        row.addView(btn("UPLOAD", 0xFFFFB02E.toInt()) {
            if (!Entitlements.can(ctx, PlanRights.Feature.BUILDER)) Toast.makeText(ctx, "Upload to your site needs Plan 2 or the owner", Toast.LENGTH_LONG).show()
            else { Project.writeToProjectDir(ctx, p); ctx.startActivity(Intent(ctx, BuilderActivity::class.java).putExtra("project", p.name)) }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(row)
        box.addView(card)
    }

    private fun copyIcon(ctx: Context, color: Int, onTap: () -> Unit) = IconView(ctx, IconView.COPY, color).apply {
        setPadding(dp(ctx, 7), dp(ctx, 7), dp(ctx, 7), dp(ctx, 7)); setOnClickListener { onTap() }
    }

    /** The row of icons under an answer: copy, thumbs up, thumbs down, speak, share, again. Feedback is saved on this phone only. */
    fun actionRow(ctx: Context, body: String, accent: Int, onAgain: () -> Unit): LinearLayout {
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(ctx, 2), dp(ctx, 8), 0, 0) }
        val grey = 0xFFB4B4B4.toInt()
        fun icon(kind: Int, f: () -> Unit) = IconView(ctx, kind, grey).apply {
            setPadding(dp(ctx, 6), dp(ctx, 6), dp(ctx, 6), dp(ctx, 6)); setOnClickListener { f() }
        }
        val size = LinearLayout.LayoutParams(dp(ctx, 36), dp(ctx, 36)).apply { rightMargin = dp(ctx, 6) }
        val prefs = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
        val key = "fb_" + (body.hashCode())
        row.addView(icon(IconView.COPY) { copy(ctx, body) }, size)
        row.addView(icon(IconView.UP) { prefs.edit().putString(key, "up").apply(); Toast.makeText(ctx, "Thanks for the feedback", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(size))
        row.addView(icon(IconView.DOWN) { prefs.edit().putString(key, "down").apply(); Toast.makeText(ctx, "Thanks for the feedback", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(size))
        row.addView(icon(IconView.SPEAK) { SpeechText.forVoice(body).let { say -> if (say.isNotBlank()) Voice.speak(ctx, say, {}, {}) { } } }, LinearLayout.LayoutParams(size))
        row.addView(icon(IconView.SHARE) {
            ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, body), "Share"))
        }, LinearLayout.LayoutParams(size))
        row.addView(icon(IconView.AGAIN) { onAgain() }, LinearLayout.LayoutParams(size))
        return row
    }
}

/** A neon menu dialog: a glowing title and one bordered row per choice. Replaces the plain list dialogs. */
object NeonMenu {
    private val palette = intArrayOf(0xFF00FF9C.toInt(), 0xFF00E5FF.toInt(), 0xFFFF2BD6.toInt(), 0xFFFFB02E.toInt())

    fun show(act: Activity, title: String, items: Array<String>, onPick: (Int) -> Unit) {
        val d = Dialog(act)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        fun dp(v: Int) = (v * act.resources.displayMetrics.density).toInt()
        val col = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(14))
            background = GradientDrawable().apply { setColor(0xFF030D09.toInt()); setStroke(dp(2), 0xFF00FF9C.toInt()); cornerRadius = dp(18).toFloat() }
        }
        col.addView(TextView(act).apply {
            text = title; textSize = 17f; setTextColor(0xFF00FF9C.toInt()); typeface = Typeface.MONOSPACE
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD); setShadowLayer(14f, 0f, 0f, 0xFF00FF9C.toInt()); setPadding(dp(4), 0, dp(4), dp(10))
        })
        val rows = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
        for ((i, label) in items.withIndex()) {
            val color = palette[i % palette.size]
            rows.addView(TextView(act).apply {
                text = label; textSize = 14.5f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), color); cornerRadius = dp(12).toFloat() }
                setOnClickListener { d.dismiss(); onPick(i) }
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
        col.addView(ScrollView(act).apply { addView(rows) }, LinearLayout.LayoutParams(-1, -2, 1f))
        col.addView(TextView(act).apply {
            text = "CLOSE"; textSize = 14f; setTextColor(0xFFFF3B5C.toInt()); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable().apply { setColor(0xFF150608.toInt()); setStroke(dp(2), 0xFFFF3B5C.toInt()); cornerRadius = dp(12).toFloat() }
            setOnClickListener { d.dismiss() }
        }, LinearLayout.LayoutParams(-1, -2))
        d.setContentView(col)
        d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.window?.setLayout((act.resources.displayMetrics.widthPixels * 0.92f).toInt(), android.view.WindowManager.LayoutParams.WRAP_CONTENT)
        d.show()
    }
}
