package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * One layer for many AI providers, always with the user's own key kept on the phone.
 *   anthropic = Claude; openai = OpenAI; gemini = Google Gemini; grok = xAI;
 *   custom = any OpenAI-compatible service (OpenRouter, Groq, DeepSeek, Mistral, Together, a local server...) via its base URL.
 * Model names change often, so the model is chosen from the provider's own list (SETTINGS > Choose model).
 */
object Llm {
    val PROVIDERS = listOf("anthropic", "openai", "gemini", "grok", "custom", "cloud")
    /** Only providers that have free models are shown in the app. */
    val SHOWN = listOf("gemini", "custom", "cloud", "local")
    private fun prefs(ctx: Context) = Profiles.prefs(ctx)

    /** Logged in to the server = the server's free AI is used automatically. Otherwise the phone's own key is used. */
    fun provider(ctx: Context): String {
        if (Config.enabled() && !prefs(ctx).getString("svtoken", "").isNullOrBlank()) return "cloud"
        return prefs(ctx).getString("llm_provider", "gemini")?.takeIf { it in SHOWN } ?: "gemini"
    }

    fun next(ctx: Context): String {
        val n = SHOWN[(SHOWN.indexOf(provider(ctx)).coerceAtLeast(0) + 1) % SHOWN.size]
        prefs(ctx).edit().putString("llm_provider", n).apply()
        return n
    }

    /** Reads a saved key. Keys written by this version start with "enc:" and are decrypted; older plain keys still work. */
    private fun unlockKey(v: String?): String {
        val s = v ?: return ""
        return if (s.startsWith("enc:")) try { SecretVault.decryptString(s.removePrefix("enc:")) } catch (e: Exception) { "" } else s
    }

    private fun key(ctx: Context, p: String): String = unlockKey(keyRaw(ctx, p))

    /** True when at least one AI provider key is saved on this phone. */
    fun anyKey(ctx: Context): Boolean = PROVIDERS.any { key(ctx, it).isNotBlank() }

    /** The owner's OpenAI key (for voice and other OpenAI features). Empty when not set. */
    fun openaiKey(ctx: Context): String = key(ctx, "openai")

    private fun keyRaw(ctx: Context, p: String): String? =
        when (p) {
            "anthropic" -> prefs(ctx).getString("apikey", "")
            "cloud" -> prefs(ctx).getString("svtoken", "")
            "local" -> "local"   // the on-phone model needs no API key
            else -> prefs(ctx).getString("key_$p", "")
        }.orEmpty().trim()

    fun model(ctx: Context, p: String = provider(ctx)): String =
        prefs(ctx).getString("model_$p", "").orEmpty().trim().ifBlank { when (p) { "anthropic" -> "claude-sonnet-5-5"; "cloud" -> "2"; "local" -> "qwen2.5-0.5b-instruct"; else -> "" } }

    private fun base(ctx: Context, p: String): String = when (p) {
        "openai" -> "https://api.openai.com/v1"
        "grok" -> "https://api.x.ai/v1"
        "custom" -> prefs(ctx).getString("llm_base", "").orEmpty().trim()
        // the Qwen model runs on this phone through llama-server (OpenAI-compatible): http://127.0.0.1:8080/v1
        "local" -> prefs(ctx).getString("local_url", "").orEmpty().trim().ifBlank { "http://127.0.0.1:8080/v1" }
        else -> ""
    }.trimEnd('/')

    fun configured(ctx: Context): Boolean {
        val p = provider(ctx)
        return key(ctx, p).isNotEmpty() && model(ctx, p).isNotEmpty() && (p != "custom" || base(ctx, p).startsWith("https://")) && (p != "cloud" || Config.enabled()) && (p != "local" || base(ctx, p).startsWith("http://127.0.0.1") || base(ctx, p).startsWith("http://localhost"))
    }

    private fun http(method: String, url: String, headers: Map<String, String>, body: String? = null): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 15000
        c.readTimeout = readMs.get() ?: 90000
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
        val code = c.responseCode
        val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
        return code to text
    }

    /** Blocking. Returns the model's text, or throws with a short error message. */
    /** Chat: try the chosen provider first, then every other provider that has a key (server included when logged in). */
    /** Several keys for one provider can be written separated by commas or new lines. */
    fun keyList(raw: String): List<String> =
        raw.split(Regex("[\\r\\n,]+")).map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("") }

    /** The daily AI limit is used up. resetAtMs is when it refills. */
