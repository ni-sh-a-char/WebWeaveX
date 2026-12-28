package io.webweavex;

import static org.junit.jupiter.api.Assertions.*;

import io.webweavex.distributed.AutonomousExtraction;
import io.webweavex.distributed.DistributedCheckpoint;
import io.webweavex.memory.*;
import io.webweavex.reconstruction.*;
import io.webweavex.semantic.SemanticReplay;
import io.webweavex.semantic.SemanticRuntime;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemoryReconstructionSemanticTest {

    @Test
    void memoryAndPersistenceExerciseAllMethods(@TempDir Path tmp) {
        Map<String, Object> mem = RuntimeMemory.build(
                List.of(Map.of("event", "load", "url", "https://example.com")),
                List.of(Map.of("stage", "ingestion")),
                List.of(Map.of("source", "a", "target", "b", "relation", "links")));
        assertEquals(64, RuntimeMemory.stableMemoryHash(mem).length());

        List<Object> hist = RuntimeMemoryRuntime.appendRuntimeHistory(List.of(), Map.of("step", 1, "entity", "Order"));
        RuntimeMemoryRuntime.buildKnowledgeMemory(List.of(Map.of("id", "e1", "name", "Order")), List.of(Map.of("source", "e1", "target", "e2")), Map.of());
        RuntimeMemoryRuntime.buildSemanticMemory(Map.of("domain", "commerce"), hist);
        RuntimeMemoryRuntime.buildRuntimeLineageMemory(List.of(), List.of(), List.of(), List.of(), hist);
        RuntimeMemoryRuntime.buildRuntimeMemoryGraph(List.of(Map.of("id", "e1")), List.of(Map.of("source", "e1", "target", "e2")));
        Map<String, Object> idx = RuntimeMemoryRuntime.buildRuntimeIndex(List.of(Map.of("id", "e1", "name", "Order")), List.of(), List.of(), List.of(), List.of());
        Map<String, Object> rep = RuntimeMemoryRuntime.replicateRuntimeMemory(mem, List.of("n1", "n2"));
        RuntimeMemoryRuntime.convergeRuntimeMemory(List.of(mem, mem));
        RuntimeMemoryRuntime.buildDistributedMemory(List.of("n1", "n2"));
        RuntimeMemoryRuntime.federateRuntimeMemory(List.of(mem, mem));
        RuntimeMemoryRuntime.mergeRuntimeMemories(List.of(mem, mem));
        Map<String, Object> pol = RuntimeMemoryRuntime.buildRuntimeMemoryPolicy();
        RuntimeMemoryRuntime.enforceMemoryPolicy(pol, hist, hist, 2L);
        RuntimeMemoryRuntime.diffRuntimeMemory(mem, Map.of("history", hist));
        RuntimeMemoryRuntime.captureMemorySnapshot(mem, 1L);
        Map<String, Object> ir = RuntimeMemoryRuntime.compileRuntimeMemoryIr(mem);
        RuntimeMemoryRuntime.runtimeMemoryIrToGraph(ir);
        RuntimeMemoryRuntime.runRuntimeMemory(Map.of("url", "https://example.com"), mem, List.of("n1"), 1L);
        RuntimeMemoryRuntime.runMemoryForExtraction(true, tmp.resolve("m.kaalka").toString(), "k", Map.of("url", "https://example.com"), List.of("n1"), 1L, true);
        RuntimeMemoryRuntime.runMemoryForExtraction(false, "", "", null, List.of(), 0L, false);

        MemoryQuery.queryRuntimeMemory(mem, "entity", "Order");
        MemoryQuery.queryRuntimeMemory(mem, "history", "load");
        MemorySearch.searchRuntimeMemory(idx, "Order", "exact");
        MemorySearch.searchRuntimeMemory(idx, "Ord", "prefix");

        String p1 = tmp.resolve("rm.kaalka").toString();
        MemoryPersistence.saveRuntimeMemory(p1, mem, "k");
        MemoryPersistence.loadRuntimeMemory(p1, "k");
        String p2 = tmp.resolve("sm.kaalka").toString();
        MemoryPersistence.saveSemanticMemory(p2, mem, "k");
        MemoryPersistence.loadSemanticMemory(p2, "k");
        String p3 = tmp.resolve("se.kaalka").toString();
        MemoryPersistence.saveSessionEnvelope(p3, Map.of("cookie", "v"), "k");
        MemoryPersistence.loadSessionEnvelope(p3, "k", "session", Map.of());
        String p4 = tmp.resolve("am.kaalka").toString();
        MemoryPersistence.saveAdaptiveMemory(p4, mem, "k");
        MemoryPersistence.loadAdaptiveMemory(p4, "k");
        String p5 = tmp.resolve("app.kaalka").toString();
        MemoryPersistence.saveApplicationMemory(p5, mem, "k");
        MemoryPersistence.loadApplicationMemory(p5, "k");
        String p6 = tmp.resolve("nat.kaalka").toString();
        NativeRuntimePersistence.saveNativeRuntime(p6, Map.of("windows", List.of("Main")), "k");
        assertNotNull(NativeRuntimePersistence.loadNativeRuntime(p6, "k"));
    }

    @Test
    void reconstructionAndValidationExerciseAllMethods(@TempDir Path tmp) {
        Map<String, Object> bRec = BrowserReconstruction.reconstructBrowserRuntime(
                Map.of("url", "https://example.com"), Map.of(), Map.of("id", "b1"), Map.of("token", "t"), Map.of(), Map.of("html", "<html/>"));
        Map<String, Object> mRec = MemoryReconstruction.reconstructRuntimeMemory(
                Map.of("entities", List.of()), Map.of(), Map.of());

        ReconstructionRuntime.reconstructApplicationRuntime(Map.of("route", "/home"), Map.of(), Map.of(), "web");
        Map<String, Object> env = ReconstructionRuntime.buildRuntimeEnvironment("web", List.of("rest"), List.of("w1"));
        ReconstructionRuntime.reconstructRuntimeSession(Map.of("id", "s1"), Map.of("id", "i1"), Map.of(), Map.of());
        ReconstructionRuntime.reconstructRuntimeIdentity(Map.of("ua", "chrome"), Map.of("id", "s1"), "r1", "e1", "w1");
        ReconstructionRuntime.reconstructRuntimeTopology(Map.of("nodes", List.of(), "edges", List.of()), List.of("w1"), List.of("rest"), Map.of(), Map.of());
        ReconstructionRuntime.reconstructConnectorRuntime(List.of(Map.of("type", "rest")), Map.of());
        ReconstructionRuntime.recoverReconstructedRuntime(Map.of("id", "cp1"), List.of("seg1"));
        Map<String, Object> tl = ReconstructionRuntime.buildRuntimeTimeline(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), 1L);
        ReconstructionRuntime.buildRuntimeReplay(List.of(), List.of(), tl, 1L);
        ReconstructionRuntime.rebuildRuntimeState(List.of(), Map.of(), List.of(), List.of(), mRec, List.of(), List.of());
        ReconstructionRuntime.cloneRuntimeEnvironment(env);
        ReconstructionRuntime.fabricateRuntimeReality(bRec, env, bRec, Map.of(), true);
        Map<String, Object> snap = ReconstructionRuntime.captureReconstructionSnapshot(bRec);
        ReconstructionRuntime.restoreReconstructionSnapshot(snap);
        String rPath = tmp.resolve("recon.kaalka").toString();
        ReconstructionRuntime.saveReconstructionSnapshot(rPath, snap, "k");
        ReconstructionRuntime.loadReconstructionSnapshot(rPath, "k");
        Map<String, Object> rIr = ReconstructionRuntime.compileReconstructionRuntimeIr(bRec);
        ReconstructionRuntime.reconstructionRuntimeIrToGraph(rIr);
        ReconstructionRuntime.runReconstructionRuntime(Map.of("url", "https://example.com"), snap, Map.of("nodes", List.of(), "edges", List.of()), "web", 1L, true, true);
        ReconstructionRuntime.runReconstructionForExtraction(true, rPath, "k", Map.of(), Map.of(), "web", 1L, true, true, true);
        ReconstructionRuntime.runReconstructionForExtraction(false, "", "", null, null, "web", 0L, false, false, false);

        Map<String, Object> rt = RuntimeReconstruction.reconstructRuntime(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of("nodes", List.of(), "edges", List.of()), "web", 1L);
        assertNotNull(RuntimeValidation.validateReconstructedRuntime(rt, Map.of(), Map.of(), Map.of(), List.of()));
    }

    @Test
    void semanticAndDistributedExerciseAllMethods(@TempDir Path tmp) {
        Map<String, Object> ents = SemanticRuntime.extractSemanticEntities("User places Order via API", Map.of());
        List<Object> entList = List.of(Map.of("name", "User", "type", "actor"), Map.of("name", "Order", "type", "entity"));
        SemanticRuntime.resolveSemanticEntities(entList);
        SemanticRuntime.classifySemanticDomain("checkout cart payment order", List.of("dom", "api"));
        SemanticRuntime.buildSemanticOntology(entList, "commerce");
        SemanticRuntime.buildSemanticGraph(entList, List.of(Map.of("source", "User", "target", "Order", "relation", "places")));
        SemanticRuntime.extractDocumentSemantics("# Heading\nOrder checkout doc.");
        SemanticRuntime.extractTableSemantics();
        SemanticRuntime.extractUiSemantics(List.of(Map.of("action", "click", "target", "#buy")));
        SemanticRuntime.extractRepositorySemantics(List.of(Map.of("path", "Order.java")), "class Order {}");
        SemanticRuntime.extractApplicationSemantics(Map.of("route", "/checkout"));
        SemanticRuntime.extractCausalitySemantics(Map.of("events", List.of()));
        SemanticRuntime.extractWorkflowSemantics(Map.of("steps", List.of()), "buy");
        SemanticRuntime.extractBrowserSemantics("https://example.com", Map.of("title", "Shop"));
        SemanticRuntime.extractRuntimeSemantics(Map.of("nodes", List.of()), Map.of());
        SemanticRuntime.alignSemanticRuntimes(Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
        SemanticRuntime.diffSemanticRuntime(ents, Map.of("entities", entList));
        Map<String, Object> sm = SemanticRuntime.rememberSemanticRuntime(Map.of(), ents);
        Map<String, Object> sIr = SemanticRuntime.compileSemanticRuntimeIr(sm);
        SemanticRuntime.semanticRuntimeIrToGraph(sIr);
        SemanticRuntime.runSemanticRuntime("https://example.com", "Order flow", List.of(), Map.of(), Map.of(), Map.of(), List.of(), Map.of(), sm, "checkout");
        SemanticRuntime.runSemanticForExtraction(true, "https://example.com", List.of(), Map.of(), Map.of(), Map.of(), Map.of(), "checkout", true);
        SemanticRuntime.runSemanticForExtraction(false, "", List.of(), null, null, null, null, "", false);
        SemanticReplay.replaySemanticRuntime(Map.of("history", List.of(sm)));

        List<Object> tasks = List.of(
                Map.of("url", "https://example.com/1", "priority", 1),
                Map.of("url", "https://example.com/2", "priority", 2)
        );
        List<Object> workers = List.of(Map.of("id", "w1", "capacity", 2), Map.of("id", "w2", "capacity", 2));
        Map<String, Object> dist = AutonomousExtraction.runAutonomousExtraction(tasks, workers, 1L, true, "extract");
        assertNotNull(dist);
        String cpPath = tmp.resolve("cp.kaalka").toString();
        DistributedCheckpoint.saveDistributedCheckpoint(cpPath, dist, "k");
        assertNotNull(DistributedCheckpoint.loadDistributedCheckpoint(cpPath, "k"));
    }
}
