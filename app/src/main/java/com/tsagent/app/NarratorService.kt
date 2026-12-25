package com.tsagent.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent

/**
 * Voice guide. When it is on (it is on by default), tapping or focusing a button or a feature makes the phone say what it is, in Bangla.
 * Works without any internet or API. It reads the button's own label; labels in other apps may be in English.
 */
class NarratorService : AccessibilityService() {
    private var lastSpoken = ""
    private var lastAt = 0L

    override fun onServiceConnected() { super.onServiceConnected(); Voice.init(this) }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { try {
        if (event == null) return
        if (!enabled(this)) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED && event.eventType != AccessibilityEvent.TYPE_VIEW_FOCUSED) return
        val label = (event.text?.joinToString(" ") { it.toString() } ?: "").ifBlank { event.contentDescription?.toString() ?: "" }.trim()
        if (label.isEmpty()) return
        val kind = roleOf(event.className?.toString() ?: "")
        val purpose = purposeOf(label)
        val say = when (kind) {
            "switch" -> "$label, সুইচ। বর্তমান অবস্থা বদলাতে ট্যাপ করুন।"
            "input" -> "$label, লেখার ঘর।"
            "check" -> "$label, চেক বক্স।"
            else -> (if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED) "$label, বাটন। " else "$label, বাটন। ") + purpose
        }
        val now = System.currentTimeMillis()
        if (say == lastSpoken && now - lastAt < 1500) return
        lastSpoken = say; lastAt = now
        Voice.speak(say)
    
        } catch (e: Throwable) { try { ProblemLog.add(this, "accessibility", (e.message ?: e.javaClass.simpleName)) } catch (x: Throwable) {} }
    }

    /** What a button is for, said in Bangla. Unknown labels say only their name. */
    private fun purposeOf(label: String): String {
        val l = label.lowercase()
        val rules = listOf(
            listOf("save", "সেভ") to "এটা চাপলে বর্তমান তথ্য সংরক্ষণ হয়।",
            listOf("start", "শুরু") to "এটা চাপলে কাজ শুরু হয়।",
            listOf("stop", "থামা") to "এটা চাপলে চলমান কাজ থেমে যায়।",
            listOf("back", "পেছনে") to "এটা চাপলে আগের পাতায় ফিরে যাবে।",
            listOf("settings", "সেটিংস") to "এখানে অ্যাপের সেটিংস পাওয়া যায়।",
            listOf("upload", "আপলোড") to "এটা দিয়ে ফোন থেকে ফাইল বা ছবি পাঠানো হয়।",
            listOf("download", "ডাউনলোড") to "এটা চাপলে ফাইলটি ফোনে নামবে।",
            listOf("share", "শেয়ার") to "এটা দিয়ে অন্য অ্যাপে পাঠানো যায়।",
            listOf("delete", "remove", "মুছ") to "এটা চাপলে জিনিসটি মুছে যাবে।",
            listOf("scan", "স্ক্যান") to "এটা ক্যামেরা দিয়ে কোড পড়ে।",
            listOf("generate", "make", "create", "তৈরি") to "এটা চাপলে নতুন কিছু তৈরি হবে।",
            listOf("encode") to "এটা লেখাকে কোডে বদলায়।",
            listOf("decode") to "এটা কোড থেকে আসল লেখা বের করে।",
            listOf("preview") to "এটা চাপলে আগে থেকে কেমন দেখাবে তা দেখা যায়।",
            listOf("login", "sign in", "লগইন") to "এখানে অ্যাকাউন্টে ঢোকা যায়।"
        )
        return rules.firstOrNull { (keys, _) -> keys.any { l.contains(it) } }?.second ?: ""
    }

    private fun roleOf(cls: String): String = when {
        cls.contains("Switch", true) || cls.contains("Toggle", true) -> "switch"
        cls.contains("EditText", true) -> "input"
        cls.contains("CheckBox", true) -> "check"
        else -> "button"
    }

    override fun onInterrupt() { Voice.stop() }

    companion object {
        fun enabled(ctx: Context): Boolean = Profiles.prefs(ctx).getBoolean("voice_guide_on", true)
    }
}
