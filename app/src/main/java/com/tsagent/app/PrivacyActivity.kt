package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** My data: export everything as one ZIP, or delete the personal data (asks twice). */
class PrivacyActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "আমার ডেটা", "আমার সব তথ্য এক ZIP-এ নিন, অথবা মুছে ফেলুন।", { finish() }))
        col.addView(TextView(this).apply { text = "নোট, চ্যাট, মেমোরি, কাজের ইতিহাস, খরচ, রুটিন ও সময়সূচি এই ZIP-এ যাবে।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(8), 0, dp(8)) })
        col.addView(AppUi.solid(this, "Download all data as ZIP") {
            Toast.makeText(this, "সেভ হয়েছে: Downloads/TS Agent/" + DataPrivacy.exportZip(this), Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Delete all my data (cannot be undone)", Theme.RED) {
            AlertDialog.Builder(this, R.style.NeonDialog).setMessage("নোট, চ্যাট, মেমোরি, ইতিহাস, খরচ, রুটিন ও সময়সূচি স্থায়ীভাবে মুছে যাবে। লগইন ও সেটিং থাকবে। নিশ্চিত?")
                .setPositiveButton("হ্যাঁ") { _, _ ->
                    AlertDialog.Builder(this, R.style.NeonDialog).setMessage("আবার নিশ্চিত করুন: ডেটা মুছে যাবে।")
                        .setPositiveButton("Delete") { _, _ -> DataPrivacy.deleteAll(this); Toast.makeText(this, "ডেটা মুছে ফেলা হয়েছে", Toast.LENGTH_LONG).show() }
                        .setNegativeButton("না", null).show()
                }
                .setNegativeButton("না", null).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
    }
}
