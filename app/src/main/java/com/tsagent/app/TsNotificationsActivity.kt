package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.text.format.DateFormat
import java.util.Date

/** TS Chat notifications: the latest messages you received, newest first. */
class TsNotificationsActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply {
            background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF0A1F36.toInt(), 0xFF03080D.toInt(), 0xFF020408.toInt()))
            addView(col)
        })
        col.addView(AppUi.header(this, "Notifications", "TS Chat-এ পাওয়া সাম্প্রতিক মেসেজ।", { finish() }))
        val items = TsChatStore.inbox(this).asReversed()
        if (items.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো নতুন মেসেজ নেই।"; textSize = 13f; setTextColor(Theme.DIM); gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0) })
        for (o in items) col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(10), dp(14), dp(10))
            background = AppUi.card(this@TsNotificationsActivity, radius = 16)
            addView(TextView(this@TsNotificationsActivity).apply { text = o.optString("from"); textSize = 12f; setTextColor(Theme.C) })
            addView(TextView(this@TsNotificationsActivity).apply { text = o.optString("text"); textSize = 14f; setTextColor(Theme.TX); setPadding(0, dp(4), 0, dp(4)) })
            addView(TextView(this@TsNotificationsActivity).apply { text = DateFormat.format("d MMM, h:mm a", Date(o.optLong("t"))).toString(); textSize = 11f; setTextColor(Theme.DIM) })
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }
}
