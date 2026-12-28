package io.webweavex

import io.webweavex.runtime.RuntimeKernel
import io.webweavex.runtime.UniversalInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WebWeaveXFacadeTest {

    @Test
    fun `WebWeaveX extract facade produces valid deterministic output and nodes`() {
        val r1 = WebWeaveX.extract("<html><body><h1>Hello</h1></body></html>")
        val r2 = WebWeaveX.extract("<html><body><h1>Hello</h1></body></html>")
        assertTrue(r1.isValid())
        assertEquals(r1.fingerprint, r2.fingerprint)
        assertEquals(r1.fingerprint, r1.pipelineHash)
        assertEquals(64, r1.fingerprint.length)
        assertTrue(r1.nodes.isNotEmpty())
        assertEquals("html", r1.metadata["input_type"])
        assertEquals("3.1.0", WebWeaveX.VERSION)
    }

    @Test
    fun `RuntimeKernel extract matches Quick Start`() {
        val kernel = RuntimeKernel.create()
        val out = kernel.extract(UniversalInput(source = "https://example.com"))
        assertTrue(out.isValid())
        assertEquals(64, out.fingerprint.length)
    }
}
