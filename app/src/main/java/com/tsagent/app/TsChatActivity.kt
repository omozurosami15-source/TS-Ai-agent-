package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DatabaseReference

/** TS Chat inside TS Agent: reads and sends messages in the TS Chat project's Realtime Database (msgs/<phone>). */
class TsChatActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var list: LinearLayout
    private var listener: ChildEventListener? = null
    private var listenRef: DatabaseReference? = null
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun prefs() = getSharedPreferences("cfg", Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply {
            background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF0A1F36.toInt(), 0xFF03080D.toInt(), 0xFF020408.toInt()))
            addView(col)
        })
        show()
    }

    override fun onDestroy() { listener?.let { listenRef?.removeEventListener(it) }; super.onDestroy() }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "TS Chat", "মেসেজ পাঠান ও পড়ুন। TS Chat-এর একই ডেটাবেস।", { finish() }))
        val myPhone = prefs().getString("tschat_phone", "") ?: ""
        val me = field("আপনার ফোন নম্বর (TS Chat-এর)", myPhone)
        val to = field("যাকে পাঠাবেন তার ফোন নম্বর", "")
        val text = field("মেসেজ লিখুন", "")
        col.addView(me); col.addView(to); col.addView(text)
        intent.getStringExtra("to")?.let { to.setText(it) }
        col.addView(AppUi.button(this, "Contacts", Theme.C) { startActivity(android.content.Intent(this, TsContactsActivity::class.java)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Notifications", Theme.G) { startActivity(android.content.Intent(this, TsNotificationsActivity::class.java)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(AppUi.button(this, "Send", Theme.G) {
            val from = me.text.toString().trim(); val target = to.text.toString().trim(); val body = text.text.toString().trim()
            if (from.isEmpty() || target.isEmpty() || body.isEmpty()) { note("নম্বর ও মেসেজ লিখুন।"); return@button }
            prefs().edit().putString("tschat_phone", from).apply()
            startService(android.content.Intent(this, TsChatListenService::class.java))
            val ref = FirebaseHub.db(this).getReference("msgs/$target").push()
            ref.setValue(mapOf("text" to body, "from" to from, "key" to (ref.key ?: ""), "t" to ServerValue.TIMESTAMP))
                .addOnSuccessListener { text.setText(""); note("পাঠানো হয়েছে।") }
                .addOnFailureListener { note("পাঠানো যায়নি: ${it.message ?: "ইন্টারনেট দেখুন"}") }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        col.addView(AppUi.button(this, "View my messages", Theme.C) { listenMine(from = me.text.toString().trim()) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(list)
        if (myPhone.isNotEmpty()) listenMine(myPhone)
    }

    private fun listenMine(from: String) {
        if (from.isEmpty()) { note("আগে আপনার নম্বর লিখুন।"); return }
        listener?.let { listenRef?.removeEventListener(it) }
        list.removeAllViews()
        val ref = FirebaseHub.db(this).getReference("msgs/$from")
        listenRef = ref
        val l = object : ChildEventListener {
            override fun onChildAdded(s: DataSnapshot, prev: String?) { addRow(s.child("from").getValue(String::class.java) ?: "", s.child("text").getValue(String::class.java) ?: "") }
            override fun onChildChanged(s: DataSnapshot, prev: String?) {}
            override fun onChildRemoved(s: DataSnapshot) {}
            override fun onChildMoved(s: DataSnapshot, prev: String?) {}
            override fun onCancelled(e: DatabaseError) { note("পড়া যায়নি: ${e.message}") }
        }
        listener = l
        ref.limitToLast(50).addChildEventListener(l)
    }

    private fun addRow(from: String, text: String) = runOnUiThread {
        val mine = from == (prefs().getString("tschat_phone", "") ?: "")
        if (!mine) TsChatStore.addInbox(this, from, text)
        val bubble = TextView(this).apply {
            this.text = if (mine) text else "$from\n$text"; textSize = 14f; setTextColor(Theme.TX); setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(if (mine) 0xCC0B2A1C.toInt() else 0xCC0A1A24.toInt())
                setStroke(dp(1), if (mine) 0xFF2EEB7A.toInt() else 0xFF22D3EE.toInt())
                cornerRadius = dp(16).toFloat()
            }
            alpha = 0f; animate().alpha(1f).setDuration(260).start()
        }
        val row = LinearLayout(this).apply { gravity = if (mine) Gravity.END else Gravity.START }
        row.addView(bubble, LinearLayout.LayoutParams(dp(260), -2))
        list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }

    private fun note(s: String) = runOnUiThread {
        col.addView(TextView(this).apply { text = s; textSize = 13f; setTextColor(Theme.C); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint; setText(value); setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
}
