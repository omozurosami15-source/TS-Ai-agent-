package com.tsagent.app

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/** Gemini features: deep thinking, live web search (Google Search grounding), and reading PDFs and images directly. */
object Gemini {
    private fun p(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun textPart(s: String): JSONObject = JSONObject().put("text", s)
    fun inlinePart(mime: String, bytes: ByteArray): JSONObject =
        JSONObject().put("inlineData", JSONObject().put("mimeType", mime).put("data", Base64.encodeToString(bytes, Base64.NO_WRAP)))

    /**
     * One Gemini call. thinkingBudget: null for normal, a number for deep thinking. search: Google Search grounding.
     * Returns the answer text and the source links (when search was used).
     */
    fun call(ctx: Context, system: String, parts: List<JSONObject>, maxTokens: Int, thinkingBudget: Int?, search: Boolean): Pair<String, List<String>> {
        val k = (p(ctx).getString("key_gemini", "") ?: "").ifBlank { throw Exception("Add a Gemini key in Settings.") }
        val model = (p(ctx).getString("model_gemini", "") ?: "").trim().ifBlank { "gemini-2.5-flash" }
        val gen = JSONObject().put("maxOutputTokens", maxTokens)
        if (thinkingBudget != null) gen.put("thinkingConfig", JSONObject().put("thinkingBudget", thinkingBudget))
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(textPart(system))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray(parts))))
            .put("generationConfig", gen)
        if (search) body.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
        val (code, text) = Llm.postJson("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent", mapOf("x-goog-api-key" to k), body.toString())
        if (code !in 200..299) throw Exception("Gemini error $code: " + text.take(160))
        val cand = JSONObject(text).getJSONArray("candidates").getJSONObject(0)
        val ps = cand.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
        val answer = (0 until ps.length()).joinToString("") { ps.getJSONObject(it).optString("text") }.trim()
        val sources = ArrayList<String>()
        cand.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks")?.let { chunks ->
            for (i in 0 until chunks.length()) chunks.getJSONObject(i).optJSONObject("web")?.optString("uri")?.takeIf { it.isNotBlank() }?.let { sources += it }
        }
        return answer to sources.distinct()
    }

    /** Text answer with the chosen options, plus a short list of sources when search was used. */
    fun answer(ctx: Context, system: String, prompt: String, maxTokens: Int, deep: Boolean, search: Boolean): String {
        val (text, src) = call(ctx, system, listOf(textPart(prompt)), maxTokens, if (deep) 8192 else null, search)
        return if (src.isEmpty()) text else text + "\n\nSources:\n" + src.take(5).joinToString("\n")
    }
}
