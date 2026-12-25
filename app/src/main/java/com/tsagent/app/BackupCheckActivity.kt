package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Backup check: makes a backup and reads it back to make sure it opens with the passphrase. Writes nothing to your data. */
class BackupCheckActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ব্যাকআপ যাচাই", "একটা ব্যাকআপ বানিয়ে পড়ে দেখা হবে যে সেটি ঠিকভাবে খোলে। আপনার ডেটায় কিছু লেখা হয় না।", { finish() }))
        col.addView(AppUi.solid(this, "যাচাই শুরু করো") { askPass() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(12), dp(12), dp(12)); background = AppUi.card(this@BackupCheckActivity, radius = 14) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun askPass() {
        val et = EditText(this).apply { hint = "পাসফ্রেজ (৬ অক্ষরের বেশি)"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; setPadding(dp(20), dp(12), dp(20), dp(12)) }
        AlertDialog.Builder(this).setTitle("পাসফ্রেজ").setView(et).setPositiveButton("যাচাই") { _, _ ->
            val pass = et.text.toString()
            if (pass.length < 6) { out.text = "পাসফ্রেজ কমপক্ষে ৬ অক্ষরের হতে হবে।"; return@setPositiveButton }
            out.text = "যাচাই চলছে..."
            Thread {
                val msg = try {
                    val bytes = Backup.export(this, pass)
                    Backup.verify(bytes, pass)
                } catch (e: Exception) { "যাচাই ব্যর্থ: " + (e.message ?: "") }
                runOnUiThread { out.text = msg }
            }.start()
        }.setNegativeButton("বাতিল", null).show()
    }
}
