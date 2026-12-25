package com.tsagent.app

import android.content.Context

/**
 * One place for the colours. Dark (default) keeps the green-black look. Light is a clean grey-white with darker accents.
 * Switch in Profile > Appearance > Theme. Pages read these values when they are drawn.
 */
object Theme {
    @Volatile var light = false

    fun init(ctx: Context) {
        light = Profiles.prefs(ctx).getBoolean("theme_light", false)
        initStyle(ctx)
    }

    fun toggle(ctx: Context) {
        val on = !light
        Profiles.prefs(ctx).edit().putBoolean("theme_light", on).apply()
        light = on
    }

    /** Dark colour styles: 0 = cyan and magenta (default), 1 = violet and pink, 2 = gold and cyan. */
    /** Dark colour styles: 0 cyan, 1 violet, 2 gold, 3 GREEN (the reference screens, default). */
    val styleNames = listOf("CYAN", "VIOLET", "GOLD", "GREEN")
    @Volatile var style = 3

    fun initStyle(ctx: Context) {
        style = Profiles.prefs(ctx).getInt("theme_style", 3).coerceIn(0, 3)
    }

    fun nextStyle(ctx: Context) {
        style = (style + 1) % styleNames.size
        Profiles.prefs(ctx).edit().putInt("theme_style", style).apply()
    }

    val G: Int get() = if (light) 0xFF0B7FA8.toInt() else when (style) { 1 -> 0xFFB66DFF.toInt(); 2 -> 0xFFFFC857.toInt(); 3 -> 0xFF00FF9C.toInt(); else -> 0xFF3EE6FF.toInt() }
    val C: Int get() = if (light) 0xFF7A3FD6.toInt() else when (style) { 1 -> 0xFFFF7AD9.toInt(); 2 -> 0xFF3EE6FF.toInt(); 3 -> 0xFF00E5FF.toInt(); else -> 0xFFB66DFF.toInt() }
    val M: Int get() = if (light) 0xFFB0177F.toInt() else when (style) { 1 -> 0xFFFF3DA8.toInt(); 2 -> 0xFFFF9F43.toInt(); 3 -> 0xFF00E5A0.toInt(); else -> 0xFFFF3DA8.toInt() }
    val A: Int get() = if (light) 0xFFB36B00.toInt() else when (style) { 1 -> 0xFFFFC857.toInt(); 2 -> 0xFFFFC857.toInt(); else -> 0xFFFFB02E.toInt() }
    val RED: Int get() = if (light) 0xFFC81E3A.toInt() else 0xFFFF3B5C.toInt()
    val BG: Int get() = if (light) 0xFFF4F7FB.toInt() else if (style == 3) 0xFF03100A.toInt() else 0xFF07061A.toInt()  // page background
    val DIM: Int get() = if (light) 0xFF5A6486.toInt() else if (style == 3) 0xFF6FBF9A.toInt() else 0xFF8C9BD0.toInt()
    val PANEL: Int get() = if (light) 0xFFFFFFFF.toInt() else if (style == 3) 0xFF06150F.toInt() else 0xFF120F2E.toInt()   // card fill
    val TX: Int get() = if (light) 0xFF141A33.toInt() else if (style == 3) 0xFFD9FFE9.toInt() else 0xFFEAF4FF.toInt()  // main text
}
