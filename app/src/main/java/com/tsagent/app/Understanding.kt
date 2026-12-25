package com.tsagent.app

/**
 * Helps the AI understand people better: mixed Bangla, Banglish and English, typos and short forms,
 * and the mood of the message, so the reply can match the person's tone.
 * It works on the text the person sent; it does not store anything.
 */
object Understanding {
    enum class Mood { ANGRY, SAD, STRESSED, HAPPY, CONFUSED, NEUTRAL }

    private val angry = listOf("রাগ", "বিরক্ত", "বিরক্তি", "ধুর", "ফালতু", "বাজে", "মাথা খারাপ", "angry", "annoyed", "useless", "stupid", "wtf", "fuck", "bkl", "bokachoda", "dhur", "fazlami", "ফাজলামি")
    private val sad = listOf("কষ্ট", "মন খারাপ", "কাঁদ", "একা", "হতাশ", "দুঃখ", "sad", "lonely", "depressed", "cry", "hurt", "miss")
    private val stressed = listOf("জরুরি", "তাড়াতাড়ি", "এখনই", "এখুনি", "urgent", "asap", "emergency", "help", "দ্রুত", "চাপ", "stress", "deadline", "আজকেই")
    private val happy = listOf("খুশি", "দারুণ", "মজা", "অসাধারণ", "yay", "great", "awesome", "thanks", "ধন্যবাদ", "happy", "love it", "সুপার")
    private val confused = listOf("বুঝতে পারছি না", "বুঝি না", "কিভাবে", "কীভাবে", "কি করব", "কি করবো", "confused", "don't understand", "how do i", "what should")

    fun mood(text: String): Mood {
        val t = text.lowercase()
        fun hit(list: List<String>) = list.any { t.contains(it.lowercase()) }
        val marks = text.count { it == '!' || it == '?' }
        return when {
            hit(angry) -> Mood.ANGRY
            hit(sad) -> Mood.SAD
            hit(stressed) -> Mood.STRESSED
            hit(confused) -> Mood.CONFUSED
            hit(happy) -> Mood.HAPPY
            marks >= 3 -> Mood.STRESSED
            else -> Mood.NEUTRAL
        }
    }

    /** Extra rules for the system prompt, based on this message. */
    fun block(text: String): String {
        val tone = when (mood(text)) {
            Mood.ANGRY -> "The person sounds annoyed. Stay calm and respectful, do not argue, acknowledge the problem in one short line, then fix it or give the next step."
            Mood.SAD -> "The person sounds sad or lonely. Be warm and gentle first, short sentences, no lectures. Offer help only if it fits."
            Mood.STRESSED -> "The person is in a hurry or under pressure. Answer first, in the shortest useful form; numbered steps if needed."
            Mood.HAPPY -> "The person is happy. Match their energy briefly and friendly."
            Mood.CONFUSED -> "The person is unsure. Explain simply with one concrete example and one next step."
            Mood.NEUTRAL -> "Keep a natural, friendly, clear tone."
        }
        return """
UNDERSTANDING THE PERSON:
- The person may write in Bangla, Banglish (Bangla in English letters), English, or a mix, with typos, short forms and slang. Work out the meaning first; do not punish spelling. Never correct their spelling unless they ask.
- Language choice is yours: reply in the language the person is using, and use English naturally where it is the right word (technical terms, product names, code, commands). Never translate code, names or product names. Do not force one language.
- If a word is unclear, pick the most likely meaning from context and say your assumption in one short phrase. Ask ONE short question only when the answer would be wrong otherwise.
- Read the intent, not only the words: a complaint wants a fix, a greeting wants a greeting, a question wants the answer first.
- Speaking style: warm, clear and confident. Answer first, then the reason in one or two short sentences. Use natural Bangla, short sentences, and no filler. When the answer will be spoken aloud, keep it under three sentences and never read out symbols or long lists.
- Tone for this message: $tone
- Be honest and kind together. If someone seems to be in danger or in crisis, respond with care first and point to local help.
""".trimIndent()
    }
}
