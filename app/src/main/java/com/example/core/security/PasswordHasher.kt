package com.example.core.security

import java.nio.CharBuffer
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local credential verifier and backup KDF using salted PBKDF2-HMAC-SHA256 (120,000 iterations)
 * and constant-time digest comparison. Never stores plaintext or reversible passwords.
 *
 * Android compatibility (API 24–37):
 * - Android's built-in `SecretKeyFactory("PBKDF2WithHmacSHA256")` was introduced in API 26.
 * - On API 24–25 (Android 7.0/7.1), this implementation seamlessly falls back to a standard
 *   RFC 2898 / RFC 8018 PBKDF2-HMAC-SHA256 derivation backed by `Mac("HmacSHA256")` (API 1+),
 *   producing bit-for-bit identical keys for full password and encrypted backup interoperability.
 */
object PasswordHasher {
    const val DEFAULT_ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val HMAC_SHA256 = "HmacSHA256"
    private const val HMAC_SHA256_BYTES = 32

    data class HashedPassword(
        val saltHex: String,
        val hashHex: String,
        val iterations: Int
    )

    fun hashPassword(password: CharArray, iterations: Int = DEFAULT_ITERATIONS): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(password, salt, iterations)
        return HashedPassword(
            saltHex = salt.toHex(),
            hashHex = derived.toHex(),
            iterations = iterations
        )
    }

    fun verifyPassword(
        password: CharArray,
        saltHex: String,
        expectedHashHex: String,
        iterations: Int
    ): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank() || iterations < 10_000) return false
        val salt = hexToBytes(saltHex) ?: return false
        val expected = hexToBytes(expectedHashHex) ?: return false
        val actual = deriveKey(password, salt, iterations)
        return MessageDigest.isEqual(actual, expected)
    }

    fun sha256Hex(payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(payload.toByteArray(Charsets.UTF_8)).toHex()
    }

    fun deriveAesKeyBytes(passphrase: CharArray, salt: ByteArray, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        return deriveKey(passphrase, salt, iterations)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            try {
                SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
            } catch (_: NoSuchAlgorithmException) {
                // Android API 24–25 fallback: RFC 2898 PBKDF2-HMAC-SHA256 via standard HmacSHA256
                deriveKeyWithHmacSha256(password, salt, iterations, KEY_LENGTH_BITS)
            }
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * Pure RFC 2898 / RFC 8018 PBKDF2-HMAC-SHA256 using `javax.crypto.Mac("HmacSHA256")` (API 1+).
     * Produces output bit-for-bit identical to `SecretKeyFactory("PBKDF2WithHmacSHA256")`.
     */
    internal fun deriveKeyWithHmacSha256(
        password: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyLengthBits: Int = KEY_LENGTH_BITS
    ): ByteArray {
        require(iterations > 0) { "PBKDF2 iterations must be positive" }
        require(keyLengthBits > 0 && keyLengthBits % 8 == 0) { "Key length must be a positive multiple of 8 bits" }

        val dkLen = keyLengthBits / 8
        val blockCount = (dkLen + HMAC_SHA256_BYTES - 1) / HMAC_SHA256_BYTES
        val output = ByteArray(dkLen)

        val charBuf = CharBuffer.wrap(password)
        val byteBuf = Charsets.UTF_8.encode(charBuf)
        val passwordBytes = ByteArray(byteBuf.remaining())
        byteBuf.get(passwordBytes)
        if (byteBuf.hasArray()) {
            byteBuf.array().fill(0)
        }

        val saltPlusIndex = ByteArray(salt.size + 4)
        System.arraycopy(salt, 0, saltPlusIndex, 0, salt.size)

        try {
            val mac = Mac.getInstance(HMAC_SHA256)
            // SecretKeySpec rejects 0-length key arrays on some JCE providers; RFC 2104 pads empty keys with zero bytes
            val macKeyBytes = if (passwordBytes.isEmpty()) ByteArray(1) else passwordBytes
            mac.init(SecretKeySpec(macKeyBytes, HMAC_SHA256))

            val tBlock = ByteArray(HMAC_SHA256_BYTES)
            var outOffset = 0
            for (blockIndex in 1..blockCount) {
                saltPlusIndex[salt.size] = (blockIndex ushr 24).toByte()
                saltPlusIndex[salt.size + 1] = (blockIndex ushr 16).toByte()
                saltPlusIndex[salt.size + 2] = (blockIndex ushr 8).toByte()
                saltPlusIndex[salt.size + 3] = blockIndex.toByte()

                var u = mac.doFinal(saltPlusIndex)
                System.arraycopy(u, 0, tBlock, 0, HMAC_SHA256_BYTES)
                for (iter in 2..iterations) {
                    u = mac.doFinal(u)
                    for (j in 0 until HMAC_SHA256_BYTES) {
                        tBlock[j] = (tBlock[j].toInt() xor u[j].toInt()).toByte()
                    }
                }
                val toCopy = minOf(HMAC_SHA256_BYTES, dkLen - outOffset)
                System.arraycopy(tBlock, 0, output, outOffset, toCopy)
                outOffset += toCopy
            }
            tBlock.fill(0)
            return output
        } finally {
            passwordBytes.fill(0)
            saltPlusIndex.fill(0)
        }
    }

    fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return try {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
