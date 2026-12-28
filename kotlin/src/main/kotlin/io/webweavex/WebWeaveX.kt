package io.webweavex

import io.webweavex.extract.ExtractionPipeline
import io.webweavex.extract.ExtractionRequest
import io.webweavex.fingerprint.Fingerprint
import io.webweavex.runtime.RuntimeKernel
import io.webweavex.runtime.UniversalInput
import io.webweavex.runtime.UniversalOutput

/** Top-level entry point matching Quick Start usage across docs. */
object WebWeaveX {

    const val VERSION = "3.1.0"

    @JvmStatic
    fun extract(source: String, options: Map<String, Any> = emptyMap()): UniversalOutput {
        val kernel = RuntimeKernel.create()
        val req = ExtractionRequest(source = source, sourceUrl = source)
        val extracted = ExtractionPipeline.extract(req)
        val inputType = extracted.metadata["input_type"]?.toString() ?: "text"
        val nodes = listOf(
            mapOf<String, Any>(
                "id" to "source",
                "type" to inputType,
                "fingerprint" to extracted.fingerprint
            )
        )
        val payload = linkedMapOf<String, Any>(
            "source" to source,
            "content" to extracted.content,
            "metadata" to extracted.metadata,
            "nodes" to nodes,
            "edges" to emptyList<Any>(),
            "options" to options
        )
        val base = kernel.extract(UniversalInput(source = source, options = options))
        val fp = Fingerprint.compute(payload)
        return UniversalOutput(
            data = payload,
            fingerprint = fp,
            version = base.version,
            metadata = extracted.metadata
        )
    }
}
