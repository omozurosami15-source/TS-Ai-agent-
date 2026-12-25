package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

/** Profit and loss: add sales and costs (name and amount). Shows the totals and the profit or loss. Stored on this phone. */
class ProfitLossActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun list(key: String): JSONArray = try { JSONArray(Profiles.prefs(this).getString(key, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(key: String, a: JSONArray) = Profiles.prefs(this).edit().putString(key, a.toString()).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun sumOf(a: JSONArray): Double { var s = 0.0; for (i in 0 until a.length()) s += a.getJSONObject(i).optDouble("a"); return s }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Profit & Loss", "বিক্রি থেকে আয় আর খরচ লিখুন। লাভ বা ক্ষতি নিজে থেকে হিসাব হবে।", { finish() }))
        val sales = list("pl_sales"); val costs = list("pl_costs")
        val totalSales = sumOf(sales); val totalCosts = sumOf(costs); val profit = totalSales - totalCosts
        col.addView(TextView(this).apply {
            text = "মোট বিক্রি: ৳ ${"%.0f".format(totalSales)}\nমোট খরচ: ৳ ${"%.0f".format(totalCosts)}\n" + (if (profit >= 0) "লাভ: ৳ ${"%.0f".format(profit)}" else "ক্ষতি: ৳ ${"%.0f".format(-profit)}")
            textSize = 16f; setTextColor(if (profit >= 0) Theme.G else Theme.A); setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ProfitLossActivity, radius = 16)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        for ((key, label) in listOf("pl_sales" to "বিক্রি", "pl_costs" to "খরচ")) {
            val what = EditText(this).apply { hint = "$label-এর নাম"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ProfitLossActivity, radius = 16) }
            val amt = EditText(this).apply { hint = "টাকা"; inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ProfitLossActivity, radius = 16) }
            col.addView(what, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
            col.addView(amt, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            col.addView(AppUi.solid(this, "$label যোগ করো") {
                val n = what.text.toString().trim(); val a = amt.text.toString().toDoubleOrNull() ?: return@solid
                if (n.isEmpty()) return@solid
                val arr = list(key); arr.put(JSONObject().put("n", n).put("a", a)); save(key, arr); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            val arr = list(key)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                col.addView(TextView(this).apply {
                    text = "${o.optString("n")}  ·  ৳ ${"%.0f".format(o.optDouble("a"))}"; textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8)); background = AppUi.card(this@ProfitLossActivity, radius = 12)
                    setOnLongClickListener { val keep = JSONArray(); for (j in 0 until arr.length()) if (j != i) keep.put(arr.getJSONObject(j)); save(key, keep); show(); true }
                }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
            }
        }
    }
}
