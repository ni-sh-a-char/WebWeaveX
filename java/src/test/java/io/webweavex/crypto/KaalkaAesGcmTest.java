package io.webweavex.crypto;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class KaalkaAesGcmTest {

    @Test
    void pbkdf2KeyDerivationIsDeterministicAnd32Bytes() {
        byte[] k1 = KaalkaAesGcm.deriveAesGcmKey("master-secret");
        byte[] k2 = KaalkaAesGcm.deriveAesGcmKey("master-secret");
        assertEquals(32, k1.length);
        assertArrayEquals(k1, k2);
        assertFalse(java.util.Arrays.equals(k1, KaalkaAesGcm.deriveAesGcmKey("other")));
    }

    @Test
    void sealAndUnsealAreDeterministicAndAuthenticated() {
        String s1 = KaalkaAesGcm.seal("hello-secret", "k1");
        String s2 = KaalkaAesGcm.seal("hello-secret", "k1");
        assertTrue(s1.startsWith(KaalkaAesGcm.KAALKA_AES_GCM_PREFIX));
        assertEquals(s1, s2);
        assertEquals("hello-secret", KaalkaAesGcm.unseal(s1, "k1"));
    }

    @Test
    void wrongKeyAndTamperedCiphertextAreRejected() {
        String sealed = KaalkaAesGcm.seal("{\"token\":\"abc\"}", "right-key");
        assertThrows(IllegalStateException.class, () -> KaalkaAesGcm.unseal(sealed, "wrong-key"));

        byte[] raw = Base64.getDecoder().decode(
                sealed.substring(KaalkaAesGcm.KAALKA_AES_GCM_PREFIX.length()));
        raw[raw.length - 1] ^= (byte) 0xFF;
        String tampered = KaalkaAesGcm.KAALKA_AES_GCM_PREFIX
                + Base64.getEncoder().encodeToString(raw);
        assertThrows(IllegalStateException.class, () -> KaalkaAesGcm.unseal(tampered, "right-key"));
    }

    @Test
    void legacyKaalkaV5FallbackWorks() {
        String legacy = Kaalka.encryptValue("{\"legacy\":true}", "legacy-key");
        assertFalse(legacy.startsWith(KaalkaAesGcm.KAALKA_AES_GCM_PREFIX));
        assertEquals("{\"legacy\":true}", KaalkaAesGcm.unseal(legacy, "legacy-key"));
    }

    @Test
    void sessionEncryptionHidesPlaintextAndUsesAesGcm() {
        Map<String, Object> sess = Map.of(
                "auth_token", "tok_123",
                "cookies", List.of(Map.of("name", "sid", "value", "xyz")));
        Map<String, Object> enc = KaalkaSession.encryptSessionState(sess, "sess-key");
        assertFalse(enc.containsKey("session"));
        assertEquals(KaalkaAesGcm.KAALKA_AES_GCM_ALGORITHM, enc.get("algorithm"));
        assertEquals("PBKDF2-HMAC-SHA256", enc.get("kdf"));
        assertEquals("AES-256-GCM", enc.get("cipher"));
        assertTrue(((String) enc.get("encrypted")).startsWith(KaalkaAesGcm.KAALKA_AES_GCM_PREFIX));
        Map<String, Object> dec = KaalkaSession.decryptSessionState(enc, "sess-key");
        assertEquals(sess, dec.get("session"));
    }
}
