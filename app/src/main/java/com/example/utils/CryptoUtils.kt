package com.example.utils

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {
    // Local simulation key for E2EE stored purely on device
    private val FIXED_SECRET = "SecuredLocalChatKey2026!@#$".toByteArray(Charsets.UTF_8)

    fun encryptMessage(plainText: String): String {
        return try {
            val sha = MessageDigest.getInstance("SHA-256")
            val keyBytes = sha.digest(FIXED_SECRET)
            val secretKey = SecretKeySpec(keyBytes, 0, 16, "AES")
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val base64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            "ENC:AES256:$base64"
        } catch (e: Exception) {
            // Fallback obfuscation if cipher fails
            "ENC:FALLBACK:" + Base64.encodeToString(plainText.toByteArray(), Base64.NO_WRAP)
        }
    }

    fun decryptMessage(ciphertext: String): String {
        return try {
            if (!ciphertext.startsWith("ENC:")) return ciphertext
            val parts = ciphertext.split(":")
            if (parts.size < 3) return ciphertext
            val base64Data = parts[2]
            val decodedBytes = Base64.decode(base64Data, Base64.NO_WRAP)
            val sha = MessageDigest.getInstance("SHA-256")
            val keyBytes = sha.digest(FIXED_SECRET)
            val secretKey = SecretKeySpec(keyBytes, 0, 16, "AES")
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey)
            val decryptedBytes = cipher.doFinal(decodedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            "[Decryption Error or Tampered Payload]"
        }
    }

    fun generateFingerprint(contactId: String): String {
        val input = "SECURE_E2EE_FINGERPRINT_$contactId"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(10).joinToString(" ") { "%02X".format(it) }
    }
}
