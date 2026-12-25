package com.tsagent.app

/**
 * Step-by-step lessons for each skill. Each step is one small thing to do.
 * The academy shows them with tick boxes (saved on this phone), and the assistant teaches from the same steps.
 */
object SkillLessons {
    data class Skill(val id: String, val name: String, val steps: List<String>)

    val skills = listOf(
        Skill("html", "HTML", listOf(
            "HTML ফাইল বানাও এবং নাম দাও index.html",
            "<!DOCTYPE html>, <html>, <head>, <body> ট্যাগের কাঠামো বোঝো",
            "শিরোনাম (h1-h6), অনুচ্ছেদ (p), ছবি (img) যোগ করো",
            "লিংক (a) ও তালিকা (ul, ol) বানাও",
            "ফর্ম (form, input, button) বানাও আর কাজ বোঝো",
            "Semantic ট্যাগ (header, main, footer) দিয়ে পেজ সাজাও")),
        Skill("css", "CSS", listOf(
            "CSS সংযোগ করো (link বা style ট্যাগ)",
            "সিলেক্টর ও রং, ফন্ট, ব্যাকগ্রাউন্ড দিয়ে শুরু করো",
            "Box model: margin, padding, border বোঝো",
            "Flexbox দিয়ে সারি ও কলাম সাজাও",
            "Grid দিয়ে কার্ডের লেআউট বানাও",
            "মিডিয়া কোয়েরি দিয়ে মোবাইলে ঠিক করো (Responsive)")),
        Skill("javascript", "JavaScript", listOf(
            "ভেরিয়েবল (let, const) ও ডেটা টাইপ শেখো",
            "ফাংশন ও শর্ত (if) লেখো",
            "লুপ (for, while) ও অ্যারে ব্যবহার করো",
            "DOM ধরে লেখা বদলাও (getElementById)",
            "ক্লিক ইভেন্ট (addEventListener) যোগ করো",
            "fetch দিয়ে API থেকে ডেটা আনো (async/await)")),
        Skill("python", "Python", listOf(
            "Python ইনস্টল করো এবং print() দিয়ে প্রথম কথা লেখো",
            "ভেরিয়েবল, সংখ্যা, লেখা (string) বোঝো",
            "if/else ও for লুপ লেখো",
            "লিস্ট ও ডিকশনারি ব্যবহার করো",
            "ফাংশন বানাও (def)",
            "ছোট একটা স্ক্রিপ্ট লেখো যা ফাইল পড়ে")),
        Skill("php", "PHP", listOf(
            "PHP ফাইল চালাও (<?php ... ?>)",
            "ভেরিয়েবল, শর্ত ও লুপ লেখো",
            "ফর্ম থেকে ডেটা নাও (\$_POST, \$_GET)",
            "PDO দিয়ে ডাটাবেসে নিরাপদে লেখো ও পড়ো",
            "পাসওয়ার্ড password_hash দিয়ে সংরক্ষণ করো",
            "লগইন ও রেজিস্ট্রেশন পেজ বানাও")),
        Skill("nodejs", "Node.js", listOf(
            "Node.js ইনস্টল করো এবং console.log লেখো",
            "npm দিয়ে একটা প্যাকেজ ইনস্টল করো",
            "Express দিয়ে ছোট সার্ভার বানাও",
            "রুট (GET, POST) যোগ করো",
            "JSON আকারে উত্তর পাঠাও",
            "একটা ছোট API চালু করে পরীক্ষা করো")),
        Skill("java", "Java", listOf(
            "JDK ইনস্টল করো, প্রথম ক্লাস লেখো",
            "ভেরিয়েবল, ডেটা টাইপ ও অপারেটর",
            "if, switch ও লুপ লেখো",
            "মেথড (ফাংশন) বানাও",
            "ক্লাস ও অবজেক্ট বোঝো",
            "অ্যারে ও ArrayList ব্যবহার করো")),
        Skill("kotlin", "Kotlin", listOf(
            "Android Studio বা Kotlin প্লেগ্রাউন্ডে প্রথম কোড চালাও",
            "val (ধ্রুবক) ও var (পরিবর্তনশীল) বোঝো",
            "ফাংশন ও null-safety (?) শেখো",
            "ক্লাস ও data class বানাও",
            "লিস্ট ও map ব্যবহার করো",
            "Android-এ একটা ছোট স্ক্রিন বানাও")),
        Skill("design", "Design (UI/UX)", listOf(
            "রং নির্বাচন (একটা মূল রং, দুটো সহায়ক) শেখো",
            "ফন্ট ও আকারের নিয়ম (শিরোনাম, মূল লেখা) বোঝো",
            "স্পেসিং ও গ্রিডে লেআউট সাজাও",
            "কাজের প্রবাহ (user flow) আঁকো",
            "মোবাইলের জন্য বড় বাটন ও পরিষ্কার মেনু বানাও",
            "একটা পূর্ণ স্ক্রিন ডিজাইন করে বন্ধুকে দেখিয়ে মতামত নাও"))
    )
}
