import { describe, expect, it } from "vitest";
import {
  KAALKA_AES_GCM_ALGORITHM,
  KAALKA_AES_GCM_PREFIX,
  decryptAesGcm,
  deriveAesGcmKey,
  encryptAesGcm,
  sealKaalkaAesGcm,
  unsealKaalkaAesGcm,
} from "../../src/crypto/kaalkaAesGcm.js";
import { encryptValue } from "../../src/crypto/kaalkaRuntime.js";
import {
  decryptSessionState,
  encryptSessionState,
} from "../../src/crypto/kaalkaSessionEngine.js";

describe("Kaalka v5 + PBKDF2-HMAC-SHA256 + AES-256-GCM", () => {
  it("derives deterministic 32-byte PBKDF2-HMAC-SHA256 key", () => {
    const k1 = deriveAesGcmKey("master-secret");
    const k2 = deriveAesGcmKey("master-secret");
    expect(k1.length).toBe(32);
    expect(k1.equals(k2)).toBe(true);
    expect(k1.equals(deriveAesGcmKey("other-secret"))).toBe(false);
  });

  it("seals and unseals deterministically with AES-256-GCM", () => {
    const s1 = sealKaalkaAesGcm("hello-secret", "k1");
    const s2 = sealKaalkaAesGcm("hello-secret", "k1");
    expect(s1.startsWith(KAALKA_AES_GCM_PREFIX)).toBe(true);
    expect(s1).toBe(s2);
    expect(unsealKaalkaAesGcm(s1, "k1")).toBe("hello-secret");
  });

  it("rejects tampered ciphertext or wrong key via GCM tag", () => {
    const sealed = sealKaalkaAesGcm('{"token":"abc"}', "right-key");
    expect(() => unsealKaalkaAesGcm(sealed, "wrong-key")).toThrow();

    const raw = Buffer.from(sealed.slice(KAALKA_AES_GCM_PREFIX.length), "base64");
    raw[raw.length - 1] ^= 0xff;
    const tampered = KAALKA_AES_GCM_PREFIX + raw.toString("base64");
    expect(() => unsealKaalkaAesGcm(tampered, "right-key")).toThrow();
  });

  it("decrypts legacy Kaalka v5 tokens for backwards compatibility", () => {
    const legacy = encryptValue('{"legacy":true}', "legacy-key").encrypted;
    expect(legacy.startsWith(KAALKA_AES_GCM_PREFIX)).toBe(false);
    expect(unsealKaalkaAesGcm(legacy, "legacy-key")).toBe('{"legacy":true}');
  });

  it("encryptAesGcm and encryptSessionState return full metadata", () => {
    const env = encryptAesGcm({ a: 1, b: "x" }, "k");
    expect(env.algorithm).toBe(KAALKA_AES_GCM_ALGORITHM);
    expect(env.kdf).toBe("PBKDF2-HMAC-SHA256");
    expect(env.cipher).toBe("AES-256-GCM");
    expect(decryptAesGcm(String(env.encrypted), "k").decrypted).toBe('{"a":1,"b":"x"}');

    const sess = { auth_token: "tok_123", cookies: [{ name: "sid", value: "xyz" }] };
    const enc = encryptSessionState(sess, "sess-key");
    expect(enc.algorithm).toBe(KAALKA_AES_GCM_ALGORITHM);
    expect(String(enc.encrypted).startsWith(KAALKA_AES_GCM_PREFIX)).toBe(true);
    expect(decryptSessionState(enc, "sess-key").session).toEqual(sess);
  });
});
