package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.MultiFormatWriter
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream

/** QR code and barcode: make one from text, or read one from a picture. Saves the image to Downloads/TS Agent. */
class CodesActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private lateinit var col: LinearLayout
    private var made: Bitmap? = null
    private var status = ""
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "QR & Barcode")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Qr & Barcode", "Neon tools for your phone.", { finish() }))
        col.addView(text("Make a QR code or barcode from text, or read one from a picture.", 12f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(10)) })
        val text = field("text or link to encode", "")
        col.addView(text)
        // the two tabs from the sheet: QR CODE (selected) and BARCODE
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.addView(AppUi.pill(this, "QR CODE", true) { make(text.text.toString(), BarcodeFormat.QR_CODE) }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(4), 0) })
        tabs.addView(AppUi.pill(this, "BARCODE", false) { make(text.text.toString(), BarcodeFormat.CODE_128) }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(tabs, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(solidBtn("GENERATE QR") { make(text.text.toString(), BarcodeFormat.QR_CODE) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        // the sheet's Download and Share row, under the code
        val shareRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        shareRow.addView(AppUi.button(this, "DOWNLOAD", green) { made?.let { save(it) } }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(6), 0) })
        shareRow.addView(AppUi.button(this, "SHARE", cyan) { made?.let { save(it) } }, LinearLayout.LayoutParams(0, -2, 1f))
        col.addView(shareRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        made?.let { b ->
            col.addView(ImageView(this).apply { setImageBitmap(b); setBackgroundColor(Color.WHITE); setPadding(dp(12), dp(12), dp(12), dp(12)) }, LinearLayout.LayoutParams(-1, dp(260)).apply { topMargin = dp(10) })
            col.addView(button("SAVE PNG TO DOWNLOADS", green) { save(b) })
        }
        col.addView(AppUi.button(this, "SCAN QR CODE", green) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 81)
        })
        if (status.isNotEmpty()) col.addView(card(status))
    }

    private fun make(content: String, format: BarcodeFormat) {
        if (content.isBlank()) { status = "Write the text first."; draw(); return }
        try {
            val size = if (format == BarcodeFormat.QR_CODE) 720 else 960
            val matrix = if (format == BarcodeFormat.QR_CODE)
                QRCodeWriter().encode(content, format, size, size, mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 1))
            else MultiFormatWriter().encode(content, format, size, size / 2, mapOf(EncodeHintType.MARGIN to 10))
            val w = matrix.width; val h = matrix.height
            val pixels = IntArray(w * h) { i -> if (matrix.get(i % w, i / w)) Color.BLACK else Color.WHITE }
            made = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
            status = if (format == BarcodeFormat.QR_CODE) "QR code ready." else "Barcode ready."
        } catch (e: Exception) { status = "Could not make it: " + (e.message ?: "") }
        draw()
    }

    private fun save(b: Bitmap) {
        val bos = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, bos)
        val uri = FileOut.save(this, "code-${System.currentTimeMillis() / 1000}.png", bos.toByteArray())
        Toast.makeText(this, if (uri == null) "Could not save" else "Saved to Downloads/TS Agent", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 81 || res != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: throw Exception("cannot open")
            val w = bmp.width; val h = bmp.height
            val px = IntArray(w * h); bmp.getPixels(px, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, px)
            val hints = mapOf(DecodeHintType.TRY_HARDER to true)
            val result = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), hints)
            status = "Found (${result.barcodeFormat}):\n${result.text}"
        } catch (e: Exception) { status = "No QR code or barcode found in this picture." }
        draw()
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(12).toFloat() }
    private fun card(s: String) = text(s, 13f, Color.WHITE).apply {
        background = box(green, Theme.PANEL); setPadding(dp(12), dp(10), dp(12), dp(10))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
    }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = box(color, Theme.PANEL)
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()); textSize = 14f
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = box(green, Theme.PANEL)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
    }

    /** The solid bright main button from the sheet. */
    private fun solidBtn(label: String, onTap: () -> Unit = {}): TextView = AppUi.solid(this, label) { onTap() }
}
