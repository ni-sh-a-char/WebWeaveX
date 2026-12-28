import { extractWeb } from "../browser/extractWeb.js";
import { buildRuntimeGraph } from "../graph/runtimeGraph.js";
import { computeKaalkaHashPayload } from "../crypto/kaalkaRuntime.js";
import { encryptSessionState } from "../crypto/kaalkaSessionEngine.js";
import { computeGlobalRuntimeFingerprint } from "../determinism/globalRuntimeFingerprint.js";
import type { UniversalInputLike, PipelineOptions, ExtractionEnvelope } from "../contracts/runtimeContracts.js";

function detectKind(inp: UniversalInputLike): string {
  const explicit = inp.sourceType || inp.source_type;
  if (explicit && explicit !== "auto") return explicit;
  const src = inp.url || inp.path || inp.source || "";
  if (src.startsWith("http://") || src.startsWith("https://")) return "web";
  if (/\.(pdf|docx|md|html|txt)$/i.test(src)) return "document";
  return "text";
}

export async function runCanonicalPipeline(
  inp: UniversalInputLike,
  options: PipelineOptions = {},
): Promise<
  ExtractionEnvelope & {
    ingestion: Record<string, unknown>;
    pipelineHash: string;
    graph: Record<string, unknown>;
    fingerprint: { domHash: string; globalHash: string };
    encryptedSession: string;
  }
> {
  const kind = detectKind(inp);
  const target = inp.url || inp.path || inp.source || "";

  let extraction: ExtractionEnvelope;
  if (kind === "web") {
    extraction = await extractWeb(target, {
      authenticated: options.authenticated,
      sessionPath: options.sessionPath,
      encryptionKey: options.encryptionKey,
      semanticRuntime: options.semanticRuntime,
    });
  } else {
    const graph = buildRuntimeGraph({ text: { source: target } });
    extraction = {
      bounded: true,
      unified_runtime_graph: graph,
      runtime: { available: false, kind },
      pipeline_hash: computeKaalkaHashPayload({ target, kind }),
    };
    extraction.global_runtime_fingerprint = computeGlobalRuntimeFingerprint(extraction, graph);
  }

  const pipelineHash = String(extraction.pipeline_hash ?? "");
  const globalHash = String(extraction.global_runtime_fingerprint ?? pipelineHash);
  const graphObj = (extraction.unified_runtime_graph ?? { nodes: [], edges: [] }) as Record<string, unknown>;
  const domHash = String(
    (extraction.fingerprint as Record<string, unknown> | undefined)?.dom_hash ??
      (extraction as Record<string, unknown>).dom_hash ??
      pipelineHash,
  );
  let encryptedSession = "";
  if (inp.session) {
    const key = options.encryptionKey || "webweavex-session-default";
    encryptedSession = String(encryptSessionState(inp.session, key).encrypted ?? "");
  }

  return {
    ...extraction,
    pipelineHash,
    graph: graphObj,
    fingerprint: { domHash, globalHash },
    encryptedSession,
    ingestion: {
      path: target,
      type: kind,
      supported: true,
      bounded: true,
    },
  };
}
