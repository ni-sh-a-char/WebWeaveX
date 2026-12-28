package io.webweavex.crypto

import io.webweavex.determinism.Normalization
import io.webweavex.determinism.StableSerialize
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Kaalka v5 + PBKDF2-HMAC-SHA256 + AES-256-GCM authenticated encryption layer.
 *
 * Byte-identical across Python, JavaScript, Dart, Java, and Kotlin:
 *   - Salt: SHA-256("webweavex-kaalka-aes256gcm-v1:" + normalizeRuntimeValue(key))[:16]
 *   - Key:  PBKDF2-HMAC-SHA256(utf8(key), salt, 100000, 32 bytes)
 *   - Inner: KaalkaV5.encryptValue(plaintext, key)["encrypted"]
 *   - IV:   HMAC-SHA256(aesKey, utf8(innerB64))[:12]
 *   - AAD:  utf8("webweavex-kaalka-v5+aes-256-gcm")
 *   - Out:  "kaalka-gcm-v1:" + Base64(iv || ct || tag16)
 */
object KaalkaAesGcm {

    const val PREFIX = "kaalka-gcm-v1:"
    const val ALGORITHM = "kaalka+aes-256-gcm"
    const val PBKDF2_ITERATIONS = 100_000
    private val SALT_DOMAIN = "webweavex-kaalka-aes256gcm-v1:".toByteArray(StandardCharsets.UTF_8)
    private val AAD = "webweavex-kaalka-v5+aes-256-gcm".toByteArray(StandardCharsets.UTF_8)

    @JvmStatic
    fun deriveAesGcmKey(key: String): ByteArray {
        val normalized = Normalization.normalizeRuntimeValue(key)
        val md = MessageDigest.getInstance("SHA-256")
        md.update(SALT_DOMAIN)
        md.update(normalized.toByteArray(StandardCharsets.UTF_8))
        val salt = md.digest().copyOf(16)
        val spec = PBEKeySpec(key.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun hmacSha256(keyBytes: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        return mac.doFinal(data)
    }

    @JvmStatic
    fun seal(plaintext: String, key: String): String {
        val inner = KaalkaV5.encryptValue(plaintext, key)
        val innerB64 = inner["encrypted"] as String
        val aesKey = deriveAesGcmKey(key)
        val iv = hmacSha256(aesKey, innerB64.toByteArray(StandardCharsets.UTF_8)).copyOf(12)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(aesKey, "AES"), GCMParameterSpec(128, iv))
        cipher.updateAAD(AAD)
        val ctWithTag = cipher.doFinal(innerB64.toByteArray(StandardCharsets.UTF_8))
        val packed = ByteArray(12 + ctWithTag.size)
        System.arraycopy(iv, 0, packed, 0, 12)
        System.arraycopy(ctWithTag, 0, packed, 12, ctWithTag.size)
        return PREFIX + Base64.getEncoder().encodeToString(packed)
    }

    @JvmStatic
    fun unseal(token: String, key: String): String {
        if (!token.startsWith(PREFIX)) {
            return KaalkaV5.decryptValue(token, key)["decrypted"].toString()
        }
        val packed = Base64.getDecoder().decode(token.substring(PREFIX.length))
        require(packed.size >= 12 + 16) { "Invalid Kaalka AES-GCM token length" }
        val iv = packed.copyOfRange(0, 12)
        val ctWithTag = packed.copyOfRange(12, packed.size)
        val aesKey = deriveAesGcmKey(key)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(aesKey, "AES"), GCMParameterSpec(128, iv))
        cipher.updateAAD(AAD)
        val innerB64 = String(cipher.doFinal(ctWithTag), StandardCharsets.UTF_8)
        return KaalkaV5.decryptValue(innerB64, key)["decrypted"].toString()
    }

    @JvmStatic
    fun encryptAesGcm(value: Any?, key: String): Map<String, Any> {
        val canonical = StableSerialize.stableSerialize(value)
        val encrypted = seal(canonical, key)
        return mapOf(
            "encrypted" to encrypted,
            "algorithm" to ALGORITHM,
            "kdf" to "PBKDF2-HMAC-SHA256",
            "iterations" to PBKDF2_ITERATIONS,
            "deterministic" to true,
            "bounded" to true
        )
    }

    @JvmStatic
    fun decryptAesGcm(token: String, key: String): Map<String, Any> {
        val decrypted = unseal(token, key)
        return mapOf(
            "decrypted" to decrypted,
            "algorithm" to ALGORITHM,
            "kdf" to "PBKDF2-HMAC-SHA256",
            "iterations" to PBKDF2_ITERATIONS,
            "deterministic" to true,
            "bounded" to true
        )
    }
}
