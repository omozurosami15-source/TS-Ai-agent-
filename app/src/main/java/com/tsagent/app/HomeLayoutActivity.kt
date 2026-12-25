package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Custom home: choose which buttons show in the home side menu. HOME always stays. Saved on this phone. */
class HomeLayoutActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Custom Home", "হোমের মেনুতে কোন বাটন দেখাবে তা বেছে নিন।", { finish() }))
        for ((id, label) in HomeLayout.items) {
            col.addView(AppUi.toggle(this, label, HomeLayout.isShown(this, id)) { next ->
                HomeLayout.setShown(this, id, next); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        col.addView(TextView(this).apply { text = "বদলানোর পর হোম খুললে নতুন সাজানো দেখা যাবে।"; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, 0) })
    }
}

object HomeLayout {
    /** The side-menu buttons the owner can hide (HOME is always shown). */
    val items = listOf("VOICE" to "VOICE MODE", "ACADEMY" to "LEARNING ACADEMY", "AITOOLS" to "AI TOOLS", "HISTORY" to "HISTORY", "PROFILE" to "PROFILE")
    private const val KEY = "home_hidden"

    fun isShown(ctx: android.content.Context, id: String): Boolean = id !in (Profiles.prefs(ctx).getStringSet(KEY, emptySet()) ?: emptySet())

    fun setShown(ctx: android.content.Context, id: String, shown: Boolean) {
        val s = (Profiles.prefs(ctx).getStringSet(KEY, emptySet()) ?: emptySet()).toMutableSet()
        if (shown) s.remove(id) else s.add(id)
        Profiles.prefs(ctx).edit().putStringSet(KEY, s).apply()
    }
}
