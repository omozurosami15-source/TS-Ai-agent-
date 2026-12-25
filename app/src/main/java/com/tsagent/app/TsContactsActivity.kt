package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject

/** TS Chat contacts: save a name and a phone number, tap to open a chat. */
class TsContactsActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply {
            background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF0A1F36.toInt(), 0xFF03080D.toInt(), 0xFF020408.toInt()))
            addView(col)
        })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "কন্টাক্ট", "TS Chat-এর বন্ধু ও যোগাযোগ।", { finish() }))
        val name = EditText(this).apply { hint = "নাম"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@TsContactsActivity, radius = 16) }
        val phone = EditText(this).apply { hint = "ফোন নম্বর"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@TsContactsActivity, radius = 16) }
        col.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(phone, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "কন্টাক্ট যোগ করো") {
            val n = name.text.toString().trim(); val p = phone.text.toString().trim()
            if (n.isEmpty() || p.isEmpty()) return@solid
            TsChatStore.saveContacts(this, TsChatStore.contacts(this) + JSONObject().put("name", n).put("phone", p)); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val list = TsChatStore.contacts(this)
        if (list.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো কন্টাক্ট নেই।"; textSize = 13f; setTextColor(Theme.DIM); gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0) })
        list.forEachIndexed { i, c ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
                background = AppUi.card(this@TsContactsActivity, radius = 16)
                addView(TextView(this@TsContactsActivity).apply { text = c.optString("name"); textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD) })
                addView(TextView(this@TsContactsActivity).apply { text = c.optString("phone"); textSize = 12f; setTextColor(Theme.DIM) })
                setOnClickListener { startActivity(Intent(this@TsContactsActivity, TsChatActivity::class.java).putExtra("to", c.optString("phone"))) }
                setOnLongClickListener {
                    TsChatStore.saveContacts(this@TsContactsActivity, list.filterIndexed { j, _ -> j != i }); show(); true
                }
            }
            col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
    }
}
