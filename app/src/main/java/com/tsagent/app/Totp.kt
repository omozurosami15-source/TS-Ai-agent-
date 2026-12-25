package com.tsagent.app

import java.net.URLDecoder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Time-based one-time codes (RFC 6238, as used by Google Authenticator): 6 digits, every 30 seconds, HMAC-SHA1. */
object Totp {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun base32Decode(input: String): ByteArray {
        val clean = input.uppercase().replace(" ", "").replace("-", "").trimEnd('=')
        var buffer = 0; var bits = 0
        val out = java.io.ByteArrayOutputStream()
        for (c in clean) {
            val v = ALPHABET.indexOf(c)
            if (v < 0) throw IllegalArgumentException("bad secret")
            buffer = (buffer shl 5) or v; bits += 5
            if (bits >= 8) { out.write((buffer shr (bits - 8)) and 0xFF); bits -= 8 }
        }
        return out.toByteArray()
    }

    fun code(secret: ByteArray, timeMs: Long = System.currentTimeMillis(), digits: Int = 6, period: Long = 30): String {
        val counter = (timeMs / 1000) / period
        val msg = ByteArray(8) { i -> (counter shr (8 * (7 - i)) and 0xFF).toByte() }
        val mac = Mac.getInstance("HmacSHA1").apply { init(SecretKeySpec(secret, "HmacSHA1")) }.doFinal(msg)
        val off = mac[mac.size - 1].toInt() and 0x0F
        val bin = ((mac[off].toInt() and 0x7F) shl 24) or ((mac[off + 1].toInt() and 0xFF) shl 16) or
            ((mac[off + 2].toInt() and 0xFF) shl 8) or (mac[off + 3].toInt() and 0xFF)
        var mod = 1; repeat(digits) { mod *= 10 }
        return (bin % mod).toString().padStart(digits, '0')
    }

    fun secondsLeft(timeMs: Long = System.currentTimeMillis(), period: Long = 30): Int = (period - (timeMs / 1000) % period).toInt()

    /** Reads an otpauth://totp/Issuer:account?secret=...&issuer=... link (from a QR code or pasted). */
    class Account(val issuer: String, val name: String, val secret: String)

    fun parseUri(uri: String): Account? {
        if (!uri.startsWith("otpauth://totp/")) return null
        val rest = uri.removePrefix("otpauth://totp/")
        val label = URLDecoder.decode(rest.substringBefore("?"), "UTF-8")
        val query = rest.substringAfter("?", "")
        val params = query.split("&").mapNotNull { p -> p.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to URLDecoder.decode(it[1], "UTF-8") } }.toMap()
        val secret = params["secret"] ?: return null
        val issuer = params["issuer"] ?: label.substringBefore(":", "")
        val name = label.substringAfter(":", label)
        return Account(issuer.trim(), name.trim(), secret.trim())
    }
}
