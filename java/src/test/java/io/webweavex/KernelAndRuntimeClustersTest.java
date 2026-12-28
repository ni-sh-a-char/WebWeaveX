package io.webweavex;

import static org.junit.jupiter.api.Assertions.*;

import io.webweavex.causality.CausalityRuntime;
import io.webweavex.evolution.EvolutionRuntime;
import io.webweavex.execution.ExecutionRuntime;
import io.webweavex.kernel.RuntimeKernel;
import io.webweavex.kernel.UniversalInput;
import io.webweavex.synchronization.SyncRuntime;
import io.webweavex.workflow.WorkflowRuntime;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KernelAndRuntimeClustersTest {

    private static List<Object> sampleEvents() {
        return List.of(
                Map.of("event", "click", "target", "#btn", "step", 1, "source", "browser", "origin", "ui", "process", "p1", "notification", "n1"),
                Map.of("event", "submit", "target", "#form", "step", 2, "source", "native", "origin", "api", "process", "p2", "notification", "n2"),
                Map.of("event", "failed", "status", "failed", "step", 3, "source", "worker", "selector", "#x")
        );
    }

    @Test
    void universalInputAndRuntimeKernelCoverAllPhases() {
        RuntimeKernel.resetSingletonForTest();
        UniversalInput ui = UniversalInput.of("https://example.com")
                .sourceType("web")
                .url("https://example.com")
                .path("")
                .session(Map.of("token", "abc"))
                .options(Map.of("b", 2, "a", 1))
                .tick(5L)
                .build();
        Map<String, Object> dict = ui.toDict();
        assertEquals("https://example.com", dict.get("source"));
        assertTrue(UniversalInput.RUNTIME_PHASE_VALUES.contains("ingestion"));

        RuntimeKernel k = RuntimeKernel.getRuntimeKernel("web");
        assertEquals("web", k.runtimeType());
        Map<String, Object> src = Map.of(
                "url", "https://example.com",
                "html", "<html><h1>Title</h1><p>Body</p></html>",
                "events", sampleEvents(),
                "nodes", List.of(Map.of("id", "n1", "type", "page")),
                "edges", List.of(Map.of("source", "n1", "target", "n1", "relation", "self"))
        );
        Map<String, Object> p1 = k.runPipeline(src, 1L);
        assertNotNull(p1);
        Map<String, Object> p2 = k.runPipeline(src, 2L, UniversalInput.RUNTIME_PHASE_VALUES, Map.of("strict", true));
        assertNotNull(p2);
        Map<String, Object> pEmpty = k.runPipeline(null, 0L, List.of(), null);
        assertNotNull(pEmpty);
        RuntimeKernel.resetSingletonForTest();
    }

    @Test
    void causalityRuntimeExercisesAllMethods(@TempDir Path tmp) {
        List<Object> events = sampleEvents();
        Map<String, Object> origins = Map.of("browser", List.of(events.get(0)));
        Map<String, Object> causal = CausalityRuntime.buildRuntimeCausality(events, origins);
        CausalityRuntime.buildEventChain(events);
        Map<String, Object> aligned = CausalityRuntime.alignCrossRuntimeEvents(events);
        Map<String, Object> deps = CausalityRuntime.buildRuntimeDependencies(events, causal);
        Map<String, Object> prop = CausalityRuntime.buildWorkflowPropagation(aligned, deps);
        CausalityRuntime.buildCausalGraph(events, prop);
        CausalityRuntime.buildStateTransitions(events);
        CausalityRuntime.buildRuntimeSequence(events);
        CausalityRuntime.buildRuntimeTimeline(events, prop);
        CausalityRuntime.correlateRuntimeMutations(events, events, List.of(Map.of("id", "n1")), List.of("line1"), List.of(Map.of("pid", 1)));
        CausalityRuntime.buildDistributedCausality(Map.of("workers", List.of("w1")), events);
        CausalityRuntime.bridgeBrowserNativeRuntime(events, events);
        CausalityRuntime.bridgeElectronTerminalRuntime(events, events);
        CausalityRuntime.trackNotificationCausality(List.of(Map.of("id", "n1")), events);
        CausalityRuntime.trackProcessCausality(List.of(Map.of("pid", 1)), events);
        CausalityRuntime.recoverCausalRuntime(causal, events);
        CausalityRuntime.replayCausalRuntime(Map.of("history", events, "causality", causal));
        Map<String, Object> ir = CausalityRuntime.compileCausalRuntimeIr(Map.of("causality", causal, "events", events));
        CausalityRuntime.causalRuntimeIrToGraph(ir);
        Map<String, Object> mem = CausalityRuntime.rememberCausalRuntime(Map.of(), Map.of("step", 1, "events", events));

        String path = tmp.resolve("causal.kaalka").toString();
        CausalityRuntime.saveCausalMemory(path, mem, "k");
        Map<String, Object> loaded = CausalityRuntime.loadCausalMemory(path, "k");
        assertNotNull(loaded);
        assertNotNull(CausalityRuntime.loadCausalMemory(tmp.resolve("missing.kaalka").toString(), "k"));

        Map<String, Object> ran = CausalityRuntime.runCausalityRuntime(events, Map.of(), Map.of(), Map.of(), mem, events);
        assertNotNull(ran);
        CausalityRuntime.runCausalityForExtraction(true, path, "k", events, Map.of(), Map.of(), Map.of(), events, true);
        CausalityRuntime.runCausalityForExtraction(false, "", "", List.of(), null, null, null, List.of(), false);
    }

    @Test
    void executionRuntimeExercisesAllMethods() {
        Map<String, Object> sb1 = ExecutionRuntime.buildRuntimeSandbox("web", List.of("click", "navigate"), true, 10L, 100L, "strict");
        ExecutionRuntime.buildRuntimeSandbox("web");
        ExecutionRuntime.buildRuntimeSandbox();
        Map<String, Object> act = ExecutionRuntime.buildRuntimeAction("click", "web", Map.of("selector", "#btn"), 1L);
        Map<String, Object> perms = ExecutionRuntime.buildRuntimePermissions(List.of("web:click", "web:read"));
        ExecutionRuntime.validateRuntimePermissions(perms, "web", "click");
        ExecutionRuntime.validateRuntimePermissions(perms, "terminal", "exec");
        Map<String, Object> pol = ExecutionRuntime.buildRuntimePolicy(false);
        ExecutionRuntime.buildRuntimePolicy(true);
        ExecutionRuntime.enforceRuntimePolicy(pol, act, 1L, 1L);
        ExecutionRuntime.executeRuntimeAction(act, sb1, pol, perms, 1L, 0L, 0L);
        ExecutionRuntime.executeRuntimeAction(act, sb1, 2L);
        ExecutionRuntime.trackRuntimeMutations(List.of(Map.of("k", "v")), Map.of("k2", "v2"));
        Map<String, Object> tx = ExecutionRuntime.beginRuntimeTransaction(1L, "cp1");
        ExecutionRuntime.commitRuntimeTransaction(tx);
        ExecutionRuntime.applyRuntimeTransition("pending", "start");
        ExecutionRuntime.applyRuntimeTransition("running", "fail");
        Map<String, Object> q = ExecutionRuntime.enqueueRuntimeAction(List.of(), act, 5L);
        ExecutionRuntime.dequeueRuntimeAction((List<Object>) q.getOrDefault("queue", List.of(act)));
        List<Object> workers = ExecutionRuntime.buildRuntimeWorkers(List.of(Map.of("id", "w1")));
        Map<String, Object> fed = ExecutionRuntime.federateRuntimeExecution(workers, List.of(act));
        ExecutionRuntime.coordinateRuntimeExecution(List.of(act), fed, Map.of("id", "wf"), Map.of("tick", 1));
        ExecutionRuntime.recoverRuntimeExecution(List.of(act), Map.of("id", "cp1"), List.of(Map.of("id", "wf1")));
        ExecutionRuntime.restoreRuntimeCheckpoint(Map.of("id", "cp1", "state", Map.of("x", 1)));
        ExecutionRuntime.rollbackRuntimeState(Map.of("x", 1), Map.of("x", 2));
        ExecutionRuntime.buildExecutionState("web", List.of(act), List.of(act), List.of(), Map.of(), tx, fed);
        ExecutionRuntime.scheduleRuntimeExecution(List.of(act), 1L);
        assertNotNull(ExecutionRuntime.replayRuntimeExecution(List.of(act), List.of(tx), List.of(), 1L));
    }

    @Test
    void workflowSyncAndEvolutionRuntimesExerciseAllMethods(@TempDir Path tmp) {
        Map<String, Object> obj = WorkflowRuntime.buildRuntimeObjective("Extract orders", 1L);
        Map<String, Object> plan = WorkflowRuntime.buildWorkflowPlan("Extract orders", Map.of(), Map.of(), Map.of());
        Map<String, Object> exec = WorkflowRuntime.executeWorkflowPlan(plan, 1L);
        Map<String, Object> state = WorkflowRuntime.buildWorkflowState(plan, exec);
        WorkflowRuntime.navigateRuntimeWorkflow(plan, 1L);
        List<Object> trans = WorkflowRuntime.buildWorkflowTransitions(exec);
        WorkflowRuntime.buildWorkflowDependencies(plan);
        WorkflowRuntime.recoverWorkflowRuntime(state, List.of(Map.of("step", "s1")));
        WorkflowRuntime.alignWorkflowRuntime(plan, state, exec);
        WorkflowRuntime.alignWorkflowSemantics(plan, Map.of(), Map.of());
        WorkflowRuntime.federateWorkflowRuntime(Map.of(), Map.of(), Map.of(), Map.of(), List.of("w1"));
        WorkflowRuntime.scheduleWorkflowExecution(List.of(plan), 1L);
        WorkflowRuntime.buildWorkflowRuntimeContext("https://example.com", "web", Map.of());
        WorkflowRuntime.buildWorkflowGraph(obj, plan, state, exec, trans);
        WorkflowRuntime.replayWorkflowRuntime(Map.of("history", List.of(state)));
        Map<String, Object> wIr = WorkflowRuntime.compileWorkflowRuntimeIr(plan);
        WorkflowRuntime.workflowRuntimeIrToGraph(wIr);
        Map<String, Object> wMem = WorkflowRuntime.rememberWorkflowRuntime(Map.of(), Map.of("step", 1));
        String wfPath = tmp.resolve("wf.kaalka").toString();
        WorkflowRuntime.saveWorkflowMemory(wfPath, wMem, "k");
        WorkflowRuntime.loadWorkflowMemory(wfPath, "k");
        Map<String, Object> wRun = WorkflowRuntime.runAutonomousWorkflow("Extract", 1L, Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), "https://example.com", wMem, 1L, List.of());
        WorkflowRuntime.runWorkflowForExtraction(true, "Extract", wfPath, "k", "https://example.com", Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), true, 1L);
        WorkflowRuntime.runWorkflowForExtraction(false, "", "", "", "", null, null, null, null, null, false, 0L);

        Map<String, Object> snap1 = SyncRuntime.captureRuntimeSnapshot(Map.of("a", 1), Map.of(), Map.of(), wRun, Map.of(), Map.of(), 1L);
        Map<String, Object> snap2 = SyncRuntime.captureRuntimeSnapshot(Map.of("a", 2), Map.of(), Map.of(), wRun, Map.of(), Map.of(), 2L);
        Map<String, Object> delta = SyncRuntime.buildRuntimeDelta(snap1, snap2, 2L);
        SyncRuntime.detectRuntimeDrift(snap1, snap2);
        SyncRuntime.diffRuntimeState(snap1, snap2);
        SyncRuntime.trackRuntimeMutations(List.of(Map.of("path", "/a", "value", 2)), 2L);
        SyncRuntime.mergeRuntimeRealities(List.of(snap1, snap2));
        Map<String, Object> conv = SyncRuntime.convergeRuntimeState(List.of(snap1, snap2));
        SyncRuntime.synchronizeRuntime(List.of(snap1, snap2), 2L);
        SyncRuntime.replicateRuntimeReality(snap1, List.of("w1", "w2"));
        SyncRuntime.federateRuntimeRealities(List.of("w1"), snap1, Map.of(), Map.of(), Map.of());
        SyncRuntime.alignRuntimeLayers(snap1, Map.of(), Map.of(), wRun);
        SyncRuntime.maintainRuntimeContinuity(Map.of("id", "s1"), Map.of("ua", "test"), wRun, Map.of(), Map.of());
        Map<String, Object> hist = SyncRuntime.buildRuntimeHistory(List.of(delta), List.of(wRun));
        SyncRuntime.buildSyncTimeline(hist);
        SyncRuntime.buildRuntimeStateGraph(snap1, delta, conv);
        SyncRuntime.verifyRuntimeConsistency(hist, conv, Map.of("equivalent", true));
        Map<String, Object> sIr = SyncRuntime.compileSynchronizationRuntimeIr(conv);
        SyncRuntime.synchronizationRuntimeIrToGraph(sIr);
        Map<String, Object> sMem = SyncRuntime.rememberSyncRuntime(Map.of(), Map.of("tick", 2));
        SyncRuntime.replaySynchronizedRuntime(sMem);
        String syncPath = tmp.resolve("sync.kaalka").toString();
        SyncRuntime.saveSyncMemory(syncPath, sMem, "k");
        SyncRuntime.loadSyncMemory(syncPath, "k");
        SyncRuntime.runSynchronizedRuntime(2L, snap1, Map.of(), Map.of(), wRun, Map.of(), Map.of(), Map.of(), Map.of(), sMem, List.of("w1"));
        SyncRuntime.runSyncForExtraction(true, syncPath, "k", 2L, snap1, Map.of(), Map.of(), wRun, Map.of(), Map.of(), Map.of(), Map.of(), true);
        SyncRuntime.runSyncForExtraction(false, "", "", 0L, null, null, null, null, null, null, null, null, false);

        List<Object> muts = EvolutionRuntime.buildRuntimeMutations(Map.of("selector", "#a"), wRun, Map.of(), conv);
        List<Object> lin = EvolutionRuntime.buildRuntimeLineage("ev1", muts, "ev0");
        EvolutionRuntime.evolveSelectorRuntime(Map.of("sel", "#a"), Map.of("healed", List.of("#b")));
        Map<String, Object> evo = EvolutionRuntime.buildRuntimeEvolution(muts, lin);
        EvolutionRuntime.evolveWorkflowRuntime(plan, exec, List.of(evo));
        EvolutionRuntime.evolveSemanticRuntime(Map.of(), List.of(evo));
        EvolutionRuntime.evolveRuntimeTopology(List.of("w1"), conv, Map.of());
        Map<String, Object> strat = EvolutionRuntime.buildRuntimeStrategy(Map.of("score", 0.9));
        List<Object> rep = List.of(EvolutionRuntime.repairRuntimeFailures(List.of(Map.of("error", "timeout")), Map.of()));
        EvolutionRuntime.evolveRecoveryOrder(rep);
        Map<String, Object> opt = EvolutionRuntime.optimizeRuntimeExecution(3L, 2L, 1L);
        EvolutionRuntime.adaptRuntimeStrategy(strat, opt);
        Map<String, Object> pol = EvolutionRuntime.buildRuntimePolicy();
        EvolutionRuntime.enforceRuntimePolicy(pol, muts, rep, 3L);
        EvolutionRuntime.buildRuntimePatterns(Map.of(), List.of(wRun), Map.of(), List.of(conv));
        EvolutionRuntime.convergeRuntimeEvolution(List.of(evo));
        EvolutionRuntime.diffEvolutionRuntime(evo, Map.of("mutations", muts));
        EvolutionRuntime.buildRuntimeEvolutionGraph(evo, Map.of(), opt);
        Map<String, Object> eIr = EvolutionRuntime.compileEvolutionRuntimeIr(evo);
        EvolutionRuntime.evolutionRuntimeIrToGraph(eIr);
        Map<String, Object> eMem = EvolutionRuntime.rememberEvolutionRuntime(Map.of(), evo);
        String evPath = tmp.resolve("evo.kaalka").toString();
        EvolutionRuntime.saveEvolutionRuntime(evPath, eMem, "k");
        EvolutionRuntime.loadEvolutionRuntime(evPath, "k");
        EvolutionRuntime.runEvolutionRuntime(eMem, wRun, Map.of(), conv, Map.of(), List.of(), eMem, 1L);
        EvolutionRuntime.runEvolutionForExtraction(true, evPath, "k", eMem, wRun, Map.of(), conv, Map.of(), List.of(), 1L, true);
        assertNotNull(EvolutionRuntime.runEvolutionForExtraction(false, "", "", null, null, null, null, null, List.of(), 0L, false));
    }
}
