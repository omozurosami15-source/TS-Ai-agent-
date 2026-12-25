package com.tsagent.app

import android.app.Activity
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject

/** Publish center: a queue of posts. Each post is prepared for each platform; the owner approves before anything can go out. */
class PublishCenterActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var title: EditText
    private lateinit var desc: EditText
    private lateinit var tags: EditText
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        draw()
    }

    private fun field(hint: String, lines: Int = 1) = EditText(this).apply {
        this.hint = hint; minLines = lines; setTextColor(Theme.TX); setHintTextColor(Theme.DIM)
        setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@PublishCenterActivity, radius = 16)
    }

    private fun draw() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "পাবলিশ সেন্টার", "পোস্ট তৈরি, প্ল্যাটফর্ম অনুযায়ী প্রস্তুতি, আপনার অনুমোদন। প্রকাশের আগে অনুমোদন লাগে।", { finish() }))
        title = field("শিরোনাম")
        desc = field("বিবরণ", 3)
        tags = field("হ্যাশট্যাগ (যেমন #ai #bangla)")
        listOf(title, desc, tags).forEach { col.addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }) }
        val chan = field("টেলিগ্রাম চ্যানেল (@username বা -100... আইডি)")
        chan.setText(TelegramBotChannel.channel(this))
        col.addView(chan, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.button(this, "চ্যানেল সেভ করো", Theme.C) { TelegramBotChannel.saveChannel(this, chan.text.toString()); Toast.makeText(this, "সেভ হয়েছে", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        col.addView(AppUi.solid(this, "পোস্ট যোগ করো (খসড়া)") {
            if (title.text.isBlank()) Toast.makeText(this, "শিরোনাম লিখুন", Toast.LENGTH_SHORT).show()
            else { PublishCenter.add(this, title.text.toString(), desc.text.toString(), tags.text.toString()); draw() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(TextView(this).apply { text = "পোস্টের তালিকা"; textSize = 15f; setTextColor(Theme.C); setPadding(0, dp(14), 0, dp(4)) })
        val items = PublishCenter.all(this).reversed()
        if (items.isEmpty()) col.addView(TextView(this).apply { text = "এখনো কোনো পোস্ট নেই।"; setTextColor(Theme.DIM) })
        for (p in items) {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@PublishCenterActivity, radius = 16) }
            val approved = p.optString("status") == "approved"
            box.addView(TextView(this).apply { text = p.optString("title") + "  ·  " + (if (approved) "অনুমোদিত" else "খসড়া"); textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD) })
            for (pf in PublishCenter.platforms) box.addView(TextView(this).apply {
                text = pf.uppercase() + ": " + (if (PublishCenter.canPublish(p, false)) "প্রকাশ করা যাবে" else if (approved) "সংযোগ ও API অনুমোদন দরকার" else "অনুমোদনের অপেক্ষায়")
                textSize = 12f; setTextColor(Theme.DIM)
            })
            if (!approved) box.addView(AppUi.button(this, "অনুমোদন দিচ্ছি", Theme.G) { PublishCenter.approve(this, p.optString("id")); draw() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            if (approved) box.addView(AppUi.button(this, "টেলিগ্রাম চ্যানেলে পোস্ট করো", Theme.G) {
                val pkg = PublishCenter.packageFor(p, "telegram")
                Thread {
                    val err = TelegramBotChannel.send(this, pkg)
                    PublishCenter.setResult(this, p.optString("id"), "telegram", if (err == null) "প্রকাশিত" else "ব্যর্থ: $err")
                    runOnUiThread { Toast.makeText(this, err ?: "টেলিগ্রাম চ্যানেলে পোস্ট হয়েছে", Toast.LENGTH_LONG).show(); draw() }
                }.start()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            val res = try { JSONObject(p.optString("results", "{}")) } catch (e: Exception) { JSONObject() }
            if (res.length() > 0) box.addView(TextView(this).apply { text = "ফল: " + res.keys().asSequence().joinToString("; ") { k -> k + " → " + res.optString(k) }; textSize = 12f; setTextColor(Theme.DIM) })
            box.addView(AppUi.button(this, "মুছো", Theme.RED) { PublishCenter.remove(this, p.optString("id")); draw() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
            col.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
    }
}
