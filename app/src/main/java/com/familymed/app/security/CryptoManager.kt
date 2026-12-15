package com.familymed.app.security

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local zero-knowledge AES-256-GCM encryption.
 * Binary format:
 * [4 bytes magic "FMED"] [1 byte version=1] [16 bytes salt] [12 bytes IV] [ciphertext + 16-byte GCM tag]
 */
object CryptoManager {
    private val MAGIC = byteArrayOf('F'.code.toByte(), 'M'.code.toByte(), 'E'.code.toByte(), 'D'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun encrypt(plainBytes: ByteArray, password: String): ByteArray {
        require(password.isNotEmpty()) { "主密码不能为空" }
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainBytes)

        val out = ByteArray(MAGIC.size + 1 + SALT_LEN + IV_LEN + cipherBytes.size)
        var offset = 0
        System.arraycopy(MAGIC, 0, out, offset, MAGIC.size); offset += MAGIC.size
        out[offset++] = FORMAT_VERSION
        System.arraycopy(salt, 0, out, offset, SALT_LEN); offset += SALT_LEN
        System.arraycopy(iv, 0, out, offset, IV_LEN); offset += IV_LEN
        System.arraycopy(cipherBytes, 0, out, offset, cipherBytes.size)
        return out
    }

    fun decrypt(encryptedBytes: ByteArray, password: String): ByteArray {
        require(password.isNotEmpty()) { "主密码不能为空" }
        val headerLen = MAGIC.size + 1 + SALT_LEN + IV_LEN
        require(encryptedBytes.size > headerLen + 16) { "备份文件格式无效或已损坏" }

        for (i in MAGIC.indices) {
            require(encryptedBytes[i] == MAGIC[i]) { "不是有效的家庭病历加密备份文件" }
        }
        val version = encryptedBytes[MAGIC.size]
        require(version == FORMAT_VERSION) { "不支持的加密版本: $version" }

        var offset = MAGIC.size + 1
        val salt = encryptedBytes.copyOfRange(offset, offset + SALT_LEN); offset += SALT_LEN
        val iv = encryptedBytes.copyOfRange(offset, offset + IV_LEN); offset += IV_LEN
        val cipherBytes = encryptedBytes.copyOfRange(offset, encryptedBytes.size)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return try {
            cipher.doFinal(cipherBytes)
        } catch (e: Exception) {
            throw IllegalArgumentException("解密失败：主密码错误或文件被篡改", e)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}
