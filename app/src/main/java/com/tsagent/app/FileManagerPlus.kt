package com.tsagent.app

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Blueprint 2.9 file manager, on the phone: metadata, classification, organising, multi-file ZIP, delete. Works in Downloads/TS Agent only. */
object FileManagerPlus {
    fun root(ctx: Context): File = File(ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), "TS Agent").apply { mkdirs() }

    fun files(ctx: Context): List<File> = root(ctx).walkTopDown().filter { it.isFile }.toList()

    /** Name, size, date and type of each file. */
    fun metadata(ctx: Context): List<String> {
        val fmt = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US)
        return files(ctx).sortedByDescending { it.lastModified() }.take(60).map {
            it.relativeTo(root(ctx)).path + "  ·  " + kb(it.length()) + "  ·  " + fmt.format(Date(it.lastModified())) + "  ·  " + category(it)
        }
    }

    fun category(f: File): String = when (f.extension.lowercase()) {
        "jpg", "jpeg", "png", "webp", "gif" -> "ছবি"
        "mp4", "mov", "mkv", "webm" -> "ভিডিও"
        "mp3", "wav", "m4a", "ogg" -> "অডিও"
        "pdf" -> "PDF"
        "doc", "docx", "txt", "md" -> "লেখা"
        "xls", "xlsx", "csv" -> "টেবিল"
        "zip", "rar", "7z" -> "আর্কাইভ"
        "kt", "java", "php", "js", "html", "css", "py", "sql", "json", "xml" -> "কোড"
        else -> "অন্যান্য"
    }

    /** How many files are in each category. */
    fun classify(ctx: Context): Map<String, Int> = files(ctx).groupingBy { category(it) }.eachCount()

    /** Moves every top-level file into a folder named after its category. Returns how many moved. */
    fun organise(ctx: Context): Int {
        var moved = 0
        for (f in root(ctx).listFiles()?.filter { it.isFile }.orEmpty()) {
            val dir = File(root(ctx), category(f)).apply { mkdirs() }
            val dst = File(dir, f.name)
            if (!dst.exists() && f.renameTo(dst)) moved++
        }
        return moved
    }

    /** One ZIP with the given files (paths relative to the TS Agent folder). Returns the zip file name. */
    fun zipSelected(ctx: Context, rel: List<String>): String {
        val name = "bundle-${System.currentTimeMillis() / 1000}.zip"
        val out = File(root(ctx), name)
        ZipOutputStream(out.outputStream()).use { z ->
            for (r in rel) {
                val f = File(root(ctx), r)
                if (f.isFile && f.canonicalPath.startsWith(root(ctx).canonicalPath)) {
                    z.putNextEntry(ZipEntry(r)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
                }
            }
        }
        return name
    }

    /** Deletes one file inside the TS Agent folder. The caller must ask the owner first. */
    fun delete(ctx: Context, rel: String): Boolean {
        val f = File(root(ctx), rel)
        return f.isFile && f.canonicalPath.startsWith(root(ctx).canonicalPath) && f.delete()
    }

    private fun kb(n: Long): String = if (n < 1024) "$n B" else if (n < 1048576) "%.1f KB".format(n / 1024.0) else "%.1f MB".format(n / 1048576.0)
}
