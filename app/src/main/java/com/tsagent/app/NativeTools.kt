package com.tsagent.app

import org.json.JSONArray
import org.json.JSONObject

/**
 * Native tool calling. Every phone action is a tool the model can call, with typed arguments,
 * instead of a JSON object written inside text. The result is turned into the same action object
 * the agent already runs, so the phone code does not change.
 */
object NativeTools {
    val actions = listOf(
        "done", "need_permission", "confirm", "open_app", "open_url", "open_settings", "quick_settings",
        "tap", "type", "scroll", "back", "home", "wait", "look_screen", "look_camera", "take_photo", "record_video",
        "dial", "draft_sms", "draft_email", "voice_send", "telegram", "share_media", "play_song", "autoplay",
        "set_alarm", "set_timer", "add_event", "flashlight", "remember", "save_file", "batch",
        "code_write", "code_run", "termux", "web_read", "web_list", "web_write", "web_db", "web_check"
    )

    /** Every argument any action may use. Each tool takes the subset it needs. */
    private val fields = linkedMapOf(
        "app" to "App name, for example YouTube, Facebook, WhatsApp",
        "number" to "Phone number with country code",
        "to" to "Recipient name or number",
        "body" to "Message or post text",
        "subject" to "Email subject",
        "text" to "Text to type or search",
        "url" to "Web address",
        "label" to "Short label or title",
        "name" to "A name (song, file, site, person)",
        "message" to "The message the user will read and hear. Required for done.",
        "content" to "File or code content",
        "title" to "Title",
        "path" to "File path",
        "permission" to "Permission name: camera, mic, contacts, sms, location, storage, accessibility, overlay",
        "side" to "Side or direction: left, right, up, down",
        "which" to "Which item or choice",
        "lang" to "Language code: en or bn",
        "job" to "Job or task name",
        "site" to "cPanel site name",
        "kind" to "Kind of item",
        "start" to "Start time or step",
        "notes" to "Notes",
        "caption" to "Caption"
    )

    private fun describe(action: String): String = when (action) {
        "done" -> "Finish the goal. Put the final answer for the user in message."
        "need_permission" -> "Ask the user to allow a permission before an action needs it."
        "open_app" -> "Open an app by name."
        "dial" -> "Call a number or contact."
        "draft_sms", "draft_email", "voice_send", "telegram" -> "Prepare or send a message."
        "play_song" -> "Play a song in the music app."
        "set_alarm", "set_timer", "add_event" -> "Create an alarm, timer or calendar event."
        "tap", "type", "scroll", "back", "home", "wait" -> "Control the screen: tap, type, scroll or press a button."
        "look_screen" -> "Read the current screen."
        "web_read", "web_list", "web_write", "web_db", "web_check" -> "Work with a cPanel website."
        "code_write", "code_run", "termux" -> "Write, run or check code on the phone."
        else -> "Phone action: $action. Fill only the fields it needs."
    }

    /** The tool list in the format of one provider. */
    fun forProvider(p: String): JSONArray {
        val out = JSONArray()
        for (a in actions) {
            val props = JSONObject()
            for ((k, d) in fields) props.put(k, JSONObject().put("type", if (p == "gemini") "STRING" else "string").put("description", d))
            val schema = JSONObject().put("type", if (p == "gemini") "OBJECT" else "object").put("properties", props)
            val desc = describe(a)
            when (p) {
                "anthropic" -> out.put(JSONObject().put("name", a).put("description", desc).put("input_schema", schema))
                "gemini" -> out.put(JSONObject().put("name", a).put("description", desc).put("parameters", schema))
                else -> out.put(JSONObject().put("type", "function").put("function", JSONObject().put("name", a).put("description", desc).put("parameters", schema)))
            }
        }
        return out
    }

    /** Turns a tool call into the action object the agent runs. */
    fun toAction(name: String, args: JSONObject?): JSONObject {
        val o = JSONObject()
        val a = args ?: JSONObject()
        val keys = a.keys()
        while (keys.hasNext()) { val k = keys.next(); o.put(k, a.opt(k)) }
        o.put("action", name)
        return o
    }
}
