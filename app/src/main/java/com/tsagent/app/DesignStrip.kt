package com.tsagent.app

import android.app.Activity
import android.graphics.BitmapFactory
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout

/** A row of sample design photos (the style choices), glossy frames, tap to choose. */
object DesignStrip {
    fun build(a: Activity, files: List<String>, onPick: (String) -> Unit): View {
        val row = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL }
        val d = a.resources.displayMetrics.density
        for (f in files) {
            row.addView(ImageView(a).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                val bmp = try { a.assets.open("designs/$f").use { BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
                if (bmp != null) setImageBitmap(bmp)
                background = Glow.wrap(android.graphics.drawable.GradientDrawable().apply { setColor(0x33000000); setStroke((2 * d).toInt(), Theme.G); cornerRadius = 14 * d }, Theme.G)
                clipToOutline = true
                setOnClickListener { onPick(f) }
            }, LinearLayout.LayoutParams((120 * d).toInt(), (100 * d).toInt()).apply { rightMargin = (10 * d).toInt() })
        }
        return HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false; addView(row) }
    }
}
