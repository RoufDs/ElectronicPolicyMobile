package org.tlife.electronicpolicy.core.media

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File

/** Attachments as plain files in the app's private storage (the Android sandbox keeps other apps out). */
internal class FileAttachmentStore(
    private val directory: File,
    private val io: CoroutineDispatcher,
) : AttachmentStore {
    fun fileFor(id: String): File {
        directory.mkdirs()
        // Ids are generated here (UUIDs); the name check stops a crafted id from leaving the directory.
        require(id.none { it == '/' || it == '\\' || it == '.' }) { "Invalid attachment id" }
        return File(directory, id)
    }

    override suspend fun read(id: String): ByteArray? =
        withContext(io) { runCatching { fileFor(id).takeIf { it.isFile }?.readBytes() }.getOrNull() }

    override suspend fun delete(id: String) {
        withContext(io) { runCatching { fileFor(id).delete() } }
    }

    override suspend fun retain(keep: Set<String>) {
        withContext(io) {
            directory.listFiles()?.filter { it.name !in keep }?.forEach { runCatching { it.delete() } }
        }
    }

    override suspend fun clearAll() {
        withContext(io) { directory.listFiles()?.forEach { runCatching { it.delete() } } }
    }
}
