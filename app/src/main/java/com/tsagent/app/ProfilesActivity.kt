package com.tsagent.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Profiles: switch between profiles on this phone, add one, or delete one. Each profile has its own data. */
class ProfilesActivity : Activity() {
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
        col.addView(AppUi.header(this, "Profiles", "Each profile keeps its own settings, chats, notes and accounts.", { finish() }))
        val current = Profiles.currentId(this)
        for (p in Profiles.list(this)) {
            val id = p.optString("id"); val name = p.optString("name")
            val on = id == current
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
                background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), if (on) Theme.C else Theme.G); cornerRadius = dp(16).toFloat() }, if (on) Theme.C else Theme.G)
            }
            card.addView(TextView(this).apply { text = name + if (on) "   ·   ACTIVE" else ""; textSize = 16f; setTextColor(Theme.TX); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) })
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, 0) }
            if (!on) row.addView(AppUi.button(this, "SWITCH", Theme.G) { switchTo(id) }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
            if (id != "main") row.addView(AppUi.button(this, "DELETE", Theme.RED) { confirmDelete(id, name) }, LinearLayout.LayoutParams(0, -2, 1f))
            if (row.childCount > 0) card.addView(row)
            col.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        col.addView(AppUi.button(this, "+ ADD PROFILE", Theme.C) { askName() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        col.addView(TextView(this).apply {
            text = "Switching restarts the app with that profile. Deleting a profile removes its data from this phone."
            textSize = 11f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, 0)
        })
    }

    private fun askName() {
        val et = EditText(this).apply { hint = "profile name, e.g. Work"; setTextColor(Theme.TX); setHintTextColor(Theme.DIM); setPadding(dp(20), dp(12), dp(20), dp(12)) }
        AlertDialog.Builder(this).setTitle("New profile").setView(et)
            .setPositiveButton("CREATE") { _, _ ->
                val id = Profiles.add(this, et.text.toString())
                Toast.makeText(this, "Profile created. Switch to it to use it.", Toast.LENGTH_SHORT).show()
                show()
            }
            .setNegativeButton("CANCEL", null).show()
    }

    private fun confirmDelete(id: String, name: String) {
        AlertDialog.Builder(this).setTitle("Delete $name?")
            .setMessage("All its data on this phone will be removed. This cannot be undone.")
            .setPositiveButton("DELETE") { _, _ -> Profiles.delete(this, id); show() }
            .setNegativeButton("CANCEL", null).show()
    }

    /** Switching restarts the whole app, so every screen and service reads the new profile. */
    private fun switchTo(id: String) {
        Profiles.switchTo(this, id)
        val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(i)
        finishAffinity()
    }
}
