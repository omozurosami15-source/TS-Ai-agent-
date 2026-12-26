package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** File manager (blueprint 2.9): metadata, classification, organising, ZIP of several files, delete with confirmation. */
class FileManagerPlusActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ফাইল ম্যানেজার", "TS Agent ফোল্ডারের ফাইল: তথ্য, ভাগ, গোছানো, ZIP ও মোছা (নিশ্চিত করে)।", { finish() }))
        out = TextView(this).apply { textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@FileManagerPlusActivity, radius = 14) }
        col.addView(AppUi.button(this, "File info (name, size, date, type)", Theme.C) {
            val l = FileManagerPlus.metadata(this); out.text = if (l.isEmpty()) "কোনো ফাইল নেই।" else l.joinToString("\n")
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Split by type (how many)", Theme.C) {
            val m = FileManagerPlus.classify(this); out.text = if (m.isEmpty()) "কোনো ফাইল নেই।" else m.entries.joinToString("\n") { "${it.key}: ${it.value}" }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Sort into folders by type (with confirmation)", Theme.G) {
            AlertDialog.Builder(this, R.style.NeonDialog).setMessage("উপরের ফাইলগুলো ধরন অনুযায়ী ফোল্ডারে সরানো হবে। চালাবেন?")
                .setPositiveButton("হ্যাঁ") { _, _ -> out.text = "সরানো হয়েছে: ${FileManagerPlus.organise(this)} টি ফাইল" }
                .setNegativeButton("না", null).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        val pick = EditText(this).apply { hint = "ZIP-এ দিতে ফাইলের পথ (কমা দিয়ে আলাদা, যেমন ছবি/a.png,লেখা/b.txt)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@FileManagerPlusActivity, radius = 16) }
        col.addView(pick, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Make a ZIP from several files", Theme.G) {
            val rel = pick.text.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (rel.isEmpty()) out.text = "আগে ফাইলের পথ লিখুন।" else out.text = "ZIP তৈরি হয়েছে: " + FileManagerPlus.zipSelected(this, rel)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        val del = EditText(this).apply { hint = "মুছতে ফাইলের পথ (TS Agent ফোল্ডারের ভেতর)"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@FileManagerPlusActivity, radius = 16) }
        col.addView(del, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "Delete files (with confirmation)", Theme.RED) {
            val rel = del.text.toString().trim(); if (rel.isEmpty()) return@button
            AlertDialog.Builder(this, R.style.NeonDialog).setMessage("এই ফাইলটি স্থায়ীভাবে মুছে যাবে: $rel। নিশ্চিত?")
                .setPositiveButton("Delete") { _, _ -> val ok = FileManagerPlus.delete(this, rel); Toast.makeText(this, if (ok) "মোছা হয়েছে" else "মোছা গেল না", Toast.LENGTH_SHORT).show() }
                .setNegativeButton("না", null).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
