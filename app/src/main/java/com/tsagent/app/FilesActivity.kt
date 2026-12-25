package com.tsagent.app

import android.app.Activity
import android.content.ContentUris
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Files app: everything TS Agent has saved to Downloads/TS Agent (documents, PDFs, clips, backups, recordings). Tap to share. */
class FilesActivity : Activity() {
    private class F(val uri: android.net.Uri, val name: String, val size: Long, val mime: String)
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(AppUi.dp(this@FilesActivity, 16), AppUi.dp(this@FilesActivity, 16), AppUi.dp(this@FilesActivity, 16), AppUi.dp(this@FilesActivity, 28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "FILES", "Everything TS Agent saved to Downloads/TS Agent", { finish() }))
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(list)
        load()
    }

    private fun load() {
        list.removeAllViews()
        val files = ArrayList<F>()
        if (Build.VERSION.SDK_INT >= 29) {
            val coll = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            contentResolver.query(coll, arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME, MediaStore.Downloads.SIZE, MediaStore.Downloads.MIME_TYPE, MediaStore.Downloads.RELATIVE_PATH),
                "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?", arrayOf("%TS Agent%"), "${MediaStore.Downloads.DATE_ADDED} DESC")?.use { c ->
                while (c.moveToNext()) files += F(ContentUris.withAppendedId(coll, c.getLong(0)), c.getString(1) ?: "file", c.getLong(2), c.getString(3) ?: "*/*")
            }
        }
        if (files.isEmpty()) list.addView(TextView(this).apply { text = "No files yet. Create a document, a PDF, a video or a backup and it will appear here."; setTextColor(Theme.DIM); textSize = 13f })
        for (f in files) {
            list.addView(TextView(this).apply {
                text = f.name + "\n" + "%.1f KB".format(f.size / 1024.0)
                textSize = 14f; setTextColor(Theme.TX); setPadding(AppUi.dp(this@FilesActivity, 14), AppUi.dp(this@FilesActivity, 12), AppUi.dp(this@FilesActivity, 14), AppUi.dp(this@FilesActivity, 12))
                background = AppUi.card(this@FilesActivity)
                setOnClickListener { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(f.mime).putExtra(Intent.EXTRA_STREAM, f.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share")) }
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = AppUi.dp(this@FilesActivity, 8) })
        }
    }
}
