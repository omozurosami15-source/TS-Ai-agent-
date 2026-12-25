package com.tsagent.app

import android.content.Context
import android.net.Uri
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** File tools that work on the phone alone: extract a ZIP, and find duplicate files (same content). */
object FileTools {
    /** Extracts a ZIP into Downloads/TS Agent/extracted-<time>/ (one level, no path escapes). Returns the file count. */
    fun extractZip(ctx: Context, uri: Uri): Int {
        val base = java.io.File(ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), "TS Agent/extracted-${System.currentTimeMillis() / 1000}")
        base.mkdirs()
        var count = 0
        ctx.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw).use { zin ->
                var e = zin.nextEntry
                while (e != null) {
                    val clean = e.name.replace('\\', '/')
                    if (!e.isDirectory && clean.isNotEmpty() && !clean.contains("..") && !clean.startsWith("/")) {
                        val out = java.io.File(base, clean)
                        out.parentFile?.mkdirs()
                        out.outputStream().use { zin.copyTo(it) }
                        count++
                    }
                    e = zin.nextEntry
                }
            }
        }
        return count
    }

    /** Groups of files with the same content (size first, then SHA-256). Each group has 2 or more names. */
    fun duplicates(ctx: Context, uris: List<Uri>): List<List<String>> {
        val bySize = mutableMapOf<Long, MutableList<Uri>>()
        for (u in uris) {
            val size = ctx.contentResolver.openFileDescriptor(u, "r")?.use { it.statSize } ?: -1L
            if (size >= 0) bySize.getOrPut(size) { mutableListOf() }.add(u)
        }
        val groups = mutableListOf<List<String>>()
        for ((_, list) in bySize) if (list.size > 1) {
            val byHash = mutableMapOf<String, MutableList<String>>()
            for (u in list) {
                val md = MessageDigest.getInstance("SHA-256")
                ctx.contentResolver.openInputStream(u)?.use { ins ->
                    val buf = ByteArray(64 * 1024); var n = ins.read(buf)
                    while (n > 0) { md.update(buf, 0, n); n = ins.read(buf) }
                }
                val h = md.digest().joinToString("") { "%02x".format(it) }
                byHash.getOrPut(h) { mutableListOf() }.add(u.lastPathSegment ?: u.toString())
            }
            for ((_, names) in byHash) if (names.size > 1) groups.add(names)
        }
        return groups
    }
}
