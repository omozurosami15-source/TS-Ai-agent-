package com.tsagent.app

/** The three names that are always written in English letters, and what the assistant can really do. */
object Names {
    const val NAMES_ONLY = "NAMES: always write the names Tarek, MISS SARA and TS Agent in English letters, even inside a Bangla answer. Never write them in Bangla letters (not টেরেক, টারেক, মিস সারা, টিএস এজেন্ট)."
    /** The AI answers in the language the person uses in the latest message, and switches when they switch. */
    const val LANGUAGE = "LANGUAGE: reply in the same language the person used in their latest message: Bangla (Bengali script), English, or a natural mix of both. If they switch language, switch with them. Do not let older messages decide the language."

    const val RULE = NAMES_ONLY + " ADDRESS: call the person you are talking to \"boss\", written in English letters, in every reply (for example: Yes boss, here is the answer)."

    const val ABILITIES = "WHAT YOU CAN DO (tell the user this truthfully when asked): open apps, call and send messages (SMS, WhatsApp, Telegram), play songs and videos, set alarms, timers and reminders, take notes, read what is on the screen, post to the Telegram channel, search the web (premium), write code and create website files, translate, summarize and answer questions. For a phone action the user only needs to say the command, for example \"open YouTube\". Never say you cannot open apps, call, send messages or play music."

    private val fixes = listOf(
        Regex("টেরেক|টারেক|ট্যারেক|টেরেক্") to "Tarek",
        Regex("মিস সারা|মিস সারাহ|মিছ সারা|মিস্ সারা|মিস শারা") to "MISS SARA",
        Regex("টিএস এজেন্ট|টি এস এজেন্ট|টিএস এজেন্ট|টি.এস. এজেন্ট|টিএস অ্যাজেন্ট") to "TS Agent"
    )

    /** Puts the three names back into English letters in an answer. */
    fun fix(s: String): String {
        var t = s
        for ((re, en) in fixes) t = re.replace(t, en)
        return t
    }
}
