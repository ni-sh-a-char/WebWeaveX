import assert from "node:assert/strict";
import {
  stableSerialize,
  computeKaalkaHash,
  encryptValue,
  decryptValue,
} from "../src/index.js";
import {
  sealKaalkaAesGcm,
  unsealKaalkaAesGcm,
} from "../src/crypto/kaalkaAesGcm.js";

const obj = { b: 2, a: 1, float_val: 0.1 + 0.2, text: "hello 🚀" };
const expectedSer = '{"a":1,"b":2,"float_val":0.30000000000000004,"text":"hello 🚀"}';
const expectedHash = "66b3a03533924d1444e75a3f90dc9f04777baa01bbe459326653831f72cd1044";
const expectedKaalka =
  "XgZGCCEZFQxNDicgGxJXXmJVaVVtWWUcNSwrMS8wMTIzNDU2Nzg5Ojs8PUI7MoV3i4g3UDmAfoaHiz0OvrqhRKA=";

assert.equal(stableSerialize(obj), expectedSer);
assert.equal(computeKaalkaHash(obj), expectedHash);
const enc = encryptValue(obj, "secret-session-key").encrypted;
assert.equal(enc, expectedKaalka);
assert.equal(decryptValue(enc, "secret-session-key").decrypted, expectedSer);

const sealed = sealKaalkaAesGcm(expectedSer, "secret-session-key");
assert.ok(sealed.startsWith("kaalka-gcm-v1:"));
assert.equal(unsealKaalkaAesGcm(sealed, "secret-session-key"), expectedSer);
assert.equal(unsealKaalkaAesGcm(expectedKaalka, "secret-session-key"), expectedSer);

console.log("JS cross-language parity validation PASSED.");
