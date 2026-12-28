package io.webweavex

import io.webweavex.determinism.CanonicalJson
import io.webweavex.determinism.Py
import io.webweavex.determinism.PyFloat
import io.webweavex.determinism.PyJson
import io.webweavex.extract.JsonExtractor
import io.webweavex.extract.Performance
import io.webweavex.fetch.Crawler
import io.webweavex.fetch.HttpTransport
import io.webweavex.fetch.JavaNetTransport
import io.webweavex.repository.DeterministicTokenizer
import io.webweavex.runtime.*
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.intrinsics.startCoroutineUninterceptedOrReturn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KotlinCoverageBoostTest {

    @Test
    fun `pyJson pyFloat miniJson and py helpers cover branches`() {
        val sample = mapOf(
            "b" to 2,
            "a" to listOf(1, true, false, null, 0.1 + 0.2, -0.0, 1.5e-6, "hi\n\t\"\\🚀"),
            "m" to mapOf("nested" to 42L)
        )
        val ascii = PyJson.dumpsCompactAscii(sample)
        val def = PyJson.dumpsDefaultAscii(sample)
        val uni = PyJson.dumpsCompactUnicode(sample)
        assertTrue(ascii.contains("\\ud83d\\ude80"))
        assertTrue(uni.contains("🚀"))
        assertTrue(def.contains(": "))

        val parsed = parseJson("{\"x\":[1,2.5,1e2,true,false,null,\"a\\nb\\/\\\\\\t\\u0041\"]}") as Map<*, *>
        assertNotNull(parsed["x"])

        assertEquals("0.0", PyFloat.pyFloatRepr(0.0))
        assertEquals("-0.0", PyFloat.pyFloatRepr(-0.0))
        assertEquals("0.30000000000000004", PyFloat.pyFloatRepr(0.1 + 0.2))
        assertEquals("inf", PyFloat.pyFloatRepr(Double.POSITIVE_INFINITY))
        assertEquals("-inf", PyFloat.pyFloatRepr(Double.NEGATIVE_INFINITY))
        assertEquals("nan", PyFloat.pyFloatRepr(Double.NaN))

        assertEquals("None", Py.str(null))
        assertEquals("True", Py.str(true))
        assertEquals("False", Py.str(false))
        assertFalse(Py.truthy(null))
        assertFalse(Py.truthy(""))
        assertFalse(Py.truthy(0))
        assertFalse(Py.truthy(emptyList<Any>()))
        assertFalse(Py.truthy(emptyMap<String, Any>()))
        assertTrue(Py.truthy(1))
        assertNotNull(Py.asMap(mapOf("a" to 1)))
        assertNull(Py.asMap("x"))
        assertNotNull(Py.asList(listOf(1)))
        assertNull(Py.asList("x"))
        assertEquals(1, Py.get(mapOf("a" to 1), "a", 9))
        assertEquals(9, Py.get(null, "a", 9))
        assertNotNull(CanonicalJson.canonicalJsonEncode(sample))
    }

    @Test
    fun `performance runtime data classes clocks tokenizer jsonExtractor and crawler`() {
        assertEquals(true, Performance.parserPool()["deterministic"])
        assertEquals(listOf(""), Performance.budgetedChunks(null))
        assertEquals(3, Performance.budgetedChunks("a".repeat(2050), 1024).size)
        assertEquals(true, Performance.memoryBudget(100L)["ok"])
        assertEquals(false, Performance.memoryBudget(2_000_000_000L)["ok"])
        assertEquals(true, Performance.timeoutGuard(10.0)["ok"])
        assertEquals(false, Performance.timeoutGuard(99_999.0)["ok"])
        assertEquals(5, Performance.lazyExtract("hello")["length"])
        assertEquals(0, Performance.lazyExtract(null)["length"])

        val node = RuntimeNode("n1", "page", mapOf("k" to "v"))
        assertEquals("n1", node.toMap()["id"])
        val edge = RuntimeEdge("n1", "n2", "links")
        assertEquals("n2", edge.toMap()["target"])
        val ctx = RuntimeContext()
        assertEquals("3.1.0", ctx.kernel.version)

        val rc = ReplayClock(listOf(10L, 20L))
        assertEquals(10L, rc.now())
        assertEquals(20L, rc.now())
        assertEquals(20L, rc.now())
        val tc = TestClock(100L)
        tc.advance(50L)
        assertEquals(150L, tc.now())
        tc.set(300L)
        DeterministicClock.setProvider(tc)
        assertEquals(300L, DeterministicClock.now())
        DeterministicClock.reset()

        val toks = DeterministicTokenizer.tokenize("fun main(arg1: String) { val x_1 = 42 }")
        assertTrue(toks.isNotEmpty())
        val extJson = JsonExtractor.extract("{\"key\": \"val\", \"items\": [1, 2]}")
        assertNotNull(extJson["content"])

        val mockTransport = object : HttpTransport {
            override suspend fun fetch(url: String): Map<String, Any> =
                mapOf("ok" to true, "text" to "<a href=\"https://example.com/p2\">Next</a>")
        }
        val crawler = Crawler(mockTransport)
        var crawlRes: Map<String, Any>? = null
        val block: suspend () -> Map<String, Any> = { crawler.crawl("https://example.com", 1) }
        val r = block.startCoroutineUninterceptedOrReturn(object : Continuation<Map<String, Any>> {
            override val context = EmptyCoroutineContext
            override fun resumeWith(result: Result<Map<String, Any>>) {
                crawlRes = result.getOrNull()
            }
        })
        if (r is Map<*, *>) {
            @Suppress("UNCHECKED_CAST")
            crawlRes = r as Map<String, Any>
        }
        assertNotNull(crawlRes)
        assertTrue((crawlRes!!["visited"] as List<*>).contains("https://example.com"))

        val badTransport = JavaNetTransport()
        assertNotNull(badTransport)
    }
}
