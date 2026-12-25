package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** All chats: pinned first, folders, rename, pin, delete, and search across every chat. */
class ChatsActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "সব চ্যাট", "পিন, ফোল্ডার, নাম বদল ও মোছা। সব চ্যাটে খোঁজা যায়।", { finish() }))
        val search = EditText(this).apply { hint = "সব চ্যাটে খোঁজো"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ChatsActivity, radius = 16) }
        col.addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "খোঁজো", Theme.C) {
            val hits = ChatHistory.searchAll(this, search.text.toString())
            val res = if (hits.isEmpty()) "কিছু পাওয়া যায়নি।" else hits.joinToString("\n\n") { "[${it.first}] ${it.second}" }
            col.addView(TextView(this).apply { text = res; textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@ChatsActivity, radius = 14) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.solid(this, "নতুন চ্যাট") { ChatHistory.newChat(this); startActivity(Intent(this, ChatPageActivity::class.java)); finish() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        for (c in ChatHistory.ordered(this)) {
            val id = c.optString("id")
            val pin = if (c.optBoolean("pinned")) "📌 " else ""
            val folder = c.optString("folder").let { if (it.isNotBlank()) "  ·  ফোল্ডার: $it" else "" }
            val current = if (id == ChatHistory.current(this)) "  (এখন খোলা)" else ""
            col.addView(TextView(this).apply {
                text = pin + c.optString("title") + folder + current
                textSize = 15f; setTextColor(Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12))
                background = AppUi.card(this@ChatsActivity, radius = 14)
                setOnClickListener { ChatHistory.open(this@ChatsActivity, id); startActivity(Intent(this@ChatsActivity, ChatPageActivity::class.java)); finish() }
                setOnLongClickListener { menu(id); true }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
    }

    private fun menu(id: String) {
        val items = arrayOf("পিন / আনপিন", "নাম বদলাও", "ফোল্ডার দাও", "মোছো")
        AlertDialog.Builder(this, R.style.NeonDialog).setItems(items) { _, which ->
            when (which) {
                0 -> ChatHistory.update(this, id) { it.put("pinned", !it.optBoolean("pinned")) }
                1 -> rename(id)
                2 -> folder(id)
                3 -> AlertDialog.Builder(this, R.style.NeonDialog).setMessage("এই চ্যাটটি মুছবেন?").setPositiveButton("মুছো") { _, _ -> ChatHistory.delete(this, id) }.setNegativeButton("না", null).show()
            }
            show()
        }.show()
    }

    private fun rename(id: String) {
        val et = EditText(this).apply { setText(ChatHistory.list(this@ChatsActivity).firstOrNull { it.optString("id") == id }?.optString("title")) }
        AlertDialog.Builder(this, R.style.NeonDialog).setView(et).setPositiveButton("ঠিক আছে") { _, _ ->
            val name = et.text.toString().trim().take(40); if (name.isNotEmpty()) ChatHistory.update(this, id) { it.put("title", name) }
            show()
        }.show()
    }

    private fun folder(id: String) {
        val et = EditText(this).apply { hint = "ফোল্ডারের নাম (যেমন কাজ, পড়া)" }
        AlertDialog.Builder(this, R.style.NeonDialog).setView(et).setPositiveButton("ঠিক আছে") { _, _ ->
            ChatHistory.update(this, id) { it.put("folder", et.text.toString().trim().take(20)) }
            show()
        }.show()
    }
}
