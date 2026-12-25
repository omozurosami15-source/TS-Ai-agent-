package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Permission settings: for each kind of action, Auto (the agent does it), Ask (it asks first), Never. Plus the audit log. */
class PermissionPolicyActivity : Activity() {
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
        col.addView(AppUi.header(this, "অনুমতি সেটিং", "এজেন্ট কোন কাজ নিজে করবে, কোনটার আগে জিজ্ঞেস করবে, কোনটা কখনো করবে না।", { finish() }))
        val names = listOf("০ · শুধু কথা", "১ · পরিকল্পনা", "২ · প্রতিটা কাজে জিজ্ঞেস", "৩ · অনুমোদিত কাজ নিজে", "৪ · নির্ধারিত কাজ")
        col.addView(TextView(this).apply { text = "স্বয়ংক্রিয়তার স্তর"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
        col.addView(AppUi.button(this, "এখন: " + names[PermissionEngine.autonomy(this)] + "  (বদলাতে চাপুন)", Theme.G) {
            PermissionEngine.setAutonomy(this, (PermissionEngine.autonomy(this) + 1) % 5); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        for ((key, label) in PermissionEngine.categories) {
            val lvl = PermissionEngine.level(this, key)
            val risk = PermissionEngine.risk(key)
            val kind = when (key) { "READ", "NAVIGATE", "PHOTO" -> "পড়া"; "INPUT", "TYPE", "CHANGE" -> "লেখা"; else -> "চালানো" }
            col.addView(AppUi.button(this, "[$kind] [ঝুঁকি: $risk] $label:  ${when (lvl) { PermissionEngine.Level.AUTO -> "নিজে করবে"; PermissionEngine.Level.ASK -> "আগে জিজ্ঞেস"; PermissionEngine.Level.NEVER -> "কখনো না" }}", Theme.G) {
                val next = PermissionEngine.Level.values()[(lvl.ordinal + 1) % PermissionEngine.Level.values().size]
                PermissionEngine.setLevel(this, key, next); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        col.addView(TextView(this).apply { text = "সর্বশেষ কাজের হিসাব"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val log = PermissionEngine.auditLog(this).take(20)
        if (log.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো কাজ হয়নি।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (o in log) col.addView(TextView(this).apply {
            text = (if (o.optBoolean("allowed")) "✔ " else "✖ ") + o.optString("action") + " · " + o.optString("target") + "\n" +
                SimpleDateFormat("d MMM, h:mm a", Locale.US).format(Date(o.optLong("t")))
            textSize = 12f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8)); background = AppUi.card(this@PermissionPolicyActivity, radius = 12)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }
}
