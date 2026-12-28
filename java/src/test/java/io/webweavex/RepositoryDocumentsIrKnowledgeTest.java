package io.webweavex;

import static org.junit.jupiter.api.Assertions.*;

import io.webweavex.documents.DocumentRuntime;
import io.webweavex.documents.DocumentSemanticIr;
import io.webweavex.ir.*;
import io.webweavex.knowledge.*;
import io.webweavex.multimodal.MultimodalRuntime;
import io.webweavex.query.GraphQuery;
import io.webweavex.query.OntologyQuery;
import io.webweavex.query.TopologyReasoning;
import io.webweavex.repository.ParserEngines;
import io.webweavex.repository.RepositoryIr;
import io.webweavex.repository.RepositoryQuery;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepositoryDocumentsIrKnowledgeTest {

    @Test
    void repositoryParsersAndIrExerciseAllMethods() {
        String pyCode = "import os\nfrom fastapi import FastAPI\n@app.get('/items')\ndef get_items(x):\n    return x\n";
        ParserEngines.enforceBudget(pyCode);
        ParserEngines.enforceBudget("x".repeat(60000));
        ParserEngines.recoverSyntax("def f(:\n  pass", "python");
        ParserEngines.recoverSyntax("function x() {", "javascript");
        Map<String, Object> syms = ParserEngines.resolveSymbols(pyCode, "python");
        ParserEngines.resolveSymbols("class Main { void run() {} }", "java");
        ParserEngines.buildCallGraph(pyCode, "python");
        Map<String, Object> deps = ParserEngines.resolveDependencies(pyCode, "app.py");
        Map<String, Object> imps = ParserEngines.resolveImports(syms, "app.py");
        ParserEngines.resolveRuntime((List<Object>) deps.getOrDefault("dependencies", List.of("fastapi")), (List<Object>) imps.getOrDefault("imports", List.of("os")));
        ParserEngines.resolveFrameworks(List.of("fastapi"), List.of("fastapi"), List.of("@app.get"));
        ParserEngines.resolveApiSurface(pyCode, "python");
        Map<String, Object> parsed = Map.of("symbols", syms, "calls", List.of(), "imports", List.of("os"));
        ParserEngines.buildSemanticGraph(parsed);
        ParserEngines.requireParserEvidence(parsed);

        String jsCode = "import fs from 'node:fs';\nexport function getItems(x) { return x; }\n";
        Map<String, Object> repoIr = RepositoryIr.compileRepositoryIr(jsCode, "app.js", List.of(Map.of("path", "app.js", "content", jsCode)), Map.of("paths", Map.of("/items", Map.of())));
        Map<String, Object> repo = RepositoryIr.compileRepository(jsCode, "app.js", List.of(Map.of("path", "app.js", "content", jsCode)));
        RepositoryIr.querySemanticsRepository(jsCode, "app.js", "getItems");
        RepositoryIr.reasonSemanticallyRuntime(jsCode, "app.js");
        assertThrows(UnsupportedOperationException.class, () -> RepositoryIr.compileRepositoryIr(pyCode, "app.py", List.of(), Map.of()));
        assertNotNull(RepositoryQuery.queryRepository(repoIr, ""));
        assertNotNull(RepositoryQuery.queryRepository(Map.of("content", Map.of("repository", Map.of("symbols", List.of("a")))), "symbols"));
        assertNotNull(repo);
    }

    @Test
    void documentRuntimeAndSemanticIrExerciseAllMethods() {
        String text = "# Overview\nBecause latency is high, caching improves throughput. Therefore, Step 1: Configure Redis.\n\n## Architecture\nFirst initialize the worker. Next connect to storage. This ensures reliability.\nHowever, uncached reads degrade.\n";
        DocumentRuntime.extractDocumentRuntime(text, List.of(Map.of("title", "Slide 1", "text", "Title")), Map.of("Sheet1", List.of(List.of("A", "B"))));
        DocumentSemanticIr.extractRhetoricalStructure(text);
        DocumentSemanticIr.assignSemanticRoles(text);
        DocumentSemanticIr.parseRhetoricalStructure(text);
        DocumentSemanticIr.reconstructArgumentDependencies(List.of(Map.of("claim", "c1", "support", "s1")));
        DocumentSemanticIr.buildArgumentDependencies(text);
        DocumentSemanticIr.buildArgumentGraph(text);
        DocumentSemanticIr.parseSemanticDiscourse(text);
        DocumentSemanticIr.modelConceptTransitions(text);
        DocumentSemanticIr.modelSemanticTransitions(text);
        DocumentSemanticIr.modelConceptProgression(text);
        DocumentSemanticIr.extractHeadings(text);
        DocumentSemanticIr.extractSections(text);
        DocumentSemanticIr.extractInstructionalFlow(text);
        DocumentSemanticIr.analyzeInstructionalSemantics(text);
        DocumentSemanticIr.extractTutorialFlow(text);
        DocumentSemanticIr.reconstructTutorialDependencies(text);
        DocumentSemanticIr.inferTutorialPrerequisites(text);
        DocumentSemanticIr.resolveCoreferences(text);
        DocumentSemanticIr.buildCoreferenceGraph(text);
        DocumentSemanticIr.buildDocumentDependencyGraph(text);
        DocumentSemanticIr.buildDocumentSemanticIr(text);
        DocumentSemanticIr.compileDocumentIr(text);
        assertNotNull(DocumentSemanticIr.queryDocuments(text));
        assertNotNull(DocumentSemanticIr.queryDocuments(""));
    }

    @Test
    void multimodalIrKnowledgeAndQueryExerciseAllMethods(@TempDir Path tmp) throws Exception {
        Path png = tmp.resolve("sample.png");
        Files.write(png, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        Path txt = tmp.resolve("notes.txt");
        Files.writeString(txt, "Header\nRow1 | Val1\nName: Alice\nChart: Bar\nButton: Save");

        assertEquals("image", MultimodalRuntime.detectInputType(png.toString()));
        MultimodalRuntime.detectInputType(tmp.resolve("doc.pdf").toString());
        MultimodalRuntime.detectInputType(txt.toString());
        Map<String, Object> ocr = MultimodalRuntime.extractOcr(png.toString());
        MultimodalRuntime.extractOcr(txt.toString());
        Map<String, Object> blocks = MultimodalRuntime.detectLayoutBlocks((List<Object>) ocr.getOrDefault("regions", List.of(Map.of("text", "Save", "type", "button"))));
        Map<String, Object> tables = MultimodalRuntime.extractTables(blocks);
        Map<String, Object> forms = MultimodalRuntime.extractForms(blocks);
        Map<String, Object> charts = MultimodalRuntime.detectCharts(blocks);
        Map<String, Object> ui = MultimodalRuntime.detectUiComponents(blocks);
        MultimodalRuntime.compileMultimodalIr(blocks, tables, forms, charts, ui);
        MultimodalRuntime.extractMultimodal(txt.toString());
        MultimodalRuntime.ingestInput(txt.toString());

        IrBase.emptyConfidence();
        IrBase.emptyLineage("extraction");
        KnowledgeIr.emptyKnowledgeIr();
        List<Object> ents = List.of(Map.of("id", "e1", "name", "NodeA"), Map.of("id", "e2", "name", "NodeB"));
        List<Object> edges = List.of(Map.of("source", "NodeA", "target", "NodeB", "relation", "supports"), Map.of("source", "NodeA", "target", "NodeB", "relation", "contradicts"));
        KnowledgeIr.compile(ents, edges);
        MultimodalIr.compile(blocks, tables, forms, charts, ui);
        Map<String, Object> g = Map.of("nodes", ents, "edges", edges);
        SemanticGraphIr.compile(g);
        Map<String, Object> uIr = UnifiedRuntimeIr.compile(Map.of(), g, List.of(), List.of(), Map.of());
        UnifiedRuntimeIr.toGraph(uIr);

        ContradictionLattice.build(List.of(Map.of("a", "fast", "b", "slow", "polarity", -1)));
        OntologyConflict.detect(edges);
        OntologyReconciliation.reconcile(edges);
        OntologyReconciliation.mergeWithEvidence(List.of(Map.of("edges", edges)));
        OntologyReconciliation.stampOntologyLineage(Map.of("source", "a", "target", "b"), "reconcile");
        SemanticIdentity.identityHash("NodeA", "runtime");
        SemanticIdentity.resolve(ents, "runtime");

        GraphQuery.queryGraph(g, "e1");
        GraphQuery.queryNodes(g, "e1");
        GraphQuery.queryEdges(g, "NodeA");
        GraphQuery.queryRuntimeGraph(g, Map.of("node", "e1"));
        OntologyQuery.queryKnowledge(ents, edges);
        assertNotNull(TopologyReasoning.reasonTopology(g));
    }
}
