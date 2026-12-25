package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Simple guide: every feature in plain words, grouped. A button opens the feature. */
class SimpleGuideActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "সহজ গাইড", "কোন ফিচার কী করে, আর কীভাবে খুলবেন।", { finish() }))
        var group = ""
        for (it in SimpleGuide.items) {
            if (it.group != group) {
                group = it.group
                col.addView(TextView(this).apply { text = group; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
            }
            col.addView(TextView(this).apply { text = it.title + "\n" + it.what; textSize = 13f; setTextColor(Theme.TX); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(8), dp(12), dp(8)); background = AppUi.card(this@SimpleGuideActivity, radius = 12) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
            col.addView(AppUi.button(this, "খুলুন", Theme.G) {
                val r = ChatRouter.tryOpen(this, it.openWord)
                if (r != null) Toast.makeText(this, r, Toast.LENGTH_SHORT).show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })
        }
    }
}
