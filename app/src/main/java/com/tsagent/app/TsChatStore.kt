package com.tsagent.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** TS Chat contacts and the inbox (received messages, newest first). Stored on this phone only. */
object TsChatStore {
    private fun prefs(c: Context) = Profiles.prefs(c)

    fun contacts(c: Context): List<JSONObject> = try {
        val a = JSONArray(prefs(c).getString("tschat_contacts", "[]")); (0 until a.length()).map { a.getJSONObject(it) }
    } catch (e: Exception) { emptyList() }

    fun saveContacts(c: Context, list: List<JSONObject>) {
        val a = JSONArray(); list.forEach { a.put(it) }; prefs(c).edit().putString("tschat_contacts", a.toString()).apply()
    }

    fun inbox(c: Context): List<JSONObject> = try {
        val a = JSONArray(prefs(c).getString("tschat_inbox", "[]")); (0 until a.length()).map { a.getJSONObject(it) }
    } catch (e: Exception) { emptyList() }

    /** Keeps the last 50 received messages. */
    fun addInbox(c: Context, from: String, text: String) {
        val a = JSONArray(prefs(c).getString("tschat_inbox", "[]"))
        a.put(JSONObject().put("from", from).put("text", text).put("t", System.currentTimeMillis()))
        val keep = JSONArray()
        for (i in maxOf(0, a.length() - 50) until a.length()) keep.put(a.getJSONObject(i))
        prefs(c).edit().putString("tschat_inbox", keep.toString()).apply()
    }
}
