package com.personalai.app.data

import android.content.Context
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import com.personalai.app.engine.ModelFormatDetector
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * Downloads `.litertlm` models into app-private storage with HTTP Range
 * resume (a `.tmp` partial is continued, never discarded), progress
 * callbacks, and cooperative cancellation (Stop keeps the partial for the
 * next attempt). Also imports SAF-picked files by copying their content
 * into the same folder — the native engine cannot open `content://` URIs,
 * only real filesystem paths.
 */
class ModelDownloader(private val context: Context) {

    fun modelsDir(): File = File(context.filesDir, "models").apply { mkdirs() }

    fun fileFor(fileName: String): File = File(modelsDir(), fileName)

    /** True when a complete (non-tmp) file with this name exists. */
    fun isDownloaded(fileName: String): Boolean {
        val f = fileFor(fileName)
        return f.exists() && f.length() > 0
    }

    suspend fun download(
        url: String,
        dest: File,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ) = withContext(Dispatchers.IO) {
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, dest.name + ".tmp")
        var downloaded = tmp.length()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", "PersonalAI/0.2 (Android; model downloader)")
            if (downloaded > 0) setRequestProperty("Range", "bytes=$downloaded-")
        }
        val code = try {
            conn.responseCode
        } catch (e: Exception) {
            conn.disconnect()
            throw e
        }
        when {
            code == 416 && downloaded > 0 -> {
                // Range not satisfiable: we likely already have the whole file.
                conn.disconnect()
                if (tmp.renameTo(dest)) {
                    onProgress(100, downloaded, downloaded)
                    return@withContext
                }
                error("Could not finalise the downloaded model.")
            }
            code !in 200..299 -> {
                conn.disconnect()
                error("Download failed (HTTP $code).")
            }
        }
        val total = when (code) {
            206 -> downloaded + conn.contentLengthLong
            else -> conn.contentLengthLong
        }
        try {
            conn.inputStream.use { input ->
                FileOutputStream(tmp, code == 206).use { output ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        coroutineContext.ensureActive() // Stop = CancellationException, partial kept
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val percent = if (total > 0) ((downloaded * 100) / total).toInt() else 0
                        onProgress(percent.coerceIn(0, 100), downloaded, total)
                    }
                    output.flush()
                }
            }
        } finally {
            conn.disconnect()
        }
        if (total > 0 && downloaded < total) error("Connection dropped — tap Resume to continue.")
        if (!tmp.renameTo(dest)) error("Could not move the model into place.")
        onProgress(100, downloaded, total)
    }

    /** Copies a SAF-picked model file into app storage; returns the
     *  absolute path the native engine can open, or null on failure. */
    suspend fun importFromUri(uri: android.net.Uri, onProgress: (Int) -> Unit): String? =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }?.takeIf { it.isNotBlank() }
                ?: "imported-model"
            // The extension decides which engine runs the file, so make sure
            // the imported copy really has one — from the picker's name, else
            // from the file's magic bytes once it has been copied.
            val finalName = if (ModelFormatDetector.fromPath(name) != null) {
                name
            } else {
                ModelFormatDetector.stripKnownExtension(name) + ".importing"
            }
            var dest = File(modelsDir(), finalName)
            val tmp = File(modelsDir(), "$finalName.tmp")
            try {
                val size = resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buffer = ByteArray(256 * 1024)
                        var copied = 0L
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            if (size > 0) onProgress(((copied * 100) / size).toInt().coerceIn(0, 100))
                        }
                        output.flush()
                    }
                } ?: error("Could not open the selected file.")
                if (finalName.endsWith(".importing")) {
                    val format = com.personalai.app.engine.ModelFormatDetector.detect(tmp)
                        ?: error("Not a recognised model file (expected a GGUF or LiteRT-LM header).")
                    dest = File(modelsDir(), ModelFormatDetector.stripKnownExtension(finalName) + ModelFormatDetector.extensionFor(format))
                }
                if (!tmp.renameTo(dest)) error("Could not move the model into place.")
                dest.absolutePath
            } catch (e: kotlinx.coroutines.CancellationException) {
                tmp.delete()
                throw e
            } catch (e: Exception) {
                tmp.delete()
                null
            }
        }
}
