package com.personalai.app.engine

import com.personalai.app.domain.ModelFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModelFormatDetectorTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `extension decides when nothing is read from disk`() {
        assertEquals(ModelFormat.GGUF, ModelFormatDetector.fromPath("/sdcard/models/qwen.Q4_K_M.gguf"))
        assertEquals(ModelFormat.GGUF, ModelFormatDetector.fromPath("/sdcard/MODEL.GGUF"))
        assertEquals(ModelFormat.LITERT, ModelFormatDetector.fromPath("/data/model.litertlm"))
        assertEquals(ModelFormat.LITERT, ModelFormatDetector.fromPath("/data/model.task"))
        assertNull(ModelFormatDetector.fromPath("/data/model.bin"))
        assertNull(ModelFormatDetector.fromPath(""))
    }

    @Test
    fun `magic bytes win over the extension`() {
        val renamed = tmp.newFile("looks-like-litert.litertlm")
        renamed.writeBytes("GGUF\u0003".toByteArray(Charsets.ISO_8859_1))
        assertEquals(ModelFormat.GGUF, ModelFormatDetector.detect(renamed))

        val zip = tmp.newFile("looks-like-gguf.gguf")
        zip.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
        assertEquals(ModelFormat.LITERT, ModelFormatDetector.detect(zip))
    }

    @Test
    fun `unknown header falls back to the extension`() {
        val f = tmp.newFile("mystery.gguf")
        f.writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04))
        assertEquals(ModelFormat.GGUF, ModelFormatDetector.detect(f))

        val g = tmp.newFile("mystery.bin")
        g.writeBytes(byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04))
        assertNull(ModelFormatDetector.detect(g))
    }

    @Test
    fun `tiny or missing files are not detected`() {
        assertNull(ModelFormatDetector.detect(tmp.newFile("tiny.gguf").apply { writeText("GG") }))
        assertNull(ModelFormatDetector.detect(tmp.newFile("empty.litertlm")))
        assertNull(ModelFormatDetector.detect(java.io.File(tmp.root, "does-not-exist.gguf")))
    }

    @Test
    fun `helpers for import naming`() {
        assertEquals(".gguf", ModelFormatDetector.extensionFor(ModelFormat.GGUF))
        assertEquals(".litertlm", ModelFormatDetector.extensionFor(ModelFormat.LITERT))
        assertEquals("model.Q4_K_M", ModelFormatDetector.stripKnownExtension("model.Q4_K_M.gguf"))
        assertEquals("model", ModelFormatDetector.stripKnownExtension("model.litertlm"))
        assertEquals("model.v2", ModelFormatDetector.stripKnownExtension("model.v2"))
    }
}
