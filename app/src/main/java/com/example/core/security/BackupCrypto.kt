package com.example.core.security

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Authenticated AES-256-GCM encryption for portable `.mihrab-backup` files.
 * Uses user-provided recovery passphrase via PBKDF2-HMAC-SHA256 (120,000 iterations),
 * random 16-byte salt, random 12-byte GCM nonce, and authenticated associated header.
 */
object BackupCrypto {
    private const val FORMAT_MAGIC = "MIHRAB_BACKUP_V1"
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val KDF_ITERATIONS = PasswordHasher.DEFAULT_ITERATIONS

    data class EncryptedEnvelope(
        val format: String,
        val kdfIterations: Int,
        val saltBase64: String,
        val ivBase64: String,
        val ciphertextBase64: String,
        val payloadSha256: String
    )

    fun encrypt(plaintextUtf8: String, passphrase: CharArray): EncryptedEnvelope {
        require(passphrase.size >= 6) { "Backup passphrase must be at least 6 characters" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        val keyBytes = PasswordHasher.deriveAesKeyBytes(passphrase, salt, KDF_ITERATIONS)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(FORMAT_MAGIC.toByteArray(Charsets.UTF_8))
        val plainBytes = plaintextUtf8.toByteArray(Charsets.UTF_8)
        val ciphertext = cipher.doFinal(plainBytes)
        keyBytes.fill(0)
        return EncryptedEnvelope(
            format = FORMAT_MAGIC,
            kdfIterations = KDF_ITERATIONS,
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
            payloadSha256 = PasswordHasher.sha256Hex(plaintextUtf8)
        )
    }

    fun decrypt(envelope: EncryptedEnvelope, passphrase: CharArray): String {
        if (envelope.format != FORMAT_MAGIC) {
            throw IllegalArgumentException("Unsupported backup format: ${envelope.format}")
        }
        val salt = Base64.decode(envelope.saltBase64, Base64.NO_WRAP)
        val iv = Base64.decode(envelope.ivBase64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.ciphertextBase64, Base64.NO_WRAP)
        val keyBytes = PasswordHasher.deriveAesKeyBytes(passphrase, salt, envelope.kdfIterations)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(FORMAT_MAGIC.toByteArray(Charsets.UTF_8))
            val plainBytes = cipher.doFinal(ciphertext)
            val plaintext = String(plainBytes, Charsets.UTF_8)
            val actualHash = PasswordHasher.sha256Hex(plaintext)
            if (actualHash != envelope.payloadSha256) {
                throw SecurityException("Backup payload checksum mismatch")
            }
            plaintext
        } catch (e: AEADBadTagException) {
            throw SecurityException("Wrong passphrase or corrupted/tampered backup file", e)
        } finally {
            keyBytes.fill(0)
        }
    }
}
