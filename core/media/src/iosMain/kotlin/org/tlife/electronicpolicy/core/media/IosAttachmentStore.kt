package org.tlife.electronicpolicy.core.media

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSDataWritingFileProtectionComplete
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionComplete
import platform.Foundation.NSFileProtectionKey
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.memcpy

/** Attachments under Application Support with complete file protection, excluded from iCloud / device backups. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosAttachmentStore(private val io: CoroutineDispatcher) : AttachmentStore {
    private val manager = NSFileManager.defaultManager

    private val directory: String by lazy {
        val base =
            NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true)
                .firstOrNull() as? String ?: ""
        val path = "$base/attachments"
        manager.createDirectoryAtPath(
            path,
            withIntermediateDirectories = true,
            attributes = mapOf(NSFileProtectionKey to NSFileProtectionComplete),
            error = null,
        )
        NSURL.fileURLWithPath(path).setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
        path
    }

    fun pathFor(id: String): String {
        require(id.none { it == '/' || it == '\\' || it == '.' }) { "Invalid attachment id" }
        return "$directory/$id"
    }

    /** Writes [bytes] under [id]; false when the file could not be written. */
    fun write(id: String, bytes: ByteArray): Boolean =
        bytes.toNSData().writeToFile(
            pathFor(id),
            options = NSDataWritingAtomic or NSDataWritingFileProtectionComplete,
            error = null,
        )

    override suspend fun read(id: String): ByteArray? =
        withContext(io) { NSData.dataWithContentsOfFile(pathFor(id))?.toByteArray() }

    override suspend fun delete(id: String) {
        withContext(io) { manager.removeItemAtPath(pathFor(id), error = null) }
    }

    override suspend fun retain(keep: Set<String>) {
        withContext(io) {
            val names = manager.contentsOfDirectoryAtPath(directory, error = null).orEmpty()
            names.filterIsInstance<String>().filter { it !in keep }.forEach {
                manager.removeItemAtPath("$directory/$it", error = null)
            }
        }
    }

    override suspend fun clearAll() = retain(emptySet())
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val result = ByteArray(length.toInt())
    if (result.isNotEmpty()) result.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return result
}
