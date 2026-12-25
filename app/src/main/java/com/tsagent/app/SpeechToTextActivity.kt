package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Speech to Text: speak, and the words appear as text. Uses the phone's own speech recognition (free, no API key).
 * Bangla and English are both accepted.
 */
class SpeechToTextActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var out: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)
    private val req = 621

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "Speech to Text", "কথা বলুন, লেখা হয়ে যাবে। ফোনের নিজের স্বীকৃতি ব্যবহার হয়, কোনো খরচ নেই।", { finish() }))
        col.addView(AppUi.solid(this, "বলুন") {
            startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "বলুন..."), req)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        out = TextView(this).apply { textSize = 16f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f); setPadding(dp(14), dp(14), dp(14), dp(14)); minHeight = dp(120)
            background = AppUi.card(this@SpeechToTextActivity, radius = 16) }
        col.addView(out, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.button(this, "কপি করো", Theme.C) {
            val cm = getSystemService(android.content.ClipboardManager::class.java)
            cm.setPrimaryClip(android.content.ClipData.newPlainText("speech", out.text))
            Toast.makeText(this, "কপি হয়েছে", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    override fun onActivityResult(r: Int, res: Int, data: Intent?) {
        super.onActivityResult(r, res, data)
        if (r == req && res == RESULT_OK) out.text = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
    }
}
