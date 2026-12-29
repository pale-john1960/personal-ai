package com.personalai.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Stores photos the user attaches to a chat under
 *  `files/attachments/<chatId>/` so they survive restarts and are shown
 *  again in the bubble. Deleting a chat deletes its folder; orphaned
 *  folders are cleaned at start-up. */
class AttachmentStore(private val context: Context) {
    val root: File = File(context.filesDir, "attachments")

    suspend fun import(uri: Uri, chatId: Long): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(root, chatId.toString()).apply { mkdirs() }
            val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            file.absolutePath
        }.getOrNull()
    }

    /** Drops folders for chats that no longer exist. */
    suspend fun deleteOrphans(liveChatIds: Set<Long>) = withContext(Dispatchers.IO) {
        root.listFiles()?.forEach { dir ->
            val id = dir.name.toLongOrNull()
            if (id == null || id !in liveChatIds) dir.deleteRecursively()
        }
    }
}
