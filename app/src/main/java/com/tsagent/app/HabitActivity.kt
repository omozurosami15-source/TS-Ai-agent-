package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Habit tracker: add a daily habit, tick it for today, and see the streak. Stored on this phone. */
class HabitActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun today(): String = fmt.format(Calendar.getInstance().time)
    private fun habits(): JSONArray = try { JSONArray(Profiles.prefs(this).getString("habits", "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(a: JSONArray) = Profiles.prefs(this).edit().putString("habits", a.toString()).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Habit Tracker")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    /** Days in a row, ending today (or yesterday, so the streak is not lost before you tick today). */
    private fun streak(days: JSONArray): Int {
        val set = (0 until days.length()).map { days.getString(it) }.toSet()
        val c = Calendar.getInstance()
        if (today() !in set) c.add(Calendar.DAY_OF_YEAR, -1)
        var n = 0
        while (fmt.format(c.time) in set) { n++; c.add(Calendar.DAY_OF_YEAR, -1) }
        return n
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Habit Tracker", "প্রতিদিনের অভ্যাস। আজকে টিক দিন, ধারা (streak) দেখুন।", { finish() }))
        val name = EditText(this).apply { hint = "নতুন অভ্যাস (যেমন ৩০ মিনিট পড়া)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@HabitActivity, radius = 16) }
        col.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "যোগ করো") {
            val n = name.text.toString().trim(); if (n.isEmpty()) return@solid
            val a = habits(); a.put(JSONObject().put("n", n).put("d", JSONArray())); save(a); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val a = habits()
        for (i in 0 until a.length()) {
            val h = a.getJSONObject(i); val days = h.getJSONArray("d")
            val doneToday = (0 until days.length()).any { days.getString(it) == today() }
            col.addView(TextView(this).apply {
                text = (if (doneToday) "☑  " else "☐  ") + h.getString("n") + "\nধারা: ${streak(days)} দিন"
                textSize = 14f; setTextColor(if (doneToday) Theme.G else Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12))
                background = AppUi.card(this@HabitActivity, radius = 14)
                setOnClickListener {
                    val b = habits(); val d = b.getJSONObject(i).getJSONArray("d")
                    if (doneToday) { val keep = JSONArray(); for (j in 0 until d.length()) if (d.getString(j) != today()) keep.put(d.getString(j)); b.getJSONObject(i).put("d", keep) }
                    else d.put(today())
                    save(b); show()
                }
                setOnLongClickListener { val b = habits(); val keep = JSONArray(); for (j in 0 until b.length()) if (j != i) keep.put(b.getJSONObject(j)); save(keep); show(); true }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        if (a.length() == 0) col.addView(TextView(this).apply { text = "এখনো কোনো অভ্যাস নেই।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(18), 0, 0) })
    }
}
