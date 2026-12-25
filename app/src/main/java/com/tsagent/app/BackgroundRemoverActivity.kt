package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.io.ByteArrayOutputStream

/**
 * Background remover, on the phone (ML Kit, free, no internet, no API key).
 * Best for photos with a person in them. The result is a PNG with a transparent background, saved to Downloads/TS Agent.
 */
class BackgroundRemoverActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var status: TextView
    private lateinit var preview: ImageView
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val pick = 641

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "Background Remover", "ছবির পেছনের অংশ সরায়। মানুষের ছবিতে সবচেয়ে ভালো। ফোনেই হয়।", { finish() }))
        col.addView(AppUi.solid(this, "ছবি বাছাই করো") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), pick)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        status = TextView(this).apply { textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, dp(8)) }
        col.addView(status)
        preview = ImageView(this).apply { adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_CENTER }
        col.addView(preview, LinearLayout.LayoutParams(-1, -2))
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != pick || res != RESULT_OK || data?.data == null) return
        status.text = "ছবি থেকে পেছন সরানো হচ্ছে..."
        Thread {
            try {
                val bmp = contentResolver.openInputStream(data.data!!)?.use { BitmapFactory.decodeStream(it) } ?: throw Exception("ছবিটি পড়া যায়নি")
                val options = SelfieSegmenterOptions.Builder()
                    .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                    .build()
                val segmenter = Segmentation.getClient(options)
                segmenter.process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { mask ->
                        Thread {
                            try {
                                val w = mask.width; val h = mask.height
                                val buf = mask.buffer.order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
                                val px = IntArray(bmp.width * bmp.height)
                                bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                                val out = IntArray(bmp.width * bmp.height)
                                for (y in 0 until bmp.height) for (x in 0 until bmp.width) {
                                    val mx = (x * w / bmp.width).coerceIn(0, w - 1)
                                    val my = (y * h / bmp.height).coerceIn(0, h - 1)
                                    val conf = buf.get(my * w + mx).coerceIn(0f, 1f)
                                    val a = (conf * 255).toInt()
                                    out[y * bmp.width + x] = (a shl 24) or (px[y * bmp.width + x] and 0x00FFFFFF)
                                }
                                val result = Bitmap.createBitmap(out, bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
                                val bos = ByteArrayOutputStream(); result.compress(Bitmap.CompressFormat.PNG, 100, bos)
                                val name = "no-background-${System.currentTimeMillis() / 1000}.png"
                                FileOut.save(this, name, bos.toByteArray())
                                runOnUiThread { status.text = "হয়েছে। Downloads/TS Agent-এ আছে: $name"; preview.setImageBitmap(result) }
                            } catch (e: Exception) { runOnUiThread { status.text = "হয়নি: " + (e.message ?: "") } }
                        }.start()
                    }
                    .addOnFailureListener { runOnUiThread { status.text = "হয়নি: " + (it.message ?: "ছবি প্রসেস হয়নি") } }
            } catch (e: Exception) { runOnUiThread { status.text = "হয়নি: " + (e.message ?: "") } }
        }.start()
    }
}
