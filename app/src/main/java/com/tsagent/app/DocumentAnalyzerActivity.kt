package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.ByteArrayOutputStream
import java.io.File

/** AI Document Analyzer: the first 3 pages of a PDF are shown to the AI (as pictures), which answers your question in Bangla. */
class DocumentAnalyzerActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var question: EditText
    private lateinit var answer: TextView
    private var pdfFile: File? = null
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val pick = 661

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "AI Document Analyzer", "PDF-এর প্রথম ৩ পাতা AI দেখবে, আর আপনার প্রশ্নের উত্তর দেবে।", { finish() }))
        col.addView(AppUi.button(this, "PDF বাছাই করো", Theme.C) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"), pick)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        question = EditText(this).apply { hint = "প্রশ্ন (যেমন এই নথির সারাংশ দাও)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 2; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@DocumentAnalyzerActivity, radius = 16) }
        col.addView(question, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "উত্তর দাও") { ask() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        answer = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(0, dp(14), 0, 0) }
        col.addView(answer)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != pick || res != RESULT_OK || data?.data == null) return
        Thread {
            try {
                val f = File(cacheDir, "analyze.pdf")
                contentResolver.openInputStream(data.data!!)?.use { i -> f.outputStream().use { i.copyTo(it) } }
                pdfFile = f
                runOnUiThread { answer.text = "PDF নেওয়া হয়েছে। প্রশ্ন লিখে 'উত্তর দাও' চাপুন।" }
            } catch (e: Exception) { runOnUiThread { answer.text = "PDF পড়া যায়নি: " + (e.message ?: "") } }
        }.start()
    }

    private fun ask() {
        val f = pdfFile ?: run { answer.text = "আগে একটা PDF বাছাই করুন।"; return }
        val q = question.text.toString().trim().ifEmpty { "এই নথির মূল বিষয় কী? সংক্ষেপে বলো।" }
        answer.text = "পাতা পড়া হচ্ছে ও উত্তর তৈরি হচ্ছে..."
        Thread {
            try {
                val pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                val n = minOf(3, renderer.pageCount)
                val parts = StringBuilder()
                for (i in 0 until n) {
                    val pg = renderer.openPage(i)
                    val bmp = Bitmap.createBitmap(pg.width * 2, pg.height * 2, Bitmap.Config.ARGB_8888)
                    Canvas(bmp).drawColor(Color.WHITE)
                    pg.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    pg.close()
                    val bos = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, 85, bos)
                    parts.append("পাতা ${i + 1}:\n").append(Eyes.image(this, bos.toByteArray(), q)).append("\n\n")
                }
                renderer.close(); pfd.close()
                runOnUiThread { answer.text = parts.toString().trim() }
            } catch (e: Exception) { runOnUiThread { answer.text = "হয়নি: " + (e.message ?: "") } }
        }.start()
    }
}
