package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * PDF tools, built into Android (no extra library, no internet):
 * make a PDF from photos or a scanned page, and look at the first page of a PDF.
 */
class PdfToolsActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var status: TextView
    private lateinit var preview: ImageView
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val pickPhotos = 611
    private val pickPdf = 612

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "PDF Tools", "ছবি থেকে PDF বানান, অথবা PDF-এর প্রথম পাতা দেখুন। ফোনেই হয়।", { finish() }))
        col.addView(AppUi.solid(this, "Make PDF from chosen photos") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), pickPhotos)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Open PDF and see the first page", Theme.C) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"), pickPdf)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        status = TextView(this).apply { textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, dp(8)) }
        col.addView(status)
        preview = ImageView(this).apply { adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER }
        col.addView(preview, LinearLayout.LayoutParams(-1, -2))
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (res != RESULT_OK || data == null) return
        Thread {
            try {
                when (req) {
                    pickPhotos -> {
                        val uris = mutableListOf<Uri>()
                        data.clipData?.let { for (i in 0 until it.itemCount) uris += it.getItemAt(i).uri }
                        data.data?.let { uris += it }
                        val pdf = PdfDocument()
                        for (u in uris) {
                            val bmp = contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) } ?: continue
                            val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, pdf.pages.size + 1).create()
                            val page = pdf.startPage(info)
                            page.canvas.drawColor(Color.WHITE)
                            page.canvas.drawBitmap(bmp, 0f, 0f, null)
                            pdf.finishPage(page)
                        }
                        val out = ByteArrayOutputStream(); pdf.writeTo(out); pdf.close()
                        val name = "photos-${System.currentTimeMillis() / 1000}.pdf"
                        FileOut.save(this, name, out.toByteArray())
                        runOnUiThread { status.text = "PDF বানানো হয়েছে (${uris.size} পাতা)। Downloads/TS Agent-এ আছে: $name" }
                    }
                    pickPdf -> {
                        val tmp = File(cacheDir, "view.pdf")
                        contentResolver.openInputStream(data.data!!)?.use { i -> tmp.outputStream().use { i.copyTo(it) } }
                        val pfd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
                        val renderer = PdfRenderer(pfd)
                        val pages = renderer.pageCount
                        val pg = renderer.openPage(0)
                        val bmp = Bitmap.createBitmap(pg.width * 2, pg.height * 2, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        pg.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        pg.close(); renderer.close(); pfd.close()
                        runOnUiThread { status.text = "PDF-এ $pages টা পাতা। প্রথম পাতা:"; preview.setImageBitmap(bmp) }
                    }
                }
            } catch (e: Exception) { runOnUiThread { status.text = "হয়নি: " + (e.message ?: "ফাইলটি পড়া যায়নি") } }
        }.start()
    }
}
