package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Memory page: see every saved item, add one, and delete any of them. */
class MemoryActivity : Activity() {
    private lateinit var col: LinearLayout
    private var kind = MemoryStore.Kind.FACT
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setPadding(dp(12), dp(8), dp(12), dp(8)) }
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "মেমোরি", "যা আপনি সেভ করেন শুধু সেটাই মনে থাকে। যেকোনোটা মুছতে পারেন।", { finish() }))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (k in MemoryStore.Kind.values()) row.addView(AppUi.pill(this, k.label, kind == k) { kind = k; show() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(12), dp(2), 0) })
        col.addView(row, LinearLayout.LayoutParams(-1, -2))
        val input = EditText(this).apply { hint = "যেমন: আমার অফিসের সময় ৯টা থেকে ৫টা"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); minLines = 2; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@MemoryActivity, radius = 16) }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.solid(this, "Remember") {
            if (MemoryStore.add(this, kind, input.text.toString())) { Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show(); show() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(TextView(this).apply { text = "মেমোরির ধরন"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
        for ((label, n) in MemoryTypes.report(this)) col.addView(TextView(this).apply {
            text = label + ": " + n; textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8)); background = AppUi.card(this@MemoryActivity, radius = 12)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        val srch = android.widget.EditText(this).apply { hint = "খোঁজো (মেমোরিতে)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@MemoryActivity, radius = 16) }
        col.addView(srch, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Search", Theme.C) {
            val hits = MemoryTools.search(this, srch.text.toString())
            out.text = if (hits.isEmpty()) "কিছু পাওয়া যায়নি।" else hits.joinToString("\n") { "[" + it.optString("kind") + "] " + it.optString("text") }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(AppUi.button(this, "Export all memory to a text file", Theme.G) {
            out.text = "সেভ হয়েছে: Downloads/TS Agent/" + MemoryTools.export(this)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(TextView(this).apply { text = "মেয়াদ (দিন, ০ = কখনো না): " + Profiles.prefs(this@MemoryActivity).getInt("memory_expire_days", 0); textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(8), 0, 0) })
        col.addView(AppUi.button(this, "Change expiry (30 days / off)", Theme.C) {
            val cur = Profiles.prefs(this).getInt("memory_expire_days", 0)
            Profiles.prefs(this).edit().putInt("memory_expire_days", if (cur == 0) 30 else 0).apply(); show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        val items = MemoryStore.list(this)
        if (items.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কিছু সেভ হয়নি।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(18), 0, 0) })
        for (o in items) col.addView(TextView(this).apply {
            text = "(" + (MemoryStore.Kind.values().firstOrNull { it.name == o.optString("kind") }?.label ?: "তথ্য") + ") " + o.optString("text") + "\n— লম্বা চাপ দিয়ে মুছুন"
            textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(10), dp(14), dp(10)); background = AppUi.card(this@MemoryActivity, radius = 14)
            setOnLongClickListener { MemoryStore.delete(this@MemoryActivity, o.optString("id")); show(); true }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        if (items.isNotEmpty()) col.addView(AppUi.button(this, "Delete everything", Theme.RED) { MemoryStore.clear(this); show() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
