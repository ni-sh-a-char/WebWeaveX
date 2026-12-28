import { describe, expect, it } from "vitest";
import { UniversalInput, runCanonicalPipeline } from "../../src/index.js";

describe("UniversalInput and runCanonicalPipeline ergonomics", () => {
  it("accepts options object and returns non-empty target + camelCase aliases", async () => {
    const inp = new UniversalInput({
      source: "hello world",
      sourceType: "text",
      session: { authToken: "authorized_user_session" },
      previousSession: "prev_tok",
    });
    expect(inp.source).toBe("hello world");
    expect(inp.source_type).toBe("text");
    expect(inp.previous_session).toBe("prev_tok");

    const res = await runCanonicalPipeline(inp);
    expect(res.ingestion.path).toBe("hello world");
    expect(res.ingestion.type).toBe("text");
    expect(res.pipelineHash.length).toBe(64);
    expect(res.pipelineHash).toBe(res.pipeline_hash);
    expect(res.encryptedSession.startsWith("kaalka-gcm-v1:")).toBe(true);
    expect(res.fingerprint.globalHash.length).toBe(64);
    expect(res.fingerprint.globalHash).toBe(res.global_runtime_fingerprint);
    expect(Array.isArray((res.graph as { nodes: unknown[] }).nodes)).toBe(true);
  });

  it("supports positional constructor with source_type", async () => {
    const inp = new UniversalInput("hello positional", "text");
    const res = await runCanonicalPipeline(inp);
    expect(res.ingestion.path).toBe("hello positional");
    expect(res.ingestion.type).toBe("text");
  });
});
