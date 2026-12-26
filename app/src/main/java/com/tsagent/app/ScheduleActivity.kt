package com.tsagent.app

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Schedule and queue: add a goal for a time, or add it to the queue; see and cancel what is planned. */
class ScheduleActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var goal: EditText
    private val when_ = Calendar.getInstance().apply { add(Calendar.MINUTE, 10) }
    private var dependOnLast = false
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "নির্ধারিত কাজ ও সারি", "কী করতে হবে আর কখন, লিখুন। বাতিলও করা যাবে।", { finish() }))
        goal = EditText(this).apply { hint = "যেমন: আজ রাতে আমার অর্ডার তালিকা খুলে দেখো"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 2; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ScheduleActivity, radius = 16) }
        col.addView(goal, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        val fmt = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US).format(when_.time)
        col.addView(AppUi.button(this, "Time: $fmt (tap to change)", Theme.C) {
            DatePickerDialog(this, { _, y, m, d ->
                when_.set(y, m, d)
                TimePickerDialog(this, { _, h, mi -> when_.set(Calendar.HOUR_OF_DAY, h); when_.set(Calendar.MINUTE, mi); show() }, when_.get(Calendar.HOUR_OF_DAY), when_.get(Calendar.MINUTE), false).show()
            }, when_.get(Calendar.YEAR), when_.get(Calendar.MONTH), when_.get(Calendar.DAY_OF_MONTH)).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "Run at this time") {
            val g = goal.text.toString().trim(); if (g.isEmpty()) return@solid
            if (when_.timeInMillis <= System.currentTimeMillis()) { Toast.makeText(this, "ভবিষ্যতের সময় দিন।", Toast.LENGTH_SHORT).show(); return@solid }
            TaskScheduler.schedule(this, g, when_.timeInMillis); Toast.makeText(this, "নির্ধারিত হয়েছে।", Toast.LENGTH_SHORT).show(); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.toggle(this, "Runs only after all queued tasks succeed", dependOnLast) { _ -> dependOnLast = !dependOnLast; show() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Add to queue (runs one after another)", Theme.G) {
            val g = goal.text.toString().trim(); if (g.isEmpty()) return@button
            val waitFor = TaskQueue.list(this).filter { it.optString("state") == "WAITING" }.map { it.optString("id") }.joinToString(",")
            TaskQueue.add(this, g, if (dependOnLast) waitFor else ""); Toast.makeText(this, "সারিতে যোগ হয়েছে।", Toast.LENGTH_SHORT).show(); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        col.addView(TextView(this).apply { text = "নির্ধারিত কাজ"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val sched = TaskScheduler.list(this)
        if (sched.isEmpty()) col.addView(TextView(this).apply { text = "কোনো নির্ধারিত কাজ নেই।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (o in sched) col.addView(TextView(this).apply {
            text = o.optString("goal") + "\n" + SimpleDateFormat("d MMM, h:mm a", Locale.US).format(Date(o.optLong("runAt"))) + "  · চেষ্টা " + o.optInt("retries") + "/" + o.optInt("max") + "\n— লম্বা চাপে বাতিল"
            textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ScheduleActivity, radius = 14)
            setOnLongClickListener { TaskScheduler.cancel(this@ScheduleActivity, o.optString("id")); show(); true }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "সারি"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val q = TaskQueue.list(this)
        if (q.isEmpty()) col.addView(TextView(this).apply { text = "সারি খালি।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (o in q) col.addView(TextView(this).apply {
            text = (if (o.optString("state") == "RUNNING") "চলছে: " else "অপেক্ষায়: ") + o.optString("goal")
            textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ScheduleActivity, radius = 14)
            setOnLongClickListener { if (o.optString("state") == "WAITING") { TaskQueue.remove(this@ScheduleActivity, o.optString("id")); show() }; true }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }
}
