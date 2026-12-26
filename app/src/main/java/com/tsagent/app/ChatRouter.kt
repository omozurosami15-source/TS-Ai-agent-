package com.tsagent.app

import android.app.Activity
import android.content.Context
import android.content.Intent

/**
 * Chat router: when the owner asks in the chat to OPEN something ("খোলো", "open", "যাও"), the app opens it directly,
 * without a model call. Screens of the app by name, and apps on the phone by name.
 */
object ChatRouter {
    private val openWords = Regex("(?i)(খোল|খুলে|খুলো|ওপেন|open|launch|যাও|দেখাও|দেখতে চাই)")

    /** Screen name (Bangla or English words) to the activity that opens it. */
    private val screens: List<Pair<List<String>, Class<*>>> = listOf(
        listOf("চ্যাট", "chat", "ask miss sara") to ChatPageActivity::class.java,
        listOf("সব চ্যাট", "chats") to ChatsActivity::class.java,
        listOf("workspace", "ওয়ার্কস্পেস", "ai workspace", "মেনু") to WorkspaceActivity::class.java,
        listOf("এজেন্ট", "agents", "research agent", "developer agent", "multi-agent", "মাল্টি") to AgentRolesActivity::class.java,
        listOf("ড্যাশবোর্ড", "dashboard", "পরিসংখ্যান", "analytics") to AgentDashboardActivity::class.java,
        listOf("কাজের অবস্থা", "task monitor", "agent activity", "কাজ দেখাও") to TaskMonitorActivity::class.java,
        listOf("নির্ধারিত", "schedule", "সারি", "queue", "অটোমেশন", "automation") to ScheduleActivity::class.java,
        listOf("মেমোরি", "memory") to MemoryActivity::class.java,
        listOf("অনুমতি", "permission", "permissions") to PermissionPolicyActivity::class.java,
        listOf("ফাইল ম্যানেজার", "file manager") to FileManagerPlusActivity::class.java,
        listOf("ফাইল সরঞ্জাম", "zip", "ডুপ্লিকেট", "duplicate") to FileToolsActivity::class.java,
        listOf("সারসংক্ষেপ", "সরঞ্জাম", "ক্যালেন্ডার", "calendar") to ToolsBatch1Activity::class.java,
        listOf("অ্যালার্ম", "টাইমার", "ক্লিপবোর্ড", "নোট এক্সপোর্ট", "reminder", "রিমাইন্ডার") to ToolsBatch2Activity::class.java,
        listOf("ফোন এজেন্ট", "রুটিন", "routine", "টাইমার সেট") to PhoneToolsActivity::class.java,
        listOf("xml", "markdown", "sql", "css") to DevTools2Activity::class.java,
        listOf("ডেভেলপার", "developer", "json", "regex", "hash") to DevToolsActivity::class.java,
        listOf("সোর্স যাচাই", "source check", "সোর্স") to SourceCheckActivity::class.java,
        listOf("রিপোর্ট", "report", "excel", "সেলস") to ReportActivity::class.java,
        listOf("ব্যবসা", "business", "গবেষণা", "research", "সাইটেশন", "citation") to ResearchBizContentActivity::class.java,
        listOf("ব্যক্তিগত সহকারী", "personal assistant", "মিটিং", "meeting") to PersonalAssistantActivity::class.java,
        listOf("কনটেন্ট", "content", "ক্যাপশন", "caption", "হ্যাশট্যাগ", "youtube") to SocialToolsActivity::class.java,
        listOf("ছবি", "লোগো", "logo", "image maker", "ইমেজ") to ImageMakerActivity::class.java,
        listOf("ভিডিও লেখা", "ভয়েসের লেখা", "transcribe", "লেখা বের") to TranscribeActivity::class.java,
        listOf("pdf", "পিডিএফ") to PdfToolsActivity::class.java,
        listOf("স্ক্যান", "scanner", "scan") to DocumentScannerActivity::class.java,
        listOf("ডকুমেন্ট বিশ্লেষণ", "document analyzer", "pdf বিশ্লেষণ") to DocumentAnalyzerActivity::class.java,
        listOf("ব্যাকগ্রাউন্ড", "background remover", "পেছন") to BackgroundRemoverActivity::class.java,
        listOf("ব্রাউজার", "browser", "স্যান্ডবক্স", "sandbox") to BrowserSandboxActivity::class.java,
        listOf("পুনরুদ্ধার", "restore", "ব্যাকআপ") to AutoRestoreActivity::class.java,
        listOf("অ্যাডমিন", "admin") to AdminDashboardActivity::class.java,
        listOf("api কী", "api", "এপিআই") to ApiGuideActivity::class.java,
        listOf("telegram", "টেলিগ্রাম") to TelegramAutoActivity::class.java,
        listOf("একাডেমি", "academy", "কোর্স", "course", "শেখ") to CourseActivity::class.java,
        listOf("App store", "mini app store", "মিনি অ্যাপ") to MiniAppStoreActivity::class.java,
        listOf("অ্যাপস", "apps", "অ্যাপ তালিকা") to AppsHubActivity::class.java,
        listOf("টিএস চ্যাট", "ts chat", "tschat") to TsChatActivity::class.java,
        listOf("Contacts", "contacts") to TsContactsActivity::class.java,
        listOf("Notifications", "notifications") to TsNotificationsActivity::class.java
    ).filter { true }.map { it.first to it.second }

