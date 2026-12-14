package org.tlife.electronicpolicy.core.media

import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult

/** Where an attachment comes from. */
enum class PickSource { Camera, Photos, Document }

/**
 * A file the customer attached. The bytes live in the [AttachmentStore] under [id]; this is only the
 * description, so it is safe to keep in state and in a saved draft.
 */
data class PickedFile(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
)

/** Camera, photo library and file picker behind one call. The picked file is copied into the [AttachmentStore]. */
interface FilePicker {
    /**
     * Success(null) = the customer cancelled. Failure(FileTooLarge / FileTypeNotSupported) = the file was
     * rejected (nothing is kept); other failures mean the picker could not be shown.
     */
    suspend fun pick(source: PickSource): AppResult<PickedFile?>
}

/**
 * App-private, encrypted-at-rest (iOS file protection / Android app sandbox) storage of attachments.
 * Nothing here is visible to other apps or the gallery.
 */
interface AttachmentStore {
    suspend fun read(id: String): ByteArray?

    suspend fun delete(id: String)

    /** Deletes every stored attachment except [keep] (what a saved draft still uses). */
    suspend fun retain(keep: Set<String>)

    /** Deletes everything (logout). */
    suspend fun clearAll()
}

/** Limits from the claim rules: an image or a PDF, at most 10 MB per file. */
object AttachmentRules {
    const val MAX_BYTES: Long = 10L * 1024 * 1024
    const val PDF = "application/pdf"

    fun isSupported(mimeType: String): Boolean = mimeType == PDF || mimeType.startsWith("image/")

    /** Null when the file may be attached. */
    fun check(mimeType: String, sizeBytes: Long): AppError? =
        when {
            !isSupported(mimeType) -> AppError.FileTypeNotSupported
            sizeBytes > MAX_BYTES -> AppError.FileTooLarge
            else -> null
        }
}

/** Guess a MIME type from a file name when the platform did not give one. */
fun mimeTypeFromName(name: String): String =
    when (name.substringAfterLast('.', "").lowercase()) {
        "pdf" -> AttachmentRules.PDF
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "heic" -> "image/heic"
        else -> "application/octet-stream"
    }
