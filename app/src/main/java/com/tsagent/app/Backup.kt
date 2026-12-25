package com.tsagent.app

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypted backup of EVERYTHING: every profile (settings, notes, chats, business data, accounts),
 * every project, and every file saved to Downloads/TS Agent. AES-256-GCM, key from your passphrase (PBKDF2).
 * Not included: values locked to this phone's Keystore (the authenticator secrets and the saved login token).
 * Those must be added again on a new phone.
 */
object Backup {
    private const val MAGIC = "TSBK1"
    private const val KEEP_ON_THIS_PHONE = "|auth_vault|auth_token_enc|"

    private fun key(pass: String, salt: ByteArray): SecretKeySpec {
        val k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pass.toCharArray(), salt, 150000, 256)).encoded
        return SecretKeySpec(k, "AES")
    }

    private fun settingsOf(p: android.content.SharedPreferences): JSONObject {
        val settings = JSONObject()
        for ((k, v) in p.all) {
            if (KEEP_ON_THIS_PHONE.contains("|$k|")) continue
            val o = JSONObject().put("v", v?.toString() ?: "")
            o.put("t", when (v) { is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; else -> "s" })
            settings.put(k, o)
        }
        return settings
    }

    /** Every profile, every project, every saved file. Returns the bytes to save. */
    fun export(ctx: Context, pass: String, onlyCurrent: Boolean = false): ByteArray {
        val profiles = JSONArray()
        for (pr in Profiles.list(ctx).filter { !onlyCurrent || it.optString("id") == Profiles.currentId(ctx) }) {
            val id = pr.optString("id")
            profiles.put(JSONObject().put("id", id).put("name", pr.optString("name")).put("settings", settingsOf(Profiles.prefsFor(ctx, id))))
        }
        val apps = JSONArray()
        try {
            for (pi in ctx.packageManager.getInstalledPackages(0)) {
                val ai = pi.applicationInfo ?: continue
                if (ai.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0) continue
                apps.put(JSONObject().put("pkg", pi.packageName).put("name", ctx.packageManager.getApplicationLabel(ai).toString()))
            }
        } catch (e: Exception) { }
        val data = JSONObject().put("version", 3).put("current", Profiles.currentId(ctx)).put("profiles", profiles).put("apps", apps)

        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            z.putNextEntry(ZipEntry("data.json")); z.write(data.toString().toByteArray(Charsets.UTF_8)); z.closeEntry()
            val root = File(ctx.filesDir, "projects")
            if (root.exists()) root.walkTopDown().filter { it.isFile }.forEach { f ->
                z.putNextEntry(ZipEntry("projects/" + f.relativeTo(root).path.replace('\\', '/')))
                f.inputStream().use { it.copyTo(z) }; z.closeEntry()
            }
            for ((name, bytes) in savedFiles(ctx)) {
                z.putNextEntry(ZipEntry("downloads/$name")); z.write(bytes); z.closeEntry()
            }
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key(pass, salt), GCMParameterSpec(128, iv))
        val enc = c.doFinal(bos.toByteArray())
        return MAGIC.toByteArray(Charsets.US_ASCII) + salt + iv + enc
    }

    /** Files saved by the app in Downloads/TS Agent, read back as bytes. */
    private fun savedFiles(ctx: Context): List<Pair<String, ByteArray>> {
        if (Build.VERSION.SDK_INT < 29) return emptyList()
        val out = ArrayList<Pair<String, ByteArray>>()
        val coll = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        ctx.contentResolver.query(coll, arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME),
            "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?", arrayOf("%TS Agent%"), null)?.use { c ->
            while (c.moveToNext()) {
                val uri = ContentUris.withAppendedId(coll, c.getLong(0))
                val name = c.getString(1) ?: continue
                try { ctx.contentResolver.openInputStream(uri)?.use { out += name to it.readBytes() } } catch (e: Exception) { }
            }
        }
        return out
    }

    /** Restores everything from a backup. Throws when the passphrase is wrong or the backup is damaged. */
    fun restore(ctx: Context, bytes: ByteArray, pass: String) {
        val head = MAGIC.length
        require(bytes.size > head + 28 && String(bytes, 0, head, Charsets.US_ASCII) == MAGIC) { "This is not a TS Agent backup." }
        val salt = bytes.copyOfRange(head, head + 16)
        val iv = bytes.copyOfRange(head + 16, head + 28)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(pass, salt), GCMParameterSpec(128, iv))
        val plain = try { c.doFinal(bytes.copyOfRange(head + 28, bytes.size)) } catch (e: Exception) { throw Exception("Wrong passphrase or damaged backup.") }

        var data: JSONObject? = null
        var appList: JSONArray? = null
        val projects = HashMap<String, ByteArray>()
        val downloads = ArrayList<Pair<String, ByteArray>>()
        ZipInputStream(ByteArrayInputStream(plain)).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                val body = zin.readBytes()
                when {
                    e.name == "data.json" -> {
                        data = JSONObject(String(body, Charsets.UTF_8))
                        appList = data?.optJSONArray("apps")
                    }
                    e.name.startsWith("projects/") -> projects[e.name.removePrefix("projects/")] = body
                    e.name.startsWith("downloads/") -> downloads += e.name.removePrefix("downloads/") to body
                }
                e = zin.nextEntry
            }
        }
        val d = data ?: throw Exception("The backup has no data.")
        if (d.has("profiles")) {
            val arr = d.getJSONArray("profiles")
            val list = ArrayList<JSONObject>()
            for (i in 0 until arr.length()) {
                val pr = arr.getJSONObject(i)
                val id = pr.getString("id")
                list += JSONObject().put("id", id).put("name", pr.optString("name"))
                writeSettings(Profiles.prefsFor(ctx, id), pr.getJSONObject("settings"))
            }
            Profiles.restoreList(ctx, list, d.optString("current", "main"))
        } else {
            // older backups: one set of settings, for the main profile
            writeSettings(Profiles.prefsFor(ctx, "main"), d.getJSONObject("settings"))
        }
        val root = File(ctx.filesDir, "projects")
        for ((rel, body) in projects) {
            val target = File(root, rel)
            if (!target.canonicalPath.startsWith(root.canonicalPath)) continue
            target.parentFile?.mkdirs(); target.writeBytes(body)
        }
        for ((name, body) in downloads) FileOut.save(ctx, name, body)
        appList?.let { Profiles.prefs(ctx).edit().putString("restore_apps", it.toString()).apply() }
    }

    private fun writeSettings(p: android.content.SharedPreferences, s: JSONObject) {
        val ed = p.edit().clear()
        val keys = s.keys()
        while (keys.hasNext()) {
            val k = keys.next(); val o = s.getJSONObject(k); val v = o.optString("v")
            when (o.optString("t")) {
                "b" -> ed.putBoolean(k, v == "true")
                "i" -> ed.putInt(k, v.toIntOrNull() ?: 0)
                "l" -> ed.putLong(k, v.toLongOrNull() ?: 0L)
                "f" -> ed.putFloat(k, v.toFloatOrNull() ?: 0f)
                else -> ed.putString(k, v)
            }
        }
        ed.commit()
    }


    /**
     * Backup check (step 6): opens a backup in memory and reports what it holds, WITHOUT writing anything to the phone.
     * Returns a report, or throws with a clear message if the passphrase is wrong or the file is damaged.
     */
    fun verify(bytes: ByteArray, pass: String): String {
        val head = MAGIC.length
        require(bytes.size > head + 28 && String(bytes, 0, head, Charsets.US_ASCII) == MAGIC) { "এটি TS Agent-এর ব্যাকআপ নয়।" }
        val salt = bytes.copyOfRange(head, head + 16)
        val iv = bytes.copyOfRange(head + 16, head + 28)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(pass, salt), GCMParameterSpec(128, iv))
        val plain = try { c.doFinal(bytes.copyOfRange(head + 28, bytes.size)) } catch (e: Exception) { throw Exception("পাসফ্রেজ ভুল, বা ব্যাকআপ নষ্ট।") }
        var profiles = 0; var settings = 0; var projects = 0; var downloads = 0; var hasData = false
        ZipInputStream(ByteArrayInputStream(plain)).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                val body = zin.readBytes()
                when {
                    e.name == "data.json" -> {
                        hasData = true
                        val d = JSONObject(String(body, Charsets.UTF_8))
                        if (d.has("profiles")) {
                            val arr = d.getJSONArray("profiles")
                            profiles = arr.length()
                            for (i in 0 until arr.length()) settings += arr.getJSONObject(i).optJSONObject("settings")?.length() ?: 0
                        } else settings = d.optJSONObject("settings")?.length() ?: 0
                    }
                    e.name.startsWith("projects/") -> projects++
                    e.name.startsWith("downloads/") -> downloads++
                }
                e = zin.nextEntry
            }
        }
        require(hasData) { "ব্যাকআপে তথ্য ফাইল নেই।" }
        return "ব্যাকআপ ঠিক আছে।\nপ্রোফাইল: $profiles\nসেটিং: $settings\nপ্রজেক্ট ফাইল: $projects\nসংরক্ষিত ফাইল: $downloads\n(কিছু লেখা হয়নি, শুধু যাচাই হয়েছে)"
    }
}
