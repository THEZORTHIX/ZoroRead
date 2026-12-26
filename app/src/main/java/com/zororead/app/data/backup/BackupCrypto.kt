package com.zororead.app.data.backup

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts/decrypts ZoroRead cloud backups on-device using AES-256-GCM + PBKDF2-HMAC-SHA256.
 * Format: "ZENC1:<saltB64>:<ivB64>:<cipherB64>"
 * Neither Supabase nor anyone guessing an @handle can read a backup without the password.
 */
object BackupCrypto {
    private const val PREFIX = "ZENC1:"
    private const val ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun isEncrypted(payload: String): Boolean = payload.startsWith(PREFIX)

    fun encrypt(plainText: String, password: String): String {
        require(password.length >= 6) { "Backup password must be at least 6 characters" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(rng::nextBytes)
        val iv = ByteArray(IV_BYTES).also(rng::nextBytes)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$PREFIX$saltB64:$ivB64:$ctB64"
    }

    fun decrypt(encoded: String, password: String): Result<String> = runCatching {
        if (!isEncrypted(encoded)) {
            error("This backup was saved without a password (legacy). Re-sync from the original device to encrypt it.")
        }
        val parts = encoded.removePrefix(PREFIX).split(":")
        require(parts.size == 3) { "Corrupted encrypted backup" }
        val salt = Base64.decode(parts[0], Base64.NO_WRAP)
        val iv = Base64.decode(parts[1], Base64.NO_WRAP)
        val ct = Base64.decode(parts[2], Base64.NO_WRAP)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plain = runCatching { cipher.doFinal(ct) }
            .getOrElse { error("Wrong backup password") }
        String(plain, Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}
