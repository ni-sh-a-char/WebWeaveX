package io.webweavex.runtime

data class UniversalOutput(
    val data: Map<String, Any>,
    val fingerprint: String,
    val version: String = "3.1.0",
    val metadata: Map<String, Any> = emptyMap()
) {
    val pipelineHash: String get() = fingerprint

    @Suppress("UNCHECKED_CAST")
    val nodes: List<Map<String, Any>>
        get() = (data["nodes"] as? List<Map<String, Any>>) ?: emptyList()

    @Suppress("UNCHECKED_CAST")
    val edges: List<Map<String, Any>>
        get() = (data["edges"] as? List<Map<String, Any>>) ?: emptyList()

    fun isValid(): Boolean = data.isNotEmpty() && fingerprint.isNotEmpty()
}
