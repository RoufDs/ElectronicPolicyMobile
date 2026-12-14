package org.tlife.electronicpolicy.core.media

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.tlife.electronicpolicy.core.common.error.AppError
import org.tlife.electronicpolicy.core.common.result.AppResult
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.dataWithContentsOfURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypePDF
import platform.darwin.NSObject
import kotlin.coroutines.resume

/** What a picker handed back, before it is copied into the store. */
private sealed interface Raw {
    class Image(val data: NSData) : Raw

    class Document(val data: NSData, val name: String) : Raw

    data object Cancelled : Raw

    data object Unavailable : Raw
}

/**
 * UIImagePickerController (camera), PHPickerViewController (photos) and UIDocumentPickerViewController (PDF / images),
 * presented from the top view controller. Picked data is written to the [IosAttachmentStore] (file protection on).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosFilePicker(
    private val store: IosAttachmentStore,
    private val io: CoroutineDispatcher,
) : FilePicker {
    // UIKit keeps delegates weakly: hold the active one until the picker is dismissed.
    private var activeDelegate: NSObject? = null

    override suspend fun pick(source: PickSource): AppResult<PickedFile?> {
        val raw = withContext(Dispatchers.Main) { present(source) }
        return withContext(io) { store(raw) }
    }

    private suspend fun present(source: PickSource): Raw =
        suspendCancellableCoroutine { continuation ->
            val presenter = topViewController()
            if (presenter == null) {
                continuation.resume(Raw.Unavailable)
                return@suspendCancellableCoroutine
            }
            val finish: (Raw) -> Unit = { raw ->
                activeDelegate = null
                if (continuation.isActive) continuation.resume(raw)
            }
            when (source) {
                PickSource.Camera -> presentCamera(presenter, continuation, finish)
                PickSource.Photos -> presentPhotos(presenter, finish)
                PickSource.Document -> presentDocuments(presenter, finish)
            }
        }

    private fun presentCamera(
        presenter: UIViewController,
        continuation: CancellableContinuation<Raw>,
        finish: (Raw) -> Unit,
    ) {
        if (!UIImagePickerController.isSourceTypeAvailable(
                UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera,
            )
        ) {
            finish(Raw.Unavailable)
            return
        }
        val delegate = CameraDelegate(finish)
        activeDelegate = delegate
        val controller = UIImagePickerController()
        controller.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        controller.delegate = delegate
        presenter.presentViewController(controller, animated = true, completion = null)
        continuation.invokeOnCancellation { controller.dismissViewControllerAnimated(true, completion = null) }
    }

    private fun presentPhotos(presenter: UIViewController, finish: (Raw) -> Unit) {
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter
        configuration.selectionLimit = 1
        val delegate = PhotoDelegate(finish)
        activeDelegate = delegate
        val controller = PHPickerViewController(configuration = configuration)
        controller.delegate = delegate
        presenter.presentViewController(controller, animated = true, completion = null)
    }

    private fun presentDocuments(presenter: UIViewController, finish: (Raw) -> Unit) {
        val types = listOfNotNull(UTTypePDF, UTTypeImage)
        // asCopy: the file is copied into the app's sandbox, so no security-scoped access is needed.
        val controller = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = true)
        val delegate = DocumentDelegate(finish)
        activeDelegate = delegate
        controller.delegate = delegate
        presenter.presentViewController(controller, animated = true, completion = null)
    }

    private fun store(raw: Raw): AppResult<PickedFile?> =
        when (raw) {
            Raw.Cancelled -> AppResult.Success(null)
            Raw.Unavailable -> AppResult.Failure(AppError.Local("file picker unavailable"))
            is Raw.Image -> save(raw.data.toByteArray(), "photo", "image/jpeg")
            is Raw.Document -> save(raw.data.toByteArray(), raw.name, mimeTypeFromName(raw.name))
        }

    @Suppress("ReturnCount") // validate, write, describe: each step can stop with its own error
    private fun save(bytes: ByteArray, name: String, mimeType: String): AppResult<PickedFile?> {
        AttachmentRules.check(mimeType, bytes.size.toLong())?.let { return AppResult.Failure(it) }
        val id = NSUUID().UUIDString()
        if (!store.write(id, bytes)) return AppResult.Failure(AppError.Local("attachment not written"))
        val fileName = if (name == "photo") "photo_${id.take(PHOTO_NAME_CHARS)}.jpg" else name
        return AppResult.Success(PickedFile(id, fileName, mimeType, bytes.size.toLong()))
    }

    private fun topViewController(): UIViewController? {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }

    private class CameraDelegate(private val finish: (Raw) -> Unit) :
        NSObject(),
        UIImagePickerControllerDelegateProtocol,
        UINavigationControllerDelegateProtocol {
        override fun imagePickerController(
            picker: UIImagePickerController,
            didFinishPickingMediaWithInfo: Map<Any?, *>,
        ) {
            val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
            val data = image?.let { UIImageJPEGRepresentation(it, JPEG_QUALITY) }
            picker.dismissViewControllerAnimated(true) { finish(data?.let { Raw.Image(it) } ?: Raw.Cancelled) }
        }

        override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
            picker.dismissViewControllerAnimated(true) { finish(Raw.Cancelled) }
        }
    }

    private class PhotoDelegate(
        private val finish: (Raw) -> Unit,
    ) : NSObject(),
        PHPickerViewControllerDelegateProtocol {
        override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
            val result = didFinishPicking.firstOrNull() as? PHPickerResult
            picker.dismissViewControllerAnimated(true, completion = null)
            if (result == null) {
                finish(Raw.Cancelled)
                return
            }
            result.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
                finish(data?.let { Raw.Image(it) } ?: Raw.Cancelled)
            }
        }
    }

    private class DocumentDelegate(private val finish: (Raw) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
            val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
            val data = url?.let { NSData.dataWithContentsOfURL(it) }
            finish(
                if (url != null &&
                    data != null
                ) {
                    Raw.Document(data, url.lastPathComponent.orEmpty())
                } else {
                    Raw.Cancelled
                },
            )
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            finish(Raw.Cancelled)
        }
    }

    private companion object {
        const val JPEG_QUALITY = 0.85
        const val PHOTO_NAME_CHARS = 8
    }
}
