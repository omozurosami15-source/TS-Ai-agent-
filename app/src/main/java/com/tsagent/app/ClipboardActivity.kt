package com.tsagent.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

/** Clipboard app: keeps the copies you save here (up to 100). Copy one back with a tap. Only what you save is kept. */
class ClipboardActivity : Activity() {
    private lateinit var list: LinearLayout
    private fun prefs() = getSharedPreferences("cfg", Context.MODE_PRIVATE)
    private fun items(): JSONArray = try { JSONArray(prefs().getString("clip_hist", "[]")) } catch (e: Exception) { JSONArray() }
    private fun save(a: JSONArray) = prefs().edit().putString("clip_hist", a.toString()).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(AppUi.dp(this@ClipboardActivity, 16), AppUi.dp(this@ClipboardActivity, 16), AppUi.dp(this@ClipboardActivity, 16), AppUi.dp(this@ClipboardActivity, 28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.titleBar(this, "CLIPBOARD", "Save what you copy. Tap an item to copy it again."))
        col.addView(AppUi.button(this, "SAVE WHAT IS ON THE CLIPBOARD NOW", Theme.G) { saveNow() }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = AppUi.dp(this@ClipboardActivity, 12) })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(list)
        show()
    }

    private fun saveNow() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) { Toast.makeText(this, "Copy something first, then come back", Toast.LENGTH_SHORT).show(); return }
        val a = items()
        val keep = JSONArray().put(JSONObject().put("t", text).put("at", System.currentTimeMillis()))
        for (i in 0 until minOf(a.length(), 99)) { val o = a.getJSONObject(i); if (o.optString("t") != text) keep.put(o) }
        save(keep); show()
    }

    private fun show() {
        list.removeAllViews()
        val a = items()
        if (a.length() == 0) list.addView(TextView(this).apply { text = "Nothing saved yet."; setTextColor(Theme.DIM); textSize = 13f })
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val t = o.optString("t")
            list.addView(TextView(this).apply {
                text = t.take(240) + if (t.length > 240) "…" else ""
                textSize = 14f; setTextColor(Theme.TX); setPadding(AppUi.dp(this@ClipboardActivity, 14), AppUi.dp(this@ClipboardActivity, 12), AppUi.dp(this@ClipboardActivity, 14), AppUi.dp(this@ClipboardActivity, 12))
                background = AppUi.card(this@ClipboardActivity)
                setOnClickListener {
                    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("clip", t))
                    Toast.makeText(this@ClipboardActivity, "Copied", Toast.LENGTH_SHORT).show()
                }
                setOnLongClickListener {
                    val rest = JSONArray(); for (j in 0 until a.length()) if (j != i) rest.put(a.getJSONObject(j))
                    save(rest); show(); true
                }
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = AppUi.dp(this@ClipboardActivity, 8) })
        }
        if (a.length() > 0) list.addView(TextView(this).apply { text = "Long-press an item to delete it."; setTextColor(Theme.DIM); textSize = 11f; setPadding(0, AppUi.dp(this@ClipboardActivity, 6), 0, 0) })
    }
}
