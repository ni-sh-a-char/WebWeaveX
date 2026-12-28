package io.webweavex.crypto

import io.webweavex.determinism.StableSerialize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class KaalkaAesGcmTest {

    @Test
    fun `derives deterministic 32-byte PBKDF2-HMAC-SHA256 key`() {
        val k1 = KaalkaAesGcm.deriveAesGcmKey("secret-session-key")
        val k2 = KaalkaAesGcm.deriveAesGcmKey("secret-session-key")
        val k3 = KaalkaAesGcm.deriveAesGcmKey("different-key")
        assertEquals(32, k1.size)
        assertTrue(k1.contentEquals(k2))
        assertTrue(!k1.contentEquals(k3))
    }

    @Test
    fun `seals and unseals deterministically with AES-256-GCM`() {
        val token1 = KaalkaAesGcm.seal("hello-kaalka-aes-gcm", "secret-session-key")
        val token2 = KaalkaAesGcm.seal("hello-kaalka-aes-gcm", "secret-session-key")
        assertTrue(token1.startsWith(KaalkaAesGcm.PREFIX))
        assertEquals(token1, token2)
        assertEquals("hello-kaalka-aes-gcm", KaalkaAesGcm.unseal(token1, "secret-session-key"))
    }

    @Test
    fun `rejects wrong key or tampered token via GCM authentication tag`() {
        val token = KaalkaAesGcm.seal("sensitive-payload", "correct-key")
        assertFailsWith<Exception> { KaalkaAesGcm.unseal(token, "wrong-key") }
        val last = token.last()
        val flipped = token.dropLast(1) + if (last == 'A') 'B' else 'A'
        assertFailsWith<Exception> { KaalkaAesGcm.unseal(flipped, "correct-key") }
    }

    @Test
    fun `encryptSessionState and decryptSessionState roundtrip with hash`() {
        val state = mapOf("user" to "agent-1", "authenticated" to true, "step" to 3)
        val env = KaalkaSession.encryptSessionState(state, "session-master-key")
        assertEquals("kaalka+aes-256-gcm", env["algorithm"])
        assertEquals("PBKDF2-HMAC-SHA256", env["kdf"])
        assertTrue(env["encrypted_session"].toString().startsWith(KaalkaAesGcm.PREFIX))

        val restored = KaalkaSession.decryptSessionState(env, "session-master-key")
        assertEquals(
            StableSerialize.stableSerialize(state),
            StableSerialize.stableSerialize(restored["session"])
        )
    }

    @Test
    fun `encryptAesGcm and unseal legacy kaalka fallback work`() {
        val env = KaalkaAesGcm.encryptAesGcm(mapOf("a" to 1, "b" to 2), "k1")
        val dec = KaalkaAesGcm.decryptAesGcm(env["encrypted"].toString(), "k1")
        assertEquals("{\"a\":1,\"b\":2}", dec["decrypted"])
        assertNotEquals("", dec["algorithm"])

        val legacy = KaalkaV5.encryptValue("legacy-ok", "k1")["encrypted"].toString()
        assertEquals("legacy-ok", KaalkaAesGcm.unseal(legacy, "k1"))
    }
}
