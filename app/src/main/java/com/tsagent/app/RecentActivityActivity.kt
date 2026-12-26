package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.text.format.DateFormat
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Date

/** Recent activity: what you opened recently, newest first. You can clear it. */
class RecentActivityActivity : Activity() {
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
        col.addView(AppUi.header(this, "Recent Activity", "সাম্প্রতিক কাজ ও পেজ। শুধু এই ফোনে থাকে।", { finish() }))
        val items = RecentLog.items(this)
        if (items.isEmpty()) {
            col.addView(TextView(this).apply { text = "এখনো কিছু খোলা হয়নি।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(18), 0, 0) })
            return
        }
        for (o in items) col.addView(TextView(this).apply {
            text = o.optString("n") + "\n" + DateFormat.format("d MMM yyyy, h:mm a", Date(o.optLong("t")))
            textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(10), dp(14), dp(10))
            background = AppUi.card(this@RecentActivityActivity, radius = 14)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "Clear history", Theme.RED) { RecentLog.clear(this); show() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
    }
}
