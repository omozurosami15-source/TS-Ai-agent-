package com.tsagent.app

import android.content.Context
import org.json.JSONObject

/** Subtitles from a video: Gemini watches the video and writes SRT subtitles with timings. */
object MediaTools {
    /** SRT text for the video bytes (up to about 18 MB). Language: the language the speech is in, or English for translation. */
    fun subtitles(ctx: Context, video: ByteArray, mime: String, language: String): String {
        val prompt = "Transcribe the speech in this video into SRT subtitles. " +
            "Write the subtitles in $language (translate if the speech is in another language). " +
            "Use correct SRT format: index, timing as 00:00:01,000 --> 00:00:04,000, text, blank line. " +
            "Keep each line short (two lines at most). Return ONLY the SRT text, no explanation, no markdown."
        val (text, _) = Gemini.call(ctx, "You create accurate subtitles with exact timings.", listOf(Gemini.inlinePart(mime, video), Gemini.textPart(prompt)), 8000, null, false)
        val cleaned = text.replace("```srt", "").replace("```", "").trim()
        if (!cleaned.contains("-->")) throw Exception("The AI did not return subtitles. Try a shorter video.")
        return cleaned
    }
}
