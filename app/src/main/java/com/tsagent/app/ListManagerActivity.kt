package com.tsagent.app

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * A simple, offline list for a personal record: a name, a note (a date or an amount), and a reminder
 * when a date is within 7 days. Used by Warranty, Subscriptions and Documents.
 */
open class ListManagerActivity : Activity() {
    protected open val storeKey = "list_generic"
    protected open val heading = "লিস্ট"
    protected open val subtitle = ""
    protected open val nameHint = "নাম"
    protected open val noteHint = "নোট"
    protected open val dated = false
    private lateinit var col: LinearLayout
    private lateinit var name: EditText
    private lateinit var note: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun items(): JSONArray = try { JSONArray(Profiles.prefs(this).getString(storeKey, "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(a: JSONArray) = Profiles.prefs(this).edit().putString(storeKey, a.toString()).apply()

    /** Days left until a yyyy-MM-dd date, or null if the text is not a date. */
    private fun daysLeft(text: String): Long? = try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(text.trim()) ?: throw IllegalStateException("bad date")
        val today = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        (d.time - today) / 86_400_000L
    } catch (e: Exception) { null }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, heading, subtitle, { finish() }))
        name = EditText(this).apply { hint = nameHint; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12))
            background = AppUi.card(this@ListManagerActivity, radius = 16) }
        note = EditText(this).apply { hint = noteHint + if (dated) " (yyyy-mm-dd)" else ""; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12))
            background = AppUi.card(this@ListManagerActivity, radius = 16) }
        col.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(note, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "যোগ করো") {
            val n = name.text.toString().trim(); val t = note.text.toString().trim()
            if (n.isEmpty()) return@solid
            val a = items(); a.put(JSONObject().put("n", n).put("t", t)); save(a); name.setText(""); note.setText(""); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val a = items()
        var warn = 0
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val t = o.optString("t")
            val left = if (dated) daysLeft(t) else null
            if (left != null && left in 0..7) warn++
            val line = if (left == null) t else when { left < 0 -> "মেয়াদ শেষ ($t)"; left == 0L -> "আজ শেষ"; else -> "$left দিন বাকি ($t)" }
            col.addView(TextView(this).apply {
                text = o.optString("n") + (if (line.isNotEmpty()) "\n$line" else "")
                textSize = 14f; setTextColor(if (left != null && left in 0..7) Theme.A else Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), if (left != null && left in 0..7) Theme.A else Theme.G); cornerRadius = dp(14).toFloat() }
                setOnLongClickListener { val b = items(); val keep = JSONArray(); for (j in 0 until b.length()) if (j != i) keep.put(b.getJSONObject(j)); save(keep); show(); true }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        if (warn > 0) col.addView(TextView(this).apply { text = "⚠ $warn টা সময়সীমা ৭ দিনের মধ্যে। লম্বা চাপ দিয়ে মুছতে পারেন।"; textSize = 12f; setTextColor(Theme.A); gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0) })
        if (a.length() == 0) col.addView(TextView(this).apply { text = "এখনো কিছু যোগ হয়নি।"; textSize = 13f; setTextColor(Theme.DIM); gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0) })
    }
}

class WarrantyActivity : ListManagerActivity() {
    override val storeKey = "list_warranty"; override val heading = "ওয়ারেন্টি"; override val subtitle = "পণ্যের ওয়ারেন্টির শেষ তারিখ মনে করিয়ে দেবে।"
    override val nameHint = "পণ্যের নাম"; override val noteHint = "ওয়ারেন্টি শেষ"; override val dated = true
}

class SubscriptionActivity : ListManagerActivity() {
    override val storeKey = "list_subscriptions"; override val heading = "সাবস্ক্রিপশন"; override val subtitle = "মাসিক ও বার্ষিক সাবস্ক্রিপশনের হিসাব।"
    override val nameHint = "সেবার নাম"; override val noteHint = "মাসিক/বার্ষিক টাকা (যেমন 299 বার্ষিক)"; override val dated = false
}

class DocumentsActivity : ListManagerActivity() {
    override val storeKey = "list_documents"; override val heading = "ডকুমেন্ট"; override val subtitle = "গুরুত্বপূর্ণ ডকুমেন্ট ক্যাটাগরি অনুযায়ী।"
    override val nameHint = "ডকুমেন্টের নাম"; override val noteHint = "ক্যাটাগরি (যেমন ব্যাংক, শিক্ষা, জমি)"; override val dated = false
}
