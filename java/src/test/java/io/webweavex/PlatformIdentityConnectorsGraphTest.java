package io.webweavex;

import static org.junit.jupiter.api.Assertions.*;

import io.webweavex.adaptive.ModalRecovery;
import io.webweavex.adaptive.SelectorHealing;
import io.webweavex.application.ApplicationCognitionRuntime;
import io.webweavex.application.ObjectiveExecution;
import io.webweavex.auth.AuthenticationRuntime;
import io.webweavex.connectors.*;
import io.webweavex.crypto.*;
import io.webweavex.determinism.*;
import io.webweavex.examples.RealWorldValidation;
import io.webweavex.fetch.Crawler;
import io.webweavex.fetch.HttpTransport;
import io.webweavex.fetch.JavaNetTransport;
import io.webweavex.graph.*;
import io.webweavex.identity.IdentityRuntime;
import io.webweavex.interaction.*;
import io.webweavex.persistence.FingerprintHex;
import io.webweavex.streaming.StreamPage;
import io.webweavex.streaming.StreamingRuntime;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlatformIdentityConnectorsGraphTest {

    @Test
    void applicationAuthIdentityAndStreamingExerciseAllMethods(@TempDir Path tmp) {
        ApplicationCognitionRuntime.extractUiSemantics();
        ApplicationCognitionRuntime.buildFormRuntime();
        ApplicationCognitionRuntime.buildDashboardRuntime();
        Map<String, Object> nav = ApplicationCognitionRuntime.buildNavigationSemantics("/home", List.of("/", "/login"));
        Map<String, Object> appState = ApplicationCognitionRuntime.buildApplicationState("/home", List.of(), List.of(), List.of(), List.of(), true);
        ApplicationCognitionRuntime.recoverApplicationRuntime(appState);
        List<Object> trans = ApplicationCognitionRuntime.buildApplicationTransitions(List.of(appState, appState));
        Map<String, Object> ag = ApplicationCognitionRuntime.buildActionGraph(List.of(Map.of("action", "click")));
        Map<String, Object> wg = ApplicationCognitionRuntime.buildWorkflowGraph(List.of(appState), trans, List.of());
        ApplicationCognitionRuntime.resolveApplicationIntent("open dashboard");
        Map<String, Object> ident = IdentityRuntime.buildBrowserIdentity("prof-1");
        ApplicationCognitionRuntime.buildApplicationContext("https://example.com", appState, ident);
        Map<String, Object> appMem = ApplicationCognitionRuntime.rememberApplicationRuntime(Map.of(), Map.of("route", "/home"));
        ApplicationCognitionRuntime.runApplicationCognition("https://example.com", List.of(), appMem, "open dashboard", true, ident, Map.of(), List.of(), List.of());
        ObjectiveExecution.buildRuntimeGoal("open dashboard");
        ObjectiveExecution.executeRuntimeObjective("open dashboard", wg, ag, nav, Map.of());

        assertEquals(false, AuthenticationRuntime.authenticateRuntime(Map.of(), Map.of("method", "cookie_injection")).get("authenticated"));
        assertEquals(false, AuthenticationRuntime.authenticateRuntime(null, null).get("authenticated"));

        IdentityRuntime.buildBrowserProfile("p1");
        IdentityRuntime.buildUserAgentRuntime("p1");
        IdentityRuntime.buildPlatformRuntime("p1");
        IdentityRuntime.buildLanguageRuntime("p1");
        IdentityRuntime.buildTimezoneRuntime("p1");
        IdentityRuntime.buildWebglRuntime("p1");
        IdentityRuntime.buildCanvasRuntime("p1");
        IdentityRuntime.buildFontRuntime("p1");
        IdentityRuntime.buildMediaDeviceRuntime("p1");
        IdentityRuntime.buildNavigatorRuntime("p1");
        IdentityRuntime.normalizeBrowserFingerprint(ident);
        IdentityRuntime.computeRuntimeEntropy(ident, ident);
        IdentityRuntime.fingerprintBrowserIdentity(ident);
        String idPath = tmp.resolve("id.kaalka").toString();
        IdentityRuntime.saveBrowserIdentity(idPath, ident, "k");
        IdentityRuntime.loadBrowserIdentity(idPath, "k");

        Map<String, Object> ev1 = StreamingRuntime.makeStreamEvent(1L, "ws", "in", "ping", "c1");
        List<Object> evs = StreamingRuntime.normalizeStreamEvents(List.of(ev1));
        StreamingRuntime.buildStreamTimeline(evs);
        StreamingRuntime.replayStreamEvents(evs);
        StreamingRuntime.extractFilesystemRuntime(tmp.toString(), Map.of("files", List.of("a.txt")));
        StreamingRuntime.extractCicdRuntime("github", Map.of("runs", List.of(Map.of("status", "ok"))));
        Map<String, Object> live = Map.of("events", evs);
        StreamingRuntime.buildLiveTopologyGraph(live);
        Map<String, Object> liveIr = StreamingRuntime.compileLiveRuntimeIr(live);
        StreamingRuntime.liveRuntimeIrToGraph(liveIr);
        Map<String, Object> liveMem = StreamingRuntime.rememberLiveRuntime(Map.of(), live);
        String livePath = tmp.resolve("live.kaalka").toString();
        StreamingRuntime.saveLiveRuntime(livePath, liveMem, "k");
        StreamingRuntime.loadLiveRuntime(livePath, "k");
        StreamingRuntime.runLiveRuntime(Map.of("source", "ws"), live, liveMem, 1L);

        StreamPage page = new StreamPage() {
            @Override public boolean hasTestWebsocketFrames() { return true; }
            @Override public List<Object> testWebsocketFrames() { return List.of(Map.of("payload", "hi")); }
            @Override public boolean hasTestWebsocketConnections() { return true; }
            @Override public List<Object> testWebsocketConnections() { return List.of(Map.of("url", "wss://example.com")); }
            @Override public boolean hasTestDomMutations() { return true; }
            @Override public List<Object> testDomMutations() { return List.of(Map.of("type", "childList")); }
        };
        StreamingRuntime.captureWebsocketFrames(page);
        StreamingRuntime.trackWebsocketConnections(page);
        StreamingRuntime.captureDomMutations(page);
        assertNotNull(StreamingRuntime.captureWebsocketFrames(null));
    }

    @Test
    void connectorsGraphInteractionAdaptiveFetchAndExamplesExerciseAllMethods() {
        Map<String, Object> snap = Map.of("tables", List.of("users"), "endpoints", List.of("/api"), "pods", List.of("p1"));
        ApiConnectors.extractApiRuntime("rest", snap);
        ApiConnectors.extractGraphqlRuntime(snap);
        ApiConnectors.extractGrpcRuntime(snap);
        ContainerConnector.extractContainerRuntime("docker", snap);
        ContainerConnector.extractDockerRuntime(snap);
        DatabaseConnectors.extractDatabaseRuntime("postgres", snap);
        DatabaseConnectors.extractPostgresRuntime(snap);
        DatabaseConnectors.extractMysqlRuntime(snap);
        DatabaseConnectors.extractSqliteRuntime(snap);
        DatabaseConnectors.extractRedisRuntime(snap);
        IdeConnector.extractIdeRuntime("vscode", snap);
        KubernetesConnector.extractKubernetesRuntime(snap);
        StreamConnectors.extractRuntimeStreams(List.of("kafka", "websocket"), snap);
        StreamConnectors.extractKafkaRuntime(snap);
        StreamConnectors.extractWebsocketRuntime(snap);
        TelemetryConnector.extractTelemetryRuntime(List.of("prometheus"), snap);

        Map<String, Object> g = Map.of(
                "nodes", List.of(Map.of("id", "n1", "type", "service"), Map.of("id", "n2", "type", "db")),
                "edges", List.of(Map.of("source", "n1", "target", "n2", "relation", "reads", "confidence", 0.9))
        );
        GraphConsistency.assess(g);
        GraphConsistency.prove(g);
        GraphEntropy.model(g);
        GraphInvariants.check(g);
        GraphReconstruction.reconstructGraph(g);
        GraphReconstruction.reconstructGraph(g, 50, 50);
        RuntimeGraph.normalizeContract(g);
        SemanticEdge.validate(Map.of("source", "n1", "target", "n2", "relation", "reads"));
        SemanticGraphValidator.validate(g);
        TopologyProof.prove(g);

        InteractionReplay.recordInteraction("click", "#btn", Map.of("x", 1), 1L);
        ReplayPage rp = new ReplayPage() {
            @Override public boolean hasClick() { return true; }
            @Override public boolean hasFill() { return true; }
            @Override public boolean hasSelectOption() { return true; }
            @Override public boolean hasHover() { return true; }
            @Override public boolean hasWaitForSelector() { return true; }
        };
        InteractionReplay.replayInteractions(rp, List.of(
                Map.of("action", "click", "selector", "#a"),
                Map.of("action", "fill", "selector", "#b", "value", "hi"),
                Map.of("action", "select", "selector", "#c", "value", "1"),
                Map.of("action", "hover", "selector", "#d"),
                Map.of("action", "wait", "selector", "#e")
        ));
        InteractionGraph.buildInteractionGraph(List.of(Map.of("action", "click", "selector", "#a")));
        InfiniteScroll.extractInfiniteScroll(new ScrollPage() {
            @Override public boolean hasTestDomHash() { return true; }
            @Override public Object testDomHash() { return "h1"; }
            @Override public boolean hasTestHtml() { return true; }
            @Override public String testHtml() { return "<html><p>item</p></html>"; }
            @Override public boolean hasContent() { return true; }
            @Override public String content() { return "<html><p>item</p></html>"; }
        });
        Pagination.extractPaginatedContent(new PageView() {
            @Override public boolean hasTestUrl() { return true; }
            @Override public Object testUrl() { return "https://example.com?p=1"; }
        }, ".next");

        ModalRecovery.recoverModalRuntime("<div id='cookie-accept'>Accept</div>");
        ModalRecovery.recoverModalRuntime("");
        SelectorHealing.healSelector("#submit-btn", List.of(
                Map.of("tag", "button", "text", "submit btn", "attrs", Map.of("id", "submit-btn", "aria-label", "Submit"))
        ));
        SelectorHealing.healSelector(".missing", List.of());

        HttpTransport mockTransport = new HttpTransport() {
            @Override
            public Map<String, Object> fetchSync(String url) {
                return Map.of("ok", true, "text", "<a href=\"https://example.com/2\">next</a>");
            }
            @Override
            public java.util.concurrent.CompletableFuture<Map<String, Object>> fetchAsync(String url) {
                return java.util.concurrent.CompletableFuture.completedFuture(fetchSync(url));
            }
        };
        Crawler crawler = new Crawler(mockTransport);
        assertTrue(((List<?>) crawler.crawl("https://example.com").get("visited")).contains("https://example.com"));
        JavaNetTransport jnt = new JavaNetTransport();
        assertNotNull(jnt.fetchSync("http://127.0.0.1:1"));

        RealWorldValidation.main(new String[0]);

        PyJson.dumpsDefaultAscii(Map.of("a", 1));
        PyJson.dumpsCompactUnicode(Map.of("k", "🚀"));
        PyJsonParse.loads("{\"x\":[true,false,null,1.5,\"\\u0041\"]}");
        PyRound.round(3.14159, 2);
        PyText.splitlines("a\nb\r\nc");
        PyText.strip("  abc  ");
        PyText.lstrip("xxabc", "x");
        FingerprintHex.fingerprint(Map.of("a", 1));
        FingerprintHex.hexFingerprint(Map.of("a", 1), "tok");
        FingerprintHex.kaalkaEncryptBytes("hi".getBytes(StandardCharsets.UTF_8), "tok".getBytes(StandardCharsets.UTF_8));
        FingerprintHex.dumpsDeterministic(Map.of("b", 2, "a", 1));
        assertNotNull(GlobalRuntimeFingerprint.compute(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), "seal"));
    }
}
