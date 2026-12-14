package com.tsagent.app

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import android.util.Base64

/** PIN lock for sensitive pages (Business manager, Auto reply). PIN is stored as a salted PBKDF2 hash. */
object Lock {
    private fun p(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    fun enabled(ctx: Context) = p(ctx).getBoolean("pin_on", false) && p(ctx).contains("pin_hash")

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pin.toCharArray(), salt, 120000, 256)).encoded

    fun set(ctx: Context, pin: String): String {
        if (pin.length < 4 || !pin.all { it.isDigit() }) return "PIN must be at least 4 digits."
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        p(ctx).edit().putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash", Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP)).putBoolean("pin_on", true).apply()
        return "PIN set."
    }

    fun check(ctx: Context, pin: String): Boolean {
        val salt = Base64.decode(p(ctx).getString("pin_salt", "") ?: return false, Base64.NO_WRAP)
        val stored = Base64.decode(p(ctx).getString("pin_hash", "") ?: return false, Base64.NO_WRAP)
        return MessageDigest.isEqual(hash(pin, salt), stored)
    }

    fun off(ctx: Context) { p(ctx).edit().putBoolean("pin_on", false).remove("pin_hash").remove("pin_salt").apply() }

    /** True for a short time after a correct PIN, so the page does not ask again on every tap. */
    fun recentlyOpen(ctx: Context) = System.currentTimeMillis() < p(ctx).getLong("pin_ok_until", 0L)
    fun markOpen(ctx: Context) { p(ctx).edit().putLong("pin_ok_until", System.currentTimeMillis() + 5 * 60_000L).apply() }
}
