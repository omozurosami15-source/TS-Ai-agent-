package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.DecodeHintType
import com.google.zxing.BarcodeFormat

/** QR scanner: point the back camera at a QR code or barcode. Shows the text, with COPY and OPEN for links. */
class QrScannerActivity : Activity() {
    private lateinit var preview: TextureView
    private lateinit var resultBox: LinearLayout
    private lateinit var status: TextView
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var reader: ImageReader? = null
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    @Volatile private var busy = false
    @Volatile private var found = false
    private var previewSize: android.util.Size? = null
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(20)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "QR SCANNER", "Point the camera at a QR code or a barcode.", { finish() }))
        preview = TextureView(this).apply { surfaceTextureListener = listener }
        col.addView(preview, LinearLayout.LayoutParams(-1, dp(340)))
        status = TextView(this).apply { textSize = 13f; setTextColor(Theme.DIM); gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10)) }
        col.addView(status)
        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(resultBox)
        thread = HandlerThread("qr").also { it.start() }
        handler = Handler(thread!!.looper)
    }

    override fun onResume() {
        super.onResume()
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.CAMERA), 91); return
        }
        if (preview.isAvailable) openCamera()
    }

    override fun onPause() { closeCamera(); super.onPause() }

    override fun onDestroy() { thread?.quitSafely(); super.onDestroy() }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 91 && res.firstOrNull() == PackageManager.PERMISSION_GRANTED) { if (preview.isAvailable) openCamera() }
        else status.text = "Camera permission is needed to scan."
    }

    private val listener = object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) { if (checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) openCamera() }
        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { closeCamera(); return true }
        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
    }

    private fun openCamera() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK }
            ?: run { status.text = "No back camera found."; return }
        val map = cm.getCameraCharacteristics(id).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val size = map?.getOutputSizes(ImageFormat.YUV_420_888)?.filter { it.width <= 1280 }?.maxByOrNull { it.width * it.height } ?: android.util.Size(640, 480)
        previewSize = size
        reader = ImageReader.newInstance(size.width, size.height, ImageFormat.YUV_420_888, 2).also { it.setOnImageAvailableListener(imageListener, handler) }
        try {
            cm.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(cam: CameraDevice) { device = cam; startSession() }
                override fun onDisconnected(cam: CameraDevice) { cam.close() }
                override fun onError(cam: CameraDevice, error: Int) { cam.close(); status.text = "Camera error $error" }
            }, handler)
        } catch (e: SecurityException) { status.text = "Camera permission is needed." }
    }

    private fun startSession() {
        val cam = device ?: return
        val st = preview.surfaceTexture ?: return
        val sz = previewSize ?: return
        st.setDefaultBufferSize(sz.width, sz.height)
        val previewSurface = Surface(st)
        val readerSurface = reader?.surface ?: return
        cam.createCaptureSession(listOf(previewSurface, readerSurface), object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(s: CameraCaptureSession) {
                session = s
                val req = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                    addTarget(previewSurface); addTarget(readerSurface)
                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                }
                s.setRepeatingRequest(req.build(), null, handler)
                runOnUiThread { status.text = "Scanning..." }
            }
            override fun onConfigureFailed(s: CameraCaptureSession) { runOnUiThread { status.text = "Could not start the camera." } }
        }, handler)
    }

    private val imageListener = ImageReader.OnImageAvailableListener { r ->
        val image = r.acquireLatestImage() ?: return@OnImageAvailableListener
        try {
            if (busy || found) return@OnImageAvailableListener
            busy = true
            val plane = image.planes[0]
            val buf = plane.buffer
            val w = image.width; val h = image.height
            val rowStride = plane.rowStride
            val data = ByteArray(w * h)
            for (y in 0 until h) buf.get(data, 0, 0).also { buf.position(y * rowStride); buf.get(data, y * w, w) }
            buf.rewind()
            val text = decode(data, w, h)
            if (text != null && !found) { found = true; runOnUiThread { showResult(text) } }
        } catch (e: Exception) {
        } finally {
            busy = false
            image.close()
        }
    }

    /** Decodes the luminance (grey) image. Returns the text, or null when no code is in view. */
    private fun decode(data: ByteArray, w: Int, h: Int): String? {
        return try {
            val source = PlanarYUVLuminanceSource(data, w, h, 0, 0, w, h, false)
            val hints = mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE, BarcodeFormat.CODE_128, BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A))
            MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), hints).text
        } catch (e: Exception) { null }
    }

    private fun showResult(text: String) {
        closeCamera()
        status.text = "Found a code."
        resultBox.removeAllViews()
        resultBox.addView(TextView(this).apply {
            this.text = text; textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@QrScannerActivity)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(AppUi.button(this, "COPY", Theme.C) {
            (getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("qr", text))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        if (text.startsWith("http://") || text.startsWith("https://")) row.addView(AppUi.button(this, "OPEN LINK", Theme.G) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(text)))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        resultBox.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        resultBox.addView(AppUi.button(this, "SCAN AGAIN", Theme.G) { found = false; status.text = "Scanning..."; resultBox.removeAllViews(); if (preview.isAvailable) openCamera() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
    }

    private fun closeCamera() {
        try { session?.close() } catch (e: Exception) { }
        try { device?.close() } catch (e: Exception) { }
        try { reader?.close() } catch (e: Exception) { }
        session = null; device = null; reader = null
    }
}
