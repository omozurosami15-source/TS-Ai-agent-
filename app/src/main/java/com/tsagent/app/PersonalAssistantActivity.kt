package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

/** Personal assistant (blueprint 2.10): weekly summary, email draft (opens your mail app), and meeting notes (saved as notes). */
class PersonalAssistantActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun field(hint: String, lines: Int = 1): EditText = EditText(this).apply {
        this.hint = hint; minLines = lines; setTextColor(Theme.TX); setHintTextColor(Theme.DIM)
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@PersonalAssistantActivity, radius = 16)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "ব্যক্তিগত সহকারী", "সাপ্তাহিক সারসংক্ষেপ, ইমেইলের খসড়া, মিটিংয়ের নোট।", { finish() }))
        out = TextView(this).apply { textSize = 14f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.35f); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@PersonalAssistantActivity, radius = 14) }
        col.addView(AppUi.button(this, "সাপ্তাহিক সারসংক্ষেপ", Theme.C) { out.text = DailySummary.weekly(this) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        col.addView(TextView(this).apply { text = "ইমেইলের খসড়া (আপনার মেইল অ্যাপে খুলবে, অ্যাপ নিজে পাঠায় না)"; textSize = 13f; setTextColor(Theme.C); setPadding(0, dp(14), 0, dp(4)) })
        val to = field("কাকে (ইমেইল)"); val subj = field("বিষয়"); val body = field("লেখা", 4)
        col.addView(to, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(subj, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(body, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "মেইল অ্যাপে খোলো", Theme.G) {
            val uri = Uri.parse("mailto:" + Uri.encode(to.text.toString().trim()) + "?subject=" + Uri.encode(subj.text.toString()) + "&body=" + Uri.encode(body.text.toString()))
            startActivity(Intent(Intent.ACTION_SENDTO, uri))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })

        col.addView(TextView(this).apply { text = "মিটিংয়ের নোট (নোট হিসেবে সেভ হবে)"; textSize = 13f; setTextColor(Theme.C); setPadding(0, dp(14), 0, dp(4)) })
        val title = field("মিটিংয়ের নাম"); val who = field("উপস্থিত কারা"); val decisions = field("সিদ্ধান্ত", 3); val actions = field("কাজ (কে কী করবে)", 3)
        col.addView(title, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(who, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(decisions, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(actions, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.solid(this, "মিটিং নোট সেভ করো") {
            val body2 = "উপস্থিত: ${who.text}\n\nসিদ্ধান্ত:\n${decisions.text}\n\nকাজ:\n${actions.text}"
            val notes = try { JSONArray(Profiles.prefs(this).getString("notes_v2", "[]")) } catch (e: Exception) { JSONArray() }
            notes.put(JSONObject().put("title", "মিটিং: " + title.text.toString().ifBlank { "নামহীন" }).put("body", body2).put("at", System.currentTimeMillis()))
            Profiles.prefs(this).edit().putString("notes_v2", notes.toString()).apply()
            Toast.makeText(this, "মিটিং নোট সেভ হয়েছে", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }
}
