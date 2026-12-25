package com.tsagent.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject

/** Authenticator: one-time login codes for your accounts. Secrets are encrypted on the phone. Tap a code to copy it. */
class AuthenticatorActivity : Activity() {
    private lateinit var col: LinearLayout
    private val main = Handler(Looper.getMainLooper())
    private val tick = object : Runnable { override fun run() { refreshCodes(); main.postDelayed(this, 1000) } }
    private val codeViews = ArrayList<Pair<TextView, JSONObject>>()
    private lateinit var countdown: TextView
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    override fun onResume() { super.onResume(); main.post(tick) }
    override fun onPause() { main.removeCallbacks(tick); super.onPause() }

    private fun show() {
        col.removeAllViews(); codeViews.clear()
        col.addView(AppUi.header(this, "AUTHENTICATOR", "One-time codes for your sign-in. Tap a code to copy it.", { finish() }))
        countdown = TextView(this).apply { textSize = 12f; setTextColor(Theme.DIM); setPadding(0, 0, 0, dp(8)) }
        col.addView(countdown)
        val items = SecretVault.load(this)
        if (items.isEmpty()) col.addView(TextView(this).apply { text = "No accounts yet. Add one below."; setTextColor(Theme.DIM); textSize = 13f })
        for (item in items) {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); background = AppUi.card(this@AuthenticatorActivity) }
            box.addView(TextView(this).apply { text = item.optString("issuer").ifBlank { item.optString("name") }; textSize = 14f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD) })
            if (item.optString("issuer").isNotBlank()) box.addView(TextView(this).apply { text = item.optString("name"); textSize = 11f; setTextColor(Theme.DIM) })
            val code = TextView(this).apply { textSize = 28f; setTextColor(Theme.G); typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(4), 0, 0)
                setOnClickListener {
                    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("code", text.toString().replace(" ", "")))
                    Toast.makeText(this@AuthenticatorActivity, "Copied", Toast.LENGTH_SHORT).show()
                }
                setOnLongClickListener { deleteItem(item); true }
            }
            codeViews += code to item
            box.addView(code)
            col.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        col.addView(TextView(this).apply { text = "Long-press a code to delete the account."; textSize = 11f; setTextColor(Theme.DIM); setPadding(0, 0, 0, dp(14)) })
        col.addView(TextView(this).apply { text = "ADD ACCOUNT"; textSize = 12f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD) })
        val input = EditText(this).apply { hint = "paste otpauth:// link, or type the secret key"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 14f; minLines = 2
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@AuthenticatorActivity, radius = 14) }
        val issuer = EditText(this).apply { hint = "service name, e.g. Google"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 14f
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@AuthenticatorActivity, radius = 14) }
        val account = EditText(this).apply { hint = "account, e.g. you@example.com"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 14f
            setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@AuthenticatorActivity, radius = 14) }
        col.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(issuer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(account, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        col.addView(AppUi.button(this, "SAVE ACCOUNT", Theme.G) {
            val text = input.text.toString().trim()
            val acc = Totp.parseUri(text) ?: Totp.Account(issuer.text.toString().trim(), account.text.toString().trim(), text.replace(" ", ""))
            val secret = try { Totp.base32Decode(acc.secret); acc.secret } catch (e: Exception) { null }
            if (secret == null || secret.isBlank()) { Toast.makeText(this, "That secret key is not valid", Toast.LENGTH_SHORT).show(); return@button }
            val list = SecretVault.load(this)
            list.add(JSONObject().put("issuer", acc.issuer).put("name", acc.name.ifBlank { "account" }).put("secret", acc.secret))
            SecretVault.save(this, list)
            Toast.makeText(this, "Account added", Toast.LENGTH_SHORT).show()
            show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
    }

    private fun deleteItem(item: JSONObject) {
        val list = SecretVault.load(this).filter { it.optString("secret") != item.optString("secret") }.toMutableList()
        SecretVault.save(this, list)
        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
        show()
    }

    private fun refreshCodes() {
        val left = Totp.secondsLeft()
        countdown.text = "New code in $left s"
        for ((view, item) in codeViews) {
            val raw = try { Totp.code(Totp.base32Decode(item.optString("secret"))) } catch (e: Exception) { "------" }
            view.text = raw.substring(0, minOf(3, raw.length)) + " " + raw.substring(minOf(3, raw.length))
        }
    }
}
