package com.tsagent.app

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

/**
 * Learning course: three choices (device, hours a day, material), then the course plan.
 * "Start my course" saves the daily routine as tasks in the Task List.
 */
class CourseActivity : Activity() {
    private lateinit var col: LinearLayout
    private val questions = listOf(
        "১. তোমার কাছে কোন ডিভাইস আছে?" to listOf("শুধু Android মোবাইল", "Windows PC / Laptop", "মোবাইল ও কম্পিউটার দুটোই"),
        "২. প্রতিদিন কত ঘণ্টা শিখবে?" to listOf("১ ঘণ্টা", "২ ঘণ্টা", "৩–৪ ঘণ্টা"),
        "৩. কোর্সের উপকরণ কীভাবে চাও?" to listOf("প্রতিটি অধ্যায়ের PDF + ভিডিও + কোড", "একটি সম্পূর্ণ বাংলা PDF বই", "সম্পূর্ণ কোর্স + প্র্যাকটিক্যাল প্রজেক্ট")
    )
    private val answers = IntArray(3) { -1 }
    private var started = false
    private fun dp(v: Int) = AppUi.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RecentLog.add(this, "Learning Academy")
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Theme.BG); addView(col) })
        show()
    }

    private fun show() {
        col.removeAllViews()
        col.addView(AppUi.header(this, "কোর্স", "নিজে শূন্য থেকে Website ও Android App তৈরি করতে শেখা।", { finish() }))
        questions.forEachIndexed { qi, (q, opts) ->
            col.addView(TextView(this).apply { text = q; textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(14), 0, dp(6)) })
            opts.forEachIndexed { oi, o ->
                val on = answers[qi] == oi
                col.addView(TextView(this).apply {
                    text = (if (on) "◉  " else "○  ") + o; textSize = 14f; setTextColor(if (on) Theme.BG else Theme.TX)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    background = GradientDrawable().apply { setColor(if (on) Theme.G else Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }
                    setOnClickListener { answers[qi] = oi; show() }
                }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            }
        }
        col.addView(AppUi.solid(this, "Start my course") { startCourse() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        if (started) showPlan()
    }

    private fun startCourse() {
        if (answers.any { it < 0 }) { Toast.makeText(this, "তিনটা প্রশ্নের উত্তর দাও।", Toast.LENGTH_SHORT).show(); return }
        started = true
        val hours = listOf(1, 2, 3)[answers[1]]
        val minutes = if (hours >= 3) 150 else hours * 60 - 30
        val routine = listOf("৩০ মিনিট ভিডিও ক্লাস", "৩০ মিনিট বই ও PDF", "৪৫ মিনিট নিজে কোড লেখা", "১৫ মিনিট আগের পড়া রিভিশন")
        val tasks = JSONArray(Profiles.prefs(this).getString("task_list", "[]") ?: "[]")
        for (r in routine) tasks.put(JSONObject().put("t", "কোর্স: $r").put("done", false))
        tasks.put(JSONObject().put("t", "সপ্তাহে অন্তত একটি ছোট প্রজেক্ট তৈরি করো").put("done", false))
        Profiles.prefs(this).edit().putString("task_list", tasks.toString()).putString("course_hours", hours.toString()).apply()
        Toast.makeText(this, "কোর্স শুরু হয়েছে। রুটিন Task List-এ যোগ হয়েছে।", Toast.LENGTH_LONG).show()
        show()
    }

    private fun showPlan() {
        col.addView(TextView(this).apply { text = "তোমার রুটিন"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val rows = listOf("৩০ মিনিট" to "ভিডিও ক্লাস", "৩০ মিনিট" to "বই ও PDF", "৪৫ মিনিট" to "নিজে কোড লেখা", "১৫ মিনিট" to "আগের পড়া রিভিশন")
        for ((t, w) in rows) col.addView(TextView(this).apply {
            text = "$t   ·   $w"; textSize = 14f; setTextColor(Theme.TX); setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(2), Theme.G); cornerRadius = dp(14).toFloat() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        // the full course, phase by phase, with tick boxes (saved on this phone)
        val done = Profiles.prefs(this).getStringSet("course_done", emptySet())?.toMutableSet() ?: mutableSetOf()
        val total = (CourseSyllabus.phases + CourseSyllabus.cyberPhases).sumOf { it.topics.size }
        val pct = if (total == 0) 0 else done.count { k -> (CourseSyllabus.phases + CourseSyllabus.cyberPhases).any { ph -> ph.topics.indices.any { "${ph.id}:$it" == k } } } * 100 / total
        col.addView(TextView(this).apply { text = "কোর্স সিলেবাস  ·  অগ্রগতি $pct%"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        for (ph in CourseSyllabus.phases + CourseSyllabus.cyberPhases) {
            col.addView(TextView(this).apply { text = "${ph.title}  (${ph.weeks} সপ্তাহ)"; textSize = 14f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(10), 0, dp(4)) })
            ph.topics.forEachIndexed { i, t ->
                val key = "${ph.id}:$i"
                val on = key in done
                col.addView(TextView(this).apply {
                    text = (if (on) "☑  " else "☐  ") + t; textSize = 13f; setTextColor(if (on) Theme.DIM else Theme.TX)
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(1), Theme.G); cornerRadius = dp(12).toFloat() }
                    setOnClickListener {
                        val set = Profiles.prefs(this@CourseActivity).getStringSet("course_done", emptySet())?.toMutableSet() ?: mutableSetOf()
                        if (!set.add(key)) set.remove(key)
                        Profiles.prefs(this@CourseActivity).edit().putStringSet("course_done", set).apply()
                        show()
                    }
                }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
            }
        }
        col.addView(TextView(this).apply { text = "শেখার সোর্স:\n" + CourseSyllabus.sources.joinToString("\n") { "• $it" }; textSize = 12f; setTextColor(Theme.DIM); setTextIsSelectable(true); setPadding(0, dp(12), 0, 0) })
        // more skills in the academy, by group
        col.addView(TextView(this).apply { text = "আরও স্কিল"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        for ((group, items) in CourseSyllabus.otherSkills) {
            col.addView(TextView(this).apply { text = group; textSize = 14f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
            col.addView(TextView(this).apply { text = items.joinToString("  ·  "); textSize = 13f; setTextColor(Theme.TX); setLineSpacing(0f, 1.3f); setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(1), Theme.G); cornerRadius = dp(12).toFloat() } }, LinearLayout.LayoutParams(-1, -2))
        }
        col.addView(TextView(this).apply { text = "সাইবার নিরাপত্তা শেখা শুধু নিজের সিস্টেমে বা অনুমোদিত ল্যাবে হবে। অন্যের সিস্টেমে কোনো আক্রমণ শেখানো হবে না।"; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(8), 0, 0) })
        // skill lessons: pick a skill, see its steps, tick them (saved on this phone)
        col.addView(TextView(this).apply { text = "স্কিল পাঠ (ধাপে ধাপে)"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val chosen = Profiles.prefs(this).getString("skill_open", "html") ?: "html"
        val chipRow = android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (sk in SkillLessons.skills) chips.addView(AppUi.pill(this, sk.name, sk.id == chosen) {
            Profiles.prefs(this).edit().putString("skill_open", sk.id).apply(); show()
        }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(dp(3), 0, dp(3), 0) })
        chipRow.addView(chips)
        col.addView(chipRow, LinearLayout.LayoutParams(-1, -2))
        val skill = SkillLessons.skills.firstOrNull { it.id == chosen } ?: SkillLessons.skills[0]
        val doneSkill = Profiles.prefs(this).getStringSet("skill_done", emptySet())?.toMutableSet() ?: mutableSetOf()
        val doneCount = skill.steps.indices.count { "${skill.id}:$it" in doneSkill }
        col.addView(TextView(this).apply { text = "${skill.name}  ·  ${doneCount}/${skill.steps.size} ধাপ শেষ"; textSize = 14f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
        skill.steps.forEachIndexed { i, st ->
            val key = "${skill.id}:$i"
            val on = key in doneSkill
            col.addView(TextView(this).apply {
                text = (if (on) "☑  " else "☐  ") + "ধাপ ${i + 1}: $st"; textSize = 13f; setTextColor(if (on) Theme.DIM else Theme.TX)
                setPadding(dp(12), dp(9), dp(12), dp(9))
                background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(1), Theme.G); cornerRadius = dp(12).toFloat() }
                setOnClickListener {
                    val set = Profiles.prefs(this@CourseActivity).getStringSet("skill_done", emptySet())?.toMutableSet() ?: mutableSetOf()
                    if (!set.add(key)) set.remove(key)
                    Profiles.prefs(this@CourseActivity).edit().putStringSet("skill_done", set).apply(); show()
                }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        }
        col.addView(AppUi.button(this, "Explain this skill with AI", Theme.C) {
            startActivity(android.content.Intent(this, ChatPageActivity::class.java).putExtra("prefill", "${skill.name} শেখাও, এই ধাপগুলো ধরে ধাপে ধাপে, সহজ বাংলায়: ${skill.steps.joinToString("; ")}"))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        // the first examples: a HTML page and a Flutter screen, shown as code to copy
        col.addView(TextView(this).apply { text = "শুরুর উদাহরণ"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val html = "<!DOCTYPE html>\n<html lang=\"bn\">\n<head>\n  <meta charset=\"UTF-8\">\n  <title>My First Website</title>\n</head>\n<body>\n  <h1>আমার প্রথম ওয়েবসাইট</h1>\n  <button onclick=\"alert('Welcome!')\">Click Here</button>\n</body>\n</html>"
        val flutter = "import 'package:flutter/material.dart';\n\nvoid main() => runApp(const MyApp());\n\nclass MyApp extends StatelessWidget {\n  const MyApp({super.key});\n  @override\n  Widget build(BuildContext context) {\n    return MaterialApp(home: Scaffold(\n      appBar: AppBar(title: const Text('My First App')),\n      body: const Center(child: Text('আমি Android App তৈরি শিখছি!'))));\n  }\n}"
        for ((title, code) in listOf("HTML: প্রথম ওয়েবসাইট" to html, "Flutter: প্রথম Android স্ক্রিন" to flutter)) {
            col.addView(TextView(this).apply { text = title; textSize = 14f; setTextColor(Theme.C); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
            col.addView(TextView(this).apply {
                text = code; textSize = 12f; setTextColor(Theme.TX); typeface = android.graphics.Typeface.MONOSPACE
                setPadding(dp(12), dp(10), dp(12), dp(10)); setTextIsSelectable(true)
                background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(1), Theme.C); cornerRadius = dp(12).toFloat() }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        // learning sources (official pages, without tracking links)
        col.addView(TextView(this).apply { text = "শেখার উৎস"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        col.addView(TextView(this).apply {
            text = "Dart: https://dart.dev/learn\nFlutter: https://docs.flutter.dev/learn\nFlutter রোডম্যাপ: https://docs.flutter.dev/learn/pathway\nGoogle Flutter কোর্স: https://developers.google.com/learn/pathways/intro-to-flutter"
            textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f)
        })
        // the next stage: backend sources and the projects to build
        col.addView(TextView(this).apply { text = "পরের পর্যায় (Backend ও Flutter)"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        col.addView(TextView(this).apply {
            text = "শেখার সোর্স:\nPHP: PHP Manual (php.net/manual)\nMySQL: MySQL Documentation (dev.mysql.com/doc)\nLaravel: Laravel Guide (laravel.com/docs)\nAPI: Web API (developer.mozilla.org/docs/Web/API)\nGit ও GitHub: Free Git Book (git-scm.com/book)\n\nএই পর্যায়ের প্রজেক্ট:\n• User Registration ও Login সিস্টেম\n• Admin Dashboard\n• Product Management System\n• Order Management System\n• Blog Management Website\n• Payment Integration Demo\n\nFlutter প্রজেক্ট:\n• Task App (কাজের তালিকা)\n• Messaging App (চ্যাট)\n• Counter App (প্রথম অ্যাপ, শুরুর জন্য)\n• Location Tracking App\n• Figma থেকে Flutter UI\n• Android ফোনে সরাসরি চালানো (Physical Device)"
            textSize = 13f; setTextColor(Theme.TX); setTextIsSelectable(true); setLineSpacing(0f, 1.3f)
        })
        col.addView(TextView(this).apply { text = "Flutter শেখার সোর্স: dart.dev, docs.flutter.dev (উপরে দেওয়া)। ডিজাইনের উদাহরণ ছবি বাইরের সাইট থেকে আসে, তাই অ্যাপে আলাদা করে বসানো হয়নি।"; textSize = 12f; setTextColor(Theme.DIM); setPadding(0, dp(8), 0, 0) })
        // lessons: step by step with a picture for each step (no videos); the picture comes from the course photo folder
        col.addView(TextView(this).apply { text = "ধাপে ধাপে পাঠ"; textSize = 17f; setTextColor(Theme.G); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(18), 0, dp(6)) })
        val lessons = listOf(
            Triple("project01", "Personal Portfolio Website", listOf("HTML দিয়ে পেজের কাঠামো বানাও", "CSS দিয়ে রং, ফন্ট ও লেআউট সাজাও", "JS দিয়ে ছোট একটা ইন্টার‌্যাকশন যোগ করো")),
            Triple("project02", "E-commerce Website", listOf("PHP দিয়ে পণ্যের তালিকা বানাও", "MySQL-এ পণ্য ও অর্ডারের টেবিল বানাও", "কার্ট ও অর্ডার ফর্ম জোড়া দাও")),
            Triple("project03", "Admin Management Panel", listOf("Laravel প্রজেক্ট শুরু করো", "লগইন ও রোল ঠিক করো", "ড্যাশবোর্ডে ডেটা দেখাও")),
            Triple("project04", "Notes Android App", listOf("Flutter প্রজেক্ট তৈরি করো", "নোটের স্ক্রিন ও ডেটা সেভ করো", "APK বানিয়ে ফোনে চালাও")),
            Triple("project05", "Chat Application", listOf("Firebase প্রজেক্ট যুক্ত করো", "মেসেজ পাঠানো ও পড়া শেখো", "UI ঠিক করে চ্যাট চালু করো")),
            Triple("project06", "Hosting Management Website", listOf("Laravel দিয়ে API বানাও", "ওয়েবসাইটে API যুক্ত করো", "হোস্টিংয়ে আপলোড করে চালু করো"))
        )
        for ((key, title, steps) in lessons) {
            col.addView(TextView(this).apply { text = title; textSize = 15f; setTextColor(Theme.TX); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(12), 0, dp(4)) })
            // the step picture, if it was added to the course photo folder
            val pic = try { assets.open("course/$key.png").use { android.graphics.BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
            if (pic != null) col.addView(android.widget.ImageView(this).apply { setImageBitmap(pic); scaleType = android.widget.ImageView.ScaleType.FIT_CENTER; adjustViewBounds = true },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            steps.forEachIndexed { i, st -> col.addView(TextView(this).apply {
                text = "ধাপ ${i + 1}:  $st"; textSize = 13f; setTextColor(Theme.TX); setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply { setColor(Theme.PANEL); setStroke(dp(1), Theme.G); cornerRadius = dp(12).toFloat() }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) }) }
            col.addView(AppUi.button(this, "Explain this project step by step with AI", Theme.C) {
                startActivity(android.content.Intent(this, ChatPageActivity::class.java).putExtra("prefill", "$title প্রজেক্টটা ধাপে ধাপে, সহজ বাংলায় বুঝিয়ে দাও।"))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        col.addView(TextView(this).apply { text = "শেষে তুমি পারবে: নিজের Website, PHP/Laravel Backend, Database, Admin Panel, Android App, API সংযোগ, Hosting ও Portfolio।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(12), 0, 0) })
        col.addView(TextView(this).apply { text = "প্রয়োজনীয় টুল: VS Code, Chrome, Git, GitHub, XAMPP, Android Studio, Flutter SDK, Figma।"; textSize = 13f; setTextColor(Theme.DIM); setPadding(0, dp(8), 0, 0) })
    }
}
