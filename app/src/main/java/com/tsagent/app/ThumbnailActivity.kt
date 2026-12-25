package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream

/** Thumbnail studio: a bold 16:9 thumbnail from a title and a topic, optionally with your face photo, made by Gemini. */
class ThumbnailActivity : Activity() {
    private val violet = 0xFF7C3AED.toInt()
    private val pink = 0xFFEC4899.toInt()
    private val orange = 0xFFF59E0B.toInt()
    private val card = 0xFF111827.toInt()
    private val ink = 0xFFF9FAFB.toInt()
    private val soft = 0xFF9CA3AF.toInt()
    private var photo: ByteArray? = null
    private var style = "Bold & viral"
    private var result: ByteArray? = null
    private lateinit var title: EditText
    private lateinit var topic: EditText
    private lateinit var status: TextView
    private lateinit var out: ImageView
    private lateinit var saveRow: LinearLayout
    private lateinit var chips: LinearLayout
    private lateinit var preview: ImageView
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private val styles = listOf(
        "Bold & viral" to "bold saturated colours, high contrast, dramatic lighting, big shocked expression, arrows and glow accents",
        "Clean minimal" to "clean white and soft pastel background, large simple shapes, modern premium look",
        "Cinematic" to "cinematic film look, dark moody background, rim light, lens flare, epic depth",
        "Tech" to "dark tech background, neon cyan and purple highlights, glowing grid, sleek futuristic UI elements",
        "Cartoon" to "fun cartoon illustration, bright colours, thick outlines, playful energy",
        "Bangla style" to "vibrant Bangladeshi festive colours, bold Bengali-friendly layout, energetic and warm"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Thumbnail Studio")
        if (!Entitlements.can(this, PlanRights.Feature.AI_TOOLS)) { finish(); return }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(16), dp(18), dp(32)) }
        root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF0B0F2A.toInt(), 0xFF1E0B3A.toInt(), 0xFF05070F.toInt()))

        // header
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(pill("‹", card) { finish() }, LinearLayout.LayoutParams(dp(42), dp(42)))
        head.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0)
            addView(text("Thumbnail Studio", 22f, ink, true))
            addView(text("Type a title. Get a bold, click-worthy thumbnail.", 13f, soft))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(head)

        // preview card
        preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(card)
            // until a thumbnail is made, show the sample from the photo pack
            val sample = try { assets.open("designs/01_thumbnail_studio_sample.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
            if (sample != null) setImageBitmap(sample)
        }
        val previewBox = FrameLayout2(this).apply { addView(preview, android.widget.FrameLayout.LayoutParams(-1, -1)); addView(text("YOUR THUMBNAIL WILL APPEAR HERE", 11f, soft, true).apply { gravity = Gravity.CENTER }, android.widget.FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)) }
        root.addView(previewBox, LinearLayout.LayoutParams(-1, dp(190)).apply { topMargin = dp(16) })

        // title and topic
        // the sheet's source tabs: Upload, Text, Sticker
        val srcRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((i, name) in listOf("Upload", "Text", "Sticker").withIndex()) srcRow.addView(TextView(this).apply {
            text = name; textSize = 13f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setTextColor(if (i == 1) Theme.BG else Theme.G)
            background = Glow.wrap(GradientDrawable().apply { setColor(if (i == 1) Theme.G else 0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }, Theme.G)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        root.addView(srcRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        // the sheet's three steps, as chips
        val steps = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (t in listOf("1 Title", "2 What's Video?", "3 Add Photo")) steps.addView(TextView(this).apply {
            text = t; textSize = 12f; gravity = Gravity.CENTER; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(6), dp(10), dp(6), dp(10))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }, Theme.G)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        root.addView(steps, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(section("1  Title on the thumbnail"))
        title = field("e.g. 5 MONEY MISTAKES", "")
        root.addView(title)
        root.addView(section("2  What the video is about (optional)"))
        topic = field("e.g. saving money as a student in Dhaka", "", 2)
        root.addView(topic)

        // photo
        root.addView(section("3  Your face (optional)"))
        root.addView(pill("ADD A PHOTO OF YOU  +", card) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 52)
        }, LinearLayout.LayoutParams(-1, -2))

        // style chips (the sheet: Bold, Clean, Cinematic, Neon as a row)
        root.addView(section("Style"))
        val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (name in listOf("Bold", "Clean", "Cinematic", "Neon")) styleRow.addView(TextView(this).apply {
            text = name; textSize = 13f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setTextColor(if (name == "Bold") Theme.BG else Theme.G)
            background = Glow.wrap(GradientDrawable().apply { setColor(if (name == "Bold") Theme.G else 0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }, Theme.G)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        root.addView(styleRow)
        // style chips (the earlier list, kept for the choice)
        chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        drawChips()
        root.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chips) })

        // generate
        root.addView(TextView(this).apply {
            text = "CREATE THUMBNAIL"; textSize = 16f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD); setPadding(dp(14), dp(16), dp(14), dp(16))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Theme.C, Theme.M, Theme.A)).apply { cornerRadius = dp(30).toFloat() }
            setOnClickListener { generate() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(22) })
        status = text("", 13f, soft).apply { gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) }
        root.addView(status)

        out = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER; visibility = View.GONE; setBackgroundColor(card) }
        root.addView(out, LinearLayout.LayoutParams(-1, dp(230)).apply { topMargin = dp(12) })
        saveRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; visibility = View.GONE }
        saveRow.addView(pill("SAVE", card) { save(false) }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
        saveRow.addView(pill("SHARE", card) { save(true) }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(saveRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun drawChips() {
        chips.removeAllViews()
        for ((name, _) in styles) {
            val on = name == style
            chips.addView(TextView(this).apply {
                text = name; textSize = 13f; setTextColor(if (on) Color.WHITE else ink); gravity = Gravity.CENTER
                setPadding(dp(14), dp(9), dp(14), dp(9))
                background = GradientDrawable().apply {
                    cornerRadius = dp(20).toFloat()
                    if (on) setColors(intArrayOf(violet, pink)) else setColor(card)
                    orientation = GradientDrawable.Orientation.LEFT_RIGHT
                }
                setOnClickListener { style = name; drawChips() }
            }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, 0, dp(8), 0) })
        }
    }

    private fun generate() {
        val t = title.text.toString().trim()
        if (t.isEmpty()) { status.text = "Type the title first."; return }
        val desc = styles.first { it.first == style }.second
        val about = topic.text.toString().trim()
        val prompt = "Create a YouTube thumbnail, 16:9 landscape. Large, bold, highly readable title text reading exactly: \"$t\". " +
            (if (about.isNotEmpty()) "Topic: $about. " else "") +
            "Style: $desc. Strong focal point, strong contrast, clean composition, eye-catching, no watermark, no logos, family-friendly." +
            (if (photo != null) " Include the person from the photo as the main subject, keeping their likeness." else "")
        status.text = "Designing your thumbnail... this can take a minute."
        out.visibility = View.GONE; saveRow.visibility = View.GONE
        val p = photo
        Thread {
            try {
                val (bytes, _) = Llm.generateImage(this, prompt, p)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                runOnUiThread {
                    result = bytes
                    out.setImageBitmap(bmp); out.visibility = View.VISIBLE
                    saveRow.visibility = View.VISIBLE
                    status.text = "Done. Save it or share it."
                }
            } catch (e: Exception) { runOnUiThread { status.text = e.message ?: "Could not create the thumbnail." } }
        }.start()
    }

    private fun save(share: Boolean) {
        val bytes = result ?: return
        val name = "thumbnail-" + (System.currentTimeMillis() / 1000) + ".png"
        val uri = FileOut.save(this, name, bytes)
        if (uri == null) { toast("Could not save"); return }
        if (share && android.os.Build.VERSION.SDK_INT >= 29) FileOut.share(this, uri, name)
        else toast("Saved to Downloads/TS Agent")
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 52 || res != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: throw Exception("cannot open")
            val small = if (maxOf(bmp.width, bmp.height) > 1024) {
                val f = 1024f / maxOf(bmp.width, bmp.height)
                Bitmap.createScaledBitmap(bmp, (bmp.width * f).toInt().coerceAtLeast(1), (bmp.height * f).toInt().coerceAtLeast(1), true)
            } else bmp
            photo = ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
            status.text = "Photo added. It will be the main subject."
        } catch (e: Exception) { status.text = "Could not open the photo." }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun section(s: String) = text(s, 13f, ink, true).apply { setPadding(0, dp(18), 0, dp(8)) }
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun pill(label: String, fill: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 14f; setTextColor(ink); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply { setColor(fill); cornerRadius = dp(22).toFloat(); setStroke(dp(1), 0xFF374151.toInt()) }
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }
    private fun field(hint: String, value: String, lines: Int = 1) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(ink); setHintTextColor(0xFF6B7280.toInt()); textSize = 15f; minLines = lines
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply { setColor(card); cornerRadius = dp(16).toFloat(); setStroke(dp(1), 0xFF374151.toInt()) }
    }
    /** A frame that shows its children on top of each other (used for the preview). */
    private class FrameLayout2(ctx: Context) : android.widget.FrameLayout(ctx)
}
