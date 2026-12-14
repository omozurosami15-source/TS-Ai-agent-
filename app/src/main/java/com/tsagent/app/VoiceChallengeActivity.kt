package com.tsagent.app

import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** The voice step after the PIN: say the phrase you set. Only a correct phrase opens the app. */
class VoiceChallengeActivity : Activity() {
    private lateinit var status: TextView
    private var pkg: String = ""
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pkg = intent.getStringExtra("pkg") ?: ""
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(24), dp(24), dp(24), dp(24)); setBackgroundColor(Theme.BG) }
        setContentView(col)
        col.addView(TextView(this).apply { text = "SAY THE PHRASE"; textSize = 20f; setTextColor(Theme.G); typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER })
        status = TextView(this).apply { textSize = 15f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(16)) }
        col.addView(status)
        col.addView(AppUi.button(this, "SPEAK", Theme.G) { listen() }, LinearLayout.LayoutParams(-1, -2))
        col.addView(TextView(this).apply { text = "CANCEL"; textSize = 13f; setTextColor(Theme.C); gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0); setOnClickListener { finish() } })
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 97)
        else listen()
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 97 && res.firstOrNull() == PackageManager.PERMISSION_GRANTED) listen() else status.text = "Microphone permission is needed for the voice step."
    }

    private fun listen() {
        status.text = "Listening..."
        val i = android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        try { startActivityForResult(i, 98) } catch (e: Exception) { status.text = "Speech is not available on this phone." }
    }

    override fun onActivityResult(req: Int, res: Int, data: android.content.Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 98) return
        val heard = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
        if (heard.isNotEmpty() && AppLock.checkVoice(this, heard)) {
            if (pkg.isNotEmpty()) AppLock.markUnlocked(pkg)
            Toast.makeText(this, "Unlocked", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            status.text = "That phrase did not match. Try again."
        }
    }
}
