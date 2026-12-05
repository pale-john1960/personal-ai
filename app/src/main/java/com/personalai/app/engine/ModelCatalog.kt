package com.personalai.app.engine

import com.personalai.app.domain.ModelCapabilities

/**
 * Starter-model catalog for the built-in downloader. All entries are real
 * `.litertlm` files hosted by `litert-community` on Hugging Face — URLs and
 * sizes verified against the HF API. Models are downloaded at runtime under
 * their own licenses (users accept them where they obtain them); nothing is
 * bundled with the APK.
 */
data class CatalogModel(
    val id: String,
    val name: String,
    val file: String,
    val url: String,
    val sizeBytes: Long,
    val blurb: String,
    val recommendedContext: Int,
    val capabilities: ModelCapabilities,
)

object ModelCatalog {
    private const val HF = "https://huggingface.co/litert-community"

    val MODELS: List<CatalogModel> = listOf(
        CatalogModel(
            id = "gemma3-270m",
            name = "Gemma 3 270M",
            file = "gemma3-270m-it-q8.litertlm",
            url = "$HF/gemma-3-270m-it/resolve/main/gemma3-270m-it-q8.litertlm",
            sizeBytes = 303_036_416L, // ~289 MB
            blurb = "Tiny and fast — the easiest way to try real on-device AI. " +
                "Runs comfortably on any phone.",
            recommendedContext = 4096,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "llama32-1b",
            name = "Llama 3.2 1B",
            file = "llama3_2_1b_mixed_int4_gpu.litertlm",
            url = "$HF/Llama-3.2-1B/resolve/main/llama3_2_1b_mixed_int4_gpu.litertlm",
            sizeBytes = 963_541_856L, // ~919 MB
            blurb = "A clear step up in quality. Best on a mid-range or newer phone.",
            recommendedContext = 4096,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "qwen25-15b",
            name = "Qwen 2.5 1.5B",
            file = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            url = "$HF/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            sizeBytes = 1_596_001_664L, // ~1.5 GB
            blurb = "Strong general chat with a 4K context window.",
            recommendedContext = 4096,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "gemma4-e2b",
            name = "Gemma 4 E2B",
            file = "gemma-4-E2B-it.litertlm",
            url = "$HF/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
            sizeBytes = 2_587_841_536L, // ~2.5 GB
            blurb = "Google's recommended starter — multimodal and tool-capable. " +
                "Needs a strong phone (6 GB+ RAM).",
            recommendedContext = 8192,
            capabilities = ModelCapabilities(
                text = true, visionInput = true, speechInput = true, tools = true,
            ),
        ),
    )

    fun byId(id: String): CatalogModel? = MODELS.firstOrNull { it.id == id }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.1f GB".format(bytes / 1e9)
        else -> "${bytes / (1L shl 20)} MB"
    }
}
