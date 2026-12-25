package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Invoice: customer, items with quantity and price, the total, and a text you can share. Nothing is saved or sent by itself. */
class InvoiceActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var customer: EditText
    private val lines = mutableListOf<Triple<String, Double, Double>>()
    private lateinit var name: EditText
    private lateinit var qty: EditText
    private lateinit var price: EditText
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Invoice")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun field(hint: String, num: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12))
        if (num) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        background = AppUi.card(this@InvoiceActivity, radius = 16)
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Invoice", "গ্রাহক, পণ্য, দাম লিখুন। মোট হিসাব হবে, আর শেয়ার করা যাবে।", { finish() }))
        customer = field("গ্রাহকের নাম")
        col.addView(customer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        name = field("পণ্য বা সেবা")
        qty = field("সংখ্যা", true)
        price = field("দাম (প্রতি একক)", true)
        col.addView(name, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(qty, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(price, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.solid(this, "লাইন যোগ করো") {
            val n = name.text.toString().trim(); val q = qty.text.toString().toDoubleOrNull() ?: return@solid; val p = price.text.toString().toDoubleOrNull() ?: return@solid
            if (n.isEmpty()) return@solid
            lines.add(Triple(n, q, p)); name.setText(""); qty.setText(""); price.setText(""); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val total = lines.sumOf { it.second * it.third }
        for ((i, l) in lines.withIndex()) col.addView(TextView(this).apply {
            text = "${l.first}  ·  ${"%.0f".format(l.second)} × ${"%.0f".format(l.third)} = ৳ ${"%.0f".format(l.second * l.third)}"
            textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8)); background = AppUi.card(this@InvoiceActivity, radius = 12)
            setOnLongClickListener { lines.removeAt(i); show(); true }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(TextView(this).apply { text = "মোট: ৳ ${"%.0f".format(total)}"; textSize = 18f; setTextColor(Theme.G); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(12), 0, dp(4)) })
        col.addView(AppUi.button(this, "ইনভয়েস শেয়ার করো", Theme.C) {
            val text = buildString {
                append("ইনভয়েস\nগ্রাহক: ${customer.text}\n")
                for (l in lines) append("${l.first}: ${"%.0f".format(l.second)} × ${"%.0f".format(l.third)} = ${"%.0f".format(l.second * l.third)}\n")
                append("মোট: ${"%.0f".format(total)} টাকা")
            }
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "ইনভয়েস শেয়ার"))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }
}
