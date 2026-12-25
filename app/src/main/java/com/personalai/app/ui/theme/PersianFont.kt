package com.personalai.app.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Vazirmatn — the open-source (SIL OFL 1.1) Persian typeface by Saber
 * Rastikerdar, downloaded at runtime the first time a right-to-left
 * language is used, then cached in filesDir/fonts. The app stays
 * completely usable with the system font until (and even if) the download
 * never happens — Vazirmatn is an upgrade, never a dependency.
 *
 * Why a runtime download instead of bundling: the current release pipeline
 * pushes text-only files; a ~180 KB binary TTF cannot travel through it.
 * Dropping `Vazirmatn-Regular.ttf` / `Vazirmatn-Bold.ttf` into
 * `app/src/main/res/font/` (documented in DEVLOG) makes it bundled instead.
 */
object PersianFont {

    private const val REGULAR_URL =
        "https://raw.githubusercontent.com/rastikerdar/vazirmatn/master/fonts/ttf/Vazirmatn-Regular.ttf"
    private const val BOLD_URL =
        "https://raw.githubusercontent.com/rastikerdar/vazirmatn/master/fonts/ttf/Vazirmatn-Bold.ttf"

    /** Null until downloaded; observers recompose when it flips. */
    val family = mutableStateOf<FontFamily?>(null)

    /** "none" | "downloading" | "ready" | "failed" — surfaced in Settings. */
    val status = mutableStateOf("none")

    private fun fontDir(context: Context): File =
        File(context.filesDir, "fonts").apply { mkdirs() }

    fun isDownloaded(context: Context): Boolean =
        File(fontDir(context), "Vazirmatn-Regular.ttf").exists()

    /** Loads the cached family once at startup when the files exist. */
    fun loadIfCached(context: Context) {
        if (family.value != null) return
        val regular = File(fontDir(context), "Vazirmatn-Regular.ttf")
        val bold = File(fontDir(context), "Vazirmatn-Bold.ttf")
        if (!regular.exists()) return
        runCatching {
            val family = FontFamily(
                Font(file = regular, weight = FontWeight.Normal),
                Font(file = bold, weight = FontWeight.Bold),
            )
            this.family.value = family
            status.value = "ready"
        }
    }

    /** Downloads both weights (idempotent) and installs the family. */
    suspend fun download(context: Context): Boolean = withContext(Dispatchers.IO) {
        status.value = "downloading"
        val okRegular = downloadTo(REGULAR_URL, File(fontDir(context), "Vazirmatn-Regular.ttf"))
        val okBold = downloadTo(BOLD_URL, File(fontDir(context), "Vazirmatn-Bold.ttf"))
        if (okRegular) {
            loadIfCached(context)
            true
        } else {
            status.value = "failed"
            false
        }
    }

    private fun downloadTo(urlText: String, dest: File): Boolean = runCatching {
        val conn = URL(urlText).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 60_000
        if (conn.responseCode !in 200..299) {
            conn.disconnect()
            return false
        }
        conn.inputStream.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        conn.disconnect()
        true
    }.getOrDefault(false)

    /** Typeface fallback for non-Compose text (kept for completeness). */
    fun typeface(context: Context): Typeface? = runCatching {
        val f = File(fontDir(context), "Vazirmatn-Regular.ttf")
        if (f.exists()) Typeface.createFromFile(f) else null
    }.getOrNull()
}
