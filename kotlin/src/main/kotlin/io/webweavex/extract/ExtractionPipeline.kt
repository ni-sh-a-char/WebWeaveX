package io.webweavex.extract

import io.webweavex.determinism.StableSerialize
import io.webweavex.fingerprint.Fingerprint

object ExtractionPipeline {
    private fun toStringAnyMap(v: Any?): Map<String, Any> {
        val m = v as? Map<*, *> ?: return emptyMap()
        val out = LinkedHashMap<String, Any>(m.size)
        for ((k, value) in m) {
            if (k != null && value != null) out[k.toString()] = value
        }
        return out
    }

    fun extract(request: ExtractionRequest): ExtractionResult {
        val inputType = request.detectInputType()
        val content = when (inputType) {
            "html" -> HtmlExtractor.extract(request.source)
            "markdown" -> MarkdownExtractor.extract(request.source)
            "json" -> JsonExtractor.extract(request.source)
            else -> mapOf("content" to mapOf("text" to request.source), "metadata" to mapOf("format" to inputType))
        }
        val contentMap = toStringAnyMap(content["content"])
        val codeMap = toStringAnyMap(content["code"])
        val metaMap = toStringAnyMap(content["metadata"])
        val rawText = contentMap["text"]?.toString() ?: request.source
        val fp = Fingerprint.compute(content)
        return ExtractionResult(
            content = contentMap,
            code = codeMap,
            metadata = metaMap + mapOf("input_type" to inputType),
            rawText = rawText,
            sourceUrl = request.sourceUrl,
            fingerprint = fp
        )
    }

    fun extractText(text: String, sourceUrl: String = ""): ExtractionResult {
        return extract(ExtractionRequest(source = text, sourceUrl = sourceUrl))
    }
}
