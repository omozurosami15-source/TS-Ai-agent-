package com.tsagent.app

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.ByteArrayOutputStream

/** Document scanner: take a photo of each page with the phone camera, then save all pages as one PDF in Downloads/TS Agent. */
class DocumentScannerActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var status: TextView
    private val pages = mutableListOf<Uri>()
    private var pending: Uri? = null
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val camera = 651

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Document Scanner", "কাগজের প্রতিটা পাতার ছবি তুলুন, শেষে একটা PDF হবে।", { finish() }))
        col.addView(AppUi.solid(this, "Take page (camera)") { takePage() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Make PDF (${pages.size} pages)", Theme.C) { makePdf() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Delete all pages", Theme.RED) { pages.clear(); show() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        status = TextView(this).apply { textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, 0) }
        status.text = "এখন ${pages.size} টা পাতা আছে। নতুন পাতা যোগ করতে ক্যামেরা চাপুন।"
        col.addView(status)
    }

    private fun takePage() {
        val v = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "scan-${System.currentTimeMillis()}.jpg"); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg") }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return
        pending = uri
        startActivityForResult(Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, uri), camera)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != camera) return
        val u = pending ?: return
        if (res == RESULT_OK) pages.add(u) else contentResolver.delete(u, null, null)
        pending = null
        show()
    }

    private fun makePdf() {
        if (pages.isEmpty()) { status.text = "আগে একটা পাতা তুলুন।"; return }
        status.text = "PDF বানানো হচ্ছে..."
        Thread {
            try {
                val pdf = PdfDocument()
                for (u in pages) {
                    val bmp = contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) } ?: continue
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pdf.pages.size + 1).create())
                    page.canvas.drawColor(Color.WHITE)
                    page.canvas.drawBitmap(bmp, 0f, 0f, null)
                    pdf.finishPage(page)
                }
                val out = ByteArrayOutputStream(); pdf.writeTo(out); pdf.close()
                val name = "scan-${System.currentTimeMillis() / 1000}.pdf"
                FileOut.save(this, name, out.toByteArray())
                runOnUiThread { status.text = "PDF হয়েছে (${pages.size} পাতা)। Downloads/TS Agent-এ আছে: $name" }
            } catch (e: Exception) { runOnUiThread { status.text = "হয়নি: " + (e.message ?: "") } }
        }.start()
    }
}
