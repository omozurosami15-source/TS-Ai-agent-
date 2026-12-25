package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

/** Video compressor: re-encodes a video to a smaller height (480 or 720) and saves it to Downloads/TS Agent. */
@UnstableApi
class VideoCompressActivity : Activity() {
    private lateinit var col: LinearLayout
    private var chosen: Uri? = null
    private var height = 480
    private var status = ""
    private val main = Handler(Looper.getMainLooper())
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Video compressor", "Make a video smaller. The original stays as it is.", { finish() }))
        col.addView(AppUi.button(this, if (chosen == null) "CHOOSE A VIDEO" else "VIDEO CHOSEN (tap to change)", Theme.C) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*"), 301)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (h in listOf(480, 720)) row.addView(AppUi.pill(this, "${h}p", height == h) { height = h; show() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), dp(10), dp(3), 0) })
        col.addView(row)
        col.addView(AppUi.button(this, "COMPRESS AND SAVE", Theme.G) { start() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        if (status.isNotEmpty()) col.addView(TextView(this).apply {
            text = status; textSize = 14f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setPadding(0, dp(14), 0, 0)
        })
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 301 || res != RESULT_OK) return
        chosen = data?.data; status = "Video chosen."; show()
    }

    private fun start() {
        val src = chosen ?: run { status = "Choose a video first."; show(); return }
        val out = File(cacheDir, "compressed-${System.currentTimeMillis()}.mp4")
        status = "Compressing... this can take a few minutes."; show()
        main.post {
            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    val name = "compressed-${System.currentTimeMillis() / 1000}.mp4"
                    Thread {
                        val saved = try { FileOut.save(this@VideoCompressActivity, name, out.readBytes()) != null } catch (e: Exception) { false }
                        out.delete()
                        main.post { status = if (saved) "Saved to Downloads/TS Agent ($name)." else "Could not save the file."; show() }
                    }.start()
                }
                override fun onError(composition: Composition, result: ExportResult, exception: ExportException) {
                    main.post { status = "Compression failed: " + (exception.message ?: ""); show() }
                }
            }
            val transformer = Transformer.Builder(this).addListener(listener).build()
            val effects = listOf(Presentation.createForHeight(height))
            val edited = EditedMediaItem.Builder(MediaItem.fromUri(src))
                .setEffects(androidx.media3.transformer.Effects(emptyList(), effects)).build()
            transformer.start(edited, out.absolutePath)
        }
    }
}
