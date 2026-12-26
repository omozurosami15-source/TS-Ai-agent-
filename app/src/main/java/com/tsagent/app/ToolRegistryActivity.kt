package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Tool registry: each phone tool, its category, permission level, and on or off. A tool that is off is never used. */
class ToolRegistryActivity : Activity() {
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
        col.addView(AppUi.header(this, "টুল তালিকা", "এজেন্ট কোন টুল ব্যবহার করতে পারবে। বন্ধ টুল কখনো ব্যবহার হবে না।", { finish() }))
        for (t in ToolRegistry.tools) {
            val on = ToolRegistry.enabled(this, t.id)
            col.addView(AppUi.toggle(this, "${t.name}  ·  ${t.category}  ·  permission: ${t.level}", on) { _ ->
                ToolRegistry.setEnabled(this, t.id, !on); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
    }
}
