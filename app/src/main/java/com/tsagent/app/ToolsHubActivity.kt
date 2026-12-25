package com.tsagent.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Tools hub: text tools (Base64, URL, password strength, case, word and character count),
 * image tools on the phone (compress, convert, watermark), and AI design presets (cover, banner, logo, post, background removal) with Gemini.
 */
class ToolsHubActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private val amber = Theme.A
    private var tab = "text"
    private var photo: Bitmap? = null
    private var photoBytes: ByteArray? = null
    private var out: ByteArray? = null
    private var outName = "image.jpg"
    private var status = ""
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Tools Hub")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Tools Hub", "Text, image and design tools in one place.", { finish() }))
        col.addView(text("Text, image and design tools in one place.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((k, label) in listOf("text" to "TEXT", "image" to "MEDIA", "design" to "UTILITY")) {
            row.addView(text(label, 11f, if (tab == k) Color.BLACK else green, true).apply {
                gravity = Gravity.CENTER; setPadding(dp(4), dp(10), dp(4), dp(10)); background = box(green, if (tab == k) green else Theme.PANEL)
                setOnClickListener { tab = k; status = ""; draw() }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        col.addView(row)
        when (tab) { "text" -> textTools(); "image" -> imageTools(); "design" -> designTools() }
        if (status.isNotEmpty()) col.addView(text(status, 13f, cyan, true).apply { setPadding(0, dp(12), 0, 0) })
    }

    // ---------- text tools ----------
    /** The sheet's Tools Hub grid: glossy neon tiles, each with its own icon. */
    private fun toolGrid() {
        val grid = GridLayout(this).apply { columnCount = 3 }
        val items = listOf(
            Triple("Notes", "notes", NotesActivity::class.java),
            Triple("Clipboard", "clipboard_app", ClipboardActivity::class.java),
            Triple("Files", "files", FilesActivity::class.java),
            Triple("QR Scanner", "qr", QrScannerActivity::class.java),
            Triple("Calculator", "calc", CalcActivity::class.java),
            Triple("Converter", "converter", ConverterActivity::class.java)
        )
        for ((label, key, cls) in items) {
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(8), dp(12), dp(8), dp(12))
                // the glossy look: a soft white highlight behind the icon, and a neon rim
                background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(18).toFloat() }, Theme.G)
                setOnClickListener { startActivity(Intent(this@ToolsHubActivity, cls)) }
            }
            val shine = android.widget.FrameLayout(this).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x33FFFFFF, 0x00000000)).apply { shape = GradientDrawable.OVAL }
            }
            val icon = android.widget.ImageView(this).apply {
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER; setPadding(dp(4), dp(4), dp(4), dp(4))
                val bmp = try { assets.open("icons/$key.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
                if (bmp != null) setImageBitmap(bmp)
            }
            shine.addView(icon, android.widget.FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER))
            tile.addView(shine, LinearLayout.LayoutParams(dp(64), dp(64)))
            tile.addView(TextView(this).apply { text = label; textSize = 12f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(6), 0, 0) })
            grid.addView(tile, GridLayout.LayoutParams().apply { width = dp(104); height = dp(112); setMargins(dp(4), dp(4), dp(4), dp(4)) })
        }
        col.addView(grid)
    }

    private fun textTools() {
        toolGrid()
        val input = field("type or paste text here", "", 4)
        col.addView(input)
        // the sheet's Count row: words, characters, lines, paragraphs
        val counts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val txt = input.text.toString()
        val words = txt.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        val lines = if (txt.isEmpty()) 0 else txt.split("\n").size
        val paras = txt.split(Regex("\\n\\s*\\n")).count { it.isNotBlank() }
        for ((label, v) in listOf("Words" to words, "Characters" to txt.length, "Lines" to lines, "Paragraphs" to paras)) counts.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(6), dp(10), dp(6), dp(10))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }, Theme.G)
            addView(TextView(this@ToolsHubActivity).apply { text = label; textSize = 11f; setTextColor(Theme.DIM); gravity = Gravity.CENTER })
            addView(TextView(this@ToolsHubActivity).apply { text = v.toString(); textSize = 16f; setTextColor(Theme.G); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD) })
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), dp(10), dp(3), 0) })
        col.addView(TextView(this).apply { text = "Count"; textSize = 14f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(12), 0, 0) })
        col.addView(counts, LinearLayout.LayoutParams(-1, -2))
        // the sheet's Case Converter row
        col.addView(TextView(this).apply { text = "Case Converter"; textSize = 14f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(14), 0, 0) })
        val cases = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((label, fn) in listOf<Pair<String, (String) -> String>>("UPPER" to { s: String -> s.uppercase() }, "lower" to { s: String -> s.lowercase() }, "Title" to { s: String -> s.split(" ").joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } } })) {
            cases.addView(AppUi.pill(this, label, false) { input.setText(fn(input.text.toString())) },
                LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), dp(6), dp(3), 0) })
        }
        col.addView(cases, LinearLayout.LayoutParams(-1, -2))
        col.addView(label("ENCODE AND DECODE"))
        col.addView(button("BASE64 ENCODE", green) { show(android.util.Base64.encodeToString(input.text.toString().toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)) })
        col.addView(button("BASE64 DECODE", green) { show(runCatching { String(android.util.Base64.decode(input.text.toString().trim(), android.util.Base64.DEFAULT), Charsets.UTF_8) }.getOrElse { "Not valid Base64." }) })
        col.addView(button("URL ENCODE", cyan) { show(URLEncoder.encode(input.text.toString(), "UTF-8")) })
        col.addView(button("URL DECODE", cyan) { show(runCatching { URLDecoder.decode(input.text.toString(), "UTF-8") }.getOrElse { "Not valid URL text." }) })
        col.addView(label("CASE"))
        col.addView(button("UPPER CASE", green) { show(input.text.toString().uppercase()) })
        col.addView(button("lower case", green) { show(input.text.toString().lowercase()) })
        col.addView(button("Title Case", green) { show(input.text.toString().split(" ").joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }) })
        col.addView(button("Sentence case", green) { show(input.text.toString().lowercase().replaceFirstChar { it.uppercase() }) })
        col.addView(label("COUNT"))
        val t = input.text.toString()
        val wordCount = t.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        col.addView(card("Words: $wordCount\nCharacters: ${t.length}\nCharacters without spaces: ${t.count { !it.isWhitespace() }}\nLines: ${if (t.isEmpty()) 0 else t.lines().size}"))
        col.addView(label("PASSWORD STRENGTH"))
        val pw = field("type a password to check (it stays on this phone)", "")
        col.addView(pw)
        col.addView(button("CHECK PASSWORD", cyan) { show(passwordReport(pw.text.toString())) })
        col.addView(text("Not in this version: QR code and barcode (need a scanner and encoder library), Markdown preview.", 11f, 0xFF6F8577.toInt()).apply { setPadding(0, dp(14), 0, 0) })
    }

    private fun passwordReport(p: String): String {
        if (p.isEmpty()) return "Type a password first."
        var score = 0
        if (p.length >= 8) score++
        if (p.length >= 12) score++
        if (p.any { it.isLowerCase() } && p.any { it.isUpperCase() }) score++
        if (p.any { it.isDigit() }) score++
        if (p.any { !it.isLetterOrDigit() }) score++
        val label = when { score <= 1 -> "Weak"; score <= 3 -> "Medium"; else -> "Strong" }
        val tips = mutableListOf<String>()
        if (p.length < 12) tips += "use 12 or more characters"
        if (!p.any { it.isUpperCase() } || !p.any { it.isLowerCase() }) tips += "mix upper and lower case"
        if (!p.any { it.isDigit() }) tips += "add a number"
        if (!p.any { !it.isLetterOrDigit() }) tips += "add a symbol"
        return "Strength: $label ($score of 5)" + if (tips.isEmpty()) "" else "\nTo improve: " + tips.joinToString(", ")
    }

    // ---------- image tools ----------
    private fun imageTools() {
        col.addView(button(if (photo == null) "CHOOSE A PICTURE" else "PICTURE CHOSEN (tap to change)", cyan) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 71)
        })
        col.addView(label("COMPRESS (smaller file)"))
        col.addView(button("COMPRESS TO JPEG, 80% quality, max 1280 px", green) { compress() })
        col.addView(label("CONVERT"))
        col.addView(button("CONVERT TO PNG", cyan) { convert(Bitmap.CompressFormat.PNG, "png") })
        col.addView(button("CONVERT TO JPEG", cyan) { convert(Bitmap.CompressFormat.JPEG, "jpg") })
        col.addView(button("CONVERT TO WEBP", cyan) { convert(if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP, "webp") })
        col.addView(label("WATERMARK"))
        val mark = field("watermark text, e.g. TS Agent", "TS Agent")
        col.addView(mark)
        col.addView(button("ADD WATERMARK (bottom right)", amber) { watermark(mark.text.toString().trim().ifBlank { "TS Agent" }) })
        if (out != null) col.addView(button("SAVE RESULT TO DOWNLOADS", green) { saveOut() })
    }

    private fun compress() {
        val p = photo ?: return set("Choose a picture first.")
        val scaled = fit(p, 1280)
        val bos = ByteArrayOutputStream(); scaled.compress(Bitmap.CompressFormat.JPEG, 80, bos)
        out = bos.toByteArray(); outName = "compressed-${System.currentTimeMillis() / 1000}.jpg"
        set("Compressed: ${(out!!.size / 1024)} KB. Save it below.")
    }

    private fun convert(fmt: Bitmap.CompressFormat, ext: String) {
        val p = photo ?: return set("Choose a picture first.")
        val bos = ByteArrayOutputStream(); p.compress(fmt, 90, bos)
        out = bos.toByteArray(); outName = "converted-${System.currentTimeMillis() / 1000}.$ext"
        set("Converted to $ext (${out!!.size / 1024} KB). Save it below.")
    }

    private fun watermark(text: String) {
        val p = photo ?: return set("Choose a picture first.")
        val bmp = p.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 210; textSize = bmp.width / 22f; typeface = Typeface.DEFAULT_BOLD; setShadowLayer(6f, 0f, 0f, Color.BLACK) }
        val w = paint.measureText(text)
        c.drawText(text, bmp.width - w - bmp.width / 40f, bmp.height - bmp.width / 40f, paint)
        val bos = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
        out = bos.toByteArray(); outName = "watermarked-${System.currentTimeMillis() / 1000}.png"
        set("Watermark added. Save it below.")
    }

    private fun fit(b: Bitmap, max: Int): Bitmap {
        if (maxOf(b.width, b.height) <= max) return b
        val f = max.toFloat() / maxOf(b.width, b.height)
        return Bitmap.createScaledBitmap(b, (b.width * f).toInt().coerceAtLeast(1), (b.height * f).toInt().coerceAtLeast(1), true)
    }

    private fun saveOut() {
        val bytes = out ?: return
        val uri = FileOut.save(this, outName, bytes)
        set(if (uri == null) "Could not save." else "Saved to Downloads/TS Agent.")
    }

    // ---------- AI design presets (Gemini) ----------
    private fun designTools() {
        col.addView(button(if (photo == null) "ADD A PICTURE (optional for banners and covers)" else "PICTURE CHOSEN (tap to change)", cyan) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 71)
        })
        val about = field("what is it about, e.g. a tea shop in Dhaka", "")
        col.addView(about)
        val presets = listOf(
            Triple("FACEBOOK COVER (wide)", "Facebook cover photo, wide 16:5 landscape banner, clean composition with space on the left for the page name", "fb_cover"),
            Triple("TELEGRAM BANNER (wide)", "Telegram channel banner, wide 2:1 landscape, bold clean design with space for the channel name", "tg_banner"),
            Triple("LOGO", "Simple modern logo mark, flat design, one clear symbol, works on light and dark backgrounds, no text", "logo"),
            Triple("SOCIAL MEDIA POST (square)", "Square social media post, 1:1, eye-catching design with strong colours, room for a short headline", "post"),
            Triple("REMOVE BACKGROUND", "Remove the background of this photo completely, keep only the main subject, clean edges, transparent background", "bg")
        )
        for ((label, desc, key) in presets) {
            col.addView(button(label, if (key == "bg") amber else green) { design(desc, about.text.toString().trim(), key) })
        }
        col.addView(text("Designs use your Gemini key. Background removal needs a picture. Text in images may need a check before you publish.", 11f, 0xFF6F8577.toInt()).apply { setPadding(0, dp(12), 0, 0) })
        if (out != null) col.addView(button("SAVE RESULT TO DOWNLOADS", green) { saveOut() })
    }

    private fun design(desc: String, about: String, key: String) {
        val p = photoBytes
        if (key == "bg" && p == null) return set("Add a picture first.")
        set("Creating...")
        Thread {
            try {
                val prompt = desc + (if (about.isNotEmpty()) ". Subject: $about" else "") + ". High quality, family-friendly, no watermark."
                val (bytes, _) = Llm.generateImage(this, prompt, p)
                out = bytes; outName = "$key-${System.currentTimeMillis() / 1000}.png"
                runOnUiThread { set("Done. Save it below.") }
            } catch (e: Exception) { runOnUiThread { set(e.message ?: "Could not create it.") } }
        }.start()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 71 || res != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw Exception("cannot open")
            photoBytes = bytes
            photo = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            out = null
            set("Picture chosen.")
        } catch (e: Exception) { set("Could not open the picture.") }
    }

    private fun show(s: String) {
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("tool", s))
        status = "Result (copied):\n$s"; draw()
    }

    private fun set(s: String) { status = s; draw() }

    private fun label(s: String) = text(s, 12f, cyan, true).apply { setPadding(0, dp(18), 0, dp(6)) }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun field(hint: String, value: String, lines: Int = 1) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f; minLines = lines
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
}
