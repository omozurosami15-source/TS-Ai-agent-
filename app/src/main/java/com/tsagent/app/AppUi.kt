package com.tsagent.app

import android.view.View

import android.widget.FrameLayout

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Shared look for TS Agent's own apps: a title bar, cards, and round pill buttons, all from the theme. */
object AppUi {
    fun dp(a: Activity, v: Int) = (v * a.resources.displayMetrics.density).toInt()

    fun titleBar(a: Activity, title: String, subtitle: String): LinearLayout = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(a, 4), dp(a, 6), dp(a, 4), dp(a, 14))
        addView(TextView(a).apply { text = title; textSize = 22f; setTextColor(Theme.G); typeface = Typeface.MONOSPACE; setTypeface(typeface, Typeface.BOLD) })
        addView(TextView(a).apply { text = subtitle; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(a, 4), 0, 0) })
    }

    /** Page header in the reference style: a rounded back button, the title in glowing neon, and a small subtitle. */
    fun header(a: Activity, title: String, subtitle: String, onBack: (() -> Unit)? = null): LinearLayout = LinearLayout(a).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(a, 2), dp(a, 4), dp(a, 2), dp(a, 14))
        if (onBack != null) addView(TextView(a).apply {
            text = "‹"; textSize = 22f; gravity = Gravity.CENTER; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD)
            background = card(a, radius = 14); setOnClickListener { onBack() }
        }, LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)).apply { marginEnd = dp(a, 12) })
        pageIcon(a, title)?.let { addView(it, LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)).apply { marginEnd = dp(a, 10) }) }
        addView(LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(a).apply { text = title.uppercase(); textSize = 22f; setTextColor(Theme.G); typeface = Typeface.create("sans-serif-medium", Typeface.BOLD); setShadowLayer(12f, 0f, 0f, Theme.G) })
            addView(TextView(a).apply { text = subtitle; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(a, 3), 0, 0) })
        }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    fun card(a: Activity, fill: Int = Theme.PANEL, stroke: Int = Theme.G, radius: Int = 18): android.graphics.drawable.Drawable =
        Glow.wrap(GradientDrawable().apply { setColor(fill); setStroke(dp(a, 1), stroke); cornerRadius = dp(a, radius).toFloat() }, stroke)

    fun pill(a: Activity, label: String, selected: Boolean, onTap: () -> Unit): TextView = TextView(a).apply {
        text = label; textSize = 12f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (selected) Theme.BG else Theme.G); setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8))
        background = GradientDrawable().apply { setColor(if (selected) Theme.G else Theme.PANEL); setStroke(dp(a, 1), Theme.G); cornerRadius = dp(a, 20).toFloat() }
        setOnClickListener { onTap() }
    }

    fun button(a: Activity, label: String, color: Int, onTap: () -> Unit): TextView = TextView(a).apply {
        text = Lang.t(a, label)
        text = label; textSize = 14f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
        setTextColor(color); setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14))
        background = Glow.wrap(GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(a, 2), color); cornerRadius = dp(a, 16).toFloat() }, color)
        setOnClickListener { onTap() }
    }

    /** A solid bright button (the main action on the sheet): bright fill, dark bold text. */
    fun solid(a: Activity, label: String, onTap: () -> Unit): TextView = TextView(a).apply {
        text = Lang.t(a, label)
        text = label; textSize = 14f; gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD)
        setTextColor(Theme.BG); setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14))
        background = Glow.wrap(GradientDrawable().apply { setColor(Theme.G); cornerRadius = dp(a, 16).toFloat() }, Theme.G)
        setOnClickListener { onTap() }
    }

    /** The glossy icon from the photo packs for a page, by its title. Null if the page has none. */
    fun pageIcon(a: Activity, title: String): android.widget.ImageView? {
        val t = title.lowercase()
        val key = listOf(
            "সব চ্যাট" to "ui_chat", "chats" to "ui_chat", "কাজের অবস্থা" to "ui_running", "task" to "ui_checklist", "কাজ" to "ui_checklist",
            "মেমোরি" to "ui_brain", "memory" to "ui_brain", "এজেন্ট ড্যাশবোর্ড" to "ui_growth", "dashboard" to "ui_growth", "analytics" to "ui_pie",
            "সেটিংস" to "ui_settings", "অনুমতি" to "ui_shield", "permission" to "ui_shield", "টুল তালিকা" to "ui_sliders", "tool" to "ui_sliders",
            "ফাইল" to "ui_folder", "সোর্স" to "ui_search", "রিপোর্ট" to "ui_pie", "ক্যালেন্ডার" to "ui_calendar", "Notifications" to "ui_bell",
            "App store" to "ui_menu", "মার্কেটপ্লেস" to "ui_growth", "কানেক্টর" to "ui_share", "connector" to "ui_share",
            "আমার ডেটা" to "ui_cloud_upload", "স্বয়ংক্রিয়" to "ui_history", "n8n" to "ui_history", "অটোমেশন" to "ui_history",
            "command" to "command", "agent" to "agent", "background" to "background", "live voice" to "live_voice",
            "search" to "search", "thumbnail" to "thumbnail", "qr" to "codes", "tools" to "tools", "markdown" to "markdown",
            "subtitle" to "subtitles", "shorts" to "shorts", "video generator" to "videogen", "app lock" to "app_lock",
            "apps" to "apps", "settings" to "settings", "plans" to "crown", "notes" to "notes", "calculator" to "calc",
            "converter" to "converter", "clipboard" to "clipboard_app", "files" to "files", "gallery" to "app_gallery",
            "recorder" to "app_recorder", "auto reply" to "auto_reply", "business" to "business", "backup" to "backup",
            "profile" to "personal", "authenticator" to "auth", "encode" to "converter", "vision" to "deep_think", "দৃষ্টি" to "deep_think",
            "animation" to "videogen", "3d" to "videogen", "audio" to "shorts", "compressor" to "video_studio", "phone tools" to "phone_tools",
            "productivity" to "productivity", "profiles" to "personal", "account" to "profile", "google drive" to "backup", "business manager" to "business_manager",
            "ts chat" to "chat", "voice guide" to "live_voice", "ভয়েস গাইড" to "live_voice", "app store" to "apps", "video studio" to "video_studio",
            "ai core" to "crown", "voice studio" to "live_voice", "command center" to "command", "plans" to "crown"
        ).firstOrNull { t.contains(it.first) }?.second ?: return null
        val bmp = try { a.assets.open("icons/$key.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null } ?: return null
        return android.widget.ImageView(a).apply { scaleType = android.widget.ImageView.ScaleType.FIT_CENTER; setImageBitmap(bmp) }
    }
}

/** A green on/off switch like the photos: a rounded track with a round knob. Tap to flip it. */
fun AppUi.toggle(a: Activity, label: String, on: Boolean, onChange: (Boolean) -> Unit): LinearLayout =
    LinearLayout(a).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12))
        background = card(a, radius = 16)
        addView(TextView(a).apply { text = label; textSize = 14f; setTextColor(Theme.TX); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) },
            LinearLayout.LayoutParams(0, -2, 1f))
        val track = FrameLayout(a).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(if (on) 0xFF34D27B.toInt() else 0xFF2A2A44.toInt(), if (on) Theme.C else 0xFF2A2A44.toInt())).apply { cornerRadius = dp(a, 16).toFloat() }
            addView(View(a).apply { background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFFFFFFFF.toInt()) } },
                FrameLayout.LayoutParams(dp(a, 24), dp(a, 24), (if (on) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL).apply { setMargins(dp(a, 4), 0, dp(a, 4), 0) })
        }
        addView(track, LinearLayout.LayoutParams(dp(a, 56), dp(a, 32)))
        setOnClickListener { onChange(!on) }
    }
