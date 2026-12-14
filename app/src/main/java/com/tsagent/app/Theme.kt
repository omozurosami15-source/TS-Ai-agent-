package com.tsagent.app

import android.content.Context

/**
 * One place for the colours. Dark (default) keeps the green-black look. Light is a clean grey-white with darker accents.
 * Switch in Profile > Appearance > Theme. Pages read these values when they are drawn.
 */
object Theme {
    @Volatile var light = false

    fun init(ctx: Context) {
        light = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE).getBoolean("theme_light", false)
    }

    fun toggle(ctx: Context) {
        val on = !light
        ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE).edit().putBoolean("theme_light", on).apply()
        light = on
    }

    val G: Int get() = if (light) 0xFF00875A.toInt() else 0xFF00FF9C.toInt()   // green accent
    val C: Int get() = if (light) 0xFF0577A8.toInt() else 0xFF00E5FF.toInt()   // cyan
    val M: Int get() = if (light) 0xFFB0177F.toInt() else 0xFFFF2BD6.toInt()   // magenta
    val A: Int get() = if (light) 0xFFB36B00.toInt() else 0xFFFFB02E.toInt()   // amber
    val RED: Int get() = if (light) 0xFFC81E3A.toInt() else 0xFFFF3B5C.toInt()
    val BG: Int get() = if (light) 0xFFF4F7F5.toInt() else 0xFF020604.toInt()  // page background
    val DIM: Int get() = if (light) 0xFF4D6B5C.toInt() else 0xFF6FBF9A.toInt()
    val PANEL: Int get() = if (light) 0xFFFFFFFF.toInt() else 0xFF06150F.toInt()   // card fill
    val TX: Int get() = if (light) 0xFF0F1F17.toInt() else 0xFFD4FFE8.toInt()  // main text
}
