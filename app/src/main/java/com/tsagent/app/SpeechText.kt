package com.tsagent.app

/** Turns an AI answer into text that is good to read aloud: words only. No emoji, no symbols, no code. */
object SpeechText {
    private val fence = Regex("```[\\s\\S]*?```")
    private val url = Regex("https?://\\S+")

    fun forVoice(raw: String): String {
        if (Project.parse(raw) != null) return "The files are ready. Check the screen."
        val hadCode = fence.containsMatchIn(raw)
        var t = fence.replace(raw, " ")
        t = Md.plain(t)
        t = url.replace(t, " ")
        t = t.replace(Regex("(?<=\\p{L})\\.(?=\\p{L})"), " ")   // gmail.com is read as two words
        t = t.replace("%", " percent ")
        t = t.replace(Regex("\\.{2,}|…"), ", ")
        val sb = StringBuilder()
        var i = 0
        while (i < t.length) {
            val cp = t.codePointAt(i)
            i += Character.charCount(cp)
            val type = Character.getType(cp)
            val mark = type == Character.NON_SPACING_MARK.toInt() || type == Character.COMBINING_SPACING_MARK.toInt()
            if (cp in 0xFE00..0xFE0F) continue               // emoji variation selectors
            val keep = Character.isLetterOrDigit(cp) || mark || cp == 0x200C || cp == 0x200D ||
                cp == ' '.code || cp == '\n'.code || cp == ','.code || cp == '.'.code || cp == '!'.code || cp == '?'.code || cp == 0x0964 || cp == ':'.code || cp == ';'.code || cp == '\''.code
            if (keep) sb.appendCodePoint(cp) else sb.append(' ')
        }
        var out = sb.toString().replace(Regex("[ \\t]+"), " ").replace(Regex("\\s*\\n\\s*"), ". ").trim()
        out = out.replace(Regex("([,.!?;:])(\\s*[,.!?;:])+"), "$1").trim()
        if (hadCode) out = (out + " The code is on the screen.").trim()
        return out
    }
}
