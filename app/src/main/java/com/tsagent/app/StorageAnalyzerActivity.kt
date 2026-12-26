package com.tsagent.app

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Storage analyzer: how much space photos, videos, audio and downloads take, and the 10 biggest files. Read-only. */
class StorageAnalyzerActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val askCode = 613

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun perms(): Array<String> = if (Build.VERSION.SDK_INT >= 33)
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
    else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    private fun granted(): Boolean = perms().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    override fun onRequestPermissionsResult(code: Int, p: Array<String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r)
        if (code == askCode) show()
    }

    private fun mb(bytes: Long) = "%.1f MB".format(bytes / 1048576.0)

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Storage Analyzer", "ফোনের জায়গা কোথায় বেশি তা দেখায়। কিছু মোছে না।", { finish() }))
        if (!granted()) {
            col.addView(TextView(this).apply { text = "ফাইলের আকার দেখতে ফোনের ছবি, ভিডিও ও অডিওর অনুমতি দিন।"; textSize = 14f; setTextColor(Theme.TX); setPadding(0, dp(12), 0, dp(8)) })
            col.addView(AppUi.solid(this, "Grant permission") { requestPermissions(perms(), askCode) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            return
        }
        val coll = listOf("ছবি" to MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "ভিডিও" to MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "অডিও" to MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        var total = 0L
        val biggest = mutableListOf<Pair<String, Long>>()
        for ((label, uri) in coll) {
            var sum = 0L; var count = 0
            contentResolver.query(uri, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE), null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val size = c.getLong(2); sum += size; count++
                    biggest += (label + ": " + (c.getString(1) ?: "")) to size
                }
            }
            total += sum
            col.addView(TextView(this).apply { text = "$label  ·  $count টা  ·  ${mb(sum)}"; textSize = 15f; setTextColor(Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@StorageAnalyzerActivity, radius = 14) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        col.addView(TextView(this).apply { text = "মোট (ছবি, ভিডিও, অডিও): ${mb(total)}"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(6)) })
        col.addView(TextView(this).apply { text = "সবচেয়ে বড় ১০টি ফাইল"; textSize = 14f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
        for ((name, size) in biggest.sortedByDescending { it.second }.take(10)) col.addView(TextView(this).apply {
            text = "$name  ·  ${mb(size)}"; textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8)); background = AppUi.card(this@StorageAnalyzerActivity, radius = 12)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
    }
}
