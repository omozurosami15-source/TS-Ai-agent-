package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Automatic restore settings, and the apps from the backup with a button to open each one's store page. */
class AutoRestoreActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var pass: EditText
    private lateinit var status: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "নিজে থেকে পুনরুদ্ধার", "Google দিয়ে সাইন ইন করে একবার পাসফ্রেজ দিন। এরপর অ্যাপ খুললেই ব্যাকআপ থেকে সব ফিরবে।", { finish() }))
        val signedIn = DriveBackup.signedIn(this) != null
        col.addView(TextView(this).apply { text = if (signedIn) "Google: সাইন ইন আছে" else "Google: সাইন ইন নেই (Drive backup পেজ থেকে সাইন ইন করুন)"; textSize = 13f; setTextColor(if (signedIn) Theme.G else Theme.A); setPadding(0, dp(12), 0, dp(8)) })
        pass = EditText(this).apply { hint = "ব্যাকআপের পাসফ্রেজ"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@AutoRestoreActivity, radius = 16) }
        col.addView(pass, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, if (AutoRestore.mode(this) == "gmail") "Gmail-only মোড চালু (পাসফ্রেজ লাগবে না)" else "শুধু Gmail দিয়ে চালু করুন (পাসফ্রেজ ছাড়া)", Theme.G) {
            if (AutoRestore.turnOnGmail(this)) { Toast.makeText(this, "চালু হয়েছে", Toast.LENGTH_SHORT).show(); AutoRestore.startIfDue(this) }
            else Toast.makeText(this, "Google সাইন ইন ও সার্ভার সেটআপ দেখুন", Toast.LENGTH_LONG).show()
            show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.toggle(this, "নিজে থেকে পুনরুদ্ধার চালু", AutoRestore.enabled(this)) { next ->
            if (next) {
                val p = pass.text.toString()
                if (p.length < 6) { Toast.makeText(this, "আগে পাসফ্রেজ লিখুন (৬ অক্ষরের বেশি)", Toast.LENGTH_SHORT).show(); show(); return@toggle }
                AutoRestore.turnOn(this, p)
                Toast.makeText(this, "চালু হয়েছে", Toast.LENGTH_SHORT).show()
                AutoRestore.startIfDue(this)
            } else AutoRestore.turnOff(this)
            show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        status = TextView(this).apply { textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(10), 0, dp(4)) }
        col.addView(status)
        col.addView(TextView(this).apply { text = "ব্যাকআপের অ্যাপ (যেগুলো এই ফোনে নেই)"; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val todo = AutoRestore.appsToInstall(this)
        if (todo.isEmpty()) col.addView(TextView(this).apply { text = "ইনস্টল করার মতো কোনো অ্যাপ বাকি নেই (বা ব্যাকআপ এখনো পড়া হয়নি)।"; textSize = 13f; setTextColor(Theme.DIM) })
        for (o in todo) col.addView(AppUi.button(this, "${o.optString("name")}  ·  Play Store খুলুন", Theme.C) {
            AutoRestore.openStore(this, o.optString("pkg"))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(TextView(this).apply { text = "অ্যান্ড্রয়েড অন্য অ্যাপ চুপচাপ ইনস্টল করতে দেয় না। প্রতিটা অ্যাপ আপনি Play Store থেকে নিজে নিশ্চিত করবেন।"; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(10), 0, 0) })
        col.addView(AppUi.button(this, "রিকভারি কী দেখাও (একবার সেভ করুন)", Theme.C) {
            val k = AutoRestore.recoveryKey(this)
            status.text = if (k == null) "আগে Gmail-only মোড চালু করুন।" else "রিকভারি কী (লিখে রাখুন, কাউকে দেবেন না):\n" + k
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val rk = EditText(this).apply { hint = "রিকভারি কী (৬৪ অক্ষর) — নতুন ফোনে বা সার্ভার ছাড়া পুনরুদ্ধারে"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@AutoRestoreActivity, radius = 16) }
        col.addView(rk, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "রিকভারি কী দিয়ে চালু করো", Theme.G) {
            if (AutoRestore.useRecoveryKey(this, rk.text.toString())) { Toast.makeText(this, "চালু হয়েছে", Toast.LENGTH_SHORT).show(); AutoRestore.startIfDue(this); show() }
            else Toast.makeText(this, "রিকভারি কী সঠিক নয়", Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.solid(this, "এখনই পুনরুদ্ধার করো") {
            if (!AutoRestore.enabled(this)) { status.text = "আগে উপরের সুইচ চালু করুন।"; return@solid }
            status.text = "পুনরুদ্ধার চলছে..."
            Thread { AutoRestore.startIfDue(this); runOnUiThread { status.text = "শুরু হয়েছে। কিছুক্ষণ পরে ফল দেখাবে।" } }.start()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
