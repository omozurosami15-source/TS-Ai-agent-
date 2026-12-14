package com.tsagent.app

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Private owner mode, all on the phone. No account, no password in the code.
 * The first time you enter a passphrase it is set (stored only as a salted hash). After that it must match.
 * Until you unlock, the personal memory, companion persona and personal reminders stay off,
 * so someone borrowing your phone cannot see them. Unlock lasts 7 days unless you log out.
 */
object OwnerAuth {
    private const val ITER = 120_000
    private const val WEEK = 7L * 24 * 3600 * 1000
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    private fun hash(pass: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pass.toCharArray(), salt, ITER, 256)).encoded

    private fun enc(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun dec(s: String) = Base64.decode(s, Base64.NO_WRAP)

    /** True when the owner passphrase is built into the app. Then nobody can create or change it on a phone. */
    fun builtIn(): Boolean = Config.OWNER_HASH.isNotBlank() && Config.OWNER_SALT.isNotBlank()

    fun isSet(ctx: Context) = builtIn() || prefs(ctx).contains("owner_hash")

    private fun matches(ctx: Context, pass: String): Boolean =
        if (builtIn()) MessageDigest.isEqual(hash(pass, dec(Config.OWNER_SALT)), dec(Config.OWNER_HASH))
        else MessageDigest.isEqual(hash(pass, dec(prefs(ctx).getString("owner_salt", "") ?: "")), dec(prefs(ctx).getString("owner_hash", "") ?: ""))

    /** Locked by default. Unlocked only when a passphrase is set AND the owner logged in within the last 7 days. */
    fun unlocked(ctx: Context): Boolean = isSet(ctx) && System.currentTimeMillis() < prefs(ctx).getLong("owner_until", 0L)

    fun logout(ctx: Context) { prefs(ctx).edit().putLong("owner_until", 0L).apply() }

    /** How long one owner login lasts: 1, 7 or 30 days (set in Security). */
    fun ownerMillis(ctx: Context): Long = prefs(ctx).getInt("owner_days", 7).coerceIn(1, 30) * 24L * 3600 * 1000

    /** Changes the passphrase. The current one must match. Returns a message to show. */
    fun change(ctx: Context, old: String, new: String): String {
        if (builtIn()) return "The owner passphrase is fixed in this app. It cannot be changed on a phone."
        if (!isSet(ctx)) return "No passphrase is set yet."
        if (new.length < 8) return "The new passphrase needs at least 8 characters."
        val p = prefs(ctx)
        val ok = MessageDigest.isEqual(hash(old, dec(p.getString("owner_salt", "") ?: "")), dec(p.getString("owner_hash", "") ?: ""))
        if (!ok) return "The current passphrase is wrong."
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        p.edit().putString("owner_salt", enc(salt)).putString("owner_hash", enc(hash(new, salt))).apply()
        return "Passphrase changed."
    }

    /** First call sets the passphrase, later calls verify it. Returns a message to show. */
    fun login(ctx: Context, pass: String): String {
        val p = prefs(ctx)
        val now = System.currentTimeMillis()
        if (!isSet(ctx) && builtIn()) return "Owner passphrase is not set in this app."
        if (!isSet(ctx)) {
            // Only a phone that redeemed the owner code may create the owner passphrase (no built-in passphrase).
            if (Entitlements.plan(ctx) != "owner") return "Owner code first: redeem it in the plan screen, then set the passphrase"
            if (pass.length < 8) return "Choose a passphrase of at least 8 characters"
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            p.edit().putString("owner_salt", enc(salt)).putString("owner_hash", enc(hash(pass, salt)))
                .putLong("owner_until", now + ownerMillis(ctx)).putInt("owner_fail", 0).apply()
            return "Owner passphrase set. Owner mode is unlocked."
        }
        val wait = p.getLong("owner_lock", 0L) - now
        if (wait > 0) return "Too many wrong tries. Wait ${wait / 1000} seconds."
        val ok = matches(ctx, pass)
        if (ok) {
            p.edit().putLong("owner_until", now + ownerMillis(ctx)).putInt("owner_fail", 0).apply()
            return "Owner mode unlocked"
        }
        val fails = p.getInt("owner_fail", 0) + 1
        p.edit().putInt("owner_fail", if (fails >= 5) 0 else fails).putLong("owner_lock", if (fails >= 5) now + 60_000 else 0L).apply()
        return "Wrong passphrase"
    }
}
