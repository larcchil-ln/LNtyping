package com.example.data

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.*
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Per-note app lock. Only a salted hash is stored; the note itself is not encrypted. */
object NoteLock {
    private fun prefs(c: Context) = c.getSharedPreferences("note_locks", Context.MODE_PRIVATE)
    private var version by mutableIntStateOf(0)
    private var unlocked by mutableStateOf(setOf<Long>())
    private var fails = 0
    private var blockedUntil = 0L

    fun isLocked(c: Context, id: Long): Boolean { version; return prefs(c).contains(id.toString()) }
    fun needsUnlock(c: Context, id: Long) = isLocked(c, id) && id !in unlocked
    fun unlock(id: Long) { unlocked = unlocked + id }
    fun relockAll() { unlocked = emptySet() }

    private fun hash(secret: String, salt: ByteArray): String = Base64.encodeToString(
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec(secret.toCharArray(), salt, 30_000, 256)).encoded,
        Base64.NO_WRAP,
    )

    fun set(c: Context, id: Long, secret: String, pin: Boolean) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saved = "${if (pin) "pin" else "pw"}:${Base64.encodeToString(salt, Base64.NO_WRAP)}:${hash(secret, salt)}"
        prefs(c).edit().putString(id.toString(), saved).apply()
        unlocked = unlocked - id
        version++
    }

    fun usesPin(c: Context, id: Long) = prefs(c).getString(id.toString(), "")!!.startsWith("pin:")

    fun waitSeconds() = ((blockedUntil - android.os.SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0)

    fun verify(c: Context, id: Long, secret: String): Boolean {
        if (waitSeconds() > 0) return false
        val parts = prefs(c).getString(id.toString(), null)?.split(":") ?: return true
        val ok = hash(secret, Base64.decode(parts[1], Base64.NO_WRAP)) == parts[2]
        if (ok) fails = 0 else if (++fails >= 5) { fails = 0; blockedUntil = android.os.SystemClock.elapsedRealtime() + 30_000 }
        return ok
    }

    fun remove(c: Context, id: Long) { prefs(c).edit().remove(id.toString()).apply(); version++ }
}
