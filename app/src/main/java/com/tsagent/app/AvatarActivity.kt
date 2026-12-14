package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream

/**
 * Avatar creator: pick a style, add a photo (or describe an idea), and the AI makes the avatar.
 * Uses the Gemini image model with the key in Settings. Results are saved to Downloads/TS Agent.
 */
class AvatarActivity : Activity() {
    private val purple = 0xFF8B3DFF.toInt()
    private val pink = 0xFFFF3DA8.toInt()
    private val panel = 0xFF141A33.toInt()
    private val bg = 0xFF0B0F24.toInt()
    private var photo: ByteArray? = null
    private var result: ByteArray? = null
    private var resultMime = "image/png"
    private var style: Style? = null
    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private lateinit var idea: EditText
    private lateinit var out: ImageView
    private lateinit var saveRow: LinearLayout
    private lateinit var styleTiles: GridLayout

    private class Style(val name: String, val prompt: String, val colors: IntArray)

    private val styles = listOf(
        Style("3D Cartoon", "as a cute 3D cartoon character, soft lighting, smooth render", intArrayOf(0xFF4A90E2.toInt(), 0xFF8E54E9.toInt())),
        Style("Anime", "as an anime character, clean line art, vibrant colors", intArrayOf(0xFFFF6A88.toInt(), 0xFF8E54E9.toInt())),
        Style("Realistic", "as a realistic, photo-quality portrait with natural light", intArrayOf(0xFF2C3E50.toInt(), 0xFF4CA1AF.toInt())),
        Style("Cartoon", "as a friendly cartoon illustration, bold outlines, bright colors", intArrayOf(0xFFF7971E.toInt(), 0xFFFFD200.toInt())),
        Style("Anime Girl", "as an anime girl with big expressive eyes and soft pastel colors", intArrayOf(0xFFFF9A9E.toInt(), 0xFFA18CD1.toInt())),
        Style("Fantasy", "as a fantasy hero with magical glowing light and ornate armor", intArrayOf(0xFF0F2027.toInt(), 0xFF2C5364.toInt())),
        Style("Gaming", "as a gamer avatar with neon lights and a futuristic style", intArrayOf(0xFF1A0B3D.toInt(), 0xFF7B2FF7.toInt())),
        Style("Super Hero", "as a super hero in a dynamic pose with a cape and city background", intArrayOf(0xFFCB2D3E.toInt(), 0xFFEF473A.toInt()))
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Entitlements.can(this, PlanRights.Feature.AI_TOOLS)) { finish(); return }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(28)) }

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(text("‹", 24f, Color.WHITE, true).apply { setOnClickListener { finish() } }, LinearLayout.LayoutParams(dp(36), dp(36)))
        top.addView(text("Avatar Generator", 20f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(top)
        col.addView(text("Upload a photo or describe an idea. Pick a style, and the AI makes your avatar.", 13f, 0xFFB8C2E0.toInt()).apply { setPadding(0, dp(2), 0, dp(14)) })

        // 1. the photo
        col.addView(section("1  Your photo (optional)"))
        val pick = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(12), dp(16), dp(12), dp(16)); background = card(purple, panel, 16) }
        preview = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; visibility = android.view.View.GONE }
        pick.addView(preview, LinearLayout.LayoutParams(dp(150), dp(150)))
        pick.addView(text("Tap to upload a photo", 14f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0) })
        pick.addView(text("JPG, PNG or WebP", 11f, 0xFF8B95B8.toInt()).apply { gravity = Gravity.CENTER })
        pick.setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 41) }
        col.addView(pick, LinearLayout.LayoutParams(-1, -2))

        // 2. the style
        col.addView(section("2  Choose a style"))
        styleTiles = GridLayout(this).apply { columnCount = 2 }
        for (s in styles) styleTiles.addView(tile(s), GridLayout.LayoutParams().apply { width = dp(160); height = dp(96); setMargins(dp(4), dp(4), dp(4), dp(4)) })
        col.addView(styleTiles)

        // 3. the idea
        col.addView(section("3  Describe it (optional)"))
        idea = EditText(this).apply {
            hint = "e.g. a smiling boy with a red scarf and headphones"; setTextColor(Color.WHITE); setHintTextColor(0xFF8B95B8.toInt())
            textSize = 14f; setPadding(dp(14), dp(12), dp(14), dp(12)); background = card(purple, panel, 14)
        }
        col.addView(idea, LinearLayout.LayoutParams(-1, -2))

        // 4. generate
        col.addView(TextView(this).apply {
            text = "Generate Avatar"; textSize = 16f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(purple, pink)).apply { cornerRadius = dp(28).toFloat() }
            setOnClickListener { generate() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        status = text("", 13f, 0xFFB8C2E0.toInt()).apply { setPadding(0, dp(10), 0, 0); gravity = Gravity.CENTER }
        col.addView(status)

        // 5. the result
        out = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER; visibility = android.view.View.GONE; background = card(purple, panel, 16); setPadding(dp(6), dp(6), dp(6), dp(6)) }
        col.addView(out, LinearLayout.LayoutParams(-1, dp(340)).apply { topMargin = dp(10) })
        saveRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; visibility = android.view.View.GONE }
        saveRow.addView(smallButton("SAVE") { save(false) }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        saveRow.addView(smallButton("SHARE") { save(true) }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(TextView(this).apply {
            text = "EDIT PHOTO (uses the idea box as the instruction, e.g. remove the background)"; textSize = 13f; setTextColor(Color.WHITE)
            setTypeface(typeface, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(12), dp(12), dp(12), dp(12))
            background = card(pink, panel, 14); setOnClickListener { editPhoto() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(saveRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        setContentView(ScrollView(this).apply { setBackgroundColor(bg); isFillViewport = true; addView(col) })
    }

    private fun tile(s: Style) = FrameLayout(this).apply {
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, s.colors).apply { cornerRadius = dp(14).toFloat() }
        addView(text(s.name, 13f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; setPadding(dp(6), dp(6), dp(6), dp(6)); setBackgroundColor(0x66000000)
        }, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setOnClickListener {
            style = if (style == s) null else s
            for (i in 0 until styleTiles.childCount) {
                val v = styleTiles.getChildAt(i)
                v.alpha = if (style == null || styles[i] == style) 1f else 0.45f
            }
            status.text = if (style == null) "" else "Style: ${s.name}"
        }
    }

    private fun generate() {
        val chosen = style
        val free = idea.text.toString().trim()
        if (chosen == null && free.isEmpty()) { status.text = "Choose a style or describe an idea first."; return }
        if (photo == null && free.isEmpty()) { status.text = "Add a photo, or describe the idea."; return }
        val base = "Create a ${chosen?.name ?: "creative"} avatar" + (if (chosen != null) " ${chosen.prompt}" else "") +
            (if (free.isNotEmpty()) ". Idea: $free" else "") + "."
        val prompt = base + " Keep the person's likeness when a photo is given. Family-friendly. No nudity, no violence, no text in the image."
        status.text = "Creating your avatar... this can take a minute."
        out.visibility = android.view.View.GONE; saveRow.visibility = android.view.View.GONE
        val p = photo
        Thread {
            try {
                val (bytes, mime) = Llm.generateImage(this, prompt, p)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                runOnUiThread {
                    result = bytes; resultMime = mime
                    out.setImageBitmap(bmp); out.visibility = android.view.View.VISIBLE
                    saveRow.visibility = android.view.View.VISIBLE
                    status.text = "Done. Save it or share it."
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = e.message ?: "Could not create the avatar." }
            }
        }.start()
    }

    private fun editPhoto() {
        val p = photo ?: return run { status.text = "Add a photo first." }
        val instruction = idea.text.toString().trim()
        if (instruction.isEmpty()) return run { status.text = "Write the change in the idea box, for example: remove the background." }
        status.text = "Editing your photo..."
        Thread {
            try {
                val (bytes, mime) = Llm.generateImage(this, "Edit this photo: $instruction. Keep the person's likeness. Family-friendly, no text in the image.", p)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                runOnUiThread {
                    result = bytes; resultMime = mime
                    out.setImageBitmap(bmp); out.visibility = android.view.View.VISIBLE
                    saveRow.visibility = android.view.View.VISIBLE
                    status.text = "Edited. Save it or share it."
                }
            } catch (e: Exception) { runOnUiThread { status.text = e.message ?: "Could not edit the photo." } }
        }.start()
    }

    private fun save(share: Boolean) {
        val bytes = result ?: return
        val ext = if (resultMime.contains("jpeg") || resultMime.contains("jpg")) "jpg" else "png"
        val name = "avatar-" + (System.currentTimeMillis() / 1000) + "." + ext
        val uri = FileOut.save(this, name, bytes)
        if (uri == null) { Toast.makeText(this, "Could not save the file", Toast.LENGTH_SHORT).show(); return }
        if (share && android.os.Build.VERSION.SDK_INT >= 29) FileOut.share(this, uri, name)
        else Toast.makeText(this, "Saved to Downloads/TS Agent", Toast.LENGTH_LONG).show()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 41 || res != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: throw Exception("cannot open the photo")
            val small = if (maxOf(bmp.width, bmp.height) > 1024) {
                val f = 1024f / maxOf(bmp.width, bmp.height)
                Bitmap.createScaledBitmap(bmp, (bmp.width * f).toInt().coerceAtLeast(1), (bmp.height * f).toInt().coerceAtLeast(1), true)
            } else bmp
            photo = ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
            preview.setImageBitmap(small); preview.visibility = android.view.View.VISIBLE
            status.text = "Photo added."
        } catch (e: Exception) { status.text = "Could not open the photo." }
    }

    private fun section(s: String) = text(s, 14f, Color.WHITE, true).apply { setPadding(0, dp(14), 0, dp(8)) }

    private fun smallButton(label: String, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(dp(10), dp(12), dp(10), dp(12))
        background = card(purple, panel, 12); setOnClickListener { onTap() }
    }

    private fun card(stroke: Int, fill: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(radiusDp).toFloat()
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
}
