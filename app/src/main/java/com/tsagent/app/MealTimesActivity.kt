package com.tsagent.app

import android.app.Activity
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** খাবার ও ঘুমের সময়: change the time of each reminder. */
class MealTimesActivity : Activity() {
    private lateinit var col: LinearLayout
    private var times: MutableList<Pair<Int, Int>> = mutableListOf()
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        times = MealReminders.timesOf(this).toMutableList()
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "খাবার ও ঘুমের সময়", "প্রতিটা মনে করিয়ে দেওয়ার সময় বদলান।", { finish() }))
        times.forEachIndexed { i, (h, m) ->
            col.addView(AppUi.button(this, "%02d:%02d  ·  %s".format(h, m, MealReminders.labelOf(i).take(22) + "…"), Theme.G) {
                TimePickerDialog(this, { _, hh, mm -> times[i] = hh to mm; show() }, h, m, true).show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        col.addView(AppUi.button(this, "সেভ করুন", Theme.G) {
            MealReminders.saveTimes(this, times)
            Toast.makeText(this, "সময় সেভ হয়েছে।", Toast.LENGTH_SHORT).show()
            finish()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        col.addView(TextView(this).apply { text = "সময় বদলালে পরের দিন থেকে নতুন সময়ে মনে করিয়ে দেবে।"; textSize = 12f; setTextColor(0xFF8C9BD0.toInt()); gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) })
    }
}
