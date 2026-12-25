package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

/** Customers and stock: a name and a note (a phone number for customers, a quantity for stock). Stored on this phone. */
open class BusinessListActivity : Activity() {
    protected open val key = "biz_list"
    protected open val heading = "লিস্ট"
    protected open val subtitle = ""
    protected open val nameHint = "নাম"
    protected open val noteHint = "নোট"
    protected open val numeric = false
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun items(): JSONArray = try { JSONArray(Profiles.prefs(this).getString(key, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(a: JSONArray) = Profiles.prefs(this).edit().putString(key, a.toString()).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, heading, subtitle, { finish() }))
        val name = EditText(this).apply { hint = nameHint; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@BusinessListActivity, radius = 16) }
        val note = EditText(this).apply { hint = noteHint; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@BusinessListActivity, radius = 16)
            if (numeric) inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        col.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(note, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "যোগ করো") {
            val n = name.text.toString().trim(); if (n.isEmpty()) return@solid
            val a = items(); a.put(JSONObject().put("n", n).put("t", note.text.toString().trim())); save(a); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val a = items()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            col.addView(TextView(this).apply {
                text = o.optString("n") + (if (o.optString("t").isNotEmpty()) "\n" + o.optString("t") else "")
                textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@BusinessListActivity, radius = 14)
                setOnLongClickListener { val b = items(); val keep = JSONArray(); for (j in 0 until b.length()) if (j != i) keep.put(b.getJSONObject(j)); save(keep); show(); true }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        if (a.length() == 0) col.addView(TextView(this).apply { text = "এখনো কিছু যোগ হয়নি।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(18), 0, 0) })
    }
}

class CustomerActivity : BusinessListActivity() {
    override val key = "biz_customers"; override val heading = "Customer Manager"; override val subtitle = "গ্রাহকের নাম ও যোগাযোগ। শুধু এই ফোনে।"
    override val nameHint = "গ্রাহকের নাম"; override val noteHint = "ফোন নম্বর বা ঠিকানা"
}

class StockActivity : BusinessListActivity() {
    override val key = "biz_stock"; override val heading = "Stock Manager"; override val subtitle = "পণ্যের নাম ও হাতে থাকা সংখ্যা।"
    override val nameHint = "পণ্যের নাম"; override val noteHint = "হাতে থাকা সংখ্যা"; override val numeric = true
}
