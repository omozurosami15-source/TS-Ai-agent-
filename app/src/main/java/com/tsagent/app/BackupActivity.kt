package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Backup and restore page. Backups are encrypted with a passphrase you choose; restore replaces the current settings. */
class BackupActivity : Activity() {
    private val green = Theme.G
    private val cyan = Theme.C
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "Backup & Restore", "Neon tools for your phone.", { finish() }))
        col.addView(text("Saves settings, notes, customers, business data and website projects, encrypted with your passphrase. Keep the passphrase safe: without it the backup cannot be opened.", 13f, 0xFF9BB5A8.toInt()).apply { setPadding(0, dp(4), 0, dp(14)) })
        col.addView(button("CREATE ENCRYPTED BACKUP", green) { askPass(true) })
        col.addView(button("RESTORE FROM BACKUP", cyan) { askPass(false) })
        col.addView(text("Restore replaces the current settings and data on this phone.", 12f, Theme.A).apply { setPadding(0, dp(12), 0, 0) })
    }

    private fun askPass(create: Boolean) {
        val box = EditText(this).apply { hint = "backup passphrase, 8 or more characters"; setTextColor(Color.WHITE); setHintTextColor(0xFF6F8577.toInt()) }
        AlertDialog.Builder(this).setTitle(if (create) "Create backup" else "Restore backup").setView(box)
            .setPositiveButton("GO") { _, _ ->
                val pass = box.text.toString()
                if (pass.length < 8) { toast("Use 8 or more characters"); return@setPositiveButton }
                if (create) createBackup(pass) else confirmRestore(pass)
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private fun createBackup(pass: String) {
        Thread {
            val res = try {
                val bytes = Backup.export(this, pass)
                val name = "ts-agent-backup-" + (System.currentTimeMillis() / 1000) + ".tsbk"
                if (FileOut.save(this, name, bytes) == null) "Could not save the backup." else "Backup saved to Downloads/TS Agent."
            } catch (e: Exception) { "Backup failed: " + (e.message ?: "") }
            runOnUiThread { toast(res) }
        }.start()
    }

    /** Restore needs a picked backup. Asks first, because it replaces the current data. */
    private fun confirmRestore(pass: String) {
        AlertDialog.Builder(this).setTitle("Replace current data?")
            .setMessage("The data on this phone will be replaced by the backup you pick next.")
            .setPositiveButton("CONTINUE") { _, _ ->
                pendingPass = pass
                startActivityForResult(android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("*/*"), 62)
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private var pendingPass = ""

    override fun onActivityResult(req: Int, res: Int, data: android.content.Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 62 || res != RESULT_OK) return
        val uri = data?.data ?: return
        Thread {
            val msg = try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw Exception("Could not read the backup.")
                Backup.restore(this, bytes, pendingPass)
                "Restored. Close and open the app to see everything."
            } catch (e: Exception) { e.message ?: "Restore failed." }
            runOnUiThread { toast(msg) }
        }.start()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun box(stroke: Int, fill: Int) = GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(18).toFloat() }
    private fun button(label: String, color: Int, onTap: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13.5f; setTextColor(Theme.BG); setTypeface(typeface, Typeface.BOLD); gravity = Gravity.CENTER
        setPadding(dp(14), dp(14), dp(14), dp(14)); background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(color, Theme.C)).apply { cornerRadius = dp(26).toFloat() }
        setOnClickListener { onTap() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
}
