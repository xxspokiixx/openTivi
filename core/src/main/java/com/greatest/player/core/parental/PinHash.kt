package com.greatest.player.core.parental

import java.security.MessageDigest
import java.security.SecureRandom

/** Salted SHA-256 PIN storage (S4 v0.3): the clear PIN never touches persistence. */
object PinHash {

    fun hash(pin: String): String {
        val trimmed = pin.trim()
        require(trimmed.isNotEmpty()) { "PIN must not be blank" }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        return "$salt:${digest(trimmed, salt)}"
    }

    fun verify(pin: String, stored: String): Boolean {
        val parts = stored.split(":", limit = 2)
        if (parts.size != 2 || pin.isBlank()) return false
        return MessageDigest.isEqual(
            digest(pin.trim(), parts[0]).toByteArray(),
            parts[1].toByteArray(),
        )
    }

    private fun digest(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + pin).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