class LimitReached(val resetAtMs: Long) : Exception("Daily AI limit reached.")

/** Next local midnight, used when the server does not say when the limit refills. */
fun nextMidnightMs(): Long = java.util.Calendar.getInstance().apply {
    add(java.util.Calendar.DAY_OF_YEAR, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
}.timeInMillis

/** True when the error means this key is out of quota, rate limited or rejected: the next key is tried. */
    fun quotaLike(e: Exception): Boolean =
        Regex("429|401|402|403|400|quota|rate|limit|exhaust|insufficient|billing|credit|not valid|invalid|API_KEY|UNAUTH|PERMISSION", RegexOption.IGNORE_CASE).containsMatchIn(e.message ?: "")

    // The answer cache is off: it could repeat an old answer for the same question within 10 minutes.
  private const val CACHE_ON = false
  private val answerCache = LinkedHashMap<String, Pair<Long, String>>()

    private val readMs = ThreadLocal<Int>()

    fun complete(ctx: Context, system0: String, prompt: String, maxTokens0: Int, search0: Boolean): String {
        if (AgentStudio.offline(ctx)) return "Offline mode is on. Turn it off in Agent Studio to use AI."
        // a short answer must come back quickly; long builds may take longer
        readMs.set(if (maxTokens0 <= 1600) 45000 else 120000)
        // The active plan's own AI system: specialist instructions, answer length and web search.
        val system = system0 + "\n\n" + (if (system0.contains("[AUTO REPLY]")) Names.NAMES_ONLY else Names.RULE + "\n\n" + Names.LANGUAGE) + "\n\n" + Understanding.block(prompt) + PlanAi.systemBlock(ctx)
        val maxTokens = PlanAi.tokens(ctx, maxTokens0)
        val search = search0 || PlanAi.search(ctx, maxTokens0)
        // The same question asked again within 10 minutes is answered from memory: no extra AI call.
        val cacheKey = (system + "\u0001" + prompt + "\u0001" + maxTokens + search).hashCode().toString()
        if (CACHE_ON && !search) synchronized(answerCache) {
            answerCache[cacheKey]?.let { (at, text) -> if (System.currentTimeMillis() - at < 600_000L) return text }
        }
        val answer = completeNow(ctx, system, prompt, maxTokens, search)
        if (CACHE_ON && !search && answer.isNotBlank()) synchronized(answerCache) {
            answerCache[cacheKey] = System.currentTimeMillis() to answer
            while (answerCache.size > 40) answerCache.remove(answerCache.keys.first())
        }
        return answer
    }

    /**
     * Streams a chat answer from OpenAI-style providers: onDelta gets the text so far, as it arrives.
     * Anything else (other providers, offline, search, errors) uses the normal call and delivers the whole text at once.
     */
    fun streamComplete(ctx: Context, system0: String, prompt: String, maxTokens0: Int, onDelta: (String) -> Unit): String {
        val p = provider(ctx)
        val streamable = (p == "openai" || p == "grok" || p == "custom") && !AgentStudio.offline(ctx)
        if (!streamable) return complete(ctx, system0, prompt, maxTokens0, false).also { onDelta(it) }
        val key = key(ctx, p)
        val model = PlanAi.modelFor(ctx, p).ifBlank { model(ctx, p) }
        val base = base(ctx, p)
        if (key.isEmpty() || model.isEmpty() || base.isEmpty()) return complete(ctx, system0, prompt, maxTokens0, false).also { onDelta(it) }
        val system = system0 + "\n\n" + Names.RULE + "\n\n" + Names.LANGUAGE + "\n\n" + Understanding.block(prompt) + PlanAi.systemBlock(ctx)
        val maxTokens = PlanAi.tokens(ctx, maxTokens0).coerceIn(256, 4096)
        val body = JSONObject().put("model", model).put("max_tokens", maxTokens).put("stream", true)
            .put("messages", JSONArray().put(JSONObject().put("role", "system").put("content", system)).put(JSONObject().put("role", "user").put("content", prompt)))
        val conn = URL("$base/chat/completions").openConnection() as java.net.HttpURLConnection
        conn.requestMethod = "POST"; conn.doOutput = true; conn.connectTimeout = 20000; conn.readTimeout = 120000
        conn.setRequestProperty("Authorization", "Bearer $key"); conn.setRequestProperty("Content-Type", "application/json")
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode !in 200..299) {
            val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            throw Exception("AI error ${conn.responseCode}: ${err.take(160)}")
        }
        val full = StringBuilder()
        conn.inputStream.bufferedReader().use { r ->
            while (true) {
                val line = r.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") break
                val piece = try { JSONObject(data).getJSONArray("choices").getJSONObject(0).optJSONObject("delta")?.optString("content").orEmpty() } catch (e: Exception) { "" }
                if (piece.isNotEmpty()) { full.append(piece); onDelta(full.toString()) }
            }
        }
        return full.toString()
    }

    private fun completeNow(ctx: Context, system: String, prompt: String, maxTokens: Int, search: Boolean): String {
        val first = provider(ctx)
        fun usable(x: String): Boolean =
            if (x == "cloud") Entitlements.paidAi(ctx) && ((Config.enabled() && key(ctx, "cloud").isNotEmpty()) || (Config.AI_SERVER.isNotBlank() && siteToken(ctx) != null))
            else key(ctx, x).isNotEmpty() && model(ctx, x).isNotEmpty()
        val order = listOf(first, "cloud", "anthropic", "gemini", "openai", "grok", "custom")
            .distinct().filter { usable(it) }
        if (order.isEmpty()) { ProblemLog.add(ctx, "AI", "no AI key set"); throw Exception("No AI key is set. Add one in SETTINGS.") }
        var last: Exception? = null
        for (x in order) {
            val keys = if (x == "cloud") listOf(if (Config.AI_SERVER.isNotBlank()) siteToken(ctx) ?: "" else key(ctx, "cloud")) else keyList(key(ctx, x))
            for (k in keys) {
                try { return completeWith(ctx, x, system, prompt, maxTokens, search, k) }
                catch (e: LimitReached) { throw e }
                catch (e: Exception) { last = e; if (!quotaLike(e)) break }
            }
        }
        val reason = (last?.message ?: "").take(120)
        throw Exception("AI is not available right now (key, quota or internet). Phone commands still work. " + reason)
    }

    private fun completeWith(ctx: Context, p: String, system: String, prompt: String, maxTokens: Int, search: Boolean, keyOverride: String? = null): String {
        val key = keyOverride ?: key(ctx, p)
        val model = PlanAi.modelFor(ctx, p).ifBlank { model(ctx, p) }
        return when (p) {
            "anthropic" -> anthropic(key, model, system, prompt, maxTokens, search)
            "cloud" -> cloud(ctx, key, model, system, prompt)
            "gemini" -> gemini(key, model, system, prompt, maxTokens)
            else -> openAiCompatible(base(ctx, p), key, model, system, prompt, maxTokens)
        }
    }

    /** TS Cloud: the server holds the AI keys; each request costs coins (tier 1 lite, 2 standard, 3 pro). */
    /** The website login token (encrypted on the phone), used to reach the AI server. Null if not logged in. */
    private fun siteToken(ctx: Context): String? = try {
        val enc = prefs(ctx).getString("auth_token_enc", "").orEmpty()
        if (enc.isBlank()) null else SecretVault.decryptString(enc)
    } catch (e: Exception) { null }

    private fun aiServerChat(token: String, system: String, prompt: String): String {
        val c = URL(Config.AI_SERVER.trimEnd('/') + "/api.php").openConnection() as java.net.HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 120000
        c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Authorization", "Bearer $token")
        c.outputStream.use { it.write(JSONObject().put("action", "chat").put("system", system).put("prompt", prompt).toString().toByteArray(Charsets.UTF_8)) }
        val code = c.responseCode
        val body = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        val j = JSONObject(if (body.isBlank()) "{}" else body)
        if (code == 429) throw LimitReached(j.optLong("reset_at", 0L) * 1000L)
        if (code >= 400) throw Exception(j.optString("error", "AI server error $code"))
        return j.optString("text")
    }

    private fun cloud(ctx: Context, token: String, tier: String, system: String, prompt: String): String {
        if (Config.AI_SERVER.isNotBlank()) return aiServerChat(token, system, prompt)
        val r = Account.post("chat", JSONObject().put("system", system).put("prompt", prompt).put("tier", tier.toIntOrNull() ?: 1), token)
        val j = r.second
        if (r.first == 200) {
            val c = j.optJSONObject("coins")
            if (c != null) prefs(ctx).edit().putString("coins_text", "${c.optInt("daily_left")}/${c.optInt("cap")}" + (if (c.optInt("bonus") > 0) "+${c.optInt("bonus")}" else "")).apply()
            return j.optString("text")
        }
        if (r.first == 401) prefs(ctx).edit().remove("svtoken").apply()
        if (r.first == 402 || r.first == 429) {
            val reset = if (j.has("reset_at")) j.optLong("reset_at") * 1000L else nextMidnightMs()
            throw LimitReached(reset)
        }
        throw Exception(j.optString("error", "Server error ${r.first}"))
    }

    private fun anthropic(key: String, model: String, system: String, prompt: String, maxTokens: Int, search: Boolean): String {
        val body = JSONObject().put("model", model).put("max_tokens", maxTokens).put("system", system)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        if (search) body.put("tools", JSONArray().put(JSONObject().put("type", "web_search_20250305").put("name", "web_search").put("max_uses", 3)))
        val (code, text) = http("POST", "https://api.anthropic.com/v1/messages",
            mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01", "content-type" to "application/json"), body.toString())
        if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
        val blocks = JSONObject(text).getJSONArray("content")
        val sb = StringBuilder()
        for (i in 0 until blocks.length()) {
            val b = blocks.getJSONObject(i)
            if (b.optString("type") == "text") sb.append(b.optString("text"))
        }
        return sb.toString()
    }

    private fun openAiCompatible(base: String, key: String, model: String, system: String, prompt: String, maxTokens: Int): String {
        val body = JSONObject().put("model", model).put("max_tokens", maxTokens.coerceIn(256, 4096)).put("messages", JSONArray()
            .put(JSONObject().put("role", "system").put("content", system))
            .put(JSONObject().put("role", "user").put("content", prompt))).toString()
        val (code, text) = http("POST", "$base/chat/completions",
            mapOf("Authorization" to "Bearer $key", "Content-Type" to "application/json"), body)
        if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
        val msg = JSONObject(text).getJSONArray("choices").getJSONObject(0).getJSONObject("message")
        val c = msg.opt("content")
        return if (c is JSONArray) (0 until c.length()).joinToString("") { c.getJSONObject(it).optString("text") } else msg.optString("content")
    }

    private fun gemini(key: String, model: String, system: String, prompt: String, maxTokens: Int): String {
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("maxOutputTokens", maxTokens.coerceIn(256, 4096))).toString()
        val (code, text) = http("POST", "https://generativelanguage.googleapis.com/v1beta/models/${model.removePrefix("models/")}:generateContent",
            mapOf("x-goog-api-key" to key, "Content-Type" to "application/json"), body)
        if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
        val parts = JSONObject(text).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
        return (0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") }
    }

    /**
     * Blocking. Like complete(), but with labelled JPEG pictures (used by Sara Watch).
     * Works with Claude, OpenAI, Gemini, Grok and custom OpenAI-compatible services whose model accepts images. Not available on TS Cloud.
     */
    /** Picture questions: try the chosen provider first, then every other provider that has a key. */
    /** Native tool calling. Returns the next action as an action object, or null when the provider cannot use tools. */
    /** A JSON POST with the retry, used by the Gemini extras. */
    fun postJson(url: String, headers: Map<String, String>, body: String): Pair<Int, String> =
        httpRetry("POST", url, headers + ("Content-Type" to "application/json"), body)

    /** One retry after 2 seconds for "too many requests" (429) or a server error (5xx). */
    private fun httpRetry(method: String, url: String, headers: Map<String, String>, body: String? = null): Pair<Int, String> {
        val first = http(method, url, headers, body)
        if (first.first != 429 && first.first < 500) return first
        Thread.sleep(2000)
        return http(method, url, headers, body)
    }

    /** Tries the chosen provider first, then the other providers that have a key, so one failing provider does not stop the agent. */
    fun nextTool(ctx: Context, system: String, prompt: String): JSONObject? {
        val first = provider(ctx)
        val order = listOf(first) + listOf("anthropic", "gemini", "openai", "grok").filter { it != first && key(ctx, it).isNotBlank() }
        var lastErr: Exception? = null
        for (p in order) {
            try {
                val r = nextToolFor(ctx, p, system, prompt)
                if (r != null) return r
            } catch (e: Exception) { lastErr = e }
        }
        if (lastErr != null) throw lastErr
        return null
    }

    private fun nextToolFor(ctx: Context, p: String, system: String, prompt: String): JSONObject? {
        if (p !in setOf("anthropic", "openai", "gemini", "grok")) return null
        val k = key(ctx, p); val m = PlanAi.modelFor(ctx, p).ifBlank { model(ctx, p) }
        if (k.isEmpty() || m.isEmpty()) return null
        readMs.set(60000)
        val tools = NativeTools.forProvider(if (p == "anthropic") "anthropic" else if (p == "gemini") "gemini" else "openai")
        return when (p) {
            "anthropic" -> {
                val body = JSONObject().put("model", m).put("max_tokens", 1400).put("system", system)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
                    .put("tools", tools).put("tool_choice", JSONObject().put("type", "any")).toString()
                val (code, text) = httpRetry("POST", "https://api.anthropic.com/v1/messages",
                    mapOf("x-api-key" to k, "anthropic-version" to "2023-06-01", "content-type" to "application/json"), body)
                if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
                val blocks = JSONObject(text).getJSONArray("content")
                var said = ""
                for (i in 0 until blocks.length()) {
                    val b = blocks.getJSONObject(i)
                    if (b.optString("type") == "tool_use") return NativeTools.toAction(b.optString("name"), b.optJSONObject("input"))
                    if (b.optString("type") == "text") said += b.optString("text")
                }
                JSONObject().put("action", "done").put("message", said.trim().ifBlank { "Done." })
            }
            "gemini" -> {
                val decl = JSONArray()
                for (i in 0 until tools.length()) decl.put(tools.getJSONObject(i).getJSONObject("parameters").let { JSONObject().put("name", tools.getJSONObject(i).getString("name")).put("description", tools.getJSONObject(i).getString("description")).put("parameters", it) })
                val body = JSONObject().put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                    .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                    .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", decl)))
                    .put("toolConfig", JSONObject().put("functionCallingConfig", JSONObject().put("mode", "ANY")))
                    .put("generationConfig", JSONObject().put("maxOutputTokens", 1400)).toString()
                val (code, text) = httpRetry("POST", "https://generativelanguage.googleapis.com/v1beta/models/${m.removePrefix("models/")}:generateContent",
                    mapOf("x-goog-api-key" to k, "Content-Type" to "application/json"), body)
                if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
                val parts = JSONObject(text).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                var said = ""
                for (i in 0 until parts.length()) {
                    val pt = parts.getJSONObject(i)
                    val fc = pt.optJSONObject("functionCall")
                    if (fc != null) return NativeTools.toAction(fc.optString("name"), fc.optJSONObject("args"))
                    said += pt.optString("text")
                }
                JSONObject().put("action", "done").put("message", said.trim().ifBlank { "Done." })
            }
            else -> {
                val base0 = base(ctx, p)
                val body = JSONObject().put("model", m).put("max_tokens", 1400)
                    .put("messages", JSONArray().put(JSONObject().put("role", "system").put("content", system)).put(JSONObject().put("role", "user").put("content", prompt)))
                    .put("tools", tools).put("tool_choice", "required").toString()
                val (code, text) = httpRetry("POST", "$base0/chat/completions", mapOf("Authorization" to "Bearer $k", "Content-Type" to "application/json"), body)
                if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
                val msg = JSONObject(text).getJSONArray("choices").getJSONObject(0).getJSONObject("message")
                val calls = msg.optJSONArray("tool_calls")
                if (calls != null && calls.length() > 0) {
                    val f = calls.getJSONObject(0).getJSONObject("function")
                    val args = try { JSONObject(f.optString("arguments", "{}")) } catch (e: Exception) { JSONObject() }
                    return NativeTools.toAction(f.optString("name"), args)
                }
                JSONObject().put("action", "done").put("message", msg.optString("content").trim().ifBlank { "Done." })
            }
        }
    }

    /**
     * Image creation from a photo and a style prompt (image-to-image). Uses the Gemini key and the image model
     * set in Settings (default gemini-2.5-flash-image). Returns the image bytes and its mime type.
     */
    fun generateImage(ctx: Context, prompt: String, photo: ByteArray?): Pair<ByteArray, String> {
        val k = key(ctx, "gemini")
        if (k.isBlank()) throw Exception("Add a Gemini key in Settings to create images.")
        val m = prefs(ctx).getString("image_model", "")?.trim()?.ifBlank { null } ?: "gemini-2.5-flash-image"
        val parts = JSONArray()
        if (photo != null) parts.put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg")
            .put("data", android.util.Base64.encodeToString(photo, android.util.Base64.NO_WRAP))))
        parts.put(JSONObject().put("text", prompt))
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", JSONObject().put("responseModalities", JSONArray().put("TEXT").put("IMAGE"))).toString()
        val (code, text) = httpRetry("POST", "https://generativelanguage.googleapis.com/v1beta/models/$m:generateContent",
            mapOf("x-goog-api-key" to k, "Content-Type" to "application/json"), body)
        if (code !in 200..299) throw Exception("Image error $code: " + text.take(160))
        val cand = JSONObject(text).optJSONArray("candidates")?.optJSONObject(0)
        val out = cand?.optJSONObject("content")?.optJSONArray("parts")
        if (out != null) for (i in 0 until out.length()) {
            val d = out.getJSONObject(i).optJSONObject("inlineData") ?: out.getJSONObject(i).optJSONObject("inline_data")
            if (d != null) {
                val mime = d.optString("mimeType", d.optString("mime_type", "image/png"))
                return android.util.Base64.decode(d.optString("data"), android.util.Base64.DEFAULT) to mime
            }
        }
        val why = out?.let { p -> (0 until p.length()).map { p.getJSONObject(it).optString("text") }.joinToString(" ").trim() } ?: ""
        throw Exception("No image came back. " + (why.ifBlank { "This key or model may not create images." }).take(200))
    }

    fun completeVision(ctx: Context, system: String, prompt: String, images: List<Pair<String, ByteArray>>, maxTokens: Int): String {
        val first = provider(ctx)
        val order = (listOf(first, "anthropic", "gemini", "openai", "grok", "custom"))
            .distinct().filter { it != "cloud" && it != "local" && key(ctx, it).isNotEmpty() && model(ctx, it).isNotEmpty() }
        if (order.isEmpty()) throw Exception("Sara Watch needs your own AI key (Claude, OpenAI, Gemini, Grok or custom) with a model chosen")
        var last: Exception? = null
        for (p in order) {
            try { return visionWith(ctx, p, system, prompt, images, maxTokens) }
            catch (e: Exception) { last = e }
        }
        throw last ?: Exception("AI is not available right now")
    }

    private fun visionWith(ctx: Context, p: String, system: String, prompt: String, images: List<Pair<String, ByteArray>>, maxTokens: Int): String {
        val key = key(ctx, p)
        val model = model(ctx, p)
        if (key.isEmpty() || model.isEmpty()) throw Exception("Add an AI key and choose a model first")
        fun b64(b: ByteArray) = android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP)
        when (p) {
            "anthropic" -> {
                val content = JSONArray()
                images.forEach { (label, jpg) ->
                    content.put(JSONObject().put("type", "text").put("text", label))
                    content.put(JSONObject().put("type", "image").put("source",
                        JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", b64(jpg))))
                }
                content.put(JSONObject().put("type", "text").put("text", prompt))
                val body = JSONObject().put("model", model).put("max_tokens", maxTokens).put("system", system)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))
                val (code, text) = http("POST", "https://api.anthropic.com/v1/messages",
                    mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01", "content-type" to "application/json"), body.toString())
                if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
                val blocks = JSONObject(text).getJSONArray("content")
                val sb = StringBuilder()
                for (i in 0 until blocks.length()) {
                    val bl = blocks.getJSONObject(i)
                    if (bl.optString("type") == "text") sb.append(bl.optString("text"))
                }
                return sb.toString()
            }
            "gemini" -> {
                val parts = JSONArray()
                images.forEach { (label, jpg) ->
                    parts.put(JSONObject().put("text", label))
                    parts.put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg").put("data", b64(jpg))))
                }
                parts.put(JSONObject().put("text", prompt))
                val body = JSONObject()
                    .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                    .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts))).toString()
                val (code, text) = http("POST", "https://generativelanguage.googleapis.com/v1beta/models/${model.removePrefix("models/")}:generateContent",
                    mapOf("x-goog-api-key" to key, "Content-Type" to "application/json"), body)
                if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
                val ps = JSONObject(text).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                return (0 until ps.length()).joinToString("") { ps.getJSONObject(it).optString("text") }
            }
            else -> {
                val base = base(ctx, p)
                val content = JSONArray()
                images.forEach { (label, jpg) ->
                    content.put(JSONObject().put("type", "text").put("text", label))
                    content.put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64," + b64(jpg))))
                }
                content.put(JSONObject().put("type", "text").put("text", prompt))
                val body = JSONObject().put("model", model).put("messages", JSONArray()
                    .put(JSONObject().put("role", "system").put("content", system))
                    .put(JSONObject().put("role", "user").put("content", content))).toString()
                val (code, text) = http("POST", "$base/chat/completions",
                    mapOf("Authorization" to "Bearer $key", "Content-Type" to "application/json"), body)
                if (code !in 200..299) throw Exception("AI error $code: ${text.take(160)}")
                val msg = JSONObject(text).getJSONArray("choices").getJSONObject(0).getJSONObject("message")
                val c = msg.opt("content")
                return if (c is JSONArray) (0 until c.length()).joinToString("") { c.getJSONObject(it).optString("text") } else msg.optString("content")
            }
        }
    }

    /** Blocking. Model ids the active provider offers, or an error message. */
    /** Free models only: Gemini flash models, and OpenRouter-style ids ending in :free. */
    fun listModels(ctx: Context): Pair<List<String>, String?> {
        val (list, err) = listModelsRaw(ctx)
        val free = when (provider(ctx)) {
            "gemini" -> list.filter { id -> id.contains("flash") && !Regex("pro|image|audio|live|tts|embedding|computer|deep-research|exp").containsMatchIn(id) }
            "custom" -> list.filter { it.endsWith(":free") }
            else -> list
        }
        return free to err
    }

    private fun listModelsRaw(ctx: Context): Pair<List<String>, String?> {
        val p = provider(ctx)
        val key = key(ctx, p)
        if (key.isEmpty()) return emptyList<String>() to (if (p == "cloud") "Log in to your account first (SETTINGS)" else "Enter the key for ${p.uppercase()} first")
        if (p == "cloud") return listOf("1", "2", "3") to null
        return try {
            when (p) {
                "anthropic" -> {
                    val (c, t) = http("GET", "https://api.anthropic.com/v1/models?limit=100", mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"))
                    if (c != 200) return emptyList<String>() to "Error $c: ${t.take(120)}"
                    val a = JSONObject(t).getJSONArray("data")
                    (0 until a.length()).map { a.getJSONObject(it).getString("id") }.sortedDescending() to null
                }
                "gemini" -> {
                    val (c, t) = http("GET", "https://generativelanguage.googleapis.com/v1beta/models?pageSize=200", mapOf("x-goog-api-key" to key))
                    if (c != 200) return emptyList<String>() to "Error $c: ${t.take(120)}"
                    val a = JSONObject(t).getJSONArray("models")
                    val out = ArrayList<String>()
                    for (i in 0 until a.length()) {
                        val m = a.getJSONObject(i)
                        val methods = m.optJSONArray("supportedGenerationMethods")
                        var ok = false
                        if (methods != null) for (j in 0 until methods.length()) if (methods.getString(j) == "generateContent") ok = true
                        if (ok) out.add(m.getString("name").removePrefix("models/"))
                    }
                    out.sortedDescending() to null
                }
                else -> {
                    val base = base(ctx, p)
                    if (!base.startsWith("https://")) return emptyList<String>() to "Set the provider base URL first"
                    val (c, t) = http("GET", "$base/models", mapOf("Authorization" to "Bearer $key"))
                    if (c != 200) return emptyList<String>() to "Error $c: ${t.take(120)}"
                    val a = JSONObject(t).getJSONArray("data")
                    (0 until a.length()).map { a.getJSONObject(it).getString("id") }.sortedDescending() to null
                }
            }
        } catch (e: Exception) { emptyList<String>() to "Network error: ${e.message}" }
    }
}
