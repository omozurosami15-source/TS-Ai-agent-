package com.tsagent.app

import android.app.AlertDialog
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Summary panel: the steps of the latest agent task, as a list, like the "Summary" view in the chat. */
object SummaryPanel {
    fun show(ctx: Context) {
        val last = TaskEngine.list(ctx).firstOrNull()
        val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(ctx, 18), dp(ctx, 14), dp(ctx, 18), dp(ctx, 18)) }
        if (last == null) {
            box.addView(TextView(ctx).apply { text = "এখনো কোনো কাজ হয়নি।"; setTextColor(Theme.DIM); textSize = 14f })
        } else {
            box.addView(TextView(ctx).apply {
                text = last.optString("goal") + "\n" + stateLabel(last.optString("state")) + "  ·  চেষ্টা: " + last.optInt("retries")
                setTextColor(Theme.TX); textSize = 14f; setPadding(0, 0, 0, dp(ctx, 10))
            })
            val ev = last.optJSONArray("events")
            if (ev != null) for (i in 0 until ev.length()) {
                val o = ev.getJSONObject(i)
                box.addView(TextView(ctx).apply {
                    text = "•  " + o.optString("text") + "\n     " + SimpleDateFormat("h:mm:ss a", Locale.US).format(Date(o.optLong("t")))
                    setTextColor(Theme.TX); textSize = 13f; setPadding(0, dp(ctx, 4), 0, dp(ctx, 4)); setLineSpacing(0f, 1.2f)
                })
            }
        }
        val scroll = ScrollView(ctx).apply { addView(box) }
        AlertDialog.Builder(ctx, R.style.NeonDialog).setTitle("সারসংক্ষেপ").setView(scroll).setPositiveButton("বন্ধ", null).show()
    }

    fun stateLabel(s: String): String = when (s) {
        "QUEUED" -> "অপেক্ষায়"; "RUNNING" -> "চলছে"; "DONE" -> "শেষ হয়েছে"; "FAILED" -> "ব্যর্থ"; "STUCK" -> "আটকেছে"; "CANCELLED" -> "বাতিল"; else -> s
    }

    private fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()
}
