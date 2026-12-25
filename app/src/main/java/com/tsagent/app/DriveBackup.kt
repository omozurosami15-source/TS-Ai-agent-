package com.tsagent.app

import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Google Drive backup. The file lives in the app's own hidden Drive folder (drive.appdata), so the app
 * can only see its own backup, not the rest of the user's Drive. The backup is the same encrypted file as Backup.export.
 */
object DriveBackup {
    private const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val FILE = "ts-agent-backup.tsbk"

    fun signInOptions(): GoogleSignInOptions {
        val b = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail().requestScopes(Scope(SCOPE))
        if (Config.GOOGLE_WEB_CLIENT_ID.isNotBlank()) b.requestIdToken(Config.GOOGLE_WEB_CLIENT_ID)
        return b.build()
    }

    fun signedIn(ctx: Context): GoogleSignInAccount? = GoogleSignIn.getLastSignedInAccount(ctx)?.takeIf { it.account != null }

    /** Blocking: call from a background thread. */
    fun token(ctx: Context, acc: GoogleSignInAccount): String =
        GoogleAuthUtil.getToken(ctx, acc.account!!, "oauth2:$SCOPE")

    fun call(method: String, url: String, token: String, body: ByteArray? = null, contentType: String? = null, override: String? = null): Pair<Int, ByteArray> {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = if (override != null) "POST" else method
            connectTimeout = 30000; readTimeout = 120000
            setRequestProperty("Authorization", "Bearer $token")
            if (override != null) setRequestProperty("X-HTTP-Method-Override", override)
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            if (body != null) { doOutput = true; outputStream.use { it.write(body) } }
        }
        val code = c.responseCode
        val bytes = (if (code < 400) c.inputStream else c.errorStream)?.use { it.readBytes() } ?: ByteArray(0)
        return code to bytes
    }

    /** Uploads (or replaces) the backup. Returns a message. */
    fun upload(ctx: Context, acc: GoogleSignInAccount, data: ByteArray): String {
        val t = token(ctx, acc)
        val existing = findId(t)
        if (existing != null) {
            val (code, body) = call("PATCH", "https://www.googleapis.com/upload/drive/v3/files/$existing?uploadType=media", t,
                data, "application/octet-stream", override = "PATCH")
            if (code !in 200..299) throw Exception("Drive update failed ($code): " + String(body).take(160))
        } else {
            val boundary = "tsagent" + System.currentTimeMillis()
            val meta = JSONObject().put("name", FILE).put("parents", JSONArray().put("appDataFolder")).toString()
            val body = java.io.ByteArrayOutputStream().apply {
                write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
                write(data); write("\r\n--$boundary--".toByteArray())
            }.toByteArray()
            val (code, resp) = call("POST", "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart", t,
                body, "multipart/related; boundary=$boundary")
            if (code !in 200..299) throw Exception("Drive upload failed ($code): " + String(resp).take(160))
        }
        return "Backed up to Google Drive (private app folder)."
    }

    /** Downloads the backup bytes, or throws if there is none. */
    fun download(ctx: Context, acc: GoogleSignInAccount): ByteArray {
        val t = token(ctx, acc)
        val id = findId(t) ?: throw Exception("No backup found in Google Drive yet.")
        val (code, body) = call("GET", "https://www.googleapis.com/drive/v3/files/$id?alt=media", t)
        if (code !in 200..299) throw Exception("Drive download failed ($code).")
        return body
    }

    private fun findId(token: String): String? {
        val q = URLEncoder.encode("name='$FILE' and trashed=false", "UTF-8")
        val (code, body) = call("GET", "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&fields=files(id)", token)
        if (code !in 200..299) throw Exception("Drive lookup failed ($code).")
        val files = JSONObject(String(body)).optJSONArray("files") ?: return null
        return if (files.length() > 0) files.getJSONObject(0).getString("id") else null
    }

    /** Uploads a named file into the private folder (replacing one with the same name). */
    fun uploadNamed(ctx: Context, t: String, name: String, data: ByteArray) {
        val existing = findByName(t, name)
        if (existing != null) {
            val (code, body) = call("PATCH", "https://www.googleapis.com/upload/drive/v3/files/$existing?uploadType=media", t, data, "application/octet-stream", override = "PATCH")
            if (code !in 200..299) throw Exception("Drive update failed ($code): " + String(body).take(120))
            return
        }
        val boundary = "tsm" + System.nanoTime()
        val meta = JSONObject().put("name", name).put("parents", JSONArray().put("appDataFolder")).toString()
        val body = java.io.ByteArrayOutputStream().apply {
            write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
            write(data); write("\r\n--$boundary--".toByteArray())
        }.toByteArray()
        val (code, resp) = call("POST", "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart", t, body, "multipart/related; boundary=$boundary")
        if (code !in 200..299) throw Exception("Drive upload failed ($code): " + String(resp).take(120))
    }

    fun downloadNamed(ctx: Context, t: String, name: String): ByteArray? {
        val id = findByName(t, name) ?: return null
        return downloadById(ctx, t, id)
    }

    fun downloadById(ctx: Context, t: String, id: String): ByteArray {
        val (code, body) = call("GET", "https://www.googleapis.com/drive/v3/files/$id?alt=media", t)
        if (code !in 200..299) throw Exception("Drive download failed ($code).")
        return body
    }

    /** All file names that start with the prefix, with their ids (paged). */
    fun listNamed(ctx: Context, t: String, prefix: String): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        var page: String? = null
        do {
            val q = URLEncoder.encode("name contains '$prefix' and trashed=false", "UTF-8")
            val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&pageSize=1000&fields=nextPageToken,files(id,name)&q=$q" + (page?.let { "&pageToken=" + URLEncoder.encode(it, "UTF-8") } ?: "")
            val (code, body) = call("GET", url, t)
            if (code !in 200..299) throw Exception("Drive list failed ($code).")
            val j = JSONObject(String(body))
            val files = j.optJSONArray("files")
            if (files != null) for (i in 0 until files.length()) out += files.getJSONObject(i).getString("name") to files.getJSONObject(i).getString("id")
            page = j.optString("nextPageToken").ifBlank { null }
        } while (page != null)
        return out
    }

    private fun findByName(t: String, name: String): String? {
        val q = URLEncoder.encode("name='$name' and trashed=false", "UTF-8")
        val (code, body) = call("GET", "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&fields=files(id)", t)
        if (code !in 200..299) throw Exception("Drive lookup failed ($code).")
        val files = JSONObject(String(body)).optJSONArray("files") ?: return null
        return if (files.length() > 0) files.getJSONObject(0).getString("id") else null
    }
}
