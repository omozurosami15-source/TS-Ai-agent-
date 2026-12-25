package com.tsagent.app

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Backs up the gallery (every photo and video on the phone) to the app's private Drive folder, one encrypted file per item.
 * Nothing is deleted from the phone or from Drive. On a new phone or account, restore brings the items back to the gallery.
 * Items bigger than 150 MB are skipped and counted, to keep the phone's memory safe.
 */
object MediaBackup {
    private const val SALT_FILE = "ts-media-salt.bin"
    private const val MAX_BYTES = 150L * 1024 * 1024

    class Item(val id: Long, val uri: Uri, val name: String, val mime: String, val taken: Long, val isVideo: Boolean, val size: Long)

    private fun key(pass: String, salt: ByteArray): SecretKeySpec {
        val k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pass.toCharArray(), salt, 150000, 256)).encoded
        return SecretKeySpec(k, "AES")
    }

    fun localItems(ctx: Context): List<Item> {
        val out = ArrayList<Item>()
        for (isVideo in listOf(false, true)) {
            val coll = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val proj = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.DATE_TAKEN, MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns.SIZE)
            ctx.contentResolver.query(coll, proj, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val taken = c.getLong(3).takeIf { it > 0 } ?: c.getLong(4) * 1000L
                    out += Item(id, ContentUris.withAppendedId(coll, id), c.getString(1) ?: "media-$id", c.getString(2) ?: "application/octet-stream", taken, isVideo, c.getLong(5))
                }
            }
        }
        return out
    }

    /** Uploads every gallery item that is not uploaded yet. Returns a summary. */
    fun upload(ctx: Context, acc: GoogleSignInAccount, pass: String, progress: (String) -> Unit): String {
        val t = DriveBackup.token(ctx, acc)
        val salt = saltFor(ctx, t)
        val k = key(pass, salt)
        val done = Profiles.prefs(ctx).getStringSet("media_done", emptySet())?.toMutableSet() ?: mutableSetOf()
        val items = localItems(ctx)
        var sent = 0; var skipped = 0; var big = 0
        for ((n, m) in items.withIndex()) {
            val tag = "${m.id}:${m.size}"
            if (done.contains(tag)) continue
            if (m.size > MAX_BYTES) { big++; continue }
            try {
                val bytes = ctx.contentResolver.openInputStream(m.uri)?.use { it.readBytes() } ?: throw Exception("cannot read")
                val header = JSONObject().put("name", m.name).put("mime", m.mime).put("taken", m.taken).put("video", m.isVideo).toString().toByteArray(Charsets.UTF_8)
                val payload = ByteArrayOutputStream().apply { write(header.size shr 24); write(header.size shr 16); write(header.size shr 8); write(header.size); write(header); write(bytes) }.toByteArray()
                val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
                val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, k, GCMParameterSpec(128, iv))
                val blob = iv + c.doFinal(payload)
                DriveBackup.uploadNamed(ctx, t, "m_${m.id}_${m.size}.tsm", blob)
                done += tag; sent++
                if (sent % 10 == 0) Profiles.prefs(ctx).edit().putStringSet("media_done", done).apply()
                progress("Uploaded ${sent} of ${items.size - skipped - big} (${n + 1}/${items.size})")
            } catch (e: Exception) { skipped++ }
        }
        Profiles.prefs(ctx).edit().putStringSet("media_done", done).apply()
        return "Gallery backup done: $sent new item(s) uploaded, $skipped failed, $big too big (over 150 MB)."
    }

    /** Brings every backed-up item back to the gallery (Pictures/TS Agent and Movies/TS Agent). Items already restored are skipped. */
    fun restore(ctx: Context, acc: GoogleSignInAccount, pass: String, progress: (String) -> Unit): String {
        val t = DriveBackup.token(ctx, acc)
        val salt = DriveBackup.downloadNamed(ctx, t, SALT_FILE) ?: throw Exception("No gallery backup found in Google Drive.")
        val k = key(pass, salt)
        val restored = Profiles.prefs(ctx).getStringSet("media_restored", emptySet())?.toMutableSet() ?: mutableSetOf()
        var added = 0; var failed = 0
        for ((name, id) in DriveBackup.listNamed(ctx, t, "m_")) {
            if (restored.contains(name)) continue
            try {
                val blob = DriveBackup.downloadById(ctx, t, id)
                val iv = blob.copyOfRange(0, 12)
                val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, iv))
                val payload = c.doFinal(blob.copyOfRange(12, blob.size))
                val hl = ((payload[0].toInt() and 0xFF) shl 24) or ((payload[1].toInt() and 0xFF) shl 16) or ((payload[2].toInt() and 0xFF) shl 8) or (payload[3].toInt() and 0xFF)
                val meta = JSONObject(String(payload, 4, hl, Charsets.UTF_8))
                val bytes = payload.copyOfRange(4 + hl, payload.size)
                insert(ctx, meta, bytes)
                restored += name; added++
                if (added % 10 == 0) Profiles.prefs(ctx).edit().putStringSet("media_restored", restored).apply()
                progress("Restored $added item(s)")
            } catch (e: Exception) { failed++ }
        }
        Profiles.prefs(ctx).edit().putStringSet("media_restored", restored).apply()
        return "Gallery restored: $added item(s) added, $failed failed. They are in Pictures/TS Agent and Movies/TS Agent."
    }

    private fun insert(ctx: Context, meta: JSONObject, bytes: ByteArray) {
        val video = meta.optBoolean("video")
        val coll = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, meta.optString("name"))
            put(MediaStore.MediaColumns.MIME_TYPE, meta.optString("mime"))
            put(MediaStore.MediaColumns.DATE_TAKEN, meta.optLong("taken"))
            put(MediaStore.MediaColumns.RELATIVE_PATH, (if (video) "Movies" else "Pictures") + "/TS Agent")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = ctx.contentResolver.insert(coll, values) ?: throw Exception("cannot insert")
        ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw Exception("cannot write")
        ctx.contentResolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
    }

    /** The salt is kept in the Drive folder, so a new phone can derive the same key from the passphrase. */
    private fun saltFor(ctx: Context, t: String): ByteArray {
        DriveBackup.downloadNamed(ctx, t, SALT_FILE)?.let { return it }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        DriveBackup.uploadNamed(ctx, t, SALT_FILE, salt)
        return salt
    }
}
