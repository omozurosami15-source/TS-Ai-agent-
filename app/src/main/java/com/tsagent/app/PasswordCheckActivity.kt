package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Password strength: checks the length and the kinds of characters. The password is never saved or sent anywhere. */
class PasswordCheckActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var result: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Password Strength")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "Password Strength", "পাসওয়ার্ড কতটা শক্ত তা দেখে। কোথাও সেভ বা পাঠানো হয় না।", { finish() }))
        val pw = EditText(this).apply { hint = "পাসওয়ার্ড লিখুন"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@PasswordCheckActivity, radius = 16) }
        col.addView(pw, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        result = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12)); setLineSpacing(0f, 1.3f); background = AppUi.card(this@PasswordCheckActivity, radius = 16) }
        col.addView(AppUi.solid(this, "শক্তি দেখাও") { result.text = check(pw.text.toString()) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(result, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun check(p: String): String {
        if (p.isEmpty()) return "কিছু লিখুন।"
        var score = 0
        if (p.length >= 8) score++
        if (p.length >= 12) score++
        if (p.any { it.isLowerCase() } && p.any { it.isUpperCase() }) score++
        if (p.any { it.isDigit() }) score++
        if (p.any { !it.isLetterOrDigit() }) score++
        val level = when { score <= 1 -> "দুর্বল"; score <= 3 -> "মাঝারি"; else -> "শক্ত" }
        val tips = mutableListOf<String>()
        if (p.length < 12) tips += "১২ অক্ষরের বেশি রাখুন"
        if (!(p.any { it.isUpperCase() } && p.any { it.isLowerCase() })) tips += "বড় ও ছোট হাতের অক্ষর মেশান"
        if (!p.any { it.isDigit() }) tips += "সংখ্যা যোগ করুন"
        if (!p.any { !it.isLetterOrDigit() }) tips += "চিহ্ন যোগ করুন (যেমন ! @ #)"
        return "শক্তি: $level (${score}/5)" + if (tips.isEmpty()) "\nভালো পাসওয়ার্ড।" else "\nউন্নতির জন্য: " + tips.joinToString(", ")
    }
}
