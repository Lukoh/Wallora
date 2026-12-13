package com.goforer.wallora.core.common

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPassword(
        val hashBase64: String,
        val saltBase64: String,
    )

    fun hashPassword(rawPassword: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hashBytes = deriveKey(rawPassword.toCharArray(), salt)
        val encoder = Base64.getEncoder()
        return HashedPassword(
            hashBase64 = encoder.encodeToString(hashBytes),
            saltBase64 = encoder.encodeToString(salt),
        )
    }

    fun verifyPassword(
        rawPassword: String,
        expectedHashBase64: String,
        saltBase64: String,
    ): Boolean {
        val decoder = Base64.getDecoder()
        val salt = runCatching { decoder.decode(saltBase64) }.getOrNull() ?: return false
        val expectedHash = runCatching { decoder.decode(expectedHashBase64) }.getOrNull() ?: return false
        val actualHash = deriveKey(rawPassword.toCharArray(), salt)
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun deriveKey(passwordChars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            passwordChars.fill(0.toChar())
        }
    }
}
