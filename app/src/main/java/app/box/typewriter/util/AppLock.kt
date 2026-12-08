package app.box.typewriter.util

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom

/** A simple 4-digit PIN lock for the app. The PIN is stored only as a salted SHA-256 hash. */
object AppLock {
    /** True until the PIN has been entered in this session (only matters when a PIN is set). */
    var locked by mutableStateOf(true)

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    fun create(pin: String): String {
        val salt = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        return "$salt:${sha256(salt + pin)}"
    }

    fun verify(pin: String, stored: String): Boolean {
        val i = stored.indexOf(':')
        if (i <= 0) return false
        val salt = stored.substring(0, i)
        return sha256(salt + pin) == stored.substring(i + 1)
    }
}
