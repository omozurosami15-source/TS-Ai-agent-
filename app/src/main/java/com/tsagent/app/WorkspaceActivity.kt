package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** TS AGENT, AI Workspace: one menu for the whole app, grouped the way the owner described. Each item opens an existing screen. */
class WorkspaceActivity : Activity() {
    private lateinit var col: LinearLayout
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        col.addView(AppUi.header(this, "TS AGENT · AI Workspace", "কাজ বেছে নিন, অথবা MISS SARA-কে সরাসরি লিখুন।", { finish() }))
        col.addView(AppUi.button(this, "Home dashboard", Theme.G) { startActivity(Intent(this, DashboardHomeActivity::class.java)) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        col.addView(AppUi.solid(this, "Ask MISS SARA") { startActivity(Intent(this, ChatPageActivity::class.java)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        group("AI Agents", listOf(
            "Computer Use" to { startActivity(Intent(this, BrowserSandboxActivity::class.java)) },
            "Developer" to { startActivity(Intent(this, DevToolsActivity::class.java)) },
            "Web Research" to { startActivity(Intent(this, SourceCheckActivity::class.java)) },
            "Business" to { startActivity(Intent(this, ReportActivity::class.java)) },
            "Content Creator" to { startActivity(Intent(this, SocialToolsActivity::class.java)) },
            "File Manager" to { startActivity(Intent(this, FileToolsActivity::class.java)) },
            "Phone Agent" to { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            "Automation" to { startActivity(Intent(this, ScheduleActivity::class.java)) },
            "Multi-Agent" to { startActivity(Intent(this, AgentRolesActivity::class.java)) },
            "AI Memory" to { startActivity(Intent(this, MemoryActivity::class.java)) },
            "Analytics" to { startActivity(Intent(this, AgentDashboardActivity::class.java)) },
            "Agent Activity" to { startActivity(Intent(this, TaskMonitorActivity::class.java)) }
        ))
        group("Language", listOf(
            "Language" to { Lang.set(this, !Lang.isBangla(this)); recreate() }
        ))
        group("Connect", listOf(
            "কানেক্টর (সব সেবা)" to { startActivity(Intent(this, ConnectorsActivity::class.java)) }
        ))
        group("Tools", listOf(
            "Image and logo" to { startActivity(Intent(this, ImageMakerActivity::class.java)) },
            "ভয়েস স্টুডিও" to { startActivity(Intent(this, VoiceStudioActivity::class.java)) },
            "AI চার্ট" to { startActivity(Intent(this, ChartStudioActivity::class.java)) },
            "সার্ভার ঠিকানা" to { startActivity(Intent(this, ServerSettingsActivity::class.java)) },
            "প্রোমো স্টুডিও" to { startActivity(Intent(this, PromoStudioActivity::class.java)) },
            "পাবলিশ সেন্টার" to { startActivity(Intent(this, PublishCenterActivity::class.java)) },
            "কনটেন্ট পাইপলাইন" to { startActivity(Intent(this, ContentPipelineActivity::class.java)) },
            "ব্যাচ কনটেন্ট (১০টি পর্যন্ত)" to { startActivity(Intent(this, BatchContentActivity::class.java)) },
            "PDF" to { startActivity(Intent(this, PdfToolsActivity::class.java)) },
            "Permissions" to { startActivity(Intent(this, PermissionPolicyActivity::class.java)) },
            "Storage" to { startActivity(Intent(this, StorageAnalyzerActivity::class.java)) }
        ))
    }

    /** Icon from the app's icon sheet for each workspace item. */
    private val iconFor = mapOf(
        "Ask MISS SARA" to "ui_chat.png", "Home dashboard" to "ui_menu.png",
        "Computer Use" to "ui_phone.png", "Developer" to "ui_doc.png", "Web Research" to "ui_search.png",
        "Business" to "ui_growth.png", "Content Creator" to "ui_photo.png", "File Manager" to "ui_folder.png",
        "Phone Agent" to "ui_phone.png", "Automation" to "ui_history.png", "Multi-Agent" to "ui_people.png",
        "AI Memory" to "ui_brain.png", "Analytics" to "ui_pie.png", "Agent Activity" to "ui_running.png",
        "কানেক্টর (সব সেবা)" to "ui_share.png", "Image and logo" to "ui_photo.png", "PDF" to "ui_pdf.png",
        "Permissions" to "ui_shield.png", "Storage" to "ui_cloud_upload.png")

    private fun iconRow(label: String, action: () -> Unit): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10)); background = AppUi.card(this@WorkspaceActivity, radius = 16)
        iconFor[label]?.let { f ->
            try {
                val bmp = assets.open("icons/$f").use { android.graphics.BitmapFactory.decodeStream(it) }
                addView(android.widget.ImageView(this@WorkspaceActivity).apply { setImageBitmap(bmp) }, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(12) })
            } catch (e: Exception) { }
        }
        addView(TextView(this@WorkspaceActivity).apply { text = Lang.t(this@WorkspaceActivity, label); textSize = 15f; setTextColor(Theme.TX) }, LinearLayout.LayoutParams(0, -2, 1f))
        setOnClickListener { action() }
    }

    private fun group(title: String, items: List<Pair<String, () -> Unit>>) {
        col.addView(TextView(this).apply { text = title; textSize = 15f; setTextColor(Theme.C); setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, dp(16), 0, dp(4)) })
        for ((label, action) in items) col.addView(iconRow(label) { action() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
    }
}
