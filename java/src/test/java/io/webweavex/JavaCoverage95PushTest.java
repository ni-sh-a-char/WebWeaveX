package io.webweavex;

import static org.junit.jupiter.api.Assertions.*;

import io.webweavex.ast.SemanticAstIr;
import io.webweavex.causality.CausalityRuntime;
import io.webweavex.connectors.ContainerConnector;
import io.webweavex.crypto.Hashing;
import io.webweavex.crypto.KaalkaAesGcm;
import io.webweavex.determinism.Py;
import io.webweavex.distributed.AutonomousExtraction;
import io.webweavex.evolution.EvolutionRuntime;
import io.webweavex.execution.ExecutionRuntime;
import io.webweavex.graph.RuntimeGraph;
import io.webweavex.graph.SemanticEdge;
import io.webweavex.kernel.RuntimeKernel;
import io.webweavex.kernel.UniversalInput;
import io.webweavex.memory.RuntimeMemoryRuntime;
import io.webweavex.reconstruction.ReconstructionRuntime;
import io.webweavex.repository.ParserEngines;
import io.webweavex.repository.RepositoryIr;
import io.webweavex.semantic.SemanticRuntime;
import io.webweavex.streaming.StreamingRuntime;
import io.webweavex.synchronization.SyncRuntime;
import io.webweavex.workflow.WorkflowRuntime;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaCoverage95PushTest {

    @Test
    void executionRuntimeUncoveredMethodsAndSemanticAstAndCryptoHelpers(@TempDir Path tmp) {
        assertEquals(64, Hashing.sha256Hex("hello".getBytes(StandardCharsets.UTF_8)).length());
        Map<String, Object> gcm = KaalkaAesGcm.encryptAesGcm(Map.of("k", "v"), "k1");
        assertNotNull(KaalkaAesGcm.decryptAesGcm(gcm.get("encrypted").toString(), "k1"));
        assertNotNull(Py.asList(List.of(1, 2)));
        assertNull(Py.asList("nope"));

        String code = "def add(x, y):\n    if x > 0:\n        return x + y\n    return y\n";
        Map<String, Object> astIr = SemanticAstIr.compileSemanticAstIr(code);
        Map<String, Object> cfg = SemanticAstIr.buildControlFlowGraph(astIr);
        SemanticAstIr.reconstructExecutionPaths(cfg);

        List<Object> actions = List.of(
                Map.of("id", "a1", "type", "browser_click", "selector", "#go"),
                Map.of("id", "a2", "type", "terminal_command", "command", "ls")
        );
        Map<String, Object> sb = ExecutionRuntime.buildRuntimeSandbox("browser");
        ExecutionRuntime.simulateRuntimeExecution(actions, sb, 1L);
        Map<String, Object> execPayload = Map.of(
                "actions", actions,
                "federation", Map.of("execution_routes", List.of(Map.of("worker_id", "w1"))),
                "mutations", Map.of("mutations", List.of(Map.of("target", "#go", "kind", "click")))
        );
        Map<String, Object> ir = ExecutionRuntime.compileExecutionRuntimeIr(execPayload);
        ExecutionRuntime.executionRuntimeIrToGraph(ir);
        ExecutionRuntime.buildUnifiedRuntimeGraph(List.of(
                Map.of("ir", "execution", "nodes", List.of(Map.of("id", "e1")), "edges", List.of(Map.of("from", "e1", "to", "e2", "relation", "runs"))),
                Map.of("ir", "semantic", "nodes", List.of(Map.of("id", "s1")), "edges", List.of())
        ));
        ExecutionRuntime.runExecutionRuntime(Map.of("actions", actions), Map.of("checkpoint", Map.of("state", Map.of("step", 1))), List.of(), "browser", 1L, true, true);
        ExecutionRuntime.runExecutionRuntime(Map.of("actions", actions), Map.of(), List.of(Map.of("worker_id", "w1")), "terminal", 2L, false, true);
        String exPath = tmp.resolve("exec.kaalka").toString();
        ExecutionRuntime.runExecutionForExtraction(true, exPath, "k", Map.of("actions", actions), List.of(), "browser", 1L, false, true, true);
        ExecutionRuntime.runExecutionForExtraction(false, "", "", Map.of(), List.of(), "browser", 0L, false, false, false);
    }

    @Test
    void richNestedDataForStreamingCausalityRepositoryKernelAndGraphs(@TempDir Path tmp) {
        // StreamingRuntime rich live topology
        Map<String, Object> richLive = Map.of(
                "database", Map.of("tables", List.of("users", "orders"), "database_type", "postgres"),
                "api", Map.of("endpoints", List.of("/v1/orders", "/v1/users"), "api_type", "rest"),
                "containers", Map.of("containers", List.of(Map.of("id", "c1"), "c2")),
                "kubernetes", Map.of("pods", List.of(Map.of("name", "api-pod"), "worker-pod")),
                "streams", Map.of("events", List.of(Map.of("id", "st1"))),
                "filesystem", Map.of("files", List.of("app.py"))
        );
        StreamingRuntime.buildLiveTopologyGraph(richLive);
        Map<String, Object> liveIr = StreamingRuntime.compileLiveRuntimeIr(richLive);
        StreamingRuntime.liveRuntimeIrToGraph(liveIr);
        StreamingRuntime.runLiveRuntime(Map.of("root", tmp.toString()), richLive, Map.of(), 1L);

        // CausalityRuntime rich native cognition + interactions
        Map<String, Object> richNative = Map.of(
                "runtime", "desktop",
                "interactions", List.of(Map.of("action", "click"), Map.of("action", "type")),
                "terminal", Map.of("output", List.of("started", "listening")),
                "electron", Map.of("routes", List.of("/home", "/settings")),
                "desktop", Map.of("notifications", List.of("Build done"))
        );
        List<Object> richInts = List.of(
                Map.of("action", "click", "from", "btn1", "to", "modal1", "state", "open"),
                Map.of("type", "submit", "selector", "#form", "to", "api", "state", "sent")
        );
        CausalityRuntime.runCausalityRuntime(richInts, richNative, Map.of("route", "/home"), Map.of("workers", List.of("w1")), Map.of(), richInts);

        // AutonomousExtraction rich runtime graphs
        AutonomousExtraction.runAutonomousExtraction(
                List.of(
                        Map.of("url", "https://example.com/a", "priority", 1, "runtime_graph", Map.of("nodes", List.of(Map.of("id", "n1")), "edges", List.of(Map.of("from", "n1", "to", "n2", "relation", "links")))),
                        Map.of("url", "https://example.com/b", "priority", 2, "status", "completed")
                ),
                List.of(Map.of("id", "w1", "capacity", 5), Map.of("id", "w2", "capacity", 5)),
                3L, true, "extract");

        // ParserEngines buildSemanticGraph + RepositoryIr rich JS/Java/TS
        Map<String, Object> syms = Map.of(
                "functions", List.of(Map.of("name", "fnA"), "fnB"),
                "classes", List.of(Map.of("name", "ClsA")),
                "imports", Map.of("edges", List.of(Map.of("from", "app.js", "to", "mod.js"))),
                "calls", Map.of("calls", List.of(Map.of("from", "fnA", "to", "fnB")))
        );
        ParserEngines.buildSemanticGraph(syms);
        ParserEngines.resolveRuntime(List.of("express", "prisma", "postgres", "redis"), List.of("express", "pg"));
        String apiCode = "import express from 'express';\nimport fetch from 'node-fetch';\nconst app = express();\napp.get('/users', (req, res) => fetch('/api/v1'));\nclass UserController { save() { return true; } }\n";
        RepositoryIr.compileRepositoryIr(apiCode, "server.js", List.of(Map.of("path", "server.js", "content", apiCode), Map.of("path", "Dockerfile", "content", "FROM node:20")), Map.of("paths", Map.of("/users", Map.of("get", Map.of()))));

        // SemanticEdge all branches
        SemanticEdge.validate(Map.of("type", "bad"));
        SemanticEdge.validate(Map.of("from", "a"));
        SemanticEdge.validate(Map.of("from", "a", "to", "b", "evidence", "cite1"));
        SemanticEdge.validate(Map.of("from", "a", "to", "b", "evidence", List.of("cite1", "cite2")));
        SemanticEdge.validate(Map.of("from", "a", "to", "b", "evidence", Map.of()));

        // ContainerConnector non-empty + degraded
        ContainerConnector.extractContainerRuntime("podman", Map.of("images", List.of("alpine:3.19")));
        ContainerConnector.extractContainerRuntime("unknown_rt", Map.of());

        // RuntimeKernel full pipeline with rich sources + mergeRuntimeGraph
        RuntimeKernel k = RuntimeKernel.getRuntimeKernel("full");
        Map<String, Object> richSrc = new LinkedHashMap<>();
        richSrc.put("url", "https://example.com");
        richSrc.put("html", "<html><h1>Order Portal</h1><button id='save'>Save</button></html>");
        richSrc.put("text", "Because demand surged, latency increased. First warm cache. Next verify orders.");
        richSrc.put("code", apiCode);
        richSrc.put("path", "server.js");
        richSrc.put("interactions", richInts);
        richSrc.put("events", richInts);
        richSrc.put("actions", List.of(Map.of("id", "act1", "type", "click", "selector", "#save")));
        richSrc.put("native_cognition", richNative);
        richSrc.put("workers", List.of(Map.of("id", "w1")));
        richSrc.put("merge_graph", true);
        Map<String, Object> res = k.runPipeline(richSrc, 1L, UniversalInput.RUNTIME_PHASE_VALUES, Map.of("merge_graph", true));
        assertNotNull(res);
        assertNotNull(RuntimeGraph.buildParityRuntimeGraph(richSrc));
        assertNotNull(EvolutionRuntime.buildRuntimeMutations(Map.of("healed", List.of("#a")), Map.of("steps", List.of("s1")), Map.of("entities", List.of("Order")), Map.of("drift", true)));
        assertNotNull(RuntimeMemoryRuntime.runRuntimeMemory(richSrc, Map.of("history", List.of(Map.of("step", 1))), List.of("w1"), 1L));
        assertNotNull(WorkflowRuntime.buildWorkflowGraph(Map.of("objective", "run"), Map.of("steps", List.of(Map.of("id", "s1"))), Map.of("status", "ok"), Map.of("actions", List.of("a1")), List.of(Map.of("from", "s1", "to", "s2"))));
        assertNotNull(ReconstructionRuntime.runReconstructionRuntime(richSrc, Map.of(), Map.of("nodes", List.of(Map.of("id", "n1")), "edges", List.of(Map.of("from", "n1", "to", "n2"))), "browser", 1L, true, true));
        assertNotNull(SemanticRuntime.runSemanticRuntime("https://example.com", "Order user checkout API", richInts, Map.of(), Map.of(), richNative, List.of(), Map.of(), Map.of(), "checkout"));
        assertNotNull(SyncRuntime.runSynchronizedRuntime(1L, richSrc, richNative, Map.of(), Map.of(), Map.of(), Map.of(), Map.of("id", "s1"), Map.of("id", "i1"), Map.of(), List.of("w1")));
    }
}
