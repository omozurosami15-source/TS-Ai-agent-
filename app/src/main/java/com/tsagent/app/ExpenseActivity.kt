package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

/** Expense tracker: write what you spent and how much. Shows the total. Stored on this phone only. */
class ExpenseActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun items(): JSONArray = try { JSONArray(Profiles.prefs(this).getString("expenses", "[]")) } catch (e: Exception) { JSONArray() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Expense Tracker")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Expense Tracker", "আয়-ব্যয়ের হিসাব। শুধু এই ফোনে থাকে।", { finish() }))
        val what = android.widget.EditText(this).apply { hint = "কিসে খরচ (যেমন চা, বাজার)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ExpenseActivity, radius = 16) }
        val amt = android.widget.EditText(this).apply { hint = "টাকা (যেমন 120)"; inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ExpenseActivity, radius = 16) }
        col.addView(what, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(amt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "যোগ করো") {
            val w = what.text.toString().trim(); val a = amt.text.toString().toDoubleOrNull() ?: return@solid
            if (w.isEmpty()) return@solid
            val arr = items(); arr.put(JSONObject().put("w", w).put("a", a)); Profiles.prefs(this).edit().putString("expenses", arr.toString()).apply(); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val arr = items()
        var total = 0.0
        for (i in 0 until arr.length()) total += arr.getJSONObject(i).optDouble("a")
        col.addView(TextView(this).apply { text = "মোট খরচ: ৳ ${"%.0f".format(total)}"; textSize = 18f; setTextColor(Theme.G); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
        for (i in arr.length() - 1 downTo 0) {
            val o = arr.getJSONObject(i)
            col.addView(TextView(this).apply {
                text = "${o.optString("w")}  ·  ৳ ${"%.0f".format(o.optDouble("a"))}"; textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(10), dp(14), dp(10))
                background = AppUi.card(this@ExpenseActivity, radius = 14)
                setOnLongClickListener { val keep = JSONArray(); for (j in 0 until arr.length()) if (j != i) keep.put(arr.getJSONObject(j)); Profiles.prefs(this@ExpenseActivity).edit().putString("expenses", keep.toString()).apply(); show(); true }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        if (arr.length() == 0) col.addView(TextView(this).apply { text = "এখনো কোনো খরচ যোগ হয়নি।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(18), 0, 0) })
    }
}
