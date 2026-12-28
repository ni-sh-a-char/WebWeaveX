import assert from "node:assert/strict";
import {
  VERSION,
  UniversalInput,
  runCanonicalPipeline,
  validateReplayEquivalence,
  encryptSessionState,
  decryptSessionState,
} from "../src/index.js";

async function main() {
  assert.equal(VERSION, "3.1.1");

  const input = new UniversalInput({
    source: "hello webweavex",
    sourceType: "text",
    session: { authToken: "tok_prod" },
  });
  const res = await runCanonicalPipeline(input);
  assert.equal(res.ingestion.type, "text");
  assert.equal(res.ingestion.path, "hello webweavex");
  assert.equal(res.pipelineHash.length, 64);
  assert.ok(res.encryptedSession.startsWith("kaalka-gcm-v1:"));

  const sess = { cookies: [{ name: "sid", value: "abc" }], authenticated: true };
  const enc = encryptSessionState(sess, "prod-key");
  const dec = decryptSessionState(enc, "prod-key");
  assert.deepEqual(dec.session, sess);

  const eq = validateReplayEquivalence(res, res);
  assert.equal((eq as Record<string, unknown>).equivalent, true);

  console.log("JS production validation PASSED.");
}

main();
