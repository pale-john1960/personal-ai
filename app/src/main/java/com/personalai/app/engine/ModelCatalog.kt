package com.personalai.app.engine

import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.ModelFormat

/**
 * Starter-model catalog for the built-in downloader — two families:
 *
 * - **LiteRT-LM** (`.litertlm`, [ModelFormat.LITERT]) files hosted by
 *   `litert-community` on Hugging Face; GPU-capable, Google's mobile runtime.
 * - **GGUF** (`.gguf`, [ModelFormat.GGUF]) files from the model vendors and
 *   ggml-org / unsloth mirrors, run by llama.cpp on the CPU — the same files
 *   every desktop llama.cpp user runs.
 *
 * Every URL and size was verified against the Hugging Face API. Each entry
 * carries tuned defaults (context, sampler, history depth, backend) so
 * models work sensibly out of the box; everything stays editable per model
 * in Model Manager. Models download at runtime under their own licenses;
 * nothing is bundled with the APK.
 */
data class CatalogModel(
    val id: String,
    val name: String,
    val file: String,
    val url: String,
    val sizeBytes: Long,
    val blurb: String,
    /** Backend this file is built for — CPU files produce garbage on GPU. */
    val backend: String,
    val contextSize: Int,
    val temperature: Double,
    val topK: Int,
    val historyTurns: Int,
    val capabilities: ModelCapabilities,
    /** Container format — decides which on-device engine runs the file. */
    val format: ModelFormat = ModelFormat.LITERT,
    /** Free-text note shown on the download card (license family, needs). */
    val note: String = "",
)

object ModelCatalog {
    private const val HF = "https://huggingface.co/litert-community"

