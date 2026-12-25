package com.tsagent.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * TS AGENT dashboard, drawn to match the reference design: header, greeting, prompt box, quick actions,
 * running task ring, recent chats, agent status, usage and a 7-day chart, and the bottom bar.
 * Every number comes from the phone's own records.
 */
class DashboardHomeActivity : Activity() {
    private val green = 0xFF00FF9C.toInt()
    private val cyan = 0xFF22D3EE.toInt()
    private val panel = 0xE60B1A17.toInt()
    private val muted = 0xFF8FA6A0.toInt()
    private val white = 0xFFEAF6F1.toInt()
    private lateinit var body: LinearLayout

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF050C0A.toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFF050C0A.toInt()) }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
        root.addView(ScrollView(this).apply { isFillViewport = true; addView(body) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(bottomBar(), LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
        build()
    }

    private fun neon(radius: Int = 22, stroke: Int = green, fill: Int = panel): GradientDrawable =
        GradientDrawable().apply { setColor(fill); setStroke(dp(2), stroke); cornerRadius = dp(radius).toFloat() }

    private fun text(s: String, size: Float, color: Int = white, bold: Boolean = false): TextView = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun lp(w: Int = -1, h: Int = -2, top: Int = 0): LinearLayout.LayoutParams = LinearLayout.LayoutParams(w, h).apply { topMargin = dp(top) }

    private fun sectionHead(icon: String, title: String, right: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        addView(ImageView(this@DashboardHomeActivity).apply { setImageDrawable(bitmapAsset(icon)) }, LinearLayout.LayoutParams(dp(22), dp(22)))
        addView(text("  $title", 16f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        addView(text("$right »", 13f, green))
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(12)); background = neon()
    }

    private fun bitmapAsset(name: String): BitmapDrawable? = try {
        assets.open("icons/$name").use { BitmapFactory.decodeStream(it) }?.let { BitmapDrawable(resources, it) }
    } catch (e: Exception) { null }

    private fun build() {
        body.removeAllViews()
        // header: logo ring, TS AGENT, gear
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = ImageView(this).apply { setImageDrawable(bitmapAsset("app_tsagent.png")); background = neon(60, green, 0xFF071410.toInt()); setPadding(dp(4), dp(4), dp(4), dp(4)) }
        head.addView(logo, LinearLayout.LayoutParams(dp(64), dp(64)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        titles.addView(TextView(this).apply {
            text = android.text.SpannableString("TS AGENT").apply {
                setSpan(android.text.style.ForegroundColorSpan(white), 0, 2, 0)
                setSpan(android.text.style.ForegroundColorSpan(green), 3, 8, 0)
            }
            textSize = 26f; setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        titles.addView(text("Smart Assistant for You", 13f, muted))
        head.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(ImageView(this).apply {
            setImageDrawable(bitmapAsset("ui_settings.png")); setPadding(dp(10), dp(10), dp(10), dp(10))
            background = neon(40, green, 0xFF071410.toInt())
            setOnClickListener { startActivity(Intent(this@DashboardHomeActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("open_page", "SETTINGS")) }
        }, LinearLayout.LayoutParams(dp(56), dp(56)))
        body.addView(head, lp())

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greet = when { hour < 12 -> "শুভ সকাল!"; hour < 17 -> "শুভ দুপুর!"; else -> "শুভ সন্ধ্যা!" }
        body.addView(TextView(this).apply {
            text = android.text.SpannableString("☀  $greet MISS SARA আপনার সাথে আছে।").apply {
                val s = text.indexOf("MISS SARA"); setSpan(android.text.style.ForegroundColorSpan(green), s, s + 9, 0)
            }
            textSize = 14f; setTextColor(white); gravity = Gravity.CENTER
        }, lp(top = 8))

        // prompt box
        val prompt = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(8), dp(8), dp(8)); background = neon(30) }
        prompt.addView(text("✎", 18f, muted), LinearLayout.LayoutParams(dp(28), -2))
        val input = EditText(this).apply { hint = "কী করতে চান লিখুন বা বলুন..."; setHintTextColor(muted); setTextColor(white); textSize = 14f; background = null; setSingleLine(true) }
        prompt.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        prompt.addView(ImageView(this).apply { setImageDrawable(bitmapAsset("ui_mic_round.png")) }, LinearLayout.LayoutParams(dp(36), dp(36)))
        prompt.addView(TextView(this).apply {
            text = "পাঠাও ➤"; textSize = 14f; setTextColor(0xFF03130C.toInt()); gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD); background = GradientDrawable().apply { setColor(green); cornerRadius = dp(22).toFloat() }
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener { startActivity(Intent(this@DashboardHomeActivity, ChatPageActivity::class.java).putExtra("prefill", input.text.toString().trim())) }
        })
        body.addView(prompt, lp(top = 10))

        // quick actions
        val quick = card().apply { addView(sectionHead("ui_sun.png", "দ্রুত কাজ", "Quick Actions")) }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
        val items = listOf(
            Triple("ছবি/ভিডিও", "Photo/Video", "ui_photo.png") to ChatPageActivity::class.java,
            Triple("কথা বলো", "Speak", "ui_mic.png") to ChatPageActivity::class.java,
            Triple("কাজ", "Task", "ui_briefcase.png") to TaskMonitorActivity::class.java,
            Triple("এজেন্ট", "Agent", "ui_robot.png") to AgentRolesActivity::class.java,
            Triple("মেমোরি", "Memory", "ui_brain.png") to MemoryActivity::class.java)
        for ((info, target) in items) {
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(2), dp(8), dp(2), dp(8)); background = neon(16, cyan, 0xFF081A18.toInt())
                setOnClickListener { startActivity(Intent(this@DashboardHomeActivity, target)) }
            }
            tile.addView(ImageView(this).apply { setImageDrawable(bitmapAsset(info.third)); scaleType = ImageView.ScaleType.FIT_CENTER }, LinearLayout.LayoutParams(dp(44), dp(44)))
            tile.addView(text(info.first, 11f, white, true).apply { gravity = Gravity.CENTER })
            tile.addView(text(info.second, 9f, muted).apply { gravity = Gravity.CENTER })
            row.addView(tile, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        quick.addView(row)
        body.addView(quick, lp(top = 12))

        // running task with ring
        val running = card().apply { addView(sectionHead("ui_running.png", "চলমান কাজ", "View All")) }
        val tasks = TaskEngine.list(this)
        val active = tasks.firstOrNull { it.optString("state") in listOf("RUNNING", "PLANNING", "WAITING_APPROVAL", "VERIFYING") }
        val rr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, 0) }
        val pct = active?.let { AdvancedFeatures.progressPercent(it) } ?: 0
        rr.addView(RingView(this, pct), LinearLayout.LayoutParams(dp(92), dp(92)))
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        val nameRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        nameRow.addView(text(active?.optString("goal")?.take(28) ?: "কোনো কাজ চলছে না", 15f, white, true))
        if (active != null) nameRow.addView(text("  ● " + TaskEngine.statusLabel(active.optString("state")), 11f, green).apply { setPadding(dp(8), dp(2), dp(8), dp(2)); background = GradientDrawable().apply { setColor(0xFF0C3A24.toInt()); cornerRadius = dp(12).toFloat() } })
        info.addView(nameRow)
        info.addView(text(if (active != null) "ID: " + TaskEngine.displayId(active) else "নতুন কাজ দিলে এখানে দেখাবে", 11f, muted))
        info.addView(ProgressBarView(this, pct / 100f), lp(-1, dp(8), 10))
        rr.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        running.addView(rr)
        body.addView(running, lp(top = 12))

        // recent chats
        val chats = card().apply { addView(sectionHead("ui_chat.png", "সাম্প্রতিক চ্যাট", "View All")) }
        val recent = ChatHistory.ordered(this).take(3)
        if (recent.isEmpty()) chats.addView(text("এখনো কোনো চ্যাট নেই।", 12f, muted))
        for (c in recent) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(4)) }
            r.addView(text("◉", 22f, cyan), LinearLayout.LayoutParams(dp(40), dp(40)))
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(text(c.optString("title"), 14f, white, true))
            col.addView(text(SimpleDateFormat("d MMM, h:mm a", Locale.US).format(Date(c.optLong("t"))), 11f, muted))
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(text(if (c.optBoolean("pinned")) "📌" else "", 14f, green))
            chats.addView(r)
        }
        body.addView(chats, lp(top = 12))

        // agent status
        val agents = card().apply { addView(sectionHead("ui_people.png", "এজেন্টের অবস্থা", "All Agents")) }
        val hourAgo = System.currentTimeMillis() - 3600_000L
        val awake = AgentBus.list(this).filter { it.optLong("t") >= hourAgo }.map { it.optString("from") }.toSet()
        val roleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
        for (r in AgentRoles.roles.take(4)) {
            val on = r.id in awake
            val cell = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
            cell.addView(text((if (on) "●  " else "●  ") + r.name, 12f, white, true).apply { setTextColor(if (on) green else muted) })
            cell.addView(text(if (on) "Online" else "Offline", 10f, muted))
            roleRow.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
        }
        agents.addView(roleRow)
        body.addView(agents, lp(top = 12))

        // usage and 7-day chart
        val two = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val usage = card().apply { addView(sectionHead("ui_growth.png", "ব্যবহারের হিসাব", "")) }
        val done = tasks.count { it.optString("state") == "DONE" }
        val failed = tasks.count { it.optString("state") == "FAILED" || it.optString("state") == "STUCK" }
        for ((label, value, dot) in listOf(Triple("মোট কাজ", tasks.size.toString(), green), Triple("শেষ", done.toString(), cyan), Triple("ব্যর্থ", failed.toString(), 0xFFFF4D6D.toInt()), Triple("মেমোরি", MemoryStore.list(this).size.toString(), 0xFFB07CFF.toInt()))) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(6), 0, 0) }
            r.addView(text("●", 10f, dot), LinearLayout.LayoutParams(dp(14), -2))
            r.addView(text(label, 12f, white), LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(text(value, 12f, white, true))
            usage.addView(r)
        }
        two.addView(usage, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(6), 0) })
        val week = card().apply { addView(sectionHead("ui_calendar.png", "গত ৭ দিন", "")) }
        val days = (6 downTo 0).map { back ->
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -back); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            val from = c.timeInMillis
            Triple(SimpleDateFormat("d", Locale.US).format(Date(from)) + "\n" + SimpleDateFormat("MMM", Locale.US).format(Date(from)), tasks.count { it.optLong("created") in from until (from + 86_400_000L) }, Unit)
        }
        week.addView(BarsView(this, days.map { it.second.toFloat() }, days.map { it.first }), lp(-1, dp(120), 6))
        two.addView(week, LinearLayout.LayoutParams(0, -2, 1f))
        body.addView(two, lp(top = 12))
    }

    private fun bottomBar(): LinearLayout {
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(dp(4), dp(8), dp(4), dp(10)); setBackgroundColor(0xFF081311.toInt()) }
        val items = listOf(Triple("ui_sun.png", "হোম", DashboardHomeActivity::class.java), Triple("ui_chat.png", "চ্যাট", ChatPageActivity::class.java), Triple("ui_robot.png", "এজেন্ট", AgentRolesActivity::class.java), Triple("ui_checklist.png", "কাজ", TaskMonitorActivity::class.java), Triple("ui_people.png", "প্রোফাইল", MainActivity::class.java))
        for ((i, item) in items.withIndex()) {
            val active = i == 0
            bar.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                addView(ImageView(this@DashboardHomeActivity).apply { setImageDrawable(bitmapAsset(item.first)); alpha = if (active) 1f else 0.6f }, LinearLayout.LayoutParams(dp(26), dp(26)).apply { gravity = Gravity.CENTER_HORIZONTAL })
                addView(text(item.second, 11f, if (active) green else muted).apply { gravity = Gravity.CENTER })
                if (active) addView(View(this@DashboardHomeActivity).apply { setBackgroundColor(green) }, LinearLayout.LayoutParams(dp(56), dp(3)).apply { topMargin = dp(4) })
                setOnClickListener { if (!active) startActivity(Intent(this@DashboardHomeActivity, item.third)) }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        return bar
    }

    /** Circular progress ring, drawn. */
    private inner class RingView(ctx: android.content.Context, private val percent: Int) : View(ctx) {
        private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(7).toFloat(); color = 0xFF173A30.toInt() }
        private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(7).toFloat(); color = green; strokeCap = Paint.Cap.ROUND }
        private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = white; textSize = dp(22).toFloat(); textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD }
        override fun onDraw(c: Canvas) {
            val pad = dp(6).toFloat(); val r = RectF(pad, pad, width - pad, height - pad)
            c.drawArc(r, 0f, 360f, false, track)
            c.drawArc(r, -90f, 360f * percent / 100f, false, arc)
            c.drawText("$percent%", width / 2f, height / 2f + dp(8), label)
        }
    }

    /** Thin progress bar. */
    private inner class ProgressBarView(ctx: android.content.Context, private val frac: Float) : View(ctx) {
        private val back = Paint().apply { color = 0xFF173A30.toInt() }
        private val front = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green }
        override fun onDraw(c: Canvas) {
            val r = height / 2f
            c.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), r, r, back)
            c.drawRoundRect(RectF(0f, 0f, width * frac.coerceIn(0f, 1f), height.toFloat()), r, r, front)
        }
    }

    /** Seven bars with their labels. */
    private inner class BarsView(ctx: android.content.Context, private val values: List<Float>, private val labels: List<String>) : View(ctx) {
        private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green }
        private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = dp(10).toFloat(); textAlign = Paint.Align.CENTER }
        private val grid = Paint().apply { color = 0xFF1B3A32.toInt(); pathEffect = DashPathEffect(floatArrayOf(dp(4).toFloat(), dp(4).toFloat()), 0f) }
        override fun onDraw(c: Canvas) {
            val max = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
            val chartH = height * 0.70f; val slot = width / values.size.toFloat()
            c.drawLine(0f, chartH, width.toFloat(), chartH, grid)
            for ((i, v) in values.withIndex()) {
                val h = chartH * v / max
                val x = i * slot + slot * 0.2f
                c.drawRoundRect(RectF(x, chartH - h, x + slot * 0.6f, chartH), dp(4).toFloat(), dp(4).toFloat(), bar)
                val lines = labels[i].split("\n")
                c.drawText(lines[0], i * slot + slot / 2f, chartH + dp(14), txt)
                if (lines.size > 1) c.drawText(lines[1], i * slot + slot / 2f, chartH + dp(26), txt)
            }
        }
    }
}
