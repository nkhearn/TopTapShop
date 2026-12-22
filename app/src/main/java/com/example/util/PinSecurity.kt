package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

object PinSecurity {
    const val DEFAULT_PIN = "1234"
    private const val ITERATIONS = 1000

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var current = "$salt:$pin".toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) {
            current = digest.digest(current)
        }
        return Base64.encodeToString(current, Base64.NO_WRAP)
    }

    fun verifyPin(enteredPin: String, expectedHash: String, salt: String): Boolean {
        val computed = hashPin(enteredPin, salt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
