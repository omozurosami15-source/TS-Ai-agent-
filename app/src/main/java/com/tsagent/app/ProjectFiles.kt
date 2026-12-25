package com.tsagent.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A project the AI wrote: a name and its files. Built from the AI reply, zipped, saved to Downloads or sent to Builder. */
object Project {
    class Parsed(val name: String, val files: List<Pair<String, String>>)

    private val thing = Regex("(?i)(website|web site|webpage|web page|landing page|html|php|javascript|css|project|script|portfolio|dashboard|source code|\\bapp\\b|application)|ওয়েবসাইট|সাইট|অ্যাপ|প্রজেক্ট|কোড|এইচটিএমএল")
    private val action = Regex("(?i)(build|make|create|write|generate|develop|design|code)|বানা|তৈরি|লেখ|লিখ|দাও|কর")

    /** True when the message asks for a website, an app, code or a project. The AI then gets more room and the build rules. */
    fun looksLikeBuild(msg: String) = thing.containsMatchIn(msg) && action.containsMatchIn(msg)

    /** Reads a reply that is only a JSON project: {"project":"name","files":[{"path":"..","content":".."}]}. Returns null otherwise. */
    fun parse(reply: String): Parsed? {
        var t = reply.trim()
        if (t.startsWith("```")) t = t.substringAfter('\n', "").removeSuffix("```").trim()
        if (!t.startsWith("{")) return null
        val end = t.lastIndexOf('}')
        if (end < 0) return null
        val j = try { JSONObject(t.substring(0, end + 1)) } catch (e: Exception) { return null }
        val arr = j.optJSONArray("files") ?: return null
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until minOf(arr.length(), 60)) {
            val f = arr.optJSONObject(i) ?: continue
            val path = f.optString("path").trim().trimStart('/')
            val content = f.optString("content")
            if (path.isBlank() || path.contains("..") || content.length > 400_000) continue
            out += path to content
        }
        if (out.isEmpty()) return null
        return Parsed(safeName(j.optString("project").ifBlank { j.optString("name") }), out)
    }

    fun safeName(s: String) = s.lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-').ifBlank { "project" }

    fun zip(files: List<Pair<String, String>>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            for ((path, content) in files) {
                z.putNextEntry(ZipEntry(path)); z.write(content.toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
        }
        return bos.toByteArray()
    }

    /** Writes the files into the app's project folder, which Builder uses for upload to cPanel. */
    fun writeToProjectDir(ctx: Context, p: Parsed) {
        val root = File(File(ctx.filesDir, "projects"), p.name).apply { mkdirs() }
        for ((path, content) in p.files) {
            val target = File(root, path)
            if (!target.canonicalPath.startsWith(root.canonicalPath)) continue
            target.parentFile?.mkdirs()
            target.writeText(content)
        }
    }

    fun extFor(lang: String): String = when (lang.lowercase()) {
        "html", "htm" -> "html"; "css" -> "css"; "js", "javascript", "node" -> "js"; "ts", "typescript" -> "ts"
        "php" -> "php"; "python", "py" -> "py"; "json" -> "json"; "kotlin", "kt" -> "kt"; "java" -> "java"
        "xml" -> "xml"; "sql" -> "sql"; "sh", "bash", "shell" -> "sh"; "md", "markdown" -> "md"; "c" -> "c"; "cpp", "c++" -> "cpp"
        else -> "txt"
    }

    fun mimeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "html" -> "text/html"; "css" -> "text/css"; "js" -> "text/javascript"; "json" -> "application/json"
        "zip" -> "application/zip"; "xml" -> "text/xml"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        else -> "text/plain"
    }
}

/** Saves a file into Downloads/TS Agent (Android 10 and up) so the user can open or send it. */
object FileOut {
    /** Each profile except the main one keeps its own sub-folder, e.g. Downloads/TS Agent/Work. */
    fun folderOf(ctx: Context): String {
        val id = Profiles.currentId(ctx)
        return if (id == "main") "" else "/" + Profiles.currentName(ctx).filter { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '_' }.trim().ifBlank { "profile" }.take(30)
    }

    fun save(ctx: Context, name: String, bytes: ByteArray): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val v = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, Project.mimeFor(name))
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TS Agent" + folderOf(ctx))
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return null
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return null
                uri
            } else {
                val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return null, folderOf(ctx).removePrefix("/")).apply { mkdirs() }
                val f = File(dir, name); f.writeBytes(bytes); Uri.fromFile(f)
            }
        } catch (e: Exception) { null }
    }

    fun share(ctx: Context, uri: Uri, name: String) {
        val i = Intent(Intent.ACTION_SEND).setType(Project.mimeFor(name)).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "Share " + name))
    }
}
