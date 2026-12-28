/**
 * Kaalka v5 + PBKDF2-HMAC-SHA256 + AES-256-GCM authenticated session & envelope sealing.
 * Byte-identical across Python, JavaScript, Dart, Java, and Kotlin.
 */
import { createHash, createHmac, pbkdf2Sync, createCipheriv, createDecipheriv } from "node:crypto";
import { decryptValue, encryptValue } from "./kaalkaRuntime.js";
import { normalizeRuntimeValue, stableSerialize } from "../determinism/normalization.js";

export const KAALKA_AES_GCM_PREFIX = "kaalka-gcm-v1:";
export const KAALKA_AES_GCM_ALGORITHM = "kaalka+aes-256-gcm";
export const PBKDF2_ITERATIONS = 100_000;
const SALT_CONTEXT = Buffer.from("webweavex-kaalka-aes256gcm-v1:", "utf8");
const AAD_BYTES = Buffer.from("webweavex-kaalka-v5+aes-256-gcm", "utf8");

export function deriveAesGcmKey(key: string): Buffer {
  const normalized = normalizeRuntimeValue(key);
  const salt = createHash("sha256")
    .update(Buffer.concat([SALT_CONTEXT, Buffer.from(normalized, "utf8")]))
    .digest()
    .subarray(0, 16);
  return pbkdf2Sync(Buffer.from(key, "utf8"), salt, PBKDF2_ITERATIONS, 32, "sha256");
}

export function sealKaalkaAesGcm(plaintext: string, key: string): string {
  const innerB64 = encryptValue(plaintext, key).encrypted;
  const innerBytes = Buffer.from(innerB64, "utf8");
  const aesKey = deriveAesGcmKey(key);
  const iv = createHmac("sha256", aesKey).update(innerBytes).digest().subarray(0, 12);
  const cipher = createCipheriv("aes-256-gcm", aesKey, iv);
  cipher.setAAD(AAD_BYTES);
  const ct = Buffer.concat([cipher.update(innerBytes), cipher.final()]);
  const tag = cipher.getAuthTag();
  return KAALKA_AES_GCM_PREFIX + Buffer.concat([iv, ct, tag]).toString("base64");
}

export function unsealKaalkaAesGcm(token: string, key: string): string {
  if (!token.startsWith(KAALKA_AES_GCM_PREFIX)) {
    return String(decryptValue(token, key).decrypted);
  }
  const raw = Buffer.from(token.slice(KAALKA_AES_GCM_PREFIX.length), "base64");
  if (raw.length < 12 + 16) {
    throw new Error("Invalid kaalka-gcm-v1 envelope: truncated payload");
  }
  const iv = raw.subarray(0, 12);
  const tag = raw.subarray(raw.length - 16);
  const ct = raw.subarray(12, raw.length - 16);
  const aesKey = deriveAesGcmKey(key);
  const decipher = createDecipheriv("aes-256-gcm", aesKey, iv);
  decipher.setAAD(AAD_BYTES);
  decipher.setAuthTag(tag);
  const innerBytes = Buffer.concat([decipher.update(ct), decipher.final()]);
  const innerB64 = innerBytes.toString("utf8");
  return String(decryptValue(innerB64, key).decrypted);
}

export function encryptAesGcm(value: unknown, key: string): Record<string, unknown> {
  const serialized = stableSerialize(value);
  const sealed = sealKaalkaAesGcm(serialized, key);
  return {
    encrypted: sealed,
    algorithm: KAALKA_AES_GCM_ALGORITHM,
    kdf: "PBKDF2-HMAC-SHA256",
    cipher: "AES-256-GCM",
    deterministic: true,
    bounded: true,
  };
}

export function decryptAesGcm(token: string, key: string): Record<string, unknown> {
  const decrypted = unsealKaalkaAesGcm(token, key);
  return {
    decrypted,
    algorithm: KAALKA_AES_GCM_ALGORITHM,
    deterministic: true,
    bounded: true,
  };
}
