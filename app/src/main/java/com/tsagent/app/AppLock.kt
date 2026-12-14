package com.tsagent.app

import android.content.Context

/** Which apps are locked, and short-term unlocks. The PIN itself is checked with Lock (salted PBKDF2). */
object AppLock {
    private fun p(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    private val unlockedUntil = HashMap<String, Long>()

    fun locked(ctx: Context): MutableSet<String> = (p(ctx).getStringSet("applock_pkgs", emptySet()) ?: emptySet()).toMutableSet()

    fun setLocked(ctx: Context, pkg: String, on: Boolean) {
        val s = locked(ctx)
        if (on) s.add(pkg) else s.remove(pkg)
        p(ctx).edit().putStringSet("applock_pkgs", s).apply()
    }

    fun isLocked(ctx: Context, pkg: String) = pkg in locked(ctx)

    /** After a correct PIN, the app stays open for 60 seconds (not asked again on every screen). */
    /** Optional voice step, asked AFTER the PIN is right. The spoken phrase is stored only as a salted hash. */
    fun voiceEnabled(ctx: Context): Boolean = p(ctx).getBoolean("applock_voice_on", false) && p(ctx).contains("applock_voice_hash")

    fun setVoicePhrase(ctx: Context, phrase: String): String {
        val norm = normalize(phrase)
        if (norm.length < 4) return "Use at least 4 letters or words."
        val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val hash = hashOf(norm, salt)
        p(ctx).edit().putString("applock_voice_salt", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
            .putString("applock_voice_hash", android.util.Base64.encodeToString(hash, android.util.Base64.NO_WRAP))
            .putBoolean("applock_voice_on", true).apply()
        return "Voice step saved."
    }

    fun setVoiceOn(ctx: Context, on: Boolean) { p(ctx).edit().putBoolean("applock_voice_on", on).apply() }

    fun checkVoice(ctx: Context, spoken: String): Boolean {
        val salt = android.util.Base64.decode(p(ctx).getString("applock_voice_salt", "") ?: return false, android.util.Base64.NO_WRAP)
        val stored = android.util.Base64.decode(p(ctx).getString("applock_voice_hash", "") ?: return false, android.util.Base64.NO_WRAP)
        return java.security.MessageDigest.isEqual(hashOf(normalize(spoken), salt), stored)
    }

    fun normalize(s: String): String = s.lowercase().replace(Regex("[^\\p{L}\\p{N} ]"), " ").trim().replace(Regex("\\s+"), " ")

    private fun hashOf(s: String, salt: ByteArray): ByteArray =
        javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(javax.crypto.spec.PBEKeySpec(s.toCharArray(), salt, 120000, 256)).encoded

    fun markUnlocked(pkg: String) { synchronized(unlockedUntil) { unlockedUntil[pkg] = System.currentTimeMillis() + 60_000L } }

    fun recentlyUnlocked(pkg: String): Boolean = synchronized(unlockedUntil) { (unlockedUntil[pkg] ?: 0L) > System.currentTimeMillis() }
}
