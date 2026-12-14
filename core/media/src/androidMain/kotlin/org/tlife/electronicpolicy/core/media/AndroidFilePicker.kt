package org.tlife.electronicpolicy.core.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Camera, photo picker and document picker through the activity-result API. MainActivity calls [attach] in
 * onCreate (before STARTED), like the biometric launcher. Results only carry a Uri to this class's suspended
 * [pick], which copies it into private storage on the IO dispatcher.
 */
class AndroidFilePicker internal constructor(
    private val context: Context,
    private val files: FileAttachmentStore,
    private val io: CoroutineDispatcher,
) : FilePicker {
    private sealed interface Raw {
        data class Content(val uri: Uri) : Raw

        data class Photo(val taken: Boolean) : Raw

        data object Cancelled : Raw
    }

    private var camera: ActivityResultLauncher<Uri>? = null
    private var photos: ActivityResultLauncher<PickVisualMediaRequest>? = null
    private var documents: ActivityResultLauncher<Array<String>>? = null
    private var pending: CancellableContinuation<Raw>? = null

    fun attach(activity: ComponentActivity) {
        val takePicture =
            activity.registerForActivityResult(ActivityResultContracts.TakePicture()) { ok -> deliver(Raw.Photo(ok)) }
        val pickPhoto =
            activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                deliver(uri?.let(Raw::Content) ?: Raw.Cancelled)
            }
        val openDocument =
            activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                deliver(uri?.let(Raw::Content) ?: Raw.Cancelled)
            }
        camera = takePicture
        photos = pickPhoto
        documents = openDocument
        activity.lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_DESTROY && camera === takePicture) {
                    camera = null
                    photos = null
                    documents = null
                }
            },
        )
    }

    override suspend fun pick(source: PickSource): AppResult<PickedFile?> {
        val id = UUID.randomUUID().toString()
        val raw = withContext(Dispatchers.Main) { launch(source, id) } ?: return unavailable()
        return withContext(io) { receive(raw, id) }
    }

    /** Null when the picker could not be shown (no activity attached). */
    private suspend fun launch(source: PickSource, id: String): Raw? {
        val cameraLauncher = camera
        val photoLauncher = photos
        val documentLauncher = documents
        if (cameraLauncher == null || photoLauncher == null || documentLauncher == null) return null
        return suspendCancellableCoroutine { continuation ->
            pending = continuation
            continuation.invokeOnCancellation { pending = null }
            when (source) {
                PickSource.Camera -> {
                    val target = FileProvider.getUriForFile(context, authority(), files.fileFor(id))
                    cameraLauncher.launch(target)
                }

                PickSource.Photos -> {
                    photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }

                PickSource.Document -> {
                    documentLauncher.launch(arrayOf(AttachmentRules.PDF, "image/*"))
                }
            }
        }
    }

    private fun deliver(raw: Raw) {
        val continuation = pending ?: return
        pending = null
        if (continuation.isActive) continuation.resume(raw)
    }

    private fun receive(raw: Raw, id: String): AppResult<PickedFile?> =
        when (raw) {
            Raw.Cancelled -> {
                AppResult.Success(null)
            }

            is Raw.Photo -> {
                val file = files.fileFor(id)
                if (!raw.taken) {
                    file.delete()
                    AppResult.Success(null)
                } else {
                    accept(file, PickedFile(id, "photo_${id.take(PHOTO_NAME_CHARS)}.jpg", "image/jpeg", file.length()))
                }
            }

            is Raw.Content -> {
                copyFrom(raw.uri, id)
            }
        }

    // A provider can throw anything; the customer just sees "could not attach".
    @Suppress("ReturnCount", "SwallowedException", "TooGenericExceptionCaught")
    private fun copyFrom(uri: Uri, id: String): AppResult<PickedFile?> {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        var name = ""
        var size = -1L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameColumn >= 0) name = cursor.getString(nameColumn).orEmpty()
                if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) size = cursor.getLong(sizeColumn)
            }
        }
        val type = mime.ifEmpty { mimeTypeFromName(name) }
        // Reject by the declared size/type first, so a huge file is never copied.
        AttachmentRules.check(type, size.coerceAtLeast(0))?.let { return AppResult.Failure(it) }
        val file = files.fileFor(id)
        return try {
            resolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
                ?: return AppResult.Failure(AppError.Local("attachment unreadable"))
            accept(file, PickedFile(id, name.ifEmpty { "file_${id.take(PHOTO_NAME_CHARS)}" }, type, file.length()))
        } catch (e: Exception) {
            file.delete()
            AppResult.Failure(AppError.Local("attachment unreadable"))
        }
    }

    private fun accept(file: File, picked: PickedFile): AppResult<PickedFile?> {
        val error = AttachmentRules.check(picked.mimeType, picked.sizeBytes)
        if (error == null) return AppResult.Success(picked)
        file.delete()
        return AppResult.Failure(error)
    }

    private fun unavailable() = AppResult.Failure(AppError.Local("file picker not attached"))

    /** Declared in the app manifest (androidApp). */
    private fun authority() = "${context.packageName}.fileprovider"

    private companion object {
        const val PHOTO_NAME_CHARS = 8
    }
}
