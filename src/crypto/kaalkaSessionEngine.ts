/**
 * Kaalka session encryption — Kaalka v5 layered with PBKDF2-HMAC-SHA256 + AES-256-GCM.
 */
import * as py from "../runtime/pyCompat.js";
import { decryptValue, encryptValue } from "./kaalkaRuntimeEngine.js";
import {
  KAALKA_AES_GCM_ALGORITHM,
  sealKaalkaAesGcm,
  unsealKaalkaAesGcm,
} from "./kaalkaAesGcm.js";

export let MAX_SESSION_BYTES: any = 10000000;

export function encryptSessionState(session: any, key: any): any {
  const serialized: string = py.slice(
    py.jsonDumps(session, { sortKeys: true, separators: [",", ":"] as [string, string], ensureAscii: false }),
    null,
    MAX_SESSION_BYTES,
  );
  const sealed = sealKaalkaAesGcm(serialized, String(key ?? ""));
  return {
    encrypted: sealed,
    algorithm: KAALKA_AES_GCM_ALGORITHM,
    kdf: "PBKDF2-HMAC-SHA256",
    cipher: "AES-256-GCM",
    deterministic: true,
    payload_type: "session",
    bounded: true,
  };
}

export function decryptSessionState(payload: any, key: any): any {
  const ciphertext: string = py.toStr(py.get(payload, "encrypted", ""));
  const text: string = unsealKaalkaAesGcm(ciphertext, String(key ?? ""));
  const session: any = py.jsonLoads(py.slice(text, null, MAX_SESSION_BYTES));
  return {
    session,
    algorithm: KAALKA_AES_GCM_ALGORITHM,
    deterministic: true,
    bounded: true,
  };
}

export { decryptValue, encryptValue };
