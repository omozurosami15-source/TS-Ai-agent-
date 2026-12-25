package com.tsagent.app

import android.graphics.Typeface
import android.widget.TextView

/** One text style for the whole app: a clean sans-serif body, bold titles, monospace only for code. Colours follow the theme. */
object Typo {
    fun body(tv: TextView, size: Float = 15f) {
        tv.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        tv.textSize = size
        tv.setLineSpacing(0f, 1.35f)
        tv.setTextColor(Theme.TX)
    }

    fun title(tv: TextView, size: Float = 18f) {
        tv.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        tv.textSize = size
        tv.setTextColor(Theme.TX)
    }

    fun code(tv: TextView, size: Float = 13f) {
        tv.typeface = Typeface.MONOSPACE
        tv.textSize = size
        tv.setTextColor(Theme.TX)
    }
}
