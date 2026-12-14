package com.tsagent.app

import android.content.Context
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
 * Encrypted backup and restore of the app's settings, notes, customers, business data and projects.
 * The backup is AES-256-GCM, with a key made from your backup passphrase (PBKDF2). Without the passphrase it cannot be read.
 */
object Backup {
    private const val MAGIC = "TSBK1"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    private fun key(pass: String, salt: ByteArray): SecretKeySpec {
        val k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pass.toCharArray(), salt, 150000, 256)).encoded
        return SecretKeySpec(k, "AES")
    }

    /** All settings and data as one encrypted block. Returns the bytes to save. */
    fun export(ctx: Context, pass: String): ByteArray {
        val data = JSONObject()
        val settings = JSONObject()
        for ((k, v) in prefs(ctx).all) {
            val o = JSONObject().put("v", v?.toString() ?: "")
            o.put("t", when (v) { is Boolean -> "b"; is Int -> "i"; is Long -> "l"; is Float -> "f"; else -> "s" })
            settings.put(k, o)
        }
        data.put("settings", settings)

        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            z.putNextEntry(ZipEntry("data.json")); z.write(data.toString().toByteArray(Charsets.UTF_8)); z.closeEntry()
            val root = File(ctx.filesDir, "projects")
            if (root.exists()) root.walkTopDown().filter { it.isFile }.forEach { f ->
                z.putNextEntry(ZipEntry("projects/" + f.relativeTo(root).path.replace('\\', '/')))
                f.inputStream().use { it.copyTo(z) }; z.closeEntry()
            }
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key(pass, salt), GCMParameterSpec(128, iv))
        val enc = c.doFinal(bos.toByteArray())
        return MAGIC.toByteArray(Charsets.US_ASCII) + salt + iv + enc
    }

    /** Restores settings and projects from a backup. Throws when the passphrase is wrong or the backup is damaged. */
    fun restore(ctx: Context, bytes: ByteArray, pass: String) {
        val head = MAGIC.length
        require(bytes.size > head + 28 && String(bytes, 0, head, Charsets.US_ASCII) == MAGIC) { "This is not a TS Agent backup." }
        val salt = bytes.copyOfRange(head, head + 16)
        val iv = bytes.copyOfRange(head + 16, head + 28)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(pass, salt), GCMParameterSpec(128, iv))
        val plain = try { c.doFinal(bytes.copyOfRange(head + 28, bytes.size)) } catch (e: Exception) { throw Exception("Wrong passphrase or damaged backup.") }

        var settingsJson: JSONObject? = null
        val projects = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(plain)).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                val body = zin.readBytes()
                when {
                    e.name == "data.json" -> settingsJson = JSONObject(String(body, Charsets.UTF_8))
                    e.name.startsWith("projects/") -> projects[e.name.removePrefix("projects/")] = body
                }
                e = zin.nextEntry
            }
        }
        val s = settingsJson?.optJSONObject("settings") ?: throw Exception("The backup has no settings.")
        val ed = prefs(ctx).edit().clear()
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
        val root = File(ctx.filesDir, "projects")
        for ((rel, body) in projects) {
            val target = File(root, rel)
            if (!target.canonicalPath.startsWith(root.canonicalPath)) continue
            target.parentFile?.mkdirs(); target.writeBytes(body)
        }
    }
}
