package io.webweavex.crypto;

import io.webweavex.determinism.Normalization;
import io.webweavex.determinism.StableSerialize;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Kaalka v5 + PBKDF2-HMAC-SHA256 + AES-256-GCM authenticated session and envelope sealing.
 * Byte-identical across Python, JavaScript, Dart, Java, and Kotlin.
 */
public final class KaalkaAesGcm {

    public static final String KAALKA_AES_GCM_PREFIX = "kaalka-gcm-v1:";
    public static final String KAALKA_AES_GCM_ALGORITHM = "kaalka+aes-256-gcm";
    public static final int PBKDF2_ITERATIONS = 100_000;
    private static final byte[] SALT_CONTEXT =
            "webweavex-kaalka-aes256gcm-v1:".getBytes(StandardCharsets.UTF_8);
    private static final byte[] AAD_BYTES =
            "webweavex-kaalka-v5+aes-256-gcm".getBytes(StandardCharsets.UTF_8);

    private KaalkaAesGcm() {
    }

    public static byte[] deriveAesGcmKey(String key) {
        try {
            String normalized = Normalization.normalizeRuntimeValue(key);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(SALT_CONTEXT);
            md.update(normalized.getBytes(StandardCharsets.UTF_8));
            byte[] salt = Arrays.copyOf(md.digest(), 16);

            PBEKeySpec spec = new PBEKeySpec(
                    key.toCharArray(), salt, PBKDF2_ITERATIONS, 256);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to derive AES-256 key", e);
        }
    }

    public static String seal(String plaintext, String key) {
        try {
            String innerB64 = Kaalka.encryptValue(plaintext, key);
            byte[] innerBytes = innerB64.getBytes(StandardCharsets.UTF_8);
            byte[] aesKey = deriveAesGcmKey(key);

            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(aesKey, "HmacSHA256"));
            byte[] iv = Arrays.copyOf(hmac.doFinal(innerBytes), 12);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(aesKey, "AES"),
                    new GCMParameterSpec(128, iv));
            cipher.updateAAD(AAD_BYTES);
            byte[] ctAndTag = cipher.doFinal(innerBytes);

            byte[] out = new byte[12 + ctAndTag.length];
            System.arraycopy(iv, 0, out, 0, 12);
            System.arraycopy(ctAndTag, 0, out, 12, ctAndTag.length);
            return KAALKA_AES_GCM_PREFIX + Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException("Kaalka AES-256-GCM seal failed", e);
        }
    }

    public static String unseal(String token, String key) {
        if (!token.startsWith(KAALKA_AES_GCM_PREFIX)) {
            return Kaalka.decryptValue(token, key);
        }
        byte[] raw = Base64.getDecoder().decode(
                token.substring(KAALKA_AES_GCM_PREFIX.length()));
        if (raw.length < 12 + 16) {
            throw new IllegalArgumentException("Invalid kaalka-gcm-v1 envelope: truncated payload");
        }
        byte[] iv = Arrays.copyOfRange(raw, 0, 12);
        byte[] ctAndTag = Arrays.copyOfRange(raw, 12, raw.length);
        byte[] aesKey = deriveAesGcmKey(key);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    new SecretKeySpec(aesKey, "AES"),
                    new GCMParameterSpec(128, iv));
            cipher.updateAAD(AAD_BYTES);
            byte[] innerBytes = cipher.doFinal(ctAndTag);
            String innerB64 = new String(innerBytes, StandardCharsets.UTF_8);
            return Kaalka.decryptValue(innerB64, key);
        } catch (Exception e) {
            throw new IllegalStateException("Kaalka AES-256-GCM authentication/decryption failed", e);
        }
    }

    public static Map<String, Object> encryptAesGcm(Object value, String key) {
        String serialized = StableSerialize.stableSerialize(value);
        String sealed = seal(serialized, key);
        Map<String, Object> env = new LinkedHashMap<>();
        env.put("encrypted", sealed);
        env.put("algorithm", KAALKA_AES_GCM_ALGORITHM);
        env.put("kdf", "PBKDF2-HMAC-SHA256");
        env.put("cipher", "AES-256-GCM");
        env.put("deterministic", true);
        env.put("bounded", true);
        return env;
    }

    public static Map<String, Object> decryptAesGcm(String token, String key) {
        String decrypted = unseal(token, key);
        Map<String, Object> env = new LinkedHashMap<>();
        env.put("decrypted", decrypted);
        env.put("algorithm", KAALKA_AES_GCM_ALGORITHM);
        env.put("deterministic", true);
        env.put("bounded", true);
        return env;
    }
}
