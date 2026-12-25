package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Browse connectors: search, see which are connected, and open the one you want to set up. */
class ConnectorsActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var list: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "কানেক্টর", "TS Agent-এর সাথে যুক্ত সেবাগুলো। সংযুক্ত সেবা এজেন্ট ব্যবহার করতে পারবে।", { finish() }))
        val search = EditText(this).apply { hint = "কানেক্টর খোঁজো"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ConnectorsActivity, radius = 16); setSingleLine(true) }
        col.addView(search, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(list, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) { draw(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        draw("")
    }

    override fun onResume() { super.onResume(); refresh() }

    /** Asks the server which connectors are connected, then redraws the list. */
    private fun refresh() {
        Thread {
            val s = ConnectorSync.statuses(this)
            runOnUiThread { server = s; if (::list.isInitialized) draw("") }
        }.start()
    }

    private var server: Map<String, ConnectorSync.Status>? = null

    private fun draw(q: String) {
        list.removeAllViews()
        val w = q.trim().lowercase()
        for (c in Connectors.all.filter { w.isEmpty() || it.name.lowercase().contains(w) || it.desc.lowercase().contains(w) }) {
            val st = Connectors.status(this, c, server)
            val prov = Connectors.providerOf(c)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@ConnectorsActivity, radius = 16)
            }
            card.addView(TextView(this).apply { text = c.name + "   ·   " + st; textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, android.graphics.Typeface.BOLD) })
            card.addView(TextView(this).apply { text = c.desc; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(4), 0, dp(6)) })
            if (prov != null) {
                card.addView(AppUi.button(this, when (st) { "সংযুক্ত" -> "সংযোগ বিচ্ছিন্ন করো"; "সেটআপ দরকার" -> "সেটআপ দরকার"; else -> "সংযুক্ত করো" }, if (st == "সংযুক্ত") Theme.RED else Theme.C) {
                    when (st) {
                        "সংযুক্ত" -> Thread { val ok = ConnectorSync.disconnect(this, prov); runOnUiThread { Toast.makeText(this, if (ok) "সংযোগ বিচ্ছিন্ন হয়েছে" else "হয়নি", Toast.LENGTH_SHORT).show(); refresh() } }.start()
                        "সংযুক্ত নয়" -> Thread {
                            val (url, err) = ConnectorSync.startUrl(this, prov)
                            runOnUiThread {
                                if (url != null) startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                else Toast.makeText(this, err ?: "শুরু করা যায়নি", Toast.LENGTH_LONG).show()
                            }
                        }.start()
                        else -> Toast.makeText(this, "এই সেবার জন্য সার্ভারে আপনার OAuth অ্যাপ সেটআপ হয়নি। সেটআপ হলে এখানে 'সংযুক্ত করো' দেখাবে।", Toast.LENGTH_LONG).show()
                    }
                }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            } else card.addView(AppUi.button(this, when {
                c.target != null -> "সেটআপ খোলো"
                else -> "সেটিংসে কী বসাও"
            }, if (st == "সংযুক্ত") Theme.G else Theme.C) {
                when {
                    c.target != null -> startActivity(Intent(this, c.target))
                    else -> startActivity(Intent(this, SettingsSearchActivity::class.java))
                }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
    }
}
