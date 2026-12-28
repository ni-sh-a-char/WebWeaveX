package io.webweavex.crypto

import io.webweavex.parseJson
import io.webweavex.determinism.StableSerialize
import java.security.MessageDigest

/** Encrypted runtime session sealing/unsealing powered by Kaalka v5 + AES-256-GCM. */
object KaalkaSession {

    @JvmStatic
    fun encryptSessionState(state: Map<String, Any?>, key: String): Map<String, Any> {
        val canonical = StableSerialize.stableSerialize(state)
        val encrypted = KaalkaAesGcm.seal(canonical, key)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return mapOf(
            "algorithm" to KaalkaAesGcm.ALGORITHM,
            "kdf" to "PBKDF2-HMAC-SHA256",
            "iterations" to KaalkaAesGcm.PBKDF2_ITERATIONS,
            "encrypted" to encrypted,
            "encrypted_session" to encrypted,
            "session_hash" to digest,
            "deterministic" to true,
            "bounded" to true
        )
    }

    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun decryptSessionState(envelope: Map<String, Any?>, key: String): Map<String, Any> {
        val token = envelope["encrypted_session"]?.toString()
            ?: envelope["encrypted"]?.toString()
            ?: throw IllegalArgumentException("Missing encrypted_session in envelope")
        val raw = KaalkaAesGcm.unseal(token, key)
        val parsed = parseJson(raw) as? Map<String, Any> ?: emptyMap()
        return mapOf(
            "session" to parsed,
            "algorithm" to if (token.startsWith(KaalkaAesGcm.PREFIX)) KaalkaAesGcm.ALGORITHM else KaalkaV5.ALGORITHM,
            "deterministic" to true,
            "bounded" to true
        )
    }
}
