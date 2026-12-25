package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Log in or sign up with the TS Agent account on the website, or continue with Google (opens the website's Google sign-in). */
class LoginActivity : Activity() {
    private lateinit var col: LinearLayout
    private var signUp = false
    private var status = ""
    private fun dp(v: Int) = AppUi.dp(this, v)
    private fun prefs() = Profiles.prefs(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(16), dp(18), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        handle(intent)
        show()
    }

    override fun onNewIntent(intent: Intent?) { super.onNewIntent(intent); handle(intent) }

    /** Google sign-in comes back as tsagent://auth?token=...&name=...&email=... */
    private fun handle(i: Intent?) {
        val data: Uri = i?.data ?: return
        if (data.scheme != "tsagent" || data.host != "auth") return
        val token = data.getQueryParameter("token").orEmpty()
        if (token.isBlank()) return
        save(token, data.getQueryParameter("name").orEmpty(), data.getQueryParameter("email").orEmpty())
        Toast.makeText(this, "Signed in", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun save(token: String, name: String, email: String) {
        val enc = try { SecretVault.encryptString(token) } catch (e: Exception) { "" }
        prefs().edit().putString("auth_token_enc", enc).remove("auth_token").putString("auth_email", email)
            .apply { if (name.isNotBlank()) putString("user_name", name) }.apply()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Account", "Log in or create your TS Agent account.", { finish() }))
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.addView(AppUi.pill(this, "LOG IN", !signUp) { signUp = false; show() }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(4), 0) })
        tabs.addView(AppUi.pill(this, "SIGN UP", signUp) { signUp = true; show() }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), 0, 0, 0) })
        col.addView(tabs, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

        val name = if (signUp) field("Your name") else null
        val email = field("Email")
        val pass = field("Password (8 or more characters)", password = true)
        name?.let { col.addView(it, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }) }
        col.addView(email, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        col.addView(pass, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        col.addView(AppUi.button(this, if (signUp) "CREATE ACCOUNT" else "LOG IN", Theme.G) {
            val e = email.text.toString().trim(); val p = pass.text.toString()
            if (e.isBlank() || p.length < 8) { status = "Enter your email and a password of 8 or more characters."; show(); return@button }
            status = "Please wait..."; show()
            Thread {
                val res = call(if (signUp) "signup" else "login", e, p, name?.text?.toString()?.trim().orEmpty())
                runOnUiThread {
                    if (res.first) { save(res.second, res.third, e); status = "Signed in as ${res.third.ifBlank { e }}"; show(); finish() }
                    else { status = res.second; show() }
                }
            }.start()
        }, LinearLayout.LayoutParams(-1, -2))

        col.addView(TextView(this).apply { text = "or"; textSize = 12f; setTextColor(Theme.DIM); gravity = Gravity.CENTER; setPadding(0, dp(14), 0, dp(14)) })
        col.addView(AppUi.button(this, "CONTINUE WITH GOOGLE", Theme.C) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Config.AUTH_BASE + "/google_start.php?app=1")))
        }, LinearLayout.LayoutParams(-1, -2))
        if (status.isNotEmpty()) col.addView(TextView(this).apply { text = status; textSize = 13f; setTextColor(Theme.TX); gravity = Gravity.CENTER; setPadding(0, dp(14), 0, 0) })
        val token = prefs().getString("auth_token_enc", "").orEmpty()
        if (token.isNotBlank()) col.addView(AppUi.button(this, "LOG OUT", Theme.RED) {
            prefs().edit().remove("auth_token_enc").remove("auth_token").remove("auth_email").apply(); status = "Logged out."; show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(TextView(this).apply {
            text = "Forgot password?"; textSize = 13f; setTextColor(Theme.C); gravity = Gravity.CENTER; setPadding(0, dp(14), 0, 0)
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Config.AUTH_BASE + "/forgot.php"))) }
        })
    }

    /** Returns (ok, token-or-error, name). */
    private fun call(action: String, email: String, pass: String, name: String): Triple<Boolean, String, String> = try {
        val c = (URL(Config.AUTH_BASE + "/auth.php?action=$action").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 20000; readTimeout = 30000
            setRequestProperty("Content-Type", "application/json"); doOutput = true
            outputStream.use { it.write(JSONObject().put("email", email).put("password", pass).put("name", name).toString().toByteArray(Charsets.UTF_8)) }
        }
        val code = c.responseCode
        val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: "{}"
        val j = JSONObject(text)
        if (code in 200..299) Triple(true, j.optString("token"), j.optString("name"))
        else Triple(false, j.optString("error", "Could not connect. Check the website is running."), "")
    } catch (e: Exception) { Triple(false, "Could not connect. Check the website is running.", "") }

    private fun field(hint: String, password: Boolean = false) = EditText(this).apply {
        this.hint = hint; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); textSize = 15f
        if (password) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
    }
}
