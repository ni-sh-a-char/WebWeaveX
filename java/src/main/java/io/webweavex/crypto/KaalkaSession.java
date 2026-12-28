package io.webweavex.crypto;

import io.webweavex.determinism.PyJson;
import io.webweavex.determinism.PyJsonParse;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kaalka session encryption — Kaalka v5 layered with PBKDF2-HMAC-SHA256 + AES-256-GCM.
 * Mirrors Python {@code core/crypto/kaalka_session_engine.py}.
 */
public final class KaalkaSession {
    private KaalkaSession() {}

    public static Map<String, Object> encryptSessionState(Map<String, Object> state, String key) {
        String json = PyJson.dumpsCompactUnicode(state);
        String sealed = KaalkaAesGcm.seal(json, key);
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("encrypted", sealed);
        envelope.put("algorithm", KaalkaAesGcm.KAALKA_AES_GCM_ALGORITHM);
        envelope.put("kdf", "PBKDF2-HMAC-SHA256");
        envelope.put("cipher", "AES-256-GCM");
        envelope.put("deterministic", true);
        envelope.put("payload_type", "session");
        envelope.put("bounded", true);
        return envelope;
    }

    public static Map<String, Object> decryptSessionState(Map<String, Object> envelope, String key) {
        String encrypted = (String) envelope.get("encrypted");
        if (encrypted == null) {
            return envelope;
        }
        String decrypted = KaalkaAesGcm.unseal(encrypted, key);
        Object state;
        try {
            state = PyJsonParse.loads(decrypted);
        } catch (Exception e) {
            state = decrypted;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("session", state);
        out.put("algorithm", KaalkaAesGcm.KAALKA_AES_GCM_ALGORITHM);
        out.put("deterministic", true);
        out.put("bounded", true);
        return out;
    }
}
