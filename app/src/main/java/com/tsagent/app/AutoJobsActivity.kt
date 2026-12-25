package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView

/** Automatic things: widget choice, daily summary notification, weekly business report. */
class AutoJobsActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun flip(key: String, default: Boolean) {
        val now = Profiles.prefs(this).getBoolean(key, default)
        Profiles.prefs(this).edit().putBoolean(key, !now).apply()
        DailyJobs.armAll(this)
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "স্বয়ংক্রিয় কাজ ও উইজেট", "এগুলো আপনার পছন্দে চালু বা বন্ধ হবে। সবকিছু এই ফোনে।", { finish() }))
        val p = Profiles.prefs(this)
        col.addView(AppUi.toggle(this, "উইজেটে ট্রায়ালের সময় দেখাও", p.getBoolean("widget_show_trial", true)) { _ ->
            p.edit().putBoolean("widget_show_trial", !p.getBoolean("widget_show_trial", true)).apply(); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.toggle(this, "প্রতিদিন সকাল ৯টায় সারসংক্ষেপ নোটিফিকেশন", p.getBoolean("job_daily_summary", false)) { _ -> flip("job_daily_summary", false) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.toggle(this, "প্রতি রবিবার সকাল ৯টায় ব্যবসার রিপোর্ট (CSV) নিজে সেভ", p.getBoolean("job_weekly_report", false)) { _ -> flip("job_weekly_report", false) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }
}
