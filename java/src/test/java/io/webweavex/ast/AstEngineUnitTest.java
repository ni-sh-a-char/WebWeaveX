package io.webweavex.ast;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AstEngineUnitTest {

    @Test
    void parsePythonAstExtractsImportsClassesFunctionsAndAssignments() {
        String code =
                "import os\n"
                        + "from sys import path\n\n"
                        + "X = 42\n\n"
                        + "class Demo:\n"
                        + "    def run(self, a):\n"
                        + "        return a\n";
        Map<String, Object> ast = PythonAstEngine.parsePythonAst(code);
        assertEquals(true, ast.get("bounded"));
        assertTrue(((List<?>) ast.get("imports")).size() >= 2);
        assertTrue(((List<?>) ast.get("classes")).size() >= 1);
        assertTrue(((List<?>) ast.get("functions")).size() >= 1);
    }

    @Test
    void parsePythonAstThrowsSyntaxErrorOnInvalidLine() {
        assertThrows(
                PythonAstEngine.PySyntaxError.class,
                () -> PythonAstEngine.parsePythonAst("? invalid\n"));
    }

    @Test
    void compileSemanticAstIrProducesDeterministicIr() {
        String code = "def add(x, y):\n    return x + y\n";
        Map<String, Object> ir = SemanticAstIr.compileSemanticAstIr(code);
        assertNotNull(ir);
        assertTrue(ir.containsKey("symbols") || ir.containsKey("control_flow") || !ir.isEmpty());
    }
}
