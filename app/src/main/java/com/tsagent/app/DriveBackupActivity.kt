package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.auth.api.signin.GoogleSignIn

/** Google Drive backup page: sign in with Google, back up the encrypted data to Drive, or restore it. */
class DriveBackupActivity : Activity() {
    private lateinit var col: LinearLayout
    private var status = ""
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    override fun onResume() { super.onResume(); if (::col.isInitialized) show() }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "Google Drive backup", "Your encrypted backup goes to a private app folder in your Drive.", { finish() }))
        val acc = DriveBackup.signedIn(this)
        val info = if (acc != null) "Signed in as ${acc.email}" else "Not signed in"
        col.addView(card(info))
        if (acc == null) {
            col.addView(AppUi.button(this, "SIGN IN WITH GOOGLE", Theme.G) {
                startActivityForResult(GoogleSignIn.getClient(this, DriveBackup.signInOptions()).signInIntent, 401)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        } else {
            col.addView(AppUi.toggle(this, "শুধু বর্তমান প্রোফাইল ব্যাকআপ", Profiles.prefs(this).getBoolean("drive_current_only", false)) { next ->
                Profiles.prefs(this).edit().putBoolean("drive_current_only", next).apply(); show()
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
            col.addView(AppUi.button(this, "BACK UP TO DRIVE", Theme.G) { askPass(true) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
            col.addView(AppUi.button(this, "BACK UP GALLERY TO DRIVE", Theme.C) { askPass(true, gallery = true) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            col.addView(AppUi.button(this, "RESTORE GALLERY FROM DRIVE", Theme.C) { askPass(false, gallery = true) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            col.addView(AppUi.button(this, "RESTORE FROM DRIVE", Theme.C) { askPass(false) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            col.addView(AppUi.button(this, "SIGN OUT", Theme.RED) {
                GoogleSignIn.getClient(this, DriveBackup.signInOptions()).signOut().addOnCompleteListener { status = "Signed out."; show() }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        if (status.isNotEmpty()) col.addView(card(status), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(TextView(this).apply {
            text = "Use the same passphrase for backup and restore. Without it the backup cannot be opened."
            textSize = 11f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, 0)
        })
    }

    private fun askPass(backup: Boolean, gallery: Boolean = false) {
        val et = EditText(this).apply { hint = "passphrase"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(dp(20), dp(12), dp(20), dp(12)) }
        AlertDialog.Builder(this).setTitle(if (backup) "Passphrase for the backup" else "Passphrase for the restore")
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                val pass = et.text.toString()
                if (pass.length < 6) { Toast.makeText(this, "Use at least 6 characters.", Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                if (gallery) runGallery(pass, backup) else if (backup) runBackup(pass) else runRestore(pass)
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private fun runGallery(pass: String, backup: Boolean) {
        val acc = DriveBackup.signedIn(this) ?: return
        status = "Working on the gallery... keep the app open."; show()
        Thread {
            val msg = try {
                if (backup) MediaBackup.upload(this, acc, pass) { p -> runOnUiThread { status = p } }
                else MediaBackup.restore(this, acc, pass) { p -> runOnUiThread { status = p } }
            } catch (e: Exception) { "Gallery backup failed: " + (e.message ?: "") }
            runOnUiThread { status = msg; show() }
        }.start()
    }

    private fun runBackup(pass: String) {
        val acc = DriveBackup.signedIn(this) ?: return
        status = "Backing up..."; show()
        Thread {
            val msg = try { DriveBackup.upload(this, acc, Backup.export(this, pass, Profiles.prefs(this).getBoolean("drive_current_only", false))) } catch (e: Exception) { ProblemLog.add(this@DriveBackupActivity, "drive backup", e.message ?: "unknown error"); "Backup failed: " + (e.message ?: "") }
            runOnUiThread { status = msg; show() }
        }.start()
    }

    private fun runRestore(pass: String) {
        val acc = DriveBackup.signedIn(this) ?: return
        status = "Restoring..."; show()
        Thread {
            val msg = try { Backup.restore(this, DriveBackup.download(this, acc), pass); "Restored. Close and open the app to see everything." } catch (e: Exception) { e.message ?: "Restore failed." }
            runOnUiThread { status = msg; show() }
        }.start()
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 401) return
        try {
            GoogleSignIn.getSignedInAccountFromIntent(data).getResult(com.google.android.gms.common.api.ApiException::class.java)
            status = "Signed in with Google."
        } catch (e: Exception) { status = "Google sign-in did not finish." }
        show()
    }

    private fun card(s: String) = TextView(this).apply {
        text = s; textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(12), dp(14), dp(12))
        background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(16).toFloat() }, Theme.G)
    }
}
