package com.tsagent.app

import android.content.res.Resources
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable

/**
 * The glow of the sheet: a soft coloured halo just outside each neon border.
 * Used by every neon card, button and tile, so all pages share it.
 */
object Glow {
    fun wrap(base: GradientDrawable, color: Int): LayerDrawable {
        val d = Resources.getSystem().displayMetrics.density
        val halo = GradientDrawable().apply {
            setColor(0x00000000)
            setStroke((6 * d).toInt(), (0x55 shl 24) or (color and 0x00FFFFFF))
            cornerRadius = 18 * d
        }
        return LayerDrawable(arrayOf(halo, base))
    }
}
