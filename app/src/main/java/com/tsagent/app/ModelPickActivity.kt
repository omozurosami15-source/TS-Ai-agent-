package com.tsagent.app

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.URL

/**
 * Pick the coding model. The cards are shown by default, like the design (names and style, no brand logos).
 * A model works only when its API key is set on the website; otherwise its card says "API দরকার".
 * The chosen model is the only API used for that job; no other API is tried.
 */
class ModelPickActivity : Activity() {
    private lateinit var col: LinearLayout
    private var ready: Set<String> = emptySet()
    private var status = "মডেলের অবস্থা দেখা হচ্ছে..."
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun prefs() = Profiles.prefs(this)

    /** The default list, shown even before any API is connected. id must match models_config.php. */
    private val defaults = listOf(
        Triple("gpt-5.5-pro", "GPT-5.5-Pro", "OpenAI"),
        Triple("gpt-5.3-codex", "GPT-5.3-Codex", "OpenAI"),
        Triple("gpt-5.4-pro", "GPT-5.4-Pro", "OpenAI"),
        Triple("claude-opus-5.5", "Claude-Opus-5.5", "Anthropic"),
        Triple("claude-fable-5.2", "Claude-Fable-5.2", "Anthropic"),
        Triple("gemini-3-flash", "Gemini-3-Flash", "Google"),
        Triple("gpt-5.4-nano", "GPT-5.4-Nano", "OpenAI"),
        Triple("gpt-4o-mini", "GPT-4o-mini", "OpenAI")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
        Thread {
            try {
                val text = URL(Config.AUTH_BASE + "/models.php").openStream().bufferedReader().use { it.readText() }
                val arr = JSONObject(text).getJSONArray("models")
                ready = (0 until arr.length()).map { arr.getJSONObject(it).optString("id") }.toSet()
                status = "API যুক্ত মডেল 'তৈরি' দেখাবে। বাকিগুলোতে API দিলে চালু হবে।"
            } catch (e: Exception) { status = "ওয়েবসাইট না পাওয়া গেলে সব মডেল 'API দরকার' দেখাবে।" }
            runOnUiThread { show() }
        }.start()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "মডেল বাছাই", "কোডিংয়ের আগে মডেল বেছে নিন। বেছে নেওয়া মডেলের নিজের API-তেই কাজ হবে।", { finish() }))
        val current = prefs().getString("code_model_id", "") ?: ""
        val grid = GridLayout(this).apply { columnCount = 2 }
        for ((id, name, provider) in defaults) {
            val isReady = id in ready
            val on = id == current
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(10), dp(14), dp(10), dp(14))
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(0xFF0B1B2E.toInt(), 0xFF1B0F33.toInt())).apply { setStroke(dp(2), if (on) Theme.C else Theme.G); cornerRadius = dp(22).toFloat() }
                setOnClickListener {
                    prefs().edit().putString("code_model_id", id).apply()
                    Toast.makeText(this@ModelPickActivity, if (isReady) "$name বেছে নেওয়া হয়েছে।" else "$name বেছে নেওয়া হয়েছে। চালু করতে ওয়েবসাইটে API key দিন।", Toast.LENGTH_LONG).show()
                    show()
                }
            }
            // the model's own photo (from the user's photo pack), in a round glossy frame
            tile.addView(android.widget.ImageView(this).apply {
                scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                val bmp = try { assets.open("models/$id.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
                if (bmp != null) setImageBitmap(bmp)
                background = Glow.wrap(GradientDrawable().apply { shape = GradientDrawable.OVAL; setStroke(dp(3), Theme.C); setColor(0x33000000) }, Theme.C)
                clipToOutline = true
            }, LinearLayout.LayoutParams(dp(64), dp(64)))
            tile.addView(TextView(this).apply { text = name; textSize = 13f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(8), 0, 0) })
            tile.addView(TextView(this).apply { text = provider; textSize = 11f; setTextColor(Theme.DIM); gravity = Gravity.CENTER })
            tile.addView(TextView(this).apply {
                text = when { on && isReady -> "বেছে নেওয়া · তৈরি"; isReady -> "তৈরি"; on -> "বেছে নেওয়া · API দরকার"; else -> "API দরকার" }
                textSize = 10f; setTextColor(if (isReady) Theme.G else Theme.A); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0)
            })
            grid.addView(tile, GridLayout.LayoutParams().apply { width = dp(160); height = dp(190); setMargins(dp(6), dp(6), dp(6), dp(6)) })
        }
        col.addView(grid)
        col.addView(TextView(this).apply { text = status; textSize = 12f; setTextColor(Theme.DIM); gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) })
    }
}