    /** If the message asks to open something, opens it and returns a short reply. Otherwise null. */
    fun tryOpen(act: Activity, text: String): String? {
        val t = text.trim()
        if (!openWords.containsMatchIn(t)) return null
        val low = t.lowercase()
        // the app's own pages (home buttons and side menu), opened inside MainActivity
        val pages = listOf(
            listOf("প্রোফাইল", "profile", "আমার পেজ") to "PROFILE",
            listOf("সেটিংস", "সেটিং", "settings", "সেটআপ", "setup") to "SETTINGS",
            listOf("ভয়েস মোড", "voice mode", "ভয়েস") to "VOICE",
            listOf("এআই টুলস", "ai tools", "টুলস", "tools") to "TOOLS",
            listOf("হিস্ট্রি", "history", "ইতিহাস") to "HISTORY"
        )
        val page = pages.firstOrNull { (w, _) -> w.any { low.contains(it.lowercase()) } }
        if (page != null) {
            act.startActivity(Intent(act, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("open_page", page.second))
            return "খুলছি: " + page.first.first()
        }
        // a screen of the app first
        val hit = screens.firstOrNull { (words, _) -> words.any { low.contains(it.lowercase()) } }
        if (hit != null) {
            act.startActivity(Intent(act, hit.second))
            return "খুলছি: " + hit.first.first()
        }
        // then an app on the phone, by name
        val name = t.replace(openWords, "").replace(Regex("(?i)\\b(the|app|অ্যাপ|একটা|আমার|করো|দাও|please|দেখাও)\\b"), " ").trim()
        if (name.length >= 2) {
            val list = PhoneToolsC.findApps(act, name)
            if (list.size == 1) {
                act.packageManager.getLaunchIntentForPackage(list[0].second)?.let { act.startActivity(it); return "খুলছি: " + list[0].first }
            }
            if (list.size > 1) return "একাধিক অ্যাপ মিলেছে, কোনটা খুলব? " + list.take(5).joinToString(", ") { it.first }
            // then the apps published in TS Agent's store (web apps and links open inside the app)
            val wanted = name.lowercase()
            Thread {
                val hit = PublishedApps.fetch().firstOrNull { it.optString("name").lowercase().contains(wanted) }
                act.runOnUiThread {
                    if (hit == null) return@runOnUiThread
                    if (hit.optBoolean("web") || hit.optString("open").isNotBlank()) {
                        act.startActivity(Intent(act, WebAppViewerActivity::class.java)
                            .putExtra("url", PublishedApps.fullUrl(hit.optString("open"))).putExtra("title", hit.optString("name")).putExtra("token", ""))
                    } else PublishedApps.download(act, hit, null)
                }
            }.start()
        }
        val ordinary = Regex("(?i)^(এখানে|সেখানে|আমার|আপনার|প্রোফাইল|সেটিং|পেজ|স্ক্রিন|মেনু|কাজ|পৃষ্ঠা|জায়গা|এটা|ওটা|একটা|এটি|ওটি|সব|কিছু|it|this|that|page|screen|menu)$")
        if (name.length >= 3 && !ordinary.matches(name) && PhoneToolsC.findApps(act, name).isEmpty() && openWords.containsMatchIn(t)) {
            try { act.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://search?q=" + android.net.Uri.encode(name)))) } catch (e: Exception) { }
            return "\"$name\" ফোনে পাওয়া যায়নি। Play Store-এ খুলেছি। ইনস্টল করার পর আবার বলুন, খুলে দেব।"
        }
        return "কোন জায়গাটা খুলব বলুন। যেমন: চ্যাট, এজেন্ট ড্যাশবোর্ড, ফাইল ম্যানেজার, অথবা ফোনের কোনো অ্যাপের নাম।"
    }
}
