package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.nio.ByteBuffer

/** Audio cutter: pick a song, a voice note or a video, set the start and end in seconds, and save just that part as an M4A file. */
class AudioCutActivity : Activity() {
    private lateinit var col: LinearLayout
    private var chosen: Uri? = null
    private var status = ""
    private lateinit var from: EditText
    private lateinit var to: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Audio cutter", "Cut a part of a song, voice note or video (no re-encoding).", { finish() }))
        col.addView(AppUi.button(this, if (chosen == null) "CHOOSE AN AUDIO OR VIDEO" else "FILE CHOSEN (tap to change)", Theme.C) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 311)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        from = field("start, in seconds (e.g. 0)", "0")
        to = field("end, in seconds (e.g. 30)", "30")
        col.addView(from); col.addView(to)
        col.addView(AppUi.button(this, "CUT AND SAVE", Theme.G) { cut() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        if (status.isNotEmpty()) col.addView(TextView(this).apply { text = status; textSize = 14f; setTextColor(Theme.TX); setPadding(0, dp(14), 0, 0) })
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 311 || res != RESULT_OK) return
        chosen = data?.data; status = "File chosen."; show()
    }

    private fun cut() {
        val src = chosen ?: run { status = "Choose a file first."; show(); return }
        val a = from.text.toString().toDoubleOrNull() ?: 0.0
        val b = to.text.toString().toDoubleOrNull() ?: 0.0
        if (b <= a) { status = "The end must be after the start."; show(); return }
        status = "Cutting..."; show()
        Thread {
            val msg = try {
                val tmp = File(cacheDir, "cut-${System.currentTimeMillis()}.m4a")
                cutAudio(src, a, b, tmp)
                val name = "audio-cut-${System.currentTimeMillis() / 1000}.m4a"
                val ok = FileOut.save(this, name, tmp.readBytes()) != null
                tmp.delete()
                if (ok) "Saved to Downloads/TS Agent ($name)." else "Could not save the file."
            } catch (e: Exception) { "Cut failed: " + (e.message ?: "this file has no audio I can copy.") }
            runOnUiThread { status = msg; show() }
        }.start()
    }

    /** Copies only the audio track between two times. No re-encoding, so it is fast and keeps the quality. */
    private fun cutAudio(src: Uri, startSec: Double, endSec: Double, out: File) {
        val ex = MediaExtractor()
        ex.setDataSource(this, src, null)
        var track = -1
        for (i in 0 until ex.trackCount) {
            val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) { track = i; break }
        }
        if (track < 0) { ex.release(); throw Exception("no audio track") }
        ex.selectTrack(track)
        val fmt = ex.getTrackFormat(track)
        val mux = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val outTrack = mux.addTrack(fmt)
        val startUs = (startSec * 1_000_000).toLong()
        val endUs = (endSec * 1_000_000).toLong()
        ex.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        mux.start()
        val buf = ByteBuffer.allocate(1024 * 1024)
        val info = MediaCodec.BufferInfo()
        var base = -1L
        while (true) {
            val size = ex.readSampleData(buf, 0)
            if (size < 0) break
            val t = ex.sampleTime
            if (t > endUs) break
            if (t >= startUs) {
                if (base < 0) base = t
                info.offset = 0; info.size = size; info.presentationTimeUs = t - base
                info.flags = if ((ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                mux.writeSampleData(outTrack, buf, info)
            }
            ex.advance()
        }
        mux.stop(); mux.release(); ex.release()
    }

    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f
        setPadding(dp(14), dp(12), dp(14), dp(12)); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
    }
}