    val MODELS: List<CatalogModel> = listOf(
        CatalogModel(
            id = "gemma3-270m",
            name = "Gemma 3 270M",
            file = "gemma3-270m-it-q8.litertlm",
            url = "$HF/gemma-3-270m-it/resolve/main/gemma3-270m-it-q8.litertlm",
            sizeBytes = 303_036_416L,
            blurb = "Tiny and fast — the easiest first taste of real on-device AI. " +
                "Fine for short chats; too small for long stories.",
            backend = "CPU",
            contextSize = 2048,
            temperature = 0.7,
            topK = 40,
            historyTurns = 6,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "smollm2-360m",
            name = "SmolLM2 360M",
            file = "SmolLM2_360M_instruct.litertlm",
            url = "$HF/SmolLM2-360M-Instruct/resolve/main/SmolLM2_360M_instruct.litertlm",
            sizeBytes = 373_293_056L,
            blurb = "Hugging Face's ultra-tiny chat model — snappy on any phone.",
            backend = "CPU",
            contextSize = 2048,
            temperature = 0.7,
            topK = 40,
            historyTurns = 6,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "functiongemma-270m",
            name = "FunctionGemma 270M (tools)",
            file = "mobile_actions_q8_ekv1024.litertlm",
            url = "$HF/functiongemma-270m-ft-mobile-actions/resolve/main/mobile_actions_q8_ekv1024.litertlm",
            sizeBytes = 288_358_400L,
            blurb = "Google's tiny tool-calling model — trained for on-device actions.",
            backend = "CPU",
            contextSize = 1024,
            temperature = 0.3,
            topK = 20,
            historyTurns = 4,
            capabilities = ModelCapabilities(text = true, tools = true),
        ),
        CatalogModel(
            id = "llama32-1b",
            name = "Llama 3.2 1B",
            file = "llama3_2_1b_mixed_int4_gpu.litertlm",
            url = "$HF/Llama-3.2-1B/resolve/main/llama3_2_1b_mixed_int4_gpu.litertlm",
            sizeBytes = 963_541_856L,
            blurb = "Meta's fast lightweight chat model — a clear step up in quality.",
            backend = "GPU",
            contextSize = 4096,
            temperature = 0.8,
            topK = 40,
            historyTurns = 10,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "qwen25-15b",
            name = "Qwen 2.5 1.5B",
            file = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            url = "$HF/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            sizeBytes = 1_596_001_664L,
            blurb = "Balanced coding, math and multilingual chat (incl. Persian).",
            backend = "GPU",
            contextSize = 4096,
            temperature = 0.7,
            topK = 40,
            historyTurns = 10,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "deepseek-r1-15b",
            name = "DeepSeek R1 1.5B (reasoning)",
            file = "DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm",
            url = "$HF/DeepSeek-R1-Distill-Qwen-1.5B/resolve/main/DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm",
            sizeBytes = 1_833_781_248L,
            blurb = "Step-by-step reasoning distillation — thinks out loud, great for logic.",
            backend = "GPU",
            contextSize = 4096,
            temperature = 0.6,
            topK = 40,
            historyTurns = 8,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "llama32-3b",
            name = "Llama 3.2 3B ⭐ stories",
            file = "llama3_2_3b_mixed_int4_gpu.litertlm",
            url = "$HF/Llama-3.2-3B/resolve/main/llama3_2_3b_mixed_int4_gpu.litertlm",
            sizeBytes = 2_206_179_328L,
            blurb = "Best non-Google storyteller — punchy prose and fast pacing for " +
                "adventure games. Needs a mid-range+ phone.",
            backend = "GPU",
            contextSize = 4096,
            temperature = 0.9,
            topK = 40,
            historyTurns = 12,
            capabilities = ModelCapabilities(text = true),
        ),
        CatalogModel(
            id = "gemma4-e2b",
            name = "Gemma 4 E2B ⭐ all-rounder",
            file = "gemma-4-E2B-it.litertlm",
            url = "$HF/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
            sizeBytes = 2_587_841_536L,
            blurb = "Google's recommended mobile model — sees images, hears audio, " +
                "calls tools. Needs a strong phone (6 GB+ RAM).",
            backend = "GPU",
            contextSize = 8192,
            temperature = 0.8,
            topK = 40,
            historyTurns = 12,
            capabilities = ModelCapabilities(
                text = true, visionInput = true, speechInput = true, tools = true,
            ),
        ),
        CatalogModel(
            id = "gemma4-e4b",
            name = "Gemma 4 E4B ⭐ storyteller",
            file = "gemma-4-E4B-it.litertlm",
            url = "$HF/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm",
            sizeBytes = 3_660_110_848L,
            blurb = "The best overall storyteller — keeps inventory, NPC names and " +
                "plot twists across long turns. Flagship phones / tablets.",
            backend = "GPU",
            contextSize = 8192,
            temperature = 0.85,
            topK = 40,
            historyTurns = 14,
            capabilities = ModelCapabilities(
                text = true, visionInput = true, speechInput = true, tools = true,
            ),
        ),
        CatalogModel(
            id = "phi4-mini",
            name = "Phi-4 mini",
            file = "Phi-4-mini-instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            url = "$HF/Phi-4-mini-instruct/resolve/main/Phi-4-mini-instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            sizeBytes = 3_909_199_872L,
            blurb = "Microsoft's compact reasoner — strong at logic and structured answers.",
            backend = "GPU",
            contextSize = 4096,
            temperature = 0.6,
            topK = 40,
            historyTurns = 10,
            capabilities = ModelCapabilities(text = true),
        ),
    )

