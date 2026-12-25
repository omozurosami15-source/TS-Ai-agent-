package com.tsagent.app

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

/** Task list: add a task, tick it when done, long-press to delete. Saved on this phone. */
class TaskListActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var input: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun tasks(): JSONArray = try { JSONArray(Profiles.prefs(this).getString("task_list", "[]")) } catch (e: Exception) { JSONArray() }
    private fun saveTasks(a: JSONArray) = Profiles.prefs(this).edit().putString("task_list", a.toString()).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Task List")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Task List", "Manage your tasks.", { finish() }))
        input = EditText(this).apply {
            hint = "+ Add Task"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
        }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "ADD TASK") {
            val t = input.text.toString().trim()
            if (t.isEmpty()) return@solid
            val a = tasks(); a.put(JSONObject().put("t", t).put("done", false)); saveTasks(a); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val a = tasks()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val done = o.optBoolean("done")
            col.addView(TextView(this).apply {
                text = (if (done) "\u2611  " else "\u2610  ") + o.optString("t")
                textSize = 15f; setTextColor(if (done) Theme.DIM else Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12))
                background = Glow.wrap(GradientDrawable().apply { setColor(0x66120C2A); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
                setOnClickListener { val arr = tasks(); arr.getJSONObject(i).put("done", !done); saveTasks(arr); show() }
                setOnLongClickListener { val arr = tasks(); val keep = JSONArray(); for (j in 0 until arr.length()) if (j != i) keep.put(arr.getJSONObject(j)); saveTasks(keep); show(); true }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        if (a.length() == 0) col.addView(TextView(this).apply { text = "No tasks yet. Add your first task."; textSize = 13f; setTextColor(Theme.DIM); gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0) })
    }
}
