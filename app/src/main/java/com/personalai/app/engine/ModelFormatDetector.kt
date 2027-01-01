package com.personalai.app.engine

import com.personalai.app.domain.ModelFormat
import java.io.File
import java.io.RandomAccessFile

/** Decides which on-device engine a local model file needs.
 *
 *  The file's magic bytes come first, the extension second, so a renamed
 *  file still loads with the right engine:
 *  - `GGUF` (0x47 0x47 0x55 0x46) → [ModelFormat.GGUF] (llama.cpp)
 *  - a ZIP local-header `PK\x03\x04` → [ModelFormat.LITERT] (LiteRT-LM
 *    containers are ZIP archives holding the `.tflite` graph + tokenizer)
 *  Pure JVM (java.io only) so the decision is unit-testable. */
object ModelFormatDetector {
    const val GGUF_MAGIC = "GGUF"

    private val GGUF_EXTENSIONS = listOf(".gguf")
    private val LITERT_EXTENSIONS = listOf(".litertlm", ".task")

    val SUPPORTED_EXTENSIONS: List<String> = GGUF_EXTENSIONS + LITERT_EXTENSIONS

    /** Extension-based guess without touching the file (for live UI hints
     *  while the user types a path). */
    fun fromPath(path: String): ModelFormat? {
        val lower = path.trim().lowercase()
        return when {
            GGUF_EXTENSIONS.any { lower.endsWith(it) } -> ModelFormat.GGUF
            LITERT_EXTENSIONS.any { lower.endsWith(it) } -> ModelFormat.LITERT
            else -> null
        }
    }

    /** Authoritative detection: magic bytes first, then the extension. */
    fun detect(file: File): ModelFormat? {
        // Shorter than any supported header: cannot be a valid model.
        if (!file.isFile || file.length() < 4) return null
        readMagic(file)?.let { magic -> fromMagic(magic)?.let { return it } }
        return fromPath(file.name)
    }

    fun fromMagic(header: String): ModelFormat? = when {
        header.startsWith(GGUF_MAGIC) -> ModelFormat.GGUF
        header.startsWith("PK\u0003\u0004") -> ModelFormat.LITERT
        else -> null
    }

    fun extensionFor(format: ModelFormat): String = when (format) {
        ModelFormat.GGUF -> ".gguf"
        ModelFormat.LITERT -> ".litertlm"
    }

    /** A safe base name for an imported model ("model.Q4_K_M" → "model"). */
    fun stripKnownExtension(name: String): String {
        var result = name
        SUPPORTED_EXTENSIONS.forEach { ext ->
            if (result.lowercase().endsWith(ext)) result = result.dropLast(ext.length)
        }
        return result
    }

    /** The first bytes of [file] as an ISO-8859-1 string (byte-preserving), or
     *  null when the file cannot be read or is shorter than 4 bytes. */
    fun readMagic(file: File, length: Int = 4): String? = runCatching {
        if (!file.isFile || file.length() < length) return null
        RandomAccessFile(file, "r").use { raf ->
            val buffer = ByteArray(length)
            val read = raf.read(buffer)
            if (read < length) null else String(buffer, 0, read, Charsets.ISO_8859_1)
        }
    }.getOrNull()
}
