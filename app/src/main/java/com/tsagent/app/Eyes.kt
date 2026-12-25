package com.tsagent.app

import android.content.Context

/** Looks at a photo, a video or the phone screen, and tells what is there and what is wrong, in Bangla. */
object Eyes {
    private const val SYSTEM = """তুমি TS Agent-এর দৃষ্টি। ছবি, ভিডিও বা ফোনের স্ক্রিন দেখে ব্যবহারকারীর ভাষায় সহজভাবে বলো:
১. কী আছে (সংক্ষেপে)।
২. কোনো সমস্যা বা ভুল আছে কিনা (যেমন ভুল লেখা, ভাঙা স্ক্রিন, ভুল বোতাম, ভিডিওতে ভুল ঘটনা)।
৩. সমাধান: ধাপে ধাপে, কোথায় কী করতে হবে।
ব্যবহারকারী বাংলা, ইংরেজি বা বাংলিশে লিখলে সেই ভাষাতেই উত্তর দাও। প্রযুক্তির শব্দ, নাম ও কোড ইংরেজিতেই রাখো। নিশ্চিত না হলে সেটা বলো।"""

    fun image(ctx: Context, bytes: ByteArray, question: String): String =
        Llm.completeVision(ctx, SYSTEM, question.ifBlank { "এটা কী, কী সমস্যা আছে, এবং কীভাবে ঠিক করব?" },
            listOf("ছবি" to bytes), 1200)

    /** A video up to about 18 MB is sent whole; a longer one is looked at through still frames. */
    fun video(ctx: Context, bytes: ByteArray, mime: String, question: String, frames: List<ByteArray>): String {
        val q = question.ifBlank { "এই ভিডিওতে কী হচ্ছে, কী সমস্যা আছে, এবং কীভাবে ঠিক করব?" }
        val parts = ArrayList<org.json.JSONObject>()
        if (bytes.size <= 18_000_000) parts += Gemini.inlinePart(mime, bytes)
        else for (f in frames) parts += Gemini.inlinePart("image/jpeg", f)
        parts += Gemini.textPart(SYSTEM + "\n\n" + q)
        val (text, _) = Gemini.call(ctx, SYSTEM, parts, 1500, null, false)
        return text
    }

    /** Takes a screenshot of the phone now and says what is on the screen and what is wrong. */
    fun screen(ctx: Context, question: String, done: (String) -> Unit) {
        val agent = AgentService.instance
        if (agent == null) { done("স্ক্রিন দেখতে আগে TS Agent-এর অ্যাক্সেসিবিলিটি চালু করুন।"); return }
        agent.takeShotBytes { png ->
            if (png == null) { done("স্ক্রিনশট নেওয়া যায়নি। Android 12 বা নতুন ফোন লাগবে।"); return@takeShotBytes }
            Thread {
                val text = try { image(ctx, png, "এটা আমার ফোনের স্ক্রিন। " + question.ifBlank { "স্ক্রিনে কী দেখা যাচ্ছে এবং কোনো সমস্যা আছে কি না বলো।" }) } catch (e: Exception) { "দেখতে পারিনি: " + (e.message ?: "") }
                done(text)
            }.start()
        }
    }
}
