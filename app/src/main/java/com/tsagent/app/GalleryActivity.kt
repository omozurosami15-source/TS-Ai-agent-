package com.tsagent.app

import android.app.Activity
import android.content.ContentUris
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.VideoView
import android.widget.MediaController

/** Gallery: all photos and videos on the phone, newest first, with a tab for each kind, a full view, and share. */
class GalleryActivity : Activity() {
    private class Item(val uri: Uri, val isVideo: Boolean, val added: Long)
    private var filter = "all"
    private lateinit var root: LinearLayout
    private lateinit var grid: GridLayout
    private lateinit var tabs: LinearLayout
    private var items: List<Item> = emptyList()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Theme.BG); setPadding(dp(12), dp(12), dp(12), dp(12)) }
        setContentView(root)
        root.addView(AppUi.header(this, "GALLERY", "Your photos and videos", { finish() }))
        tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, dp(8)) }
        root.addView(tabs)
        root.addView(ScrollView(this).apply { addView(GridLayout(this@GalleryActivity).also { grid = it }.apply { columnCount = 3 }) }, LinearLayout.LayoutParams(-1, 0, 1f))
        load()
        drawTabs()
        show()
    }

    private fun load() {
        val out = ArrayList<Item>()
        val imgs = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        contentResolver.query(imgs, arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_ADDED), null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
            while (c.moveToNext()) out += Item(ContentUris.withAppendedId(imgs, c.getLong(0)), false, c.getLong(1))
        }
        val vids = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        contentResolver.query(vids, arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DATE_ADDED), null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { c ->
            while (c.moveToNext()) out += Item(ContentUris.withAppendedId(vids, c.getLong(0)), true, c.getLong(1))
        }
        items = out.sortedByDescending { it.added }
    }

    private fun drawTabs() {
        tabs.removeAllViews()
        for ((k, label) in listOf("all" to "ALL", "photo" to "PHOTOS", "video" to "VIDEOS")) {
            tabs.addView(AppUi.pill(this, label, filter == k) { filter = k; drawTabs(); show() },
                LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
    }

    private fun show() {
        grid.removeAllViews()
        val list = items.filter { filter == "all" || (filter == "video") == it.isVideo }
        if (list.isEmpty()) grid.addView(TextView(this).apply { text = "Nothing here yet. Allow photo and video access."; setTextColor(Theme.DIM) })
        for (item in list.take(400)) {
            val img = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP; setBackgroundColor(Theme.PANEL)
                setImageBitmap(thumb(item))
                setOnClickListener { open(item) }
            }
            grid.addView(FrameLayout(this).apply { addView(img, FrameLayout.LayoutParams(-1, -1)); if (item.isVideo) addView(TextView(this@GalleryActivity).apply { text = "VIDEO"; textSize = 9f; setTextColor(Color.WHITE); setBackgroundColor(0x99000000.toInt()); setPadding(dp(4), dp(2), dp(4), dp(2)) }, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START)) },
                GridLayout.LayoutParams().apply { width = dp(108); height = dp(108); setMargins(dp(2), dp(2), dp(2), dp(2)) })
        }
    }

    private fun thumb(it: Item): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 29) contentResolver.loadThumbnail(it.uri, Size(240, 240), null)
        else if (it.isVideo) ThumbnailUtils.createVideoThumbnail(it.uri.toString(), MediaStore.Images.Thumbnails.MINI_KIND)
        else contentResolver.openInputStream(it.uri)?.use { s -> BitmapFactory.Options().apply { inSampleSize = 4 }.let { o -> BitmapFactory.decodeStream(s, null, o) } }
    } catch (e: Exception) { null }

    private var current: Item? = null

    private fun open(it: Item) {
        current = it
        root.removeAllViews()
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        top.addView(TextView(this).apply { text = "‹ BACK"; setTextColor(Theme.G); textSize = 14f; setPadding(0, dp(8), dp(12), dp(8)); setOnClickListener { recreate() } })
        top.addView(TextView(this).apply { text = "SHARE"; setTextColor(Theme.C); textSize = 14f; setPadding(dp(12), dp(8), 0, dp(8)); setOnClickListener { current?.let { c -> share(c) } } }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(top)
        if (it.isVideo) {
            val vv = VideoView(this)
            vv.setMediaController(MediaController(this).also { m -> m.setAnchorView(vv) })
            vv.setVideoURI(it.uri); vv.requestFocus(); vv.start()
            root.addView(vv, LinearLayout.LayoutParams(-1, 0, 1f))
        } else {
            root.addView(ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageURI(it.uri) }, LinearLayout.LayoutParams(-1, 0, 1f))
        }
    }

    private fun share(it: Item) {
        val mime = if (it.isVideo) "video/*" else "image/*"
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, it.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share"))
    }
}
