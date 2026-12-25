package com.tsagent.app

import android.content.Context
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager

/**
 * Connectors: the services TS Agent can work with. Each one shows whether it is connected on this phone.
 * A connector that needs the owner's own account on a server (for example Notion or Slack) is shown as
 * "সেটআপ দরকার" until that setup exists; nothing is faked.
 */
object Connectors {
    data class Connector(val id: String, val name: String, val desc: String, val kind: String, val target: Class<out android.app.Activity>?)

    val all = listOf(
        Connector("n8n", "n8n অটোমেশন", "আপনার n8n ওয়ার্কফ্লো চালান, এজেন্ট থেকেও পাঠানো যাবে।", "ready", N8nActivity::class.java),
        Connector("telegram", "Telegram Business", "Telegram-এর ব্যক্তিগত মেসেজের স্বয়ংক্রিয় উত্তর।", "ready", TelegramAutoActivity::class.java),
        Connector("calendar", "ফোনের ক্যালেন্ডার", "ফোনের ক্যালেন্ডার থেকে আসন্ন ইভেন্ট দেখা।", "ready", ToolsBatch1Activity::class.java),
        Connector("gemini", "Gemini", "ভিডিও ও ছবি বোঝা (API কী দিয়ে)।", "ready", null),
        Connector("openai", "ChatGPT (OpenAI)", "মূল AI, ছবি তৈরি ও ভয়েসের লেখা (API কী দিয়ে)।", "ready", null),
        Connector("pexels", "Pexels", "উত্তরে ছবি দেখানো (API কী দিয়ে)।", "ready", null),
        Connector("notion", "Notion", "Notion-এর পেজ ও ডাটাবেস খোঁজা ও আপডেট।", "server", null),
        Connector("slack", "Slack", "Slack-এ বার্তা পাঠানো ও তথ্য আনা।", "server", null),
        Connector("gdocs", "Google Docs", "Google Docs-এর নথি পড়া ও সম্পাদনা।", "server", null),
        Connector("gslides", "Google Slides", "Google Slides-এর প্রেজেন্টেশন পড়া ও সম্পাদনা।", "server", null),
        Connector("canva", "Canva", "Canva ডিজাইন খোঁজা, বানানো ও এক্সপোর্ট।", "server", null),
        Connector("figma", "Figma", "Figma থেকে ডিজাইনের তথ্য আনা।", "server", null),
        Connector("ms365", "Microsoft 365", "OneDrive, Outlook ও Teams-এর তথ্য।", "server", null),
        Connector("atlassian", "Atlassian", "Jira ও Confluence-এর তথ্য।", "server", null),
        Connector("youtube", "YouTube", "ভিডিও আপলোড ও চ্যানেলের তথ্য (আপনার YouTube অ্যাকাউন্ট)।", "server", null),
        Connector("tiktok", "TikTok", "TikTok-এ ভিডিও আপলোড ও পোস্ট (TikTok developer অনুমোদন দরকার)।", "server", null),
        Connector("facebook", "Facebook Pages", "Facebook পেজে পোস্ট (Meta app review দরকার)।", "server", null)
    )

    /** True when the connector is set up on this phone right now. */
    fun connected(ctx: Context, c: Connector): Boolean = when (c.id) {
        "n8n" -> N8nBridge.url(ctx).isNotBlank()
        "telegram" -> TelegramAuto.token(ctx) != null
        "calendar" -> ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        "gemini" -> !Profiles.prefs(ctx).getString("key_gemini", "").isNullOrBlank()
        "openai" -> !Profiles.prefs(ctx).getString("key_openai", "").isNullOrBlank()
        "pexels" -> Config.PEXELS_KEY.isNotBlank()
        else -> false
    }

    /** Server connectors: the website provider id (null when there is none). */
    fun providerOf(c: Connector): String? = when (c.id) { "gdocs", "gslides", "slack", "notion", "canva", "figma", "ms365", "atlassian", "youtube", "tiktok", "facebook" -> c.id; else -> null }

    fun status(ctx: Context, c: Connector, server: Map<String, ConnectorSync.Status>? = null): String {
        val p = providerOf(c)
        if (p != null) {
            val s = server?.get(p)
            return when {
                s == null || !s.enabled -> "সেটআপ দরকার"
                s.connected -> "সংযুক্ত"
                else -> "সংযুক্ত নয়"
            }
        }
        if (c.kind == "server") return "সেটআপ দরকার"
        return if (connected(ctx, c)) "সংযুক্ত" else "সংযুক্ত নয়"
    }
}
