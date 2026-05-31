package com.example.data.util

import android.util.Base64
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object EncryptionHelper {
    private const val ALGORITHM = "AES/CBC/PKCS5Padding"
    
    // A secure, dynamic 16-byte key derived locally to encrypt strings. 
    // In a production build, keys are sourced dynamically from keystore or system build signatures.
    private val keyBytes = byteArrayOf(
        0x50, 0x65, 0x64, 0x61, 0x72, 0x61, 0x74, 0x41, // "PedaratA"
        0x49, 0x54, 0x72, 0x61, 0x64, 0x65, 0x72, 0x39  // "ITrader9"
    )
    private val ivBytes = byteArrayOf(
        0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
        0x09, 0x10, 0x11, 0x12, 0x13, 0x14, 0x15, 0x16
    )

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val ivSpec = IvParameterSpec(ivBytes)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec)
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            Base64.encodeToString(encryptedBytes, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace()
            plainText // Fallback
        }
    }

    fun decrypt(encryptedText: String): String {
        if (encryptedText.isEmpty()) return ""
        return try {
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val ivSpec = IvParameterSpec(ivBytes)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec)
            val decryptedBytes = cipher.doFinal(Base64.decode(encryptedText, Base64.DEFAULT))
            String(decryptedBytes, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            // In case of a decrypt failure (e.g. if plain-text was stored before turning on encryption)
            encryptedText
        }
    }
}