    /** Verified GGUF starter models (llama.cpp, CPU). Q4_K_M is the
     *  quality/memory sweet spot recommended for phones. */
    val GGUF_MODELS: List<CatalogModel> = listOf(
        CatalogModel(
            id = "gguf-gemma3-270m",
            name = "Gemma 3 270M (GGUF)",
            file = "gemma-3-270m-it-Q8_0.gguf",
            url = "https://huggingface.co/ggml-org/gemma-3-270m-it-GGUF/resolve/main/gemma-3-270m-it-Q8_0.gguf",
            sizeBytes = 291_545_600L,
            blurb = "Tiny and fast — the easiest first GGUF. Fine for short chats; " +
                "too small for long stories.",
            backend = "CPU",
            contextSize = 2048,
            temperature = 0.7,
            topK = 40,
            historyTurns = 6,
            capabilities = ModelCapabilities(text = true),
            format = ModelFormat.GGUF,
            note = "Gemma Terms of Use",
        ),
        CatalogModel(
            id = "gguf-qwen25-05b",
            name = "Qwen2.5 0.5B Instruct (GGUF)",
            file = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            url = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            sizeBytes = 491_400_032L,
            blurb = "Snappy multilingual chat model (incl. Persian) — the smallest " +
                "model that still writes sensible paragraphs.",
            backend = "CPU",
            contextSize = 4096,
            temperature = 0.7,
            topK = 40,
            historyTurns = 8,
            capabilities = ModelCapabilities(text = true),
            format = ModelFormat.GGUF,
            note = "Apache 2.0",
        ),
        CatalogModel(
            id = "gguf-gemma3-1b",
            name = "Gemma 3 1B IT (GGUF) ⭐",
            file = "gemma-3-1b-it-Q4_K_M.gguf",
            url = "https://huggingface.co/ggml-org/gemma-3-1b-it-GGUF/resolve/main/gemma-3-1b-it-Q4_K_M.gguf",
            sizeBytes = 806_058_240L,
            blurb = "Google's mobile-tuned 1B model in GGUF form — clear, friendly " +
                "answers on any phone.",
            backend = "CPU",
            contextSize = 4096,
            temperature = 0.8,
            topK = 40,
            historyTurns = 10,
            capabilities = ModelCapabilities(text = true),
            format = ModelFormat.GGUF,
            note = "Gemma Terms of Use",
        ),
        CatalogModel(
            id = "gguf-llama32-1b",
            name = "Llama 3.2 1B Instruct (GGUF)",
            file = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            sizeBytes = 807_694_368L,
            blurb = "Meta's lightweight chat model — a clear step up in quality.",
            backend = "CPU",
            contextSize = 4096,
            temperature = 0.8,
            topK = 40,
            historyTurns = 10,
            capabilities = ModelCapabilities(text = true),
            format = ModelFormat.GGUF,
            note = "Llama Community License",
        ),
        CatalogModel(
            id = "gguf-qwen25-15b",
            name = "Qwen2.5 1.5B Instruct (GGUF)",
            file = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            url = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
            sizeBytes = 1_117_320_736L,
            blurb = "Balanced coding, math and multilingual chat (incl. Persian). " +
                "Needs a mid-range+ phone.",
            backend = "CPU",
            contextSize = 4096,
            temperature = 0.7,
            topK = 40,
            historyTurns = 10,
            capabilities = ModelCapabilities(text = true),
            format = ModelFormat.GGUF,
            note = "Apache 2.0",
        ),
        CatalogModel(
            id = "gguf-llama32-3b",
            name = "Llama 3.2 3B Instruct (GGUF) ⭐ stories",
            file = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            url = "https://huggingface.co/unsloth/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            sizeBytes = 2_019_377_600L,
            blurb = "The best GGUF storyteller here — punchy prose and fast pacing " +
                "for adventure games. 6 GB+ RAM recommended.",
            backend = "CPU",
            contextSize = 4096,
            temperature = 0.9,
            topK = 40,
            historyTurns = 12,
            capabilities = ModelCapabilities(text = true),
            format = ModelFormat.GGUF,
            note = "Llama Community License",
        ),
    )

    fun byId(id: String): CatalogModel? =
        MODELS.firstOrNull { it.id == id } ?: GGUF_MODELS.firstOrNull { it.id == id }

    fun byFileName(fileName: String): CatalogModel? =
        MODELS.firstOrNull { it.file == fileName } ?: GGUF_MODELS.firstOrNull { it.file == fileName }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.1f GB".format(bytes / 1e9)
        else -> "${bytes / (1L shl 20)} MB"
    }
}
